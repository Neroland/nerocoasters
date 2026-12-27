"""NeroCoasters' content, as data: ids, element models, recipes and tags.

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
    "ride_designer": "ride_designer",
    "steel_support": "steel_support",
    "timber_support": "timber_support",
    "entrance_gate": "entrance_gate",
    "exit_gate": "exit_gate",
    "queue_fence": "queue_fence",
    "ride_sign": "ride_sign",
    "track_sensor": "track_sensor",
    "ride_camera": "ride_camera",
    "photo_booth": "photo_booth",
    "fog_jet": "fog_jet",
    "flame_jet": "flame_jet",
    "confetti_cannon": "confetti_cannon",
    "show_light": "show_light",
    "ride_speaker": "ride_speaker",
    "sky_wheel": "sky_wheel",
    "drop_tower": "drop_tower",
    "star_flyer": "star_flyer",
    "carousel": "carousel",
}
# The bases of the rides without a track.
FLATS = ("sky_wheel", "drop_tower", "star_flyer", "carousel")
# Items that are not a block's item.
ITEMS = ["track_wrench", "timber_track", "steel_track", "alloy_track", "starsteel_track", "mine_train_car", "timber_car",
         "steel_car", "spinner_car", "inverted_car", "wing_car", "single_rail_car", "mag_car", "builder_cart",
         "ride_blueprint", "ride_photo"]
# Items that are never crafted: a photo only comes out of a Photo Booth.
UNCRAFTED = ["ride_photo"]
# The creative tab's order.
ITEM_ORDER = ["track_wrench", "track_node", "timber_track", "steel_track", "alloy_track", "starsteel_track",
              "timber_support", "steel_support", "mine_train_car", "timber_car", "steel_car", "spinner_car",
              "inverted_car", "wing_car", "single_rail_car", "mag_car", "ride_designer", "builder_cart", "control_desk",
              "power_inlet", "ride_generator", "entrance_gate", "exit_gate", "queue_fence", "ride_sign", "track_sensor",
              "ride_camera", "photo_booth", "fog_jet", "flame_jet", "confetti_cannon", "show_light", "ride_speaker",
              "carousel", "sky_wheel", "star_flyer", "drop_tower", "ride_blueprint", "ride_photo"]

SIDES = ("north", "south", "west", "east")
ALL = SIDES + ("up", "down")


def box(frm, to, faces, rotation=None, shade=True):
    """One element. ``faces`` maps a face name (or a tuple of names) to a texture or (texture, uv), and ``rotation`` is
    (angle, origin) about x, or (angle, origin, axis)."""
    out = {"from": list(frm), "to": list(to)}
    if rotation:
        out["rotation"] = {"angle": rotation[0], "axis": rotation[2] if len(rotation) > 2 else "x",
                           "origin": list(rotation[1])}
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


# ---- Ride Designer ------------------------------------------------------------------------------------------------

CONSOLE = (-22.5, (8, 12, 5))


def ride_designer():
    """A drafting table: glass with a lime grid on four steel legs, a console at the front, drawers on the east side."""
    frame = "frame"
    legs = [box((x, 0, z), (x + 2, 10, z + 2), {SIDES: frame, "down": "top"}) for x in (1, 13) for z in (1, 13)]
    feet = [box((x, 0, z), (x + 3, 1, z + 3), {SIDES: ("parts", [8, 9, 11, 10]), "up": ("parts", [8, 6, 11, 9]),
                                               "down": "top"}) for x in (0.5, 12.5) for z in (0.5, 12.5)]
    lamps = [box((x, 12, z), (x + 1.5, 14, z + 1.5), {SIDES: ("parts", [12, 2, 14, 4]), "up": ("parts", [12, 0, 14, 2])},
                 shade=False) for x in (0.5, 14) for z in (5, 14)]
    dial = {"up": ("parts", [8, 0, 10, 2]), SIDES: ("parts", [8, 2, 10, 3])}
    return model({"frame": "ride_designer_frame", "top": "ride_designer_top", "glass": "ride_designer_glass",
                  "console": "ride_designer_console", "parts": "ride_designer_parts"}, [
        *legs,
        *feet,
        # the chest of drawers for the materials, open to the east
        box((7, 2, 3), (14, 10, 13), {SIDES: frame, "down": "top"}),
        box((14, 6.5, 3.5), (15, 9.5, 12.5), {"east": ("parts", [0, 0, 8, 3]), ("north", "south"): ("parts", [0, 6, 1, 9]),
                                              ("up", "down"): ("parts", [0, 6, 8, 7])}),
        box((14, 2.75, 3.5), (15, 5.75, 12.5), {"east": ("parts", [0, 3, 8, 6]),
                                                ("north", "south"): ("parts", [0, 6, 1, 9]),
                                                ("up", "down"): ("parts", [0, 6, 8, 7])}),
        box((15, 7.75, 6), (15.75, 8.5, 10), {("east", "up"): ("parts", [8, 4, 12, 5]),
                                              ("down", "north", "south"): ("parts", [8, 5, 12, 6])}),
        box((15, 4, 6), (15.75, 4.75, 10), {("east", "up"): ("parts", [8, 4, 12, 5]),
                                            ("down", "north", "south"): ("parts", [8, 5, 12, 6])}),
        # the shelf with rolled plans
        box((2, 2, 3), (7, 3, 13), {"up": "top", "down": "top", ("north", "south"): ("console", [2, 12, 7, 13]),
                                    "west": ("console", [2, 12, 12, 13])}),
        box((2.5, 3, 2.5), (4.5, 5, 11.5), {("west", "east"): ("parts", [0, 10, 9, 12]), "up": ("parts", [0, 10, 9, 12]),
                                           ("north", "south"): ("parts", [10, 10, 12, 12])}),
        box((4.75, 3, 3.5), (6.75, 5, 12.5), {("west", "east"): ("parts", [0, 12, 9, 14]),
                                             "up": ("parts", [0, 12, 9, 14]),
                                             ("north", "south"): ("parts", [10, 12, 12, 14])}),
        # the table and its glass
        box((0, 10, 5), (16, 12, 16), {SIDES: ("console", [0, 10, 16, 12]), "up": "top", "down": "top"}),
        box((1, 12, 5.5), (15, 13, 15), {"up": "glass", SIDES: ("console", [1, 13, 15, 14])}),
        *lamps,
        # the console along the front: two dials, a slider and a row of keys
        box((0, 10.5, 0), (16, 12, 5), {"up": ("console", [0, 0, 16, 5]), "down": "top",
                                        ("north", "south"): ("console", [0, 10, 16, 12]),
                                        ("west", "east"): ("console", [1, 10, 6, 12])}, CONSOLE),
        box((2, 12, 1.5), (4, 13, 3.5), dial, CONSOLE),
        box((5, 12, 1.5), (7, 13, 3.5), dial, CONSOLE),
        box((11.5, 12, 1), (13.5, 12.75, 4), {"up": ("parts", [14, 0, 16, 3]), SIDES: ("parts", [14, 3, 16, 3.5])}, CONSOLE,
            shade=False),
    ], "ride_designer_frame")


# ---- Steel Support ------------------------------------------------------------------------------------------------

def steel_support():
    """A round post with a bolted joint at its foot; posts on top of each other run on."""
    return model({"post": "steel_support", "joint": "steel_support_joint"}, [
        box((5, 0, 6), (11, 16, 10), {("west", "east"): "post", ("north", "south"): "post", ("up", "down"): "joint"}),
        box((6, 0, 5), (10, 16, 11), {SIDES: "post", ("up", "down"): "joint"}),
        box((4, 0, 5), (12, 1.5, 11), {SIDES: "joint", ("up", "down"): "joint"}),
        box((5, 0, 4), (11, 1.5, 12), {SIDES: "joint", ("up", "down"): "joint"}),
    ], "steel_support")


# ---- Timber Support -----------------------------------------------------------------------------------------------

def timber_support():
    """A piece of trestle: two posts with crossed braces between them; pieces on top of each other run on."""
    post = {SIDES: "post", ("up", "down"): "end"}
    beam = {("north", "south"): ("brace", [0, 0, 16, 2]), ("up", "down"): ("brace", [0, 2, 16, 6]),
            ("west", "east"): ("end", [5, 5, 9, 7])}
    brace = {("north", "south"): ("brace", [0, 8, 16, 10]), ("up", "down"): ("brace", [0, 10, 16, 11]),
             ("west", "east"): ("brace", [0, 8, 1, 10])}
    return model({"post": "timber_support", "end": "timber_support_end", "brace": "timber_support_brace"}, [
        box((1, 0, 6), (5, 16, 10), post),
        box((11, 0, 6), (15, 16, 10), post),
        # the cross beam, bolted to both posts
        box((0, 0.5, 5.5), (16, 2.5, 10.5), beam),
        box((1.5, 8, 6.5), (14.5, 10, 7.5), brace, (45, (8, 9, 8), "z")),
        box((1.5, 8, 8.5), (14.5, 10, 9.5), brace, (-45, (8, 9, 8), "z")),
    ], "timber_support")


# ---- The park -----------------------------------------------------------------------------------------------------

# Swatches of the shared sheet ``park_parts``: (u, v, width, height).
LAMP_ON, LAMP_OFF = (0, 0, 4, 4), (4, 0, 4, 4)
STOP_ON, STOP_OFF = (8, 0, 4, 4), (12, 0, 4, 4)
HAZARD, LIME, RUBBER = (0, 4, 16, 2), (0, 6, 16, 1), (0, 8, 16, 2)
GRILLE, KNOB, HOLE = (0, 10, 8, 4), (8, 10, 4, 4), (12, 10, 4, 4)
STEEL_EDGE, DARK_EDGE = (0, 7, 16, 1), (0, 14, 16, 2)


def cut(swatch, wide=None, high=None):
    """A face from the shared sheet, cut to its size so that its texels stay as big as the block's."""
    u, v, w, h = swatch
    return ("parts", [u, v, u + min(w, wide or w), v + min(h, high or h)])


