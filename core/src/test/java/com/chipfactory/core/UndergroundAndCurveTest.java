package com.chipfactory.core;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.BeltTopology;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.recipe.CoreRecipeBook;
import com.chipfactory.core.sim.BoardSimulator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UndergroundAndCurveTest {

    @Test
    void undergroundBeltCrossesPerpendicularBeltCleanly() {
        CircuitBoard b = new CircuitBoard(BlockFootprint.single());
        b.addPort(new EdgePort("in_iron", new MicroPos(0, 3), Direction2D.WEST, EdgePort.Mode.INPUT));
        b.addPort(new EdgePort("out_iron", new MicroPos(7, 3), Direction2D.EAST, EdgePort.Mode.OUTPUT));
        b.addPort(new EdgePort("in_gold", new MicroPos(3, 0), Direction2D.NORTH, EdgePort.Mode.INPUT));
        b.addPort(new EdgePort("out_gold", new MicroPos(3, 7), Direction2D.SOUTH, EdgePort.Mode.OUTPUT));

        // Horizontal iron line dives underground at (2,3) -> exits at (5,3)
        b.placeComponent(new MicroPos(0, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(1, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 3), UndergroundBeltComponent.entrance(Direction2D.EAST));
        b.placeComponent(new MicroPos(5, 3), UndergroundBeltComponent.exit(Direction2D.EAST));
        b.placeComponent(new MicroPos(6, 3), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(7, 3), new BeltComponent(Direction2D.EAST));

        // Vertical gold line passes straight over (3,3) without collision!
        for (int z = 0; z <= 7; z++) {
            b.placeComponent(new MicroPos(3, z), new BeltComponent(Direction2D.SOUTH));
        }

        b.port("in_iron").buffer().insert(StandardAtoms.RAW_IRON, 10);
        b.port("in_gold").buffer().insert(StandardAtoms.RAW_GOLD, 10);

        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        for (int t = 0; t < 40; t++) {
            BoardSimulator.tick(b, recipes);
        }

        assertEquals(10L, b.port("out_iron").buffer().amountOf(StandardAtoms.RAW_IRON));
        assertEquals(10L, b.port("out_gold").buffer().amountOf(StandardAtoms.RAW_GOLD));
    }

    @Test
    void beltTopologyDetects90DegreeLeftAndRightCurves() {
        CircuitBoard b = new CircuitBoard(BlockFootprint.single());
        // Belt going EAST into corner at (2,2) which turns SOUTH
        b.placeComponent(new MicroPos(1, 2), new BeltComponent(Direction2D.EAST));
        b.placeComponent(new MicroPos(2, 2), new BeltComponent(Direction2D.SOUTH));
        // Belt going SOUTH into corner at (2,3) which turns EAST
        b.placeComponent(new MicroPos(2, 3), new BeltComponent(Direction2D.EAST));

        // At (2,2) facing SOUTH: EAST-flowing neighbor is on WEST = SOUTH.rotateCW() -> CURVE_FROM_RIGHT
        assertEquals(BeltTopology.BeltShape.CURVE_FROM_RIGHT,
                BeltTopology.resolveBeltShape(b, new MicroPos(2, 2), Direction2D.SOUTH));
        // At (2,3) facing EAST: SOUTH-flowing neighbor is on NORTH = EAST.rotateCCW() -> CURVE_FROM_LEFT
        assertEquals(BeltTopology.BeltShape.CURVE_FROM_LEFT,
                BeltTopology.resolveBeltShape(b, new MicroPos(2, 3), Direction2D.EAST));
    }
}
