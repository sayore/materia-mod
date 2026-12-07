package com.chipfactory.neoforge.board;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.BoardState;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.core.sim.BakedProfile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Full NBT serializer / deserializer for {@link CircuitBoard} used for both world saves
 * and Server -> Client visual synchronization (3D diorama + Board Editor UI).
 */
public final class BoardNbtCodec {

    private BoardNbtCodec() {}

    public static CompoundTag write(CircuitBoard board) {
        CompoundTag root = new CompoundTag();

        // Footprint
        ListTag fpList = new ListTag();
        for (BlockPos2D bp : board.footprint().blocks()) {
            CompoundTag bt = new CompoundTag();
            bt.putInt("x", bp.bx());
            bt.putInt("z", bp.bz());
            fpList.add(bt);
        }
        root.put("Footprint", fpList);

        // Components
        ListTag compList = new ListTag();
        for (var entry : board.components().entrySet()) {
            MicroPos pos = entry.getKey();
            MicroComponent comp = entry.getValue();
            CompoundTag ct = new CompoundTag();
            ct.putInt("x", pos.x());
            ct.putInt("z", pos.z());
            ct.putString("type", comp.type().name());
            ct.putString("facing", comp.facing().name());

            if (comp instanceof BeltComponent belt) {
                ct.putInt("ticks", belt.ticksPerTile());
                ct.putInt("beltTier", belt.tier());
                if (belt.heldAtom() != null) {
                    ct.putString("atom", belt.heldAtom().toString());
                }
            } else if (comp instanceof UndergroundBeltComponent ug) {
                ct.putString("ugMode", ug.mode().name());
                if (ug.heldAtom() != null) {
                    ct.putString("atom", ug.heldAtom().toString());
                }
            } else if (comp instanceof SplitterComponent splitter) {
                if (splitter.filterAtom() != null && splitter.filterSide() != null) {
                    ct.putString("filterAtom", splitter.filterAtom().toString());
                    ct.putString("filterSide", splitter.filterSide().name());
                }
                if (splitter.heldAtom() != null) {
                    ct.putString("atom", splitter.heldAtom().toString());
                }
            } else if (comp instanceof WasherComponent washer) {
                ct.putInt("tier", washer.tier());
                ct.putDouble("yield", washer.yieldRate());
            } else if (comp instanceof FabricatorComponent fab) {
                ct.putString("recipe", fab.recipeId());
            }
            compList.add(ct);
        }
        root.put("Components", compList);

        // Ports
        ListTag portList = new ListTag();
        for (EdgePort port : board.ports().values()) {
            CompoundTag pt = new CompoundTag();
            pt.putString("id", port.id());
            pt.putInt("x", port.microPos().x());
            pt.putInt("z", port.microPos().z());
            pt.putString("side", port.outerSide().name());
            pt.putString("mode", port.mode().name());
            pt.putLong("cap", port.buffer().capacity());
            if (port.filter() != null) {
                pt.putString("filter", port.filter().toString());
            }
            CompoundTag buf = new CompoundTag();
            for (var e : port.buffer().snapshot().entrySet()) {
                buf.putLong(e.getKey().toString(), e.getValue());
            }
            pt.put("buffer", buf);
            portList.add(pt);
        }
        root.put("Ports", portList);

        // State & BakedProfile
        root.putString("State", board.state().name());
        board.bakedProfile().ifPresent(profile -> root.put("BakedProfile", writeProfile(profile)));

        // PowerTiles
        ListTag powerList = new ListTag();
        for (var entry : board.powerTiles().entrySet()) {
            CompoundTag pt = new CompoundTag();
            pt.putInt("x", entry.getKey().x());
            pt.putInt("z", entry.getKey().z());
            pt.putString("kind", entry.getValue().kind().name());
            pt.putDouble("val", entry.getValue().value());
            powerList.add(pt);
        }
        root.put("PowerTiles", powerList);

        return root;
    }

