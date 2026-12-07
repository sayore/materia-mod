package com.chipfactory.core.power;

import com.chipfactory.core.board.MicroPos;

import java.util.Collections;
import java.util.Map;

/**
 * Immutable steady-state solution of a board's electrical circuit ($U = R \cdot I$, $P = U \cdot I$).
 */
public record ElectricalSolution(
        Map<MicroPos, Double> voltageByTile,
        Map<MicroPos, Double> currentByTile,
        Map<MicroPos, Double> heatWattsByTile,
        Map<MicroPos, Double> machineSpeedScale,
        double totalPowerWatts,
        double totalHeatWatts,
        boolean hasPowerNetwork
) {

    public static final ElectricalSolution EMPTY = new ElectricalSolution(
            Collections.emptyMap(),
            Collections.emptyMap(),
            Collections.emptyMap(),
            Collections.emptyMap(),
            0.0,
            0.0,
            false
    );

    public double voltageAt(MicroPos pos) {
        return voltageByTile.getOrDefault(pos, 0.0);
    }

    public double currentAt(MicroPos pos) {
        return currentByTile.getOrDefault(pos, 0.0);
    }

    public double heatAt(MicroPos pos) {
        return heatWattsByTile.getOrDefault(pos, 0.0);
    }

    public double speedScaleAt(MicroPos pos) {
        return machineSpeedScale.getOrDefault(pos, 1.0);
    }
}
