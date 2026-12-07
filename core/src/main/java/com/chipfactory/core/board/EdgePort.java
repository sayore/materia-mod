package com.chipfactory.core.board;

import com.chipfactory.core.atom.AtomBuffer;
import com.chipfactory.core.atom.AtomId;

import java.util.Objects;

/**
 * An input or output receiver attached to an outer edge of a multiblock circuit board.
 * Connects external macro blocks (Dissolver, Solidifier, adjacent boards) to the internal micro-grid.
 */
public final class EdgePort {

    public enum Mode {
        INPUT,
        OUTPUT
    }

    public static final long DEFAULT_BUFFER_CAPACITY = 1024L;

    private final String id;
    private final MicroPos microPos;
    private final Direction2D outerSide;
    private final Mode mode;
    private final AtomId filter;
    private final AtomBuffer buffer;

    public EdgePort(String id, MicroPos microPos, Direction2D outerSide, Mode mode, AtomId filter, long capacity) {
        this.id = Objects.requireNonNull(id, "id");
        this.microPos = Objects.requireNonNull(microPos, "microPos");
        this.outerSide = Objects.requireNonNull(outerSide, "outerSide");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.filter = filter;
        this.buffer = new AtomBuffer(capacity);
    }

    public EdgePort(String id, MicroPos microPos, Direction2D outerSide, Mode mode) {
        this(id, microPos, outerSide, mode, null, DEFAULT_BUFFER_CAPACITY);
    }

    public String id() {
        return id;
    }

    public MicroPos microPos() {
        return microPos;
    }

    /** The outward direction pointing outside the board's footprint. */
    public Direction2D outerSide() {
        return outerSide;
    }

    /** The inward direction pointing from this port into the board. */
    public Direction2D inwardDirection() {
        return outerSide.opposite();
    }

    public Mode mode() {
        return mode;
    }

    public AtomId filter() {
        return filter;
    }

    public boolean accepts(AtomId atom) {
        return filter == null || filter.equals(atom);
    }

    public AtomBuffer buffer() {
        return buffer;
    }

    public EdgePort copyEmpty() {
        return new EdgePort(id, microPos, outerSide, mode, filter, buffer.capacity());
    }

    public EdgePort copyWithContents() {
        EdgePort copy = copyEmpty();
        for (var entry : buffer.snapshot().entrySet()) {
            copy.buffer.insert(entry.getKey(), entry.getValue());
        }
        return copy;
    }
}