    public static CircuitBoard read(CompoundTag root) {
        Set<BlockPos2D> blocks = new LinkedHashSet<>();
        ListTag fpList = root.getList("Footprint", Tag.TAG_COMPOUND);
        for (int i = 0; i < fpList.size(); i++) {
            CompoundTag bt = fpList.getCompound(i);
            blocks.add(new BlockPos2D(bt.getInt("x"), bt.getInt("z")));
        }
        BlockFootprint footprint = blocks.isEmpty() ? BlockFootprint.single() : BlockFootprint.of(blocks);
        CircuitBoard board = new CircuitBoard(footprint);

        ListTag compList = root.getList("Components", Tag.TAG_COMPOUND);
        for (int i = 0; i < compList.size(); i++) {
            CompoundTag ct = compList.getCompound(i);
            MicroPos pos = new MicroPos(ct.getInt("x"), ct.getInt("z"));
            if (!footprint.containsMicro(pos)) {
                continue;
            }
            MicroComponent.Type type = MicroComponent.Type.valueOf(ct.getString("type"));
            Direction2D facing = Direction2D.valueOf(ct.getString("facing"));
            MicroComponent comp = switch (type) {
                case BELT -> {
                    int bTier = ct.contains("beltTier") ? Math.max(1, Math.min(3, ct.getInt("beltTier"))) : 1;
                    BeltComponent b = new BeltComponent(facing, Math.max(1, ct.getInt("ticks")), bTier);
                    if (ct.contains("atom")) {
                        b.setHeldAtom(AtomId.parse(ct.getString("atom")));
                    }
                    yield b;
                }
                case UNDERGROUND_BELT -> {
                    var mode = UndergroundBeltComponent.Mode.valueOf(ct.getString("ugMode"));
                    UndergroundBeltComponent ug = new UndergroundBeltComponent(facing, mode);
                    if (ct.contains("atom")) {
                        ug.setHeldAtom(AtomId.parse(ct.getString("atom")));
                    }
                    yield ug;
                }
                case SPLITTER -> {
                    AtomId fAtom = ct.contains("filterAtom") ? AtomId.parse(ct.getString("filterAtom")) : null;
                    Direction2D fSide = ct.contains("filterSide") ? Direction2D.valueOf(ct.getString("filterSide")) : null;
                    SplitterComponent s = new SplitterComponent(facing, fAtom, fSide);
                    if (ct.contains("atom")) {
                        s.setHeldAtom(AtomId.parse(ct.getString("atom")));
                    }
                    yield s;
                }
                case WASHER -> {
                    int tier = ct.getInt("tier");
                    double yield = ct.contains("yield") ? ct.getDouble("yield") : 0.01;
                    yield new WasherComponent(facing, tier, yield, 1);
                }
                case SIFTER -> new SifterComponent(facing);
                case OVEN -> new OvenComponent(facing);
                case FABRICATOR -> new FabricatorComponent(facing, ct.getString("recipe"));
                case TRASH -> new TrashComponent(facing);
            };
            board.placeComponent(pos, comp);
        }

        ListTag portList = root.getList("Ports", Tag.TAG_COMPOUND);
        for (int i = 0; i < portList.size(); i++) {
            CompoundTag pt = portList.getCompound(i);
            MicroPos pos = new MicroPos(pt.getInt("x"), pt.getInt("z"));
            Direction2D side = Direction2D.valueOf(pt.getString("side"));
            if (!footprint.isOuterEdge(pos, side)) {
                continue;
            }
            EdgePort.Mode mode = EdgePort.Mode.valueOf(pt.getString("mode"));
            long cap = pt.contains("cap") ? Math.max(1L, pt.getLong("cap")) : EdgePort.DEFAULT_BUFFER_CAPACITY;
            AtomId filter = pt.contains("filter") ? AtomId.parse(pt.getString("filter")) : null;
            EdgePort port = new EdgePort(pt.getString("id"), pos, side, mode, filter, cap);
            if (pt.contains("buffer")) {
                CompoundTag buf = pt.getCompound("buffer");
                for (String key : buf.getAllKeys()) {
                    port.buffer().insert(AtomId.parse(key), buf.getLong(key));
                }
            }
            board.addPort(port);
        }

        if (root.contains("BakedProfile") && BoardState.BAKED.name().equals(root.getString("State"))) {
            board.setBaked(readProfile(root.getCompound("BakedProfile")));
        }

        ListTag powerList = root.getList("PowerTiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < powerList.size(); i++) {
            CompoundTag pt = powerList.getCompound(i);
            MicroPos pos = new MicroPos(pt.getInt("x"), pt.getInt("z"));
            if (!footprint.containsMicro(pos)) {
                continue;
            }
            PowerTile.Kind kind = PowerTile.Kind.valueOf(pt.getString("kind"));
            double val = pt.contains("val") ? pt.getDouble("val") : PowerTile.DEFAULT_TRACE_OHMS;
            board.placePowerTile(pos, new PowerTile(kind, val));
        }

        return board;
    }

    private static CompoundTag writeProfile(BakedProfile profile) {
        CompoundTag tag = new CompoundTag();
        tag.put("InRates", writeRateMap(profile.inputRatesPerTick()));
        tag.put("OutRates", writeRateMap(profile.outputRatesPerTick()));
        ListTag blocking = new ListTag();
        for (String id : profile.blockingOutputPorts()) {
            blocking.add(StringTag.valueOf(id));
        }
        tag.put("Blocking", blocking);
        tag.putInt("Warmup", profile.warmupTicks());
        tag.putInt("Measure", profile.measurementTicks());
        tag.putDouble("FePerTick", profile.averageFePerTick());
        tag.putDouble("HeatPerTick", profile.heatPerTick());
        return tag;
    }

    private static BakedProfile readProfile(CompoundTag tag) {
        Map<String, Map<AtomId, Double>> inRates = readRateMap(tag.getCompound("InRates"));
        Map<String, Map<AtomId, Double>> outRates = readRateMap(tag.getCompound("OutRates"));
        Set<String> blocking = new LinkedHashSet<>();
        ListTag blockList = tag.getList("Blocking", Tag.TAG_STRING);
        for (int i = 0; i < blockList.size(); i++) {
            blocking.add(blockList.getString(i));
        }
        return new BakedProfile(
                inRates,
                outRates,
                blocking,
                tag.getInt("Warmup"),
                Math.max(1, tag.getInt("Measure")),
                tag.getDouble("FePerTick"),
                tag.getDouble("HeatPerTick")
        );
    }

    private static CompoundTag writeRateMap(Map<String, Map<AtomId, Double>> map) {
        CompoundTag out = new CompoundTag();
        for (var e : map.entrySet()) {
            CompoundTag inner = new CompoundTag();
            for (var a : e.getValue().entrySet()) {
                inner.putDouble(a.getKey().toString(), a.getValue());
            }
            out.put(e.getKey(), inner);
        }
        return out;
    }

    private static Map<String, Map<AtomId, Double>> readRateMap(CompoundTag tag) {
        Map<String, Map<AtomId, Double>> map = new LinkedHashMap<>();
        for (String portId : tag.getAllKeys()) {
            CompoundTag innerTag = tag.getCompound(portId);
            Map<AtomId, Double> inner = new LinkedHashMap<>();
            for (String atomKey : innerTag.getAllKeys()) {
                inner.put(AtomId.parse(atomKey), innerTag.getDouble(atomKey));
            }
            map.put(portId, inner);
        }
        return map;
    }
}
