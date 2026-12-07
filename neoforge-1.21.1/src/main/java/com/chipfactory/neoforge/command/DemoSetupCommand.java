package com.chipfactory.neoforge.command;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.neoforge.blockentity.DissolverBlockEntity;
import com.chipfactory.neoforge.registry.ModBlocks;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * Provides {@code /chipfactory demo} to spawn a fully wired multi-lane showcase setup
 * (an L-shaped unbaked diorama board + a neighboring 2x2 encased/baked board) for visual testing.
 */
public final class DemoSetupCommand {

    private DemoSetupCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("chipfactory")
                .then(Commands.literal("demo")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ServerLevel level = ctx.getSource().getLevel();
                            BlockPos origin = BlockPos.containing(ctx.getSource().getPosition()).offset(2, 0, -2);
                            BlockPos leaderPos = buildShowcase(level, origin);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[ChipFactory] Spawned L-Board + Baked 2x2 showcase at " + leaderPos.toShortString()), true);
                            return 1;
                        }))
                .then(Commands.literal("lab")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ServerLevel level = ctx.getSource().getLevel();
                            BlockPos origin = BlockPos.containing(ctx.getSource().getPosition()).offset(2, 0, -2);
                            var anchor = LaboratoryBuilder.buildLaboratory(level, origin);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[ChipFactory] Built 6-Bay Research Laboratory at " + anchor.hallOrigin().toShortString()), true);
                            return 1;
                        })));
    }

    /**
     * Builds the full showcase factory on a clean industrial floor pad and returns the L-Board leader position.
     */
    public static BlockPos buildShowcase(ServerLevel level, BlockPos origin) {
        // Clear space & lay a crisp polished deepslate factory pad underneath
        for (int dx = -3; dx <= 10; dx++) {
            for (int dz = -3; dz <= 6; dz++) {
                BlockPos floorPos = origin.offset(dx, -1, dz);
                level.setBlock(floorPos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL);
                for (int dy = 0; dy <= 5; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }

        // =========================================================================
        // SETUP A: Unbaked L-Shaped 3-Block Circuit Board (192 micro-tiles)
        // Footprint blocks: (0,0), (1,0), (0,1)
        // =========================================================================
        BlockPos lOrigin = origin;
        level.setBlock(lOrigin.offset(0, 0, 0), ModBlocks.CIRCUIT_BOARD.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(lOrigin.offset(1, 0, 0), ModBlocks.CIRCUIT_BOARD.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(lOrigin.offset(0, 0, 1), ModBlocks.CIRCUIT_BOARD.get().defaultBlockState(), Block.UPDATE_ALL);
        CircuitBoardBlockEntity.rebuildMultiblockFrom(level, lOrigin);

        // Wire a rich 3-lane Factorio layout inside the L-Board
        if (level.getBlockEntity(lOrigin) instanceof CircuitBoardBlockEntity lBe) {
            CircuitBoard lBoard = buildRichLBoardLayout();
            // Pre-fill input port so belts immediately stream with atoms
            lBoard.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 1536);
            lBe.setBoardLayout(lBoard);
        }

        // Macro Dissolver on the West edge + Solidifiers on the East edge
        BlockPos dissolverA = lOrigin.offset(-1, 0, 0);
        level.setBlock(dissolverA, ModBlocks.DISSOLVER.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(dissolverA) instanceof DissolverBlockEntity dBe) {
            dBe.itemHandler().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 64));
        }
        level.setBlock(lOrigin.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);

        // =========================================================================
        // SETUP B: Encased / Baked 2x2 Circuit Board (256 micro-tiles) next door
        // =========================================================================
        BlockPos bOrigin = origin.offset(5, 0, 0);
        for (int bx = 0; bx < 2; bx++) {
            for (int bz = 0; bz < 2; bz++) {
                level.setBlock(bOrigin.offset(bx, 0, bz), ModBlocks.CIRCUIT_BOARD.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        CircuitBoardBlockEntity.rebuildMultiblockFrom(level, bOrigin);

        if (level.getBlockEntity(bOrigin) instanceof CircuitBoardBlockEntity bBe) {
            CircuitBoard bBoard = buildDual2x2BoardLayout();
            bBoard.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 2048);
            bBe.setBoardLayout(bBoard);
            // Encase & certify the 2x2 board so it renders in BAKED O(1) mode!
            bBe.toggleBake();
        }

        BlockPos dissolverB = bOrigin.offset(-1, 0, 0);
        level.setBlock(dissolverB, ModBlocks.DISSOLVER.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(dissolverB) instanceof DissolverBlockEntity dBe) {
            dBe.itemHandler().setStackInSlot(0, new ItemStack(Items.RAW_IRON_BLOCK, 16));
        }
        level.setBlock(bOrigin.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);

        // Place Thermal Heatsinks next to the encased 2x2 board
        level.setBlock(bOrigin.offset(0, 0, -1), ModBlocks.HEATSINK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(bOrigin.offset(1, 0, -1), ModBlocks.HEATSINK.get().defaultBlockState(), Block.UPDATE_ALL);

        return lOrigin;
    }

    private static CircuitBoard buildRichLBoardLayout() {
        BlockFootprint fp = BlockFootprint.of(List.of(
                new BlockPos2D(0, 0),
                new BlockPos2D(1, 0),
                new BlockPos2D(0, 1)
        ));
        CircuitBoard b = new CircuitBoard(fp);

        // Ports
        b.addPort(new EdgePort("in_raw_iron", new MicroPos(0, 3), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 4096));
        b.addPort(new EdgePort("out_iron_top", new MicroPos(15, 1), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));
        b.addPort(new EdgePort("out_iron_mid", new MicroPos(15, 4), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));
        b.addPort(new EdgePort("out_tailings", new MicroPos(4, 15), Direction2D.SOUTH,
                EdgePort.Mode.OUTPUT, StandardAtoms.IRON_TAILINGS, 2048));

        // Main entry spine: Tier 2 Fast Belts (red) -> Splitter at (2, 3)
        b.placeComponent(new MicroPos(0, 3), BeltComponent.tier2(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 3), BeltComponent.tier2(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 3), new SplitterComponent(Direction2D.EAST));

        // --- LANE 1 (North): Level 0 Washer (1%) + Oven -> East Output (15, 1) ---
        b.placeComponent(new MicroPos(2, 2), new BeltComponent(Direction2D.NORTH));
        b.placeComponent(new MicroPos(2, 1), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(3, 1), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 1), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(5, 1), WasherComponent.level0(Direction2D.EAST));
        b.placeComponent(new MicroPos(5, 2), new TrashComponent()); // Voids Lv0 tailings
        b.placeComponent(new MicroPos(6, 1), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(7, 1), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(8, 1), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(9, 1), new OvenComponent(Direction2D.EAST));
        for (int x = 10; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 1), new BeltComponent(Direction2D.EAST));
        }

        // --- LANE 2 (Middle): Level 1 Washer (2.5%) -> Underground Belt crossing Lane 3! -> Oven -> East Output (15, 4) ---
        b.placeComponent(new MicroPos(3, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 3), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(4, 4), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(5, 4), WasherComponent.level1(Direction2D.EAST));
        b.placeComponent(new MicroPos(5, 5), new TrashComponent());
        // Underground tunnel dives under Lane 3's vertical return belt at x=7!
        b.placeComponent(new MicroPos(6, 4), UndergroundBeltComponent.entrance(Direction2D.EAST));
        b.placeComponent(new MicroPos(9, 4), UndergroundBeltComponent.exit(Direction2D.EAST));
        b.placeComponent(new MicroPos(10, 4), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(11, 4), new OvenComponent(Direction2D.EAST));
        for (int x = 12; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 4), new BeltComponent(Direction2D.EAST));
        }

        // --- LANE 3 (South leg of the L-board): 90° turns + Level 2 Washer (5%) + Oven + crosses OVER Lane 2's underground tunnel! ---
        for (int z = 4; z <= 10; z++) {
            b.placeComponent(new MicroPos(2, z), new BeltComponent(Direction2D.SOUTH));
        }
        b.placeComponent(new MicroPos(2, 11), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(3, 11), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 11), WasherComponent.level2(Direction2D.EAST));
        // Tailings routed through a Tailings Sifter at (4, 13) to recover trace Gold & Iron!
        b.placeComponent(new MicroPos(4, 12), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(4, 13), new SifterComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(3, 13), new TrashComponent());
        b.placeComponent(new MicroPos(4, 14), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(4, 15), new BeltComponent(Direction2D.SOUTH));
        // Purified iron from Lv2 Washer -> Oven -> rises NORTH at x=7 crossing OVER Lane 2's underground tunnel at (7,4)!
        b.placeComponent(new MicroPos(5, 11), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(6, 11), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(7, 11), new OvenComponent(Direction2D.NORTH));
        for (int z = 10; z >= 2; z--) {
            b.placeComponent(new MicroPos(7, z), new BeltComponent(Direction2D.NORTH));
        }
        // Merges cleanly into Lane 1 right before the top Oven via a crisp 90-degree turn!
        b.placeComponent(new MicroPos(7, 1), new BeltComponent(Direction2D.EAST));

        // --- ELECTRICAL POWER BUS (12V Source -> Copper Traces -> 2 Ohm Resistor -> Washers & Ovens) ---
        b.placePowerTile(new MicroPos(0, 0), PowerTile.source(12.0));
        b.placePowerTile(new MicroPos(1, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(2, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(3, 0), PowerTile.resistor(2.0));
        b.placePowerTile(new MicroPos(4, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(5, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(5, 1), PowerTile.trace()); // Feeds Washer Lv0
        b.placePowerTile(new MicroPos(9, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(6, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(7, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(8, 0), PowerTile.trace());
        b.placePowerTile(new MicroPos(9, 1), PowerTile.trace()); // Feeds top Oven

        return b;
    }

    private static CircuitBoard buildDual2x2BoardLayout() {
        BlockFootprint fp = BlockFootprint.rect(2, 2);
        CircuitBoard b = new CircuitBoard(fp);

        b.addPort(new EdgePort("in_raw_iron", new MicroPos(0, 3), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 4096));
        b.addPort(new EdgePort("out_smelted", new MicroPos(15, 3), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 1024));

        b.placeComponent(new MicroPos(0, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 3), WasherComponent.level1(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 4), new TrashComponent());
        b.placeComponent(new MicroPos(3, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 3), new OvenComponent(Direction2D.EAST));
        for (int x = 5; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 3), new BeltComponent(Direction2D.EAST));
        }

        return b;
    }
}
