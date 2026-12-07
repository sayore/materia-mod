package com.chipfactory.core.sim;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.BoardState;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.EdgePort;

import java.util.HashMap;
import java.util.Map;

/**
 * O(1) per-tick runtime executor for a {@link BoardState#BAKED} (encased) multiblock board.
 *
 * <p>Uses deterministic fractional accumulators so throughput matches the real unbaked board
 * even under partial input supply, while stalling fairly whenever a blocking output port fills up.
 */
public final class BakedBoardRunner {

    private static final double EPS = 1e-12;

    private final Map<String, Map<AtomId, Double>> inputAccumulators = new HashMap<>();
    private final Map<String, Map<AtomId, Double>> outputAccumulators = new HashMap<>();
    private boolean stalled = false;
    private double lastScale = 0.0;

    public boolean isStalled() {
        return stalled;
    }

    public double lastScale() {
        return lastScale;
    }

    public void reset() {
        inputAccumulators.clear();
        outputAccumulators.clear();
        stalled = false;
        lastScale = 0.0;
    }

    /**
     * Advances a baked board by one tick in O(number of active ports) time.
     */
    public void tick(CircuitBoard board) {
        tick(board, 1.0);
    }

    /**
     * Advances a baked board by one tick, applying an external throttle factor in [0.0, 1.0].
     */
    public void tick(CircuitBoard board, double externalThrottle) {
        double clampedThrottle = Math.max(0.0, Math.min(1.0, externalThrottle));
        if (board.state() != BoardState.BAKED) {
            return;
        }
        var profileOpt = board.bakedProfile();
        if (profileOpt.isEmpty()) {
            return;
        }
        BakedProfile profile = profileOpt.get();
        if (!profile.isActive()) {
            stalled = false;
            lastScale = 0.0;
            return;
        }

        // 1. Backpressure enforcement: stall if any certified blocking output port is full.
        for (String blockingPortId : profile.blockingOutputPorts()) {
            EdgePort port = board.port(blockingPortId);
            if (port != null && port.buffer().isFull()) {
                stalled = true;
                lastScale = 0.0;
                return;
            }
        }
        stalled = false;

        // 2. Determine maximum feasible scale in [0.0, 1.0] based on available inputs.
        double scale = 1.0;
        for (var portEntry : profile.inputRatesPerTick().entrySet()) {
            EdgePort port = board.port(portEntry.getKey());
            if (port == null) {
                scale = 0.0;
                break;
            }
            for (var atomEntry : portEntry.getValue().entrySet()) {
                double needed = atomEntry.getValue();
                if (needed <= 0.0) {
                    continue;
                }
                double acc = getAcc(inputAccumulators, portEntry.getKey(), atomEntry.getKey());
                long available = port.buffer().amountOf(atomEntry.getKey());
                // Total fractional units we can cover this tick without going negative
                double maxCoverable = available + (1.0 - acc) - EPS;
                if (available == 0L && acc + needed >= 1.0 - EPS) {
                    double maxScaleHere = Math.max(0.0, (1.0 - EPS - acc) / needed);
                    scale = Math.min(scale, maxScaleHere);
                } else if (maxCoverable < needed) {
                    scale = Math.min(scale, Math.max(0.0, maxCoverable / needed));
                }
            }
        }

        // Also clamp scale if no inputs were required (pure generator edge case) or scale <= 0
        scale *= clampedThrottle;
        if (scale <= EPS) {
            lastScale = 0.0;
            return;
        }
        lastScale = scale;

        // 3. Consume fractional inputs
        for (var portEntry : profile.inputRatesPerTick().entrySet()) {
            String portId = portEntry.getKey();
            EdgePort port = board.port(portId);
            if (port == null) {
                continue;
            }
            for (var atomEntry : portEntry.getValue().entrySet()) {
                AtomId atom = atomEntry.getKey();
                double acc = getAcc(inputAccumulators, portId, atom) + atomEntry.getValue() * scale;
                long whole = (long) Math.floor(acc + EPS);
                if (whole > 0L) {
                    long taken = port.buffer().extract(atom, whole);
                    acc -= taken;
                }
                setAcc(inputAccumulators, portId, atom, Math.max(0.0, acc));
            }
        }

        // 4. Emit fractional outputs
        for (var portEntry : profile.outputRatesPerTick().entrySet()) {
            String portId = portEntry.getKey();
            EdgePort port = board.port(portId);
            if (port == null) {
                continue;
            }
            for (var atomEntry : portEntry.getValue().entrySet()) {
                AtomId atom = atomEntry.getKey();
                double acc = getAcc(outputAccumulators, portId, atom) + atomEntry.getValue() * scale;
                long whole = (long) Math.floor(acc + EPS);
                if (whole > 0L) {
                    long inserted = port.buffer().insert(atom, whole);
                    acc -= inserted;
                    // Cap backlog if a non-blocking output is full (e.g., overflow path)
                    if (inserted < whole && !profile.blockingOutputPorts().contains(portId)) {
                        acc = 0.0;
                    }
                }
                setAcc(outputAccumulators, portId, atom, Math.max(0.0, acc));
            }
        }
    }

    private static double getAcc(Map<String, Map<AtomId, Double>> map, String portId, AtomId atom) {
        Map<AtomId, Double> inner = map.get(portId);
        return inner == null ? 0.0 : inner.getOrDefault(atom, 0.0);
    }

    private static void setAcc(Map<String, Map<AtomId, Double>> map, String portId, AtomId atom, double value) {
        map.computeIfAbsent(portId, k -> new HashMap<>()).put(atom, value);
    }
}
