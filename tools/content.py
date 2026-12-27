"""The first ride's content, as data: ids, element models, recipes and tags.

Shared by ``gen_resources.py`` (writes the JSON), ``gen_textures.py`` (paints the PNGs the models name) and
``preview_models.py`` (draws them). Standard library only. Models are written with their front to the north; the
blockstates turn them.

A face is given as a texture name (the game's automatic UV, one texel for each model unit) or as
``(texture, [u1, v1, u2, v2])``.
"""

NS = "nerocoasters"

# Every block id, with its item: None for a block without one. Java registers the same ids.
BLOCKS = {
    "track_node": "track_node",
    "track_piece": None,
    "power_inlet": "power_inlet",
    "ride_generator": "ride_generator",
    "control_desk": "control_desk",
}
# Items that are not a block's item.
ITEMS = ["track_wrench", "steel_track", "steel_car"]
# The creative tab's order.
ITEM_ORDER = ["track_wrench", "track_node", "steel_track", "steel_car", "power_inlet", "ride_generator", "control_desk"]

SIDES = ("north", "south", "west", "east")
ALL = SIDES + ("up", "down")


def box(frm, to, faces, rotation=None, shade=True):
    """One element. ``faces`` maps a face name (or a tuple of names) to a texture or (texture, uv)."""
    out = {"from": list(frm), "to": list(to)}
    if rotation:
        out["rotation"] = {"angle": rotation[0], "axis": "x", "origin": list(rotation[1])}
    if not shade:
        out["shade"] = False
    out["faces"] = {}
    for names, spec in faces.items():
        for name in (names if isinstance(names, tuple) else (names,)):
            texture, uv = spec if isinstance(spec, tuple) else (spec, None)
            face = {"texture": "#" + texture}
            if uv:
                face["uv"] = list(uv)
            if name == "down" and frm[1] == 0:
                face["cullface"] = "down"
            out["faces"][name] = face
    out["faces"] = {name: out["faces"][name] for name in ("down", "up", "north", "south", "west", "east")
                    if name in out["faces"]}
    return out


def model(textures, elements, particle):
    names = {"particle": "%s:block/%s" % (NS, particle)}
    names.update({key: "%s:block/%s" % (NS, value) for key, value in textures.items()})
    return {"parent": "minecraft:block/block", "textures": names, "elements": elements}


# ---- Track Node ---------------------------------------------------------------------------------------------------

def node(core, cap, texture):
    """A cube with a socket plate on each face. ``core`` and ``cap`` are how far each reaches from the middle."""
    a, b = 8 - core, 8 + core
    c, d = 8 - cap, 8 + cap
    lo, hi = a - 1, b + 1
    skin = {ALL: "skin"}
    return model({"skin": texture}, [
        box((a, a, a), (b, b, b), skin),
        box((c, c, lo), (d, d, a), {("north", "up", "down", "west", "east"): "skin"}),
        box((c, c, b), (d, d, hi), {("south", "up", "down", "west", "east"): "skin"}),
        box((lo, c, c), (a, d, d), {("west", "up", "down", "north", "south"): "skin"}),
        box((b, c, c), (hi, d, d), {("east", "up", "down", "north", "south"): "skin"}),
        box((c, lo, c), (d, a, d), {("down",) + SIDES: "skin"}),
        box((c, b, c), (d, hi, d), {("up",) + SIDES: "skin"}),
    ], texture)


# ---- Control Desk -------------------------------------------------------------------------------------------------

DECK = (-22.5, (8, 8, 1))
SCREEN = (-45, (8, 11.5, 7))