def park(elements, particle="park_body", **textures):
    return model({"body": "park_body", "steel": "park_steel", "parts": "park_parts", **textures}, elements, particle)


def lamp(frm, to, on, red=False, faces=ALL):
    """A small light: it glows when it is on."""
    swatch = (STOP_ON if on else STOP_OFF) if red else (LAMP_ON if on else LAMP_OFF)
    return box(frm, to, {faces: cut(swatch)}, shade=not on)


def entrance_gate(is_open):
    """A turnstile: the cabinet with the ticket reader to a guest's right, and three arms that turn out of the way."""
    arm = {("west", "up", "down", "north", "south", "east"): "steel"}
    tip = {ALL: cut(RUBBER, 2, 2)}
    hub = (6.5, 10, 8)
    arms = [box((6, 3, 7.5), (7, 10, 8.5), arm, (45, hub)), box((6, 3, 7.5), (7, 10, 8.5), arm, (-45, hub))]
    if is_open:
        arms.append(box((6, 2.5, 7.4), (7, 10, 8.6), arm))
        arms.append(box((5.9, 1.5, 7.25), (7.1, 3, 8.75), tip))
    else:
        arms.append(box((6, 9.4, 7.4), (13, 10.6, 8.6), arm))
        arms.append(box((13, 9.25, 7.25), (14.5, 10.75, 8.75), tip))
    return park([
        # the cabinet on its foot
        box((0, 0, 1), (5.5, 1, 15), {SIDES: cut(DARK_EDGE, 14, 1), ("up", "down"): "body"}),
        box((0.5, 1, 2), (5, 12, 14), {("west", "east"): "side", ("north", "south"): "body"}),
        box((0, 12, 1), (5.5, 13, 15), {SIDES: cut(LIME, 14, 1), "up": ("top", [0, 1, 5.5, 15]), "down": "body"}),
        # the ticket reader and the light that says go
        box((1.25, 13, 2.5), (4.25, 13.75, 6.5), {"up": ("top", [7, 2, 10, 6]), SIDES: cut(STEEL_EDGE, 3, 0.75)},
            shade=False),
        box((0.75, 13, 10), (4.75, 16, 12), {("north", "south"): ("top", [12, 4, 16, 7] if is_open else [12, 0, 16, 3]),
                                             ("up", "west", "east"): cut(DARK_EDGE, 4, 2)}, shade=False),
        # the arms on their hub
        box((5, 8.25, 6.25), (6.25, 11.75, 9.75), {("north", "south", "up", "down"): "steel", "east": cut(KNOB)}),
        *arms,
        # the rail on the other side
        box((14.5, 0, 2), (16, 11, 3.5), {SIDES: "steel", "up": "steel"}),
        box((14.5, 0, 12.5), (16, 11, 14), {SIDES: "steel", "up": "steel"}),
        box((14.5, 11, 1), (16, 12, 15), {SIDES: cut(LIME, 14, 1), ("up", "down"): "body"}),
        box((15, 3, 3.5), (15.5, 9, 12.5), {("west", "east"): "side"}),
        box((14, 0, 1), (16, 1, 15), {SIDES: cut(DARK_EDGE, 14, 1), "up": "body", "down": "body"}),
    ], side="entrance_gate_side", top="entrance_gate_top")


def exit_gate(is_open):
    """Two leaves that only swing outwards: no entry on the front, the way out on the back."""
    steel = {SIDES: "steel", ("up", "down"): "steel"}
    out = []
    for x in (0, 13):
        inner = "east" if x == 0 else "west"
        out += [
            box((x, 0, 5), (x + 3, 1, 11), {SIDES: cut(DARK_EDGE, 6, 1), ("up", "down"): "body"}),
            box((x + 0.5, 1, 6.5), (x + 2.5, 13, 9.5), {SIDES: "steel"}),
            box((x, 13, 6), (x + 3, 16, 10), {("west", "east"): cut(DARK_EDGE, 4, 2), "up": "body", "down": "body",
                                              "north": ("sign", [12, 8, 15, 11] if is_open else [12, 4, 15, 7]),
                                              "south": ("sign", [12, 8, 15, 11])}, shade=False),
            box((x + (2.5 if x == 0 else -0.5), 4, 7.25), (x + (3.5 if x == 0 else 0.5), 5.5, 8.75), steel),
            box((x + (2.5 if x == 0 else -0.5), 10, 7.25), (x + (3.5 if x == 0 else 0.5), 11.5, 8.75), steel),
        ]
        # seen from the front the leaf at x 8 to 13 is the left one
        front = [5, 0, 10, 10] if x == 0 else [0, 0, 5, 10]
        back = [0, 0, 5, 10] if x == 0 else [5, 0, 10, 10]
        edge = {("up", "down"): cut(STEEL_EDGE, 5, 1)}
        if is_open:
            a = 3 if x == 0 else 12
            hidden = "west" if x == 0 else "east"
            out.append(box((a, 2.5, 2.5), (a + 1, 12.5, 7.5), {hidden: ("sign", front), inner: ("back", back),
                                                              ("north", "south"): cut(STEEL_EDGE, 1, 1), **edge}))
        else:
            a = 3 if x == 0 else 8.1
            out.append(box((a, 2.5, 7.5), (a + 4.9, 12.5, 8.5), {"north": ("sign", front), "south": ("back", back),
                                                                ("west", "east"): cut(STEEL_EDGE, 1, 1), **edge}))
    return park(out, sign="exit_gate_front", back="exit_gate_back")


def rope(y):
    """Half a rope from a post at the middle to the north edge, where it hangs lowest."""
    down = y - 7 * 0.4142
    side = ("rope", [2, 0, 9, 1])
    return [
        box((7.4, y - 0.6, 1.6), (8.6, y + 0.6, 8), {("west", "east"): side, ("up", "down"): ("rope", [2, 0, 3, 7]),
                                                    ("north", "south"): ("rope", [0, 0, 1, 1])}, (-22.5, (8, y, 8))),
        box((7.4, down - 0.2, 0), (8.6, down + 1, 2.2), {("west", "east"): ("rope", [2, 0, 4, 1]),
                                                       ("up", "down"): ("rope", [2, 0, 3, 2]),
                                                       "north": ("rope", [0, 0, 1, 1])}),
    ]


