package com.chipfactory.neoforge.client;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;

/**
 * Shared color palette for atoms in both the 3D Diorama Renderer and the 2D Board Editor UI.
 */
public final class AtomColors {

    private AtomColors() {}

    public static int rgb(AtomId atom) {
        if (atom == null) {
            return 0xFFFFFF;
        }
        if (atom.equals(StandardAtoms.RAW_IRON)) return 0xD29C72;
        if (atom.equals(StandardAtoms.PURIFIED_IRON)) return 0xE5EEF8;
        if (atom.equals(StandardAtoms.SMELTED_IRON)) return 0xFF9F3B;
        if (atom.equals(StandardAtoms.IRON_TAILINGS)) return 0xA89282;
        if (atom.equals(StandardAtoms.RAW_GOLD)) return 0xF5C242;
        if (atom.equals(StandardAtoms.PURIFIED_GOLD)) return 0xFFE66D;
        if (atom.equals(StandardAtoms.SMELTED_GOLD)) return 0xFFB703;
        if (atom.equals(StandardAtoms.GOLD_TAILINGS)) return 0xB39E7D;
        if (atom.equals(StandardAtoms.RAW_COPPER)) return 0xD96B43;
        if (atom.equals(StandardAtoms.PURIFIED_COPPER)) return 0xF29966;
        if (atom.equals(StandardAtoms.SMELTED_COPPER)) return 0xFF7B3B;
        if (atom.equals(StandardAtoms.COPPER_TAILINGS)) return 0x999883;
        if (atom.equals(StandardAtoms.TIER1_WASHER_PART)) return 0x4ECDC4;
        if (atom.equals(StandardAtoms.TIER2_WASHER_PART)) return 0xFFD166;
        if (atom.equals(StandardAtoms.RAW_SILICATE)) return 0xB8C7D9;
        if (atom.equals(StandardAtoms.PURIFIED_SILICON)) return 0x7DD3FC;
        if (atom.equals(StandardAtoms.SILICON_WAFER)) return 0x38BDF8;
        if (atom.equals(StandardAtoms.SILICATE_TAILINGS)) return 0x8B9BB4;
        if (atom.equals(StandardAtoms.RAW_REDSTONE)) return 0xEF4444;
        if (atom.equals(StandardAtoms.CONDUCTIVE_REDSTONE)) return 0xFF3B30;
        if (atom.equals(StandardAtoms.REDSTONE_TAILINGS)) return 0x994B4B;
        if (atom.equals(StandardAtoms.RAW_CARBON)) return 0x475569;
        if (atom.equals(StandardAtoms.PURIFIED_CARBON)) return 0x64748B;
        if (atom.equals(StandardAtoms.CARBON_TAILINGS)) return 0x334155;
        if (atom.equals(StandardAtoms.RAW_STEEL) || atom.equals(StandardAtoms.SMELTED_STEEL)) return 0xCBD5E1;
        if (atom.equals(StandardAtoms.MICRO_CIRCUIT)) return 0x4ADE80;
        return 0x80D4FF;
    }

    public static int argb(AtomId atom) {
        return 0xFF000000 | rgb(atom);
    }

    public static String shortLabel(AtomId atom) {
        if (atom == null) return "";
        String p = atom.path();
        return p.replace('_', ' ');
    }
}
