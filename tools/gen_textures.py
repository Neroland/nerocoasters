#!/usr/bin/env python3
"""Paint every NeroCoasters block and item texture (16x16 PNG).

Needs Pillow. Deterministic: the same pixels on every run. Writes
``common/src/main/resources/assets/nerocoasters/textures/{block,item}/<name>.png``.

Usage, from the repo root:
    python3 tools/gen_textures.py            # write the textures
    python3 tools/gen_textures.py --check    # exit 1 if a file is missing, differs in pixels or is orphaned

The block textures are painted for the models in ``tools/content.py``: most faces use the game's automatic UV, so a
texture is the view of the block from one side, one texel for each model unit, and row 0 is the top of the block.

Block textures get the shared shading of ``tools/neroland_style.py`` as they are written; item textures do not.
"""

import argparse
import math
import sys
from pathlib import Path

from PIL import Image

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from neroland_style import finish, is_finished, save_block  # noqa: E402

NAMESPACE = "nerocoasters"
TEXTURES = REPO / "common" / "src" / "main" / "resources" / "assets" / NAMESPACE / "textures"

# ---- palette: lime on dark graphite ---------------------------------------------------------------------------

GR = [(16, 18, 22), (24, 27, 32), (33, 37, 43), (43, 48, 56), (57, 63, 73), (78, 86, 98)]          # graphite
ST = [(72, 80, 90), (98, 108, 119), (130, 140, 151), (168, 177, 187), (205, 212, 219), (236, 240, 244)]  # steel
LI = [(70, 92, 14), (112, 144, 22), (158, 198, 32), (200, 240, 46), (226, 252, 120), (246, 255, 205)]    # lime
RD = [(88, 14, 12), (140, 24, 20), (190, 34, 26), (226, 52, 38), (250, 104, 84), (255, 176, 160)]        # stop red
FI = [(110, 34, 6), (190, 70, 10), (246, 130, 24), (255, 190, 56), (255, 232, 140), (255, 250, 220)]     # fire
CU = [(96, 50, 26), (150, 84, 46), (196, 118, 68), (232, 158, 104)]                                      # copper
YE = [(150, 112, 10), (226, 178, 22), (250, 218, 80)]                                                    # hazard
BR = [(56, 35, 21), (88, 56, 32), (120, 80, 46), (152, 106, 64), (184, 136, 88)]                         # brown planks
PW = [(118, 88, 54), (158, 124, 80), (194, 160, 110), (222, 192, 142), (242, 220, 178)]                  # pale wood
GN = [(12, 40, 26), (20, 64, 40), (32, 94, 58), (62, 134, 86)]                                           # dark green
GO = [(128, 84, 18), (198, 146, 36), (244, 204, 80)]                                                     # gold trim
PU = [(54, 26, 92), (90, 46, 148), (130, 78, 200), (176, 130, 236)]                                      # purple
TE = [(12, 82, 80), (22, 130, 124), (38, 178, 168), (116, 228, 216), (206, 255, 248)]                    # teal
BU = [(16, 42, 108), (30, 76, 172), (56, 120, 226), (136, 184, 252)]                                     # blue
OR = [(128, 48, 8), (198, 86, 14), (244, 128, 30), (255, 182, 96)]                                       # orange
WH = [(134, 142, 152), (184, 192, 200), (222, 228, 234), (247, 250, 252)]                                # white
INK = (10, 12, 14)

BLOCK = {}
ITEM = {}


def block(name):
    def deco(fn):
        BLOCK[name] = fn
        return fn
    return deco


def item(name):
    def deco(fn):
        ITEM[name] = fn
        return fn
    return deco


def jitter(x, y, seed):
    """A fixed small number for each texel, -1 to 1: the grain of brushed metal."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFF) / 127.5 - 1.0


class Tex:
    """A 16x16 canvas. Colours are RGB; a texel never painted stays clear."""

    def __init__(self):
        self.px = {}

    def set(self, x, y, colour):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = tuple(colour[:3])

    def rect(self, x1, y1, x2, y2, colour):
        """Fills x1..x2, y1..y2, both ends included."""
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, colour)

    def row(self, y, x1, x2, colour):
        self.rect(x1, y, x2, y, colour)

    def col(self, x, y1, y2, colour):
        self.rect(x, y1, x, y2, colour)

    def plate(self, x1, y1, x2, y2, ramp, level=2):
        """A raised plate: lit along the top and left, in shade along the bottom and right."""
        self.rect(x1, y1, x2, y2, ramp[level])
        self.row(y1, x1, x2, ramp[min(len(ramp) - 1, level + 2)])
        self.col(x1, y1, y2, ramp[min(len(ramp) - 1, level + 1)])
        self.row(y2, x1, x2, ramp[max(0, level - 2)])
        self.col(x2, y1, y2, ramp[max(0, level - 1)])

    def grain(self, seed, strength=5, keep=()):
        """Brushed-metal grain over everything but the colours in ``keep`` (lights stay clean)."""
        for (x, y), c in list(self.px.items()):
            if c in keep:
                continue
            d = jitter(x, y // 2 if seed % 2 else y, seed) * strength
            self.px[(x, y)] = tuple(max(0, min(255, int(round(v + d)))) for v in c)

    def image(self):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            img.putpixel((x, y), (*c, 255))
        return img


GLOW = tuple(LI) + tuple(FI) + tuple(RD) + tuple(YE)


def scaled(colour, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in colour)


# ---- Track Node -----------------------------------------------------------------------------------------------

def node_face(core, cap):
    """One face of a node, the same from every side: the core's rim, a steel socket plate and a lime heart."""
    t = Tex()
    a, b = 8 - core, 7 + core
    c, d = 8 - cap, 7 + cap
    t.rect(0, 0, 15, 15, GR[2])
    # the edges of the plates on the four neighbouring faces, seen side on
    t.rect(a - 1, a - 1, b + 1, b + 1, ST[1])
    t.row(a - 1, c, d, ST[3])
    t.row(b + 1, c, d, ST[0])
    t.plate(a, a, b, b, GR, 3)
    for x, y in ((a, a), (b, a), (a, b), (b, b)):
        t.set(x, y, LI[2])
    t.plate(c, c, d, d, ST, 2)
    t.rect(c + 1, c + 1, d - 1, d - 1, GR[0])
    t.row(d - 1, c + 1, d - 1, GR[2])
    t.rect(7, 7, 8, 8, LI[3])
    t.set(7, 7, LI[5])
    t.set(8, 8, LI[2])
    t.grain(3, 4, GLOW)
    return t.image()


BLOCK["track_node"] = lambda: node_face(4, 3)
BLOCK["track_node_linked"] = lambda: node_face(3, 2)


@block("track_piece")
def track_piece():
    t = Tex()
    for y in range(16):
        t.row(y, 0, 15, ST[1 + (y % 4 == 0)] if y % 4 < 2 else GR[3])
    t.row(7, 0, 15, LI[2])
    t.grain(5, 6, GLOW)
    return t.image()


# ---- Control Desk ---------------------------------------------------------------------------------------------

@block("control_desk_side")
def desk_side():
    t = Tex()
    rows = [GR[2], GR[5], GR[3], GR[4], GR[2], GR[2], GR[5], GR[3], GR[3], GR[0], GR[4], GR[3], LI[3], GR[1],
            GR[4], GR[0]]
    for y, colour in enumerate(rows):
        t.row(y, 0, 15, colour)
    for x in (3, 7, 11, 15):                      # a rivet line under the top edge, wherever the face is cut
        t.set(x, 7, ST[2])
        t.set(x, 8, GR[1])
    for x in range(0, 16, 2):                     # the louvre's ribs
        t.set(x, 9, GR[2])
    t.grain(7, 4, GLOW)
    return t.image()


@block("control_desk_top")
def desk_top():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(1, 3, 14, 14, GR, 3)
    t.plate(2, 10, 13, 13, GR, 4)
    for x in (3, 12):
        t.set(x, 11, ST[3])
        t.set(x, 12, ST[0])
    t.grain(8, 4)
    return t.image()


@block("control_desk_trim")
def desk_trim():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    t.row(0, 0, 15, ST[3])
    t.row(1, 0, 15, LI[3])
    t.row(2, 0, 15, GR[1])
    t.grain(9, 5, GLOW)
    return t.image()


@block("control_desk_deck")
def desk_deck():
    """The deck from above: x runs 1..14, the operator's edge is row 1 and the screen's edge row 7."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    t.plate(1, 1, 14, 7, GR, 2)
    # a label strip along the near edge
    t.row(2, 2, 8, ST[1])
    for x in (2, 4, 5, 7):
        t.set(x, 2, ST[3])
    # the wells of the two keys
    t.rect(2, 3, 5, 5, GR[0])
    t.rect(5, 3, 8, 5, GR[0])
    t.rect(3, 3, 4, 4, LI[1])
    t.rect(6, 3, 7, 4, ST[1])
    # a row of lamps and a slider towards the screen
    for x, colour in ((2, LI[3]), (4, LI[3]), (6, YE[1]), (8, RD[3])):
        t.set(x, 6, colour)
    # the stop button stands on a hazard plate
    for y in range(2, 7):
        for x in range(9, 14):
            t.set(x, y, YE[1] if (x + y) % 3 else INK)
    t.rect(10, 2, 13, 5, RD[0])
    t.grain(10, 4, GLOW + (INK,))
    return t.image()


def desk_screen(on):
    """The screen: twelve by five in the top left corner, starting at column 2."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    t.plate(2, 0, 13, 4, ST, 1)
    back = (18, 44, 20) if on else (10, 16, 13)
    line = LI[4] if on else LI[0]
    t.rect(3, 1, 12, 3, back)
    # a little ride: lift, drop and a hill
    for x, y in ((3, 3), (4, 3), (5, 2), (6, 1), (7, 2), (8, 3), (9, 3), (10, 2), (11, 3), (12, 3)):
        t.set(x, y, line)
    t.set(6, 1, LI[5] if on else LI[1])
    t.set(12, 1, RD[4] if on else RD[0])
    return t.image()


