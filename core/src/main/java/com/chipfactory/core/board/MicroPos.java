package com.chipfactory.core.board;

/**
 * Micro-grid coordinate within a multiblock circuit board.
 * Each Minecraft block spans {@link BlockFootprint#TILE_SIZE} x {@link BlockFootprint#TILE_SIZE} (8x8) micro-tiles.
 */
public record MicroPos(int x, int z) implements Comparable<MicroPos> {

    public MicroPos offset(Direction2D dir) {
        return new MicroPos(x + dir.dx(), z + dir.dz());
    }

    public BlockPos2D toBlockPos() {
        return new BlockPos2D(
                Math.floorDiv(x, BlockFootprint.TILE_SIZE),
                Math.floorDiv(z, BlockFootprint.TILE_SIZE)
        );
    }

    public int localX() {
        return Math.floorMod(x, BlockFootprint.TILE_SIZE);
    }

    public int localZ() {
        return Math.floorMod(z, BlockFootprint.TILE_SIZE);
    }

    @Override
    public int compareTo(MicroPos o) {
        int c = Integer.compare(this.z, o.z);
        return c != 0 ? c : Integer.compare(this.x, o.x);
    }
}
