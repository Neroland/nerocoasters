#!/usr/bin/env python3
"""
Generate the NEROCOASTERS mod logo (square), in the shared Neroland family style: a deep-space
starfield with two nebula glows and the family faceted hexagonal core-prism with a glowing centre
node + specular sparkle.

NeroCoasters is the roller coaster mod, so the exhibit is a steel coaster in 3D: a lime (#c8f02e) track that
runs in, goes round a vertical loop and climbs away over the family perspective grid, with a train of four cars
in the loop. The family core-prism glows on the front car and in the middle of the loop. The wordmark and tagline are drawn in a built-in 5x7 pixel font (no system font needed, so
the output is identical on every OS). Renders supersampled, then downsamples.

Outputs:
  art/logo/nerocoasters_logo.png       (1024x1024 master)
  art/logo/nerocoasters_logo_400.png   (CurseForge-ready)
  common/src/main/resources/nerocoasters_logo.png  (256x256 in-game mods-list icon)

Usage: python tools/gen_logo.py   (needs Pillow and numpy)
"""
SEED = 83
MOD = 'nerocoasters'
NAME = 'NEROCOASTERS'
TAG = 'HOLD ON TIGHT'
ACCENT = (200, 240, 46)          # family colour #c8f02e (signal lime)
ACCENT_BRIGHT = (228, 255, 140)
BRIGHT = (250, 255, 232)
NEBULA = (70, 92, 26)
STAR_TINT = (236, 255, 205)
TAG_COL = (236, 255, 205)
SPINE = (70, 80, 94)              # the track's tube and ties
SUPPORT = (44, 50, 60)
CAR = (52, 60, 74)                # car shell

import math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "art", "logo")
ICON = os.path.join(ROOT, "common", "src", "main", "resources")

FINAL = 1024
SS = 2
R = FINAL * SS
rng = random.Random(SEED)

NERO_ALLOY = (38, 166, 154)     # family teal
STARSTEEL  = (140, 178, 208)    # family steel-blue
PLASMA     = (96, 212, 232)     # family cyan
FACET_COLS = [STARSTEEL, NERO_ALLOY, ACCENT, STARSTEEL, NERO_ALLOY, ACCENT]

# ---- 5x7 pixel font ------------------------------------------------------------------------------
GLYPHS = {
    'A': ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    'B': ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    'C': ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
    'D': ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    'E': ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    'G': ["01111", "10000", "10000", "10011", "10001", "10001", "01111"],
    'H': ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    'I': ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    'K': ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    'L': ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    'M': ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    'N': ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    'O': ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    'P': ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    'R': ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    'S': ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    'T': ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    'X': ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    'U': ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    'Y': ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    '·': ["00000", "00000", "00000", "00100", "00000", "00000", "00000"],
    ' ': ["00000"] * 7,
}



def text_cells(text, gap=1):
    """(col, row) of every lit pixel, and the text's width in pixel columns."""
    cells, x = [], 0
    for ch in text:
        g = GLYPHS[ch]
        for r, row in enumerate(g):
            for c, bit in enumerate(row):
                if bit == '1':
                    cells.append((x + c, r))
        x += len(g[0]) + gap
    return cells, x - gap


def sprite_cells(rows):
    return [(c, r) for r, row in enumerate(rows) for c, bit in enumerate(row) if bit == '1']


