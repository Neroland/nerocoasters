#!/usr/bin/env python3
"""Draw the block models and item sprites, for the wiki and for looking at while painting.

Needs Pillow and numpy. Reads the models from ``tools/content.py`` and the textures ``gen_textures.py`` wrote.

Usage, from the repo root:
    python3 tools/preview_models.py                    # write wiki/images/<name>.png, first-ride-<name>.png for the older ones
    python3 tools/preview_models.py --sheet sheet.png  # also one sheet with everything, from front and back

A model is drawn the way the game draws a block in a slot: from above at 30 degrees, front (north) to the right.
"""

import argparse
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

import content  # noqa: E402

TEXTURES = REPO / "common" / "src" / "main" / "resources" / "assets" / "nerocoasters" / "textures"
IMAGES = REPO / "wiki" / "images"

SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.6, "east": 0.6}

# For each face: which corner holds the texture's top left, and where u and v run from there.
# (corner picks from/to for x, y, z; u and v are axis index and sign.)
FACES = {
    "up": ((0, 1, 0), (0, 1), (2, 1)),
    "down": ((0, 0, 1), (0, 1), (2, -1)),
    "north": ((1, 1, 0), (0, -1), (1, -1)),
    "south": ((0, 1, 1), (0, 1), (1, -1)),
    "west": ((0, 1, 0), (2, 1), (1, -1)),
    "east": ((1, 1, 1), (2, -1), (1, -1)),
}


