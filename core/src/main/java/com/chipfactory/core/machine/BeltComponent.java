package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;

import java.util.Objects;

/**
 * Factorio-style directional micro-belt holding at most 1 atom per micro-tile.
 */
public final class BeltComponent implements MicroComponent {

    private final Direction2D facing;
    private final int ticksPerTile;
    private final int tier;
    private AtomId heldAtom;
    private int progress;
    private boolean actedThisTick;

    public BeltComponent(Direction2D facing, int ticksPerTile, int tier) {
        this.facing = Objects.requireNonNull(facing, "facing");
        if (ticksPerTile <= 0) {
            throw new IllegalArgumentException("ticksPerTile must be > 0");
        }
        if (tier < 1 || tier > 3) {
            throw new IllegalArgumentException("tier must be in [1, 3]");
        }
        this.ticksPerTile = ticksPerTile;
        this.tier = tier;
    }

    public BeltComponent(Direction2D facing, int ticksPerTile) {
        this(facing, ticksPerTile, 1);
    }

    public BeltComponent(Direction2D facing) {
        this(facing, 1, 1);
    }

    public static BeltComponent tier1(Direction2D facing) {
        return new BeltComponent(facing, 1, 1);
    }

    public static BeltComponent tier2(Direction2D facing) {
        return new BeltComponent(facing, 1, 2);
    }

    public static BeltComponent tier3(Direction2D facing) {
        return new BeltComponent(facing, 1, 3);
    }

    @Override
    public Type type() {
        return Type.BELT;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public int ticksPerTile() {
        return ticksPerTile;
    }

    public int tier() {
        return tier;
    }

    public int movesPerTick() {
        return tier;
    }

    public AtomId heldAtom() {
        return heldAtom;
    }

    /** Restores a held atom during deserialization / client sync. */
    public void setHeldAtom(AtomId atom) {
        this.heldAtom = atom;
    }

    public boolean isEmpty() {
        return heldAtom == null;
    }

    public boolean actedThisTick() {
        return actedThisTick;
    }

    public void resetTickFlag() {
        this.actedThisTick = false;
    }

    public void advanceProgress() {
        if (heldAtom != null && !actedThisTick) {
            progress++;
        }
    }

    public boolean isReadyToOutput() {
        return heldAtom != null && !actedThisTick && progress >= ticksPerTile;
    }

    public AtomId takeAtom() {
        AtomId out = heldAtom;
        heldAtom = null;
        progress = 0;
        actedThisTick = true;
        return out;
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        Objects.requireNonNull(atom, "atom");
        if (heldAtom != null) {
            return false;
        }
        // Reject items trying to enter backwards from the belt's output face.
        if (fromSide == facing) {
            return false;
        }
        heldAtom = atom;
        progress = 0;
        actedThisTick = true;
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new BeltComponent(facing, ticksPerTile, tier);
    }
}
