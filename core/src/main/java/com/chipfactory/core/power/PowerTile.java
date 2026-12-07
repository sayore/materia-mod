package com.chipfactory.core.power;

import java.util.Objects;

/**
 * Electrical layer tile placed on a Circuit Board (copper trace, resistor, or voltage source).
 *
 * @param kind  Type of electrical element
 * @param value Voltage (V) for {@link Kind#POWER_SOURCE}, resistance (Ohms) for {@link Kind#RESISTOR},
 *              or trace resistance for {@link Kind#TRACE}
 */
public record PowerTile(Kind kind, double value) {

    public enum Kind {
        TRACE,
        RESISTOR,
        POWER_SOURCE
    }

    public static final double DEFAULT_TRACE_OHMS = 0.05;

    public PowerTile {
        Objects.requireNonNull(kind, "kind");
        if (value <= 0.0) {
            throw new IllegalArgumentException("PowerTile value must be > 0");
        }
    }

    public static PowerTile trace() {
        return new PowerTile(Kind.TRACE, DEFAULT_TRACE_OHMS);
    }

    public static PowerTile resistor(double ohms) {
        return new PowerTile(Kind.RESISTOR, ohms);
    }

    public static PowerTile source(double volts) {
        return new PowerTile(Kind.POWER_SOURCE, volts);
    }
}
