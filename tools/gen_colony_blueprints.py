#!/usr/bin/env python3
"""Generate NeroCoasters' colony building for NeroColonies: the Fairground (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0 or later) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroCoasters ships one chain there, the Fairground, levels I to III, and a building morale file
(``data/nerocoasters/nerocolonies/morale/fairground.json``) that raises the morale target of a colony with a finished
Fairground, more for each level. Both are data only: NeroCoasters never depends on NeroColonies.

What it is: a little fair in the open air, with the ``social`` role (Nerans gather there in the evening) and no trade.
The rides are sculptures of plain blocks, so nobody has to run them:

- Level I: 11 x 11, a carousel under a round roof, an entrance arch and queue fences.
- Level II: 17 x 13, with a drop tower to the west and a striped stall to the east.
- Level III: 23 x 17, with a big wheel behind the carousel, a timber hill to the east and a row of lamps to the west.

What a colony places from NeroCoasters, and why it is safe: supports (pillars when no ride uses them), queue fences and
show lights. None has a block entity, an owner or a task, and none needs a ride. A show light is dark until somebody gives
it a redstone signal; the fair is lit by Neroland Core's crystal and glass. Never placed: anything that builds, runs or
charges for a ride.

The rules checked (``check``): the mod-building purity rule NeroColonies applies (only ``nerocoasters:``,
``nerolandcore:`` and ``nerocolonies:`` blocks plus air, only those namespaces as materials, at least one material, never
``"stage": "founding"``, ``upgrade_to`` only inside ``nerocoasters``); every NeroCoasters block on the safe list, with a
blockstate and an item, and every property one the block has; NeroColonies' default size limits; a full floor; a south
entrance; every floor cell reachable on foot; block light of at least 1 on every roofed standing cell; no floating block;
upgrades never shrink; more fittings and a rising bill per level; the role on every level; display names in ``en_us``;
and the building morale file, one entry per level with a rising ``bonus`` of 1 to 10. ``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the entrance is.
Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands centred on X and flush
with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "nerocoasters", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
MORALE_FILE = os.path.join(DATA, "morale", "fairground.json")
LANG = os.path.join(RES, "assets", "nerocoasters", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "nerocoasters", "blockstates")
ITEMS = os.path.join(RES, "assets", "nerocoasters", "items")

OWN = "nerocoasters"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
SOCIAL = "social"


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


# --------------------------------------------------------------------------- blocks

# Neroland Core's plain full cubes: no block entity, nothing that moves, spreads or ticks.
FLOOR = core("starsteel_block")
PATH = core("ferronickel_block")
TEAL = core("nero_alloy_block")
PALE = core("iridium_block")
GLASS = core("plasma_glass_block")      # a steady block light of 4
LIGHT = core("void_crystal_block")      # a steady block light of 6
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block", "ferronickel_block",
               "iridium_block"}

STEEL = ns("steel_support")
TIMBER = ns("timber_support")
FENCE = ns("queue_fence")
LAMP = ns("show_light")
FIXTURES = {STEEL, TIMBER, FENCE, LAMP}

LIGHTS = {LIGHT: 6, GLASS: 4}

BOOL = ("true", "false")
SIDES = ("north", "east", "south", "west")
COLOURS = ("red", "orange", "yellow", "lime", "light_blue", "magenta", "white", "pink")
# Every NeroCoasters block a colony may place, with the properties it may set and their values.
SAFE = {
    STEEL: {"ride": ("false",), "waterlogged": ("false",)},
    TIMBER: {"ride": ("false",), "waterlogged": ("false",)},
    FENCE: {**{side: BOOL for side in SIDES}, "waterlogged": ("false",)},
    LAMP: {"facing": SIDES + ("up", "down"), "powered": ("false",), "color": COLOURS},
}

# --------------------------------------------------------------------------- the chain

PLOT = (23, 17)
CX = 11                        # the middle column: the arch, the carousel and the wheel
SOUTH = 16
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge.
FOOTPRINTS = {1: (6, 6, 16, 16), 2: (3, 4, 19, 16), 3: (0, 0, 22, 16)}
HEIGHT = {1: 8, 2: 13, 3: 17}

NAMES = {1: "Fairground I", 2: "Fairground II", 3: "Fairground III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
MAX_PER_COLONY = 1
# Morale points a finished level adds to its colony's morale target while it is the colony's best morale building.
MORALE_BONUS = {1: 2, 2: 3, 3: 4}
MAX_MORALE_BONUS = 10         # NeroColonies' MoraleBonusRules.MAX_BONUS


def bid_of(level):
    return "fairground_%d" % level


def post(block=STEEL):
    return "%s[ride=false,waterlogged=false]" % block


def lamp(n, facing):
    return "%s[color=%s,facing=%s,powered=false]" % (LAMP, COLOURS[n % len(COLOURS)], facing)


class B:
    """A voxel grid of one level in its own coordinates. Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.w = self.x1 - self.x0 + 1
        self.d = self.z1 - self.z0 + 1
        self.h = HEIGHT[level]
        self.c = {}

    def set(self, x, y, z, s):
        if not (0 <= x < self.w and 0 <= z < self.d and 0 <= y < self.h):
            raise SystemExit("%s: cell (%d,%d,%d) outside %dx%dx%d"
                             % (bid_of(self.level), x, y, z, self.w, self.h, self.d))
        self.c[(x, y, z)] = s

    def plot(self, px, y, pz, s):
        """Sets a cell given in plot coordinates."""
        self.set(px - self.x0, y, pz - self.z0, s)

    def get(self, x, y, z):
        return self.c.get((x, y, z), AIR)