BLOCK["control_desk_screen"] = lambda: desk_screen(False)
BLOCK["control_desk_screen_on"] = lambda: desk_screen(True)


def desk_parts(on):
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    # the stop button's cap from above, its side, the collar under it
    t.rect(0, 0, 3, 3, RD[3])
    t.row(0, 0, 3, RD[4])
    t.col(0, 0, 3, RD[4])
    t.row(3, 0, 3, RD[1])
    t.col(3, 0, 3, RD[2])
    t.set(1, 1, RD[5])
    t.set(0, 0, RD[2])
    t.set(3, 0, RD[2])
    t.set(0, 3, RD[1])
    t.set(3, 3, RD[0])
    t.row(4, 0, 3, RD[1])
    t.set(0, 4, RD[2])
    for x in range(4, 8):
        t.set(x, 1, YE[1] if x % 2 else INK)
    t.rect(4, 2, 7, 5, RD[0])
    # the send key (lit while a signal holds it) and the plain key
    send = LI[4] if on else LI[2]
    t.rect(8, 0, 9, 1, send)
    t.set(8, 0, LI[5] if on else LI[3])
    t.row(2, 8, 9, LI[3] if on else LI[1])
    t.rect(10, 0, 11, 1, ST[3])
    t.set(10, 0, ST[5])
    t.set(11, 1, ST[2])
    t.row(2, 10, 11, ST[1])
    return t.image()


BLOCK["control_desk_parts"] = lambda: desk_parts(False)
BLOCK["control_desk_parts_on"] = lambda: desk_parts(True)


# ---- Power Inlet ----------------------------------------------------------------------------------------------

def inlet_wall(t):
    """What every side of the inlet shares: base, corner posts, a mounting plate, the lime line and the cap."""
    t.rect(0, 0, 15, 15, GR[2])
    t.row(0, 0, 15, GR[1])
    t.row(1, 1, 14, GR[5])
    t.row(2, 1, 14, GR[3])
    t.rect(3, 3, 12, 13, GR[2])
    t.row(3, 3, 12, GR[0])
    t.plate(4, 4, 11, 11, GR, 3)
    t.row(12, 3, 12, LI[3])
    t.row(13, 3, 12, GR[0])
    for x, ramp in ((1, (ST[4], ST[2])), (13, (ST[3], ST[1]))):
        t.col(x, 3, 13, ramp[0])
        t.col(x + 1, 3, 13, ramp[1])
        t.set(x, 3, ST[5])
        t.set(x + 1, 13, ST[0])
    t.row(14, 0, 15, GR[4])
    t.row(15, 0, 15, GR[0])
    t.set(0, 14, GR[5])
    t.set(15, 14, GR[2])


@block("power_inlet_side")
def inlet_side():
    t = Tex()
    inlet_wall(t)
    t.grain(11, 4, GLOW)
    return t.image()


def inlet_front(lit):
    t = Tex()
    inlet_wall(t)
    # the socket: a steel collar with its corners cut, a dark well and three copper pins
    t.rect(4, 4, 11, 11, ST[2])
    t.row(4, 5, 10, ST[4])
    t.col(4, 5, 10, ST[3])
    t.row(11, 5, 10, ST[0])
    t.col(11, 5, 10, ST[1])
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.set(x, y, GR[3])
    ring = LI[3] if lit else LI[0]
    t.rect(5, 5, 10, 10, ring)
    well = (22, 34, 14) if lit else GR[0]
    t.rect(6, 6, 9, 9, well)
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)):
        t.set(x, y, ST[1])
    pin = CU[3] if lit else CU[1]
    for x, y in ((6, 9), (9, 6)):
        t.set(x, y, pin)
    bolt = LI[5] if lit else LI[1]              # the energy mark in the middle
    for x, y in ((8, 6), (7, 7), (8, 7), (7, 8), (8, 8), (7, 9)):
        t.set(x, y, bolt)
    t.grain(12, 4, GLOW + tuple(CU) + ((22, 34, 14),))
    return t.image()


BLOCK["power_inlet_front"] = lambda: inlet_front(False)
BLOCK["power_inlet_front_lit"] = lambda: inlet_front(True)


@block("power_inlet_top")
def inlet_top():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.row(0, 0, 15, GR[3])
    t.row(15, 0, 15, GR[0])
    t.plate(1, 1, 14, 14, GR, 3)
    t.plate(4, 4, 11, 11, ST, 1)
    t.rect(5, 5, 10, 10, GR[0])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        t.set(x, y, ST[3])
    for x in (7, 8):
        t.set(x, 2, LI[2])
        t.set(x, 13, LI[2])
    t.grain(13, 4, GLOW)
    return t.image()


def inlet_lens(lit):
    t = Tex()
    if lit:
        t.rect(5, 5, 10, 10, LI[3])
        t.rect(6, 6, 9, 9, LI[4])
        t.rect(7, 7, 8, 8, LI[5])
        t.row(0, 5, 10, LI[3])
    else:
        t.rect(5, 5, 10, 10, (30, 40, 28))
        t.rect(6, 6, 9, 9, (40, 54, 34))
        t.set(6, 6, (84, 104, 60))
        t.row(10, 5, 10, (22, 28, 22))
        t.row(0, 5, 10, (30, 40, 28))
    return t.image()


BLOCK["power_inlet_lens"] = lambda: inlet_lens(False)
BLOCK["power_inlet_lens_lit"] = lambda: inlet_lens(True)


@block("power_inlet_port")
def inlet_port():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    # a cable port end on: a steel ring round a dark hole with a copper core
    t.plate(0, 0, 5, 5, ST, 2)
    t.rect(1, 1, 4, 4, GR[0])
    t.rect(2, 2, 3, 3, CU[1])
    t.set(2, 2, CU[3])
    for x, y in ((0, 0), (5, 0), (0, 5), (5, 5)):
        t.set(x, y, ST[0])
    # the same port from the side and from above: a ribbed sleeve
    t.col(6, 0, 7, ST[3])
    t.col(7, 0, 7, ST[1])
    for x in range(6):
        t.set(x, 6, ST[3] if x % 2 == 0 else ST[1])
        t.set(x, 7, ST[1] if x % 2 == 0 else ST[0])
    # the top of the socket's collar
    t.row(0, 8, 15, ST[4])
    t.row(1, 8, 15, ST[2])
    t.grain(14, 4, tuple(CU))
    return t.image()


# ---- Ride Generator -------------------------------------------------------------------------------------------

def generator_wall(t):
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(1, 4, 14, 12, GR, 3)
    t.row(4, 1, 14, GR[5])
    t.row(11, 2, 13, LI[3])
    t.row(12, 1, 14, GR[0])
    for x, y in ((2, 5), (13, 5), (2, 10), (13, 10)):
        t.set(x, y, ST[2])
    t.row(13, 0, 15, GR[5])
    t.row(14, 0, 15, GR[3])
    t.row(15, 0, 15, GR[0])
    for x in range(1, 16, 3):                     # the base's bolts
        t.set(x, 14, ST[1])


@block("ride_generator_side")
def generator_side():
    t = Tex()
    generator_wall(t)
    # cooling slots, seen on the back; the flywheels cover them on the sides
    for y in (6, 8):
        t.row(y, 4, 11, GR[0])
        t.row(y + 1, 4, 11, GR[4])
    t.grain(15, 4, GLOW)
    return t.image()


def generator_front(lit):
    t = Tex()
    generator_wall(t)
    # the firebox door: a steel frame round a grate
    t.rect(4, 6, 11, 12, ST[2])
    t.row(6, 4, 11, ST[4])
    t.col(4, 6, 12, ST[3])
    t.col(11, 6, 12, ST[1])
    t.row(12, 4, 11, ST[0])
    glow = [FI[2], FI[3], FI[3], FI[4], FI[5]] if lit else [(26, 18, 16)] * 4 + [(40, 22, 16)]
    for i, y in enumerate(range(7, 12)):
        t.row(y, 5, 10, glow[i])
    for y in (8, 10):
        t.row(y, 5, 10, FI[0] if lit else GR[0])
        for x in (6, 9):
            t.set(x, y, FI[1] if lit else GR[2])
    if lit:
        t.set(7, 11, FI[5])
        t.set(8, 9, FI[5])
        t.set(6, 7, FI[1])
    # a pressure gauge and the door's latch
    t.rect(12, 6, 13, 7, ST[4])
    t.set(13, 6, LI[3] if lit else LI[1])
    t.set(12, 7, ST[1])
    t.rect(2, 7, 2, 9, ST[1])
    t.set(2, 7, ST[3])
    t.grain(16, 4, GLOW)
    return t.image()


