package com.chipfactory.common.blockentity;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.BoardState;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.core.sim.BakedBoardRunner;
import com.chipfactory.core.sim.BakedProfile;
import com.chipfactory.core.sim.BoardBaker;
import com.chipfactory.core.sim.BoardSimulator;
import com.chipfactory.core.sim.BoardTransfer;
import com.chipfactory.common.platform.ChipFactoryPlatform;
import com.chipfactory.common.ChipFactoryMod;
import com.chipfactory.common.block.CircuitBoardBlock;
import com.chipfactory.common.block.HeatsinkBlock;
import com.chipfactory.common.board.BoardNbtCodec;
import com.chipfactory.common.item.ChipCaseItem;
import com.chipfactory.common.network.ModNetworking;
import com.chipfactory.common.registry.ModBlockEntities;
import com.chipfactory.common.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Multiblock controller & member BlockEntity for {@link CircuitBoardBlock}.
 *
 * <p>Uses strictly relative offsets ({@code leaderOffsetX}, {@code leaderOffsetZ}) rather than
 * absolute world coordinates so boards move cleanly on Sable / Create: Aeronautics Sub-Levels.
 */
public final class CircuitBoardBlockEntity extends BlockEntity {

    private int leaderOffsetX = 0;
    private int leaderOffsetZ = 0;
    private boolean isLeader = true;

    private CircuitBoard board = createStarterBoard(BlockFootprint.single());
    private final BakedBoardRunner bakedRunner = new BakedBoardRunner();
    public static final int MAX_ENERGY = 32000;
    public static final int MAX_ENERGY_RECEIVE = 1000;
    private int storedEnergy = 0;
    private final Deque<CompoundTag> undoHistory = new ArrayDeque<>();
    private int syncTicker = 0;

