#!/usr/bin/env python3
"""
Draws textures/entity/ride.png, the one picture every ride is drawn with: 256x256, 32 pixels to a block. The parts are
the ones of client/mesh/Skin.java. They are close to white, because the mesh gives them their colour.

Usage: python tools/gen_ride_texture.py [--check]   (needs Pillow)
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "common", "src", "main", "resources", "assets", "nerocoasters", "textures", "entity",
                   "ride.png")
SIZE = 256
# name: x, y, width, height
PARTS = {
    "metal": (0, 0, 64, 64),
    "rail": (64, 0, 64, 64),
    "chain": (128, 0, 16, 64),
    "stripe": (144, 0, 48, 16),
    "rubber": (192, 0, 32, 32),
    "rope": (224, 0, 16, 64),
    "seat": (0, 64, 32, 32),
    "panel": (64, 64, 64, 64),
    "grate": (128, 64, 64, 64),
    "wood": (0, 192, 64, 64),
    "boards": (64, 192, 64, 64),
    "stone": (128, 192, 64, 64),
    "pulse": (192, 192, 16, 64),
    "glow": (208, 192, 48, 64),
    "plank": (0, 128, 64, 64),
    "hull": (64, 128, 64, 32),
    "pad": (64, 160, 32, 32),
    "shine": (96, 160, 32, 32),
    "lamp": (128, 128, 32, 32),
    "sleek": (160, 128, 64, 32),
    "band": (128, 160, 16, 32),
    "mirror": (144, 16, 48, 48),
    "cloth": (192, 64, 64, 64),
    "star": (32, 64, 32, 32),
    "trim": (0, 96, 64, 32),
}
LINK = 8
BOARD = 8


def grey(value):
    v = max(0, min(255, int(round(value))))
    return v, v, v, 255


def metal(x, y, w, h, rnd):
    """Painted steel with a faint brush along it."""
    return grey(226 + rnd.randint(-5, 5) + (4 if x % 7 == 3 else 0))


def rail(x, y, w, h, rnd):
    """Bright steel, polished where the wheels run: at the top, which is the first and last column."""
    top = min(x, w - 1 - x) / (w / 2)
    return grey(255 - 45 * min(1, top * 2.2) + rnd.randint(-3, 3))


def chain(x, y, w, h, rnd):
    """Links by turns flat and on edge, over a dark gap."""
    k = y % LINK
    dx = abs(x - (w - 1) / 2)
    flat = k < 5
    if flat and 2 < dx < 6 or flat and k in (0, 4) and dx <= 5.5:
        return grey(188 - dx * 6 + (14 if k == 0 else 0))
    if not flat and dx < 1.6 or k in (4, 5, 7) and dx < 1.6:
        return grey(210)
    return grey(38)


def stripe(x, y, w, h, rnd):
    """Slanted light and dark bars."""
    return grey(236 if (x + y) % 16 < 9 else 92)


def rubber(x, y, w, h, rnd):
    return grey(222 + rnd.randint(-10, 10) - (26 if (x + 2) % 8 == 0 else 0))


def rope(x, y, w, h, rnd):
    """Strands of steel wound around each other, darker at the sides."""
    turn = (y + x // 2) % LINK
    return grey((236, 250, 236, 196, 128, 84, 128, 196)[turn] - abs(x - (w - 1) / 2) * 7)


def seat(x, y, w, h, rnd):
    """A padded seat with two seams."""
    edge = min(x, y, w - 1 - x, h - 1 - y)
    seam = x % 10 == 9
    return grey(232 - (40 if edge == 0 else 0) - (46 if seam else 0) + (8 if x % 10 == 1 else 0) + rnd.randint(-4, 4))


def panel(x, y, w, h, rnd):
    """Smooth body work with a joint every block."""
    joint = x % 32 == 31 or y % 32 == 31
    return grey((168 if joint else 236) + (8 if x % 32 == 0 else 0) + rnd.randint(-2, 2))


def grate(x, y, w, h, rnd):
    """A walkway of steel bars."""
    if x % 8 == 0 or y % 16 == 0:
        return grey(172 + rnd.randint(-5, 5))
    return grey((128 if y % 4 < 2 else 74) + rnd.randint(-4, 4))


GRAIN = random.Random("nerocoasters:grain")
# How dark each column of wood is, and how long its streaks are.
STREAKS = [(GRAIN.choice((0, 0, 4, 8, 14, 24)), GRAIN.randint(9, 23), GRAIN.randint(0, 40)) for _ in range(64)]
KNOTS = [(11, 17), (37, 49), (54, 8), (24, 38)]


def grain(across, along, rnd):
    dark, long, start = STREAKS[across % 64]
    return dark * (1 if (along + start) // long % 3 else 0.35) + rnd.randint(-5, 5)


def wood(x, y, w, h, rnd):
    """Sawn wood, its grain running down, with a few knots."""
    value = 238 - grain(x, y, rnd)
    for kx, ky in KNOTS:
        off = ((x - kx) / 1.2) ** 2 + ((y - ky) / 2.4) ** 2
        if off < 1:
            value -= 34
        elif off < 2.2:
            value -= 13
    return grey(value)


def boards(x, y, w, h, rnd):
    """Boards laid across, with a dark gap after each and a nail near both ends."""
    k = y % BOARD
    if k == BOARD - 1:
        return grey(96 + rnd.randint(-6, 6))
    tone = (0, 14, 5, 20, 9, 2, 17, 7)[y // BOARD % 8]
    nail = k == 3 and x % 16 == 2
    return grey(240 - tone - grain(y * 5 + 3, x, rnd) * 0.7 - (70 if nail else 0) - (12 if k == 0 else 0))


def stone(x, y, w, h, rnd):
    """Rough concrete."""
    patch = (x // 5 * 7 + y // 4 * 13) % 5
    return grey(222 - patch * 5 + rnd.randint(-12, 9))


def pulse(x, y, w, h, rnd):
    """An arrow of light on dark, over and over."""
    k = (y + abs(x - (w - 1) / 2) * 0.5) % LINK
    return grey((255, 232, 150, 84, 48, 40, 40, 90)[int(k)])


def glow(x, y, w, h, rnd):
    """Plain light, a little brighter in its middle."""
    return grey(255 - 14 * abs((x % 8) - 3.5) / 3.5)


def plank(x, y, w, h, rnd):
    """Planks along the picture, each with its own shade, its grain and its ends."""
    row = y // 8
    tone = (0, 16, -12, 8, -4, 18, -16, 4)[row]
    end = (x + row * 27) % 32
    if y % 8 == 7:
        return grey(126 + rnd.randint(-6, 6))
    if end == 0:
        return grey(140 + rnd.randint(-6, 6))
    nail = end in (3, 29) and y % 8 == 3
    grain = 9 if (x // 5 * 7 + y * 5 + row * 3) % 6 == 0 else 0
    return grey((150 if nail else 224 + tone - grain) + (10 if y % 8 == 0 else 0) + rnd.randint(-5, 5))


def hull(x, y, w, h, rnd):
    """One painted plate: a dark joint around it, a light edge above (the picture starts at the bottom) and rivets."""
    edge = min(x, y, w - 1 - x, h - 1 - y)
    if edge == 0:
        return grey(142)
    if y == h - 2:
        return grey(255)
    rivet = min(abs(x - 5), abs(x - (w - 6))) <= 1 and min(abs(y - 5), abs(y - (h - 7))) <= 1
    if rivet:
        return grey(150 if y % 2 else 128)
    return grey(222 + 18 * y / h - (12 if edge == 1 else 0) + rnd.randint(-4, 4))


def pad(x, y, w, h, rnd):
    """A cushion: round at its edges, with two seams."""
    edge = min(x, y, w - 1 - x, h - 1 - y)
    if edge == 0:
        return grey(150)
    seam = x in (10, 21) and edge > 3
    return grey((186 if seam else 240) - max(0, 4 - edge) * 13 + (8 if x in (11, 22) else 0) + rnd.randint(-4, 4))


def shine(x, y, w, h, rnd):
    return grey(255)


def lamp(x, y, w, h, rnd):
    """A lit lamp in its ring."""
    far = max(abs(x - 15.5), abs(y - 15.5))
    if far > 14:
        return grey(96)
    return grey(255 - max(0, far - 9) * 11)


def sleek(x, y, w, h, rnd):
    """A smooth moulded shell: one soft fold along it and a fine joint at its ends."""
    if x in (0, w - 1):
        return grey(190)
    return grey(228 + 24 * y / h - (10 if y < h // 3 else 0) + rnd.randint(-1, 1))


def band(x, y, w, h, rnd):
    edge = min(x, w - 1 - x)
    if edge == 0:
        return grey(170)
    if y % 8 in (3, 4) and abs(x - 7.5) < 2:
        return grey(255 if y % 8 == 4 else 165)
    return grey(224 + rnd.randint(-6, 6))


def mirror(x, y, w, h, rnd):
    """A mirror with a cut edge and a gleam across it."""
    edge = min(x, y, w - 1 - x, h - 1 - y)
    if edge < 3:
        return grey((150, 255, 196)[edge])
    gleam = (x + y) % 40
    return grey(206 + 30 * y / h + (28 if 6 < gleam < 14 else 0) + (18 if 18 < gleam < 21 else 0) - (22 if edge == 3 else 0))


def cloth(x, y, w, h, rnd):
    """Stretched canvas: soft folds down the picture and a seam at both sides."""
    fold = math.sin(x / w * math.pi * 6) * 9
    if x in (0, w - 1):
        return grey(176)
    if x in (3, w - 4) and y % 4 < 2:
        return grey(196)
    return grey(236 + fold + rnd.randint(-3, 3))


def star(x, y, w, h, rnd):
    """A bright star with five points on a darker plate."""
    dx, dy = x - (w - 1) / 2, y - (h - 1) / 2
    edge = min(x, y, w - 1 - x, h - 1 - y)
    if edge == 0:
        return grey(120)
    turn = (math.atan2(dx, dy) % (2 * math.pi / 5)) / (2 * math.pi / 5)
    # The outline of a star: straight from a point to the notch beside it.
    side = abs(turn - 0.5) * 2 * math.pi / 5
    far = math.hypot(dx, dy)
    point, notch, half = 13.5, 5.6, math.pi / 5
    away = half - side
    line = point * notch * math.sin(half) / (point * math.sin(away) + notch * math.sin(half - away))
    if far < line:
        return grey(255 if (turn < 0.5) == (far < line * 0.98) else 232)
    return grey(118 + (14 if edge == 1 else 0) + rnd.randint(-3, 3))


def trim(x, y, w, h, rnd):
    """Carved boards: a row of arches with a ball in each, between two bright edges."""
    if y in (0, h - 1):
        return grey(150)
    if y < 4 or y > h - 5:
        return grey(255 if y in (1, h - 4) else 236)
    dx, dy = x % 16 - 7.5, y - 7
    far = math.hypot(dx, dy * 0.62)
    if 5.2 < far < 7.4 and dy > -4:
        return grey(255)
    if math.hypot(dx, y - 12) < 2.6:
        return grey(255)
    if math.hypot(min(x % 16, 16 - x % 16), y - 22) < 2.2:
        return grey(246)
    return grey(142 + rnd.randint(-4, 4))


def draw():
    image = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 255))
    for name, (left, top, w, h) in PARTS.items():
        rnd = random.Random("nerocoasters:" + name)
        paint = globals()[name]
        for y in range(h):
            for x in range(w):
                image.putpixel((left + x, top + y), paint(x, y, w, h, rnd))
    return image


def main():
    image = draw()
    if "--check" in sys.argv[1:]:
        if not os.path.isfile(OUT):
            sys.exit("missing: ride.png; run tools/gen_ride_texture.py")
        with Image.open(OUT) as there:
            if there.convert("RGBA").tobytes() != image.tobytes():
                sys.exit("stale: ride.png; run tools/gen_ride_texture.py")
        print("ride.png is up to date")
        return
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    image.save(OUT, optimize=True)
    print("wrote ride.png")


if __name__ == "__main__":
    main()