BLOCK["ride_generator_front"] = lambda: generator_front(False)
BLOCK["ride_generator_front_lit"] = lambda: generator_front(True)


@block("ride_generator_top")
def generator_top():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.row(0, 0, 15, GR[4])
    t.col(0, 0, 15, GR[3])
    t.row(15, 0, 15, GR[0])
    t.plate(1, 1, 14, 14, GR, 3)
    t.row(8, 9, 13, GR[1])
    for x, y in ((2, 2), (13, 2), (2, 14), (13, 14), (9, 13), (13, 13)):
        t.set(x, y, ST[2])
    t.grain(17, 4)
    return t.image()


def generator_coil(lit):
    """The dynamo's drum: copper windings between two lime rings. Its axis runs north to south."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    ring = LI[4] if lit else LI[1]

    def winding(i, last):
        if i in (0, last):
            return ST[2]
        if i in (1, last - 1):
            return ring
        return CU[3] if i % 2 else CU[1]

    round_side = [1.12, 1.0, 0.84, 0.66]
    for x in range(3, 13):                        # from the side: ten along, four high
        for y in range(4):
            c = winding(x - 3, 9)
            t.set(x, y, c if c == ring and lit else scaled(c, round_side[y]))
    round_top = [0.7, 0.88, 1.04, 1.16, 1.04, 0.88, 0.7]
    for y in range(6, 16):                        # from above: seven across, ten along
        for x in range(7):
            c = winding(y - 6, 9)
            t.set(x, y, c if c == ring and lit else scaled(c, round_top[x]))
    # the end cap: a steel plate with a lime hub
    t.plate(8, 6, 14, 9, ST, 2)
    t.rect(10, 7, 12, 8, GR[1])
    t.set(11, 7, ring)
    t.set(11, 8, LI[5] if lit else LI[0])
    return t.image()


BLOCK["ride_generator_coil"] = lambda: generator_coil(False)
BLOCK["ride_generator_coil_lit"] = lambda: generator_coil(True)


@block("ride_generator_parts")
def generator_parts():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    wheel = ["sSSSSs",
             "SwGGsS",
             "SGLlGS",
             "SGlLGS",
             "SsGGdS",
             "sSSSSd"]
    key = {"S": ST[2], "s": ST[1], "w": ST[4], "d": ST[0], "G": GR[1], "L": LI[3], "l": LI[1]}
    for y, line in enumerate(wheel):
        for x, ch in enumerate(line):
            if 1 <= y <= 4:
                t.set(x, y - 1, key[ch])          # the flywheel's wide half: six by four
            if 1 <= x <= 4:
                t.set(x - 1, 4 + y, key[ch])      # and its tall half: four by six
    t.col(6, 0, 5, ST[1])
    t.col(7, 0, 6, ST[1])
    t.row(0, 8, 15, ST[4])
    # the junction box: its side and its lid
    t.row(2, 8, 11, GR[5])
    t.row(3, 8, 11, GR[3])
    t.set(9, 3, LI[3])
    t.plate(8, 4, 11, 7, GR, 3)
    t.set(9, 5, ST[3])
    # the exhaust: its side and the hole at the top
    for x, k in ((12, 1.1), (13, 0.95), (14, 0.75)):
        t.set(x, 2, scaled(ST[3], k))
        t.set(x, 3, scaled(ST[1], k))
        t.set(x, 4, scaled(ST[0], k))
        t.set(x, 5, scaled(GR[4], k))
    t.rect(12, 6, 14, 8, ST[1])
    t.row(6, 12, 14, ST[3])
    t.set(13, 7, INK)
    t.grain(18, 3, GLOW + (INK,))
    return t.image()


# ---- Ride Designer --------------------------------------------------------------------------------------------

@block("ride_designer_frame")
def designer_frame():
    """Every side at once: steel legs at the edges, the dark panel of the drawers between them."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.rect(3, 6, 12, 13, GR[3])
    t.row(6, 3, 12, GR[1])
    t.row(7, 3, 12, GR[5])
    t.row(13, 3, 12, GR[0])
    for x in (4, 11):
        for y in (8, 12):
            t.set(x, y, ST[1])
    t.row(10, 3, 12, GR[1])
    t.row(11, 3, 12, GR[4])
    for x in (1, 13):
        t.col(x, 0, 15, ST[3])
        t.col(x + 1, 0, 15, ST[1])
        t.set(x, 7, ST[5])
        t.row(12, x, x + 1, LI[3])
        t.row(13, x, x + 1, LI[0])
    t.grain(21, 4, GLOW)
    return t.image()


@block("ride_designer_top")
def designer_top():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.row(1, 0, 15, GR[4])
    t.row(15, 0, 15, GR[1])
    t.col(0, 1, 15, GR[4])
    t.col(15, 1, 15, GR[1])
    t.grain(22, 4)
    return t.image()


@block("ride_designer_glass")
def designer_glass():
    """Dark glass with the drawing grid; columns 1 to 14 and rows 5 to 14 are seen."""
    t = Tex()
    glass = (12, 20, 18)
    t.rect(0, 0, 15, 15, glass)
    grid, cross = (38, 58, 20), (66, 92, 24)
    for x in range(1, 15):
        for y in range(5, 15):
            on_x, on_y = x % 3 == 1, y % 3 == 0
            if on_x and on_y:
                t.set(x, y, cross)
            elif on_x or on_y:
                t.set(x, y, grid)
    # the ride on the board, seen from above
    for x, y, c in ((4, 12, 3), (5, 12, 3), (6, 12, 3), (7, 12, 3), (8, 12, 3), (9, 12, 3), (10, 11, 3), (11, 10, 3),
                    (11, 9, 3), (10, 8, 3), (9, 8, 3), (8, 9, 3), (7, 9, 3), (6, 8, 3), (5, 8, 3), (4, 9, 3),
                    (3, 10, 3), (3, 11, 3)):
        t.set(x, y, LI[c])
    t.set(6, 12, LI[5])
    t.set(7, 12, LI[5])
    for x, y in ((12, 7), (13, 6), (11, 7), (12, 6)):      # a glint in the corner
        t.set(x, y, (58, 78, 72))
    t.row(5, 1, 14, ST[1])
    t.row(14, 1, 14, ST[0])
    t.col(1, 5, 14, ST[1])
    t.col(14, 5, 14, ST[0])
    return t.image()


