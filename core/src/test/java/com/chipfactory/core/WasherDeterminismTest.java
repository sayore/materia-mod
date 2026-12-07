package com.chipfactory.core;

import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.recipe.CoreRecipeBook;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WasherDeterminismTest {

    @Test
    void level0WasherExtractsDeterministic1PercentFrom256Atoms() {
        CoreRecipeBook recipes = CoreRecipeBook.createDefault();
        WasherComponent washer = WasherComponent.level0(Direction2D.EAST);

        int purifiedBatch1 = 0;
        int tailingsBatch1 = 0;

        // Batch 1: 256 raw_iron -> 2.56 expected => exactly 2 purified + 0.56 carryover
        for (int i = 0; i < StandardAtoms.DEFAULT_DISSOLVE_ATOMS; i++) {
            assertTrue(washer.tryInsert(StandardAtoms.RAW_IRON, Direction2D.WEST));
            washer.tick(recipes);
            while (!washer.primaryOut().isEmpty()) {
                assertEquals(StandardAtoms.PURIFIED_IRON, washer.primaryOut().poll());
                purifiedBatch1++;
            }
            while (!washer.tailingsOut().isEmpty()) {
                assertEquals(StandardAtoms.IRON_TAILINGS, washer.tailingsOut().poll());
                tailingsBatch1++;
            }
        }

        assertEquals(2, purifiedBatch1, "First 256 raw_iron atoms at 1% should yield exactly 2 purified");
        assertEquals(253, tailingsBatch1, "Remainder becomes deterministic tailings");
        assertEquals(0.56, washer.primaryCarryover(StandardAtoms.RAW_IRON), 1e-9);

        // Batch 2: another 256 raw_iron -> 0.56 + 2.56 = 3.12 => exactly 3 purified!
        int purifiedBatch2 = 0;
        for (int i = 0; i < StandardAtoms.DEFAULT_DISSOLVE_ATOMS; i++) {
            assertTrue(washer.tryInsert(StandardAtoms.RAW_IRON, Direction2D.WEST));
            washer.tick(recipes);
            while (!washer.primaryOut().isEmpty()) {
                washer.primaryOut().poll();
                purifiedBatch2++;
            }
            washer.tailingsOut().clear();
        }
        assertEquals(3, purifiedBatch2, "Second 256 raw_iron batch should carry over and yield 3 purified");
    }
}
