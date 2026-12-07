package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;

import java.util.Objects;

/**
 * Factorio-style Underground Belt pair ({@link Mode#ENTRANCE} -> {@link Mode#EXIT})
 * allowing atom lanes to cross cleanly underneath other belts or machines up to {@link #MAX_SPAN} tiles apart.
 */
public final class UndergroundBeltComponent implements MicroComponent {

    public static final int MAX_SPAN = 5;

    public enum Mode {
        ENTRANCE,
        EXIT
    }

    private final Direction2D facing;
    private final Mode mode;
    private AtomId heldAtom;
    private boolean actedThisTick;

    public UndergroundBeltComponent(Direction2D facing, Mode mode) {
        this.facing = Objects.requireNonNull(facing, "facing");
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    public static UndergroundBeltComponent entrance(Direction2D facing) {
        return new UndergroundBeltComponent(facing, Mode.ENTRANCE);
    }

    public static UndergroundBeltComponent exit(Direction2D facing) {
        return new UndergroundBeltComponent(facing, Mode.EXIT);
    }

    @Override
    public Type type() {
        return Type.UNDERGROUND_BELT;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public Mode mode() {
        return mode;
    }

    public AtomId heldAtom() {
        return heldAtom;
    }

    public void setHeldAtom(AtomId atom) {
        this.heldAtom = atom;
    }

    public void resetTickFlag() {
        this.actedThisTick = false;
    }

    public boolean isReadyToOutput() {
        return heldAtom != null && !actedThisTick;
    }

    public AtomId takeAtom() {
        AtomId out = heldAtom;
        heldAtom = null;
        actedThisTick = true;
        return out;
    }

    /**
     * Receives an atom arriving from a paired underground ENTRANCE.
     */
    public boolean receiveFromUnderground(AtomId atom) {
        if (mode != Mode.EXIT || heldAtom != null) {
            return false;
        }
        heldAtom = Objects.requireNonNull(atom, "atom");
        actedThisTick = true;
        return true;
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        if (mode != Mode.ENTRANCE || heldAtom != null) {
            return false;
        }
        // Entrance hood blocks the front (facing) side; accepts from back or sides
        if (fromSide == facing) {
            return false;
        }
        heldAtom = Objects.requireNonNull(atom, "atom");
        actedThisTick = true;
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new UndergroundBeltComponent(facing, mode);
    }
}