def auto_uv(name, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {
        "up": (x1, z1, x2, z2), "down": (x1, 16 - z2, x2, 16 - z1),
        "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1), "south": (x1, 16 - y2, x2, 16 - y1),
        "west": (z1, 16 - y2, z2, 16 - y1), "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1),
    }[name]


def turned(point, rotation):
    """The point after the element's rotation, about x, y or z."""
    if not rotation:
        return point
    angle = math.radians(rotation["angle"])
    a, b = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[rotation["axis"]]
    out, origin = list(point), rotation["origin"]
    u, v = point[a] - origin[a], point[b] - origin[b]
    out[a] = origin[a] + u * math.cos(angle) - v * math.sin(angle)
    out[b] = origin[b] + u * math.sin(angle) + v * math.cos(angle)
    return tuple(out)


def camera(yaw):
    """Screen right, screen up and the way towards the eye, for a view from above at 30 degrees."""
    a, p = math.radians(yaw), math.radians(30)
    eye = np.array([math.sin(a) * math.cos(p), math.sin(p), -math.cos(a) * math.cos(p)])
    right = np.cross([0.0, 1.0, 0.0], eye)
    right /= np.linalg.norm(right)
    up = np.cross(eye, right)
    return -right, up, eye


def render(model, yaw=45, size=256, unit=11.0):
    """One model as an RGBA image. ``yaw`` 45 looks at the north and east faces."""
    right, up, eye = camera(yaw)
    big = size * 2
    scale = unit * 2
    colour = np.zeros((big, big, 4), dtype=np.float32)
    depth = np.full((big, big), -1e9, dtype=np.float32)
    textures = {}
    for key, ref in model["textures"].items():
        img = Image.open(TEXTURES / (ref.split(":", 1)[1] + ".png")).convert("RGBA")
        textures[key] = np.asarray(img, dtype=np.float32)

    def screen(point):
        v = np.array(point, dtype=float) - 8.0
        return np.array([big / 2 + v.dot(right) * scale, big / 2 - v.dot(up) * scale, v.dot(eye)])

    for element in model.get("elements", []):
        f, t = element["from"], element["to"]
        rotation = element.get("rotation")
        for name, face in element["faces"].items():
            pick, (ua, us), (va, vs) = FACES[name]
            corner = [t[i] if pick[i] else f[i] for i in range(3)]
            along_u = list(corner)
            along_u[ua] += us * (t[ua] - f[ua])
            along_v = list(corner)
            along_v[va] += vs * (t[va] - f[va])
            p0, pu, pv = (screen(turned(p, rotation)) for p in (corner, along_u, along_v))
            a, b = pu - p0, pv - p0
            det = a[0] * b[1] - a[1] * b[0]
            if abs(det) < 1e-6 or det > 0:        # edge on, or facing away
                continue
            xs = [p0[0], pu[0], pv[0], pu[0] + pv[0] - p0[0]]
            ys = [p0[1], pu[1], pv[1], pu[1] + pv[1] - p0[1]]
            x1, x2 = max(0, int(min(xs))), min(big - 1, int(max(xs)) + 1)
            y1, y2 = max(0, int(min(ys))), min(big - 1, int(max(ys)) + 1)
            gx, gy = np.meshgrid(np.arange(x1, x2 + 1) + 0.5, np.arange(y1, y2 + 1) + 0.5)
            dx, dy = gx - p0[0], gy - p0[1]
            s = (dx * b[1] - dy * b[0]) / det
            v = (a[0] * dy - a[1] * dx) / det
            inside = (s >= 0) & (s < 1) & (v >= 0) & (v < 1)
            z = p0[2] + s * a[2] + v * b[2]
            u1, v1, u2, v2 = face.get("uv") or auto_uv(name, f, t)
            tex = textures[face["texture"][1:]]
            tx = np.clip((u1 + s * (u2 - u1)).astype(int), 0, 15)
            ty = np.clip((v1 + v * (v2 - v1)).astype(int), 0, 15)
            texel = tex[ty, tx]
            window = (slice(y1, y2 + 1), slice(x1, x2 + 1))
            show = inside & (z > depth[window]) & (texel[..., 3] > 0)
            shade = SHADE[name] if element.get("shade", True) else 1.0
            lit = texel.copy()
            lit[..., :3] *= shade
            colour[window][show] = lit[show]
            depth[window][show] = z[show]
    img = Image.fromarray(colour.clip(0, 255).astype(np.uint8), "RGBA")
    return img.resize((size, size), Image.LANCZOS)


def sprite(name, size=128):
    return Image.open(TEXTURES / "item" / (name + ".png")).convert("RGBA").resize((size, size), Image.NEAREST)


def placeable():
    return [name for name in content.BLOCK_MODELS if "elements" in content.BLOCK_MODELS[name]]


def whole(name):
    """A model as the game sees it: one that only swaps its parent's textures gets the parent's elements."""
    own = content.BLOCK_MODELS[name]
    if "elements" in own:
        return own
    parent = content.BLOCK_MODELS[own["parent"].rsplit("/", 1)[1]]
    return {**parent, "textures": {**parent["textures"], **own["textures"]}}


def sheet(path, only=()):
    """Every model from front and back, twelve to a row, then the item sprites, the slot views and the flat textures."""
    names = [name for name in placeable() + ["show_light_red_on"] if not only or any(name.startswith(o) for o in only)]
    cell, per_row = 256, 12
    flats = [flat for flat in sorted(TEXTURES.glob("block/*.png")) if "_lens_" not in flat.name]
    width = cell * per_row
    across = width // 240
    rows = -(-len(content.ITEMS) // across)
    models = cell * 2 * -(-len(names) // per_row)
    slots = models + 16 + rows * 240
    out = Image.new("RGBA", (width, slots + 116 + 72 * -(-len(flats) // 42)), (92, 100, 112, 255))
    for i, name in enumerate(names):
        for row, yaw in enumerate((45, 225)):
            img = render(whole(name), yaw, cell)
            out.alpha_composite(img, (i % per_row * cell, (i // per_row * 2 + row) * cell))
    for i, name in enumerate(content.ITEMS):
        tile = Image.new("RGBA", (224, 224), (198, 198, 198, 255) if i % 2 else (56, 60, 68, 255))
        tile.alpha_composite(sprite(name, 192), (16, 16))
        out.alpha_composite(tile, (16 + i % across * 240, models + 16 + i // across * 240))
        small = Image.new("RGBA", (40, 40), (139, 139, 139, 255))
        small.alpha_composite(sprite(name, 32), (4, 4))
        out.alpha_composite(small, (16 + i * 48, slots))
    for i, name in enumerate(names):                # the slot view, at the size the game draws it
        small = Image.new("RGBA", (40, 40), (139, 139, 139, 255))
        small.alpha_composite(render(whole(name), 45, 256, 9.5).resize((32, 32), Image.LANCZOS), (4, 4))
        out.alpha_composite(small, (16 + i * 48, slots + 56))
    for i, flat in enumerate(flats):
        img = Image.open(flat).convert("RGBA").resize((64, 64), Image.NEAREST)
        back = Image.new("RGBA", (64, 64), (150, 60, 150, 255))
        back.alpha_composite(img)
        out.alpha_composite(back, (8 + (i % 42) * 72, slots + 116 + (i // 42) * 72))
    out.save(path)


# The pictures the first ride's pages were written with; everything later goes by its plain name.
FIRST_RIDE = ("track_node", "track_node_linked", "control_desk", "control_desk_powered", "power_inlet", "power_inlet_lit",
              "ride_generator", "ride_generator_lit", "track_wrench", "steel_track", "steel_car")


# Pieces of a block that say nothing by themselves; the whole block's picture is its item's.
PIECES = ("queue_fence_post", "queue_fence_side")


def picture(name):
    name = name.replace("_inventory", "")
    return IMAGES / ("%s%s.png" % ("first-ride-" if name in FIRST_RIDE else "", name.replace("_", "-")))


def wiki_images():
    IMAGES.mkdir(parents=True, exist_ok=True)
    written = []
    for name in (n for n in placeable() if n not in PIECES):
        img = render(content.BLOCK_MODELS[name], 45, 256, 13.0 if name.startswith("track_node") else 9.5)
        target = picture(name)
        img.save(target)
        written.append(target)
    for name in content.ITEMS:
        target = picture(name)
        sprite(name).save(target)
        written.append(target)
    return written


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--sheet", help="also write one sheet with every model and sprite to this file")
    parser.add_argument("--only", nargs="*", default=(), help="put only models whose names start like this on the sheet")
    args = parser.parse_args()
    for path in wiki_images():
        print(path.relative_to(REPO).as_posix())
    if args.sheet:
        sheet(Path(args.sheet), args.only)
        print(args.sheet)
    return 0


if __name__ == "__main__":
    sys.exit(main())