def queue_post(x=8.0, z=8.0):
    return [
        box((x - 3, 0, z - 3), (x + 3, 1, z + 3), {SIDES: cut(DARK_EDGE, 6, 1), ("up", "down"): "body"}),
        box((x - 2, 1, z - 2), (x + 2, 1.75, z + 2), {SIDES: cut(LIME, 4, 0.75), "up": "body"}),
        box((x - 1, 1.75, z - 1), (x + 1, 14, z + 1), {SIDES: ("steel", [7, 2, 9, 14])}),
        box((x - 1.5, 11, z - 1.5), (x + 1.5, 13, z + 1.5), {SIDES: cut(RUBBER, 3, 2), ("up", "down"): cut(RUBBER, 3, 2)}),
        box((x - 1.5, 5.5, z - 1.5), (x + 1.5, 7.5, z + 1.5), {SIDES: cut(RUBBER, 3, 2),
                                                              ("up", "down"): cut(RUBBER, 3, 2)}),
        box((x - 1.5, 13.5, z - 1.5), (x + 1.5, 16, z + 1.5), {ALL: cut(LAMP_ON, 3, 3)}),
    ]


def queue_inventory():
    """Two posts with their ropes, as the item shows them."""
    ropes = []
    for y in (12, 6.5):
        for angle, frm, to in ((-22.5, 1.5, 7.4), (22.5, 8.6, 14.5)):
            pivot = 1.5 if angle < 0 else 14.5
            ropes.append(box((frm, y - 0.6, 7.4), (to, y + 0.6, 8.6),
                             {("north", "south", "up", "down"): ("rope", [2, 0, 8, 1])}, (angle, (pivot, y, 8), "z")))
        ropes.append(box((6.4, y - 3.1, 7.4), (9.6, y - 1.9, 8.6), {ALL: ("rope", [2, 0, 5, 1])}))
    return park(queue_post(2) + queue_post(14) + ropes, "park_steel", rope="queue_fence_rope")


def ride_sign():
    """A lit board on two feet, with arms to the wall behind it. Its face, x 1 to 15 and y 3 to 15 at z 2, is left dark
    for the ride's name and numbers."""
    frame = {SIDES: "steel", ("up", "down"): "steel"}
    out = [
        box((1, 3, 2), (15, 15, 4), {"north": ("face", [1, 1, 15, 13]), "south": "back"}, shade=False),
        box((0, 15, 1), (16, 16, 4.5), {("north", "south"): cut(LIME, 16, 1), ("west", "east"): cut(LIME, 3, 1),
                                        ("up", "down"): "body"}),
        box((0, 2, 1), (16, 3, 4.5), {("north", "south"): "steel", ("west", "east", "up", "down"): "steel"}),
        box((0, 3, 1), (1, 15, 4.5), frame),
        box((15, 3, 1), (16, 15, 4.5), frame),
    ]
    for x in (2.5, 11.5):
        out += [
            box((x, 0, 1), (x + 2, 1, 15), {SIDES: cut(DARK_EDGE, 14, 1), ("up", "down"): "body"}),
            box((x + 0.25, 1, 4), (x + 1.75, 12, 5.5), {("south", "west", "east"): "steel", "north": "steel"}),
            box((x + 0.5, 9.5, 5), (x + 1.5, 10.5, 16), {("west", "east", "up", "down"): "steel",
                                                       "south": cut(KNOB, 1, 1)}),
        ]
    for x in (3, 8, 13):
        out.append(box((x - 0.75, 15.5, 0), (x + 0.75, 16, 1), {ALL: cut(LAMP_ON, 1, 1)}, shade=False))
    return park(out, face="ride_sign_face", back="ride_sign_back")


def track_sensor(powered):
    """Two round eyes in a small head, on a bracket."""
    eye = ("front", [9, 0, 14, 5] if powered else [9, 6, 14, 11])
    return park([
        box((3.5, 0, 4), (12.5, 1, 13), {SIDES: cut(DARK_EDGE, 9, 1), ("up", "down"): "body"}),
        box((6.5, 1, 8.5), (9.5, 6, 10.5), {SIDES: "steel"}),
        box((5, 1, 9), (11, 3, 10), {SIDES: "steel", "up": "steel"}),
        box((2, 5, 4.5), (14, 11, 11), {("west", "east"): "back", "south": "back", "north": ("front", [2, 12, 14, 16]),
                                        ("up", "down"): "body"}),
        box((1.75, 10.75, 4), (14.25, 11.75, 11.25), {SIDES: cut(LIME, 12, 1), "up": "body"}),
        box((2.5, 5.5, 2.5), (7.5, 10.5, 4.5), {"north": eye, ("west", "east", "up", "down"): cut(RUBBER, 2, 2)},
            shade=not powered),
        box((8.5, 5.5, 2.5), (13.5, 10.5, 4.5), {"north": eye, ("west", "east", "up", "down"): cut(RUBBER, 2, 2)},
            shade=not powered),
        lamp((6.5, 11.75, 6), (9.5, 13.5, 9), powered, faces=SIDES + ("up",)),
    ], front="track_sensor_front", back="track_sensor_back")


def ride_camera(powered):
    """A camera on three legs, with its flash on top."""
    leg = {SIDES: "steel", "down": cut(RUBBER, 1, 1)}
    foot = {ALL: cut(RUBBER, 2, 1)}
    legs = []
    for angle, axis in ((22.5, "x"), (22.5, "z"), (-22.5, "z")):
        z = 8 if axis == "x" else 6.5
        origin = (8, 8.5, z)
        legs.append(box((7.4, 0, z - 0.6), (8.6, 8.5, z + 0.6), leg, (angle, origin, axis)))
        legs.append(box((7, -0.6, z - 1), (9, 0.6, z + 1), foot, (angle, origin, axis)))
    return park([
        *legs,
        box((5.5, 7.75, 5), (10.5, 8.75, 10), {SIDES: "steel", ("up", "down"): "body"}),
        box((3, 8.75, 5), (13, 14, 11), {"north": ("front", [0, 0, 10, 5]), "south": ("front", [0, 6, 10, 11]),
                                         ("west", "east"): ("front", [10, 0, 16, 5]), "up": "body", "down": "body"}),
        # the lens, in two rings
        box((5.5, 9, 3), (10.5, 13.75, 5), {"north": cut(RUBBER, 5, 2), SIDES: cut(RUBBER, 2, 2),
                                            ("up", "down"): cut(RUBBER, 5, 2)}),
        box((6, 9.4, 1), (10, 13.4, 3), {"north": ("front", [11, 6, 15, 10]), ("west", "east"): cut(STEEL_EDGE, 2, 1),
                                         ("up", "down"): cut(STEEL_EDGE, 4, 1)}),
        # the flash
        box((4, 14, 3.5), (12, 16, 7), {"north": ("front", [0, 12, 8, 14] if powered else [0, 14, 8, 16]),
                                        ("south", "west", "east"): cut(DARK_EDGE, 8, 2), "up": "body", "down": "body"},
            shade=not powered),
        box((11.25, 14, 8), (12.25, 14.75, 9), {ALL: cut(STOP_ON if powered else STOP_OFF, 1, 1)}),
    ], front="ride_camera_front")


