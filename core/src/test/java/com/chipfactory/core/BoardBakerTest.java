package com.chipfactory.core;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.core.sim.BakedBoardRunner;
import com.chipfactory.core.sim.BakedProfile;
import com.chipfactory.core.sim.BoardBaker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BoardBakerTest {

    /**
     * Builds an L-shaped 3-block board:
     *   [INPUT_WEST (0,2)] -> Belt -> Level 0 Washer (1% yield)
     *        ├── Primary (EAST) -> Belt -> Oven -> Belt -> ... -> [OUTPUT_INGOT (15,2)]
     *        └── Tailings (SOUTH) -> Belt -> (Trash OR [OUTPUT_TAILINGS (2,15)])
     */
    private CircuitBoard createLShapedIronLine(boolean voidTailings) {
        BlockFootprint lShape = BlockFootprint.of(List.of(
                new BlockPos2D(0, 0),
                new BlockPos2D(1, 0),
                new BlockPos2D(0, 1)
        ));
        CircuitBoard board = new CircuitBoard(lShape);

        // Input port on west edge of block (0,0)
        board.addPort(new EdgePort("in_raw_iron", new MicroPos(0, 2), Direction2D.WEST,
                EdgePort.Mode.INPUT, StandardAtoms.RAW_IRON, 2048));
        // Output port on east edge of block (1,0)
        board.addPort(new EdgePort("out_smelted_iron", new MicroPos(15, 2), Direction2D.EAST,
                EdgePort.Mode.OUTPUT, StandardAtoms.SMELTED_IRON, 512));

        // Belt into Washer
        board.placeComponent(new MicroPos(0, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(1, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(2, 2), WasherComponent.level0(Direction2D.EAST));

        // Primary iron line across block boundary (7,2) -> (8,2) seamlessly!
        board.placeComponent(new MicroPos(3, 2), new BeltComponent(Direction2D.EAST));
        board.placeComponent(new MicroPos(4, 2), new OvenComponent(Direction2D.EAST));
        for (int x = 5; x <= 15; x++) {
            board.placeComponent(new MicroPos(x, 2), new BeltComponent(Direction2D.EAST));
        }

        // Tailings line goes SOUTH into the lower leg of the L-board (block (0,1))
        if (voidTailings) {
            board.placeComponent(new MicroPos(2, 3), new BeltComponent(Direction2D.SOUTH));
            board.placeComponent(new MicroPos(2, 4), new TrashComponent());
        } else {
            board.addPort(new EdgePort("out_tailings", new MicroPos(2, 15), Direction2D.SOUTH,
                    EdgePort.Mode.OUTPUT, StandardAtoms.IRON_TAILINGS, 2048));
            for (int z = 3; z <= 15; z++) {
                board.placeComponent(new MicroPos(2, z), new BeltComponent(Direction2D.SOUTH));
            }
        }

        return board;
    }

    @Test
    void bakingLShapedBoardMatchesExact1PercentSteadyStateRate() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        CircuitBoard board = createLShapedIronLine(true);

        BakedProfile profile = BoardBaker.bake(
                board,
                recipes,
                Map.of("in_raw_iron", StandardAtoms.RAW_IRON),
                BoardBaker.BakeConfig.DEFAULT
        );

        double rawInRate = profile.inputRatesPerTick().get("in_raw_iron").get(StandardAtoms.RAW_IRON);
        double ironOutRate = profile.outputRatesPerTick().get("out_smelted_iron").get(StandardAtoms.SMELTED_IRON);

        // 1 raw_iron/tick enters the Level 0 Washer -> 0.01 smelted_iron/tick exits!
        assertEquals(1.0, rawInRate, 0.02, "Input belt should feed ~1 raw_iron/tick");
        assertEquals(0.01, ironOutRate, 0.001, "Level 0 Washer (1%) + Oven should produce ~0.01 smelted_iron/tick");

        // Now run the board in BAKED O(1) mode with 256 raw_iron atoms!
        board.setBaked(profile);
        BakedBoardRunner runner = new BakedBoardRunner();
        board.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 256);

        for (int t = 0; t < 400; t++) {
            runner.tick(board);
        }

        assertEquals(0L, board.port("in_raw_iron").buffer().amountOf(StandardAtoms.RAW_IRON));
        long ingots = board.port("out_smelted_iron").buffer().amountOf(StandardAtoms.SMELTED_IRON);
        assertTrue(ingots >= 2 && ingots <= 3, "256 raw_iron baked should yield 2~3 smelted_iron, got " + ingots);
    }

    @Test
    void bakedBoardStallsWhenBlockingTailingsPortFillsUp() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        CircuitBoard board = createLShapedIronLine(false);

        BakedProfile profile = BoardBaker.bake(
                board,
                recipes,
                Map.of("in_raw_iron", StandardAtoms.RAW_IRON),
                BoardBaker.BakeConfig.DEFAULT
        );

        assertTrue(profile.blockingOutputPorts().contains("out_tailings"),
                "Tailings port must be certified as blocking when not voided");

        board.setBaked(profile);
        BakedBoardRunner runner = new BakedBoardRunner();

        // Fill tailings output port completely to simulate a full waste container
        var tailingsBuf = board.port("out_tailings").buffer();
        tailingsBuf.insert(StandardAtoms.IRON_TAILINGS, tailingsBuf.freeSpace());
        board.port("in_raw_iron").buffer().insert(StandardAtoms.RAW_IRON, 256);

        for (int t = 0; t < 100; t++) {
            runner.tick(board);
        }

        assertTrue(runner.isStalled(), "Baked board must stall when blocking tailings port is full");
        assertEquals(256L, board.port("in_raw_iron").buffer().amountOf(StandardAtoms.RAW_IRON),
                "No inputs should be consumed while stalled");
    }
}
