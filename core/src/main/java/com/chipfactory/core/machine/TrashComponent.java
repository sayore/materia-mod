package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;

import java.util.Objects;

/**
 * Micro-Void / Slag Sink that destroys incoming atoms (such as unwanted tailings)
 * so production lines do not deadlock when waste is explicitly discarded.
 */
public final class TrashComponent implements MicroComponent {

    private final Direction2D facing;
    private long voidedCount = 0L;

    public TrashComponent(Direction2D facing) {
        this.facing = Objects.requireNonNull(facing, "facing");
    }

    public TrashComponent() {
        this(Direction2D.NORTH);
    }

    @Override
    public Type type() {
        return Type.TRASH;
    }

    @Override
    public Direction2D facing() {
        return facing;
    }

    public long voidedCount() {
        return voidedCount;
    }

    @Override
    public boolean tryInsert(AtomId atom, Direction2D fromSide) {
        Objects.requireNonNull(atom, "atom");
        voidedCount++;
        return true;
    }

    @Override
    public MicroComponent copyClean() {
        return new TrashComponent(facing);
    }
}