def photo_booth():
    """A booth with a curtain, a screen and a strip of photos in its slot."""
    pleats = []
    for i, x in enumerate((8.5, 10.1, 11.7, 13.3)):
        pleats.append(box((x, 1.5, 0.4 if i % 2 else 0.8), (x + 1.6, 12.5, 2), {
            "north": ("front", [6.5 - i * 1.6, 3, 8 - i * 1.6, 14]), ("west", "east"): ("front", [0, 3, 1, 14]),
            "down": ("front", [0, 13, 1, 14])}))
    return park([
        box((0, 0, 1), (16, 1, 16), {SIDES: cut(DARK_EDGE, 16, 1), ("up", "down"): "body"}),
        box((0.5, 1, 1.5), (15.5, 13, 15.5), {"north": "front", "south": "side", ("west", "east"): "side"}),
        # the frame round the way in
        box((7.75, 1, 0.5), (8.5, 13, 2), {SIDES: "steel"}),
        box((14.9, 1, 0.5), (15.75, 13, 2), {SIDES: "steel"}),
        *pleats,
        # the screen over the slot, and the photos in it
        box((1.25, 6.75, 0.6), (7, 11.5, 1.5), {"north": ("panel", [0, 0, 6, 5]), ("west", "east", "up", "down"): "steel"},
            shade=False),
        box((1.75, 4, 0.8), (6.5, 5.5, 1.5), {"north": cut(HOLE, 4, 1), ("west", "east", "up", "down"): "steel"}),
        box((2.75, 1.25, 0.4), (5.25, 5, 0.8), {("north", "south"): ("panel", [7, 0, 10, 4]),
                                               ("west", "east", "up", "down"): ("panel", [7, 0, 8, 1])}),
        # the lit roof
        box((0, 13, 0), (16, 16, 16), {"north": ("panel", [0, 6, 16, 9]), ("south", "west", "east"): ("panel", [0, 10, 16, 13]),
                                       "up": "top", "down": "body"}, shade=False),
    ], front="photo_booth_front", side="photo_booth_side", panel="photo_booth_panel", top="photo_booth_top")


def effect_base(accent=LIME):
    """What every show effect is bolted down with."""
    out = [box((2, 0, 2), (14, 1, 14), {SIDES: cut(DARK_EDGE, 12, 1), ("up", "down"): "body"}),
           box((2.75, 1, 2.75), (13.25, 2, 13.25), {SIDES: cut(accent, 10, 1), "up": "body"})]
    for x in (1, 13):
        for z in (1, 13):
            out.append(box((x, 0, z), (x + 2, 1.5, z + 2), {SIDES: "steel", "up": cut(KNOB, 2, 2), "down": "body"}))
    return out


def fog_jet(powered):
    """A wide grey nozzle over a tank with a window."""
    return park([
        *effect_base(),
        box((3.5, 2, 3.5), (12.5, 7, 12.5), {SIDES: ("jet", [0, 0, 9, 5]), "up": "body"}),
        box((5.5, 7, 5.5), (10.5, 9, 10.5), {SIDES: "steel"}),
        box((4.5, 9, 4.5), (11.5, 10.5, 11.5), {SIDES: ("jet", [0, 6, 7, 7.5]), "down": "steel"}),
        box((3.5, 10.5, 3.5), (12.5, 12.5, 12.5), {SIDES: ("jet", [0, 8, 9, 10]), "down": "steel",
                                                  "up": ("vent", [0, 0, 9, 9])}, shade=not powered),
        *[box(f, t, {SIDES: ("jet", [10, 0, 12, 7]), "up": cut(KNOB, 2, 2)})
          for f, t in (((12.5, 2, 5), (14, 9, 7)), ((2, 2, 9), (3.5, 9, 11)))],
    ], jet="fog_jet", vent="fog_jet_vent_on" if powered else "fog_jet_vent")


def flame_jet(powered):
    """A burner: a copper pipe up to a scorched bowl, held by four struts."""
    struts = []
    for x, z in ((3, 7.25), (11.5, 7.25)):
        struts.append(box((x, 2, z), (x + 1.5, 11, z + 1.5), {SIDES: "steel"}))
        struts.append(box((z, 2, x), (z + 1.5, 11, x + 1.5), {SIDES: "steel"}))
    return park([
        *effect_base(HAZARD),
        box((5.5, 2, 5.5), (10.5, 4, 10.5), {SIDES: cut(HAZARD, 5, 2), "up": "body"}),
        box((6.5, 4, 6.5), (9.5, 10, 9.5), {SIDES: ("jet", [0, 0, 3, 6])}),
        box((6, 6, 6), (10, 7, 10), {SIDES: ("jet", [4, 0, 8, 1]), ("up", "down"): ("jet", [4, 0, 8, 1])}),
        *struts,
        box((4, 9.5, 4), (12, 11, 12), {SIDES: ("jet", [0, 7, 8, 9]), "down": "body"}),
        box((3, 11, 3), (13, 13.5, 13), {SIDES: ("jet", [0, 10, 10, 13]), "down": "body",
                                         "up": ("bowl", [0, 0, 10, 10])}, shade=not powered),
        box((7.25, 13, 2), (8.75, 15, 3.25), {SIDES: ("jet", [4, 2, 6, 4]), "up": cut(LAMP_ON if powered else HOLE, 1, 1)}),
        box((7.25, 13, 12.75), (8.75, 15, 14), {SIDES: ("jet", [4, 2, 6, 4]), "up": cut(LAMP_ON if powered else HOLE, 1, 1)}),
    ], jet="flame_jet", bowl="flame_jet_bowl_on" if powered else "flame_jet_bowl")


def confetti_cannon(powered):
    """A fat striped barrel, full of paper until it goes off."""
    return park([
        *effect_base(),
        box((5, 2, 5), (11, 4, 11), {SIDES: "steel"}),
        box((4, 4, 4), (12, 14, 12), {SIDES: ("barrel", [0, 0, 8, 10])}),
        box((3.25, 4, 3.25), (12.75, 5.5, 12.75), {SIDES: ("barrel", [0, 11, 9, 12]), ("up", "down"): "steel"}),
        box((3, 13, 3), (13, 15.5, 13), {SIDES: ("barrel", [0, 13, 10, 15]), "down": "steel",
                                         "up": ("muzzle", [0, 0, 10, 10])}),
        # the air tank and its valve
        box((12, 5.5, 6.25), (14.5, 12, 9.75), {SIDES: ("barrel", [10, 0, 13, 7]), ("up", "down"): cut(KNOB, 3, 3)}),
        lamp((12.5, 12, 7.25), (14, 13, 8.75), powered, faces=SIDES + ("up",)),
    ], barrel="confetti_cannon", muzzle="confetti_cannon_muzzle_on" if powered else "confetti_cannon_muzzle")


def show_light():
    """A spotlight in its yoke. Only the glass changes with the dye and the signal."""
    barn = []
    for a, b in ((2.5, 3.5), (12.5, 13.5)):
        barn.append(box((3.5, 13, a), (12.5, 16, b), {ALL: cut(RUBBER, 9, 2)}))
    return park([
        *effect_base(),
        box((6, 2, 6), (10, 3, 10), {SIDES: "steel"}),
        box((1, 3, 6.5), (15, 4.25, 9.5), {ALL: "steel"}),
        box((1, 4.25, 6.5), (2.25, 11, 9.5), {SIDES: "steel", "up": "steel"}),
        box((13.75, 4.25, 6.5), (15, 11, 9.5), {SIDES: "steel", "up": "steel"}),
        box((0.5, 8.5, 7), (4, 10.5, 9), {ALL: cut(KNOB, 2, 2)}),
        box((12, 8.5, 7), (15.5, 10.5, 9), {ALL: cut(KNOB, 2, 2)}),
        box((5, 5, 5), (11, 6.5, 11), {SIDES: ("light", [0, 9, 6, 10]), "down": "body"}),
        box((4, 6.5, 4), (12, 12.5, 12), {SIDES: ("light", [0, 0, 8, 6]), "down": "body"}),
        box((3.5, 12, 3.5), (12.5, 13.5, 12.5), {SIDES: ("light", [0, 7, 9, 8]), "down": "body", "up": "body"}),
        box((4.25, 13.5, 4.25), (11.75, 14.25, 11.75), {"up": ("lens", [0, 0, 8, 8]), SIDES: ("lens", [0, 9, 8, 10])},
            shade=False),
        *barn,
    ], light="show_light", lens="show_light_lens_lime")


