package com.chipfactory.core.board;

import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.machine.WasherComponent;

/**
 * Resolves Factorio-style 90-degree belt curves and underground belt pairings from board topology.
 * Shared by both the 3D Diorama Renderer and the 2D Board Editor UI.
 */
public final class BeltTopology {

    public enum BeltShape {
        STRAIGHT,
        /** Belt curves 90 degrees from its left side ({@code facing.rotateCCW()}) into {@code facing}. */
        CURVE_FROM_LEFT,
        /** Belt curves 90 degrees from its right side ({@code facing.rotateCW()}) into {@code facing}. */
        CURVE_FROM_RIGHT
    }

    private BeltTopology() {}

    public static BeltShape resolveBeltShape(CircuitBoard board, MicroPos pos, Direction2D facing) {
        boolean fromBack = feedsInto(board, pos, facing.opposite());
        if (fromBack) {
            return BeltShape.STRAIGHT;
        }
        boolean fromLeft = feedsInto(board, pos, facing.rotateCCW());
        boolean fromRight = feedsInto(board, pos, facing.rotateCW());
        if (fromLeft && !fromRight) {
            return BeltShape.CURVE_FROM_LEFT;
        }
        if (fromRight && !fromLeft) {
            return BeltShape.CURVE_FROM_RIGHT;
        }
        return BeltShape.STRAIGHT;
    }

    /**
     * Returns true if the neighbor at {@code pos.offset(side)} (or an INPUT EdgePort on {@code side})
     * outputs atoms directly into {@code pos}.
     */
    private static boolean feedsInto(CircuitBoard board, MicroPos pos, Direction2D side) {
        // Check INPUT EdgePort on this exact outer edge
        for (EdgePort port : board.ports().values()) {
            if (port.mode() == EdgePort.Mode.INPUT
                    && port.microPos().equals(pos)
                    && port.outerSide() == side) {
                return true;
            }
        }

        MicroPos neighborPos = pos.offset(side);
        MicroComponent neighbor = board.componentAt(neighborPos);
        if (neighbor == null) {
            return false;
        }
        Direction2D neededOutputDir = side.opposite();
        if (neighbor instanceof BeltComponent belt) {
            return belt.facing() == neededOutputDir;
        }
        if (neighbor instanceof UndergroundBeltComponent ug) {
            return ug.mode() == UndergroundBeltComponent.Mode.EXIT && ug.facing() == neededOutputDir;
        }
        if (neighbor instanceof OvenComponent oven) {
            return oven.facing() == neededOutputDir;
        }
        if (neighbor instanceof FabricatorComponent fab) {
            return fab.facing() == neededOutputDir;
        }
        if (neighbor instanceof SplitterComponent splitter) {
            return splitter.facing() == neededOutputDir
                    || splitter.facing().rotateCW() == neededOutputDir
                    || splitter.facing().rotateCCW() == neededOutputDir;
        }
        if (neighbor instanceof WasherComponent washer) {
            return washer.primaryOutputSide() == neededOutputDir
                    || washer.tailingsOutputSide() == neededOutputDir
                    || washer.traceOutputSide() == neededOutputDir;
        }
        if (neighbor instanceof SifterComponent sifter) {
            return sifter.primaryOutputSide() == neededOutputDir
                    || sifter.traceOutputSide() == neededOutputDir;
        }
        return false;
    }

    /**
     * Finds the paired EXIT position for an underground belt ENTRANCE, or null if unpaired.
     */
    public static MicroPos findPairedExit(CircuitBoard board, MicroPos entrancePos, Direction2D facing) {
        MicroPos cursor = entrancePos;
        for (int dist = 1; dist <= UndergroundBeltComponent.MAX_SPAN + 1; dist++) {
            cursor = cursor.offset(facing);
            if (!board.footprint().containsMicro(cursor)) {
                return null;
            }
            MicroComponent c = board.componentAt(cursor);
            if (c instanceof UndergroundBeltComponent ug && ug.facing() == facing) {
                if (ug.mode() == UndergroundBeltComponent.Mode.EXIT) {
                    return cursor;
                }
                // Another same-direction entrance blocks pairing
                return null;
            }
        }
        return null;
    }
}
