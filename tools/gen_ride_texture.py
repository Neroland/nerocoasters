#!/usr/bin/env python3
"""
Draws textures/entity/ride.png, the one picture every ride is drawn with: 256x256, 32 pixels to a block. The parts are
the ones of client/mesh/Skin.java. They are close to white, because the mesh gives them their colour.

Usage: python tools/gen_ride_texture.py [--check]   (needs Pillow)
"""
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
    "seat": (0, 64, 32, 32),
    "panel": (64, 64, 64, 64),
    "grate": (128, 64, 64, 64),
}
LINK = 8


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