def ride_speaker(powered):
    """A cabinet with a big cone and two small ones. On a wall the small ones are on top."""
    cone = ("cone", [0, 0, 8, 8])
    small = ("cone", [9, 0, 13, 4])
    rim = cut(STEEL_EDGE, 8, 1)
    return park([
        box((1, 0, 0.5), (15, 9, 15.5), {("west", "east"): ("side", [0, 0, 15, 9]), ("north", "south"): ("side", [1, 0, 15, 9]),
                                         "down": "body", "up": ("front", [1, 0, 15, 15])}),
        box((4, 9, 1.5), (12, 10, 9.5), {"up": cone, SIDES: rim}),
        box((2.5, 9, 10.5), (6.5, 10, 14.5), {"up": small, SIDES: rim}),
        box((9.5, 9, 10.5), (13.5, 10, 14.5), {"up": small, SIDES: rim}),
        lamp((7, 9, 11), (9, 9.75, 14), powered, faces=SIDES + ("up",)),
        *[box((x, 8.5, z), (x + 1.5, 9.75, z + 1.5), {SIDES: "steel", "up": "steel"}) for x in (0.75, 13.75)
          for z in (0.25, 14.25)],
        # the handles
        box((0, 5, 5), (1, 6, 11), {ALL: cut(RUBBER, 6, 1)}),
        box((15, 5, 5), (16, 6, 11), {ALL: cut(RUBBER, 6, 1)}),
    ], front="ride_speaker_front", side="ride_speaker_side", cone="ride_speaker_cone_on" if powered else "ride_speaker_cone")


# ---- The bases of the flat rides ----------------------------------------------------------------------------------

# Swatches of the sheet ``flat_parts``: four small screens, then the colours of the miniatures.
SCREENS = {"sky_wheel": (0, 0, 8, 4), "drop_tower": (8, 0, 8, 4), "star_flyer": (0, 4, 8, 4), "carousel": (8, 4, 8, 4)}
RED, CREAM, GOLD, TEAL = (0, 8, 4, 2), (4, 8, 4, 2), (8, 8, 4, 2), (12, 8, 4, 2)
ORANGE, PURPLE, BLUE, BULBS = (0, 10, 4, 2), (4, 10, 4, 2), (8, 10, 4, 2), (12, 10, 4, 2)
COPPER_FIN = (14, 12, 2, 4)
KEYS, MIRROR, GLASS_PANE, CHAIN = (0, 12, 6, 2), (6, 12, 4, 4), (10, 12, 4, 2), (10, 14, 2, 2)
BUTTON, WHITE = (0, 14, 2, 2), (2, 14, 4, 2)
LECTERN = (-22.5, (8, 5, 1))


def flat_swatch(swatch, wide=None, high=None):
    u, v, w, h = swatch
    return ("bits", [u, v, u + min(w, wide or w), v + min(h, high or h)])


def flat_bit(frm, to, swatch, rotation=None, shade=True, faces=ALL):
    """A small part of a miniature in one colour."""
    size = [abs(b - a) for a, b in zip(frm, to)]
    return box(frm, to, {name: flat_swatch(swatch, max(0.5, size[2] if name in ("west", "east") else size[0]),
                                           max(0.5, size[2] if name in ("up", "down") else size[1]))
                         for name in faces}, rotation, shade)


def flat_base(name, miniature, **textures):
    """The motor housing with its lectern towards the guests, and a small copy of the ride on top."""
    return park([
        box((0, 0, 0), (16, 1, 16), {SIDES: cut(DARK_EDGE, 16, 1), ("up", "down"): "body"}),
        box((0.5, 1, 0.5), (15.5, 4, 15.5), {"north": ("side", [0, 0, 16, 3]), "south": ("side", [0, 4, 16, 7]),
                                            ("west", "east"): ("side", [0, 8, 16, 11])}),
        box((0, 4, 0), (16, 5, 16), {SIDES: cut(LIME, 16, 1), "up": "deck", "down": "body"}),
        # the lectern: a sloped desk with a screen that shows the ride, keys and the start button
        box((3.5, 5, 1.5), (12.5, 6, 4), {("south", "west", "east"): cut(DARK_EDGE, 9, 1)}),
        box((3, 5, 0.75), (13, 6.25, 5), {"up": "body", "down": "body", SIDES: cut(STEEL_EDGE, 10, 1)}, LECTERN),
        box((3.5, 6.25, 1.75), (9.5, 6.5, 4.75), {"up": flat_swatch(SCREENS[name]), SIDES: cut(RUBBER, 6, 0.25)}, LECTERN,
            shade=False),
        box((10, 6.25, 3.25), (12.5, 6.75, 4.5), {"up": flat_swatch(KEYS), SIDES: flat_swatch(KEYS, 2.5, 0.5)}, LECTERN),
        box((10.25, 6.25, 1.25), (12.25, 7, 2.75), {ALL: flat_swatch(BUTTON)}, LECTERN, shade=False),
        *miniature,
    ], bits="flat_parts", side="flat_side", deck="flat_deck", **textures)


def sky_wheel():
    """Two rims on a hub between two pairs of slanting legs, and eight cabins in their own colours."""
    y, z, r = 10.5, 10.5, 4.75
    hub = (8, y, z)
    out = []
    for i, near in enumerate((z - 1.75, z + 1.25)):
        far = near + 0.5
        half = r * 0.4142
        for angle in (0, 45, -45):
            turn = (angle, hub, "z") if angle else None
            for low, high in ((r - 0.6, r), (-r, 0.6 - r)):
                out.append(flat_bit((8 - half, y + low, near), (8 + half, y + high, far), WHITE, turn))
        for low, high in ((r - 0.6, r), (-r, 0.6 - r)):
            out.append(flat_bit((8 + low, y - half, near), (8 + high, y + half, far), WHITE))
        spoke = 0.25
        for n, (wide, high) in enumerate(((r - 0.5, spoke), (spoke, r - 0.5))):
            for angle in (0, 45):
                inset = 0.1 + 0.02 * (2 * n + (angle > 0))
                out.append(box((8 - wide, y - high, near + inset), (8 + wide, y + high, far - inset),
                               {ALL: flat_swatch(GOLD, 4, 1)}, (angle, hub, "z") if angle else None))
        # the legs of this side, outside the rim
        leg = near - 0.75 if i == 0 else far
        for angle in (22.5, -22.5):
            out.append(box((7.4, 4.4, leg + 0.01 * angle / 22.5), (8.6, y + 0.4, leg + 0.75 + 0.01 * angle / 22.5),
                           {ALL: "steel"}, (angle, hub, "z")))
    out.append(box((7, y - 1, z - 2.75), (9, y + 1, z + 2.75), {("north", "south"): flat_swatch(BUTTON),
                                                              ("west", "east", "up", "down"): "steel"}, shade=False))
    # the cabins hang between the rims, upright
    colours = (RED, ORANGE, GOLD, TEAL, BLUE, PURPLE, RED, TEAL)
    across = r - 0.2
    slant = across * 0.7071
    places = ((0, across), (slant, slant), (across, 0), (slant, -slant), (0, -across), (-slant, -slant), (-across, 0),
              (-slant, slant))
    for colour, (dx, dy) in zip(colours, places):
        cx, cy = 8 + dx, y + dy - 0.3
        out += [flat_bit((cx - 0.9, cy - 1, z - 1.2), (cx + 0.9, cy, z + 1.2), colour),
                flat_bit((cx - 0.75, cy, z - 1.05), (cx + 0.75, cy + 0.6, z + 1.05), GLASS_PANE, faces=SIDES),
                flat_bit((cx - 0.95, cy + 0.6, z - 1.25), (cx + 0.95, cy + 1, z + 1.25), CREAM)]
    return flat_base("sky_wheel", out)