def control_desk(powered):
    screen = "control_desk_screen_on" if powered else "control_desk_screen"
    parts = "control_desk_parts_on" if powered else "control_desk_parts"
    trim_long = ("trim", [1, 0, 15, 1.5])
    return model({"side": "control_desk_side", "top": "control_desk_top", "deck": "control_desk_deck",
                  "screen": screen, "trim": "control_desk_trim", "parts": parts}, [
        # the foot and the body
        box((1, 0, 3), (15, 2, 15), {SIDES: "side", "up": "top", "down": "top"}),
        box((2, 2, 5), (14, 10, 14), {SIDES: "side"}),
        box((2, 10, 8), (14, 13, 14), {("south", "west", "east"): "side"}),
        box((2, 13, 10), (14, 15, 14), {("south", "west", "east"): "side", "up": "top"}),
        # the sloped deck with its keys and the stop button
        box((1, 8, 1), (15, 9.5, 8), {"up": ("deck", [1, 1, 15, 8]), "down": "top", ("north", "south"): trim_long,
                                      ("west", "east"): ("trim", [1, 0, 8, 1.5])}, DECK),
        box((3, 9.5, 3), (5, 10, 5), {"up": ("parts", [8, 0, 10, 2]), SIDES: ("parts", [8, 2, 10, 2.5])}, DECK,
            shade=not powered),
        box((6, 9.5, 3), (8, 10, 5), {"up": ("parts", [10, 0, 12, 2]), SIDES: ("parts", [10, 2, 12, 2.5])}, DECK),
        box((10.5, 9.5, 2.5), (13.5, 10.25, 5.5), {SIDES: ("parts", [4, 1, 7, 1.75]), "up": ("parts", [4, 2, 7, 5])},
            DECK),
        box((10, 10.25, 2), (14, 11.25, 6), {"up": ("parts", [0, 0, 4, 4]), "down": ("parts", [4, 2, 8, 6]),
                                             SIDES: ("parts", [0, 4, 4, 5])}, DECK),
        # the screen
        box((2, 11.5, 7), (14, 12.5, 12), {"up": ("screen", [2, 0, 14, 5]), "down": "top",
                                           ("north", "south"): ("trim", [2, 0, 14, 1]),
                                           ("west", "east"): ("trim", [1, 0, 6, 1])}, SCREEN, shade=not powered),
    ], "control_desk_side")


# ---- Power Inlet --------------------------------------------------------------------------------------------------

def power_inlet(lit):
    front = "power_inlet_front_lit" if lit else "power_inlet_front"
    lens = "power_inlet_lens_lit" if lit else "power_inlet_lens"
    port_end = ("port", [0, 0, 6, 6])
    port_side = ("port", [6, 0, 8, 6])
    port_top = ("port", [0, 6, 6, 8])
    posts = []
    for x in (1, 13):
        for z in (1, 13):
            posts.append(box((x, 2, z), (x + 2, 13, z + 2), {("west", "east", "south"): "side", "north": "front"}))
    return model({"side": "power_inlet_side", "front": front, "top": "power_inlet_top", "lens": lens,
                  "port": "power_inlet_port"}, [
        box((0, 0, 0), (16, 2, 16), {("south", "west", "east"): "side", "north": "front", "up": "top", "down": "top"}),
        box((2, 2, 2), (14, 13, 14), {("south", "west", "east"): "side", "north": "front"}),
        *posts,
        box((1, 13, 1), (15, 15, 15), {("south", "west", "east"): "side", "north": "front", "up": "top", "down": "top"}),
        box((5, 15, 5), (11, 16, 11), {"up": "lens", SIDES: ("lens", [5, 0, 11, 1])}, shade=not lit),
        # the socket at the front and a cable port on the other three sides
        box((4, 4, 0.5), (12, 12, 2), {"north": "front", ("west", "east"): ("port", [6, 0, 7.5, 8]),
                                       ("up", "down"): ("port", [8, 0, 16, 1.5])}),
        box((0, 5, 5), (2, 11, 11), {"west": port_end, ("north", "south"): port_side, ("up", "down"): port_top}),
        box((14, 5, 5), (16, 11, 11), {"east": port_end, ("north", "south"): port_side, ("up", "down"): port_top}),
        box((5, 5, 14), (11, 11, 16), {"south": port_end, ("west", "east"): port_side, ("up", "down"): port_top}),
    ], "power_inlet_side")


# ---- Ride Generator -----------------------------------------------------------------------------------------------

def ride_generator(lit):
    front = "ride_generator_front_lit" if lit else "ride_generator_front"
    coil = "ride_generator_coil_lit" if lit else "ride_generator_coil"
    wheel_a = ("parts", [0, 0, 6, 4])
    wheel_b = ("parts", [0, 4, 4, 10])
    rim = ("parts", [6, 0, 7, 6])
    wheels = []
    for x in (0, 15):
        face = "west" if x == 0 else "east"
        wheels.append(box((x, 5, 4), (x + 1, 9, 10), {face: wheel_a, ("north", "south", "up", "down"): rim}))
        wheels.append(box((x, 4, 5), (x + 1, 10, 9), {face: wheel_b, ("north", "south", "up", "down"): rim}))
    return model({"side": "ride_generator_side", "front": front, "top": "ride_generator_top", "coil": coil,
                  "parts": "ride_generator_parts"}, [
        box((0, 0, 0), (16, 3, 16), {("south", "west", "east"): "side", "north": "front", "up": "top", "down": "top"}),
        box((1, 3, 1), (15, 12, 15), {("south", "west", "east"): "side", "north": "front", "up": "top"}),
        # the firebox door
        box((4, 3, 0), (12, 10, 1), {"north": "front", ("west", "east"): ("parts", [7, 0, 8, 7]),
                                     "up": ("parts", [8, 0, 16, 1])}, shade=not lit),
        # the dynamo on top, its junction box and the exhaust
        box((2, 12, 3), (9, 16, 13), {("west", "east"): ("coil", [3, 0, 13, 4]), "up": ("coil", [0, 6, 7, 16]),
                                      ("north", "south"): ("coil", [8, 6, 15, 10])}, shade=not lit),
        box((10, 12, 3), (14, 14, 7), {SIDES: ("parts", [8, 2, 12, 4]), "up": ("parts", [8, 4, 12, 8])}),
        box((11, 12, 9), (14, 16, 12), {SIDES: ("parts", [12, 2, 15, 6]), "up": ("parts", [12, 6, 15, 9])}),
        *wheels,
    ], "ride_generator_side")


