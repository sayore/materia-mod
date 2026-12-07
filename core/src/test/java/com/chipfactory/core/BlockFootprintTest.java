package com.chipfactory.core;

import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.MicroPos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockFootprintTest {

    @Test
    void singleBlockHas8x8MicroGrid() {
        BlockFootprint fp = BlockFootprint.single();
        assertEquals(1, fp.blockCount());
        assertEquals(64, fp.microTileCount());
        assertTrue(fp.containsMicro(new MicroPos(0, 0)));
        assertTrue(fp.containsMicro(new MicroPos(7, 7)));
        assertFalse(fp.containsMicro(new MicroPos(8, 0)));
        assertFalse(fp.containsMicro(new MicroPos(-1, 0)));
    }

    @Test
    void lShapedBoardPreservesExactShapeAndOuterEdges() {
        // L-shape: (0,0), (1,0), (0,1) -> 3 blocks = 192 micro-tiles
        BlockFootprint lShape = BlockFootprint.of(List.of(
                new BlockPos2D(0, 0),
                new BlockPos2D(1, 0),
                new BlockPos2D(0, 1)
        ));
        assertEquals(3, lShape.blockCount());
        assertEquals(192, lShape.microTileCount());

        // Tile (7, 3) is internal boundary between (0,0) and (1,0) -> NOT outer edge to EAST
        assertFalse(lShape.isOuterEdge(new MicroPos(7, 3), Direction2D.EAST));
        // Tile (15, 3) is the east edge of block (1,0) -> IS outer edge to EAST
        assertTrue(lShape.isOuterEdge(new MicroPos(15, 3), Direction2D.EAST));
        // Inner corner of the L: block (1,1) is absent, so tile (7, 10) facing EAST IS an outer edge!
        assertTrue(lShape.isOuterEdge(new MicroPos(7, 10), Direction2D.EAST));
        assertFalse(lShape.containsMicro(new MicroPos(8, 10)));
    }

    @Test
    void rejectsNonContiguousBlocks() {
        assertThrows(IllegalArgumentException.class, () -> BlockFootprint.of(List.of(
                new BlockPos2D(0, 0),
                new BlockPos2D(2, 0)
        )));
    }
}
