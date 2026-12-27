#!/usr/bin/env python3
"""Write every generated asset and data file of NeroCoasters from ``tools/content.py``.

Standard library only. Deterministic: the same bytes on every run.

Usage, from the repo root:
    python3 tools/gen_resources.py            # write the files
    python3 tools/gen_resources.py --check    # exit 1 if a file is missing, stale or orphaned

What it writes, under ``common/src/main/resources``:
    assets/nerocoasters/blockstates, models/block, models/item, items (the item definitions of 1.21.4 and newer)
    data/nerocoasters/loot_table/blocks   the format before Minecraft 26.3
    data/nerocoasters/recipe, advancement/recipes (the recipe book unlocks)
    data/minecraft/tags/block/mineable and fences, data/neroland/tags/item/highlight
    data/nerocoasters/tags/entity_type    the mobs that ride along
and under ``common/src/main/resources-26.3`` the loot tables in the format of 26.3 and newer.

Recipes are written in the 1.21.2 form; the shared build plugin rewrites them, the unlocks and the folder names
for the older lines.
"""

import argparse
import json
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

import content  # noqa: E402

NS = content.NS
BASE = REPO / "common" / "src" / "main" / "resources"
NEW = REPO / "common" / "src" / "main" / "resources-26.3"
ASSETS = BASE / "assets" / NS
DATA = BASE / "data" / NS

# What unlocks each recipe in the recipe book: the first thing a player holds on the way to it.
UNLOCKED_BY = {
    "steel_track": "minecraft:iron_ingot",
    "track_node": "minecraft:iron_ingot",
    "track_wrench": "minecraft:iron_ingot",
    "timber_track": "#minecraft:planks",
    "alloy_track": "#c:ingots/nero_alloy",
    "starsteel_track": "#c:ingots/starsteel",
    "steel_car": NS + ":steel_track",
    "mine_train_car": NS + ":timber_track",
    "timber_car": NS + ":timber_track",
    "spinner_car": NS + ":steel_track",
    "inverted_car": NS + ":alloy_track",
    "wing_car": NS + ":alloy_track",
    "single_rail_car": NS + ":alloy_track",
    "mag_car": NS + ":starsteel_track",
    "timber_support": NS + ":timber_track",
    "power_inlet": NS + ":steel_track",
    "ride_generator": NS + ":steel_track",
    "control_desk": NS + ":steel_track",
    "ride_designer": NS + ":steel_track",
    "steel_support": "minecraft:iron_ingot",
    "builder_cart": NS + ":steel_track",
    "entrance_gate": NS + ":control_desk",
    "exit_gate": NS + ":control_desk",
    "queue_fence": "minecraft:iron_ingot",
    "ride_sign": NS + ":control_desk",
    "track_sensor": NS + ":control_desk",
    "ride_camera": NS + ":control_desk",
    "photo_booth": NS + ":ride_camera",
    "fog_jet": NS + ":track_sensor",
    "flame_jet": NS + ":track_sensor",
    "confetti_cannon": NS + ":track_sensor",
    "show_light": NS + ":track_sensor",
    "ride_speaker": NS + ":track_sensor",
    "ride_blueprint": NS + ":ride_designer",
    "carousel": "minecraft:copper_ingot",
    "sky_wheel": NS + ":control_desk",
    "star_flyer": NS + ":control_desk",
    "drop_tower": NS + ":control_desk",
}

# Folders this script owns: a file in one of them that it did not write is an orphan.
OWNED = [ASSETS / "blockstates", ASSETS / "models" / "block", ASSETS / "models" / "item", ASSETS / "items",
         DATA / "loot_table", DATA / "recipe", DATA / "advancement" / "recipes",
         DATA / "tags" / "entity_type", NEW / "data" / NS / "loot_table"]


def ref(kind, name):
    return "%s:%s/%s" % (NS, kind, name)


def item_models():
    out = {}
    for block, item in content.BLOCKS.items():
        if item is None:
            continue
        model = {"parent": ref("block", content.ITEM_LOOKS.get(block, block))}
        if block == "track_node":
            model["display"] = content.NODE_DISPLAY
        out[item] = model
    for item in content.ITEMS:
        parent = "minecraft:item/handheld" if item == "track_wrench" else "minecraft:item/generated"
        out[item] = {"parent": parent, "textures": {"layer0": ref("item", item)}}
    return out


def loot(block, drop):
    pool = {"condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": NS + ":" + drop}], "rolls": 1}
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": "%s:blocks/%s" % (NS, block)}


def legacy_loot(block, drop):
    """The same table in the format before Minecraft 26.3: a list of conditions and float rolls."""
    pool = {"conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": NS + ":" + drop}], "rolls": 1.0}
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": "%s:blocks/%s" % (NS, block)}