@block("ride_designer_console")
def designer_console():
    """The console from above (rows 0 to 4, the operator's edge first), then the trims of the table."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(0, 0, 15, 4, GR, 4)
    t.rect(1, 1, 7, 3, GR[1])
    t.rect(8, 1, 10, 1, ST[1])                              # labels, keys and lamps between dials and lever
    for x, c in ((8, LI[3]), (9, YE[1]), (10, RD[3])):
        t.set(x, 3, c)
    t.set(8, 1, ST[3])
    t.set(10, 1, ST[3])
    t.rect(11, 1, 14, 3, GR[0])
    # the table's edge: steel over lime
    t.row(10, 0, 15, ST[4])
    t.row(11, 0, 15, LI[3])
    t.row(12, 0, 15, GR[4])                                 # the shelf's edge
    t.row(13, 0, 15, ST[2])                                 # the glass's rim
    t.grain(23, 4, GLOW)
    return t.image()


@block("ride_designer_parts")
def designer_parts():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    for y in (0, 3):                                        # two drawer fronts
        t.plate(0, y, 7, y + 2, ST, 1)
        t.set(0, y + 1, LI[3])
        t.set(7, y + 1, GR[1])
    t.rect(0, 6, 7, 9, GR[3])
    # a dial from above and from the side
    t.rect(8, 0, 9, 1, ST[3])
    t.set(8, 0, ST[5])
    t.set(9, 0, LI[3])
    t.set(9, 1, ST[2])
    t.row(2, 8, 9, ST[1])
    t.row(4, 8, 11, ST[4])                                  # a drawer handle
    t.row(5, 8, 11, ST[1])
    t.plate(8, 6, 10, 8, ST, 1)                             # a foot
    t.row(9, 8, 10, ST[0])
    t.rect(12, 0, 13, 1, LI[4])                             # a projector lamp at each corner of the glass
    t.set(12, 0, LI[5])
    t.row(2, 12, 13, LI[3])
    t.row(3, 12, 13, ST[1])
    t.rect(14, 0, 15, 2, LI[3])                             # the big key: build
    t.row(0, 14, 15, LI[4])
    t.set(14, 0, LI[5])
    t.row(2, 14, 15, LI[2])
    t.row(3, 14, 15, LI[1])
    # two rolled plans: from the side, then from the end
    white, dim, dark = (226, 232, 224), (196, 204, 198), (150, 160, 156)
    t.row(10, 0, 8, white)
    t.row(11, 0, 8, dim)
    t.rect(4, 10, 4, 11, LI[2])
    blue = [(120, 170, 206), (84, 132, 170), (52, 90, 124)]
    t.row(12, 0, 8, blue[0])
    t.row(13, 0, 8, blue[1])
    t.rect(3, 12, 3, 13, white)
    for y, ramp in ((10, (white, dim, dark)), (12, blue)):
        t.set(10, y, ramp[0])
        t.set(11, y, ramp[1])
        t.set(10, y + 1, ramp[1])
        t.set(11, y + 1, ramp[2])
    t.grain(24, 3, GLOW)
    return t.image()


# ---- Steel Support --------------------------------------------------------------------------------------------

@block("steel_support")
def support_post():
    """A round post: bright a little left of the middle, dark at its edges, the same from every side."""
    t = Tex()
    ramp = [ST[0], ST[1], ST[2], ST[3], ST[3], ST[4], ST[3], ST[2], ST[2], ST[1], ST[0], ST[0]]
    for x in range(16):
        t.col(x, 0, 15, ramp[max(0, min(11, x - 2))])
    t.grain(25, 4)
    return t.image()


@block("steel_support_joint")
def support_joint():
    t = Tex()
    t.rect(0, 0, 15, 15, ST[1])
    t.plate(4, 4, 11, 11, ST, 2)
    for x, y in ((6, 4), (9, 4), (4, 6), (4, 9), (11, 6), (11, 9), (6, 11), (9, 11)):
        t.set(x, y, GR[2])
    t.row(14, 0, 15, GR[5])
    t.row(15, 0, 15, GR[3])
    for x in (5, 8, 10):                                    # bolts round the rim
        t.set(x, 14, ST[4])
    t.grain(26, 4)
    return t.image()


# ---- Timber Support -------------------------------------------------------------------------------------------

@block("timber_support")
def timber_post():
    """Squared timber: long grain down the post, lit along its left edge, the same from every side."""
    t = Tex()
    for x0, x1 in ((0, 5), (6, 9), (10, 15)):               # the posts at both sides, and their narrow faces
        t.rect(x0, 0, x1, 15, PW[2])
        t.col(x0 + (1 if x0 != 6 else 0), 0, 15, PW[4])
        t.col(x1 - (1 if x1 != 9 else 0), 0, 15, PW[0])
    for x, y1, y2 in ((3, 1, 6), (3, 10, 14), (12, 3, 9), (13, 11, 15), (7, 2, 8), (8, 9, 13)):
        t.col(x, y1, y2, PW[1])
    t.col(12, 11, 13, PW[3])
    t.grain(31, 5)
    return t.image()


@block("timber_support_end")
def timber_end():
    """The sawn end of a post, with its rings."""
    t = Tex()
    t.rect(0, 0, 15, 15, PW[3])
    for y in range(16):
        for x in range(16):
            ring = max(abs(x % 10 - 2.5), abs(y - 7.5))
            t.set(x, y, (PW[1], PW[3], PW[2], PW[4])[int(ring) % 4])
    t.grain(32, 4)
    return t.image()


@block("timber_support_brace")
def timber_brace():
    """The planks of the trestle: the bolted cross beam above, the braces below."""
    t = Tex()
    t.rect(0, 0, 15, 15, PW[2])
    t.row(0, 0, 15, PW[4])
    t.row(1, 0, 15, PW[2])
    t.row(2, 0, 15, PW[3])
    t.rect(0, 3, 15, 4, PW[2])
    t.row(5, 0, 15, PW[1])
    for x in (3, 12):                                       # iron bolts through both posts
        t.set(x, 0, GR[4])
        t.set(x, 1, GR[1])
    t.row(8, 0, 15, PW[3])
    t.row(9, 0, 15, PW[1])
    t.row(10, 0, 15, PW[3])
    for x in (4, 9, 14):
        t.set(x, 8, PW[2])
    t.grain(33, 5, (GR[4], GR[1]))
    return t.image()


# ---- The park -------------------------------------------------------------------------------------------------

@block("park_body")
def park_body():
    """Painted graphite plate, for every housing and foot."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    t.plate(0, 0, 15, 15, GR, 3)
    t.plate(3, 3, 12, 12, GR, 2)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        t.set(x, y, ST[2])
    t.grain(31, 5, (ST[2],))
    return t.image()


@block("park_steel")
def park_steel():
    """Round steel tube: lit on the left, in shade on the right, once every four texels."""
    t = Tex()
    for x in range(16):
        t.col(x, 0, 15, (ST[3], ST[4], ST[2], ST[1])[x % 4])
    t.grain(33, 6)
    return t.image()


@block("park_parts")
def park_parts():
    """The small parts all park blocks share; ``tools/content.py`` lists where each one is."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])

    def light(x, ramp, on):
        a, b, c = (4, 5, 3) if on else (1, 2, 0)
        t.rect(x, 0, x + 3, 3, ramp[a])
        t.rect(x + 1, 1, x + 2, 2, ramp[b])
        t.set(x + 1, 1, WH[3] if on else ramp[3])
        for px, py in ((x, 0), (x + 3, 0), (x, 3), (x + 3, 3)):
            t.set(px, py, ramp[c])

    light(0, LI, True)
    light(4, LI, False)
    light(8, RD, True)
    light(12, RD, False)
    for y in (4, 5):
        for x in range(16):
            t.set(x, y, YE[1 + (y == 4)] if (x + y) % 4 < 2 else INK)
    t.row(6, 0, 15, LI[3])
    t.row(7, 0, 15, ST[3])
    t.row(8, 0, 15, GR[4])
    t.row(9, 0, 15, GR[1])
    for x in range(8):
        t.col(x, 10, 13, GR[0] if x % 2 else GR[4])
    t.plate(8, 10, 11, 13, ST, 2)
    t.rect(9, 11, 10, 12, ST[1])
    t.set(9, 11, ST[5])
    t.rect(12, 10, 15, 13, GR[0])
    t.row(10, 12, 15, INK)
    t.row(14, 0, 15, GR[4])
    t.row(15, 0, 15, GR[1])
    return t.image()


@block("entrance_gate_side")
def entrance_side():
    """The turnstile's cabinet, 12 long and 11 high: a dark panel with a big lime ticket."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    t.plate(2, 4, 13, 14, GR, 3)
    t.rect(3, 5, 12, 12, GR[1])
    t.row(5, 3, 12, GR[0])
    # a ticket: notched at both ends, with its tear lines
    t.rect(4, 6, 11, 11, LI[3])
    t.row(6, 4, 11, LI[4])
    t.row(11, 4, 11, LI[2])
    for x in (4, 11):
        t.rect(x, 8, x, 9, GR[1])
    for x in (6, 9):
        for y in (7, 9, 11):
            t.set(x, y, LI[1])
    t.row(13, 3, 12, ST[1])
    for x in (3, 12):
        t.set(x, 13, ST[4])
    t.grain(35, 4, GLOW)
    return t.image()


@block("entrance_gate_top")
def entrance_top():
    """The lid (left), the ticket reader (7..9, 2..5) and the go and wait lights (12..15, 0..2 and 4..6)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(0, 1, 5, 14, GR, 3)
    t.rect(1, 11, 4, 12, GR[1])
    for y in (11, 12):
        t.set(2, y, LI[1])
        t.set(3, y, LI[1])
    t.rect(7, 2, 9, 5, TE[1])
    t.row(2, 7, 9, TE[3])
    t.rect(8, 3, 8, 4, TE[4])
    t.row(5, 7, 9, GR[0])
    # wait: a red bar; go: a lime arrow
    t.rect(12, 0, 15, 2, RD[0])
    t.row(1, 12, 15, RD[4])
    t.rect(12, 4, 15, 6, LI[0])
    t.set(13, 4, LI[4])
    t.set(14, 4, LI[4])
    t.row(5, 12, 15, LI[4])
    t.set(13, 6, LI[4])
    t.set(14, 6, LI[4])
    t.grain(36, 3, GLOW + tuple(TE))
    return t.image()


@block("exit_gate_front")
def exit_front():
    """The two leaves from outside, ten by ten: no entry. The post lights are at 12..14, 4..6 and 8..10."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    for x in (0, 5):
        t.plate(x, 0, x + 4, 9, GR, 3)
    centre = 4.5
    for y in range(10):
        for x in range(10):
            d = (x - centre) ** 2 + (y - centre) ** 2
            if d <= 13.5:
                t.set(x, y, RD[3] if y < 6 else RD[2])
            if 13.5 < d <= 17.5:
                t.set(x, y, WH[2])
    t.rect(2, 4, 7, 5, WH[3])
    t.col(4, 0, 0, GR[1])
    t.rect(12, 4, 14, 6, RD[0])
    t.row(5, 12, 14, RD[4])
    t.rect(12, 8, 14, 10, LI[0])
    t.set(13, 8, LI[4])
    t.row(9, 12, 14, LI[4])
    t.set(13, 10, LI[3])
    t.grain(37, 3, GLOW + tuple(WH))
    return t.image()