def drop_tower():
    """A lattice mast with a beacon, and a carriage with a row of seats on each side."""
    x, z = 8, 10.25
    out = [box((x - 2.75, 5, z - 2.75), (x + 2.75, 6, z + 2.75), {SIDES: cut(HAZARD, 5, 1), "up": "body"})]
    out += [box((x + dx, 6, z + dz), (x + dx + 1, 17, z + dz + 1), {SIDES: "steel"})
            for dx in (-1.75, 0.75) for dz in (-1.75, 0.75)]
    out.append(box((x - 1.25, 6, z - 1.25), (x + 1.25, 17, z + 1.25), {SIDES: ("mast", [0, 0, 2.5, 11])}))
    # the magnet fins that catch the carriage
    for dx, dz in ((-2.5, -0.25), (2, -0.25), (-0.25, -2.5), (-0.25, 2)):
        out.append(flat_bit((x + dx, 6, z + dz), (x + dx + 0.5, 8.5, z + dz + 0.5), COPPER_FIN))
    # the carriage: its collar, a bench, a back and a shoulder bar on each side
    out.append(box((x - 2.25, 9.5, z - 2.25), (x + 2.25, 12, z + 2.25), {SIDES: ("mast", [12, 0, 16, 2.5]),
                                                                      ("up", "down"): "body"}))
    out.append(box((x - 2.5, 12, z - 2.5), (x + 2.5, 12.6, z + 2.5), {SIDES: cut(LAMP_ON, 4, 0.6), ("up", "down"): "body"},
                   shade=False))
    for side in range(4):
        for i in range(3):
            along = (i - 1) * 1.55
            for (low, high, a, b, half), colour in (((9, 9.5, 2.25, 4, 0.6), ORANGE), ((9.5, 11.75, 2.25, 2.9, 0.6), RED),
                                                    ((10.5, 11.25, 2.9, 3.6, 0.35), GOLD)):
                sign = 1 if side % 2 else -1
                near, far = sorted((sign * a, sign * b))
                if side < 2:
                    f, t = (x + along - half, low, z + near), (x + along + half, high, z + far)
                else:
                    f, t = (x + near, low, z + along - half), (x + far, high, z + along + half)
                out.append(flat_bit(f, t, colour))
    # the head: pulleys and the beacon
    out += [box((x - 2, 16.5, z - 2), (x + 2, 17.5, z + 2), {SIDES: cut(HAZARD, 4, 1), ("up", "down"): "body"}),
            box((x - 0.75, 17.5, z - 0.75), (x + 0.75, 19, z + 0.75), {ALL: cut(STOP_ON, 2, 2)}, shade=False)]
    return flat_base("drop_tower", out, mast="drop_tower_mast")


def star_flyer():
    """A slim mast with a lit crown, and pairs of chairs that fly out on their chains."""
    x, z = 8, 9.75
    out = [box((x - 2, 5, z - 2), (x + 2, 6, z + 2), {SIDES: cut(DARK_EDGE, 4, 1), "up": "body"}),
           box((x - 1, 6, z - 1), (x + 1, 15, z + 1), {SIDES: ("mast", [4, 0, 6, 9])}),
           # the head and its arms
           box((x - 1.75, 12, z - 1.75), (x + 1.75, 13.75, z + 1.75), {SIDES: ("mast", [8, 0, 11.5, 1.75]),
                                                                    ("up", "down"): "body"}, shade=False),
           flat_bit((x - 3.25, 13, z - 1.9), (x + 3.25, 13.5, z + 1.9), PURPLE),
           flat_bit((x - 1.9, 12.98, z - 3.25), (x + 1.9, 13.48, z + 3.25), PURPLE),
           # the star on top, eight points of two squares
           box((x - 1.6, 14.75, z - 1.6), (x + 1.6, 15.4, z + 1.6), {ALL: flat_swatch(BULBS, 3, 1)}, shade=False),
           box((x - 1.6, 14.74, z - 1.6), (x + 1.6, 15.39, z + 1.6), {ALL: flat_swatch(BULBS, 3, 1)}, (45, (x, 15, z), "y"),
               shade=False),
           box((x - 0.5, 15.4, z - 0.5), (x + 0.5, 17, z + 0.5), {ALL: cut(LAMP_ON, 1, 1)}, shade=False)]
    long = 4.75
    seats = iter((RED, TEAL, GOLD, BLUE, ORANGE, PURPLE, TEAL, RED))
    for axis, sign in (("z", 1), ("z", -1), ("x", 1), ("x", -1)):
        for along in (-1.4, 1.4):
            colour = next(seats)
            arm = 3 * sign
            if axis == "z":            # hangs beside the mast along x
                hook = (x + arm, 13.1, z + along)
                turn = (45 * sign, hook, "z")
            else:                      # hangs before and behind it
                hook = (x + along, 13.1, z + arm)
                turn = (-45 * sign, hook, "x")
            hx, hy, hz = hook
            wide, deep = (0.8, 0.55) if axis == "x" else (0.55, 0.8)
            for c in (-0.55, 0.55):
                cx, cz = (hx + c, hz) if axis == "x" else (hx, hz + c)
                out.append(box((cx - 0.14, hy - long, cz - 0.14), (cx + 0.14, hy, cz + 0.14), {SIDES: flat_swatch(CHAIN)},
                               turn))
            out.append(flat_bit((hx - wide, hy - long - 0.6, hz - deep), (hx + wide, hy - long, hz + deep), colour, turn))
            back = 0.35 * sign
            if axis == "x":
                f, t = (hx - wide, hy - long, hz + back - 0.2), (hx + wide, hy - long + 1.1, hz + back + 0.2)
            else:
                f, t = (hx + back - 0.2, hy - long, hz - deep), (hx + back + 0.2, hy - long + 1.1, hz + deep)
            out.append(flat_bit(f, t, colour, turn))
    return flat_base("star_flyer", out, mast="drop_tower_mast")


def round_box(x, z, radius, low, high, faces):
    """Three boxes that make an eight-sided disc."""
    a, b = radius, radius * 0.4142
    c = radius * 0.7071
    return [box((x - a, low, z - b), (x + a, high, z + b), faces), box((x - b, low, z - a), (x + b, high, z + a), faces),
            box((x - c, low + 0.01, z - c), (x + c, high - 0.01, z + c), faces)]


def carousel():
    """A round floor, a mirrored middle, mounts on brass poles and a striped canopy."""
    x, z = 8, 9.75
    out = round_box(x, z, 5.75, 5, 5.75, {SIDES: flat_swatch(GOLD, 4, 0.75), "up": "floor"})
    out += [box((x - 1.5, 5.75, z - 1.5), (x + 1.5, 12, z + 1.5), {SIDES: flat_swatch(MIRROR)}),
            flat_bit((x - 1.75, 5.75, z - 1.75), (x + 1.75, 6.5, z + 1.75), RED),
            flat_bit((x - 1.75, 11, z - 1.75), (x + 1.75, 12, z + 1.75), GOLD)]
    places = ((4, 0, BLUE), (-4, 0, RED), (0, 4, TEAL), (0, -4, PURPLE), (2.9, 2.9, ORANGE), (-2.9, -2.9, WHITE),
              (2.9, -2.9, RED), (-2.9, 2.9, GOLD))
    for i, (dx, dz, colour) in enumerate(places):
        px, pz, up = x + dx, z + dz, 7 + 0.9 * (i % 2)
        out.append(flat_bit((px - 0.2, 5.75, pz - 0.2), (px + 0.2, 12, pz + 0.2), GOLD, faces=SIDES))
        # a mount looks the way it goes round: a body, a nose and a tail
        ahead = (0, 1 if dx > 0 else -1) if abs(dx) >= abs(dz) else (-1 if dz > 0 else 1, 0)
        ax, az = ahead
        half = (1.1 if ax else 0.5, 1.1 if az else 0.5)
        out.append(flat_bit((px - half[0], up, pz - half[1]), (px + half[0], up + 0.9, pz + half[1]), colour))
        for far, low, high, swatch in ((1.2, 0.5, 1.7, CREAM), (-1.2, 0.3, 1.1, GOLD)):
            cx, cz = px + ax * far, pz + az * far
            out.append(flat_bit((cx - 0.35, up + low, cz - 0.35), (cx + 0.35, up + high, cz + 0.35), swatch))
    # the canopy: a rim of bulbs, then smaller and smaller
    out += round_box(x, z, 6, 12, 13, {SIDES: flat_swatch(BULBS, 4, 1), ("up", "down"): "canopy"})
    for radius, low in ((5, 13), (3.5, 14), (2, 15)):
        out += round_box(x, z, radius, low, low + 1, {SIDES: flat_swatch(RED if low % 2 else CREAM, 4, 1), "up": "canopy"})
    out += [box((x - 0.4, 16, z - 0.4), (x + 0.4, 17.25, z + 0.4), {ALL: cut(LAMP_ON, 1, 1)}, shade=False)]
    return flat_base("carousel", out, canopy="carousel_canopy", floor="carousel_floor")


DYES = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
        "blue", "brown", "green", "red", "black")