# ---- background ----------------------------------------------------------------------------------
def background():
    top = np.array([6, 11, 17], float)
    bot = np.array([13, 18, 28], float)
    yy = np.linspace(0, 1, R)[:, None, None]
    img = top[None, None, :] * (1 - yy) + bot[None, None, :] * yy
    img = np.repeat(img, R, axis=1)
    Y, X = np.mgrid[0:R, 0:R].astype(float)

    def glow(cx, cy, rad, color, strength):
        d = np.sqrt((X - cx) ** 2 + (Y - cy) ** 2)
        f = np.clip(1 - d / rad, 0, 1) ** 2 * strength
        for c in range(3):
            img[:, :, c] += color[c] * f

    glow(R * 0.22, R * 0.26, R * 0.55, (20, 80, 84), 0.42)   # family teal nebula
    glow(R * 0.80, R * 0.40, R * 0.55, NEBULA, 0.50)         # mod accent nebula
    glow(R * 0.5, R * 0.36, R * 0.40, (62, 84, 24), 0.30)    # glow behind the exhibit

    d = np.sqrt((X - R / 2) ** 2 + (Y - R / 2) ** 2) / (R * 0.72)
    vig = np.clip(1 - (d ** 2) * 0.85, 0.25, 1)
    img *= vig[:, :, None]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def add_stars(base):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for _ in range(380):
        x, y = rng.randint(0, R), rng.randint(0, int(R * 0.66))
        s = rng.choice([1, 1, 1, 2, 2, 3]) * SS
        b = rng.randint(120, 255)
        tint = rng.choice([(b, b, b), (b, 255, 255), STAR_TINT, (200, 200, 255)])
        d.rectangle([x, y, x + s, y + s], fill=tint + (rng.randint(120, 255),))  # square: pixel stars
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(2 * SS)))
    base.alpha_composite(layer)
    return base


def soft(draw_fn, blur):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    return layer.filter(ImageFilter.GaussianBlur(blur))


