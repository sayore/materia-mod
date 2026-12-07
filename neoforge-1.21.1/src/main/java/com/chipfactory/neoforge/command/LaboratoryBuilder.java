package com.chipfactory.neoforge.command;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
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
import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.neoforge.blockentity.DissolverBlockEntity;
import com.chipfactory.neoforge.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.RotationSegment;

import java.util.List;

/**
 * Builds an architectural Research Laboratory Hall ({@code /chipfactory lab}) showcasing
 * all 6 live recipe chains, electrical power buses, and thermal cooling bays.
 */
public final class LaboratoryBuilder {

    public record LabAnchor(
            BlockPos hallOrigin,
            BlockPos bay1IronLeader,
            BlockPos bay2SiliconLeader,
            BlockPos bay3SteelLeader,
            BlockPos bay4GoldCopperLeader,
            BlockPos bay5MallLeader,
            BlockPos bay6BakedLeader
    ) {}

    private LaboratoryBuilder() {}

    public static LabAnchor buildLaboratory(ServerLevel level, BlockPos origin) {
        int minX = -2, maxX = 28;
        int minZ = -2, maxZ = 20;

        // 1. Clear air & lay sleek Quartz / Diorite laboratory floor with recessed cyan light strips
        for (int dx = minX; dx <= maxX; dx++) {
            for (int dz = minZ; dz <= maxZ; dz++) {
                BlockPos floorPos = origin.offset(dx, -1, dz);
                boolean isBorder = (dx == minX || dx == maxX || dz == minZ || dz == maxZ);
                boolean isCenterCorridorLight = (dz == 8 || dz == 9) && (dx >= 0 && dx <= 26 && dx % 2 == 0);

                if (isCenterCorridorLight) {
                    level.setBlock(origin.offset(dx, -2, dz), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(floorPos, Blocks.CYAN_STAINED_GLASS.defaultBlockState(), Block.UPDATE_ALL);
                } else if (isBorder) {
                    level.setBlock(floorPos, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                } else {
                    boolean checker = ((dx + dz) & 1) == 0;
                    level.setBlock(floorPos, (checker ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE).defaultBlockState(), Block.UPDATE_ALL);
                }

                for (int dy = 0; dy <= 7; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }

        // 2. Back & Side Laboratory Walls (Quartz + Iron Pillars + Light-Blue Panoramic Glass + Sea Lanterns)
        for (int dx = minX; dx <= maxX; dx++) {
            boolean pillar = (dx % 6 == 0) || dx == minX || dx == maxX;
            for (int dy = 0; dy <= 4; dy++) {
                Block wallBlock;
                if (pillar) {
                    wallBlock = (dy == 2) ? Blocks.SEA_LANTERN : Blocks.IRON_BLOCK;
                } else if (dy == 0 || dy == 4) {
                    wallBlock = Blocks.SMOOTH_QUARTZ;
                } else {
                    wallBlock = Blocks.LIGHT_BLUE_STAINED_GLASS;
                }
                level.setBlock(origin.offset(dx, dy, minZ), wallBlock.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        for (int dz = minZ; dz <= maxZ; dz++) {
            boolean pillar = (dz % 5 == 0) || dz == minZ || dz == maxZ;
            for (int dy = 0; dy <= 4; dy++) {
                Block wallBlock = pillar ? Blocks.IRON_BLOCK : (dy == 0 || dy == 4 ? Blocks.SMOOTH_QUARTZ : Blocks.LIGHT_BLUE_STAINED_GLASS);
                level.setBlock(origin.offset(minX, dy, dz), wallBlock.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(origin.offset(maxX, dy, dz), wallBlock.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        // =========================================================================
        // NORTH WING (z = 1..5): BAYS 1, 2, 3
        // =========================================================================

        // BAY 1: Iron, Tailings Sifter & U=R*I Power Bus (x = 1..4, z = 1..2)
        BlockPos bay1 = origin.offset(2, 0, 1);
        BlockPos b1Leader = DemoSetupCommand.buildShowcase(level, origin.offset(2, 0, 1));
        layEquipmentPad(level, bay1, -1, 3, -1, 2);
        // Restore the north laboratory wall behind Bay 1 (DemoSetupCommand clears air around itself)
        for (int dx = minX; dx <= maxX; dx++) {
            boolean pillar = (dx % 6 == 0) || dx == minX || dx == maxX;
            for (int dy = 0; dy <= 4; dy++) {
                Block wallBlock = pillar ? ((dy == 2) ? Blocks.SEA_LANTERN : Blocks.IRON_BLOCK)
                        : ((dy == 0 || dy == 4) ? Blocks.SMOOTH_QUARTZ : Blocks.LIGHT_BLUE_STAINED_GLASS);
                level.setBlock(origin.offset(dx, dy, minZ), wallBlock.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        placeLabSign(level, origin.offset(2, 0, 4), "BAY 1: IRON LAB", "Lv0-2 Wash + Sifter", "12V Bus + 2 Ohm", "");

        // BAY 2: Silicon & Redstone Semiconductor Wafer Lab (x = 12..15, z = 1..2)
        BlockPos bay2 = origin.offset(13, 0, 1);
        layEquipmentPad(level, bay2, -1, 3, -1, 2);
        placeRectBoard(level, bay2, 2, 2);
        if (level.getBlockEntity(bay2) instanceof CircuitBoardBlockEntity be) {
            CircuitBoard b = buildSiliconSemiconductorBoard();
            b.port("in_silicate").buffer().insert(StandardAtoms.RAW_SILICATE, 1024);
            b.port("in_redstone").buffer().insert(StandardAtoms.RAW_REDSTONE, 1024);
            be.setBoardLayout(b);
        }
        placeDissolver(level, bay2.offset(-1, 0, 0), new ItemStack(Items.QUARTZ, 64));
        placeDissolver(level, bay2.offset(0, 0, -1), new ItemStack(Items.REDSTONE, 64));
        level.setBlock(bay2.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);
        placeLabSign(level, bay2.offset(0, 0, 3), "BAY 2: SILICON LAB", "Quartz + Redstone", "-> Micro-Circuits", "-> Circuit Boards!");

        // BAY 3: Carbon & Steel Metallurgy Lab (x = 21..24, z = 1..2)
        BlockPos bay3 = origin.offset(22, 0, 1);
        layEquipmentPad(level, bay3, -1, 3, -1, 2);
        placeRectBoard(level, bay3, 2, 2);
        if (level.getBlockEntity(bay3) instanceof CircuitBoardBlockEntity be) {
            CircuitBoard b = buildSteelMetallurgyBoard();
            b.port("in_iron").buffer().insert(StandardAtoms.RAW_IRON, 1024);
            b.port("in_carbon").buffer().insert(StandardAtoms.RAW_CARBON, 1024);
            be.setBoardLayout(b);
        }
        placeDissolver(level, bay3.offset(-1, 0, 0), new ItemStack(Items.RAW_IRON, 64));
        placeDissolver(level, bay3.offset(0, 0, -1), new ItemStack(Items.COAL, 64));
        level.setBlock(bay3.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);
        placeLabSign(level, bay3.offset(0, 0, 3), "BAY 3: STEEL LAB", "Coal + Raw Iron", "-> Alloy Fabricator", "-> Smelted Steel");

        // =========================================================================
        // SOUTH WING (z = 12..16): BAYS 4, 5, 6
        // =========================================================================

        // BAY 4: Gold & Copper Dual Refining Lab (x = 2..4, z = 13)
        BlockPos bay4 = origin.offset(2, 0, 13);
        layEquipmentPad(level, bay4, -1, 3, -1, 2);
        placeRectBoard(level, bay4, 2, 1);
        if (level.getBlockEntity(bay4) instanceof CircuitBoardBlockEntity be) {
            CircuitBoard b = buildGoldCopperBoard();
            b.port("in_gold").buffer().insert(StandardAtoms.RAW_GOLD, 1024);
            be.setBoardLayout(b);
        }
        placeDissolver(level, bay4.offset(-1, 0, 0), new ItemStack(Items.RAW_GOLD, 64));
        level.setBlock(bay4.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);
        placeLabSign(level, bay4.offset(0, 0, 2), "BAY 4: GOLD LAB", "Raw Gold -> Lv1 Wash", "-> Oven + Sifter", "-> Gold Ingots");

        // BAY 5: Component Mall Lab ("Factory builds the Factory") (x = 12..15, z = 13..14)
        BlockPos bay5 = origin.offset(13, 0, 13);
        layEquipmentPad(level, bay5, -1, 3, -1, 2);
        placeRectBoard(level, bay5, 2, 2);
        if (level.getBlockEntity(bay5) instanceof CircuitBoardBlockEntity be) {
            CircuitBoard b = buildComponentMallBoard();
            b.port("in_iron").buffer().insert(StandardAtoms.RAW_IRON, 1024);
            b.port("in_gold").buffer().insert(StandardAtoms.RAW_GOLD, 1024);
            be.setBoardLayout(b);
        }
        placeDissolver(level, bay5.offset(-1, 0, 0), new ItemStack(Items.RAW_IRON, 64));
        placeDissolver(level, bay5.offset(0, 0, -1), new ItemStack(Items.RAW_GOLD, 64));
        level.setBlock(bay5.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);
        placeLabSign(level, bay5.offset(0, 0, 3), "BAY 5: PART MALL", "Iron + Gold -> Fab", "24V Bus + 2 Ohm", "-> Washer Parts!");

        // BAY 6: Encased O(1) Baked Module + Thermal Heatsink & Water Cooling Bay (x = 22..24, z = 13..14)
        BlockPos bay6 = origin.offset(22, 0, 13);
        layEquipmentPad(level, bay6, -1, 3, -1, 2);
        placeRectBoard(level, bay6, 2, 2);
        if (level.getBlockEntity(bay6) instanceof CircuitBoardBlockEntity be) {
            CircuitBoard b = buildSiliconSemiconductorBoard();
            b.port("in_silicate").buffer().insert(StandardAtoms.RAW_SILICATE, 2048);
            b.port("in_redstone").buffer().insert(StandardAtoms.RAW_REDSTONE, 2048);
            be.setBoardLayout(b);
            be.toggleBake();
        }
        level.setBlock(bay6.offset(0, 0, -1), ModBlocks.HEATSINK.get().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(bay6.offset(1, 0, -1), ModBlocks.HEATSINK.get().defaultBlockState(), Block.UPDATE_ALL);
        // Recessed water cooling channel on the south edge
        level.setBlock(bay6.offset(0, -1, 2), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(bay6.offset(1, -1, 2), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        placeDissolver(level, bay6.offset(-1, 0, 0), new ItemStack(Items.QUARTZ, 64));
        level.setBlock(bay6.offset(2, 0, 0), ModBlocks.SOLIDIFIER.get().defaultBlockState(), Block.UPDATE_ALL);
        placeLabSign(level, bay6.offset(0, 0, 3), "BAY 6: BAKED O(1)", "Encased + Heatsinks", "+ Water Cooling", "Zero-TPS Runtime");

        return new LabAnchor(origin, b1Leader, bay2, bay3, bay4, bay5, bay6);
    }

    private static void layEquipmentPad(ServerLevel level, BlockPos base, int x0, int x1, int z0, int z1) {
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                level.setBlock(base.offset(dx, -1, dz), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private static void placeRectBoard(ServerLevel level, BlockPos origin, int w, int d) {
        for (int bx = 0; bx < w; bx++) {
            for (int bz = 0; bz < d; bz++) {
                level.setBlock(origin.offset(bx, 0, bz), ModBlocks.CIRCUIT_BOARD.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        CircuitBoardBlockEntity.rebuildMultiblockFrom(level, origin);
    }

    private static void placeDissolver(ServerLevel level, BlockPos pos, ItemStack stack) {
        level.setBlock(pos, ModBlocks.DISSOLVER.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof DissolverBlockEntity dBe) {
            dBe.itemHandler().setStackInSlot(0, stack);
        }
    }

    private static void placeLabSign(ServerLevel level, BlockPos pos, String l1, String l2, String l3, String l4) {
        level.setBlock(pos, Blocks.BIRCH_SIGN.defaultBlockState()
                .setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(Direction.SOUTH)), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            SignText text = new SignText()
                    .setColor(DyeColor.BLACK)
                    .setHasGlowingText(false)
                    .setMessage(0, Component.literal(l1))
                    .setMessage(1, Component.literal(l2))
                    .setMessage(2, Component.literal(l3))
                    .setMessage(3, Component.literal(l4));
            sign.setText(text, true);
        }
    }

    private static CircuitBoard buildSiliconSemiconductorBoard() {
        CircuitBoard b = new CircuitBoard(BlockFootprint.rect(2, 2));
        b.addPort(new EdgePort("in_silicate", new MicroPos(0, 4), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.RAW_SILICATE, 4096));
        b.addPort(new EdgePort("in_redstone", new MicroPos(4, 0), Direction2D.NORTH, EdgePort.Mode.INPUT, StandardAtoms.RAW_REDSTONE, 4096));
        b.addPort(new EdgePort("out_circuit", new MicroPos(15, 4), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.MICRO_CIRCUIT, 512));

        // Silicate lane: Washer Lv1 -> Oven -> Fabricator at (8,4)
        b.placeComponent(new MicroPos(0, 4), BeltComponent.tier2(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 4), BeltComponent.tier2(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 4), WasherComponent.level1(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 5), new TrashComponent());
        b.placeComponent(new MicroPos(3, 4), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 4), new OvenComponent(Direction2D.EAST));
        for (int x = 5; x <= 7; x++) {
            b.placeComponent(new MicroPos(x, 4), new BeltComponent(Direction2D.EAST));
        }

        // Redstone lane from North -> Washer Lv1 -> Fabricator at (8,4)
        b.placeComponent(new MicroPos(4, 0), BeltComponent.tier2(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(4, 1), WasherComponent.level1(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(3, 1), new TrashComponent());
        b.placeComponent(new MicroPos(4, 2), new BeltComponent(Direction2D.EAST));
        for (int x = 5; x <= 8; x++) {
            b.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }
        b.placeComponent(new MicroPos(8, 2), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(8, 3), new BeltComponent(Direction2D.SOUTH));

        // Fabricator -> East Output
        b.placeComponent(new MicroPos(8, 4), new FabricatorComponent(Direction2D.EAST, "chipfactory:micro_circuit"));
        for (int x = 9; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 4), new BeltComponent(Direction2D.EAST));
        }

        // 12V Power bus
        b.placePowerTile(new MicroPos(0, 1), PowerTile.source(12.0));
        b.placePowerTile(new MicroPos(1, 1), PowerTile.trace());
        b.placePowerTile(new MicroPos(2, 1), PowerTile.resistor(2.0));
        b.placePowerTile(new MicroPos(2, 2), PowerTile.trace());
        b.placePowerTile(new MicroPos(2, 3), PowerTile.trace());
        return b;
    }

    private static CircuitBoard buildSteelMetallurgyBoard() {
        CircuitBoard b = new CircuitBoard(BlockFootprint.rect(2, 2));
        b.addPort(new EdgePort("in_iron", new MicroPos(0, 4), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 4096));
        b.addPort(new EdgePort("in_carbon", new MicroPos(4, 0), Direction2D.NORTH, EdgePort.Mode.INPUT, StandardAtoms.RAW_CARBON, 4096));
        b.addPort(new EdgePort("out_steel", new MicroPos(15, 4), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_STEEL, 512));

        b.placeComponent(new MicroPos(0, 4), BeltComponent.tier2(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 4), WasherComponent.level1(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 5), new TrashComponent());
        for (int x = 2; x <= 7; x++) {
            b.placeComponent(new MicroPos(x, 4), new BeltComponent(Direction2D.EAST));
        }

        b.placeComponent(new MicroPos(4, 0), BeltComponent.tier2(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(4, 1), WasherComponent.level1(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(3, 1), new TrashComponent());
        for (int x = 4; x <= 8; x++) {
            b.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }
        b.placeComponent(new MicroPos(8, 2), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(8, 3), new BeltComponent(Direction2D.SOUTH));

        b.placeComponent(new MicroPos(8, 4), new FabricatorComponent(Direction2D.EAST, "chipfactory:raw_steel"));
        b.placeComponent(new MicroPos(9, 4), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(10, 4), new OvenComponent(Direction2D.EAST));
        for (int x = 11; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 4), new BeltComponent(Direction2D.EAST));
        }
        return b;
    }

    private static CircuitBoard buildGoldCopperBoard() {
        CircuitBoard b = new CircuitBoard(BlockFootprint.rect(2, 1));
        b.addPort(new EdgePort("in_gold", new MicroPos(0, 3), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.RAW_GOLD, 4096));
        b.addPort(new EdgePort("out_gold", new MicroPos(15, 3), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_GOLD, 512));

        b.placeComponent(new MicroPos(0, 3), BeltComponent.tier2(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 3), WasherComponent.level1(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 4), new SifterComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(1, 4), new TrashComponent());
        b.placeComponent(new MicroPos(2, 5), new TrashComponent());
        b.placeComponent(new MicroPos(3, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(4, 3), new OvenComponent(Direction2D.EAST));
        for (int x = 5; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 3), new BeltComponent(Direction2D.EAST));
        }
        return b;
    }

    private static CircuitBoard buildComponentMallBoard() {
        CircuitBoard b = new CircuitBoard(BlockFootprint.rect(2, 2));
        b.addPort(new EdgePort("in_iron", new MicroPos(0, 4), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 4096));
        b.addPort(new EdgePort("in_gold", new MicroPos(4, 0), Direction2D.NORTH, EdgePort.Mode.INPUT, StandardAtoms.RAW_GOLD, 4096));
        b.addPort(new EdgePort("out_part", new MicroPos(15, 4), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.TIER2_WASHER_PART, 256));

        b.placeComponent(new MicroPos(0, 4), BeltComponent.tier3(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 4), WasherComponent.level2(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 5), new TrashComponent());
        for (int x = 2; x <= 7; x++) {
            b.placeComponent(new MicroPos(x, 4), BeltComponent.tier2(Direction2D.EAST));
        }

        b.placeComponent(new MicroPos(4, 0), BeltComponent.tier3(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(4, 1), WasherComponent.level2(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(3, 1), new TrashComponent());
        for (int x = 4; x <= 8; x++) {
            b.placeComponent(new MicroPos(x, 2), BeltComponent.tier2(Direction2D.EAST));
        }
        b.placeComponent(new MicroPos(8, 2), new BeltComponent(Direction2D.SOUTH));
        b.placeComponent(new MicroPos(8, 3), new BeltComponent(Direction2D.SOUTH));

        b.placeComponent(new MicroPos(8, 4), new FabricatorComponent(Direction2D.EAST, "chipfactory:tier2_washer_part"));
        for (int x = 9; x <= 15; x++) {
            b.placeComponent(new MicroPos(x, 4), BeltComponent.tier2(Direction2D.EAST));
        }

        // 24V High-Voltage Bus
        b.placePowerTile(new MicroPos(0, 1), PowerTile.source(24.0));
        b.placePowerTile(new MicroPos(1, 1), PowerTile.trace());
        b.placePowerTile(new MicroPos(2, 1), PowerTile.resistor(2.0));
        b.placePowerTile(new MicroPos(2, 2), PowerTile.trace());
        b.placePowerTile(new MicroPos(2, 3), PowerTile.trace());
        return b;
    }
}
