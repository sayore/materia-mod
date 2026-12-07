package com.chipfactory.core.board;

/**
 * Relative 2D block coordinate within a multiblock circuit board (origin at (0, 0)).
 * Always relative to the multiblock leader so boards are inherently Sable Sub-Level safe.
 */
public record BlockPos2D(int bx, int bz) implements Comparable<BlockPos2D> {

    public BlockPos2D offset(Direction2D dir) {
        return new BlockPos2D(bx + dir.dx(), bz + dir.dz());
    }

    @Override
    public int compareTo(BlockPos2D o) {
        int c = Integer.compare(this.bx, o.bx);
        return c != 0 ? c : Integer.compare(this.bz, o.bz);
    }
}
