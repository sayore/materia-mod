package com.chipfactory.core.power;

import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.WasherComponent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Nodal electrical circuit solver ($U = R \cdot I$, $P = U \cdot I$, $Q = I^2 R$)
 * using Gauss-Seidel relaxation. Runs only on layout changes or during baking (0 TPS cost).
 */
public final class ElectricalSolver {

    private static final int RELAXATION_ITERATIONS = 120;

    private ElectricalSolver() {}

    public static ElectricalSolution solve(CircuitBoard board) {
        Map<MicroPos, PowerTile> powerTiles = board.powerTiles();
        boolean hasSource = false;
        for (PowerTile pt : powerTiles.values()) {
            if (pt.kind() == PowerTile.Kind.POWER_SOURCE) {
                hasSource = true;
                break;
            }
        }
        if (!hasSource) {
            return ElectricalSolution.EMPTY;
        }

        // 1. Collect active electrical nodes: all PowerTiles + processing machines adjacent to or on a PowerTile
        Set<MicroPos> nodeSet = new LinkedHashSet<>(powerTiles.keySet());
        for (var entry : board.components().entrySet()) {
            MicroPos pos = entry.getKey();
            if (!isPoweredMachine(entry.getValue())) {
                continue;
            }
            if (powerTiles.containsKey(pos)) {
                nodeSet.add(pos);
                continue;
            }
            for (Direction2D d : Direction2D.values()) {
                if (powerTiles.containsKey(pos.offset(d))) {
                    nodeSet.add(pos);
                    break;
                }
            }
        }

        List<MicroPos> nodes = new ArrayList<>(nodeSet);
        int n = nodes.size();
        Map<MicroPos, Integer> indexMap = new LinkedHashMap<>(n * 2);
        for (int i = 0; i < n; i++) {
            indexMap.put(nodes.get(i), i);
        }

        boolean[] isSource = new boolean[n];
        double[] voltage = new double[n];
        double[] tileResistance = new double[n];
        double[] loadConductance = new double[n];
        double[] nominalVoltage = new double[n];

        for (int i = 0; i < n; i++) {
            MicroPos pos = nodes.get(i);
            PowerTile pt = powerTiles.get(pos);
            if (pt != null) {
                switch (pt.kind()) {
                    case POWER_SOURCE -> {
                        isSource[i] = true;
                        voltage[i] = pt.value();
                        tileResistance[i] = 0.02;
                    }
                    case RESISTOR -> {
                        tileResistance[i] = pt.value();
                    }
                    case TRACE -> {
                        tileResistance[i] = pt.value();
                    }
                }
            } else {
                tileResistance[i] = 0.1;
            }

            MicroComponent comp = board.componentAt(pos);
            if (isPoweredMachine(comp)) {
                double uNom = nominalVoltage(comp);
                double pNom = nominalPowerWatts(comp);
                nominalVoltage[i] = uNom;
                loadConductance[i] = pNom / (uNom * uNom);
            }
        }

        // 2. Build orthogonal neighbor conductances G_ij = 1 / (0.5 * (R_i + R_j))
        int[][] neighbors = new int[n][];
        double[][] edgeG = new double[n][];
        double[][] edgeR = new double[n][];
        for (int i = 0; i < n; i++) {
            MicroPos pos = nodes.get(i);
            List<Integer> nbIdx = new ArrayList<>(4);
            List<Double> nbG = new ArrayList<>(4);
            List<Double> nbR = new ArrayList<>(4);
            for (Direction2D d : Direction2D.values()) {
                Integer j = indexMap.get(pos.offset(d));
                if (j != null) {
                    double rEdge = 0.5 * (tileResistance[i] + tileResistance[j]);
                    nbIdx.add(j);
                    nbR.add(rEdge);
                    nbG.add(1.0 / rEdge);
                }
            }
            neighbors[i] = new int[nbIdx.size()];
            edgeG[i] = new double[nbG.size()];
            edgeR[i] = new double[nbR.size()];
            for (int k = 0; k < nbIdx.size(); k++) {
                neighbors[i][k] = nbIdx.get(k);
                edgeG[i][k] = nbG.get(k);
                edgeR[i][k] = nbR.get(k);
            }
        }

        // 3. Gauss-Seidel nodal voltage relaxation
        for (int iter = 0; iter < RELAXATION_ITERATIONS; iter++) {
            for (int i = 0; i < n; i++) {
                if (isSource[i]) {
                    continue;
                }
                double sumGU = 0.0;
                double sumG = loadConductance[i];
                int[] nbs = neighbors[i];
                double[] gs = edgeG[i];
                for (int k = 0; k < nbs.length; k++) {
                    sumG += gs[k];
                    sumGU += gs[k] * voltage[nbs[k]];
                }
                voltage[i] = sumG > 0.0 ? (sumGU / sumG) : 0.0;
            }
        }

        // 4. Compute per-tile current, resistive heat (I^2 * R), total power, and machine speed scales
        Map<MicroPos, Double> vMap = new LinkedHashMap<>(n);
        Map<MicroPos, Double> iMap = new LinkedHashMap<>(n);
        Map<MicroPos, Double> qMap = new LinkedHashMap<>(n);
        Map<MicroPos, Double> speedMap = new LinkedHashMap<>();

        double totalPower = 0.0;
        double totalHeat = 0.0;

        for (int i = 0; i < n; i++) {
            MicroPos pos = nodes.get(i);
            double u = voltage[i];
            double current = u * loadConductance[i];
            double heat = 0.25 * u * u * loadConductance[i];

            int[] nbs = neighbors[i];
            double[] rs = edgeR[i];
            double sourceOutCurrent = 0.0;
            for (int k = 0; k < nbs.length; k++) {
                double du = u - voltage[nbs[k]];
                double rEdge = rs[k];
                current += Math.abs(du) / (2.0 * rEdge);
                heat += (du * du) / (2.0 * rEdge);
                if (isSource[i] && du > 0.0) {
                    sourceOutCurrent += du / rEdge;
                }
            }

            if (isSource[i]) {
                totalPower += u * sourceOutCurrent;
            }
            totalHeat += heat;

            vMap.put(pos, u);
            iMap.put(pos, current);
            qMap.put(pos, heat);

            if (nominalVoltage[i] > 0.0) {
                double ratio = u / nominalVoltage[i];
                double scale = ratio < 0.2 ? 0.0 : Math.max(0.25, Math.min(1.5, ratio));
                speedMap.put(pos, scale);
            }
        }

        return new ElectricalSolution(
                Collections.unmodifiableMap(vMap),
                Collections.unmodifiableMap(iMap),
                Collections.unmodifiableMap(qMap),
                Collections.unmodifiableMap(speedMap),
                totalPower,
                totalHeat,
                true
        );
    }

    private static boolean isPoweredMachine(MicroComponent comp) {
        return comp instanceof WasherComponent
                || comp instanceof OvenComponent
                || comp instanceof SifterComponent
                || comp instanceof FabricatorComponent;
    }

    private static double nominalVoltage(MicroComponent comp) {
        if (comp instanceof WasherComponent w) {
            return switch (w.tier()) {
                case 0 -> 5.0;
                case 1 -> 12.0;
                default -> 24.0;
            };
        }
        if (comp instanceof FabricatorComponent) {
            return 24.0;
        }
        return 12.0;
    }

    private static double nominalPowerWatts(MicroComponent comp) {
        if (comp instanceof WasherComponent w) {
            return switch (w.tier()) {
                case 0 -> 4.0;
                case 1 -> 10.0;
                default -> 24.0;
            };
        }
        if (comp instanceof SifterComponent) return 12.0;
        if (comp instanceof OvenComponent) return 16.0;
        if (comp instanceof FabricatorComponent) return 32.0;
        return 0.0;
    }
}