def lamp_post(b, px, pz):
    b.plot(px, 1, pz, post())
    b.plot(px, 2, pz, post())
    b.plot(px, 3, pz, LIGHT)


def carousel(b, cx, cz):
    """A mast, eight poles with a seat on every second one, and a round striped roof with lamps under its edge."""
    for y in rng(1, 6):
        b.plot(cx, y, cz, PALE)
    b.plot(cx, 2, cz, LIGHT)
    b.plot(cx, 7, cz, LIGHT)
    ring = ((2, 0), (2, 2), (0, 2), (-2, 2), (-2, 0), (-2, -2), (0, -2), (2, -2))
    for i, (dx, dz) in enumerate(ring):
        for y in rng(1, 4):
            b.plot(cx + dx, y, cz + dz, post())
        if i % 2 == 0:
            b.plot(cx + dx, 2, cz + dz, TEAL if i % 4 else PATH)
    for dx in rng(-3, 3):
        for dz in rng(-3, 3):
            far = dx * dx + dz * dz
            if far <= 13:
                stripe = int((math.atan2(dz, dx) / math.pi + 1) * 8 + 0.5) % 2
                b.plot(cx + dx, 5, cz + dz, GLASS if stripe else TEAL)
            if 0 < far <= 4:
                b.plot(cx + dx, 6, cz + dz, PATH)
    for i, (dx, dz) in enumerate(((3, 1), (1, 3), (-1, 3), (-3, 1), (-3, -1), (-1, -3), (1, -3), (3, -1))):
        b.plot(cx + dx, 4, cz + dz, lamp(i, "down"))


def arch(b, cx, z):
    for dx in (-2, 2):
        for y in rng(1, 3):
            b.plot(cx + dx, y, z, post())
        b.plot(cx + dx, 4, z, LIGHT)
    for dx in (-1, 0, 1):
        b.plot(cx + dx, 4, z, TEAL)
        b.plot(cx + dx, 5, z, lamp(dx + 1, "up"))


def drop_tower(b, cx, cz):
    """A tall mast with the seats half way up."""
    for y in rng(1, 11):
        b.plot(cx, y, cz, TEAL if y % 3 else LIGHT)
    b.plot(cx, 12, cz, lamp(0, "up"))
    for n, (dx, dz) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        b.plot(cx + dx, 6, cz + dz, PATH)
        b.plot(cx + dx, 10, cz + dz, lamp(n + 1, ("east", "south", "west", "north")[n]))
    for dx in (-1, 1):
        for dz in (-1, 1):
            b.plot(cx + dx, 6, cz + dz, PALE)
            b.plot(cx + dx, 5, cz + dz, lamp(4 + dx + dz, "down"))


def stall(b, cx, cz):
    """A counter on three sides under a striped roof, open at the back."""
    for dx in (-1, 1):
        for dz in (-1, 1):
            for y in rng(1, 3):
                b.plot(cx + dx, y, cz + dz, post(TIMBER))
    for dx, dz in ((-1, 0), (1, 0), (0, 1)):
        b.plot(cx + dx, 1, cz + dz, TEAL)
    for dx in rng(-1, 1):
        for dz in rng(-1, 1):
            b.plot(cx + dx, 4, cz + dz, PALE if dx else GLASS)
    b.plot(cx, 5, cz, LIGHT)


def wheel(b, cx, cy, z):
    """A wheel seen from the south, on two legs, with a lamp on every piece of its rim."""
    r = 6
    n = 0
    for dx in rng(-r, r):
        for dy in rng(-r, r):
            far = math.sqrt(dx * dx + dy * dy)
            if abs(far - r) < 0.5:
                b.plot(cx + dx, cy + dy, z, PALE)
                b.plot(cx + dx, cy + dy, z + 1, lamp(n, "south"))
                n += 1
            elif far < r and (dx == 0 or dy == 0 or abs(dx) == abs(dy)):
                b.plot(cx + dx, cy + dy, z, GLASS if max(abs(dx), abs(dy)) % 2 else TEAL)
    b.plot(cx, cy, z, LIGHT)
    for side in (z - 1, z + 1):
        for y in rng(1, cy):
            b.plot(cx, y, side, post())
    for dx, dy in ((r, 0), (-r, 0), (0, r), (4, 4), (-4, 4), (4, -4), (-4, -4)):
        b.plot(cx + dx, cy + dy - 1, z + 1, GLASS)


def timber_hill(b, px, z0):
    """A hill of a wooden coaster: trestles under a pale rail."""
    for i, top in enumerate((1, 2, 3, 4, 5, 5, 4, 3, 2, 1)):
        for y in rng(1, top):
            b.plot(px, y, z0 + i, post(TIMBER))
        b.plot(px, top + 1, z0 + i, PALE)


