package com.chipfactory.core.board;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;

/**
 * Immutable 2D block shape of a seamless multiblock circuit board.
 * Supports arbitrary contiguous footprints: 1x1, 2x2, L-shapes, T-shapes, etc.
 * A board keeps its exact footprint both unbaked and baked (encased).
 */
public final class BlockFootprint {

    /** Micro-tiles per Minecraft block along each horizontal axis (8x8 = 64 tiles per block). */
    public static final int TILE_SIZE = 8;

    private final Set<BlockPos2D> blocks;
    private final int minBx, maxBx, minBz, maxBz;

    private BlockFootprint(Set<BlockPos2D> blocks) {
        if (blocks.isEmpty()) {
            throw new IllegalArgumentException("BlockFootprint must contain at least one block");
        }
        this.blocks = Collections.unmodifiableSet(new TreeSet<>(blocks));
        if (!isContiguous(this.blocks)) {
            throw new IllegalArgumentException("BlockFootprint must be orthogonally contiguous: " + blocks);
        }
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos2D p : this.blocks) {
            minX = Math.min(minX, p.bx());
            maxX = Math.max(maxX, p.bx());
            minZ = Math.min(minZ, p.bz());
            maxZ = Math.max(maxZ, p.bz());
        }
        this.minBx = minX;
        this.maxBx = maxX;
        this.minBz = minZ;
        this.maxBz = maxZ;
    }

    public static BlockFootprint single() {
        return new BlockFootprint(Set.of(new BlockPos2D(0, 0)));
    }

    public static BlockFootprint rect(int width, int depth) {
        if (width <= 0 || depth <= 0) {
            throw new IllegalArgumentException("width and depth must be > 0");
        }
        Set<BlockPos2D> set = new LinkedHashSet<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                set.add(new BlockPos2D(x, z));
            }
        }
        return new BlockFootprint(set);
    }

    public static BlockFootprint of(Collection<BlockPos2D> positions) {
        return new BlockFootprint(new LinkedHashSet<>(positions));
    }

    public Set<BlockPos2D> blocks() {
        return blocks;
    }

    public int blockCount() {
        return blocks.size();
    }

    public int microTileCount() {
        return blocks.size() * TILE_SIZE * TILE_SIZE;
    }

    public boolean containsBlock(int bx, int bz) {
        return blocks.contains(new BlockPos2D(bx, bz));
    }

    public boolean containsBlock(BlockPos2D pos) {
        return blocks.contains(pos);
    }

    public boolean containsMicro(MicroPos pos) {
        return blocks.contains(pos.toBlockPos());
    }

    /**
     * Returns true if {@code pos} is inside the board and stepping in {@code side} leaves the board footprint.
     * EdgePorts (Receivers) may only be placed on outer edges.
     */
    public boolean isOuterEdge(MicroPos pos, Direction2D side) {
        return containsMicro(pos) && !containsMicro(pos.offset(side));
    }

    public int minMicroX() {
        return minBx * TILE_SIZE;
    }

    public int maxMicroXExclusive() {
        return (maxBx + 1) * TILE_SIZE;
    }

    public int minMicroZ() {
        return minBz * TILE_SIZE;
    }

    public int maxMicroZExclusive() {
        return (maxBz + 1) * TILE_SIZE;
    }

    private static boolean isContiguous(Set<BlockPos2D> blocks) {
        BlockPos2D start = blocks.iterator().next();
        Set<BlockPos2D> visited = new LinkedHashSet<>();
        Queue<BlockPos2D> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos2D curr = queue.poll();
            for (Direction2D dir : Direction2D.values()) {
                BlockPos2D next = curr.offset(dir);
                if (blocks.contains(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited.size() == blocks.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlockFootprint that)) return false;
        return blocks.equals(that.blocks);
    }

    @Override
    public int hashCode() {
        return blocks.hashCode();
    }

    @Override
    public String toString() {
        return "BlockFootprint" + blocks;
    }
}
