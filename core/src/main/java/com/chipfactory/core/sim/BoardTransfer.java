package com.chipfactory.core.sim;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.EdgePort;

import java.util.Map;

/**
 * Direct board-to-board atom transfer helper between an OUTPUT {@link EdgePort}
 * and an adjacent INPUT {@link EdgePort}.
 */
public final class BoardTransfer {

    private BoardTransfer() {}

    /**
     * Transfers up to {@code maxAmount} atoms from {@code sourceOut} to {@code targetIn},
     * respecting {@code targetIn.accepts(atom)} and buffer capacities.
     *
     * @return total number of atoms actually transferred
     */
    public static long transfer(EdgePort sourceOut, EdgePort targetIn, long maxAmount) {
        if (sourceOut == null || targetIn == null || maxAmount <= 0L) {
            return 0L;
        }
        if (sourceOut.mode() != EdgePort.Mode.OUTPUT || targetIn.mode() != EdgePort.Mode.INPUT) {
            return 0L;
        }
        if (sourceOut.buffer().isEmpty() || targetIn.buffer().isFull()) {
            return 0L;
        }

        long remaining = Math.min(maxAmount, targetIn.buffer().freeSpace());
        long movedTotal = 0L;

        for (Map.Entry<AtomId, Long> entry : sourceOut.buffer().snapshot().entrySet()) {
            if (remaining <= 0L) {
                break;
            }
            AtomId atom = entry.getKey();
            if (!targetIn.accepts(atom)) {
                continue;
            }
            long available = entry.getValue();
            long toMove = Math.min(remaining, available);
            if (toMove <= 0L) {
                continue;
            }
            long inserted = targetIn.buffer().insert(atom, toMove);
            if (inserted > 0L) {
                sourceOut.buffer().extract(atom, inserted);
                movedTotal += inserted;
                remaining -= inserted;
            }
        }

        return movedTotal;
    }
}
