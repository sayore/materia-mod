package com.chipfactory.neoforge.client;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.BeltTopology;
import com.chipfactory.core.board.BlockFootprint;
import com.chipfactory.core.board.BlockPos2D;
import com.chipfactory.core.board.BoardState;
import com.chipfactory.core.board.CircuitBoard;
import com.chipfactory.core.board.Direction2D;
import com.chipfactory.core.board.EdgePort;
import com.chipfactory.core.board.MicroPos;
import com.chipfactory.core.machine.BeltComponent;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.OvenComponent;
import com.chipfactory.core.machine.SifterComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.machine.TrashComponent;
import com.chipfactory.core.machine.UndergroundBeltComponent;
import com.chipfactory.core.machine.WasherComponent;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.neoforge.ChipFactoryMod;
import com.chipfactory.neoforge.blockentity.CircuitBoardBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Pixel-Art 3D Miniature Diorama Renderer for seamless multiblock Circuit Boards.
 *
 * <p>Uses UV-mapped sprites from {@link MicroAtlas} for Factorio-style animated belts,
 * true 90-degree curved belts, hooded underground tunnels, and Create-style brass/iron micro-machines.
 * Renders exclusively in local {@link PoseStack} space so it is natively Sable Sub-Level safe.
 */
public final class CircuitBoardRenderer implements BlockEntityRenderer<CircuitBoardBlockEntity> {

    private static final ResourceLocation WHITE_TEX =
            ResourceLocation.fromNamespaceAndPath(ChipFactoryMod.MOD_ID, "textures/misc/white.png");

    private static final float TILE = 1.0f / BlockFootprint.TILE_SIZE; // 0.125 blocks
    private static final float BOARD_TOP_Y = 4.0f / 16.0f;             // 0.25 blocks