@block("exit_gate_back")
def exit_back():
    """The two leaves from the ride's side: a lime arrow that says this way out."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    for x in (0, 5):
        t.plate(x, 0, x + 4, 9, GR, 3)
    for i in range(4):
        t.set(1 + i, 4 - i, LI[4])
        t.set(8 - i, 4 - i, LI[4])
        t.set(1 + i, 5 - i, LI[3])
        t.set(8 - i, 5 - i, LI[3])
    t.rect(4, 2, 5, 8, LI[3])
    t.row(8, 4, 5, LI[2])
    t.grain(38, 3, GLOW)
    return t.image()


@block("queue_fence_rope")
def fence_rope():
    """Lime rope, twisted along u and along v."""
    t = Tex()
    for y in range(16):
        for x in range(16):
            t.set(x, y, (LI[3], LI[4], LI[2], LI[1])[(x + y) % 4])
    return t.image()


@block("ride_sign_face")
def sign_face():
    """The board, 14 by 12: near black, with a thin edge. The game writes on it."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.rect(1, 1, 14, 12, GR[0])
    t.row(1, 1, 14, INK)
    t.col(1, 1, 12, INK)
    t.row(12, 1, 14, GR[1])
    t.col(14, 1, 12, GR[1])
    return t.image()


@block("ride_sign_back")
def sign_back():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(1, 1, 14, 12, GR, 3)
    t.plate(5, 3, 10, 8, GR, 2)
    for y in (4, 5, 6, 7):
        t.row(y, 6, 9, GR[0] if y % 2 else GR[4])
    t.row(10, 2, 13, LI[1])
    t.grain(39, 4, GLOW)
    return t.image()


@block("track_sensor_front")
def sensor_front():
    """The eyes, alight (9, 0) and dark (9, 6), and the plate between them."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    for y, on in ((0, True), (6, False)):
        t.rect(9, y, 13, y + 4, GR[1])
        for x, py in ((9, y), (13, y), (9, y + 4), (13, y + 4)):
            t.set(x, py, GR[4])
        t.rect(10, y + 1, 12, y + 3, LI[4] if on else TE[0])
        t.set(11, y + 2, LI[5] if on else TE[1])
        t.set(10, y + 1, WH[3] if on else TE[3])
    t.plate(2, 12, 13, 15, GR, 3)
    t.grain(40, 3, GLOW + tuple(TE) + tuple(WH))
    return t.image()


@block("track_sensor_back")
def sensor_back():
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    t.plate(2, 5, 13, 10, GR, 3)
    t.row(6, 4, 11, GR[1])
    t.row(8, 4, 11, GR[1])
    t.set(3, 6, ST[3])
    t.set(12, 8, ST[3])
    t.grain(41, 4)
    return t.image()


@block("ride_camera_front")
def camera_front():
    """Front (0, 0), back (0, 6), side (10, 0), glass (11, 6) and the flash, lit (0, 12) and dark (0, 14)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(0, 0, 9, 4, GR, 4)
    t.row(3, 0, 9, LI[3])
    t.rect(8, 1, 8, 1, RD[4])
    t.plate(0, 6, 9, 10, GR, 4)
    t.rect(2, 7, 6, 9, TE[0])
    t.row(7, 2, 6, TE[1])
    for x, y in ((3, 9), (4, 8), (5, 8), (6, 9)):
        t.set(x, y, TE[3])
    t.set(8, 7, LI[3])
    t.set(8, 9, ST[3])
    t.plate(10, 0, 15, 4, GR, 4)
    t.row(3, 10, 15, LI[3])
    t.rect(11, 6, 14, 9, BU[1])
    for x, y in ((11, 6), (14, 6), (11, 9), (14, 9)):
        t.set(x, y, GR[1])
    t.rect(12, 7, 13, 8, BU[0])
    t.set(12, 7, WH[3])
    t.set(13, 8, PU[2])
    t.rect(0, 12, 7, 13, WH[3])
    t.row(13, 1, 6, FI[5])
    t.rect(0, 14, 7, 15, WH[0])
    t.row(14, 1, 6, WH[2])
    t.grain(42, 4, GLOW + tuple(WH) + tuple(TE) + tuple(BU) + tuple(PU))
    return t.image()


@block("photo_booth_front")
def booth_front():
    """The curtain (0..7) and the wall with the screen (8..15)."""
    t = Tex()
    for x in range(8):
        t.col(x, 0, 15, (RD[3], RD[2], RD[1], RD[2])[x % 4])
    t.row(12, 0, 7, GO[1])
    t.row(13, 0, 7, RD[0])
    t.rect(8, 0, 15, 15, GR[3])
    t.col(8, 0, 15, GR[1])
    t.row(3, 8, 15, GR[5])
    t.row(12, 9, 15, LI[3])
    t.row(15, 8, 15, GR[1])
    t.grain(43, 4, GLOW)
    return t.image()


@block("photo_booth_side")
def booth_side():
    """A strip of three pictures painted large on a dark wall."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    t.row(3, 0, 15, GR[5])
    t.row(14, 0, 15, LI[3])
    t.row(15, 0, 15, GR[1])
    t.rect(4, 4, 11, 13, WH[2])
    t.col(11, 4, 13, WH[0])
    for y, sky in ((5, BU[2]), (8, OR[2]), (11, TE[2])):
        t.rect(5, y, 10, y + 1, sky)
        t.set(7, y, FI[4])
        t.set(8, y, FI[4])
        t.row(y + 1, 6, 9, LI[2])
    t.grain(44, 3, GLOW + tuple(WH) + tuple(BU) + tuple(OR) + tuple(TE))
    return t.image()


@block("photo_booth_panel")
def booth_panel():
    """The screen (0, 0, 6x5), the photos in the slot (7, 0, 3x4) and the lit roof's edges (rows 6 and 10)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    t.rect(0, 0, 5, 4, ST[1])
    t.rect(1, 1, 4, 3, BU[2])
    t.set(2, 1, FI[4])
    t.set(3, 1, FI[4])
    t.row(3, 1, 4, LI[3])
    t.set(2, 2, FI[3])
    t.set(3, 2, FI[3])
    t.rect(7, 0, 9, 3, WH[3])
    t.set(8, 0, BU[2])
    t.set(8, 2, OR[2])
    for y, lit in ((6, True), (10, False)):
        t.rect(0, y, 15, y + 2, GR[2])
        t.row(y, 0, 15, GR[4])
        for x in range(16):
            t.set(x, y + 1, (LI[4] if x % 3 == 0 else LI[0]) if lit else LI[3] if x % 5 == 0 else GR[1])
        t.row(y + 2, 0, 15, LI[2])
    return t.image()


@block("photo_booth_top")
def booth_top():
    t = Tex()
    t.plate(0, 0, 15, 15, GR, 3)
    t.rect(3, 3, 12, 12, GR[1])
    # a camera, seen on the roof from the ride
    t.rect(4, 6, 11, 11, WH[2])
    t.rect(6, 5, 9, 5, WH[2])
    t.rect(6, 7, 9, 10, GR[2])
    t.rect(7, 8, 8, 9, LI[3])
    t.row(11, 4, 11, WH[0])
    t.grain(45, 3, GLOW + tuple(WH))
    return t.image()


@block("fog_jet")
def fog_side():
    """The tank with its window (0, 0, 9x5), the neck (row 6), the ring (row 8) and the hose (10, 0)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.plate(0, 0, 8, 4, ST, 2)
    t.rect(2, 1, 6, 3, BU[0])
    t.row(2, 2, 6, BU[2])
    t.row(3, 2, 6, BU[1])
    t.set(3, 2, BU[3])
    t.row(6, 0, 9, GR[4])
    t.row(7, 0, 9, GR[1])
    t.row(8, 0, 9, WH[2])
    t.row(9, 0, 9, WH[0])
    for y in range(7):
        t.row(y, 10, 11, GR[4] if y % 2 else GR[1])
    t.grain(46, 4, tuple(BU))
    return t.image()


def fog_vent(on):
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    t.rect(0, 0, 8, 8, WH[1])
    t.rect(1, 1, 7, 7, WH[2] if on else GR[0])
    for y in (2, 4, 6):
        t.row(y, 1, 7, WH[3] if on else GR[4])
    return t.image()


BLOCK["fog_jet_vent"] = lambda: fog_vent(False)
BLOCK["fog_jet_vent_on"] = lambda: fog_vent(True)


@block("flame_jet")
def flame_side():
    """The pipe (0, 0, 3x6), its collar (4, 0), the pilot (4, 2), the bowl's foot (row 7) and the bowl (row 10)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    for x, colour in enumerate((CU[2], CU[3], CU[1])):
        t.col(x, 0, 5, colour)
    t.row(0, 4, 7, GO[2])
    t.rect(4, 2, 5, 3, CU[2])
    t.row(2, 4, 5, CU[3])
    t.row(7, 0, 9, GR[4])
    t.row(8, 0, 9, GR[1])
    t.row(10, 0, 9, CU[3])
    t.row(11, 0, 9, CU[1])
    t.row(12, 0, 9, CU[0])
    for x in (1, 4, 5, 8):
        t.set(x, 11, GR[0])
    t.grain(47, 7, tuple(GO))
    return t.image()


def flame_bowl(on):
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    t.rect(0, 0, 9, 9, CU[1])
    t.rect(1, 1, 8, 8, FI[1] if on else GR[0])
    t.rect(2, 2, 7, 7, FI[3] if on else GR[2])
    t.rect(3, 3, 6, 6, FI[4] if on else GR[0])
    t.rect(4, 4, 5, 5, FI[5] if on else FI[0])
    for x, y in ((3, 1), (6, 8), (1, 6), (8, 3)):
        t.set(x, y, FI[2] if on else GR[3])
    return t.image()