def recipe(name):
    count, category, pattern, key = content.RECIPES[name]
    used = set("".join(pattern)) - {" "}
    if used != set(key) or len(set(map(len, pattern))) != 1:
        raise SystemExit("%s: the pattern and the key do not agree" % name)
    return {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": key,
            "result": {"id": NS + ":" + name, "count": count}}


def unlock(name):
    return {"parent": "minecraft:recipes/root",
            "criteria": {"has_ingredient": {"conditions": {"items": [{"items": UNLOCKED_BY[name]}]},
                                            "trigger": "minecraft:inventory_changed"}},
            "requirements": [["has_ingredient"]],
            "rewards": {"recipes": [NS + ":" + name]}}


def tag(ids):
    return {"replace": False, "values": [NS + ":" + i for i in ids]}


def mobs(names):
    """An entity type tag. A name with a namespace is left out quietly where it does not exist."""
    return {"replace": False, "values": ["minecraft:" + name if ":" not in name else {"id": name, "required": False}
                                         for name in names]}


def expected():
    files = {}
    for name, state in content.BLOCKSTATES.items():
        files[ASSETS / "blockstates" / (name + ".json")] = state
    for name, model in content.BLOCK_MODELS.items():
        files[ASSETS / "models" / "block" / (name + ".json")] = model
    for name, model in item_models().items():
        files[ASSETS / "models" / "item" / (name + ".json")] = model
        files[ASSETS / "items" / (name + ".json")] = {"model": {"type": "minecraft:model", "model": ref("item", name)}}
    for block, drop in content.LOOT.items():
        files[DATA / "loot_table" / "blocks" / (block + ".json")] = legacy_loot(block, drop)
        files[NEW / "data" / NS / "loot_table" / "blocks" / (block + ".json")] = loot(block, drop)
    for name in content.RECIPES:
        category = content.RECIPES[name][1]
        files[DATA / "recipe" / (name + ".json")] = recipe(name)
        files[DATA / "advancement" / "recipes" / category / (name + ".json")] = unlock(name)
    for tool, ids in content.MINEABLE.items():
        files[BASE / "data" / "minecraft" / "tags" / "block" / "mineable" / (tool + ".json")] = tag(ids)
    for group, ids in content.HIGHLIGHT.items():
        files[BASE / "data" / "neroland" / "tags" / "item" / "highlight" / (group + ".json")] = tag(ids)
    for kind in ("block", "item"):               # what makes queue posts join up, and keeps mobs from jumping them
        files[BASE / "data" / "minecraft" / "tags" / kind / "fences.json"] = tag(["queue_fence"])
    for name, ids in content.MOBS.items():
        files[DATA / "tags" / "entity_type" / (name + ".json")] = mobs(ids)
    return {path: json.dumps(value, indent=2) + "\n" for path, value in files.items()}


def verify():
    """The content table has to agree with itself before anything is written."""
    items = [i for i in content.BLOCKS.values() if i] + content.ITEMS
    if sorted(items) != sorted(content.ITEM_ORDER):
        raise SystemExit("ITEM_ORDER does not list every item once")
    if set(content.LOOT) != set(content.BLOCKS) or set(content.BLOCKSTATES) != set(content.BLOCKS):
        raise SystemExit("every block needs a blockstate and a loot table")
    if sorted(i for ids in content.HIGHLIGHT.values() for i in ids) != sorted(items):
        raise SystemExit("every item needs one highlight group")
    crafted = set(items) - set(content.UNCRAFTED)
    if set(content.RECIPES) != crafted or set(UNLOCKED_BY) != crafted:
        raise SystemExit("every item needs a recipe and an unlock, and what is never crafted has neither")
    grids = {}
    for name, (_, _, pattern, key) in content.RECIPES.items():
        grid = tuple(tuple(key.get(ch, "") for ch in row) for row in pattern)
        if grid in grids:
            raise SystemExit("%s and %s are crafted the same way" % (name, grids[grid]))
        grids[grid] = name


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    args = parser.parse_args()
    verify()
    files = expected()
    problems = []
    for path, text in files.items():
        if path.exists() and path.read_text(encoding="utf-8") == text:
            continue
        if args.check:
            problems.append(("STALE   " if path.exists() else "MISSING ") + path.relative_to(REPO).as_posix())
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding="utf-8", newline="\n")
    for folder in OWNED:
        for path in sorted(folder.rglob("*.json")) if folder.is_dir() else []:
            if path not in files:
                problems.append("ORPHAN  " + path.relative_to(REPO).as_posix())
    for line in problems:
        print(line)
    print("%d files: %s" % (len(files), "FAILED" if problems else "ok"))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
