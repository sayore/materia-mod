#!/usr/bin/env python3
"""
Procedural Pixel-Art Asset Generator for Factory on a Chip (chipfactory).
Riffs on Factorio's industrial yellow/steel readability + Create's riveted brass/iron craftsmanship.
Generates:
  - Custom 16x16 / 32x32 block & item textures (Dissolver, Solidifier, Circuit Board, Encased Casing, Chip Wrench)
  - 256x256 Micro-Tile Pixel-Art Atlas (16x16 tiles of 16x16px) used by BOTH the 3D Diorama Renderer and 2D Board Editor UI.
"""

import math
import os
from PIL import Image

ASSETS_ROOT = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "neoforge-1.21.1", "src", "main", "resources", "assets", "chipfactory", "textures"
)

def hx(s, a=255):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)

# Cohesive Factorio x Create Industrial Palette
IRON_OUT  = hx("#181C22")
IRON_DARK = hx("#282F3A")
IRON_MID  = hx("#3E4756")
IRON_HI   = hx("#5A667A")
IRON_SPEC = hx("#8391A8")

BRASS_OUT  = hx("#4A3010")
BRASS_DARK = hx("#7E541D")
BRASS_MID  = hx("#BD8934")
BRASS_HI   = hx("#E6B955")
BRASS_SPEC = hx("#FFF0A6")

COPPER_DARK = hx("#7A3A1E")
COPPER_MID  = hx("#B85D34")
COPPER_HI   = hx("#E08655")

YEL_DARK = hx("#8C620C")
YEL_MID  = hx("#D9A016")
YEL_HI   = hx("#FFD644")

PCB_OUT   = hx("#081E17")
PCB_DARK  = hx("#0D2F24")
PCB_MID   = hx("#124233")
PCB_TRACE = hx("#1C5E48")
PCB_BRIGHT= hx("#2A7D60")

CYAN_DARK = hx("#0B3E52")
CYAN_MID  = hx("#1585A6")
CYAN_HI   = hx("#33CCE3")
CYAN_GLOW = hx("#B8F7FF")

FIRE_DARK = hx("#591807")
FIRE_MID  = hx("#BD390C")
FIRE_HI   = hx("#FF7B1C")
FIRE_GLOW = hx("#FFE373")

EMERALD_DARK = hx("#0D5929")
EMERALD_HI   = hx("#2EE66B")
EMERALD_GLOW = hx("#A8FFC4")

AMBER_DARK = hx("#7A3E08")
AMBER_HI   = hx("#F59E0B")
AMBER_GLOW = hx("#FDE047")

RED_DARK = hx("#5C1010")
RED_HI   = hx("#E03131")

FAST_RED_DARK = hx("#8A1C14")
FAST_RED_MID  = hx("#D93829")
FAST_RED_HI   = hx("#FF6B5B")

EXP_BLUE_DARK = hx("#124182")
EXP_BLUE_MID  = hx("#2578D9")
EXP_BLUE_HI   = hx("#5CC2FF")
STEEL_BRIGHT  = hx("#B8C7DE")

TRANS = (0, 0, 0, 0)


def px(img, x, y, col):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), col)


def rect(img, x0, y0, x1, y1, col):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(img, x, y, col)


def frame(img, x0, y0, x1, y1, col):
    for x in range(x0, x1):
        px(img, x, y0, col)
        px(img, x, y1 - 1, col)
    for y in range(y0, y1):
        px(img, x0, y, col)
        px(img, x1 - 1, y, col)


def bevel_box(img, x0, y0, x1, y1, dark, mid, hi, out=None):
    if out:
        frame(img, x0, y0, x1, y1, out)
        x0, y0, x1, y1 = x0 + 1, y0 + 1, x1 - 1, y1 - 1
    rect(img, x0, y0, x1, y1, mid)
    for x in range(x0, x1):
        px(img, x, y0, hi)
        px(img, x, y1 - 1, dark)
    for y in range(y0, y1):
        px(img, x0, y, hi)
        px(img, x1 - 1, y, dark)


def rivet(img, x, y, dark=IRON_OUT, hi=BRASS_HI):
    px(img, x, y, hi)
    px(img, x + 1, y + 1, dark)


def dither_noise(x, y, base, alt, mod=3):
    return alt if ((x * 7 + y * 13) % mod == 0) else base


# =============================================================================
# 1. MACRO BLOCK TEXTURES (Create x Factorio Industrial Style)
# =============================================================================