def show_light_glass(dye, powered):
    lens = "%s:block/show_light_lens_%s%s" % (NS, dye, "_on" if powered else "")
    return {"parent": NS + ":block/show_light", "textures": {"particle": NS + ":block/park_body", "lens": lens}}


PARK_MODELS = {
    "entrance_gate": entrance_gate(False),
    "entrance_gate_open": entrance_gate(True),
    "exit_gate": exit_gate(False),
    "exit_gate_open": exit_gate(True),
    "queue_fence_post": park(queue_post(), "park_steel"),
    "queue_fence_side": park(rope(12) + rope(6.5), "park_steel", rope="queue_fence_rope"),
    "queue_fence_inventory": queue_inventory(),
    "ride_sign": ride_sign(),
    "track_sensor": track_sensor(False),
    "track_sensor_on": track_sensor(True),
    "ride_camera": ride_camera(False),
    "ride_camera_on": ride_camera(True),
    "photo_booth": photo_booth(),
    "fog_jet": fog_jet(False),
    "fog_jet_on": fog_jet(True),
    "flame_jet": flame_jet(False),
    "flame_jet_on": flame_jet(True),
    "confetti_cannon": confetti_cannon(False),
    "confetti_cannon_on": confetti_cannon(True),
    "show_light": show_light(),
    **{"show_light_%s%s" % (dye, "_on" if on else ""): show_light_glass(dye, on) for dye in DYES for on in (False, True)},
    "ride_speaker": ride_speaker(False),
    "ride_speaker_on": ride_speaker(True),
    "sky_wheel": sky_wheel(),
    "drop_tower": drop_tower(),
    "star_flyer": star_flyer(),
    "carousel": carousel(),
}


BLOCK_MODELS = {
    "track_node": node(4, 3, "track_node"),
    "track_node_linked": node(3, 2, "track_node_linked"),
    "control_desk": control_desk(False),
    "control_desk_powered": control_desk(True),
    "power_inlet": power_inlet(False),
    "power_inlet_lit": power_inlet(True),
    "ride_generator": ride_generator(False),
    "ride_generator_lit": ride_generator(True),
    "ride_designer": ride_designer(),
    "steel_support": steel_support(),
    # A support of a ride is drawn with the ride: only its particles come from here.
    "steel_support_ride": {"textures": {"particle": NS + ":block/steel_support"}},
    "timber_support": timber_support(),
    "timber_support_ride": {"textures": {"particle": NS + ":block/timber_support"}},
    # Drawn by the ride, not as a block: only the particles of a broken piece use this.
    "track_piece": {"textures": {"particle": NS + ":block/track_piece"}},
    **PARK_MODELS,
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


# How to turn a model that points up, for each of the six ways: (x, y).
SIX = {"up": (0, 0), "down": (180, 0), "north": (90, 0), "south": (90, 180), "west": (90, 270), "east": (90, 90)}


def pointed(name, x, y):
    ref = {"model": "%s:block/%s" % (NS, name)}
    ref.update({axis: angle for axis, angle in (("x", x), ("y", y)) if angle})
    return ref


def effect(name):
    """A show effect: six ways, resting and set off. Properties that change nothing to look at are left out."""
    return {"variants": {"facing=%s,powered=%s" % (way, on): pointed(model_name, x, y)
                         for way, (x, y) in SIX.items() for on, model_name in (("false", name), ("true", name + "_on"))}}


def light_states():
    return {"variants": {"color=%s,facing=%s,powered=%s" % (dye, way, on): pointed("show_light_" + dye + end, x, y)
                         for dye in DYES for way, (x, y) in SIX.items() for on, end in (("false", ""), ("true", "_on"))}}


def faced(name):
    return {"variants": {"facing=" + facing: pointed(name, 0, y) for facing, y in Y.items()}}


def fence_states():
    """A post, and a pair of ropes towards every neighbour."""
    parts = [{"apply": pointed("queue_fence_post", 0, 0)}]
    parts += [{"when": {side: "true"}, "apply": pointed("queue_fence_side", 0, y)} for side, y in Y.items()]
    return {"multipart": parts}


BLOCKSTATES = {
    "track_node": {"variants": {"linked=false": {"model": NS + ":block/track_node"},
                                "linked=true": {"model": NS + ":block/track_node_linked"}}},
    "track_piece": {"variants": {"": {"model": NS + ":block/track_piece"}}},
    "power_inlet": turned("power_inlet", "power_inlet_lit", "lit"),
    "ride_generator": turned("ride_generator", "ride_generator_lit", "lit"),
    "control_desk": turned("control_desk", "control_desk_powered", "powered"),
    "ride_designer": faced("ride_designer"),
    "entrance_gate": turned("entrance_gate", "entrance_gate_open", "open"),
    "exit_gate": turned("exit_gate", "exit_gate_open", "open"),
    "queue_fence": fence_states(),
    "ride_sign": faced("ride_sign"),
    "track_sensor": turned("track_sensor", "track_sensor_on", "powered"),
    "ride_camera": turned("ride_camera", "ride_camera_on", "powered"),
    "photo_booth": faced("photo_booth"),
    **{name: effect(name) for name in ("fog_jet", "flame_jet", "confetti_cannon", "ride_speaker")},
    "show_light": light_states(),
    **{name: faced(name) for name in FLATS},
    **{post: {"variants": {"ride=false": {"model": "%s:block/%s" % (NS, post)},
                           "ride=true": {"model": "%s:block/%s_ride" % (NS, post)}}}
       for post in ("steel_support", "timber_support")},
}

# A node is small: its item fills the slot and the hand as other blocks do.
# Blocks whose item shows another model than the block's plain one.
ITEM_LOOKS = {"queue_fence": "queue_fence_inventory"}

NODE_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
}

# What a block drops. A piece of track is of steel here; its block swaps that for the track its ride is made of.
LOOT = {
    "track_node": "track_node",
    "track_piece": "steel_track",
    "power_inlet": "power_inlet",
    "ride_generator": "ride_generator",
    "control_desk": "control_desk",
    "ride_designer": "ride_designer",
    "steel_support": "steel_support",
    "timber_support": "timber_support",
    **{name: name for name in ("entrance_gate", "exit_gate", "queue_fence", "ride_sign", "track_sensor", "ride_camera",
                               "photo_booth", "fog_jet", "flame_jet", "confetti_cannon", "show_light", "ride_speaker", *FLATS)},
}

IRON = "minecraft:iron_ingot"
NUGGET = "minecraft:iron_nugget"
WOOL = "#minecraft:wool"
PLANKS = "#minecraft:planks"
ALLOY = "#c:ingots/nero_alloy"
STARSTEEL = "#c:ingots/starsteel"