BLOCK["flame_jet_bowl"] = lambda: flame_bowl(False)
BLOCK["flame_jet_bowl_on"] = lambda: flame_bowl(True)


@block("confetti_cannon")
def cannon_side():
    """The striped barrel (0, 0, 8x10), its rings (rows 11 and 13) and the air tank (10, 0, 3x7)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    for y in range(10):
        for x in range(8):
            stripe = ((x + y) // 2) % 4
            t.set(x, y, (LI[3], WH[3], PU[2], WH[3])[stripe])
        t.set(7, y, scaled(t.px[(7, y)], 0.82))
    t.row(11, 0, 9, GO[2])
    t.row(12, 0, 9, GO[1])
    t.row(13, 0, 10, GO[2])
    t.row(14, 0, 10, GO[1])
    t.row(15, 0, 10, GO[0])
    for x, colour in enumerate((RD[4], RD[3], RD[1])):
        t.col(x + 10, 0, 6, colour)
    t.row(3, 10, 12, ST[3])
    return t.image()


def cannon_muzzle(on):
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    t.plate(0, 0, 9, 9, GO, 1)
    t.rect(1, 1, 8, 8, GR[0])
    if on:
        t.rect(3, 3, 6, 6, GR[2])
        t.set(2, 6, PU[2])
        t.set(7, 2, LI[3])
    else:
        bits = (LI[3], RD[4], BU[2], FI[3], PU[2], TE[3], WH[3])
        for y in range(1, 9):
            for x in range(1, 9):
                n = int((jitter(x, y, 77) + 1) * 3.99)
                if n < len(bits) and (x + y) % 5:
                    t.set(x, y, bits[n])
    return t.image()


BLOCK["confetti_cannon_muzzle"] = lambda: cannon_muzzle(False)
BLOCK["confetti_cannon_muzzle_on"] = lambda: cannon_muzzle(True)


@block("show_light")
def light_side():
    """The housing with its cooling ribs (0, 0, 8x6), the rim (row 7) and the back cap (row 9)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[2])
    for y in range(6):
        t.row(y, 0, 8, GR[5] if y % 2 == 0 else GR[1])
    t.col(0, 0, 5, GR[3])
    t.col(7, 0, 5, GR[1])
    t.row(7, 0, 9, LI[3])
    t.row(8, 0, 9, LI[1])
    t.row(9, 0, 9, GR[4])
    t.row(10, 0, 9, GR[1])
    t.grain(48, 4, GLOW)
    return t.image()


# The glass in the game's sixteen dye colours.
GLASS = {
    "white": (240, 244, 246), "orange": (249, 128, 29), "magenta": (208, 84, 198), "light_blue": (72, 188, 226),
    "yellow": (254, 216, 61), "lime": (150, 214, 36), "pink": (243, 139, 170), "gray": (92, 100, 104),
    "light_gray": (164, 164, 158), "cyan": (28, 160, 164), "purple": (144, 60, 192), "blue": (66, 74, 184),
    "brown": (142, 90, 54), "green": (100, 132, 28), "red": (186, 50, 42), "black": (44, 44, 52),
}


def light_lens(colour, on):
    """The lens from the front: rings that brighten towards the middle, and its edge in rows 9 and 10."""
    t = Tex()

    def mix(k):
        """0 is the colour in the dark, 1 the plain colour, 2 white."""
        if k <= 1:
            return scaled(colour, 0.35 + 0.65 * k)
        return tuple(int(round(c + (255 - c) * (k - 1))) for c in colour)

    levels = (0.8, 1.0, 1.45, 1.9) if on else (0.05, 0.3, 0.45, 0.25)
    t.rect(0, 0, 15, 15, mix(levels[0]))
    for ring in range(4):
        t.rect(ring, ring, 7 - ring, 7 - ring, mix(levels[ring]))
    if not on:
        t.set(2, 1, mix(1.5))
        t.set(1, 2, mix(1.3))
    t.row(9, 0, 9, mix(levels[1]))
    return t.image()


for _dye, _colour in GLASS.items():
    BLOCK["show_light_lens_" + _dye] = lambda c=_colour: light_lens(c, False)
    BLOCK["show_light_lens_%s_on" % _dye] = lambda c=_colour: light_lens(c, True)


@block("ride_speaker_front")
def speaker_front():
    """The front board, 14 by 15 from column 1: cloth over a dark plate."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    for y in range(16):
        for x in range(16):
            if (x + y) % 2:
                t.set(x, y, GR[2])
    t.plate(1, 0, 14, 14, GR, 3)
    for y in range(1, 14):
        for x in range(2, 14):
            t.set(x, y, GR[2] if (x + y) % 2 else GR[0])
    return t.image()


@block("ride_speaker_side")
def speaker_side():
    """The cabinet: planks in a lime line and steel corners."""
    t = Tex()
    for y in range(9):
        t.row(y, 0, 15, BR[2 if y % 4 else 1])
    for x, y in ((3, 1), (9, 2), (6, 5), (12, 6), (2, 7)):
        t.rect(x, y, x + 2, y, BR[3])
    t.row(0, 0, 15, GR[4])
    t.row(1, 0, 15, LI[3])
    t.row(8, 0, 15, GR[1])
    t.rect(0, 9, 15, 15, BR[1])
    t.grain(49, 7, GLOW)
    return t.image()


def speaker_cone(on):
    """The big cone (0, 0, 8x8) and the small one (9, 0, 4x4)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    t.rect(0, 0, 7, 7, ST[2])
    rings = ((3.9, ST[3]), (3.2, GR[0]), (2.9, GR[3]), (2.2, GR[4]), (1.5, LI[4] if on else LI[2]), (0.8, LI[5] if on else LI[3]))
    for y in range(8):
        for x in range(8):
            d = ((x - 3.5) ** 2 + (y - 3.5) ** 2) ** 0.5
            colour = GR[2]
            for radius, ring in rings:
                if d <= radius + 0.3:
                    colour = ring
            t.set(x, y, colour)
    for x, y in ((0, 0), (7, 0), (0, 7), (7, 7)):
        t.set(x, y, ST[4])
    t.rect(9, 0, 12, 3, ST[2])
    t.rect(10, 1, 11, 2, LI[4] if on else GR[0])
    for x, y in ((10, 0), (11, 0), (9, 1), (9, 2)):
        t.set(x, y, ST[3])
    t.set(10, 1, LI[5] if on else GR[4])
    return t.image()


BLOCK["ride_speaker_cone"] = lambda: speaker_cone(False)
BLOCK["ride_speaker_cone_on"] = lambda: speaker_cone(True)


# ---- items ----------------------------------------------------------------------------------------------------

KEY = {
    "k": (14, 16, 20), "g": GR[2], "G": GR[4], "h": GR[5],
    "d": ST[0], "s": ST[1], "S": ST[2], "w": ST[4], "W": ST[5],
    "l": LI[1], "y": LI[2], "L": LI[3], "Y": LI[5],
    "r": RD[1], "R": RD[3], "z": YE[1], "Z": YE[2],
}


def ramp(letters, colours):
    """Key letters for a ramp, dark to bright."""
    return dict(zip(letters, colours))


def sprite(rows, own=None):
    """A picture from 16 rows of key letters; ``own`` adds letters or changes them."""
    key = {**KEY, **(own or {})}
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise SystemExit("a sprite is 16 rows of 16")
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), (*key[ch], 255))
    return img


@item("track_wrench")
def track_wrench():
    return sprite([
        "................",
        "..........kk.kk.",
        ".........kSk.kwk",
        ".........kSk.kSk",
        ".........kSwkwSk",
        ".........kSSSSdk",
        "..........kSSdk.",
        ".........kSwdk..",
        "........kSwdk...",
        ".......kLYdk....",
        "......kLYlk.....",
        ".....kLYlk......",
        "....kSwlk.......",
        "...kSwdk........",
        "...kSdk.........",
        "....kk..........",
    ])


@item("steel_track")
def steel_track():
    """A curved piece: two steel rails on ties, with the lime spine between them."""
    return sprite([
        "................",
        "...........kkkk.",
        ".........kkwwSSk",
        ".......kkwwSSkkk",
        "......kwSSkkgLLk",
        ".....kwSkkgLLYkk",
        "....kwSkgGLYkkwk",
        "...kwSkgLLkkwwSk",
        "...kSkGLYkkwSSk.",
        "..kwSkLYkkwSkk..",
        "..kSkgLkkwSk....",
        ".kwSkLYkwSk.....",
        ".kSkgLkkSk......",
        ".kSkLlkwSk......",
        ".kkkkkkkkk......",
        "................",
    ])


@item("timber_track")
def timber_track():
    """A straight piece from above: brown planks across, two steel rails along."""
    return sprite([
        "...kk......kk...",
        ".kkwSkkkkkkwSkk.",
        "kedwSeeedeewSdek",
        "kbcwScbccbcwSbck",
        ".kkwSkkkkkkwSkk.",
        "...wS......wS...",
        ".kkwSkkkkkkwSkk.",
        "keewSdeeedewSeek",
        "kccwSbccbccwScbk",
        ".kkwSkkkkkkwSkk.",
        "...wS......wS...",
        ".kkwSkkkkkkwSkk.",
        "kdewSeedeeewSedk",
        "kbcwSccbbccwSbck",
        ".kkwSkkkkkkwSkk.",
        "...kk......kk...",
    ], ramp("abcde", BR))


