package com.chipfactory.neoforge.client;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.neoforge.ChipFactoryMod;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared sprite-coordinate directory for {@code textures/gui/micro_atlas.png} (256x256, 16x16 tiles of 16px).
 * Used identically by both the 3D Diorama Renderer and the 2D Board Editor UI.
 */
public final class MicroAtlas {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "textures/gui/micro_atlas.png");

    public static final int ATLAS_PX = 256;
    public static final int TILE_PX = 16;

    public record TileUV(int col, int row) {
        public float u0() { return (col * TILE_PX + 0.05f) / (float) ATLAS_PX; }
        public float v0() { return (row * TILE_PX + 0.05f) / (float) ATLAS_PX; }
        public float u1() { return ((col + 1) * TILE_PX - 0.05f) / (float) ATLAS_PX; }
        public float v1() { return ((row + 1) * TILE_PX - 0.05f) / (float) ATLAS_PX; }
        public int pxX() { return col * TILE_PX; }
        public int pxY() { return row * TILE_PX; }
    }

    // Row 0: Straight Belt East (4 animation frames)
    public static TileUV beltStraight(int frame) { return new TileUV(Math.floorMod(frame, 4), 0); }

    // Row 8: Tier 2 Fast Belt Straight East (red/crimson, 4 frames)
    public static TileUV beltFast(int frame) { return new TileUV(Math.floorMod(frame, 4), 8); }

    // Row 9: Tier 3 Express Belt Straight East (cobalt/cyan, 4 frames)
    public static TileUV beltExpress(int frame) { return new TileUV(Math.floorMod(frame, 4), 9); }

    // Row 1: 90-degree Curve from Left (North -> East, 4 frames)
    public static TileUV beltCurveLeft(int frame) { return new TileUV(Math.floorMod(frame, 4), 1); }

    // Row 2: 90-degree Curve from Right (South -> East, 4 frames)
    public static TileUV beltCurveRight(int frame) { return new TileUV(Math.floorMod(frame, 4), 2); }

    // Row 3: Logistics & Utility
    public static final TileUV UNDERGROUND_IN  = new TileUV(0, 3);
    public static final TileUV UNDERGROUND_OUT = new TileUV(1, 3);
    public static final TileUV SPLITTER        = new TileUV(2, 3);
    public static final TileUV TRASH           = new TileUV(3, 3);

    // Row 4: Processing Machines
    public static final TileUV WASHER_LV0 = new TileUV(0, 4);
    public static final TileUV WASHER_LV1 = new TileUV(1, 4);
    public static final TileUV WASHER_LV2 = new TileUV(2, 4);
    public static final TileUV OVEN       = new TileUV(3, 4);

    // Row 5: Fabricator, Edge Ports, PCB tile
    public static final TileUV FABRICATOR = new TileUV(0, 5);
    public static final TileUV PORT_IN    = new TileUV(1, 5);
    public static final TileUV PORT_OUT   = new TileUV(2, 5);
    public static final TileUV PCB_EMPTY  = new TileUV(3, 5);

    // Row 7: 3D Side-Wall & Trim Textures
    public static final TileUV SIDE_BELT        = new TileUV(0, 7);
    public static final TileUV SIDE_WASHER      = new TileUV(1, 7);
    public static final TileUV SIDE_OVEN        = new TileUV(2, 7);
    public static final TileUV SIDE_UNDERGROUND = new TileUV(3, 7);
    public static final TileUV UG_HOOD_ROOF     = new TileUV(4, 7);
    public static final TileUV BRASS_TRIM       = new TileUV(5, 7);

    // Row 10: Tailings Sifter & 3D Side Wall
    // Row 10: Tailings Sifter, Side Wall & Electrical Power Layer
    public static final TileUV SIFTER       = new TileUV(0, 10);
    public static final TileUV SIDE_SIFTER  = new TileUV(1, 10);
    public static final TileUV POWER_TRACE  = new TileUV(2, 10);
    public static final TileUV RESISTOR     = new TileUV(3, 10);
    public static final TileUV POWER_SOURCE = new TileUV(4, 10);

    // Row 6: Pixel-art Atom Icons
    public static TileUV atomSprite(AtomId atom) {
        if (atom == null) return new TileUV(7, 6);
        if (atom.equals(StandardAtoms.RAW_IRON)) return new TileUV(0, 6);
        if (atom.equals(StandardAtoms.PURIFIED_IRON)) return new TileUV(1, 6);
        if (atom.equals(StandardAtoms.SMELTED_IRON)) return new TileUV(2, 6);
        if (atom.equals(StandardAtoms.IRON_TAILINGS)
                || atom.equals(StandardAtoms.GOLD_TAILINGS)
                || atom.equals(StandardAtoms.COPPER_TAILINGS)
                || atom.equals(StandardAtoms.SILICATE_TAILINGS)
                || atom.equals(StandardAtoms.REDSTONE_TAILINGS)
                || atom.equals(StandardAtoms.CARBON_TAILINGS)) return new TileUV(3, 6);
        if (atom.equals(StandardAtoms.RAW_GOLD)
                || atom.equals(StandardAtoms.PURIFIED_GOLD)
                || atom.equals(StandardAtoms.SMELTED_GOLD)) return new TileUV(4, 6);
        if (atom.equals(StandardAtoms.RAW_COPPER)
                || atom.equals(StandardAtoms.PURIFIED_COPPER)
                || atom.equals(StandardAtoms.SMELTED_COPPER)
                || atom.equals(StandardAtoms.RAW_REDSTONE)
                || atom.equals(StandardAtoms.CONDUCTIVE_REDSTONE)) return new TileUV(5, 6);
        if (atom.equals(StandardAtoms.TIER1_WASHER_PART)
                || atom.equals(StandardAtoms.TIER2_WASHER_PART)
                || atom.equals(StandardAtoms.MICRO_CIRCUIT)) return new TileUV(6, 6);
        if (atom.equals(StandardAtoms.PURIFIED_IRON)
                || atom.equals(StandardAtoms.RAW_STEEL)
                || atom.equals(StandardAtoms.SMELTED_STEEL)) return new TileUV(1, 6);
        return new TileUV(7, 6);
    }

    private MicroAtlas() {}
}
