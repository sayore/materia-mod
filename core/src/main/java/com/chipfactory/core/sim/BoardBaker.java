package com.chipfactory.core.sim;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.power.ElectricalSolution;
import com.chipfactory.core.power.ElectricalSolver;
import com.chipfactory.core.recipe.CoreRecipeBook;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Headless burn-in certification engine that converts an unbaked {@link CircuitBoard}
 * into a mathematically faithful {@link BakedProfile}.
 *
 * <p>Because {@link BoardSimulator} operates on pure in-memory data structures with zero
 * Minecraft overhead, certifying several thousand ticks finishes in a few milliseconds.
 */
public final class BoardBaker {

    public record BakeConfig(int warmupTicks, int measurementTicks, int backpressureProbeTicks) {
        public static final BakeConfig DEFAULT = new BakeConfig(400, 2000, 400);

        public BakeConfig {
            if (warmupTicks < 0 || measurementTicks <= 0 || backpressureProbeTicks < 0) {
                throw new IllegalArgumentException("Invalid BakeConfig tick counts");
            }
        }
    }

    private BoardBaker() {}

    /**
     * Certifies {@code board} using explicit atom supplies per INPUT port ID.
     * Any INPUT port with a filter uses its filter automatically if not present in {@code explicitInputSupply}.
     */
    public static BakedProfile bake(
            CircuitBoard board,
            CoreRecipeBook recipes,
            Map<String, AtomId> explicitInputSupply,
            BakeConfig config
    ) {
        Map<String, AtomId> supply = resolveInputSupply(board, explicitInputSupply);

        CircuitBoard sim = board.copyCleanUnbaked();

        // 1. Warmup: bring belts, washers, ovens, and fractional accumulators to steady state
        for (int t = 0; t < config.warmupTicks(); t++) {
            refillInputs(sim, supply);
            BoardSimulator.tick(sim, recipes);
            drainAllOutputs(sim, null);
        }

        // 2. Measurement: count exact consumed inputs and produced outputs
        Map<String, Map<AtomId, Long>> consumed = new LinkedHashMap<>();
        Map<String, Map<AtomId, Long>> produced = new LinkedHashMap<>();

        for (int t = 0; t < config.measurementTicks(); t++) {
            Map<String, Long> beforeInputTotals = snapshotInputTotals(sim, supply);
            BoardSimulator.tick(sim, recipes);
            recordConsumed(sim, supply, beforeInputTotals, consumed);
            refillInputs(sim, supply);
            drainAllOutputs(sim, produced);
        }

        Map<String, Map<AtomId, Double>> inputRates = toRates(consumed, config.measurementTicks());
        Map<String, Map<AtomId, Double>> outputRates = toRates(produced, config.measurementTicks());

        // 3. Backpressure probe: test each active output port to see if blocking it stalls the board
        Set<String> blockingOutputs = new LinkedHashSet<>();
        double baselineConsumedPerTick = sumRates(inputRates);

        if (config.backpressureProbeTicks() > 0 && baselineConsumedPerTick > 0.0) {
            for (String outputPortId : outputRates.keySet()) {
                if (probeOutputCausesStall(board, recipes, supply, outputPortId, baselineConsumedPerTick, config)) {
                    blockingOutputs.add(outputPortId);
                }
            }
        }

        ElectricalSolution elec = ElectricalSolver.solve(board);
        double averageFePerTick;
        double heatPerTick;
        if (elec.hasPowerNetwork()) {
            averageFePerTick = elec.totalPowerWatts();
            heatPerTick = elec.totalHeatWatts();
        } else {
            double utilization = supply.isEmpty()
                    ? 0.0
                    : Math.min(1.0, Math.max(0.0, baselineConsumedPerTick / supply.size()));
            double nominalFePerTick = computeNominalFePerTick(board);
            averageFePerTick = nominalFePerTick * utilization;
            heatPerTick = averageFePerTick * 0.25;
        }

        return new BakedProfile(
                inputRates,
                outputRates,
                blockingOutputs,
                config.warmupTicks(),
                config.measurementTicks(),
                averageFePerTick,
                heatPerTick
        );
    }

    private static double computeNominalFePerTick(CircuitBoard board) {
        double fe = 0.0;
        for (MicroComponent comp : board.components().values()) {
            if (comp instanceof WasherComponent washer) {
                fe += switch (washer.tier()) {
                    case 0 -> 4.0;
                    case 1 -> 10.0;
                    default -> 24.0;
                };
            } else if (comp instanceof OvenComponent) {
                fe += 16.0;
            } else if (comp instanceof FabricatorComponent) {
                fe += 32.0;
            } else if (comp instanceof SifterComponent) {
                fe += 12.0;
            }
        }
        return fe;
    }

