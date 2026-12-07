package com.chipfactory.core.board;

/**
 * Operational mode of a multiblock circuit board.
 */
public enum BoardState {
    /** Live 2D micro-grid simulation & editable layout. */
    UNBAKED,
    /** Encased black-box running in O(1) via its certified BakedProfile. */
    BAKED
}