@item("alloy_track")
def alloy_track():
    """The top of a hill from the side: two alloy tubes with struts between them."""
    return sprite([
        "................",
        "................",
        ".....kkkkkk.....",
        "...kkdeeddckk...",
        "..kdeedccccbbk..",
        ".kdedckkkkkcbbk.",
        "kdedkbS.kS.Skcbk",
        "kedkSkkSSkkSkccb",
        "kdckkddeedcbkkcb",
        "kdbkdedccccbbkcb",
        "kdckSckkkkkbSkcb",
        "kdbkdbk...kcbkcb",
        "kdckSck...kbSkcb",
        "kdbkdbk...kcbkcb",
        "kkkkkkk...kkkkkk",
        "................",
    ], ramp("abcde", TE))


@item("starsteel_track")
def starsteel_track():
    """A straight beam of white starsteel: dark underneath, with light along both edges and its joints showing."""
    return sprite([
        "............kkkk",
        "..........kkeqek",
        ".........kfpqqek",
        "........kepqqpek",
        ".......kfpGGpfk.",
        "......kepGqqek..",
        ".....kepqqqekg..",
        "....kfpqqpfkgk..",
        "...kepGGpekgk...",
        "..kepGqqekgk....",
        ".kepqqqekgk.....",
        "kfpqqpfkgk......",
        "keqGpekgk.......",
        "keGqekgk........",
        "kkeekgk.........",
        "..kkkk..........",
    ], {**ramp("bcdef", TE), **ramp("nopq", WH)})


@item("mine_train_car")
def mine_train_car():
    """The wooden locomotive from the side: a cab with a gold roof, the chimney, a lit lamp and the cowcatcher."""
    return sprite([
        "................",
        ".kkkkkkk..kkk...",
        "kGGGGGGGk.kgGk..",
        "kHHHHHHHk.kkk...",
        ".kkkkkkk..khk...",
        ".kd...ck..khk...",
        ".kd...ckkkkhkkk.",
        ".kd...ckeeeeeekk",
        ".kddddckdddhddYZ",
        ".kccccckccchccYZ",
        ".khhhhhkhhhhhhkk",
        ".kbcbcbcbcbcbcSk",
        ".kkkkkkkkkkkkkSS",
        "..kSwSk.kSwSkkSS",
        "..kSdSk.kSdSk.kk",
        "...kkk...kkk....",
    ], {**ramp("abcde", BR), "G": GO[2], "H": GO[1], "Y": FI[4], "Z": FI[3]})


@item("timber_car")
def timber_car():
    """A classic car from the side: a dark green tub with gold trim, a red bench and a lamp on its curled front."""
    return sprite([
        "................",
        "................",
        "................",
        ".kkk......kkkk..",
        "kGGGk....kGGGGk.",
        "kcdck.kSkkGccYZk",
        "kcrRk.kSkkbcckk.",
        "kcrRkkSkkkbcck..",
        "kcrRRRRRkbccck..",
        "kcccccccccccccLk",
        "kGGGGGGGGGGGGGGk",
        "kbbbccbbbccbbbbk",
        ".kkkkkkkkkkkkkk.",
        "..kSwSk..kSwSk..",
        "..kSdSk..kSdSk..",
        "...kkk....kkk...",
    ], {**ramp("abcd", GN), "G": GO[1], "L": GO[2], "Y": FI[4], "Z": FI[3], "R": RD[2], "r": RD[1]})


@item("spinner_car")
def spinner_car():
    """A round tub on its turntable: teal with a yellow band, seat backs all round, on a dark frame."""
    return sprite([
        "................",
        "....kkkkkkkk....",
        "..kkedkrRkedkk..",
        ".kedckrRRrkcdek.",
        ".kdckkrrrrkkcdk.",
        "kedkgggggggggdek",
        "kddkkggggggkkcdk",
        "kedddkkkkkkdddck",
        "kZZddddddddddzzk",
        "kzZZZZZZZZZzzzzk",
        ".kczzzzzzzzzzbk.",
        "..kkcccccccbkk..",
        "....kkkkkkkk....",
        ".kkkkhGGGGhkkkk.",
        "kSwSkkkkkkkkSwSk",
        ".kkk........kkk.",
    ], {**ramp("bcde", TE), "R": RD[3], "r": RD[1]})


@item("inverted_car")
def inverted_car():
    """A car that hangs: wheels round the blue rail at the top, the arm, and a yellow seat with nothing under it."""
    return sprite([
        "................",
        "kkkkkkkkkkkkkkkk",
        "dddddddddddddddd",
        "bbbbkkkkkkkkbbbb",
        "kkkkwSk..kwSkkkk",
        "...kSdkkkkSdk...",
        "....kkhGGhkk....",
        ".....kkGgkk.....",
        ".kkkk.kGgk.kkkk.",
        "kZYzkkkGgkkkZYzk",
        "kZzkSSkGgkZzkSSk",
        "kZzkkSkkkkZzkkSk",
        "kZzzzzk..kZzzzzk",
        ".kkkkzk...kkkkzk",
        "....kGk......kGk",
        "....kkk......kkk",
    ], {**ramp("abcd", BU), "Y": YE[2], "Z": YE[2], "z": YE[1]})


@item("wing_car")
def wing_car():
    """A wing car from the front: a slim teal and white body, a wing to each side and the seats out at the tips."""
    return sprite([
        "................",
        "................",
        ".......kk.......",
        "......kqqk......",
        ".kkk..kqqk..kkk.",
        "kSkSkkqddpkkSkSk",
        "kShSkkqddpkkShSk",
        "kgkgkkqdcpkkgkgk",
        "kddddkqdcpkddddk",
        "kccccqqdcpppccck",
        ".kkkkqqddpppkkk.",
        "..k.kkqddpkk.k..",
        ".....kkddkk.....",
        "....kSkkkkSk....",
        "....kdkkkkdk....",
        ".....k....k.....",
    ], {**ramp("abcd", TE), **ramp("nopq", WH)})


@item("single_rail_car")
def single_rail_car():
    """A long, low car on one orange rail: dark, with an orange nose and two seats in single file."""
    return sprite([
        "................",
        "................",
        "................",
        "................",
        "..kk....kk......",
        ".khRk..khRk.....",
        ".kGRk..kGRkkk...",
        "kkGRkkkkGRkhhkk.",
        "khGRRRkGGRRRGhck",
        "kGccccccccccdddd",
        "kgGGGGGGGGGGccdk",
        ".kkkkkkkkkkkkkk.",
        "..kSwSk...kSwSk.",
        "kkkkkkkkkkkkkkkk",
        "dddddddddddddddd",
        "bbbbbbbbbbbbbbbb",
    ], {**ramp("abcd", OR), "R": RD[2]})


@item("mag_car")
def mag_car():
    """A sleek white car without wheels, with light along its side and under it."""
    return sprite([
        "................",
        "................",
        "................",
        "................",
        "..kkkkk.........",
        ".kqqqqqkkkkk....",
        "kqpkkkqqkgGGkk..",
        "kqkgGGkqqkgGGGkk",
        "kqkggGkqqqkkkkqk",
        "kqqkkkqqqqqqqqqk",
        "keeeeeeeeeeeeeek",
        "kpdddddddddddppk",
        ".kkgggggggggggk.",
        "...kkkkkkkkkkk..",
        "..e.ff.ee.ff.e..",
        "................",
    ], {**ramp("bcdef", TE), **ramp("nopq", WH)})


@item("steel_car")
def steel_car():
    """A coaster car from the side: a lime tub with a high back, the seat, a steel lap bar and two wheels."""
    return sprite([
        "................",
        "................",
        ".kkkk...........",
        "kLYYLk....kk....",
        "kLLLLk...kSwk...",
        "kLGGLk..kSkkkkk.",
        "kLGGLkkkSkkLLLLk",
        "kLGGLLLLLLLLYYLk",
        "kLYYYYYYYLLLLLLk",
        "kyLLLLLLLLLLLLyk",
        ".kyykkkyyykkkyk.",
        "..kkSwSkkkSwSkk.",
        "...kSkSk.kSkSk..",
        "...kSSdk.kSSdk..",
        "....kkk...kkk...",
        "................",
    ])


@item("builder_cart")
def builder_cart():
    """A works cart from the side: a crane with a length of track on its hook, hazard stripes along the frame."""
    return sprite([
        ".kkkkkkkkkkkkk..",
        "kZzzkkZzzkkZzLk.",
        ".kkSkkkkkkkkLLk.",
        "..kSk......kyLk.",
        ".kkSkkk....kyLk.",
        "kwwwwwwk...kyLk.",
        "kLYLLLLk..kkyLkk",
        "kSkSkSkk.kLYYYLk",
        ".k.k.k.k.kLhhhLk",
        "kkkkkkkkkkLhGGLk",
        "kLLLLLLLLLLLLLyk",
        "kzkkzzkkzzkkzzkk",
        "kkkkkkkkkkkkkkkk",
        ".kSwSk....kSwSk.",
        ".kSdSk....kSdSk.",
        "..kkk......kkk..",
    ])


