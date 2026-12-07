package com.chipfactory.core.machine;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.Direction2D;

/**
 * A single micro-tile placed on a {@link com.chipfactory.core.board.CircuitBoard}.
 */
public interface MicroComponent {

    enum Type {
        BELT,
        UNDERGROUND_BELT,
        SPLITTER,
        WASHER,
        OVEN,
        FABRICATOR,
        SIFTER,
        TRASH
    }

    Type type();

    Direction2D facing();

    /**
     * Attempts to insert a single atom arriving from {@code fromSide} (the direction of the source neighbor).
     */
    boolean tryInsert(AtomId atom, Direction2D fromSide);

    /**
     * Creates a fresh copy with reset runtime state for headless burn-in baking.
     */
    MicroComponent copyClean();
}
