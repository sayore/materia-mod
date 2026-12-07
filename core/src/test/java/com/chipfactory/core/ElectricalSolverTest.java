package com.chipfactory.core;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.power.ElectricalSolution;
import com.chipfactory.core.power.ElectricalSolver;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.core.sim.BakedBoardRunner;
import com.chipfactory.core.sim.BakedProfile;
import com.chipfactory.core.sim.BoardBaker;
import com.chipfactory.core.sim.BoardSimulator;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ElectricalSolverTest {

    @Test
    void resistorCausesOhmsLawVoltageDropAndI2RHeat() {
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());
        // 12V Source at (0,0) -> Trace (1,0) -> 2 Ohm Resistor (2,0) -> Oven (3,0)
        board.placePowerTile(new MicroPos(0, 0), PowerTile.source(12.0));
        board.placePowerTile(new MicroPos(1, 0), PowerTile.trace());
        board.placePowerTile(new MicroPos(2, 0), PowerTile.resistor(2.0));
        board.placeComponent(new MicroPos(3, 0), new OvenComponent(Direction2D.EAST));

        ElectricalSolution sol = ElectricalSolver.solve(board);
        assertTrue(sol.hasPowerNetwork());
        assertEquals(12.0, sol.voltageAt(new MicroPos(0, 0)), 1e-6);

        double uLoad = sol.voltageAt(new MicroPos(3, 0));
        assertTrue(uLoad > 0.0 && uLoad < 12.0, "Voltage should drop across resistor, got " + uLoad);
        assertTrue(sol.heatAt(new MicroPos(2, 0)) > 0.0, "Resistor must dissipate I^2*R heat");
        assertTrue(sol.totalPowerWatts() > 0.0, "Total power P = U*I must be positive");

        // Higher resistor (10 Ohm) must drop load voltage further
        board.placePowerTile(new MicroPos(2, 0), PowerTile.resistor(10.0));
        ElectricalSolution solHighR = ElectricalSolver.solve(board);
        assertTrue(solHighR.voltageAt(new MicroPos(3, 0)) < uLoad,
                "10 Ohm resistor must drop load voltage more than 2 Ohm resistor");
    }

    @Test
    void boardBakerCertifiesSolvedPowerAndHeat() {
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());
        board.addPort(new EdgePort("in", new MicroPos(0, 2), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.PURIFIED_IRON, 512));
        board.addPort(new EdgePort("out", new MicroPos(7, 2), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));

        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 2; x <= 7; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }

        board.placePowerTile(new MicroPos(1, 0), PowerTile.source(12.0));
        board.placePowerTile(new MicroPos(1, 1), PowerTile.resistor(2.0));

        BakedProfile profile = BoardBaker.bake(
                board,
                CoreRecipeBook.createDefault(),
                Map.of("in", StandardAtoms.PURIFIED_IRON),
                BoardBaker.BakeConfig.DEFAULT
        );

        assertTrue(profile.averageFePerTick() > 0.0);
        assertTrue(profile.heatPerTick() > 0.0);
    }

    @Test
    void cycleTileConfigCyclesResistorSourceSplitterAndFabricator() {
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());

        MicroPos resPos = new MicroPos(0, 0);
        board.placePowerTile(resPos, PowerTile.resistor(1.0));
        board.cycleTileConfig(resPos);
        assertEquals(2.0, board.powerTileAt(resPos).value(), 1e-6);
        board.cycleTileConfig(resPos);
        assertEquals(5.0, board.powerTileAt(resPos).value(), 1e-6);
        board.cycleTileConfig(resPos);
        assertEquals(10.0, board.powerTileAt(resPos).value(), 1e-6);
        board.cycleTileConfig(resPos);
        assertEquals(1.0, board.powerTileAt(resPos).value(), 1e-6);

        MicroPos srcPos = new MicroPos(1, 0);
        board.placePowerTile(srcPos, PowerTile.source(5.0));
        board.cycleTileConfig(srcPos);
        assertEquals(12.0, board.powerTileAt(srcPos).value(), 1e-6);
        board.cycleTileConfig(srcPos);
        assertEquals(24.0, board.powerTileAt(srcPos).value(), 1e-6);
        board.cycleTileConfig(srcPos);
        assertEquals(5.0, board.powerTileAt(srcPos).value(), 1e-6);

        MicroPos splitPos = new MicroPos(2, 0);
        board.placeComponent(splitPos, new SplitterComponent(Direction2D.EAST));
        board.cycleTileConfig(splitPos);
        SplitterComponent s1 = (SplitterComponent) board.componentAt(splitPos);
        assertEquals(StandardAtoms.RAW_IRON, s1.filterAtom());
        assertEquals(Direction2D.NORTH, s1.filterSide());

        MicroPos fabPos = new MicroPos(3, 0);
        board.placeComponent(fabPos, new FabricatorComponent(Direction2D.EAST, "chipfactory:tier1_washer_part"));
        board.cycleTileConfig(fabPos);
        assertEquals("chipfactory:tier2_washer_part", ((FabricatorComponent) board.componentAt(fabPos)).recipeId());
        board.cycleTileConfig(fabPos);
        assertEquals("chipfactory:raw_steel", ((FabricatorComponent) board.componentAt(fabPos)).recipeId());
        board.cycleTileConfig(fabPos);
        assertEquals("chipfactory:micro_circuit", ((FabricatorComponent) board.componentAt(fabPos)).recipeId());
        board.cycleTileConfig(fabPos);
        assertEquals("chipfactory:tier1_washer_part", ((FabricatorComponent) board.componentAt(fabPos)).recipeId());
    }

    @Test
    void bakedBoardRunnerExternalThrottleHalvesThroughput() {
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());
        board.addPort(new EdgePort("in", new MicroPos(0, 2), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.PURIFIED_IRON, 512));
        board.addPort(new EdgePort("out", new MicroPos(7, 2), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));
        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 2; x <= 7; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }

        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        BakedProfile profile = BoardBaker.bake(board, recipes, Map.of("in", StandardAtoms.PURIFIED_IRON), BoardBaker.BakeConfig.DEFAULT);
        board.setBaked(profile);

        board.port("in").buffer().insert(StandardAtoms.PURIFIED_IRON, 200L);
        BakedBoardRunner fullRunner = new BakedBoardRunner();
        for (int i = 0; i < 40; i++) {
            fullRunner.tick(board, 1.0);
        }
        long fullOut = board.port("out").buffer().amountOf(StandardAtoms.SMELTED_IRON);

        board.port("out").buffer().extract(StandardAtoms.SMELTED_IRON, fullOut);
        board.port("in").buffer().insert(StandardAtoms.PURIFIED_IRON, 200L);
        BakedBoardRunner halfRunner = new BakedBoardRunner();
        for (int i = 0; i < 40; i++) {
            halfRunner.tick(board, 0.5);
        }
        long halfOut = board.port("out").buffer().amountOf(StandardAtoms.SMELTED_IRON);

        assertTrue(fullOut > 0, "Full speed should produce output");
        assertEquals(fullOut / 2, halfOut, 1, "0.5x external throttle should halve throughput");
    }

    @Test
    void boardSimulatorBrownoutProcessesSlowerThanNominal() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();

        long nominalOut = runOvenBoard(recipes, 12.0, 0.05, 80);
        long brownoutOut = runOvenBoard(recipes, 12.0, 20.0, 80);

        assertTrue(nominalOut > 0, "Nominal board should produce output");
        assertTrue(brownoutOut < nominalOut,
                "Brownout board (" + brownoutOut + ") should process slower than nominal (" + nominalOut + ")");
    }

    private static long runOvenBoard(CoreRecipeBook recipes, double volts, double resistorOhms, int ticks) {
        CircuitBoard board = new CircuitBoard(BlockFootprint.single());
        board.addPort(new EdgePort("in", new MicroPos(0, 2), Direction2D.WEST, EdgePort.Mode.INPUT, StandardAtoms.PURIFIED_IRON, 512));
        board.addPort(new EdgePort("out", new MicroPos(7, 2), Direction2D.EAST, EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));
        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 2; x <= 7; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }
        board.placePowerTile(new MicroPos(1, 0), PowerTile.source(volts));
        board.placePowerTile(new MicroPos(1, 1), PowerTile.resistor(resistorOhms));

        board.port("in").buffer().insert(StandardAtoms.PURIFIED_IRON, 100L);
        for (int i = 0; i < ticks; i++) {
            BoardSimulator.tick(board, recipes);
        }
        return board.port("out").buffer().amountOf(StandardAtoms.SMELTED_IRON);
    }
}