def neon(base, draw_fn, blur=10):
    """A shape drawn three times: wide glow, tight glow, crisp core."""
    base.alpha_composite(soft(draw_fn, blur * SS))
    base.alpha_composite(soft(draw_fn, max(1, blur * SS // 4)))
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    base.alpha_composite(layer)


def grid_floor(base, horizon):
    """A retro perspective grid from the horizon to the bottom edge, fading out with distance."""
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    vx = R / 2
    for i in range(-14, 15):
        x_bottom = vx + i * R * 0.11
        d.line([(vx + i * R * 0.012, horizon), (x_bottom, R)], fill=ACCENT + (120,), width=SS * 2)
    for k in range(1, 14):
        t = (k / 13) ** 2.1
        y = horizon + (R - horizon) * t
        d.line([(0, y), (R, y)], fill=ACCENT + (int(40 + 110 * t),), width=SS * 2)
    # fade toward the horizon
    mask = np.zeros((R, R), np.uint8)
    ys = np.arange(R)
    fade = np.clip((ys - horizon) / (R - horizon), 0, 1) ** 0.8
    mask[:] = (fade * 255).astype(np.uint8)[:, None]
    a = np.array(layer.split()[3]).astype(float) * (mask / 255.0)
    layer.putalpha(Image.fromarray(a.astype(np.uint8)))
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(4 * SS)))
    base.alpha_composite(layer)
    # horizon glow line
    neon(base, lambda dr: dr.line([(0, horizon), (R, horizon)], fill=ACCENT_BRIGHT + (200,), width=SS * 2), 12)


# ---- the family core-prism ----------------------------------------------------------------------
def draw_core_prism(base, cx, cy, rad):
    base.alpha_composite(soft(
        lambda dr: dr.ellipse([cx - rad * 1.3, cy - rad * 1.3, cx + rad * 1.3, cy + rad * 1.3],
                              fill=ACCENT + (110,)), 20 * SS))
    hexpts = [(cx + math.cos(math.radians(60 * i - 90)) * rad,
               cy + math.sin(math.radians(60 * i - 90)) * rad) for i in range(6)]
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i in range(6):
        shade = 0.58 + 0.42 * (i / 5.0)
        col = tuple(int(c * shade) for c in FACET_COLS[i])
        d.polygon([(cx, cy), hexpts[i], hexpts[(i + 1) % 6]], fill=col + (255,))
    ir = rad * 0.36
    d.ellipse([cx - ir, cy - ir, cx + ir, cy + ir], fill=ACCENT_BRIGHT + (255,))
    d.ellipse([cx - ir * 0.5, cy - ir * 0.5, cx + ir * 0.5, cy + ir * 0.5], fill=BRIGHT + (255,))
    for i in range(6):
        d.line([hexpts[i], hexpts[(i + 1) % 6]], fill=(230, 240, 250, 235), width=max(1, SS * 2))
        d.line([(cx, cy), hexpts[i]], fill=(220, 230, 240, 150), width=max(1, SS))
    base.alpha_composite(layer)
    sx, sy = cx - rad * 0.16, cy - rad * 0.46
    base.alpha_composite(soft(lambda dr: dr.ellipse([sx - 7 * SS, sy - 7 * SS, sx + 7 * SS, sy + 7 * SS],
                                                    fill=(255, 255, 255, 255)), 4 * SS))
    dd = ImageDraw.Draw(base)
    L = 13 * SS
    dd.line([sx - L, sy, sx + L, sy], fill=(255, 255, 255, 230), width=SS * 2)
    dd.line([sx, sy - L, sx, sy + L], fill=(255, 255, 255, 230), width=SS * 2)


def pixels(d, cells, ox, oy, px, fill, inset=0.12):
    g = px * inset
    for c, r in cells:
        x, y = ox + c * px, oy + r * px
        d.rectangle([x + g, y + g, x + px - g, y + px - g], fill=fill)


# ---- the exhibit ---------------------------------------------------------------------------------
# World units: x along the ride, y up, z towards the viewer. One unit = U pixels at the camera's focus.
U = R * 0.030
CAM_YAW, CAM_PITCH, CAM_DIST = math.radians(27), math.radians(11), 62.0
CAM_CX, CAM_CY = R * 0.5, R * 0.34
FOCUS = np.array([0.0, 6.2, 0.0])
LOOP_H = 8.6                      # the loop's radius at the bottom; the top is tighter, like a real loop
SAMPLES = 420
GAUGE = 0.85
CAR_LEN, CAR_GAP, CARS = 2.5, 0.35, 4


def build_track():
    """The ride's centre line as evenly spaced points with a tangent and an up vector each."""
    pts = []
    for i in range(120):                                  # a dip into the loop
        x = -26 + 26 * i / 120
        pts.append((x, 5.2 * max(0.0, -x / 26 - 0.35) ** 1.6, -1.6))
    x = y = heading = 0.0
    steps = 900
    for i in range(steps):                                # the loop: curvature grows towards the top
        u = i / steps
        pts.append((x, y, -1.6 + 3.2 * u))
        k = (1 / LOOP_H) * (1 + 0.95 * math.sin(math.pi * u) ** 2)
        ds = 0.06
        heading += k * ds
        if heading > 2 * math.pi:
            break
        x += math.cos(heading) * ds
        y += math.sin(heading) * ds
    lx, ly = x, y
    zend = pts[-1][2]
    for i in range(1, 121):                               # and away up a hill
        s = 26 * i / 120
        pts.append((lx + s, ly + 7.0 * (0.5 - 0.5 * math.cos(math.pi * min(1.0, max(0.0, s - 4) / 20))), zend))
    p = np.array(pts)
    p[:, 0] -= lx / 2
    d = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    s = np.linspace(0, d[-1], SAMPLES)
    p = np.stack([np.interp(s, d, p[:, i]) for i in range(3)], axis=1)
    tan = np.gradient(p, axis=0)
    tan /= np.linalg.norm(tan, axis=1)[:, None]
    up = np.stack([-tan[:, 1], tan[:, 0], np.zeros(len(tan))], axis=1)
    up /= np.linalg.norm(up, axis=1)[:, None]
    return s, p, tan, up


S, P, T, N = build_track()
B = np.cross(T, N)                # to the rider's right


def at(s):
    """Position, tangent, up and side at distance s along the ride."""
    out = [np.array([np.interp(s, S, a[:, i]) for i in range(3)]) for a in (P, T, N, B)]
    return [out[0]] + [v / np.linalg.norm(v) for v in out[1:]]


def cam(p):
    """World point to (screen x, screen y, depth); a larger depth is further away."""
    x, y, z = np.asarray(p, float) - FOCUS
    x, z = x * math.cos(CAM_YAW) + z * math.sin(CAM_YAW), -x * math.sin(CAM_YAW) + z * math.cos(CAM_YAW)
    y, z = y * math.cos(CAM_PITCH) - z * math.sin(CAM_PITCH), y * math.sin(CAM_PITCH) + z * math.cos(CAM_PITCH)
    f = CAM_DIST / (CAM_DIST - z)
    return CAM_CX + x * U * f, CAM_CY - y * U * f, -z


def shade(col, f):
    return tuple(max(0, min(255, int(c * f))) for c in col)


def line(prims, a, b, col, width, lift=0.0):
    (ax, ay, az), (bx, by, bz) = cam(a), cam(b)
    prims.append(((az + bz) / 2 - lift, 'line', [(ax, ay), (bx, by)], col, width))


def track_prims():
    prims = []
    for i in range(0, SAMPLES - 1):
        a, b = P[i], P[i + 1]
        fade = min(1.0, S[i] / 7.0, (S[-1] - S[i]) / 7.0)
        alpha = (int(255 * max(0.0, fade)),)
        line(prims, a - N[i] * 0.75, b - N[i + 1] * 0.75, SPINE + alpha, U * 0.62)
        line(prims, a - N[i] * 0.62 + B[i] * 0.1, b - N[i + 1] * 0.62 + B[i + 1] * 0.1, shade(SPINE, 1.7) + alpha,
             U * 0.13, 0.05)
        for side in (-1, 1):
            o, q = a + B[i] * GAUGE * side, b + B[i + 1] * GAUGE * side
            line(prims, o, q, shade(ACCENT, 0.62) + alpha, U * 0.34, 0.1)
            line(prims, o + N[i] * 0.06, q + N[i + 1] * 0.06, ACCENT_BRIGHT + alpha, U * 0.14, 0.15)
        if i % 5 == 0:
            for side in (-1, 1):
                line(prims, a - N[i] * 0.75, a + B[i] * GAUGE * side, shade(SPINE, 1.3) + alpha, U * 0.22, 0.03)
    return prims


def support_prims():
    """Columns from the ground to the track, and the frame that holds the loop."""
    prims = []
    ground = -2.2
    for s in (7.5, 15.0, 22.5, S[-1] - 19.5, S[-1] - 13.0, S[-1] - 6.5):
        p, _, n, _ = at(s)
        top = p - n * 0.95
        for dz in (-1.5, 1.5):
            line(prims, top, (top[0], ground, top[2] + dz), SUPPORT + (255,), U * 0.34, -0.3)
    return prims


def box(prims, c, t, n, b, half, col, edge, lift):
    """A car body: a box with its nose and tail cut back a little, far faces first."""
    hx, hy, hz = half
    v = {}
    for i in (-1, 1):
        for j in (-1, 1):
            for k in (-1, 1):
                inset = 0.78 if j > 0 else 1.0
                v[i, j, k] = c + t * hx * i * inset + n * hy * j + b * hz * k * (0.86 if j > 0 else 1.0)
    faces = [((1, 0, 0), 0.78), ((-1, 0, 0), 0.55), ((0, 1, 0), 1.25), ((0, -1, 0), 0.4), ((0, 0, 1), 0.92),
             ((0, 0, -1), 0.92)]
    drawn = []
    for (i, j, k), f in faces:
        if i:
            q = [v[i, -1, -1], v[i, -1, 1], v[i, 1, 1], v[i, 1, -1]]
        elif j:
            q = [v[-1, j, -1], v[1, j, -1], v[1, j, 1], v[-1, j, 1]]
        else:
            q = [v[-1, -1, k], v[1, -1, k], v[1, 1, k], v[-1, 1, k]]
        scr = [cam(p) for p in q]
        drawn.append((sum(p[2] for p in scr) / 4, [(p[0], p[1]) for p in scr], shade(col, f)))
    drawn.sort(key=lambda x: -x[0])
    depth = cam(c)[2] - lift
    for n_, (_, poly, c_) in enumerate(drawn):
        prims.append((depth - n_ * 0.001, 'poly', poly, c_ + (255,), edge))


def train_prims(front):
    """Four cars, the first at distance `front` along the ride."""
    prims = []
    for k in range(CARS):
        s = front - k * (CAR_LEN + CAR_GAP)
        if s < 1.5 or s > S[-1] - 1.5:
            continue
        p, t, n, b = at(s)
        box(prims, p + n * 0.95, t, n, b, (CAR_LEN / 2, 0.62, 1.0), ACCENT if k == 0 else CAR,
            ACCENT_BRIGHT + (255,), 1.6)
        for row in (-0.55, 0.55):
            box(prims, p + n * 1.85 + t * row, t, n, b, (0.2, 0.55, 0.72), shade(CAR, 1.6), (20, 26, 32, 255), 1.75)
    return prims


def draw(base, prims):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for prim in sorted(prims, key=lambda x: -x[0]):
        _, kind, pts, col, extra = prim
        if kind == 'line':
            w = max(1, int(extra))
            d.line(pts, fill=col, width=w)
            r = w / 2
            for x, y in pts:
                d.ellipse([x - r, y - r, x + r, y + r], fill=col)
        else:
            d.polygon(pts, fill=col)
            d.line(pts + [pts[0]], fill=extra, width=max(1, SS))
    base.alpha_composite(layer)


STILL_AT = 0.55                  # where the front car is in the still, as a share of the ride


def exhibit(base, train=True):
    """The glow behind the ride and the core-prism in the loop; draw_ride adds the ride itself."""
    cx = R / 2
    base.alpha_composite(soft(lambda dr: dr.ellipse([cx - R * 0.30, R * 0.08, cx + R * 0.30, R * 0.62],
                                                     fill=NEBULA + (140,)), 50 * SS))
    rails = [cam(p)[:2] for p in P[30:-30]]
    base.alpha_composite(soft(lambda dr: dr.line(rails, fill=ACCENT + (120,), width=int(U * 1.6)), 14 * SS))
    x, y, _ = cam((0.9, 8.4, 0))
    draw_core_prism(base, x, y, int(R * 0.055))
    if train:
        draw_ride(base, STILL_AT)


def draw_ride(base, share):
    draw(base, support_prims() + track_prims() + train_prims(share * S[-1]))


# ---- pixel wordmark -----------------------------------------------------------------------------
def pixel_text(base, text, cy, max_w, px_max, face_top, face_bot, glow, extrude=0.0, gap=1):
    cells, cols = text_cells(text, gap)
    px = min(px_max, max_w / cols)
    w = cols * px
    ox, oy = (R - w) / 2, cy - 7 * px / 2
    # glow
    gl = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    pixels(ImageDraw.Draw(gl), cells, ox, oy, px, glow + (255,), inset=0.0)
    base.alpha_composite(gl.filter(ImageFilter.GaussianBlur(px * 1.1)))
    # extrusion (retro 3-D drop)
    if extrude > 0:
        ex = Image.new("RGBA", (R, R), (0, 0, 0, 0))
        ed = ImageDraw.Draw(ex)
        steps = int(px * extrude)
        for k in range(steps, 0, -SS):
            shade = 0.25 + 0.35 * (1 - k / steps)
            pixels(ed, cells, ox + k * 0.55, oy + k, px, tuple(int(c * shade) for c in ACCENT) + (255,), 0.0)
        base.alpha_composite(ex)
    # face: vertical gradient, each pixel a bevelled block
    face = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    fd = ImageDraw.Draw(face)
    for c, r in cells:
        t = r / 6.0
        col = tuple(int(face_top[i] * (1 - t) + face_bot[i] * t) for i in range(3))
        x, y = ox + c * px, oy + r * px
        g = px * 0.06
        fd.rectangle([x + g, y + g, x + px - g, y + px - g], fill=col + (255,))
        hi = tuple(min(255, int(v + (255 - v) * 0.55)) for v in col)
        fd.rectangle([x + g, y + g, x + px - g, y + g + px * 0.18], fill=hi + (255,))
        lo = tuple(int(v * 0.72) for v in col)
        fd.rectangle([x + g, y + px - g - px * 0.14, x + px - g, y + px - g], fill=lo + (255,))
    base.alpha_composite(face)
    return oy + 7 * px


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ICON, exist_ok=True)
    img = render_base()

    final = img.convert("RGB").resize((FINAL, FINAL), Image.LANCZOS)
    p1 = os.path.join(OUT, MOD + "_logo.png")
    p2 = os.path.join(OUT, MOD + "_logo_400.png")
    p3 = os.path.join(ICON, MOD + "_logo.png")
    final.save(p1)
    final.resize((400, 400), Image.LANCZOS).save(p2)
    final.resize((256, 256), Image.LANCZOS).save(p3)
    for p in (p1, p2, p3):
        print("wrote", os.path.relpath(p, ROOT))