def fair(level):
    """One level of the Fairground, in its own coordinates."""
    b = B(level)
    x0, z0, x1, z1 = FOOTPRINTS[level]
    for x in rng(x0, x1):
        for z in rng(z0, z1):
            path = abs(x - CX) <= 1 or z == SOUTH - 1
            b.plot(x, 0, z, PATH if path else FLOOR)
    carousel(b, CX, 11)
    arch(b, CX, SOUTH)
    for x in rng(x0, x1):
        if abs(x - CX) > 2:
            b.plot(x, 1, SOUTH, FENCE)
    for x, z in ((x0, z0), (x1, z0)):
        lamp_post(b, x, z)
    if level >= 2:
        drop_tower(b, 5, 11)
        stall(b, 17, 11)
    if level >= 3:
        wheel(b, CX, 8, 1)
        timber_hill(b, 21, 3)
        for z in (4, 8, 12):
            lamp_post(b, 1, z)
    connect_fences(b)
    return b


def connect_fences(b):
    """Writes each fence's sides as the block works them out from its neighbours: other fences and full cubes."""
    for (x, y, z), s in list(b.c.items()):
        if block_id(s) != FENCE:
            continue
        props = {"waterlogged": "false"}
        for side, (dx, dz) in STEP.items():
            other = block_id(b.get(x + dx, y, z + dz))
            props[side] = "true" if other == FENCE or other.startswith("nerolandcore:") else "false"
        b.c[(x, y, z)] = FENCE + "[" + ",".join("%s=%s" % (k, props[k]) for k in sorted(props)) + "]"


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one item each. Lights and glass one for
    one; bulk building blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    def tally(cells):
        out = {}
        for s in cells:
            bid = block_id(s)
            if bid == AIR:
                continue
            out[bid] = out.get(bid, 0) + 1
        return out
    counts = tally(states)
    before = tally(lower_states)
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in (LIGHT, GLASS):
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(b.h):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.nerocoasters.%s" % bid_of(level), "category": "civic", "stage": STAGE[level],
           "priority": 70 + level, "max": MAX_PER_COLONY, "level": level}
    if level < 3:
        doc["upgrade_to"] = "nerocoasters:%s" % bid_of(level + 1)
    doc["unlocks"] = []
    doc["roles"] = [SOCIAL]
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": 0}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def morale_text():
    lines = ["{", '  "buildings": [']
    for i, level in enumerate(LEVELS):
        lines.append('    {"building": "nerocoasters:%s", "bonus": %d}%s'
                     % (bid_of(level), MORALE_BONUS[level], "," if i < len(LEVELS) - 1 else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")
STEP = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every block is in the way."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; the fair
    is open)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.get(fx, 1, fz) == AIR and b.get(fx, 0, fz) == FLOOR]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.set(fx, 0, fz, LIGHT)
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != [SOCIAL]:
        problems.append("roles %r, not %s" % (doc.get("roles"), SOCIAL))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown NeroCoasters block or block without an item: %s" % b)
            elif b not in SAFE:
                problems.append("NeroCoasters block %s is not safe for a colony to place" % b)
            else:
                for p, v in props_of(s).items():
                    if p not in SAFE[b]:
                        problems.append("%s has no property %s" % (b, p))
                    elif v not in SAFE[b][p]:
                        problems.append("%s: %s=%s is not a value" % (b, p, v))
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies":
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no NeroCoasters material on the bill")
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d floor cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fittings(doc):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in FIXTURES)


def check_chain(docs):
    """The top level fills the plot, and each level has more fittings and a higher bill than the one below."""
    problems = []
    pw, pd, _ = dims(docs[bid_of(3)])
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if fittings(doc) <= fittings(below):
            problems.append("%s: no more fittings than the level below" % bid_of(level))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    return problems


def check_morale(text):
    problems = []
    doc = json.loads(text)
    entries = doc.get("buildings", [])
    if [e.get("building") for e in entries] != ["nerocoasters:%s" % bid_of(level) for level in LEVELS]:
        problems.append("morale: names %r, not each level once in order" % [e.get("building") for e in entries])
    bonuses = [e.get("bonus") for e in entries]
    if any(not isinstance(v, int) or isinstance(v, bool) or not 1 <= v <= MAX_MORALE_BONUS for v in bonuses):
        problems.append("morale: bonus outside 1 to %d: %r" % (MAX_MORALE_BONUS, bonuses))
    elif any(b2 <= b1 for b1, b2 in zip(bonuses, bonuses[1:])):
        problems.append("morale: bonus does not rise per level: %r" % bonuses)
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-14s %-6s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-14s %-6s %-9s %-8s %5d %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            fittings(d)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, fair(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    morale = morale_text()
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + [(MORALE_FILE, morale)]):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        os.makedirs(os.path.dirname(MORALE_FILE), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + [(MORALE_FILE, morale)]:
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and the building morale file" % len(docs))
    for path in list(texts) + [MORALE_FILE]:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.nerocoasters.%s" % bid_of(level): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s"
                  % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale(morale):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
