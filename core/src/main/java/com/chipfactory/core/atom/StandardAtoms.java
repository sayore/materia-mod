package com.chipfactory.core.atom;

/**
 * Built-in atom & micro-component identifiers for the standalone Factory on a Chip progression.
 */
public final class StandardAtoms {

    private StandardAtoms() {}

    // Iron chain
    public static final AtomId RAW_IRON = AtomId.chipfactory("raw_iron");
    public static final AtomId PURIFIED_IRON = AtomId.chipfactory("purified_iron");
    public static final AtomId SMELTED_IRON = AtomId.chipfactory("smelted_iron");
    public static final AtomId IRON_TAILINGS = AtomId.chipfactory("iron_tailings");

    // Gold chain
    public static final AtomId RAW_GOLD = AtomId.chipfactory("raw_gold");
    public static final AtomId PURIFIED_GOLD = AtomId.chipfactory("purified_gold");
    public static final AtomId SMELTED_GOLD = AtomId.chipfactory("smelted_gold");
    public static final AtomId GOLD_TAILINGS = AtomId.chipfactory("gold_tailings");

    // Copper chain
    public static final AtomId RAW_COPPER = AtomId.chipfactory("raw_copper");
    public static final AtomId PURIFIED_COPPER = AtomId.chipfactory("purified_copper");
    public static final AtomId SMELTED_COPPER = AtomId.chipfactory("smelted_copper");
    public static final AtomId COPPER_TAILINGS = AtomId.chipfactory("copper_tailings");

    // Fabricated micro-components (used to bootstrap higher tiers inside chips)
    public static final AtomId TIER1_WASHER_PART = AtomId.chipfactory("tier1_washer_part");
    public static final AtomId TIER2_WASHER_PART = AtomId.chipfactory("tier2_washer_part");

    // Silicon / Semiconductor chain
    public static final AtomId RAW_SILICATE = AtomId.chipfactory("raw_silicate");
    public static final AtomId PURIFIED_SILICON = AtomId.chipfactory("purified_silicon");
    public static final AtomId SILICON_WAFER = AtomId.chipfactory("silicon_wafer");
    public static final AtomId SILICATE_TAILINGS = AtomId.chipfactory("silicate_tailings");

    // Redstone / Conductive chain
    public static final AtomId RAW_REDSTONE = AtomId.chipfactory("raw_redstone");
    public static final AtomId CONDUCTIVE_REDSTONE = AtomId.chipfactory("conductive_redstone");
    public static final AtomId REDSTONE_TAILINGS = AtomId.chipfactory("redstone_tailings");

    // Carbon / Steel metallurgy chain
    public static final AtomId RAW_CARBON = AtomId.chipfactory("raw_carbon");
    public static final AtomId PURIFIED_CARBON = AtomId.chipfactory("purified_carbon");
    public static final AtomId CARBON_TAILINGS = AtomId.chipfactory("carbon_tailings");
    public static final AtomId RAW_STEEL = AtomId.chipfactory("raw_steel");
    public static final AtomId SMELTED_STEEL = AtomId.chipfactory("smelted_steel");

    // Advanced Micro-Circuit (semiconductor lab output -> Circuit Boards!)
    public static final AtomId MICRO_CIRCUIT = AtomId.chipfactory("micro_circuit");

    /** Default number of raw atoms produced by dissolving one macro raw ore/block unit. */
    public static final int DEFAULT_DISSOLVE_ATOMS = 256;
}