def render_base(train=True):
    """The whole logo at render size, or without the ride (the animation draws it frame by frame)."""
    img = background()
    img = add_stars(img)
    grid_floor(img, R * 0.60)
    exhibit(img, train=train)
    # dark band behind the wordmark so it reads over the grid
    img.alpha_composite(soft(lambda dr: dr.rectangle([0, R * 0.665, R, R * 0.935], fill=(6, 8, 14, 205)), 30 * SS))
    pixel_text(img, NAME, R * 0.755, R * 0.90, R * 0.016, BRIGHT, ACCENT, ACCENT, extrude=0.55)
    pixel_text(img, TAG, R * 0.885, R * 0.62, R * 0.0072, TAG_COL, TAG_COL, ACCENT)
    return img


FRAMES = 40


def generate_gif(source=None, output=None):
    """The animated logo: the train runs in, goes round the loop and climbs away, on a loop.

    With a source PNG (used by the tests), a small lime car crosses that image instead."""
    output = output or os.path.join(OUT, "nerocoasters_logo.gif")
    frames = []
    if source is None:
        base = render_base(train=False)
        length = CARS * (CAR_LEN + CAR_GAP)
        for index in range(FRAMES):
            frame = base.copy()
            draw_ride(frame, (index / FRAMES) * (1 + length / S[-1]))
            frames.append(frame.convert("RGB").resize((400, 400), Image.LANCZOS))
    else:
        with Image.open(source) as image:
            logo = image.convert("RGB")
        logo.thumbnail((400, 400), Image.Resampling.LANCZOS)
        w, h = logo.size
        for index in range(FRAMES):
            image = logo.convert("RGBA")
            d = ImageDraw.Draw(image)
            x, y, sz = w * index / FRAMES, h * 0.5, max(1, w // 40)
            d.rectangle([x - sz * 2, y - sz, x + sz * 2, y + sz], fill=ACCENT + (255,))
            frames.append(image.convert("RGB"))
    frames[0].save(output, save_all=True, append_images=frames[1:], duration=70, loop=0, optimize=True)
    return output


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description="Generate the logo or animate its existing master PNG.")
    parser.add_argument("--gif", action="store_true", help="generate the animated logo")
    args = parser.parse_args()
    if args.gif:
        print("wrote", os.path.relpath(generate_gif(), ROOT))
    else:
        main()