@item("ride_blueprint")
def ride_blueprint():
    """A blue plan, half unrolled, with a ride drawn on it in white."""
    return sprite([
        "................",
        "..kkkkkkkkkkkk..",
        ".knopnnnnnnnnmk.",
        ".kmlllllllllllk.",
        "..kkkkkkkkkkkk..",
        "..kbbbbbbbbbbk..",
        "..kbbbwwbbbbbk..",
        "..kbbwbbwbbbbk..",
        "..kbwbbbbwbwwk..",
        "..kwbbbbbbwbbk..",
        "..kbababababak..",
        "..kwwwwwwwwwwk..",
        ".kkkkkkkkkkkkkk.",
        ".knopnnnnnnnnmk.",
        ".kmlllllllllllk.",
        "..kkkkkkkkkkkk..",
    ], {**ramp("abcd", BU), **ramp("lmno", BU), "p": WH[3], "w": WH[3]})


@item("ride_photo")
def ride_photo():
    """A photo in its white frame: two riders with their arms up in a lime car, against the sky."""
    return sprite([
        "................",
        ".kkkkkkkkkkkkkk.",
        ".kwwwwwwwwwwwwk.",
        ".kwccccccccccqk.",
        ".kwecceccecceqk.",
        ".kweffecceffeqk.",
        ".kwcffccccffcqk.",
        ".kwkrrkkkkrrkqk.",
        ".kwLLLLLLLLLLqk.",
        ".kwLYYYYYYYYLqk.",
        ".kwyyyyyyyyyyqk.",
        ".kwSSSSSSSSSSqk.",
        ".kwwwwwwwwwwwqk.",
        ".kwwwwwwwwwwqqk.",
        ".kkkkkkkkkkkkkk.",
        "................",
    ], {**ramp("abcd", BU), "e": FI[3], "f": FI[4], "w": WH[3], "q": WH[1]})


# ---- The bases of the flat rides ------------------------------------------------------------------------------

@block("flat_parts")
def flat_parts():
    """Four little screens and the colours of the miniatures; ``tools/content.py`` lists where each one is."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    for x, y, lines in ((0, 0, ("..####..", ".#.##.#.", ".#.##.#.", "..####..")),       # a wheel
                        (8, 0, ("...##...", "...##...", ".######.", "...##...")),       # a mast and its carriage
                        (0, 4, (".######.", "..#..#..", ".#.##.#.", "#..##..#")),       # chairs that fly out
                        (8, 4, ("...##...", ".######.", "..#..#..", ".######."))):      # a canopy on poles
        for dy, line in enumerate(lines):
            for dx, mark in enumerate(line):
                t.set(x + dx, y + dy, LI[4] if mark == "#" else LI[0])

    def swatch(x, y, ramp, a, b, c):
        t.rect(x, y, x + 3, y + 1, ramp[b])
        t.row(y, x, x + 3, ramp[c])
        t.set(x + 3, y + 1, ramp[a])

    swatch(0, 8, RD, 1, 3, 4)
    swatch(4, 8, PW, 2, 3, 4)
    swatch(8, 8, GO, 0, 1, 2)
    swatch(12, 8, TE, 1, 2, 3)
    swatch(0, 10, OR, 1, 2, 3)
    swatch(4, 10, PU, 1, 2, 3)
    swatch(8, 10, BU, 1, 2, 3)
    for x in range(12, 16):
        for y in (10, 11):
            t.set(x, y, FI[5] if (x + y) % 2 else FI[3])
    # keys, the mirror, a window, chain, copper and the button
    t.rect(0, 12, 5, 13, GR[0])
    for i, colour in enumerate((YE[2], ST[4], TE[3])):
        t.set(2 * i, 12, colour)
        t.set(2 * i + 1, 13, (ST[4], LI[3], OR[2])[i])
    for i in range(4):
        for j in range(4):
            t.set(6 + i, 12 + j, TE[4] if i == j or i == j + 1 else BU[3])
    t.rect(10, 12, 13, 13, TE[4])
    t.row(13, 10, 13, BU[3])
    for i in range(4):
        t.set(10 + i % 2, 14 + i // 2, ST[4] if (i + i // 2) % 2 else ST[1])
    t.rect(14, 12, 15, 15, CU[2])
    t.col(14, 12, 15, CU[3])
    t.row(13, 14, 15, CU[1])
    t.rect(0, 14, 1, 15, LI[3])
    t.set(0, 14, LI[5])
    t.rect(2, 14, 5, 15, WH[2])
    t.row(14, 2, 5, WH[3])
    return t.image()


@block("flat_side")
def flat_side():
    """The motor housing, in strips three high: the front with its name plate, the back with grilles, the sides with the
    copper windings of the motor in a window."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[3])
    for y in (0, 4, 8):
        t.row(y, 0, 15, GR[4])
        t.row(y + 2, 0, 15, GR[2])
        for x in (0, 15):
            t.set(x, y + 1, ST[2])
    t.rect(4, 0, 11, 2, GR[1])
    t.row(1, 5, 10, LI[3])
    t.set(5, 1, LI[1])
    t.set(10, 1, LI[1])
    for x in (2, 13):
        t.set(x, 1, YE[1])
    for x in range(2, 14):
        t.col(x, 4, 6, GR[0] if x % 2 else GR[4])
    t.rect(3, 8, 12, 10, GR[0])
    for x in range(4, 12):
        t.col(x, 8, 10, CU[2] if x % 2 else CU[1])
        t.set(x, 8, CU[3] if x % 2 else CU[2])
    t.rect(7, 8, 8, 10, ST[2])
    t.set(7, 8, ST[4])
    t.grain(61, 4, GLOW)
    return t.image()


@block("flat_deck")
def flat_deck():
    """Anti-slip plate with a yellow line round it."""
    t = Tex()
    t.plate(0, 0, 15, 15, GR, 3)
    for i in range(1, 15):
        for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
            t.set(x, y, YE[1] if i % 4 < 2 else GR[1])
    for y in range(3, 13):
        for x in range(3, 13):
            t.set(x, y, GR[4] if (x + 2 * y) % 5 == 0 else GR[2])
    t.grain(62, 4, GLOW)
    return t.image()


@block("drop_tower_mast")
def drop_tower_mast():
    """A lattice (0..2), a slim round mast (4..5), and the lit collars of the carriage (4..8, 0..2) and of the head (8..11)."""
    t = Tex()
    t.rect(0, 0, 15, 15, GR[1])
    for y in range(11):
        for x in range(3):
            t.set(x, y, ST[3] if x == (0, 1, 2, 1)[y % 4] else GR[0])
        t.set(4, y, WH[2] if y % 4 < 2 else PU[2])
        t.set(5, y, WH[1] if y % 4 < 2 else PU[1])
    for x in range(8, 12):
        t.set(x, 0, GO[2])
        t.set(x, 1, FI[4] if x % 2 else PU[1])
    t.rect(12, 0, 15, 2, GR[3])
    t.grain(63, 4, GLOW)
    return t.image()


@block("carousel_canopy")
def carousel_canopy():
    """Red and cream stripes from the middle out."""
    t = Tex()
    for y in range(16):
        for x in range(16):
            slice_ = int((math.atan2(y - 7.5, x - 7.5) + math.pi) / (math.pi / 4) + 0.001) % 2
            t.set(x, y, RD[3] if slice_ else PW[4])
    return t.image()


@block("carousel_floor")
def carousel_floor():
    """Boards in rings, light and dark, with a brass line between them."""
    t = Tex()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            ring = PW[2] if (x + y) % 3 else PW[1]
            t.set(x, y, GO[1] if 3.6 < r < 4.5 else BR[3] if r >= 4.5 else ring)
    t.grain(65, 5)
    return t.image()


# ---- writing --------------------------------------------------------------------------------------------------

def expected():
    """Every texture as it is painted, before the finishing step of the block textures."""
    out = {}
    for name, paint in BLOCK.items():
        out[TEXTURES / "block" / (name + ".png")] = paint()
    for name, paint in ITEM.items():
        out[TEXTURES / "item" / (name + ".png")] = paint()
    return out


def up_to_date(path, img):
    """True when the file on disk has the pixels it should have; a block texture must be finished and marked."""
    if not path.exists():
        return False
    with Image.open(path) as there:
        if path.parent.name == "block":
            if not is_finished(there):
                return False
            img = finish(img, path.stem, NAMESPACE)
        return there.convert("RGBA").tobytes() == img.tobytes()


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    args = parser.parse_args()
    files = expected()
    problems = []
    for path, img in files.items():
        if up_to_date(path, img):
            continue
        if args.check:
            problems.append(("STALE   " if path.exists() else "MISSING ") + path.relative_to(REPO).as_posix())
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            if path.parent.name == "block":
                save_block(img, str(path), NAMESPACE)
            else:
                img.save(path, format="PNG", optimize=False, compress_level=9)
    for kind in ("block", "item"):
        folder = TEXTURES / kind
        for path in sorted(folder.glob("*.png")) if folder.is_dir() else []:
            if path not in files:
                problems.append("ORPHAN  " + path.relative_to(REPO).as_posix())
    for line in problems:
        print(line)
    print("%d block and %d item textures: %s" % (len(BLOCK), len(ITEM), "FAILED" if problems else "ok"))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