    public CircuitBoardRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(
            CircuitBoardBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (!be.isLeader()) {
            return;
        }
        CircuitBoard board = be.board();
        float time = (be.getLevel() != null ? be.getLevel().getGameTime() : 0L) + partialTick;
        int beltFrame = (int) (time * 0.45f) & 3;

        poseStack.pushPose();
        if (board.state() == BoardState.BAKED) {
            renderEncasedDetails(poseStack, bufferSource, board, time, packedLight);
        } else {
            VertexConsumer atlasVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(MicroAtlas.TEXTURE));
            renderUnbakedDiorama(poseStack, atlasVc, board, beltFrame, time, packedLight);
        }
        poseStack.popPose();
    }

    private void renderUnbakedDiorama(
            PoseStack poseStack, VertexConsumer vc, CircuitBoard board, int beltFrame, float time, int light
    ) {
        float y0 = BOARD_TOP_Y + 0.002f;

        // 0. Seamless outer brass bezel wrapping ONLY the true exterior perimeter of the multiblock footprint
        renderFootprintBrassTrim(poseStack, vc, board.footprint(), BOARD_TOP_Y - 0.002f, 0.022f, 0.028f, light);

        // 1. Edge Ports along outer board rim (riveted brass collars with emerald/amber arrows)
        for (EdgePort port : board.ports().values()) {
            renderEdgePort(poseStack, vc, port, y0, 0.085f, light);
        }

        // 1b. Electrical Power Layer (copper traces, banded resistors, voltage terminals)
        for (var entry : board.powerTiles().entrySet()) {
            MicroPos mp = entry.getKey();
            PowerTile pt = entry.getValue();
            float px0 = mp.x() * TILE;
            float pz0 = mp.z() * TILE;
            switch (pt.kind()) {
                case TRACE -> drawRotatedTopQuad(poseStack, vc, px0, y0 + 0.001f, pz0, px0 + TILE, pz0 + TILE,
                        MicroAtlas.POWER_TRACE, Direction2D.EAST, light);
                case RESISTOR -> drawTexturedBox(poseStack, vc, px0 + 0.006f, y0, pz0 + 0.006f,
                        px0 + TILE - 0.006f, y0 + 0.065f, pz0 + TILE - 0.006f,
                        MicroAtlas.RESISTOR, Direction2D.EAST, MicroAtlas.SIDE_BELT, light);
                case POWER_SOURCE -> drawTexturedBox(poseStack, vc, px0 + 0.003f, y0, pz0 + 0.003f,
                        px0 + TILE - 0.003f, y0 + 0.095f, pz0 + TILE - 0.003f,
                        MicroAtlas.POWER_SOURCE, Direction2D.EAST, MicroAtlas.SIDE_WASHER, LightTexture.FULL_BRIGHT);
            }
        }

        // 2. Micro-components (all pixel-art UV-mapped!)
        for (var entry : board.components().entrySet()) {
            MicroPos mp = entry.getKey();
            MicroComponent comp = entry.getValue();
            float x0 = mp.x() * TILE;
            float z0 = mp.z() * TILE;

            if (comp instanceof BeltComponent belt) {
                BeltTopology.BeltShape shape = BeltTopology.resolveBeltShape(board, mp, belt.facing());
                renderBelt(poseStack, vc, x0, y0, z0, belt, shape, beltFrame, time, light);
            } else if (comp instanceof UndergroundBeltComponent ug) {
                renderUndergroundBelt(poseStack, vc, x0, y0, z0, ug, time, light);
            } else if (comp instanceof SplitterComponent splitter) {
                renderSplitter(poseStack, vc, x0, y0, z0, splitter, light);
            } else if (comp instanceof WasherComponent washer) {
                renderWasher(poseStack, vc, x0, y0, z0, washer, time, light);
            } else if (comp instanceof SifterComponent sifter) {
                renderSifter(poseStack, vc, x0, y0, z0, sifter, light);
            } else if (comp instanceof OvenComponent oven) {
                renderOven(poseStack, vc, x0, y0, z0, oven, light);
            } else if (comp instanceof FabricatorComponent fab) {
                renderFabricator(poseStack, vc, x0, y0, z0, fab, light);
            } else if (comp instanceof TrashComponent) {
                renderTrash(poseStack, vc, x0, y0, z0, light);
            }
        }
    }

    private void renderBelt(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            BeltComponent belt, BeltTopology.BeltShape shape, int beltFrame, float time, int light
    ) {
        Direction2D dir = belt.facing();
        float h = 0.032f;

        MicroAtlas.TileUV straightUv = switch (belt.tier()) {
            case 2 -> MicroAtlas.beltFast(beltFrame);
            case 3 -> MicroAtlas.beltExpress(beltFrame);
            default -> MicroAtlas.beltStraight(beltFrame);
        };
        MicroAtlas.TileUV topUv = switch (shape) {
            case STRAIGHT -> straightUv;
            case CURVE_FROM_LEFT -> MicroAtlas.beltCurveLeft(beltFrame);
            case CURVE_FROM_RIGHT -> MicroAtlas.beltCurveRight(beltFrame);
        };

        if (shape == BeltTopology.BeltShape.STRAIGHT) {
            // Raised textured 3D conveyor track
            drawTexturedBox(poseStack, vc, x0, y0, z0, x0 + TILE, y0 + h, z0 + TILE,
                    topUv, dir, MicroAtlas.SIDE_BELT, light);
        } else {
            // Chunky multi-layer 3D extruded curved silhouette (rounded outer arc with real mechanical depth!)
            for (int layer = 0; layer < 4; layer++) {
                float ly = y0 + 0.006f + layer * ((h - 0.006f) / 3.0f);
                drawRotatedTopQuad(poseStack, vc, x0, ly, z0, x0 + TILE, z0 + TILE, topUv, dir, light);
            }
        }

        // Pixel-art Atom riding along the belt (curved path on turns!)
        if (belt.heldAtom() != null) {
            float t = (time * 0.22f) % 1.0f;
            float ax, az;
            if (shape == BeltTopology.BeltShape.STRAIGHT) {
                float off = (t - 0.5f) * 0.035f;
                ax = x0 + TILE * 0.5f + dir.dx() * off;
                az = z0 + TILE * 0.5f + dir.dz() * off;
            } else {
                // Smooth arc mid-point shifted slightly toward the curve interior
                Direction2D inSide = (shape == BeltTopology.BeltShape.CURVE_FROM_LEFT)
                        ? dir.rotateCCW() : dir.rotateCW();
                float s = (t - 0.5f) * 0.030f;
                ax = x0 + TILE * 0.5f + (dir.dx() - inSide.dx()) * s * 0.5f;
                az = z0 + TILE * 0.5f + (dir.dz() - inSide.dz()) * s * 0.5f;
            }
            renderAtomSprite3D(poseStack, vc, ax, y0 + h + 0.006f, az, belt.heldAtom());
        }
    }

    private void renderUndergroundBelt(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            UndergroundBeltComponent ug, float time, int light
    ) {
        Direction2D dir = ug.facing();
        boolean isEntrance = ug.mode() == UndergroundBeltComponent.Mode.ENTRANCE;
        MicroAtlas.TileUV topUv = isEntrance ? MicroAtlas.UNDERGROUND_IN : MicroAtlas.UNDERGROUND_OUT;

        // 1. Lower belt base deck
        drawTexturedBox(poseStack, vc, x0, y0, z0, x0 + TILE, y0 + 0.030f, z0 + TILE,
                topUv, dir, MicroAtlas.SIDE_BELT, light);

        // 2. Stepped 2-tier Factorio Underground Tunnel Hood:
        //    Lower industrial hazard collar + raised steel canopy roof with directional yellow chevron!
        float hx0 = x0 + 0.003f, hx1 = x0 + TILE - 0.003f;
        float hz0 = z0 + 0.003f, hz1 = z0 + TILE - 0.003f;
        float midX = x0 + TILE * 0.5f;
        float midZ = z0 + TILE * 0.5f;

        Direction2D hoodSide = isEntrance ? dir : dir.opposite();
        switch (hoodSide) {
            case EAST -> hx0 = midX - 0.010f;
            case WEST -> hx1 = midX + 0.010f;
            case SOUTH -> hz0 = midZ - 0.010f;
            case NORTH -> hz1 = midZ + 0.010f;
        }
        // Lower tunnel arch body
        drawTexturedBox(poseStack, vc, hx0, y0 + 0.030f, hz0, hx1, y0 + 0.088f, hz1,
                MicroAtlas.UG_HOOD_ROOF, dir, MicroAtlas.SIDE_UNDERGROUND, light);
        // Upper stepped canopy cap (sloped industrial profile)
        float rx0 = hx0 + (hoodSide == Direction2D.EAST ? 0.018f : 0.006f);
        float rx1 = hx1 - (hoodSide == Direction2D.WEST ? 0.018f : 0.006f);
        float rz0 = hz0 + (hoodSide == Direction2D.SOUTH ? 0.018f : 0.006f);
        float rz1 = hz1 - (hoodSide == Direction2D.NORTH ? 0.018f : 0.006f);
        drawTexturedBox(poseStack, vc, rx0, y0 + 0.088f, rz0, rx1, y0 + 0.122f, rz1,
                MicroAtlas.UG_HOOD_ROOF, dir, MicroAtlas.SIDE_BELT, LightTexture.FULL_BRIGHT);

        if (ug.heldAtom() != null) {
            float ax = x0 + TILE * 0.5f - hoodSide.dx() * 0.024f;
            float az = z0 + TILE * 0.5f - hoodSide.dz() * 0.024f;
            renderAtomSprite3D(poseStack, vc, ax, y0 + 0.036f, az, ug.heldAtom());
        }
    }

    private void renderSplitter(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            SplitterComponent splitter, int light
    ) {
        drawTexturedBox(poseStack, vc, x0 + 0.002f, y0, z0 + 0.002f,
                x0 + TILE - 0.002f, y0 + 0.088f, z0 + TILE - 0.002f,
                MicroAtlas.SPLITTER, splitter.facing(), MicroAtlas.SIDE_BELT, light);
        if (splitter.heldAtom() != null) {
            renderAtomSprite3D(poseStack, vc, x0 + TILE * 0.5f, y0 + 0.094f, z0 + TILE * 0.5f, splitter.heldAtom());
        }
    }

    private void renderWasher(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            WasherComponent washer, float time, int light
    ) {
        MicroAtlas.TileUV topUv = switch (washer.tier()) {
            case 0 -> MicroAtlas.WASHER_LV0;
            case 1 -> MicroAtlas.WASHER_LV1;
            default -> MicroAtlas.WASHER_LV2;
        };
        // Main riveted washer body with cyan water sight-glass walls
        drawTexturedBox(poseStack, vc, x0 + 0.002f, y0, z0 + 0.002f,
                x0 + TILE - 0.002f, y0 + 0.125f, z0 + TILE - 0.002f,
                topUv, washer.facing(), MicroAtlas.SIDE_WASHER, light);
        // Subtle pulsing top agitator cap
        float bob = 0.004f * (float) Math.sin(time * 0.3f);
        drawTexturedBox(poseStack, vc, x0 + 0.036f, y0 + 0.125f, z0 + 0.036f,
                x0 + TILE - 0.036f, y0 + 0.145f + bob, z0 + TILE - 0.036f,
                topUv, washer.facing(), MicroAtlas.SIDE_BELT, LightTexture.FULL_BRIGHT);
    }

    private void renderSifter(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            SifterComponent sifter, int light
    ) {
        drawTexturedBox(poseStack, vc, x0 + 0.003f, y0, z0 + 0.003f,
                x0 + TILE - 0.003f, y0 + 0.110f, z0 + TILE - 0.003f,
                MicroAtlas.SIFTER, sifter.facing(), MicroAtlas.SIDE_SIFTER, light);
    }

    private void renderOven(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            OvenComponent oven, int light
    ) {
        // Stepped cast-iron smelter with glowing firebox side windows
        drawTexturedBox(poseStack, vc, x0 + 0.004f, y0, z0 + 0.004f,
                x0 + TILE - 0.004f, y0 + 0.140f, z0 + TILE - 0.004f,
                MicroAtlas.OVEN, oven.facing(), MicroAtlas.SIDE_OVEN, LightTexture.FULL_BRIGHT);
        // Mini cast-iron smokestack chimney at back-left corner
        float sx = x0 + 0.014f;
        float sz = z0 + 0.014f;
        drawTexturedBox(poseStack, vc, sx, y0 + 0.140f, sz, sx + 0.036f, y0 + 0.205f, sz + 0.036f,
                MicroAtlas.SIDE_BELT, Direction2D.EAST, MicroAtlas.SIDE_BELT, light);
    }

    private void renderFabricator(
            PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0,
            FabricatorComponent fab, int light
    ) {
        drawTexturedBox(poseStack, vc, x0 + 0.003f, y0, z0 + 0.003f,
                x0 + TILE - 0.003f, y0 + 0.145f, z0 + TILE - 0.003f,
                MicroAtlas.FABRICATOR, fab.facing(), MicroAtlas.SIDE_WASHER, light);
    }

    private void renderTrash(PoseStack poseStack, VertexConsumer vc, float x0, float y0, float z0, int light) {
        drawTexturedBox(poseStack, vc, x0 + 0.008f, y0, z0 + 0.008f,
                x0 + TILE - 0.008f, y0 + 0.078f, z0 + TILE - 0.008f,
                MicroAtlas.TRASH, Direction2D.EAST, MicroAtlas.SIDE_UNDERGROUND, light);
    }

    private void renderEdgePort(
            PoseStack poseStack, VertexConsumer vc, EdgePort port, float yBase, float height, int light
    ) {
        boolean isIn = port.mode() == EdgePort.Mode.INPUT;
        MicroAtlas.TileUV uv = isIn ? MicroAtlas.PORT_IN : MicroAtlas.PORT_OUT;
        Direction2D arrowDir = isIn ? port.inwardDirection() : port.outerSide();

        float x0 = port.microPos().x() * TILE;
        float z0 = port.microPos().z() * TILE;
        float px0 = x0, pz0 = z0, px1 = x0 + TILE, pz1 = z0 + TILE;
        float depth = 0.042f;
        switch (port.outerSide()) {
            case WEST -> { px0 = x0 - 0.022f; px1 = x0 + depth; }
            case EAST -> { px0 = x0 + TILE - depth; px1 = x0 + TILE + 0.022f; }
            case NORTH -> { pz0 = z0 - 0.022f; pz1 = z0 + depth; }
            case SOUTH -> { pz0 = z0 + TILE - depth; pz1 = z0 + TILE + 0.022f; }
        }
        // Render PORT_IN/PORT_OUT on BOTH top and side faces so encased exterior ports glow unmistakably!
        drawTexturedBox(poseStack, vc, px0, yBase, pz0, px1, yBase + height, pz1,
                uv, arrowDir, uv, LightTexture.FULL_BRIGHT);
    }

    /**
     * Renders a crisp pixel-art atom sprite as a raised 3D miniature token riding on a belt.
     */
    private void renderAtomSprite3D(PoseStack poseStack, VertexConsumer vc, float cx, float y, float cz, AtomId atom) {
        MicroAtlas.TileUV uv = MicroAtlas.atomSprite(atom);
        float r = 0.055f;
        float thick = 0.028f;
        // Raised pixel-art top + subtle 3D body so it pops cleanly from every camera angle
        drawRotatedTopQuad(poseStack, vc, cx - r, y + thick, cz - r, cx + r, cz + r, uv, Direction2D.EAST, LightTexture.FULL_BRIGHT);
        drawRotatedTopQuad(poseStack, vc, cx - r, y + thick * 0.5f, cz - r, cx + r, cz + r, uv, Direction2D.EAST, LightTexture.FULL_BRIGHT);
        // Crossed vertical pixel-art card so it reads crisply even from low angles!
        Matrix4f m = poseStack.last().pose();
        uvQuad(vc, m,
                cx - r, y + r * 1.45f, cz,
                cx - r, y, cz,
                cx + r, y, cz,
                cx + r, y + r * 1.45f, cz,
                uv.u0(), uv.v0(), uv.u0(), uv.v1(), uv.u1(), uv.v1(), uv.u1(), uv.v0(),
                1f, 1f, 1f, 0, 0, 1, LightTexture.FULL_BRIGHT);
        uvQuad(vc, m,
                cx, y + r * 1.45f, cz - r,
                cx, y, cz - r,
                cx, y, cz + r,
                cx, y + r * 1.45f, cz + r,
                uv.u0(), uv.v0(), uv.u0(), uv.v1(), uv.u1(), uv.v1(), uv.u1(), uv.v0(),
                1f, 1f, 1f, 1, 0, 0, LightTexture.FULL_BRIGHT);
    }

    private void renderEncasedDetails(
            PoseStack poseStack, MultiBufferSource bufferSource,
            CircuitBoard board, float time, int light
    ) {
        boolean active = board.bakedProfile().map(p -> p.isActive()).orElse(false);
        float pulse = (float) (0.5 + 0.5 * Math.sin(time * 0.14f));
        int ledColor = active ? (pulse > 0.25f ? 0x2EE66B : 0x16A34A) : 0x33CCE3;

        // 1. Solid fullbright status LED bar (must complete before switching buffer!)
        VertexConsumer solidVc = bufferSource.getBuffer(RenderType.entitySolid(WHITE_TEX));
        for (BlockPos2D bp : board.footprint().blocks()) {
            float bx = bp.bx();
            float bz = bp.bz();
            drawSolidBox(poseStack, solidVc, bx + 0.18f, 1.001f, bz + 0.44f,
                    bx + 0.82f, 1.018f, bz + 0.56f, ledColor, LightTexture.FULL_BRIGHT);
        }

        // 2. Seamless continuous brass perimeter frame + riveted I/O port beacons on outer walls
        VertexConsumer atlasVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(MicroAtlas.TEXTURE));
        renderFootprintBrassTrim(poseStack, atlasVc, board.footprint(), 1.000f, 0.036f, 0.060f, light);
        for (EdgePort port : board.ports().values()) {
            renderEdgePort(poseStack, atlasVc, port, 0.34f, 0.32f, light);
        }
    }

    /**
     * Draws a continuous Create-style riveted brass frame ONLY around the true exterior boundary
     * of a multiblock footprint (1x1, 2x2, L-shape, etc.), leaving interior block seams completely clean!
     */
    private void renderFootprintBrassTrim(
            PoseStack poseStack, VertexConsumer vc, BlockFootprint fp,
            float yBase, float height, float width, int light
    ) {
        for (BlockPos2D bp : fp.blocks()) {
            float bx = bp.bx();
            float bz = bp.bz();
            if (!fp.containsBlock(bp.offset(Direction2D.NORTH))) {
                drawTexturedBox(poseStack, vc, bx, yBase, bz, bx + 1.0f, yBase + height, bz + width,
                        MicroAtlas.BRASS_TRIM, Direction2D.EAST, MicroAtlas.BRASS_TRIM, light);
            }
            if (!fp.containsBlock(bp.offset(Direction2D.SOUTH))) {
                drawTexturedBox(poseStack, vc, bx, yBase, bz + 1.0f - width, bx + 1.0f, yBase + height, bz + 1.0f,
                        MicroAtlas.BRASS_TRIM, Direction2D.EAST, MicroAtlas.BRASS_TRIM, light);
            }
            if (!fp.containsBlock(bp.offset(Direction2D.WEST))) {
                drawTexturedBox(poseStack, vc, bx, yBase, bz, bx + width, yBase + height, bz + 1.0f,
                        MicroAtlas.BRASS_TRIM, Direction2D.SOUTH, MicroAtlas.BRASS_TRIM, light);
            }
            if (!fp.containsBlock(bp.offset(Direction2D.EAST))) {
                drawTexturedBox(poseStack, vc, bx + 1.0f - width, yBase, bz, bx + 1.0f, yBase + height, bz + 1.0f,
                        MicroAtlas.BRASS_TRIM, Direction2D.SOUTH, MicroAtlas.BRASS_TRIM, light);
            }
        }
    }

    private static void drawTexturedBox(
            PoseStack poseStack, VertexConsumer vc,
            float x0, float y0, float z0, float x1, float y1, float z1,
            MicroAtlas.TileUV topUv, Direction2D topFacing,
            MicroAtlas.TileUV sideUv, int light
    ) {
        Matrix4f m = poseStack.last().pose();
        // Top (+Y) rotated according to topFacing
        drawRotatedTopQuad(poseStack, vc, x0, y1, z0, x1, z1, topUv, topFacing, light);

        float su0 = sideUv.u0(), sv0 = sideUv.v0(), su1 = sideUv.u1(), sv1 = sideUv.v1();
        // North (-Z)
        uvQuad(vc, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0,
                su0, sv0, su0, sv1, su1, sv1, su1, sv0, 0.88f, 0.88f, 0.88f, 0, 0, -1, light);
        // South (+Z)
        uvQuad(vc, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1,
                su0, sv0, su0, sv1, su1, sv1, su1, sv0, 0.88f, 0.88f, 0.88f, 0, 0, 1, light);
        // West (-X)
        uvQuad(vc, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1,
                su0, sv0, su0, sv1, su1, sv1, su1, sv0, 0.76f, 0.76f, 0.76f, -1, 0, 0, light);
        // East (+X)
        uvQuad(vc, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0,
                su0, sv0, su0, sv1, su1, sv1, su1, sv0, 0.76f, 0.76f, 0.76f, 1, 0, 0, light);
    }

    private static void drawRotatedTopQuad(
            PoseStack poseStack, VertexConsumer vc,
            float x0, float y, float z0, float x1, float z1,
            MicroAtlas.TileUV uv, Direction2D facing, int light
    ) {
        Matrix4f m = poseStack.last().pose();
        float u0 = uv.u0(), v0 = uv.v0(), u1 = uv.u1(), v1 = uv.v1();
        // Base sprite faces EAST (+X). Rotate UVs for NORTH / EAST / SOUTH / WEST.
        switch (facing) {
            case EAST -> uvQuad(vc, m, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0,
                    u0, v0, u0, v1, u1, v1, u1, v0, 1f, 1f, 1f, 0, 1, 0, light);
            case SOUTH -> uvQuad(vc, m, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0,
                    u0, v1, u1, v1, u1, v0, u0, v0, 1f, 1f, 1f, 0, 1, 0, light);
            case WEST -> uvQuad(vc, m, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0,
                    u1, v1, u1, v0, u0, v0, u0, v1, 1f, 1f, 1f, 0, 1, 0, light);
            case NORTH -> uvQuad(vc, m, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0,
                    u1, v0, u0, v0, u0, v1, u1, v1, 1f, 1f, 1f, 0, 1, 0, light);
        }
    }

    private static void drawSolidBox(
            PoseStack poseStack, VertexConsumer vc,
            float x0, float y0, float z0, float x1, float y1, float z1,
            int rgb, int light
    ) {
        Matrix4f m = poseStack.last().pose();
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        uvQuad(vc, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 0, 0, 1, 1, 1, 1, 0, r, g, b, 0, 1, 0, light);
        uvQuad(vc, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, 0, 1, 1, 1, 1, 0, r * 0.85f, g * 0.85f, b * 0.85f, 0, 0, -1, light);
        uvQuad(vc, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 0, 1, 1, 1, 1, 0, r * 0.85f, g * 0.85f, b * 0.85f, 0, 0, 1, light);
        uvQuad(vc, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, 0, 0, 0, 1, 1, 1, 1, 0, r * 0.72f, g * 0.72f, b * 0.72f, -1, 0, 0, light);
        uvQuad(vc, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 0, 0, 0, 1, 1, 1, 1, 0, r * 0.72f, g * 0.72f, b * 0.72f, 1, 0, 0, light);
    }

    private static void uvQuad(
            VertexConsumer vc, Matrix4f m,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3,
            float r, float g, float b,
            float nx, float ny, float nz,
            int light
    ) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, 1.0f).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, 1.0f).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, 1.0f).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, 1.0f).setUv(u3, v3).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }

    @Override
    public AABB getRenderBoundingBox(CircuitBoardBlockEntity be) {
        BlockPos origin = be.getBlockPos();
        if (!be.isLeader()) {
            return new AABB(origin);
        }
        BlockFootprint fp = be.board().footprint();
        double minX = origin.getX() + (fp.minMicroX() / (double) BlockFootprint.TILE_SIZE) - 0.5;
        double maxX = origin.getX() + (fp.maxMicroXExclusive() / (double) BlockFootprint.TILE_SIZE) + 0.5;
        double minZ = origin.getZ() + (fp.minMicroZ() / (double) BlockFootprint.TILE_SIZE) - 0.5;
        double maxZ = origin.getZ() + (fp.maxMicroZExclusive() / (double) BlockFootprint.TILE_SIZE) + 0.5;
        return new AABB(minX, origin.getY(), minZ, maxX, origin.getY() + 2.0, maxZ);
    }

    @Override
    public boolean shouldRenderOffScreen(CircuitBoardBlockEntity be) {
        return be.isLeader();
    }
}
