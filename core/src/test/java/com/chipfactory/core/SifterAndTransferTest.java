package com.chipfactory.core;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BeltTopology;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.core.sim.BakedProfile;
import com.chipfactory.core.sim.BoardBaker;
import com.chipfactory.core.sim.BoardSimulator;
import com.chipfactory.core.sim.BoardTransfer;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SifterAndTransferTest {

    @Test
    void sifterExtractsDeterministicPrimaryIronAndTraceGoldFromIronTailings() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        SifterComponent sifter = new SifterComponent(Direction2D.EAST);
        assertEquals(MicroComponent.Type.SIFTER, sifter.type());
        assertEquals(Direction2D.EAST, sifter.primaryOutputSide());
        assertEquals(Direction2D.SOUTH, sifter.traceOutputSide());

        // Rejects wrong input side
        assertFalse(sifter.tryInsert(StandardAtoms.IRON_TAILINGS, Direction2D.NORTH));
        assertFalse(sifter.tryInsert(StandardAtoms.IRON_TAILINGS, Direction2D.EAST));

        int primaryIron = 0;
        int traceGold = 0;

        // 200 iron_tailings -> 200 * 0.02 = 4 purified_iron, 200 * 0.015 = 3 purified_gold
        for (int i = 0; i < 200; i++) {
            assertTrue(sifter.tryInsert(StandardAtoms.IRON_TAILINGS, Direction2D.WEST));
            sifter.tick(recipes);
            while (!sifter.primaryOut().isEmpty()) {
                assertEquals(StandardAtoms.PURIFIED_IRON, sifter.primaryOut().poll());
                primaryIron++;
            }
            while (!sifter.traceOut().isEmpty()) {
                assertEquals(StandardAtoms.PURIFIED_GOLD, sifter.traceOut().poll());
                traceGold++;
            }
        }

        assertEquals(4, primaryIron, "200 iron_tailings at 2% should yield exactly 4 purified_iron");
        assertEquals(3, traceGold, "200 iron_tailings at 1.5% should yield exactly 3 purified_gold");
        assertEquals(0.0, sifter.primaryCarryover(StandardAtoms.IRON_TAILINGS), 1e-9);
        assertEquals(0.0, sifter.traceCarryover(StandardAtoms.IRON_TAILINGS), 1e-9);
    }

    @Test
    void sifterIntegratesWithBoardSimulatorAndBeltTopology() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());

        board.addPort(new EdgePort("in_tailings", new MicroPos(0, 2), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.IRON_TAILINGS, 512));
        board.addPort(new EdgePort("out_iron", new MicroPos(7, 2), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.PURIFIED_IRON, 512));
        board.addPort(new EdgePort("out_gold", new MicroPos(2, 7), Direction2D.SOUTH,
                EdgePort.Mode.OUTPUT, StandardAtoms.PURIFIED_GOLD, 512));

        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(2, 2), new SifterComponent(Direction2D.EAST));

        for (int x = 3; x <= 7; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }
        for (int z = 3; z <= 7; z++) {
            board.placeComponent(new MicroPos(2, z), new BeltComponent(Direction2D.SOUTH));
        }

        // Verify BeltTopology recognizes Sifter trace output (SOUTH) feeding a belt turning EAST
        CircuitBoard curveCheck = new CircuitBoard(BlockFootprint.single());
        curveCheck.placeComponent(new MicroPos(2, 2), new SifterComponent(Direction2D.EAST));
        curveCheck.placeComponent(new MicroPos(2, 3), new BeltComponent(Direction2D.EAST));
        assertEquals(BeltTopology.BeltShape.CURVE_FROM_LEFT,
                BeltTopology.resolveBeltShape(curveCheck, new MicroPos(2, 3), Direction2D.EAST));

        board.port("in_tailings").buffer().insert(StandardAtoms.IRON_TAILINGS, 200);
        for (int t = 0; t < 250; t++) {
            BoardSimulator.tick(board, recipes);
        }

        assertEquals(4L, board.port("out_iron").buffer().amountOf(StandardAtoms.PURIFIED_IRON));
        assertEquals(3L, board.port("out_gold").buffer().amountOf(StandardAtoms.PURIFIED_GOLD));
    }

    @Test
    void boardTransferRespectsFiltersAndCapacitiesBetweenTwoBoards() {
        CircuitBoard boardA = new CircuitBoard(BlockFootprint.single());
        CircuitBoard boardB = new CircuitBoard(BlockFootprint.single());

        EdgePort outA = new EdgePort("a_out", new MicroPos(7, 2), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, null, 256);
        EdgePort inB = new EdgePort("b_in", new MicroPos(0, 2), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.PURIFIED_IRON, 30);

        boardA.addPort(outA);
        boardB.addPort(inB);

        outA.buffer().insert(StandardAtoms.IRON_TAILINGS, 50);
        outA.buffer().insert(StandardAtoms.PURIFIED_IRON, 50);

        long moved = BoardTransfer.transfer(outA, inB, 100);
        assertEquals(30L, moved, "Should transfer up to target buffer capacity (30) of accepted atom only");
        assertEquals(30L, inB.buffer().amountOf(StandardAtoms.PURIFIED_IRON));
        assertEquals(0L, inB.buffer().amountOf(StandardAtoms.IRON_TAILINGS));
        assertEquals(20L, outA.buffer().amountOf(StandardAtoms.PURIFIED_IRON));
        assertEquals(50L, outA.buffer().amountOf(StandardAtoms.IRON_TAILINGS));

        // Target is full -> subsequent transfer moves 0
        assertEquals(0L, BoardTransfer.transfer(outA, inB, 10));
    }

    @Test
    void bakedProfileCertifiesFePerTickAndThermalHeat() {
        // Backwards-compatible 5-arg constructor defaults FE/t and heat/t to 0.0
        BakedProfile legacy = new BakedProfile(Map.of(), Map.of(), Set.of(), 100, 500);
        assertEquals(0.0, legacy.averageFePerTick(), 1e-9);
        assertEquals(0.0, legacy.heatPerTick(), 1e-9);

        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());

        board.addPort(new EdgePort("in_raw", new MicroPos(0, 2), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 2048));
        board.addPort(new EdgePort("out_smelted", new MicroPos(7, 2), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));

        // Washer Lv0 (4 FE/t) + Oven (16 FE/t) + Sifter (12 FE/t) = 32 FE/t at 100% utilization
        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), WasherComponent.level0(Direction2D.EAST));
        board.placeComponent(new MicroPos(2, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(3, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 4; x <= 7; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }

        // Route tailings SOUTH into Sifter -> Trash
        board.placeComponent(new MicroPos(1, 3), new BeltComponent(Direction2D.SOUTH));
        board.placeComponent(new MicroPos(1, 4), new SifterComponent(Direction2D.SOUTH));
        board.placeComponent(new MicroPos(1, 5), new TrashComponent());
        board.placeComponent(new MicroPos(0, 4), new TrashComponent());

        BakedProfile profile = BoardBaker.bake(
                board,
                recipes,
                Map.of("in_raw", StandardAtoms.RAW_IRON),
                BoardBaker.BakeConfig.DEFAULT
        );

        assertEquals(32.0, profile.averageFePerTick(), 1.0,
                "Active Washer Lv0 (4) + Oven (16) + Sifter (12) should certify ~32 FE/t");
        assertEquals(profile.averageFePerTick() * 0.25, profile.heatPerTick(), 1e-9,
                "Heat per tick must equal 0.25 * averageFePerTick");
    }

    @Test
    void beltSpeedTiersExposeTierAndMovesPerTick() {
        BeltComponent def = new BeltComponent(Direction2D.EAST);
        BeltComponent t1 = BeltComponent.tier1(Direction2D.EAST);
        BeltComponent t2 = BeltComponent.tier2(Direction2D.EAST);
        BeltComponent t3 = BeltComponent.tier3(Direction2D.EAST);

        assertEquals(1, def.tier());
        assertEquals(1, def.movesPerTick());
        assertEquals(1, t1.tier());
        assertEquals(1, t1.movesPerTick());
        assertEquals(2, t2.tier());
        assertEquals(2, t2.movesPerTick());
        assertEquals(3, t3.tier());
        assertEquals(3, t3.movesPerTick());

        // Verify copyClean preserves tier
        BeltComponent t3Copy = (BeltComponent) t3.copyClean();
        assertEquals(3, t3Copy.tier());
        assertEquals(3, t3Copy.movesPerTick());
    }
}