def make_dissolver_textures():
    # Top: Riveted iron & brass hopper opening into swirling cyan atomization vortex
    top = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(top, 0, 0, 16, 16, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    bevel_box(top, 2, 2, 14, 14, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    # Recessed cyan atomization chamber
    rect(top, 4, 4, 12, 12, CYAN_DARK)
    frame(top, 4, 4, 12, 12, IRON_OUT)
    rect(top, 5, 5, 11, 11, CYAN_MID)
    rect(top, 6, 6, 10, 10, CYAN_HI)
    rect(top, 7, 7, 9, 9, CYAN_GLOW)
    # Swirl pixels
    for sx, sy in [(5, 6), (6, 5), (10, 9), (9, 10)]:
        px(top, sx, sy, CYAN_HI)
    # Brass corner bolts
    for bx, by in [(1, 1), (13, 1), (1, 13), (13, 13)]:
        px(top, bx, by, BRASS_SPEC)
    top.save(os.path.join(ASSETS_ROOT, "block", "dissolver_top.png"))

    # Side: Create-style iron casing with brass bands, cyan sight glass & caution stripe
    side = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(side, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    # Brass top & bottom collars
    bevel_box(side, 0, 0, 16, 3, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    bevel_box(side, 0, 13, 16, 16, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    # Caution stripe above bottom collar
    for x in range(2, 14):
        px(side, x, 12, YEL_MID if ((x // 2) % 2 == 0) else IRON_OUT)
    # Recessed cyan plasma sight-glass in center
    frame(side, 5, 4, 11, 11, IRON_OUT)
    rect(side, 6, 5, 10, 10, CYAN_DARK)
    rect(side, 7, 5, 9, 10, CYAN_HI)
    px(side, 7, 6, CYAN_GLOW)
    px(side, 8, 8, CYAN_GLOW)
    # Iron side bolts
    for rx, ry in [(2, 5), (2, 9), (12, 5), (12, 9)]:
        rivet(side, rx, ry, IRON_OUT, IRON_SPEC)
    side.save(os.path.join(ASSETS_ROOT, "block", "dissolver_side.png"))

    # Bottom: Heavy bolted cast iron
    bot = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(bot, 0, 0, 16, 16, IRON_OUT, IRON_DARK, IRON_MID, IRON_OUT)
    frame(bot, 3, 3, 13, 13, IRON_MID)
    for rx, ry in [(2, 2), (12, 2), (2, 12), (12, 12)]:
        rivet(bot, rx, ry, IRON_OUT, IRON_SPEC)
    bot.save(os.path.join(ASSETS_ROOT, "block", "dissolver_bottom.png"))


def make_solidifier_textures():
    # Top: Cast-iron & brass molecular press with glowing amber ingot mold
    top = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(top, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    frame(top, 1, 1, 15, 15, BRASS_MID)
    rect(top, 3, 3, 13, 13, IRON_DARK)
    # Glowing molten ingot mold channel
    frame(top, 4, 5, 12, 11, IRON_OUT)
    rect(top, 5, 6, 11, 10, FIRE_DARK)
    rect(top, 5, 7, 11, 9, FIRE_HI)
    rect(top, 6, 7, 10, 9, FIRE_GLOW)
    for bx, by in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        px(top, bx, by, BRASS_SPEC)
    top.save(os.path.join(ASSETS_ROOT, "block", "solidifier_top.png"))

    # Side: Matching riveted iron & brass casing with glowing amber forge window
    side = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(side, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    bevel_box(side, 0, 0, 16, 3, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    bevel_box(side, 0, 13, 16, 16, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    # Amber furnace window
    frame(side, 4, 4, 12, 11, IRON_OUT)
    rect(side, 5, 5, 11, 10, FIRE_DARK)
    rect(side, 6, 6, 10, 9, FIRE_HI)
    rect(side, 7, 7, 9, 8, FIRE_GLOW)
    # Side vent bars
    for y in (5, 7, 9):
        px(side, 2, y, IRON_OUT)
        px(side, 13, y, IRON_OUT)
    side.save(os.path.join(ASSETS_ROOT, "block", "solidifier_side.png"))


def make_board_block_textures():
    # Unbaked PCB Base Top (32x32): seamless tileable emerald solder-mask with copper traces & vias
    # (Outer brass perimeter trim is drawn dynamically around the exact multiblock footprint!)
    pcb = Image.new("RGBA", (32, 32), PCB_DARK)
    for y in range(32):
        for x in range(32):
            c = PCB_MID if ((x // 4 + y // 4) % 2 == 0) else PCB_DARK
            if x % 4 == 0 or y % 4 == 0:
                c = PCB_TRACE
            px(pcb, x, y, c)
    # Subtle pixel-art copper circuit traces across the PCB substrate
    for i in range(0, 32):
        if i % 8 != 0:
            px(pcb, i, 10, PCB_BRIGHT)
            px(pcb, 21, i, PCB_BRIGHT)
    # Tiny gold micro-via pads
    for vx, vy in [(6, 10), (14, 10), (21, 6), (21, 22), (10, 22), (26, 26)]:
        px(pcb, vx, vy, BRASS_MID)
    pcb.save(os.path.join(ASSETS_ROOT, "block", "circuit_board_pcb.png"))

    # Unbaked PCB Side (16x16): dark cast-iron rim + brass edge-connector pins
    bside = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(bside, 0, 0, 16, 16, IRON_OUT, IRON_DARK, IRON_MID, IRON_OUT)
    rect(bside, 0, 12, 16, 14, BRASS_MID)
    for x in range(1, 15, 2):
        px(bside, x, 13, BRASS_HI)
    bside.save(os.path.join(ASSETS_ROOT, "block", "circuit_board_side.png"))

    # Encased Board Top (32x32): seamless dark machined steel heatsink deck (outer brass trim drawn per footprint!)
    etop = Image.new("RGBA", (32, 32), IRON_DARK)
    for y in range(32):
        for x in range(32):
            px(etop, x, y, dither_noise(x, y, IRON_DARK, IRON_MID, 6))
    # Subtle seam hairline & recessed cooling louvers
    frame(etop, 0, 0, 32, 32, hx("#1D222B"))
    for ly in (4, 8, 22, 26):
        rect(etop, 4, ly, 28, ly + 2, IRON_OUT)
        rect(etop, 4, ly + 2, 28, ly + 3, IRON_HI)
    # Recessed center telemetry bay for the glowing status LED bar
    frame(etop, 4, 13, 28, 19, IRON_OUT)
    rect(etop, 5, 14, 27, 18, IRON_MID)
    etop.save(os.path.join(ASSETS_ROOT, "block", "circuit_board_encased_top.png"))

    # Encased Board Side (32x32): Riveted dark iron wall + brass trim bands + industrial louvers
    eside = Image.new("RGBA", (32, 32), IRON_DARK)
    bevel_box(eside, 0, 0, 32, 32, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    bevel_box(eside, 0, 0, 32, 4, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    bevel_box(eside, 0, 28, 32, 32, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    bevel_box(eside, 4, 7, 28, 25, IRON_HI, IRON_DARK, IRON_OUT, IRON_OUT)
    for ly in range(10, 23, 3):
        rect(eside, 7, ly, 25, ly + 1, IRON_OUT)
        rect(eside, 7, ly + 1, 25, ly + 2, IRON_MID)
    for ry in (7, 13, 19, 24):
        rivet(eside, 1, ry, IRON_OUT, IRON_SPEC)
        rivet(eside, 29, ry, IRON_OUT, IRON_SPEC)
    eside.save(os.path.join(ASSETS_ROOT, "block", "circuit_board_encased_side.png"))


def make_chip_wrench_item():
    w = Image.new("RGBA", (16, 16), TRANS)
    # Diagonal handle (bottom-left to top-right)
    for i in range(3, 11):
        px(w, i, 15 - i, BRASS_MID if i < 6 else IRON_MID)
        px(w, i + 1, 15 - i, BRASS_HI if i < 6 else IRON_HI)
        px(w, i, 16 - i, BRASS_OUT if i < 6 else IRON_OUT)
    # Emerald grip accents
    px(w, 3, 12, EMERALD_HI)
    px(w, 4, 11, EMERALD_DARK)
    # Wrench jaw head (top-right)
    jaw = [
        (10, 2, IRON_HI), (11, 2, IRON_SPEC), (12, 2, IRON_MID),
        (9, 3, IRON_HI), (10, 3, IRON_MID), (13, 3, IRON_DARK),
        (9, 4, IRON_MID), (10, 4, IRON_DARK), (13, 4, IRON_MID),
        (10, 5, BRASS_HI), (11, 5, IRON_MID), (12, 5, IRON_MID), (13, 5, IRON_DARK),
        (11, 6, IRON_DARK), (12, 6, IRON_DARK),
    ]
    for jx, jy, col in jaw:
        px(w, jx, jy, col)
    w.save(os.path.join(ASSETS_ROOT, "item", "chip_wrench.png"))


def apply_item_outline(img, outline_col=IRON_OUT):
    """Adds a crisp 1px silhouette outline around non-transparent pixels."""
    out_pts = []
    for y in range(img.height):
        for x in range(img.width):
            if img.getpixel((x, y))[3] == 0:
                for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx, ny = x + ox, y + oy
                    if 0 <= nx < img.width and 0 <= ny < img.height and img.getpixel((nx, ny))[3] > 0:
                        out_pts.append((x, y))
                        break
    for x, y in out_pts:
        px(img, x, y, outline_col)


def make_chip_blueprint_item():
    """16x16 technical cobalt-blue blueprint schematic scroll with crisp white circuit lines & brass end-caps."""
    img = Image.new("RGBA", (16, 16), TRANS)
    # Main unrolled cobalt-blue schematic parchment (x=3..13, y=3..13)
    rect(img, 3, 3, 13, 13, EXP_BLUE_MID)
    # Shading & paper bevels
    for y in range(3, 13):
        px(img, 3, y, EXP_BLUE_HI)
        px(img, 12, y, EXP_BLUE_DARK)
    for x in range(3, 13):
        px(img, x, 3, EXP_BLUE_DARK)
        px(img, x, 12, EXP_BLUE_DARK)
    # Subtle technical grid dots
    for gy in (5, 8, 11):
        for gx in (5, 8, 11):
            px(img, gx, gy, EXP_BLUE_DARK)
    # Crisp white schematic circuit traces & IC chip box
    white = hx("#F4FAFF")
    pale = hx("#B8E6FF")
    # Mini IC outline in upper-left
    rect(img, 5, 5, 8, 8, pale)
    px(img, 6, 6, EXP_BLUE_MID)
    # Orthogonal circuit traces running across the blueprint
    for x in range(8, 11):
        px(img, x, 6, white)
    for y in range(6, 11):
        px(img, 10, y, white)
    for x in range(5, 9):
        px(img, x, 10, white)
    px(img, 6, 8, pale)
    px(img, 6, 9, white)
    # Bright schematic via nodes
    px(img, 10, 6, white)
    px(img, 10, 10, white)
    px(img, 5, 10, white)
    # Rolled scroll cylinders (top y=1..3, bottom y=13..15) with brass end-caps
    for ry in (1, 13):
        # Rolled blue paper cylinder body
        rect(img, 3, ry, 13, ry + 2, EXP_BLUE_HI if ry == 1 else EXP_BLUE_MID)
        for x in range(3, 13):
            px(img, x, ry + 1, EXP_BLUE_DARK)
        # Left & right brass end-caps
        rect(img, 1, ry, 3, ry + 2, BRASS_MID)
        px(img, 1, ry, BRASS_SPEC)
        px(img, 2, ry, BRASS_HI)
        px(img, 2, ry + 1, BRASS_DARK)
        rect(img, 13, ry, 15, ry + 2, BRASS_MID)
        px(img, 13, ry, BRASS_HI)
        px(img, 14, ry, BRASS_SPEC)
        px(img, 14, ry + 1, BRASS_DARK)
    apply_item_outline(img, IRON_OUT)
    img.save(os.path.join(ASSETS_ROOT, "item", "chip_blueprint.png"))


def make_tier1_washer_part_item():
    """16x16 copper-and-steel micro-impeller module with cyan core."""
    img = Image.new("RGBA", (16, 16), TRANS)
    # Octagonal steel housing ring (radius ~6)
    cx, cy = 7.5, 7.5
    for y in range(1, 15):
        for x in range(1, 15):
            dist = math.hypot(x - cx, y - cy)
            if dist <= 6.2:
                if dist >= 4.9:
                    c = IRON_HI if (x + y) < 15 else IRON_DARK
                    if (x in (3, 12) and y in (3, 12)):
                        c = COPPER_HI
                    px(img, x, y, c)
                elif dist >= 3.6:
                    px(img, x, y, COPPER_MID if (x + y) < 15 else COPPER_DARK)
                else:
                    px(img, x, y, IRON_DARK)
    # 4 copper-and-steel impeller blades radiating from core
    for d in range(2, 6):
        px(img, 7, 7 - d, COPPER_HI); px(img, 8, 7 - d, COPPER_MID)
        px(img, 8, 8 + d, COPPER_MID); px(img, 7, 8 + d, COPPER_DARK)
        px(img, 7 - d, 8, COPPER_HI); px(img, 7 - d, 7, COPPER_MID)
        px(img, 8 + d, 7, COPPER_MID); px(img, 8 + d, 8, COPPER_DARK)
    # Steel mounting lugs at cardinal edges
    for lx, ly in [(7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)]:
        px(img, lx, ly, IRON_SPEC if (lx + ly) < 15 else IRON_MID)
    # Swirling cyan micro-core
    rect(img, 6, 6, 10, 10, CYAN_DARK)
    rect(img, 7, 7, 9, 9, CYAN_HI)
    px(img, 7, 7, CYAN_GLOW)
    px(img, 6, 7, CYAN_MID)
    px(img, 9, 8, CYAN_MID)
    apply_item_outline(img, IRON_OUT)
    img.save(os.path.join(ASSETS_ROOT, "item", "tier1_washer_part.png"))


def make_tier2_washer_part_item():
    """16x16 gilded brass precision impeller module with glowing cyan crystal core."""
    img = Image.new("RGBA", (16, 16), TRANS)
    cx, cy = 7.5, 7.5
    # Precision gilded brass housing ring
    for y in range(1, 15):
        for x in range(1, 15):
            dist = math.hypot(x - cx, y - cy)
            if dist <= 6.4:
                if dist >= 5.0:
                    c = BRASS_HI if (x + y) < 15 else BRASS_DARK
                    px(img, x, y, c)
                elif dist >= 3.8:
                    px(img, x, y, BRASS_MID if (x + y) < 15 else BRASS_OUT)
                else:
                    px(img, x, y, CYAN_DARK)
    # Diagonal gilded precision corner flanges with specular glints
    for fx, fy in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        px(img, fx, fy, BRASS_SPEC)
    for fx, fy in [(3, 2), (2, 3), (12, 2), (13, 3), (2, 12), (3, 13), (12, 13), (13, 12)]:
        px(img, fx, fy, BRASS_HI)
    # 4 swept gilded brass impeller blades
    blade_hi = [(7, 2), (8, 3), (13, 7), (12, 8), (8, 13), (7, 12), (2, 8), (3, 7)]
    blade_mid = [(8, 2), (9, 3), (13, 8), (12, 9), (7, 13), (6, 12), (2, 7), (3, 6)]
    for bx, by in blade_hi:
        px(img, bx, by, BRASS_SPEC)
    for bx, by in blade_mid:
        px(img, bx, by, BRASS_MID)
    # Glowing faceted cyan crystal core (diamond shape)
    for dy in range(-3, 4):
        w = 3 - abs(dy)
        for dx in range(-w, w + 1):
            x, y = 7 + dx + (1 if dx > 0 else 0), 7 + dy + (1 if dy > 0 else 0)
            if abs(dx) + abs(dy) <= 1:
                col = CYAN_GLOW
            elif abs(dx) + abs(dy) == 2:
                col = CYAN_HI
            else:
                col = CYAN_MID
            px(img, x, y, col)
    rect(img, 7, 7, 9, 9, CYAN_GLOW)
    px(img, 7, 7, hx("#FFFFFF"))
    apply_item_outline(img, BRASS_OUT)
    img.save(os.path.join(ASSETS_ROOT, "item", "tier2_washer_part.png"))


# =============================================================================
# 2. 256x256 MICRO-TILE PIXEL-ART ATLAS (16x16 tiles of 16x16 pixels each)
# =============================================================================

def blit_tile(atlas, col, row, tile_img):
    atlas.paste(tile_img, (col * 16, row * 16))


def draw_belt_straight_east(frame_idx):
    """Factorio-style straight conveyor belt heading EAST (16x16, 4 animation frames)."""
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    # Top & bottom steel side rails with bevels
    for x in range(16):
        px(img, x, 0, IRON_OUT)
        px(img, x, 1, IRON_HI if x % 4 != 0 else IRON_SPEC)
        px(img, x, 2, IRON_MID)
        px(img, x, 13, IRON_MID)
        px(img, x, 14, IRON_DARK)
        px(img, x, 15, IRON_OUT)
    # Ribbed dark iron belt deck
    shift = (frame_idx * 4) % 16
    for y in range(3, 13):
        for x in range(16):
            sx = (x - shift) % 8
            base = IRON_DARK if sx < 4 else hx("#323945")
            if sx == 0:
                base = IRON_OUT
            px(img, x, y, base)
    # Bold Factorio yellow >> chevrons scrolling EAST
    for cx_base in (shift, (shift + 8) % 16):
        for dy in range(-3, 4):
            y = 8 + dy
            if y < 3 or y > 12:
                continue
            tip_x = (cx_base + 3 - abs(dy)) % 16
            px(img, tip_x, y, YEL_HI)
            px(img, (tip_x - 1) % 16, y, YEL_MID)
            px(img, (tip_x - 2) % 16, y, YEL_DARK)
    return img


def draw_belt_curve_from_left(frame_idx):
    """
    90-degree Factorio curved belt: enters from NORTH (left of EAST), exits EAST.
    Center of curvature is the top-right corner (15.5, -0.5).
    """
    img = Image.new("RGBA", (16, 16), TRANS)
    cx, cy = 15.5, -0.5
    phase = frame_idx * 0.25  # 0..0.75

    for y in range(16):
        for x in range(16):
            dx = x - cx
            dy = y - cy
            dist = math.hypot(dx, dy)
            # Outer rail radius ~13.5..16.2, Belt track ~3.0..13.5, Inner bumper ~0..3.0
            if dist > 16.2:
                px(img, x, y, TRANS)
            elif dist >= 14.8:
                px(img, x, y, IRON_OUT)
            elif dist >= 13.4:
                px(img, x, y, IRON_HI if (x + y) % 3 != 0 else IRON_SPEC)
            elif dist <= 1.8:
                px(img, x, y, IRON_OUT)
            elif dist <= 3.1:
                px(img, x, y, IRON_HI)
            else:
                # Angle from NORTH edge (angle = pi) sweeping CCW to EAST edge (angle = pi/2)
                ang = math.atan2(dy, -dx)  # 0 at WEST, pi/2 at SOUTH
                # Map to [0..1] along the turn from NORTH entry (ang ~ 0) to EAST exit (ang ~ pi/2)
                t = max(0.0, min(1.0, ang / (math.pi * 0.5)))
                # Moving slats along t
                slat = ((t * 4.0) - phase) % 1.0
                base = IRON_DARK if slat < 0.5 else hx("#323945")
                if slat < 0.14:
                    base = IRON_OUT
                # Curved yellow chevron centered at radius ~8.3
                r_err = abs(dist - 8.3)
                if r_err < 3.4:
                    chev_t = ((t * 2.0) - phase * 0.5 + r_err * 0.08) % 1.0
                    if 0.45 <= chev_t <= 0.62:
                        base = YEL_HI
                    elif 0.34 <= chev_t < 0.45:
                        base = YEL_MID
                    elif 0.25 <= chev_t < 0.34:
                        base = YEL_DARK
                px(img, x, y, base)
    return img


def draw_belt_curve_from_right(frame_idx):
    """90-degree curved belt: enters from SOUTH (right of EAST), exits EAST."""
    return draw_belt_curve_from_left(frame_idx).transpose(Image.FLIP_TOP_BOTTOM)


def draw_underground_entrance_east():
    """Factorio-style underground belt ENTRANCE heading EAST (belt on left -> hooded yellow tunnel on right)."""
    img = draw_belt_straight_east(0)
    # Dark recessed tunnel mouth at x=6..8
    rect(img, 6, 2, 9, 14, IRON_OUT)
    rect(img, 7, 3, 9, 13, hx("#0B0D12"))
    # Beveled industrial yellow-and-steel hood on x=8..16
    bevel_box(img, 8, 1, 16, 15, YEL_DARK, YEL_MID, YEL_HI, IRON_OUT)
    # Hazard diagonal stripes across the hood
    for y in range(2, 14):
        for x in range(9, 15):
            if ((x + y) // 2) % 2 == 0:
                px(img, x, y, IRON_DARK)
    # Steel hood ridge & brass bolts
    rect(img, 8, 1, 10, 15, IRON_MID)
    px(img, 9, 2, IRON_SPEC)
    px(img, 9, 13, IRON_SPEC)
    # Arrow pointing EAST into tunnel
    for dy in (-2, -1, 0, 1, 2):
        px(img, 5 - abs(dy), 8 + dy, YEL_HI)
    return img


def draw_underground_exit_east():
    """Factorio-style underground belt EXIT heading EAST (hooded tunnel on left -> emerging belt on right)."""
    img = draw_belt_straight_east(2)
    # Beveled industrial hood on x=0..8
    bevel_box(img, 0, 1, 8, 15, YEL_DARK, YEL_MID, YEL_HI, IRON_OUT)
    for y in range(2, 14):
        for x in range(1, 7):
            if ((x - y) // 2) % 2 == 0:
                px(img, x, y, IRON_DARK)
    rect(img, 6, 1, 8, 15, IRON_MID)
    # Dark shadow exit lip
    rect(img, 8, 2, 10, 14, IRON_OUT)
    # Bright exit arrow pointing EAST
    for dy in (-2, -1, 0, 1, 2):
        px(img, 13 - abs(dy), 8 + dy, YEL_HI)
    return img


def draw_splitter_east():
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(img, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    # Yellow caution header & footer stripes
    for x in range(1, 15):
        px(img, x, 1, YEL_HI if (x // 2) % 2 == 0 else IRON_OUT)
        px(img, x, 14, YEL_MID if (x // 2) % 2 == 0 else IRON_OUT)
    # Twin mechanical gate plate + central brass gear
    bevel_box(img, 2, 3, 14, 13, IRON_OUT, IRON_DARK, IRON_MID, IRON_OUT)
    # Brass gear in center
    rect(img, 6, 6, 10, 10, BRASS_MID)
    px(img, 7, 7, BRASS_SPEC)
    px(img, 8, 8, BRASS_HI)
    for gx, gy in [(7, 5), (8, 10), (5, 7), (10, 8)]:
        px(img, gx, gy, BRASS_HI)
    # Output chevrons (EAST, NORTH, SOUTH)
    px(img, 14, 7, YEL_HI); px(img, 14, 8, YEL_HI)
    px(img, 7, 2, YEL_HI); px(img, 8, 2, YEL_HI)
    px(img, 7, 13, YEL_HI); px(img, 8, 13, YEL_HI)
    return img


def draw_washer_tile(tier):
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    if tier == 0:
        f_dark, f_mid, f_hi, f_out = IRON_DARK, IRON_MID, IRON_HI, IRON_OUT
    elif tier == 1:
        f_dark, f_mid, f_hi, f_out = COPPER_DARK, COPPER_MID, COPPER_HI, BRASS_OUT
    else:
        f_dark, f_mid, f_hi, f_out = BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT

    bevel_box(img, 0, 0, 16, 16, f_dark, f_mid, f_hi, f_out)
    # Corner rivets
    for rx, ry in [(1, 1), (13, 1), (1, 13), (13, 13)]:
        px(img, rx, ry, BRASS_SPEC if tier >= 1 else IRON_SPEC)
    # Recessed animated-look swirling cyan water basin
    frame(img, 3, 3, 13, 13, IRON_OUT)
    rect(img, 4, 4, 12, 12, CYAN_DARK)
    rect(img, 5, 5, 11, 11, CYAN_MID)
    rect(img, 6, 6, 10, 10, CYAN_HI)
    # Swirling foam highlights
    for fx, fy in [(5, 6), (6, 5), (10, 9), (9, 10)]:
        px(img, fx, fy, CYAN_GLOW)
    # Metallic impeller cross in center
    rect(img, 7, 5, 9, 11, f_mid)
    rect(img, 5, 7, 11, 9, f_mid)
    rect(img, 7, 7, 9, 9, BRASS_SPEC if tier == 2 else f_hi)
    # Primary output nozzle (EAST = bright cyan) & Tailings nozzle (SOUTH = brown/amber)
    rect(img, 14, 6, 16, 10, CYAN_GLOW)
    rect(img, 6, 14, 10, 16, COPPER_MID)
    return img


def draw_oven_tile():
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(img, 0, 0, 16, 16, IRON_OUT, IRON_DARK, IRON_MID, IRON_OUT)
    # Brass corner reinforcement bolts
    for rx, ry in [(1, 1), (13, 1), (1, 13), (13, 13)]:
        rect(img, rx, ry, rx + 2, ry + 2, BRASS_MID)
        px(img, rx, ry, BRASS_HI)
    # Glowing molten furnace hearth grate
    frame(img, 3, 3, 13, 13, IRON_OUT)
    rect(img, 4, 4, 12, 12, FIRE_DARK)
    rect(img, 5, 5, 11, 11, FIRE_MID)
    rect(img, 6, 6, 10, 10, FIRE_HI)
    rect(img, 7, 7, 9, 9, FIRE_GLOW)
    # Cast-iron grate bars over the fire
    for y in (5, 8, 10):
        rect(img, 4, y, 12, y + 1, IRON_OUT)
    # Output molten spout (EAST)
    rect(img, 14, 6, 16, 10, FIRE_HI)
    return img


def draw_fabricator_tile():
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(img, 0, 0, 16, 16, hx("#1E2845"), hx("#2F406B"), hx("#4A629E"), IRON_OUT)
    frame(img, 2, 2, 14, 14, BRASS_MID)
    rect(img, 3, 3, 13, 13, IRON_DARK)
    # Twin brass gears
    rect(img, 4, 4, 8, 8, BRASS_MID); px(img, 5, 5, BRASS_SPEC)
    rect(img, 8, 8, 12, 12, BRASS_HI); px(img, 9, 9, BRASS_SPEC)
    # Glowing green status LED
    rect(img, 10, 4, 12, 6, EMERALD_GLOW)
    rect(img, 14, 6, 16, 10, EMERALD_HI)
    return img


def draw_trash_tile():
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    # Black/yellow hazard border
    for i in range(16):
        c1 = YEL_MID if (i // 2) % 2 == 0 else IRON_OUT
        px(img, i, 0, c1); px(img, i, 15, c1)
        px(img, 0, i, c1); px(img, 15, i, c1)
    rect(img, 1, 1, 15, 15, IRON_OUT)
    # Glowing red incinerator pit + cross grate
    rect(img, 3, 3, 13, 13, RED_DARK)
    rect(img, 5, 5, 11, 11, RED_HI)
    rect(img, 6, 6, 10, 10, FIRE_HI)
    for i in range(2, 14):
        px(img, i, i, IRON_DARK)
        px(img, 15 - i, i, IRON_DARK)
    return img


def draw_port_tile(is_input):
    img = Image.new("RGBA", (16, 16), TRANS)
    bevel_box(img, 1, 2, 15, 14, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    c_dark = EMERALD_DARK if is_input else AMBER_DARK
    c_hi   = EMERALD_HI if is_input else AMBER_HI
    c_glow = EMERALD_GLOW if is_input else AMBER_GLOW
    rect(img, 3, 4, 13, 12, c_dark)
    rect(img, 4, 5, 12, 11, c_hi)
    # Crisp directional arrow pointing EAST
    for dy in (-2, -1, 0, 1, 2):
        px(img, 10 - abs(dy), 8 + dy, c_glow)
    rect(img, 5, 7, 9, 9, c_glow)
    return img


def draw_pcb_empty_tile():
    img = Image.new("RGBA", (16, 16), PCB_DARK)
    for y in range(16):
        for x in range(16):
            c = PCB_DARK
            if x == 0 or y == 0:
                c = PCB_MID
            px(img, x, y, c)
    # Faint trace & micro via
    for i in range(4, 12):
        px(img, i, 7, PCB_TRACE)
    px(img, 12, 7, BRASS_DARK)
    return img


def draw_atom_sprite(kind):
    img = Image.new("RGBA", (16, 16), TRANS)
    if kind == "raw_iron":
        # Rough faceted rusty-iron ore cluster
        pts = [(6,5),(7,5),(8,5),(5,6),(6,6),(7,6),(8,6),(9,6),(10,6),
               (5,7),(6,7),(7,7),(8,7),(9,7),(10,7),(6,8),(7,8),(8,8),(9,8),
               (6,9),(7,9),(8,9),(9,9),(7,10),(8,10)]
        for x, y in pts:
            frame_c = hx("#7A4F35") if y >= 9 else hx("#C98E63")
            px(img, x, y, frame_c)
        px(img, 6, 6, hx("#F2C7A5")); px(img, 7, 6, hx("#F2C7A5"))
        px(img, 9, 8, hx("#543320"))
    elif kind == "purified_iron":
        # Gleaming silver crystal diamond
        for dy in range(-3, 4):
            w = 3 - abs(dy)
            for dx in range(-w, w + 1):
                c = hx("#D6E4F0") if dx + dy <= 0 else hx("#93ADC4")
                px(img, 8 + dx, 8 + dy, c)
        px(img, 7, 6, hx("#FFFFFF")); px(img, 8, 6, hx("#FFFFFF"))
    elif kind == "smelted_iron":
        # Glowing forged mini-ingot bar
        bevel_box(img, 4, 6, 12, 10, FIRE_MID, FIRE_HI, FIRE_GLOW, FIRE_DARK)
        rect(img, 5, 7, 11, 9, FIRE_GLOW)
    elif kind == "iron_tailings":
        # Dark slag lump
        for x, y in [(6,6),(7,6),(8,6),(5,7),(6,7),(7,7),(8,7),(9,7),
                     (6,8),(7,8),(8,8),(9,8),(7,9),(8,9)]:
            px(img, x, y, hx("#5E4E44") if (x + y) % 2 == 0 else hx("#3D322B"))
    elif kind == "gold":
        for dy in range(-3, 4):
            w = 3 - abs(dy)
            for dx in range(-w, w + 1):
                px(img, 8 + dx, 8 + dy, YEL_HI if dx <= 0 else YEL_MID)
        px(img, 7, 6, BRASS_SPEC)
    elif kind == "copper":
        for dy in range(-3, 4):
            w = 3 - abs(dy)
            for dx in range(-w, w + 1):
                px(img, 8 + dx, 8 + dy, COPPER_HI if dx <= 0 else COPPER_MID)
    elif kind == "part":
        bevel_box(img, 5, 5, 11, 11, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
        rect(img, 7, 7, 9, 9, CYAN_GLOW)
    else:
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                px(img, 8 + dx, 8 + dy, CYAN_HI)
        px(img, 7, 7, CYAN_GLOW)
    # Crisp 1px dark silhouette outline around non-transparent pixels for huge readability!
    out_pts = []
    for y in range(1, 15):
        for x in range(1, 15):
            if img.getpixel((x, y))[3] == 0:
                if any(img.getpixel((x + ox, y + oy))[3] > 0 for ox, oy in [(-1,0),(1,0),(0,-1),(0,1)]):
                    out_pts.append((x, y))
    for x, y in out_pts:
        px(img, x, y, IRON_OUT)
    return img


def draw_side_wall_textures():
    # (0,7) Belt Side Rail
    belt_side = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(belt_side, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    for x in (3, 7, 11):
        rect(belt_side, x, 5, x + 2, 11, BRASS_MID)
        px(belt_side, x, 5, BRASS_HI)

    # (1,7) Washer Side Wall (riveted steel + cyan water sight-glass)
    washer_side = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(washer_side, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    frame(washer_side, 5, 3, 11, 13, IRON_OUT)
    rect(washer_side, 6, 4, 10, 12, CYAN_MID)
    rect(washer_side, 7, 5, 9, 11, CYAN_HI)
    rivet(washer_side, 2, 3); rivet(washer_side, 12, 3)
    rivet(washer_side, 2, 11); rivet(washer_side, 12, 11)

    # (2,7) Oven Side Wall (cast-iron + glowing orange firebox window)
    oven_side = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(oven_side, 0, 0, 16, 16, IRON_OUT, IRON_DARK, IRON_MID, IRON_OUT)
    frame(oven_side, 4, 4, 12, 13, IRON_OUT)
    rect(oven_side, 5, 5, 11, 12, FIRE_DARK)
    rect(oven_side, 6, 6, 10, 11, FIRE_HI)
    rect(oven_side, 7, 8, 9, 11, FIRE_GLOW)
    rivet(oven_side, 2, 2); rivet(oven_side, 12, 2)

    # (3,7) Underground Hood Side (yellow/black industrial hazard tunnel wall)
    ug_side = Image.new("RGBA", (16, 16), YEL_MID)
    bevel_box(ug_side, 0, 0, 16, 16, YEL_DARK, YEL_MID, YEL_HI, IRON_OUT)
    for y in range(2, 13):
        for x in range(2, 14):
            if ((x + y) // 3) % 2 == 0:
                px(ug_side, x, y, IRON_DARK)
    rect(ug_side, 0, 13, 16, 16, IRON_MID)

    # (4,7) Underground Hood Canopy Top (steel roof with yellow side stripes & crisp direction arrow facing EAST)
    ug_roof = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(ug_roof, 0, 0, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    for x in range(1, 15):
        px(ug_roof, x, 1, YEL_HI if (x // 2) % 2 == 0 else IRON_OUT)
        px(ug_roof, x, 14, YEL_MID if (x // 2) % 2 == 0 else IRON_OUT)
    # Bright Factorio yellow directional arrow on hood canopy
    for dy in (-3, -2, -1, 0, 1, 2, 3):
        px(ug_roof, 10 - abs(dy), 8 + dy, YEL_HI)
        px(ug_roof, 9 - abs(dy), 8 + dy, YEL_MID)
    rect(ug_roof, 4, 7, 9, 9, YEL_HI)

    # (5,7) Brass Trim Bar (for seamless continuous outer borders around multiblock footprints)
    brass_bar = Image.new("RGBA", (16, 16), BRASS_MID)
    bevel_box(brass_bar, 0, 0, 16, 16, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    rivet(brass_bar, 2, 6, BRASS_OUT, BRASS_SPEC)
    rivet(brass_bar, 12, 6, BRASS_OUT, BRASS_SPEC)

    return belt_side, washer_side, oven_side, ug_side, ug_roof, brass_bar


def draw_fast_belt_straight_east(frame_idx):
    """Tier 2 Fast Belt heading EAST (4 frames): crimson/red chevrons + brass side rivets."""
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    # Top & bottom steel side rails with brass rivets every 4px
    for x in range(16):
        is_rivet = (x % 4 == 1)
        px(img, x, 0, IRON_OUT)
        px(img, x, 1, BRASS_HI if is_rivet else IRON_HI)
        px(img, x, 2, BRASS_DARK if is_rivet else IRON_MID)
        px(img, x, 13, BRASS_MID if is_rivet else IRON_MID)
        px(img, x, 14, BRASS_HI if is_rivet else IRON_DARK)
        px(img, x, 15, IRON_OUT)
    # Ribbed dark iron belt deck
    shift = (frame_idx * 4) % 16
    for y in range(3, 13):
        for x in range(16):
            sx = (x - shift) % 8
            base = IRON_DARK if sx < 4 else hx("#323945")
            if sx == 0:
                base = IRON_OUT
            px(img, x, y, base)
    # Bold Factorio crimson/red >> chevrons scrolling EAST
    for cx_base in (shift, (shift + 8) % 16):
        for dy in range(-3, 4):
            y = 8 + dy
            if y < 3 or y > 12:
                continue
            tip_x = (cx_base + 3 - abs(dy)) % 16
            px(img, tip_x, y, FAST_RED_HI)
            px(img, (tip_x - 1) % 16, y, FAST_RED_MID)
            px(img, (tip_x - 2) % 16, y, FAST_RED_DARK)
    return img


def draw_express_belt_straight_east(frame_idx):
    """Tier 3 Express Belt heading EAST (4 frames): cobalt/cyan chevrons + bright steel rails."""
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    # Top & bottom bright machined steel side rails
    for x in range(16):
        px(img, x, 0, IRON_OUT)
        px(img, x, 1, STEEL_BRIGHT if x % 4 != 0 else hx("#E2ECF7"))
        px(img, x, 2, IRON_SPEC)
        px(img, x, 13, IRON_SPEC)
        px(img, x, 14, IRON_HI if x % 4 != 0 else STEEL_BRIGHT)
        px(img, x, 15, IRON_OUT)
    # Ribbed dark steel belt deck
    shift = (frame_idx * 4) % 16
    for y in range(3, 13):
        for x in range(16):
            sx = (x - shift) % 8
            base = IRON_DARK if sx < 4 else hx("#303A4A")
            if sx == 0:
                base = IRON_OUT
            px(img, x, y, base)
    # Bold Factorio cobalt/cyan >> chevrons scrolling EAST
    for cx_base in (shift, (shift + 8) % 16):
        for dy in range(-3, 4):
            y = 8 + dy
            if y < 3 or y > 12:
                continue
            tip_x = (cx_base + 3 - abs(dy)) % 16
            px(img, tip_x, y, EXP_BLUE_HI)
            px(img, (tip_x - 1) % 16, y, EXP_BLUE_MID)
            px(img, (tip_x - 2) % 16, y, EXP_BLUE_DARK)
    return img


def draw_sifter_tile():
    """(0, 10) Tailings Sifter: riveted brass & iron vibrating mesh screen with glinting gold/copper flecks."""
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    # Outer riveted brass frame with iron inner rim
    bevel_box(img, 0, 0, 16, 16, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    frame(img, 2, 2, 14, 14, IRON_OUT)
    # Corner rivets
    for rx, ry in [(1, 1), (13, 1), (1, 13), (13, 13)]:
        px(img, rx, ry, BRASS_SPEC)
    # Dark recessed tailings bed underneath the sieve
    rect(img, 3, 3, 13, 13, hx("#1E1A18"))
    # Glinting gold & copper trace flecks underneath the mesh
    gold_flecks = [(4, 4), (10, 4), (6, 8), (11, 10), (5, 11)]
    copper_flecks = [(8, 4), (4, 8), (9, 6), (8, 10), (11, 7), (4, 10)]
    for fx, fy in copper_flecks:
        px(img, fx, fy, COPPER_HI if (fx + fy) % 2 == 0 else COPPER_MID)
    for fx, fy in gold_flecks:
        px(img, fx, fy, YEL_HI if (fx + fy) % 2 == 0 else BRASS_SPEC)
    # Fine criss-cross steel sieve grate over the bed
    for y in range(3, 13):
        for x in range(3, 13):
            if (x % 2 == 1) or (y % 2 == 1):
                # Intersecting mesh wire highlights vs spans
                if (x % 2 == 1) and (y % 2 == 1):
                    px(img, x, y, IRON_SPEC)
                else:
                    px(img, x, y, IRON_MID)
    # Primary trace output nozzle (EAST = gold/brass) & residual tailings chute (SOUTH = iron/copper)
    rect(img, 14, 6, 16, 10, YEL_HI)
    rect(img, 6, 14, 10, 16, COPPER_MID)
    return img


def draw_sifter_side_wall():
    """(1, 10) Sifter 3D Side Wall: dark iron frame with brass vibrating springs."""
    img = Image.new("RGBA", (16, 16), IRON_DARK)
    # Dark iron frame
    bevel_box(img, 0, 0, 16, 16, IRON_OUT, IRON_DARK, IRON_MID, IRON_OUT)
    # Top brass vibrating tray lip
    bevel_box(img, 0, 0, 16, 4, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    # Bottom heavy cast-iron base plate
    bevel_box(img, 0, 13, 16, 16, IRON_OUT, IRON_MID, IRON_HI, IRON_OUT)
    # Recessed spring bay
    rect(img, 2, 4, 14, 13, hx("#14171D"))
    # Central iron guide piston
    rect(img, 7, 4, 9, 13, IRON_MID)
    px(img, 7, 5, IRON_HI)
    px(img, 7, 8, IRON_HI)
    px(img, 7, 11, IRON_HI)
    # Left & right brass vibrating coil springs (x=3..6 and x=10..13, y=4..13)
    for sx in (3, 10):
        for y in range(4, 13):
            if y % 2 == 0:
                px(img, sx, y, BRASS_HI)
                px(img, sx + 1, y, BRASS_SPEC)
                px(img, sx + 2, y, BRASS_MID)
            else:
                px(img, sx, y, BRASS_OUT)
                px(img, sx + 1, y, BRASS_DARK)
                px(img, sx + 2, y, BRASS_MID)
    # Corner rivets on base
    rivet(img, 1, 13, IRON_OUT, IRON_SPEC)
    rivet(img, 13, 13, IRON_OUT, IRON_SPEC)
    return img


def make_micro_atlas():
    atlas = Image.new("RGBA", (256, 256), TRANS)

    # Row 0: Straight Belt East (4 frames)
    for f in range(4):
        blit_tile(atlas, f, 0, draw_belt_straight_east(f))

    # Row 1: 90-deg Curve from Left (North -> East, 4 frames)
    for f in range(4):
        blit_tile(atlas, f, 1, draw_belt_curve_from_left(f))

    # Row 2: 90-deg Curve from Right (South -> East, 4 frames)
    for f in range(4):
        blit_tile(atlas, f, 2, draw_belt_curve_from_right(f))

    # Row 3: Underground Entrance, Exit, Splitter, Trash
    blit_tile(atlas, 0, 3, draw_underground_entrance_east())
    blit_tile(atlas, 1, 3, draw_underground_exit_east())
    blit_tile(atlas, 2, 3, draw_splitter_east())
    blit_tile(atlas, 3, 3, draw_trash_tile())

    # Row 4: Washer Lv0, Lv1, Lv2, Oven
    blit_tile(atlas, 0, 4, draw_washer_tile(0))
    blit_tile(atlas, 1, 4, draw_washer_tile(1))
    blit_tile(atlas, 2, 4, draw_washer_tile(2))
    blit_tile(atlas, 3, 4, draw_oven_tile())

    # Row 5: Fabricator, Input Port, Output Port, PCB Empty Tile
    blit_tile(atlas, 0, 5, draw_fabricator_tile())
    blit_tile(atlas, 1, 5, draw_port_tile(True))
    blit_tile(atlas, 2, 5, draw_port_tile(False))
    blit_tile(atlas, 3, 5, draw_pcb_empty_tile())

    # Row 6: Pixel-Art Atom Sprites
    atom_kinds = ["raw_iron", "purified_iron", "smelted_iron", "iron_tailings", "gold", "copper", "part", "other"]
    for i, kind in enumerate(atom_kinds):
        blit_tile(atlas, i, 6, draw_atom_sprite(kind))

    # Row 7: 3D Side-Wall & Trim Textures
    belt_s, washer_s, oven_s, ug_s, ug_roof, brass_bar = draw_side_wall_textures()
    blit_tile(atlas, 0, 7, belt_s)
    blit_tile(atlas, 1, 7, washer_s)
    blit_tile(atlas, 2, 7, oven_s)
    blit_tile(atlas, 3, 7, ug_s)
    blit_tile(atlas, 4, 7, ug_roof)
    blit_tile(atlas, 5, 7, brass_bar)

    # Row 8: Tier 2 Fast Belt Straight East (4 frames, crimson/red chevrons + brass rivets)
    for f in range(4):
        blit_tile(atlas, f, 8, draw_fast_belt_straight_east(f))

    # Row 9: Tier 3 Express Belt Straight East (4 frames, cobalt/cyan chevrons + bright steel rails)
    for f in range(4):
        blit_tile(atlas, f, 9, draw_express_belt_straight_east(f))

    # Row 10: Tailings Sifter (0, 10), Sifter Side (1, 10), Power Trace (2, 10), Resistor (3, 10), Power Source (4, 10)
    blit_tile(atlas, 0, 10, draw_sifter_tile())
    blit_tile(atlas, 1, 10, draw_sifter_side_wall())

    pwr_trace = Image.new("RGBA", (16, 16), TRANS)
    rect(pwr_trace, 0, 6, 16, 10, COPPER_DARK)
    rect(pwr_trace, 0, 7, 16, 9, COPPER_HI)
    rect(pwr_trace, 6, 0, 10, 16, COPPER_DARK)
    rect(pwr_trace, 7, 0, 9, 16, COPPER_HI)
    rect(pwr_trace, 5, 5, 11, 11, BRASS_MID)
    rect(pwr_trace, 6, 6, 10, 10, BRASS_HI)
    px(pwr_trace, 7, 7, BRASS_SPEC)

    resistor = Image.new("RGBA", (16, 16), TRANS)
    rect(resistor, 0, 7, 16, 9, IRON_SPEC)
    bevel_box(resistor, 3, 4, 13, 12, hx("#8C7355"), hx("#D4B895"), hx("#F0D9B5"), IRON_OUT)
    rect(resistor, 5, 5, 6, 11, RED_HI)
    rect(resistor, 7, 5, 8, 11, IRON_OUT)
    rect(resistor, 9, 5, 10, 11, BRASS_HI)

    pwr_src = Image.new("RGBA", (16, 16), IRON_DARK)
    bevel_box(pwr_src, 0, 0, 16, 16, BRASS_DARK, BRASS_MID, BRASS_HI, BRASS_OUT)
    rect(pwr_src, 3, 3, 13, 13, IRON_DARK)
    for bx, by in [(8,4),(7,5),(6,6),(7,7),(8,7),(9,7),(8,8),(7,9),(6,10),(7,11)]:
        px(pwr_src, bx, by, YEL_HI)
    px(pwr_src, 8, 5, CYAN_GLOW)
    px(pwr_src, 7, 10, CYAN_GLOW)

    blit_tile(atlas, 2, 10, pwr_trace)
    blit_tile(atlas, 3, 10, resistor)
    blit_tile(atlas, 4, 10, pwr_src)

    gui_dir = os.path.join(ASSETS_ROOT, "gui")
    os.makedirs(gui_dir, exist_ok=True)
    atlas.save(os.path.join(gui_dir, "micro_atlas.png"))


def make_chip_case_item():
    """16x16 Create x Factorio riveted brass-and-iron engineer's chip case with emerald PCB latch and dark iron handle."""
    img = Image.new("RGBA", (16, 16), TRANS)
    p = img.load()

    # Dark iron handle at top (y=2..4, x=5..10)
    for x in range(5, 11):
        p[x, 2] = IRON_HI if 6 <= x <= 9 else IRON_DARK
    p[5, 3] = IRON_DARK
    p[10, 3] = IRON_DARK
    p[5, 4] = IRON_MID
    p[10, 4] = IRON_MID

    # Case body (x=2..13, y=4..13)
    for y in range(4, 14):
        for x in range(2, 14):
            # Brass outer frame
            if x in (2, 13) or y in (4, 13):
                p[x, y] = BRASS_HI if (y == 4 or x == 2) else BRASS_DARK
            # Lid seam at y=7
            elif y == 7:
                p[x, y] = BRASS_OUT
            # Iron-plated interior panels
            elif y < 7:
                p[x, y] = IRON_HI if y == 5 else IRON_MID
            else:
                p[x, y] = IRON_MID if y < 12 else IRON_DARK

    # Corner rivets
    for rx, ry in ((3, 5), (12, 5), (3, 12), (12, 12)):
        p[rx, ry] = BRASS_SPEC

    # Emerald PCB latch clasp in center (x=6..9, y=6..9)
    for y in range(6, 10):
        for x in range(6, 10):
            if x in (6, 9) or y in (6, 9):
                p[x, y] = BRASS_MID
            else:
                p[x, y] = EMERALD_GLOW if (x == 7 and y == 7) else PCB_BRIGHT

    apply_item_outline(img, IRON_OUT)
    img.save(os.path.join(ASSETS_ROOT, "item", "chip_case.png"))


def make_heatsink_textures():
    """16x16 heatsink_top.png and heatsink_side.png for Thermal Heatsink block."""
    # Top: machined copper & dark cast-iron vertical radiator fins with brass corner bolts
    top = Image.new("RGBA", (16, 16), IRON_DARK)
    pt = top.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                pt[x, y] = IRON_OUT
            elif x in (1, 14) or y in (1, 14):
                pt[x, y] = IRON_MID
            else:
                # Vertical radiator fins alternating copper and dark cast-iron
                if x % 2 == 0:
                    pt[x, y] = COPPER_HI if y in (2, 3) else (COPPER_MID if y < 12 else COPPER_DARK)
                else:
                    pt[x, y] = IRON_DARK
    # Brass corner bolts
    for bx, by in ((2, 2), (13, 2), (2, 13), (13, 13)):
        pt[bx, by] = BRASS_HI
    top.save(os.path.join(ASSETS_ROOT, "block", "heatsink_top.png"))

    # Side: riveted cast-iron radiator frame with glowing copper cooling coils and horizontal airflow louvers
    side = Image.new("RGBA", (16, 16), IRON_DARK)
    ps = side.load()
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                ps[x, y] = IRON_OUT
            elif x in (1, 14) or y in (1, 14):
                ps[x, y] = IRON_HI if (x == 1 or y == 1) else IRON_MID
            elif x in (2, 13):
                ps[x, y] = IRON_MID
            else:
                # Horizontal airflow louvers with glowing copper cooling coils behind
                if y in (4, 7, 10, 13):
                    ps[x, y] = IRON_OUT
                elif y in (3, 6, 9, 12):
                    ps[x, y] = COPPER_HI if 4 <= x <= 11 else COPPER_MID
                else:
                    ps[x, y] = COPPER_DARK if 4 <= x <= 11 else IRON_DARK
    # Rivets on cast-iron frame
    for rx, ry in ((2, 2), (13, 2), (2, 13), (13, 13)):
        ps[rx, ry] = BRASS_MID
    side.save(os.path.join(ASSETS_ROOT, "block", "heatsink_side.png"))


def main():
    for sub in ("block", "item", "gui"):
        os.makedirs(os.path.join(ASSETS_ROOT, sub), exist_ok=True)
    make_dissolver_textures()
    make_solidifier_textures()
    make_board_block_textures()
    make_chip_wrench_item()
    make_chip_blueprint_item()
    make_tier1_washer_part_item()
    make_tier2_washer_part_item()
    make_chip_case_item()
    make_heatsink_textures()
    make_micro_atlas()
    print("Generated all Factorio x Create pixel-art textures in:", ASSETS_ROOT)


if __name__ == "__main__":
    main()
