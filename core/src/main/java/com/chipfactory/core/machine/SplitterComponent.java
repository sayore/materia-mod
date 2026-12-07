package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;

import java.util.Objects;

/**
 * Splits incoming atoms round-robin across forward / left / right exits,
 * or routes a filtered atom exclusively to {@code filterSide}.
 */
public final class SplitterComponent implements MicroComponent {

    private final Direction2D facing;
    private final AtomId filterAtom;
    private final Direction2D filterSide;
    private AtomId heldAtom;
    private int roundRobinCursor = 0;
    private boolean actedThisTick;

    public SplitterComponent(Direction2D facing) {
        this(facing, null, null);
    }

    public SplitterComponent(Direction2D facing, AtomId filterAtom, Direction2D filterSide) {
        this.facing = Objects.requireNonNull(facing, "facing");
        this.filterAtom = filterAtom;
        this.filterSide = filterSide;
    }

    @Override
    public Type type() {
        return Type.SPLITTER;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public AtomId filterAtom() {
        return filterAtom;
    }

    public Direction2D filterSide() {
        return filterSide;
    }

    public AtomId heldAtom() {
        return heldAtom;
    }

    /** Restores a held atom during deserialization / client sync. */
    public void setHeldAtom(AtomId atom) {
        this.heldAtom = atom;
    }

    public void resetTickFlag() {
        this.actedThisTick = false;
    }

    public boolean isReadyToOutput() {
        return heldAtom != null && !actedThisTick;
    }

    public Direction2D[] outputPriorityOrder() {
        if (heldAtom != null && filterAtom != null && filterSide != null) {
            if (filterAtom.equals(heldAtom)) {
                return new Direction2D[]{filterSide};
            }
            // Non-matching atoms avoid the dedicated filter side.
            Direction2D[] all = new Direction2D[]{facing, facing.rotateCW(), facing.rotateCCW()};
            Direction2D[] others = new Direction2D[2];
            int idx = 0;
            for (Direction2D d : all) {
                if (d != filterSide && idx < 2) {
                    others[idx++] = d;
                }
            }
            return others;
        }
        Direction2D[] sides = new Direction2D[]{facing, facing.rotateCW(), facing.rotateCCW()};
        Direction2D[] ordered = new Direction2D[3];
        for (int i = 0; i < 3; i++) {
            ordered[i] = sides[(roundRobinCursor + i) % 3];
        }
        return ordered;
    }

    public void markDispatched() {
        heldAtom = null;
        roundRobinCursor = (roundRobinCursor + 1) % 3;
        actedThisTick = true;
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        if (heldAtom != null) {
            return false;
        }
        if (fromSide != facing.opposite()) {
            return false;
        }
        heldAtom = Objects.requireNonNull(atom, "atom");
        actedThisTick = true;
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new SplitterComponent(facing, filterAtom, filterSide);
    }
}