# One recipe for each craftable id: (count, category, pattern, key). A steel or wooden ride takes vanilla materials only:
# four iron ingots make sixteen Steel Track. The later families take Neroland Core's metals, and nothing is locked.
RECIPES = {
    "steel_track": (16, "misc", ["I I", "SSS", "I I"], {"I": IRON, "S": "minecraft:stick"}),
    "timber_track": (16, "misc", ["N N", "PPP", "N N"], {"N": NUGGET, "P": PLANKS}),
    "alloy_track": (16, "misc", ["A I", "SSS", "I A"], {"A": ALLOY, "I": IRON, "S": "minecraft:stick"}),
    "starsteel_track": (16, "misc", ["T I", "RAR", "I T"],
                        {"T": STARSTEEL, "A": ALLOY, "I": IRON, "R": "minecraft:redstone"}),
    "track_node": (4, "misc", [" I ", "IRI", " I "], {"I": IRON, "R": "minecraft:redstone"}),
    "track_wrench": (1, "equipment", ["I I", " I ", " S "], {"I": IRON, "S": "minecraft:stick"}),
    "mine_train_car": (1, "misc", ["PWP", "IPI", "N N"], {"P": PLANKS, "W": WOOL, "I": IRON, "N": NUGGET}),
    "timber_car": (1, "misc", ["GWG", "PPP", "N N"],
                   {"G": "minecraft:gold_nugget", "W": WOOL, "P": PLANKS, "N": NUGGET}),
    "steel_car": (1, "misc", ["IWI", "III", "N N"], {"I": IRON, "W": WOOL, "N": NUGGET}),
    "spinner_car": (1, "misc", ["IWI", "ICI", "N N"], {"I": IRON, "W": WOOL, "C": "minecraft:compass", "N": NUGGET}),
    "inverted_car": (1, "misc", ["N N", "AIA", "WAW"], {"A": ALLOY, "I": IRON, "W": WOOL, "N": NUGGET}),
    "wing_car": (1, "misc", ["WAW", "AIA", "N N"], {"A": ALLOY, "I": IRON, "W": WOOL, "N": NUGGET}),
    "single_rail_car": (1, "misc", [" W ", "AIA", " N "], {"A": ALLOY, "I": IRON, "W": WOOL, "N": NUGGET}),
    "mag_car": (1, "misc", ["PWP", "TRT", "N N"],
                {"P": "nerolandcore:plasma_glass", "W": WOOL, "T": STARSTEEL, "R": "minecraft:redstone_block",
                 "N": NUGGET}),
    "power_inlet": (1, "redstone", ["ICI", "CRC", "ICI"],
                    {"I": IRON, "C": "minecraft:copper_ingot", "R": "minecraft:redstone_block"}),
    "ride_generator": (1, "redstone", ["III", "IFI", "CRC"],
                       {"I": IRON, "F": "minecraft:furnace", "C": "minecraft:copper_ingot", "R": "minecraft:redstone"}),
    "control_desk": (1, "redstone", ["LGB", "IRI", "I I"],
                     {"L": "minecraft:lever", "G": "minecraft:glass_pane", "B": "minecraft:stone_button", "I": IRON,
                      "R": "minecraft:redstone"}),
    "ride_designer": (1, "redstone", ["PGP", "IRI", "ICI"],
                      {"P": "minecraft:paper", "G": "minecraft:glass_pane", "I": IRON, "R": "minecraft:redstone",
                       "C": "minecraft:chest"}),
    "timber_support": (16, "misc", ["SLS", " L ", "SLS"], {"L": "#minecraft:logs", "S": "minecraft:stick"}),
    "steel_support": (16, "misc", ["NIN", " I ", "NIN"], {"I": IRON, "N": NUGGET}),
    "builder_cart": (1, "misc", ["IIP", "CRI", "N N"],
                     {"I": IRON, "P": "minecraft:piston", "C": "minecraft:chest", "R": "minecraft:redstone",
                      "N": NUGGET}),
    # the park
    "entrance_gate": (1, "redstone", ["GRG", "ISI", "I I"],
                      {"G": "minecraft:gold_nugget", "R": "minecraft:redstone", "I": IRON, "S": "minecraft:iron_bars"}),
    "exit_gate": (1, "redstone", ["NRN", "ISI", "I I"],
                  {"N": NUGGET, "R": "minecraft:redstone", "I": IRON, "S": "minecraft:iron_bars"}),
    "queue_fence": (8, "misc", ["ITI", "I I"], {"I": IRON, "T": "minecraft:string"}),
    "ride_sign": (1, "misc", ["IGI", "IRI", "N N"],
                  {"I": IRON, "G": "minecraft:glowstone_dust", "R": "minecraft:redstone", "N": NUGGET}),
    "track_sensor": (1, "redstone", ["GRG", " I ", "NIN"],
                     {"G": "minecraft:glass_pane", "R": "minecraft:redstone", "I": IRON, "N": NUGGET}),
    "ride_camera": (1, "redstone", [" G ", "IPI", "N N"],
                    {"G": "minecraft:glowstone_dust", "I": IRON, "P": "minecraft:glass_pane", "N": NUGGET}),
    "photo_booth": (1, "redstone", ["IGI", "WRP", "III"],
                    {"I": IRON, "G": "minecraft:glowstone_dust", "W": WOOL, "R": "minecraft:redstone",
                     "P": "minecraft:paper"}),
    "fog_jet": (1, "redstone", ["B B", "IWI", "IRI"],
                {"B": "minecraft:iron_bars", "I": IRON, "W": "minecraft:water_bucket", "R": "minecraft:redstone"}),
    "flame_jet": (1, "redstone", ["C C", "IFI", "IRI"],
                  {"C": "minecraft:copper_ingot", "I": IRON, "F": "minecraft:flint_and_steel",
                   "R": "minecraft:redstone"}),
    "confetti_cannon": (1, "redstone", ["P P", "IDI", "IRI"],
                        {"P": "minecraft:paper", "I": IRON, "D": "minecraft:gunpowder", "R": "minecraft:redstone"}),
    "show_light": (1, "redstone", [" P ", "IGI", "IRI"],
                   {"P": "minecraft:glass_pane", "I": IRON, "G": "minecraft:glowstone_dust",
                    "R": "minecraft:redstone"}),
    "ride_speaker": (1, "redstone", ["PWP", "PNP", "PRP"],
                     {"P": PLANKS, "W": WOOL, "N": "minecraft:note_block", "R": "minecraft:redstone"}),
    # the flat rides: the Carousel from the first iron and copper, the Sky Wheel a little later, then the tall ones
    "carousel": (1, "redstone", ["WGW", "CNC", "IRI"],
                 {"W": WOOL, "G": "minecraft:gold_ingot", "C": "minecraft:copper_ingot", "N": "minecraft:note_block",
                  "I": IRON, "R": "minecraft:redstone"}),
    "sky_wheel": (1, "redstone", ["GPG", "PCP", "IRI"],
                  {"G": "minecraft:glowstone_dust", "P": "minecraft:glass_pane", "C": "minecraft:copper_block", "I": IRON,
                   "R": "minecraft:redstone_block"}),
    "star_flyer": (1, "redstone", ["LGL", "CAC", "IRI"],
                   {"L": "minecraft:lead", "G": "minecraft:glowstone_dust", "A": ALLOY, "C": "minecraft:copper_ingot",
                    "I": IRON, "R": "minecraft:redstone_block"}),
    "drop_tower": (1, "redstone", ["PLP", "CAC", "IRI"],
                   {"P": "minecraft:piston", "L": "minecraft:redstone_lamp", "A": ALLOY, "C": "minecraft:copper_block",
                    "I": IRON, "R": "minecraft:redstone_block"}),
    "ride_blueprint": (1, "misc", [" P ", "PBP", " P "], {"P": "minecraft:paper", "B": "minecraft:blue_dye"}),
}

# The tool that takes each block up fastest.
MINEABLE = {
    "pickaxe": ["track_node", "track_piece", "power_inlet", "ride_generator", "control_desk", "ride_designer",
                "steel_support", "entrance_gate", "exit_gate", "queue_fence", "ride_sign", "track_sensor", "ride_camera",
                "photo_booth", "fog_jet", "flame_jet", "confetti_cannon", "show_light", "ride_speaker", *FLATS],
    "axe": ["timber_support"],
}

# Neroland Core's item highlight groups.
HIGHLIGHT = {
    "tools": ["track_wrench", "builder_cart", "ride_blueprint"],
    "materials": ["track_node", "timber_track", "steel_track", "alloy_track", "starsteel_track", "timber_support",
                  "steel_support", "mine_train_car", "timber_car", "steel_car", "spinner_car", "inverted_car", "wing_car",
                  "single_rail_car", "mag_car", "queue_fence", "ride_photo"],
    "machines": ["power_inlet", "ride_generator", "control_desk", "ride_designer", "entrance_gate", "exit_gate",
                 "ride_sign", "track_sensor", "ride_camera", "photo_booth", "fog_jet", "flame_jet", "confetti_cannon",
                 "show_light", "ride_speaker", *FLATS],
}

# Mobs that ride: guests walk to the platform by themselves, passengers have to be brought. None is wider than one
# block or taller than two. A name with a namespace does not exist everywhere: it is another mod's, or newer than the
# oldest Minecraft line.
MOBS = {
    "guests": ["villager", "wandering_trader", "nerocolonies:colonist"],
    "passengers": ["pig", "sheep", "chicken", "cow", "mooshroom", "goat", "wolf", "cat", "ocelot", "fox", "rabbit",
                   "frog", "minecraft:armadillo"],
}
