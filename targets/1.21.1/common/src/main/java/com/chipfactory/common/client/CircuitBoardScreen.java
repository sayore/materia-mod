package com.chipfactory.common.client;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.board.BeltTopology;
import com.chipfactory.core.board.BlockFootprint;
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
import com.chipfactory.core.power.ElectricalSolution;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.core.sim.BakedProfile;
import com.chipfactory.common.blockentity.CircuitBoardBlockEntity;
import com.chipfactory.common.item.ChipCaseItem;
import com.chipfactory.common.network.ModNetworking;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.chipfactory.common.platform.ChipFactoryPlatform;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact, zero-overflow Factorio x Create Circuit Board Console (408x232).
 * Fits cleanly at 1280x720 GUI Scale 3 with 3 tool tabs (LOG / MCH / ELC),
 * Chip-Case stock badges, Heat/Cool telemetry, Undo (Ctrl+Z), and Shift+Click config.
 */
public final class CircuitBoardScreen extends Screen {

    private static final int PANEL_W = 408;
    private static final int PANEL_H = 232;

    private static final int C_OUTLINE    = 0xFF14181E;
    private static final int C_IRON_DARK  = 0xFF212630;
    private static final int C_IRON_MID   = 0xFF2F3745;
    private static final int C_IRON_HI    = 0xFF4B566B;
    private static final int C_BRASS_DK   = 0xFF6B4717;
    private static final int C_BRASS_MID  = 0xFFBD8934;
    private static final int C_BRASS_HI   = 0xFFE8BE5B;
    private static final int C_YEL_HI     = 0xFFFFD644;
    private static final int C_EMERALD    = 0xFF2EE66B;
    private static final int C_AMBER      = 0xFFF59E0B;
    private static final int C_TEXT_MAIN  = 0xFFF1ECE1;
    private static final int C_TEXT_MUTED = 0xFF9AA5B8;

    public enum ToolTab {
        LOGISTICS("LOG"),
        MACHINES("MCH"),
        ELECTRICAL("ELC");

        final String label;
        ToolTab(String label) { this.label = label; }
    }

    private final BlockPos leaderPos;
    private ToolTab activeTab = ToolTab.LOGISTICS;
    private ModNetworking.EditTool selectedTool = ModNetworking.EditTool.BELT;
    private Direction2D selectedFacing = Direction2D.EAST;
    private boolean showPowerOverlay = false;
    private MicroPos lastDraggedTile = null;

    private int panelLeft, panelTop;
    private int canvasX, canvasY, canvasW, canvasH;
    private int gridOriginX, gridOriginY, cellSize, minMx, minMz;

    private int bakeBtnX, bakeBtnY, bakeBtnW, bakeBtnH;
    private int rotBtnX, rotBtnY, rotBtnW, rotBtnH;
    private int pwrBtnX, pwrBtnY, pwrBtnW, pwrBtnH;
    private int undoBtnX, undoBtnY, undoBtnW, undoBtnH;

    private final List<ToolSlot> toolSlots = new ArrayList<>();
    private final List<TabButton> tabButtons = new ArrayList<>();