    private static boolean probeOutputCausesStall(
            CircuitBoard original,
            CoreRecipeBook recipes,
            Map<String, AtomId> supply,
            String blockedOutputPortId,
            double baselineConsumedPerTick,
            BakeConfig config
    ) {
        CircuitBoard probe = original.copyCleanUnbaked();
        EdgePort blockedPort = probe.port(blockedOutputPortId);
        if (blockedPort == null) {
            return false;
        }
        // Saturate the tested output port completely to simulate a full external chest/buffer
        AtomId filler = supply.values().isEmpty()
                ? AtomId.chipfactory("probe_blocker")
                : supply.values().iterator().next();
        blockedPort.buffer().insert(filler, blockedPort.buffer().freeSpace());

        // Warmup under blocked condition so internal buffers saturate
        int blockWarmup = Math.max(200, config.warmupTicks());
        for (int t = 0; t < blockWarmup; t++) {
            refillInputs(probe, supply);
            BoardSimulator.tick(probe, recipes);
            drainOutputsExcept(probe, blockedOutputPortId);
        }

        // Measure remaining consumption while blocked
        Map<String, Map<AtomId, Long>> blockedConsumed = new LinkedHashMap<>();
        for (int t = 0; t < config.backpressureProbeTicks(); t++) {
            Map<String, Long> before = snapshotInputTotals(probe, supply);
            BoardSimulator.tick(probe, recipes);
            recordConsumed(probe, supply, before, blockedConsumed);
            refillInputs(probe, supply);
            drainOutputsExcept(probe, blockedOutputPortId);
        }

        double blockedRate = sumCounts(blockedConsumed) / (double) config.backpressureProbeTicks();
        return blockedRate < baselineConsumedPerTick * 0.5;
    }

    private static Map<String, AtomId> resolveInputSupply(CircuitBoard board, Map<String, AtomId> explicit) {
        Map<String, AtomId> supply = new LinkedHashMap<>();
        for (EdgePort port : board.ports().values()) {
            if (port.mode() != EdgePort.Mode.INPUT) {
                continue;
            }
            AtomId chosen = explicit != null ? explicit.get(port.id()) : null;
            if (chosen == null) {
                chosen = port.filter();
            }
            if (chosen == null) {
                chosen = port.buffer().peekAny();
            }
            if (chosen != null) {
                supply.put(port.id(), chosen);
            }
        }
        return supply;
    }

    private static void refillInputs(CircuitBoard sim, Map<String, AtomId> supply) {
        for (var entry : supply.entrySet()) {
            EdgePort port = sim.port(entry.getKey());
            if (port != null && port.buffer().amountOf(entry.getValue()) < 64L) {
                port.buffer().insert(entry.getValue(), 64L - port.buffer().amountOf(entry.getValue()));
            }
        }
    }

    private static Map<String, Long> snapshotInputTotals(CircuitBoard sim, Map<String, AtomId> supply) {
        Map<String, Long> snap = new LinkedHashMap<>();
        for (var entry : supply.entrySet()) {
            EdgePort port = sim.port(entry.getKey());
            if (port != null) {
                snap.put(entry.getKey(), port.buffer().amountOf(entry.getValue()));
            }
        }
        return snap;
    }

    private static void recordConsumed(
            CircuitBoard sim,
            Map<String, AtomId> supply,
            Map<String, Long> before,
            Map<String, Map<AtomId, Long>> consumed
    ) {
        for (var entry : supply.entrySet()) {
            String portId = entry.getKey();
            AtomId atom = entry.getValue();
            EdgePort port = sim.port(portId);
            if (port == null) {
                continue;
            }
            long delta = before.getOrDefault(portId, 0L) - port.buffer().amountOf(atom);
            if (delta > 0L) {
                consumed.computeIfAbsent(portId, k -> new LinkedHashMap<>())
                        .merge(atom, delta, Long::sum);
            }
        }
    }

    private static void drainAllOutputs(CircuitBoard sim, Map<String, Map<AtomId, Long>> produced) {
        for (EdgePort port : sim.ports().values()) {
            if (port.mode() != EdgePort.Mode.OUTPUT || port.buffer().isEmpty()) {
                continue;
            }
            if (produced != null) {
                for (var entry : port.buffer().snapshot().entrySet()) {
                    produced.computeIfAbsent(port.id(), k -> new LinkedHashMap<>())
                            .merge(entry.getKey(), entry.getValue(), Long::sum);
                }
            }
            port.buffer().clear();
        }
    }

    private static void drainOutputsExcept(CircuitBoard sim, String excludedPortId) {
        for (EdgePort port : sim.ports().values()) {
            if (port.mode() == EdgePort.Mode.OUTPUT && !port.id().equals(excludedPortId)) {
                port.buffer().clear();
            }
        }
    }

    private static Map<String, Map<AtomId, Double>> toRates(Map<String, Map<AtomId, Long>> counts, int ticks) {
        Map<String, Map<AtomId, Double>> rates = new LinkedHashMap<>();
        for (var portEntry : counts.entrySet()) {
            Map<AtomId, Double> inner = new LinkedHashMap<>();
            for (var atomEntry : portEntry.getValue().entrySet()) {
                inner.put(atomEntry.getKey(), atomEntry.getValue() / (double) ticks);
            }
            if (!inner.isEmpty()) {
                rates.put(portEntry.getKey(), inner);
            }
        }
        return rates;
    }

    private static double sumRates(Map<String, Map<AtomId, Double>> rates) {
        double sum = 0.0;
        for (var inner : rates.values()) {
            for (double v : inner.values()) {
                sum += v;
            }
        }
        return sum;
    }

    private static long sumCounts(Map<String, Map<AtomId, Long>> counts) {
        long sum = 0L;
        for (var inner : counts.values()) {
            for (long v : inner.values()) {
                sum += v;
            }
        }
        return sum;
    }
}