BLOCK_MODELS = {
    "track_node": node(4, 3, "track_node"),
    "track_node_linked": node(3, 2, "track_node_linked"),
    "control_desk": control_desk(False),
    "control_desk_powered": control_desk(True),
    "power_inlet": power_inlet(False),
    "power_inlet_lit": power_inlet(True),
    "ride_generator": ride_generator(False),
    "ride_generator_lit": ride_generator(True),
    # Drawn by the ride, not as a block: only the particles of a broken piece use this.
    "track_piece": {"textures": {"particle": NS + ":block/track_piece"}},
}

Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def turned(plain, switched, switch):
    out = {}
    for facing, y in Y.items():
        for on, name in (("false", plain), ("true", switched)):
            ref = {"model": "%s:block/%s" % (NS, name)}
            if y:
                ref["y"] = y
            out["facing=%s,%s=%s" % (facing, switch, on)] = ref
    return {"variants": out}


BLOCKSTATES = {
    "track_node": {"variants": {"linked=false": {"model": NS + ":block/track_node"},
                                "linked=true": {"model": NS + ":block/track_node_linked"}}},
    "track_piece": {"variants": {"": {"model": NS + ":block/track_piece"}}},
    "power_inlet": turned("power_inlet", "power_inlet_lit", "lit"),
    "ride_generator": turned("ride_generator", "ride_generator_lit", "lit"),
    "control_desk": turned("control_desk", "control_desk_powered", "powered"),
}

# A node is small: its item fills the slot and the hand as other blocks do.
NODE_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
}

# What a block drops. A piece of track gives back the Steel Track it was laid with.
LOOT = {
    "track_node": "track_node",
    "track_piece": "steel_track",
    "power_inlet": "power_inlet",
    "ride_generator": "ride_generator",
    "control_desk": "control_desk",
}

IRON = "minecraft:iron_ingot"

# One recipe for each craftable id: (count, category, pattern, key). Vanilla materials only, so a first ride needs
# nothing but an iron mine: four ingots make sixteen Steel Track.
RECIPES = {
    "steel_track": (16, "misc", ["I I", "SSS", "I I"], {"I": IRON, "S": "minecraft:stick"}),
    "track_node": (4, "misc", [" I ", "IRI", " I "], {"I": IRON, "R": "minecraft:redstone"}),
    "track_wrench": (1, "equipment", ["I I", " I ", " S "], {"I": IRON, "S": "minecraft:stick"}),
    "steel_car": (1, "misc", ["IWI", "III", "N N"], {"I": IRON, "W": "#minecraft:wool", "N": "minecraft:iron_nugget"}),
    "power_inlet": (1, "redstone", ["ICI", "CRC", "ICI"],
                    {"I": IRON, "C": "minecraft:copper_ingot", "R": "minecraft:redstone_block"}),
    "ride_generator": (1, "redstone", ["III", "IFI", "CRC"],
                       {"I": IRON, "F": "minecraft:furnace", "C": "minecraft:copper_ingot", "R": "minecraft:redstone"}),
    "control_desk": (1, "redstone", ["LGB", "IRI", "I I"],
                     {"L": "minecraft:lever", "G": "minecraft:glass_pane", "B": "minecraft:stone_button", "I": IRON,
                      "R": "minecraft:redstone"}),
}

MINEABLE = ["track_node", "track_piece", "power_inlet", "ride_generator", "control_desk"]

# Neroland Core's item highlight groups.
HIGHLIGHT = {
    "tools": ["track_wrench"],
    "materials": ["track_node", "steel_track", "steel_car"],
    "machines": ["power_inlet", "ride_generator", "control_desk"],
}