    public CircuitBoardBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CIRCUIT_BOARD.get(), pos, blockState);
    }

    public boolean isLeader() {
        return isLeader;
    }

    public CircuitBoard board() {
        return board;
    }

    public BakedBoardRunner bakedRunner() {
        return bakedRunner;
    }

    public int getStoredEnergy() { return storedEnergy; }
    public void setStoredEnergy(int energy) { this.storedEnergy = Math.max(0, Math.min(MAX_ENERGY, energy)); }
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int accepted = Math.min(MAX_ENERGY - storedEnergy, Math.min(MAX_ENERGY_RECEIVE, Math.max(0, maxReceive)));
        if (!simulate && accepted > 0) { storedEnergy += accepted; setChanged(); }
        return accepted;
    }

    public boolean applyBlueprint(CompoundTag boardTag) {
        if (!isLeader) {
            CircuitBoardBlockEntity leader = resolveLeader();
            return leader != null && leader.applyBlueprint(boardTag);
        }
        CircuitBoard candidate = BoardNbtCodec.read(boardTag);
        if (!candidate.footprint().equals(board.footprint())) {
            return false;
        }
        this.board = candidate;
        this.bakedRunner.reset();
        markDirtyAndSync();
        return true;
    }

    public @Nullable CircuitBoardBlockEntity resolveLeader() {
        if (isLeader || level == null) {
            return this;
        }
        BlockPos leaderPos = worldPosition.offset(leaderOffsetX, 0, leaderOffsetZ);
        if (level.getBlockEntity(leaderPos) instanceof CircuitBoardBlockEntity leader) {
            return leader;
        }
        return null;
    }

    public BlockPos2D relativeBlockPos() {
        return new BlockPos2D(-leaderOffsetX, -leaderOffsetZ);
    }

    /**
     * Replaces the leader's internal board layout (e.g. from demo setups or blueprints) and syncs to clients.
     */
    public void setBoardLayout(CircuitBoard newBoard) {
        this.board = newBoard;
        this.bakedRunner.reset();
        markDirtyAndSync();
    }

    private void pushUndoSnapshot() {
        if (undoHistory.size() >= 16) {
            undoHistory.removeFirst();
        }
        undoHistory.addLast(BoardNbtCodec.write(board.copyCleanUnbaked()));
    }

    public boolean undoLastEdit() {
        if (!isLeader) {
            var leader = resolveLeader();
            return leader != null && leader.undoLastEdit();
        }
        if (undoHistory.isEmpty()) {
            return false;
        }
        CompoundTag prev = undoHistory.removeLast();
        this.board = BoardNbtCodec.read(prev);
        this.bakedRunner.reset();
        markDirtyAndSync();
        return true;
    }

    public void cycleConfigAt(MicroPos pos) {
        if (!isLeader || !board.footprint().containsMicro(pos)) {
            return;
        }
        if (board.state() == BoardState.BAKED) {
            toggleBake();
        }
        pushUndoSnapshot();
        board.cycleTileConfig(pos);
        markDirtyAndSync();
    }

    public double coolingCapacityWatts() {
        if (level == null) {
            return board.footprint().blockCount() * 25.0;
        }
        double cooling = board.footprint().blockCount() * 25.0;
        Set<BlockPos> checked = new LinkedHashSet<>();
        for (BlockPos2D rel : board.footprint().blocks()) {
            BlockPos bp = worldPosition.offset(rel.bx(), 0, rel.bz());
            for (Direction d : Direction.values()) {
                BlockPos adj = bp.relative(d);
                if (!checked.add(adj)) continue;
                BlockState st = level.getBlockState(adj);
                if (st.getBlock() instanceof HeatsinkBlock) {
                    cooling += 40.0;
                } else if (st.is(Blocks.WATER)) {
                    cooling += 15.0;
                }
            }
        }
        return cooling;
    }

    public double thermalThrottle() {
        double heat = board.bakedProfile().map(BakedProfile::heatPerTick).orElse(0.0);
        if (heat <= 0.0) {
            return 1.0;
        }
        double cooling = coolingCapacityWatts();
        return heat <= cooling ? 1.0 : Math.max(0.25, cooling / heat);
    }

    /**
     * Applies an interactive edit from the Board Editor UI, enforcing survival component costs.
     */
    public void applyEditorEdit(@Nullable ServerPlayer player, MicroPos pos, ModNetworking.EditTool tool, Direction2D facing) {
        if (!isLeader || !board.footprint().containsMicro(pos)) {
            return;
        }
        if (board.state() == BoardState.BAKED) {
            toggleBake();
        }
        boolean survival = player != null && !player.getAbilities().instabuild;
        String partKey = ChipCaseItem.toolToPartKey(tool);
        if (survival && partKey != null) {
            if (!ChipCaseItem.consumePart(player, partKey)) {
                player.displayClientMessage(Component.literal("[ChipFactory] Missing part in Chip Case: " + partKey), true);
                return;
            }
        }
        pushUndoSnapshot();
        switch (tool) {
            case ERASE -> {
                var existing = board.componentAt(pos);
                if (survival && existing != null) {
                    String refundKey = switch (existing.type()) {
                        case BELT -> ((BeltComponent) existing).tier() == 2 ? "belt_t2"
                                : (((BeltComponent) existing).tier() == 3 ? "belt_t3" : "belt");
                        case UNDERGROUND_BELT -> "underground";
                        case SPLITTER -> "splitter";
                        case WASHER -> ((WasherComponent) existing).tier() == 1 ? "washer_lv1"
                                : (((WasherComponent) existing).tier() >= 2 ? "washer_lv2" : "washer_lv0");
                        case SIFTER -> "sifter";
                        case OVEN -> "oven";
                        case FABRICATOR -> "fabricator";
                        case TRASH -> "trash";
                    };
                    ChipCaseItem.refundPart(player, refundKey);
                }
                board.removeComponent(pos);
                board.removePowerTile(pos);
                for (Direction2D d : Direction2D.values()) {
                    board.removePortAt(pos, d);
                }
            }
            case BELT -> board.placeComponent(pos, BeltComponent.tier1(facing));
            case BELT_T2 -> board.placeComponent(pos, BeltComponent.tier2(facing));
            case BELT_T3 -> board.placeComponent(pos, BeltComponent.tier3(facing));
            case UNDERGROUND_IN -> board.placeComponent(pos, UndergroundBeltComponent.entrance(facing));
            case UNDERGROUND_OUT -> board.placeComponent(pos, UndergroundBeltComponent.exit(facing));
            case SPLITTER -> board.placeComponent(pos, new SplitterComponent(facing));
            case WASHER_LV0 -> board.placeComponent(pos, WasherComponent.level0(facing));
            case WASHER_LV1 -> board.placeComponent(pos, WasherComponent.level1(facing));
            case WASHER_LV2 -> board.placeComponent(pos, WasherComponent.level2(facing));
            case SIFTER -> board.placeComponent(pos, new SifterComponent(facing));
            case OVEN -> board.placeComponent(pos, new OvenComponent(facing));
            case FABRICATOR -> board.placeComponent(pos, new FabricatorComponent(facing, "chipfactory:tier2_washer_part"));
            case TRASH -> board.placeComponent(pos, new TrashComponent(facing));
            case INPUT_PORT -> {
                if (board.footprint().isOuterEdge(pos, facing)) {
                    String id = "in_" + pos.x() + "_" + pos.z() + "_" + facing.name().toLowerCase();
                    board.removePortAt(pos, facing);
                    board.addPort(new EdgePort(id, pos, facing, EdgePort.Mode.INPUT, null, 4096));
                }
            }
            case OUTPUT_PORT -> {
                if (board.footprint().isOuterEdge(pos, facing)) {
                    String id = "out_" + pos.x() + "_" + pos.z() + "_" + facing.name().toLowerCase();
                    board.removePortAt(pos, facing);
                    board.addPort(new EdgePort(id, pos, facing, EdgePort.Mode.OUTPUT, null, 1024));
                }
            }
            case POWER_SOURCE -> board.placePowerTile(pos, PowerTile.source(12.0));
            case POWER_SOURCE_5V -> board.placePowerTile(pos, PowerTile.source(5.0));
            case POWER_SOURCE_24V -> board.placePowerTile(pos, PowerTile.source(24.0));
            case POWER_TRACE -> board.placePowerTile(pos, PowerTile.trace());
            case RESISTOR -> board.placePowerTile(pos, PowerTile.resistor(2.0));
            case RESISTOR_1 -> board.placePowerTile(pos, PowerTile.resistor(1.0));
            case RESISTOR_5 -> board.placePowerTile(pos, PowerTile.resistor(5.0));
            case RESISTOR_10 -> board.placePowerTile(pos, PowerTile.resistor(10.0));
        }
        markDirtyAndSync();
    }

    private static boolean consumeItem(ServerPlayer player, Item item) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item) && st.getCount() > 0) {
                st.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void refundItem(ServerPlayer player, Item item) {
        ItemStack st = new ItemStack(item, 1);
        if (!player.getInventory().add(st)) {
            player.drop(st, false);
        }
    }

    /**
     * Inserts atoms arriving from an external block (e.g. Dissolver) touching this board block on {@code outerSide}.
     */
    public boolean canReceiveExternalAtoms(Direction outerSide, AtomId atom, long amount) {
        CircuitBoardBlockEntity leader = resolveLeader();
        if (leader == null || !outerSide.getAxis().isHorizontal()) return false;
        Direction2D dir2d = toDirection2D(outerSide);
        EdgePort port = leader.board.findPortOnBlockFace(relativeBlockPos(), dir2d, EdgePort.Mode.INPUT);
        if (port == null) {
            for (EdgePort p : leader.board.ports().values()) {
                if (p.mode() == EdgePort.Mode.INPUT && p.accepts(atom)) { port = p; break; }
            }
        }
        return port != null && port.accepts(atom) && port.buffer().freeSpace() >= amount;
    }

    public long receiveExternalAtoms(Direction outerSide, AtomId atom, long amount) {
        CircuitBoardBlockEntity leader = resolveLeader();
        if (leader == null || !outerSide.getAxis().isHorizontal()) {
            return 0L;
        }
        Direction2D dir2d = toDirection2D(outerSide);
        EdgePort port = leader.board.findPortOnBlockFace(relativeBlockPos(), dir2d, EdgePort.Mode.INPUT);
        if (port == null) {
            for (EdgePort p : leader.board.ports().values()) {
                if (p.mode() == EdgePort.Mode.INPUT && p.accepts(atom)) {
                    port = p;
                    break;
                }
            }
        }
        if (port == null || !port.accepts(atom)) {
            return 0L;
        }
        long accepted = port.buffer().insert(atom, amount);
        if (accepted > 0L) {
            leader.markDirtyAndSync();
        }
        return accepted;
    }

    /**
     * Extracts processed atoms for an external block (e.g. Solidifier) touching this board block on {@code outerSide}.
     */
    public long extractExternalAtoms(Direction outerSide, AtomId atom, long maxAmount) {
        CircuitBoardBlockEntity leader = resolveLeader();
        if (leader == null || !outerSide.getAxis().isHorizontal()) {
            return 0L;
        }
        Direction2D dir2d = toDirection2D(outerSide);
        EdgePort port = leader.board.findPortOnBlockFace(relativeBlockPos(), dir2d, EdgePort.Mode.OUTPUT);
        if (port == null) {
            for (EdgePort p : leader.board.ports().values()) {
                if (p.mode() == EdgePort.Mode.OUTPUT && p.buffer().amountOf(atom) > 0L) {
                    port = p;
                    break;
                }
            }
        }
        if (port == null) {
            return 0L;
        }
        long taken = port.buffer().extract(atom, maxAmount);
        if (taken > 0L) {
            leader.markDirtyAndSync();
        }
        return taken;
    }

    /**
     * Toggles between BAKED (encased O(1)) and UNBAKED (live 2D simulation) across the entire multiblock.
     *
     * @return true if the board is now BAKED, false if UNBAKED.
     */
    public boolean toggleBake() {
        if (!isLeader || level == null) {
            CircuitBoardBlockEntity leader = resolveLeader();
            return leader != null && leader.toggleBake();
        }

        boolean nowBaked;
        if (board.state() == BoardState.UNBAKED) {
            Map<String, AtomId> supply = new LinkedHashMap<>();
            for (EdgePort port : board.ports().values()) {
                if (port.mode() == EdgePort.Mode.INPUT) {
                    AtomId a = port.filter() != null ? port.filter()
                            : (port.buffer().peekAny() != null ? port.buffer().peekAny() : StandardAtoms.RAW_IRON);
                    supply.put(port.id(), a);
                }
            }
            BakedProfile profile = BoardBaker.bake(
                    board,
                    ChipFactoryMod.recipes(),
                    supply,
                    BoardBaker.BakeConfig.DEFAULT
            );
            board.setBaked(profile);
            bakedRunner.reset();
            nowBaked = true;
        } else {
            board.unbake();
            bakedRunner.reset();
            nowBaked = false;
        }

        for (BlockPos2D rel : board.footprint().blocks()) {
            BlockPos targetPos = worldPosition.offset(rel.bx(), 0, rel.bz());
            BlockState st = level.getBlockState(targetPos);
            if (st.getBlock() instanceof CircuitBoardBlock) {
                level.setBlock(targetPos, st.setValue(CircuitBoardBlock.ENCASED, nowBaked), Block.UPDATE_ALL);
            }
        }
        markDirtyAndSync();
        return nowBaked;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CircuitBoardBlockEntity be) {
        if (!be.isLeader) {
            return;
        }
        if (be.board.state() == BoardState.BAKED) {
            be.bakedRunner.tick(be.board, be.thermalThrottle());
            transferToAdjacentBoards(level, pos, be);
            be.syncTicker++;
            if (be.syncTicker >= 20) {
                be.syncTicker = 0;
                be.syncToClients();
            }
        } else {
            BoardSimulator.tick(be.board, ChipFactoryMod.recipes());
            transferToAdjacentBoards(level, pos, be);
            be.syncTicker++;
            if (be.syncTicker >= 40) {
                be.syncTicker = 0;
                be.syncToClients();
            } else if (be.syncTicker % 2 == 0 && level instanceof ServerLevel sl) {
                be.sendAtomsDelta(sl, pos);
            }
        }
    }

    private void sendAtomsDelta(ServerLevel level, BlockPos pos) {
        List<ModNetworking.AtomDeltaEntry> entries = new ArrayList<>();
        for (var entry : board.components().entrySet()) {
            AtomId atom = null;
            var comp = entry.getValue();
            if (comp instanceof BeltComponent b) atom = b.heldAtom();
            else if (comp instanceof SplitterComponent s) atom = s.heldAtom();
            else if (comp instanceof UndergroundBeltComponent ug) atom = ug.heldAtom();
            if (atom != null) {
                entries.add(new ModNetworking.AtomDeltaEntry(entry.getKey().x(), entry.getKey().z(), atom.toString()));
            }
        }
        ChipFactoryPlatform.sendToTrackingChunk(level, pos,
                new ModNetworking.BoardAtomsDeltaPayload(pos, entries));
    }

    public void applyClientAtomsDelta(List<ModNetworking.AtomDeltaEntry> entries) {
        for (var comp : board.components().values()) {
            if (comp instanceof BeltComponent b) b.setHeldAtom(null);
            else if (comp instanceof SplitterComponent s) s.setHeldAtom(null);
            else if (comp instanceof UndergroundBeltComponent ug) ug.setHeldAtom(null);
        }
        for (var e : entries) {
            var comp = board.componentAt(e.x(), e.z());
            AtomId atom = AtomId.parse(e.atomId());
            if (comp instanceof BeltComponent b) b.setHeldAtom(atom);
            else if (comp instanceof SplitterComponent s) s.setHeldAtom(atom);
            else if (comp instanceof UndergroundBeltComponent ug) ug.setHeldAtom(atom);
        }
    }

    private static void transferToAdjacentBoards(Level level, BlockPos leaderPos, CircuitBoardBlockEntity leaderBe) {
        for (EdgePort port : leaderBe.board.ports().values()) {
            if (port.mode() != EdgePort.Mode.OUTPUT || port.buffer().isEmpty()) {
                continue;
            }
            BlockPos2D relBlock = port.microPos().toBlockPos();
            BlockPos portBlockPos = leaderPos.offset(relBlock.bx(), 0, relBlock.bz());
            BlockPos neighborPos = portBlockPos.relative(toDirection(port.outerSide()));
            if (level.getBlockEntity(neighborPos) instanceof CircuitBoardBlockEntity neighborBe) {
                CircuitBoardBlockEntity neighborLeader = neighborBe.resolveLeader();
                if (neighborLeader == null || neighborLeader == leaderBe) {
                    continue;
                }
                EdgePort targetPort = neighborLeader.board.findPortOnBlockFace(
                        neighborBe.relativeBlockPos(),
                        port.outerSide().opposite(),
                        EdgePort.Mode.INPUT
                );
                if (targetPort != null) {
                    long moved = BoardTransfer.transfer(port, targetPort, 8L);
                    if (moved > 0L) {
                        leaderBe.setChanged();
                        neighborLeader.setChanged();
                    }
                }
            }
        }
    }

    public void markDirtyAndSync() {
        setChanged();
        syncToClients();
    }

    public void syncToClients() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Flood-fills all horizontally contiguous {@link CircuitBoardBlock}s from {@code startPos},
     * elects a deterministic leader, and builds the exact {@link BlockFootprint}.
     */
    public static void rebuildMultiblockFrom(Level level, BlockPos startPos) {
        Set<BlockPos> cluster = new LinkedHashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        if (!(level.getBlockState(startPos).getBlock() instanceof CircuitBoardBlock)) {
            return;
        }
        cluster.add(startPos);
        queue.add(startPos);

        while (!queue.isEmpty() && cluster.size() < 64) {
            BlockPos curr = queue.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos next = curr.relative(dir);
                BlockState nextState = level.getBlockState(next);
                if (!cluster.contains(next)
                        && nextState.getBlock() instanceof CircuitBoardBlock
                        && !nextState.getValue(CircuitBoardBlock.ENCASED)) {
                    cluster.add(next);
                    queue.add(next);
                }
            }
        }

        BlockPos leaderPos = cluster.stream()
                .min(Comparator.comparingInt((BlockPos p) -> p.getX()).thenComparingInt(BlockPos::getZ))
                .orElse(startPos);

        Set<BlockPos2D> relativeBlocks = new LinkedHashSet<>();
        for (BlockPos p : cluster) {
            relativeBlocks.add(new BlockPos2D(p.getX() - leaderPos.getX(), p.getZ() - leaderPos.getZ()));
        }
        BlockFootprint footprint = BlockFootprint.of(relativeBlocks);

        for (BlockPos p : cluster) {
            if (level.getBlockEntity(p) instanceof CircuitBoardBlockEntity be) {
                be.leaderOffsetX = leaderPos.getX() - p.getX();
                be.leaderOffsetZ = leaderPos.getZ() - p.getZ();
                be.isLeader = p.equals(leaderPos);
                if (be.isLeader) {
                    be.board = createStarterBoard(footprint);
                    be.bakedRunner.reset();
                }
                BlockState st = level.getBlockState(p);
                if (st.getBlock() instanceof CircuitBoardBlock && st.getValue(CircuitBoardBlock.ENCASED)) {
                    level.setBlock(p, st.setValue(CircuitBoardBlock.ENCASED, false), Block.UPDATE_ALL);
                }
                be.markDirtyAndSync();
            }
        }
    }

    /**
     * Populates a default Level-0 Iron Washing + Oven line across the board.
     */
    private static CircuitBoard createStarterBoard(BlockFootprint footprint) {
        CircuitBoard b = new CircuitBoard(footprint);
        int minX = 0;
        int maxX = 7;
        while (footprint.containsMicro(new MicroPos(maxX + 1, 2))) {
            maxX++;
        }

        b.addPort(new EdgePort("in_raw", new MicroPos(minX, 2), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 4096));
        b.addPort(new EdgePort("out_smelted", new MicroPos(maxX, 2), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));

        b.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 2), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 2), WasherComponent.level0(Direction2D.EAST));
        b.placeComponent(new MicroPos(3, 2), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 5; x <= maxX; x++) {
            b.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }

        b.placeComponent(new MicroPos(2, 3), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(2, 4), new TrashComponent());

        return b;
    }

    private static Direction toDirection(Direction2D dir) {
        return switch (dir) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    private static Direction2D toDirection2D(Direction dir) {
        return switch (dir) {
            case NORTH -> Direction2D.NORTH;
            case EAST -> Direction2D.EAST;
            case SOUTH -> Direction2D.SOUTH;
            case WEST -> Direction2D.WEST;
            default -> Direction2D.NORTH;
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("LeaderOffsetX", leaderOffsetX);
        tag.putInt("LeaderOffsetZ", leaderOffsetZ);
        tag.putBoolean("IsLeader", isLeader);
        if (isLeader) {
            tag.put("Board", BoardNbtCodec.write(board));
            tag.putInt("Energy", storedEnergy);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.leaderOffsetX = tag.getInt("LeaderOffsetX");
        this.leaderOffsetZ = tag.getInt("LeaderOffsetZ");
        this.isLeader = tag.getBoolean("IsLeader");
        if (isLeader && tag.contains("Board")) {
            this.board = BoardNbtCodec.read(tag.getCompound("Board"));
        }
        if (isLeader && tag.contains("Energy")) {
            this.setStoredEnergy(tag.getInt("Energy"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