    private record ToolSlot(
            ModNetworking.EditTool tool, String shortLabel, String fullName,
            MicroAtlas.TileUV icon, int x, int y, int w, int h
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record TabButton(ToolTab tab, int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public CircuitBoardScreen(BlockPos leaderPos) {
        super(Component.literal("Circuit Board Console"));
        this.leaderPos = leaderPos;
    }

    public void setShowPowerOverlay(boolean show) {
        this.showPowerOverlay = show;
    }

    @Override
    protected void init() {
        super.init();
        this.panelLeft = (this.width - PANEL_W) / 2;
        this.panelTop = (this.height - PANEL_H) / 2;
        this.canvasX = panelLeft + 8;
        this.canvasY = panelTop + 24;
        this.canvasW = 218;
        this.canvasH = 164;

        int sideX = panelLeft + 232;
        int sideW = PANEL_W - 240; // 168px

        this.bakeBtnX = sideX;
        this.bakeBtnY = panelTop + 150;
        this.bakeBtnW = sideW;
        this.bakeBtnH = 18;

        int subW = (sideW - 6) / 3;
        this.rotBtnX = sideX;
        this.rotBtnY = panelTop + 171;
        this.rotBtnW = subW;
        this.rotBtnH = 17;

        this.pwrBtnX = sideX + subW + 3;
        this.pwrBtnY = this.rotBtnY;
        this.pwrBtnW = subW;
        this.pwrBtnH = 17;

        this.undoBtnX = sideX + (subW + 3) * 2;
        this.undoBtnY = this.rotBtnY;
        this.undoBtnW = sideW - (subW + 3) * 2;
        this.undoBtnH = 17;

        rebuildPalette();
    }

    private void rebuildPalette() {
        tabButtons.clear();
        int tabX = panelLeft + 8;
        int tabY = panelTop + 195;
        int tabW = 28;
        int tabH = 10;
        ToolTab[] tabs = ToolTab.values();
        for (int i = 0; i < tabs.length; i++) {
            tabButtons.add(new TabButton(tabs[i], tabX + i * (tabW + 2), tabY + i * 0, tabW, tabH));
        }

        toolSlots.clear();
        Object[][] defs = switch (activeTab) {
            case LOGISTICS -> new Object[][]{
                    {ModNetworking.EditTool.BELT,            "Belt",  "Transport Belt (T1)",  MicroAtlas.beltStraight(0)},
                    {ModNetworking.EditTool.BELT_T2,         "Fast",  "Fast Belt (T2 Red)",   MicroAtlas.beltFast(0)},
                    {ModNetworking.EditTool.BELT_T3,         "Expr",  "Express Belt (T3)",    MicroAtlas.beltExpress(0)},
                    {ModNetworking.EditTool.UNDERGROUND_IN,  "UG In", "Underground Entrance", MicroAtlas.UNDERGROUND_IN},
                    {ModNetworking.EditTool.UNDERGROUND_OUT, "UG Out","Underground Exit",     MicroAtlas.UNDERGROUND_OUT},
                    {ModNetworking.EditTool.SPLITTER,        "Split", "Splitter",             MicroAtlas.SPLITTER},
                    {ModNetworking.EditTool.INPUT_PORT,      "In",    "Input Receiver",       MicroAtlas.PORT_IN},
                    {ModNetworking.EditTool.OUTPUT_PORT,     "Out",   "Output Receiver",      MicroAtlas.PORT_OUT},
                    {ModNetworking.EditTool.ERASE,           "Del",   "Remove Tile",          null}
            };
            case MACHINES -> new Object[][]{
                    {ModNetworking.EditTool.WASHER_LV0,      "W-0",   "Washer Lv.0 (1%)",     MicroAtlas.WASHER_LV0},
                    {ModNetworking.EditTool.WASHER_LV1,      "W-1",   "Washer Lv.1 (2.5%)",   MicroAtlas.WASHER_LV1},
                    {ModNetworking.EditTool.WASHER_LV2,      "W-2",   "Washer Lv.2 (5%)",     MicroAtlas.WASHER_LV2},
                    {ModNetworking.EditTool.SIFTER,          "Sift",  "Tailings Sifter",      MicroAtlas.SIFTER},
                    {ModNetworking.EditTool.OVEN,            "Oven",  "Micro-Oven",           MicroAtlas.OVEN},
                    {ModNetworking.EditTool.FABRICATOR,      "Fab",   "Component Fabricator", MicroAtlas.FABRICATOR},
                    {ModNetworking.EditTool.TRASH,           "Trash", "Slag Incinerator",     MicroAtlas.TRASH},
                    {ModNetworking.EditTool.ERASE,           "Del",   "Remove Tile",          null}
            };
            case ELECTRICAL -> new Object[][]{
                    {ModNetworking.EditTool.POWER_SOURCE_5V, "5V",    "5V Power Terminal",    MicroAtlas.POWER_SOURCE},
                    {ModNetworking.EditTool.POWER_SOURCE,    "12V",   "12V Power Terminal",   MicroAtlas.POWER_SOURCE},
                    {ModNetworking.EditTool.POWER_SOURCE_24V,"24V",   "24V Power Terminal",   MicroAtlas.POWER_SOURCE},
                    {ModNetworking.EditTool.POWER_TRACE,     "Wire",  "Copper Power Trace",   MicroAtlas.POWER_TRACE},
                    {ModNetworking.EditTool.RESISTOR_1,      "1Ω",    "1 Ohm Resistor",       MicroAtlas.RESISTOR},
                    {ModNetworking.EditTool.RESISTOR,        "2Ω",    "2 Ohm Resistor",       MicroAtlas.RESISTOR},
                    {ModNetworking.EditTool.RESISTOR_5,      "5Ω",    "5 Ohm Resistor",       MicroAtlas.RESISTOR},
                    {ModNetworking.EditTool.RESISTOR_10,     "10Ω",   "10 Ohm Resistor",      MicroAtlas.RESISTOR},
                    {ModNetworking.EditTool.ERASE,           "Del",   "Remove Tile",          null}
            };
        };

        int slotW = 31;
        int slotH = 27;
        int gap = 2;
        int startX = panelLeft + 102;
        int y = panelTop + 198;
        for (int i = 0; i < defs.length; i++) {
            toolSlots.add(new ToolSlot(
                    (ModNetworking.EditTool) defs[i][0],
                    (String) defs[i][1],
                    (String) defs[i][2],
                    (MicroAtlas.TileUV) defs[i][3],
                    startX + i * (slotW + gap), y, slotW, slotH
            ));
        }
    }

    private void rotateFacing() {
        selectedFacing = selectedFacing.rotateCW();
    }

    private CircuitBoardBlockEntity resolveLeader() {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        if (level.getBlockEntity(leaderPos) instanceof CircuitBoardBlockEntity be) {
            return be.resolveLeader();
        }
        return null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        CircuitBoardBlockEntity leader = resolveLeader();
        if (leader != null) {
            CircuitBoard board = leader.board();
            boolean baked = board.state() == BoardState.BAKED;

            drawBevelPanel(g, panelLeft - 2, panelTop - 2, PANEL_W + 4, PANEL_H + 4, C_BRASS_DK, C_BRASS_MID, C_BRASS_HI, C_OUTLINE);
            drawBevelPanel(g, panelLeft, panelTop, PANEL_W, PANEL_H, C_OUTLINE, C_IRON_DARK, C_IRON_HI, C_OUTLINE);

            drawRivet(g, panelLeft + 2, panelTop + 2);
            drawRivet(g, panelLeft + PANEL_W - 5, panelTop + 2);

            // Header Bar
            g.fill(panelLeft + 1, panelTop + 1, panelLeft + PANEL_W - 1, panelTop + 19, C_IRON_MID);
            for (int x = panelLeft + 2; x < panelLeft + PANEL_W - 2; x += 6) {
                int stripeCol = ((x / 6) % 2 == 0) ? (baked ? C_AMBER : C_BRASS_MID) : C_OUTLINE;
                g.fill(x, panelTop + 19, Math.min(x + 6, panelLeft + PANEL_W - 2), panelTop + 21, stripeCol);
            }
            g.drawString(this.font, "FACTORY ON A CHIP • CONSOLE", panelLeft + 8, panelTop + 6, C_TEXT_MAIN, true);

            String badge = baked ? "BAKED O(1)" : "UNBAKED LIVE";
            int badgeCol = baked ? C_YEL_HI : C_EMERALD;
            int badgeBg = baked ? 0xFF3B2406 : 0xFF0A2E1A;
            int badgeW = this.font.width(badge) + 10;
            int badgeX = panelLeft + PANEL_W - badgeW - 8;
            g.fill(badgeX, panelTop + 4, badgeX + badgeW, panelTop + 16, badgeBg);
            g.renderOutline(badgeX, panelTop + 4, badgeW, 12, badgeCol);
            g.drawString(this.font, badge, badgeX + 5, panelTop + 6, badgeCol, false);

            renderBoardCanvas(g, board, mouseX, mouseY, partialTick);
            renderSidebar(g, leader, board, mouseX, mouseY);
            renderToolPalette(g, mouseX, mouseY);
        }
    }

    private void renderBoardCanvas(GuiGraphics g, CircuitBoard board, int mouseX, int mouseY, float partialTick) {
        drawBevelPanel(g, canvasX - 1, canvasY - 1, canvasW + 2, canvasH + 2, C_IRON_HI, 0xFF0A0F14, C_OUTLINE, C_OUTLINE);

        BlockFootprint fp = board.footprint();
        this.minMx = fp.minMicroX();
        this.minMz = fp.minMicroZ();
        int tilesW = fp.maxMicroXExclusive() - minMx;
        int tilesH = fp.maxMicroZExclusive() - minMz;

        int pad = 8;
        this.cellSize = Math.max(5, Math.min((canvasW - pad * 2) / Math.max(1, tilesW),
                (canvasH - pad * 2 - 11) / Math.max(1, tilesH)));
        int gridPxW = tilesW * cellSize;
        int gridPxH = tilesH * cellSize;
        this.gridOriginX = canvasX + (canvasW - gridPxW) / 2;
        this.gridOriginY = canvasY + (canvasH - 11 - gridPxH) / 2;

        long animTick = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0L;
        int beltFrame = (int) ((animTick / 2L) & 3L);

        for (int tz = 0; tz < tilesH; tz++) {
            for (int tx = 0; tx < tilesW; tx++) {
                MicroPos mp = new MicroPos(minMx + tx, minMz + tz);
                int cx = gridOriginX + tx * cellSize;
                int cy = gridOriginY + tz * cellSize;

                if (!fp.containsMicro(mp)) {
                    g.fill(cx, cy, cx + cellSize, cy + cellSize, ((tx + tz) % 2 == 0) ? 0xFF0B0F15 : 0xFF090D12);
                    continue;
                }

                drawRotatedTile(g, MicroAtlas.PCB_EMPTY, Direction2D.EAST, cx, cy, cellSize);

                PowerTile pt = board.powerTileAt(mp);
                if (pt != null) {
                    MicroAtlas.TileUV ptUv = switch (pt.kind()) {
                        case TRACE -> MicroAtlas.POWER_TRACE;
                        case RESISTOR -> MicroAtlas.RESISTOR;
                        case POWER_SOURCE -> MicroAtlas.POWER_SOURCE;
                    };
                    drawRotatedTile(g, ptUv, Direction2D.EAST, cx, cy, cellSize);
                }

                if (mp.localX() == 0) {
                    g.fill(cx, cy, cx + 1, cy + cellSize, fp.isOuterEdge(mp, Direction2D.WEST) ? C_BRASS_HI : 0x66BD8934);
                }
                if (mp.localZ() == 0) {
                    g.fill(cx, cy, cx + cellSize, cy + 1, fp.isOuterEdge(mp, Direction2D.NORTH) ? C_BRASS_HI : 0x66BD8934);
                }
                if (fp.isOuterEdge(mp, Direction2D.EAST)) {
                    g.fill(cx + cellSize - 1, cy, cx + cellSize, cy + cellSize, C_BRASS_HI);
                }
                if (fp.isOuterEdge(mp, Direction2D.SOUTH)) {
                    g.fill(cx, cy + cellSize - 1, cx + cellSize, cy + cellSize, C_BRASS_HI);
                }

                MicroComponent comp = board.componentAt(mp);
                if (comp != null) {
                    renderTileComponent(g, board, mp, comp, cx, cy, cellSize, beltFrame, animTick, partialTick);
                }
            }
        }

        ElectricalSolution powerSol = showPowerOverlay ? board.electricalSolution() : null;
        if (powerSol != null && powerSol.hasPowerNetwork()) {
            for (var entry : powerSol.voltageByTile().entrySet()) {
                MicroPos mp = entry.getKey();
                if (!fp.containsMicro(mp)) continue;
                int hx = gridOriginX + (mp.x() - minMx) * cellSize;
                int hy = gridOriginY + (mp.z() - minMz) * cellSize;
                double v = entry.getValue();
                double q = powerSol.heatAt(mp);
                int heatCol = q > 4.0 ? 0xAAEF4444 : (v >= 10.0 ? 0x88FACC15 : (v >= 4.0 ? 0x8822C55E : 0x8838BDF8));
                g.fill(hx, hy, hx + cellSize, hy + cellSize, heatCol);
            }
        }

        for (var entry : board.components().entrySet()) {
            if (entry.getValue() instanceof UndergroundBeltComponent ug
                    && ug.mode() == UndergroundBeltComponent.Mode.ENTRANCE) {
                MicroPos start = entry.getKey();
                MicroPos end = BeltTopology.findPairedExit(board, start, ug.facing());
                if (end != null) {
                    int x0 = gridOriginX + (start.x() - minMx) * cellSize + cellSize / 2;
                    int y0 = gridOriginY + (start.z() - minMz) * cellSize + cellSize / 2;
                    int x1 = gridOriginX + (end.x() - minMx) * cellSize + cellSize / 2;
                    int y1 = gridOriginY + (end.z() - minMz) * cellSize + cellSize / 2;
                    drawDashedLine(g, x0, y0, x1, y1, 0xCCFFD644);
                }
            }
        }

        for (EdgePort port : board.ports().values()) {
            int tx = port.microPos().x() - minMx;
            int tz = port.microPos().z() - minMz;
            int cx = gridOriginX + tx * cellSize;
            int cy = gridOriginY + tz * cellSize;
            boolean isIn = port.mode() == EdgePort.Mode.INPUT;
            MicroAtlas.TileUV uv = isIn ? MicroAtlas.PORT_IN : MicroAtlas.PORT_OUT;
            Direction2D arrowDir = isIn ? port.inwardDirection() : port.outerSide();
            int offset = Math.max(3, cellSize / 2);
            drawRotatedTile(g, uv, arrowDir, cx + port.outerSide().dx() * offset, cy + port.outerSide().dz() * offset, cellSize);
        }

        MicroPos hovered = screenToMicroPos(mouseX, mouseY);
        if (hovered != null && fp.containsMicro(hovered)) {
            int hx = gridOriginX + (hovered.x() - minMx) * cellSize;
            int hy = gridOriginY + (hovered.z() - minMz) * cellSize;
            MicroAtlas.TileUV ghostUv = toolPreviewSprite(selectedTool, beltFrame);
            if (ghostUv != null) {
                RenderSystem.setShaderColor(1f, 1f, 1f, 0.55f);
                drawRotatedTile(g, ghostUv, selectedFacing, hx, hy, cellSize);
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            }
            g.renderOutline(hx, hy, cellSize, cellSize, C_YEL_HI);

            String info = "(" + hovered.x() + "," + hovered.z() + ")";
            if (powerSol != null && powerSol.hasPowerNetwork() && powerSol.voltageByTile().containsKey(hovered)) {
                info += String.format(" %.1fV | %.2fA | %.1fW",
                        powerSol.voltageAt(hovered), powerSol.currentAt(hovered), powerSol.heatAt(hovered));
            } else {
                MicroComponent c = board.componentAt(hovered);
                if (c != null) info += " " + c.type().name() + " [" + c.facing().name().charAt(0) + "]";
            }
            g.drawString(this.font, info, canvasX + 4, canvasY + canvasH - 10, C_TEXT_MAIN, false);
        } else if (powerSol != null && powerSol.hasPowerNetwork()) {
            g.drawString(this.font, String.format("U=R*I: %.1fW (FE/t) | %.1fW Heat",
                    powerSol.totalPowerWatts(), powerSol.totalHeatWatts()),
                    canvasX + 4, canvasY + canvasH - 10, C_YEL_HI, false);
        } else {
            g.drawString(this.font, "L:Place  R:Del  Shift+L:Cfg  Ctrl+Z:Undo",
                    canvasX + 4, canvasY + canvasH - 10, C_TEXT_MUTED, false);
        }
    }

    private void renderTileComponent(
            GuiGraphics g, CircuitBoard board, MicroPos mp, MicroComponent comp,
            int cx, int cy, int s, int beltFrame, long animTick, float partialTick
    ) {
        if (comp instanceof BeltComponent belt) {
            BeltTopology.BeltShape shape = BeltTopology.resolveBeltShape(board, mp, belt.facing());
            MicroAtlas.TileUV straightUv = switch (belt.tier()) {
                case 2 -> MicroAtlas.beltFast(beltFrame);
                case 3 -> MicroAtlas.beltExpress(beltFrame);
                default -> MicroAtlas.beltStraight(beltFrame);
            };
            MicroAtlas.TileUV uv = switch (shape) {
                case STRAIGHT -> straightUv;
                case CURVE_FROM_LEFT -> MicroAtlas.beltCurveLeft(beltFrame);
                case CURVE_FROM_RIGHT -> MicroAtlas.beltCurveRight(beltFrame);
            };
            drawRotatedTile(g, uv, belt.facing(), cx, cy, s);
            if (belt.heldAtom() != null) {
                float slide = (((animTick + partialTick) * 0.25f) % 1.0f - 0.5f) * (s * 0.35f);
                int ox = Math.round(belt.facing().dx() * slide);
                int oz = Math.round(belt.facing().dz() * slide);
                drawRotatedTile(g, MicroAtlas.atomSprite(belt.heldAtom()), Direction2D.EAST, cx + ox, cy + oz, s);
            }
        } else if (comp instanceof UndergroundBeltComponent ug) {
            MicroAtlas.TileUV uv = ug.mode() == UndergroundBeltComponent.Mode.ENTRANCE
                    ? MicroAtlas.UNDERGROUND_IN : MicroAtlas.UNDERGROUND_OUT;
            drawRotatedTile(g, uv, ug.facing(), cx, cy, s);
            if (ug.heldAtom() != null) {
                drawRotatedTile(g, MicroAtlas.atomSprite(ug.heldAtom()), Direction2D.EAST, cx, cy, s);
            }
        } else if (comp instanceof SplitterComponent splitter) {
            drawRotatedTile(g, MicroAtlas.SPLITTER, splitter.facing(), cx, cy, s);
            if (splitter.heldAtom() != null) {
                drawRotatedTile(g, MicroAtlas.atomSprite(splitter.heldAtom()), Direction2D.EAST, cx, cy, s);
            }
        } else if (comp instanceof WasherComponent washer) {
            MicroAtlas.TileUV uv = switch (washer.tier()) {
                case 0 -> MicroAtlas.WASHER_LV0;
                case 1 -> MicroAtlas.WASHER_LV1;
                default -> MicroAtlas.WASHER_LV2;
            };
            drawRotatedTile(g, uv, washer.facing(), cx, cy, s);
        } else if (comp instanceof SifterComponent sifter) {
            drawRotatedTile(g, MicroAtlas.SIFTER, sifter.facing(), cx, cy, s);
        } else if (comp instanceof OvenComponent oven) {
            drawRotatedTile(g, MicroAtlas.OVEN, oven.facing(), cx, cy, s);
        } else if (comp instanceof FabricatorComponent fab) {
            drawRotatedTile(g, MicroAtlas.FABRICATOR, fab.facing(), cx, cy, s);
        } else if (comp instanceof TrashComponent) {
            drawRotatedTile(g, MicroAtlas.TRASH, Direction2D.EAST, cx, cy, s);
        }
    }

    private void drawRotatedTile(GuiGraphics g, MicroAtlas.TileUV uv, Direction2D facing, int x, int y, int size) {
        float angle = switch (facing) {
            case EAST -> 0f;
            case SOUTH -> 90f;
            case WEST -> 180f;
            case NORTH -> 270f;
        };
        g.pose().pushPose();
        g.pose().translate(x + size / 2.0f, y + size / 2.0f, 0f);
        if (angle != 0f) {
            g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        }
        g.pose().translate(-size / 2.0f, -size / 2.0f, 0f);
        RenderSystem.enableBlend();
        g.blit(MicroAtlas.TEXTURE, 0, 0, size, size,
                uv.pxX(), uv.pxY(), MicroAtlas.TILE_PX, MicroAtlas.TILE_PX,
                MicroAtlas.ATLAS_PX, MicroAtlas.ATLAS_PX);
        g.pose().popPose();
    }

    private void renderSidebar(GuiGraphics g, CircuitBoardBlockEntity leader, CircuitBoard board, int mouseX, int mouseY) {
        int sx = panelLeft + 232;
        int sy = panelTop + 24;
        int sw = PANEL_W - 240;
        boolean baked = board.state() == BoardState.BAKED;

        // Telemetry Card
        drawBevelPanel(g, sx, sy, sw, 56, C_IRON_HI, 0xFF171C24, C_OUTLINE, C_OUTLINE);
        g.fill(sx + 1, sy + 1, sx + sw - 1, sy + 12, C_IRON_MID);
        g.drawString(this.font, "TELEMETRY", sx + 5, sy + 3, C_BRASS_HI, false);
        g.drawString(this.font, board.footprint().blockCount() + " Blk (" + board.footprint().microTileCount() + "t)",
                sx + 5, sy + 15, C_TEXT_MAIN, false);

        double coolW = leader.coolingCapacityWatts();
        if (baked && board.bakedProfile().isPresent()) {
            BakedProfile p = board.bakedProfile().get();
            g.drawString(this.font, String.format("In:%.1f/s Out:%.2f/s", p.totalInputPerSecond(), p.totalOutputPerSecond()),
                    sx + 5, sy + 27, C_EMERALD, false);
            boolean hot = p.heatPerTick() > coolW;
            g.drawString(this.font, String.format("%.0fFE/t  H:%.0f/%.0fW", p.averageFePerTick(), p.heatPerTick(), coolW),
                    sx + 5, sy + 39, hot ? 0xFFEF4444 : C_YEL_HI, false);
        } else {
            g.drawString(this.font, "Tiles:" + board.components().size() + " Ports:" + board.ports().size(),
                    sx + 5, sy + 27, C_TEXT_MAIN, false);
            g.drawString(this.font, String.format("Cooling: %.0fW", coolW),
                    sx + 5, sy + 39, C_EMERALD, false);
        }

        // Edge Port Buffers Card
        int by = sy + 60;
        int bh = 62;
        drawBevelPanel(g, sx, by, sw, bh, C_IRON_HI, 0xFF171C24, C_OUTLINE, C_OUTLINE);
        g.fill(sx + 1, by + 1, sx + sw - 1, by + 12, C_IRON_MID);
        g.drawString(this.font, "PORT BUFFERS", sx + 5, by + 3, C_BRASS_HI, false);

        int rowY = by + 14;
        for (EdgePort port : board.ports().values()) {
            if (rowY > by + bh - 12) break;
            boolean isIn = port.mode() == EdgePort.Mode.INPUT;
            int modeCol = isIn ? C_EMERALD : C_AMBER;
            AtomId topAtom = port.buffer().peekAny();
            long stored = port.buffer().totalStored();
            long cap = port.buffer().capacity();

            String name = (isIn ? "I:" : "O:") + port.id();
            if (name.length() > 14) name = name.substring(0, 14);
            g.drawString(this.font, name, sx + 5, rowY, modeCol, false);
            String countStr = String.valueOf(stored);
            g.drawString(this.font, countStr, sx + sw - this.font.width(countStr) - 5, rowY,
                    topAtom != null ? AtomColors.argb(topAtom) : C_TEXT_MUTED, false);

            int barX = sx + 5;
            int barY = rowY + 9;
            int barW = sw - 10;
            g.fill(barX, barY, barX + barW, barY + 2, C_OUTLINE);
            int filled = (int) Math.round(barW * Math.min(1.0, stored / (double) Math.max(1L, cap)));
            if (filled > 0) {
                g.fill(barX, barY, barX + filled, barY + 2, topAtom != null ? AtomColors.argb(topAtom) : modeCol);
            }
            rowY += 12;
        }

        // Action Buttons
        boolean hoverBake = inside(mouseX, mouseY, bakeBtnX, bakeBtnY, bakeBtnW, bakeBtnH);
        int bFill = baked ? (hoverBake ? 0xFF1A4731 : 0xFF123624) : (hoverBake ? 0xFF9C691F : 0xFF7D5216);
        drawBevelPanel(g, bakeBtnX, bakeBtnY, bakeBtnW, bakeBtnH,
                baked ? 0xFF0A1F14 : C_BRASS_DK, bFill, baked ? C_EMERALD : C_YEL_HI, C_OUTLINE);
        String bakeText = baked ? "UNBAKE (EDIT)" : "BAKE & ENCASE";
        g.drawString(this.font, bakeText, bakeBtnX + (bakeBtnW - this.font.width(bakeText)) / 2, bakeBtnY + 5,
                baked ? C_EMERALD : 0xFFFFF4C2, true);

        boolean hoverRot = inside(mouseX, mouseY, rotBtnX, rotBtnY, rotBtnW, rotBtnH);
        drawBevelPanel(g, rotBtnX, rotBtnY, rotBtnW, rotBtnH, C_OUTLINE,
                hoverRot ? 0xFF3D4859 : C_IRON_MID, hoverRot ? C_BRASS_HI : C_IRON_HI, C_OUTLINE);
        String rotText = selectedFacing.name().charAt(0) + "[R]";
        g.drawString(this.font, rotText, rotBtnX + (rotBtnW - this.font.width(rotText)) / 2, rotBtnY + 5, C_TEXT_MAIN, true);

        boolean hoverPwr = inside(mouseX, mouseY, pwrBtnX, pwrBtnY, pwrBtnW, pwrBtnH);
        drawBevelPanel(g, pwrBtnX, pwrBtnY, pwrBtnW, pwrBtnH, C_OUTLINE,
                showPowerOverlay ? 0xFF4A3510 : (hoverPwr ? 0xFF3D4859 : C_IRON_MID),
                showPowerOverlay ? C_YEL_HI : C_IRON_HI, C_OUTLINE);
        String pwrText = "V[V]";
        g.drawString(this.font, pwrText, pwrBtnX + (pwrBtnW - this.font.width(pwrText)) / 2, pwrBtnY + 5,
                showPowerOverlay ? C_YEL_HI : C_TEXT_MAIN, true);

        boolean hoverUndo = inside(mouseX, mouseY, undoBtnX, undoBtnY, undoBtnW, undoBtnH);
        drawBevelPanel(g, undoBtnX, undoBtnY, undoBtnW, undoBtnH, C_OUTLINE,
                hoverUndo ? 0xFF3D4859 : C_IRON_MID, hoverUndo ? C_BRASS_HI : C_IRON_HI, C_OUTLINE);
        String undoText = "UNDO";
        g.drawString(this.font, undoText, undoBtnX + (undoBtnW - this.font.width(undoText)) / 2, undoBtnY + 5, C_TEXT_MAIN, true);
    }

    private void renderToolPalette(GuiGraphics g, int mouseX, int mouseY) {
        // 3 Tab Buttons on the left
        for (TabButton tb : tabButtons) {
            boolean active = tb.tab() == activeTab;
            drawBevelPanel(g, tb.x(), tb.y(), tb.w(), tb.h() + 14,
                    C_OUTLINE, active ? 0xFF332814 : C_IRON_DARK, active ? C_YEL_HI : C_IRON_HI, C_OUTLINE);
            g.drawString(this.font, tb.tab().label, tb.x() + 5, tb.y() + 8, active ? C_YEL_HI : C_TEXT_MUTED, false);
        }

        var player = Minecraft.getInstance().player;
        boolean survival = player != null && !player.getAbilities().instabuild;

        ToolSlot hoveredSlot = null;
        for (ToolSlot slot : toolSlots) {
            boolean selected = slot.tool() == selectedTool;
            boolean hovered = slot.contains(mouseX, mouseY);
            if (hovered) hoveredSlot = slot;

            int bg = selected ? 0xFF332814 : (hovered ? C_IRON_MID : C_IRON_DARK);
            int hi = selected ? C_YEL_HI : (hovered ? C_BRASS_HI : C_IRON_HI);
            drawBevelPanel(g, slot.x(), slot.y(), slot.w(), slot.h(), selected ? C_BRASS_DK : C_OUTLINE, bg, hi, C_OUTLINE);

            if (slot.icon() != null) {
                drawRotatedTile(g, slot.icon(), Direction2D.EAST, slot.x() + (slot.w() - 14) / 2, slot.y() + 2, 14);
            } else {
                g.drawString(this.font, "X", slot.x() + (slot.w() - 6) / 2, slot.y() + 5, 0xFFEF4444, true);
            }

            int lw = this.font.width(slot.shortLabel());
            g.drawString(this.font, slot.shortLabel(), slot.x() + (slot.w() - lw) / 2, slot.y() + 17,
                    selected ? C_YEL_HI : C_TEXT_MAIN, false);

            if (survival && player != null) {
                String key = ChipCaseItem.toolToPartKey(slot.tool());
                if (key != null) {
                    int cnt = ChipCaseItem.getPartCount(player, key);
                    String cs = String.valueOf(cnt);
                    g.drawString(this.font, cs, slot.x() + slot.w() - this.font.width(cs) - 2, slot.y() + 2,
                            cnt > 0 ? C_EMERALD : 0xFFEF4444, false);
                }
            }
        }

        if (hoveredSlot != null) {
            g.renderTooltip(this.font, Component.literal(hoveredSlot.fullName()), mouseX, mouseY);
        }
    }

    private static MicroAtlas.TileUV toolPreviewSprite(ModNetworking.EditTool tool, int beltFrame) {
        return switch (tool) {
            case BELT -> MicroAtlas.beltStraight(beltFrame);
            case BELT_T2 -> MicroAtlas.beltFast(beltFrame);
            case BELT_T3 -> MicroAtlas.beltExpress(beltFrame);
            case UNDERGROUND_IN -> MicroAtlas.UNDERGROUND_IN;
            case UNDERGROUND_OUT -> MicroAtlas.UNDERGROUND_OUT;
            case SPLITTER -> MicroAtlas.SPLITTER;
            case WASHER_LV0 -> MicroAtlas.WASHER_LV0;
            case WASHER_LV1 -> MicroAtlas.WASHER_LV1;
            case WASHER_LV2 -> MicroAtlas.WASHER_LV2;
            case SIFTER -> MicroAtlas.SIFTER;
            case OVEN -> MicroAtlas.OVEN;
            case FABRICATOR -> MicroAtlas.FABRICATOR;
            case TRASH -> MicroAtlas.TRASH;
            case POWER_SOURCE, POWER_SOURCE_5V, POWER_SOURCE_24V -> MicroAtlas.POWER_SOURCE;
            case POWER_TRACE -> MicroAtlas.POWER_TRACE;
            case RESISTOR, RESISTOR_1, RESISTOR_5, RESISTOR_10 -> MicroAtlas.RESISTOR;
            case INPUT_PORT -> MicroAtlas.PORT_IN;
            case OUTPUT_PORT -> MicroAtlas.PORT_OUT;
            case ERASE -> null;
        };
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void drawBevelPanel(GuiGraphics g, int x, int y, int w, int h, int dark, int fill, int hi, int outline) {
        g.fill(x, y, x + w, y + h, outline);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, hi);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, hi);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, dark);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, dark);
    }

    private static void drawRivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 3, y + 3, C_OUTLINE);
        g.fill(x, y, x + 2, y + 2, C_BRASS_HI);
    }

    private static void drawDashedLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx = Integer.compare(x1, x0);
        int dy = Integer.compare(y1, y0);
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            if ((i / 3) % 2 == 0) {
                g.fill(x0 + dx * i - 1, y0 + dy * i - 1, x0 + dx * i + 1, y0 + dy * i + 1, color);
            }
        }
    }

    private MicroPos screenToMicroPos(double mouseX, double mouseY) {
        if (cellSize <= 0) return null;
        int tx = (int) Math.floor((mouseX - gridOriginX) / cellSize);
        int tz = (int) Math.floor((mouseY - gridOriginY) / cellSize);
        if (mouseX < gridOriginX || mouseY < gridOriginY) return null;
        return new MicroPos(minMx + tx, minMz + tz);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inside(mouseX, mouseY, bakeBtnX, bakeBtnY, bakeBtnW, bakeBtnH)) {
            ChipFactoryPlatform.sendToServer(new ModNetworking.BoardToggleBakePayload(leaderPos));
            return true;
        }
        if (button == 0 && inside(mouseX, mouseY, rotBtnX, rotBtnY, rotBtnW, rotBtnH)) {
            rotateFacing();
            return true;
        }
        if (button == 0 && inside(mouseX, mouseY, pwrBtnX, pwrBtnY, pwrBtnW, pwrBtnH)) {
            showPowerOverlay = !showPowerOverlay;
            return true;
        }
        if (button == 0 && inside(mouseX, mouseY, undoBtnX, undoBtnY, undoBtnW, undoBtnH)) {
            ChipFactoryPlatform.sendToServer(new ModNetworking.BoardUndoPayload(leaderPos));
            return true;
        }
        for (TabButton tb : tabButtons) {
            if (tb.contains(mouseX, mouseY)) {
                this.activeTab = tb.tab();
                rebuildPalette();
                if (!toolSlots.isEmpty()) {
                    this.selectedTool = toolSlots.get(0).tool();
                }
                return true;
            }
        }
        for (ToolSlot slot : toolSlots) {
            if (slot.contains(mouseX, mouseY)) {
                this.selectedTool = slot.tool();
                return true;
            }
        }

        CircuitBoardBlockEntity leader = resolveLeader();
        if (leader != null) {
            MicroPos clicked = screenToMicroPos(mouseX, mouseY);
            if (clicked != null && leader.board().footprint().containsMicro(clicked)) {
                if (button == 2 || (button == 0 && hasShiftDown())) {
                    ChipFactoryPlatform.sendToServer(new ModNetworking.BoardConfigPayload(leaderPos, clicked.x(), clicked.z()));
                    return true;
                }
                this.lastDraggedTile = clicked;
                ModNetworking.EditTool toolToApply = (button == 1) ? ModNetworking.EditTool.ERASE : selectedTool;
                ChipFactoryPlatform.sendToServer(new ModNetworking.BoardEditPayload(
                        leaderPos, clicked.x(), clicked.z(), toolToApply.ordinal(), selectedFacing.ordinal()
                ));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && (selectedTool == ModNetworking.EditTool.BELT
                || selectedTool == ModNetworking.EditTool.BELT_T2
                || selectedTool == ModNetworking.EditTool.BELT_T3)) {
            CircuitBoardBlockEntity leader = resolveLeader();
            MicroPos curr = screenToMicroPos(mouseX, mouseY);
            if (leader != null && curr != null
                    && leader.board().footprint().containsMicro(curr)
                    && !curr.equals(lastDraggedTile)) {
                Direction2D dragDir = selectedFacing;
                if (lastDraggedTile != null) {
                    int dx = curr.x() - lastDraggedTile.x();
                    int dz = curr.z() - lastDraggedTile.z();
                    if (Math.abs(dx) >= Math.abs(dz) && dx != 0) {
                        dragDir = dx > 0 ? Direction2D.EAST : Direction2D.WEST;
                    } else if (dz != 0) {
                        dragDir = dz > 0 ? Direction2D.SOUTH : Direction2D.NORTH;
                    }
                    selectedFacing = dragDir;
                }
                lastDraggedTile = curr;
                ChipFactoryPlatform.sendToServer(new ModNetworking.BoardEditPayload(
                        leaderPos, curr.x(), curr.z(), selectedTool.ordinal(), dragDir.ordinal()
                ));
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        lastDraggedTile = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_R) {
            rotateFacing();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_V) {
            showPowerOverlay = !showPowerOverlay;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_Z && hasControlDown()) {
            ChipFactoryPlatform.sendToServer(new ModNetworking.BoardUndoPayload(leaderPos));
            return true;
        }
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            int idx = keyCode - GLFW.GLFW_KEY_1;
            if (idx < toolSlots.size()) {
                selectedTool = toolSlots.get(idx).tool();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
