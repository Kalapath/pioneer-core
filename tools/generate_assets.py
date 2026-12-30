#!/usr/bin/env python3
"""Generates every texture, model, recipe, loot table and worldgen file of the mod.

Run from the repository root:  python3 tools/generate_assets.py
Needs Pillow. The output in src/main/resources is committed, so this only has to run after edits here.
"""
import gzip
import json
import random
import shutil
import struct
import zlib
from pathlib import Path

from PIL import Image, ImageDraw

ID = "pioneercore"
RES = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS = RES / "assets" / ID
DATA = RES / "data" / ID


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# --- Textures ---------------------------------------------------------------------------------

STEEL = (92, 101, 115)
STEEL_DARK = (58, 65, 77)
STEEL_LIGHT = (134, 145, 161)
TEAL = (47, 181, 165)
AMBER = (240, 176, 62)
DARK = (28, 31, 38)
GLOW = (255, 208, 110)


def shade(color, amount):
    return tuple(max(0, min(255, c + amount)) for c in color)


def noisy(draw, rng, box, color, spread=5):
    for x in range(box[0], box[2] + 1):
        for y in range(box[1], box[3] + 1):
            draw.point((x, y), shade(color, rng.randint(-spread, spread)))


def save(name, image):
    path = ASSETS / "textures" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def panel(name, body=STEEL, stripe=None):
    """A bevelled, riveted metal plate; the base of every machine face."""
    rng = random.Random(zlib.crc32(name.encode()))
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    noisy(draw, rng, (0, 0, 15, 15), body)
    draw.line((0, 0, 15, 0), STEEL_LIGHT)
    draw.line((0, 0, 0, 15), STEEL_LIGHT)
    draw.line((0, 15, 15, 15), STEEL_DARK)
    draw.line((15, 0, 15, 15), STEEL_DARK)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        draw.point((x, y), STEEL_DARK)
    if stripe:
        draw.rectangle((1, 11, 14, 11), stripe)
    return image, draw


def machine_faces(name, front, active_front, stripe):
    for suffix, paint in (("front", front), ("front_active", active_front)):
        image, draw = panel(f"{name}_front", stripe=stripe)
        paint(draw)
        # Output chute: marks the side finished goods come out of.
        draw.rectangle((5, 13, 10, 15), DARK)
        draw.line((5, 12, 10, 12), AMBER)
        save(f"block/{name}_{suffix}", image)
    image, draw = panel(f"{name}_side", stripe=stripe)
    draw.rectangle((4, 4, 11, 8), STEEL_DARK)
    for y in (5, 7):
        draw.line((5, y, 10, y), DARK)
    save(f"block/{name}_side", image)


def smelter_front(glow):
    def paint(draw):
        draw.ellipse((4, 2, 11, 9), DARK)
        draw.ellipse((5, 3, 10, 8), glow)
        draw.line((7, 3, 8, 8), shade(glow, 40))
    return paint


def fabricator_front(light):
    def paint(draw):
        draw.rectangle((3, 3, 12, 9), DARK)
        draw.rectangle((4, 4, 11, 5), STEEL_LIGHT)
        draw.rectangle((7, 6, 8, 7), STEEL_LIGHT)
        draw.line((4, 8, 11, 8), light)
    return paint


def assembler_front(light):
    def paint(draw):
        draw.rectangle((2, 3, 6, 9), DARK)
        draw.rectangle((9, 3, 13, 9), DARK)
        draw.line((3, 4, 5, 8), STEEL_LIGHT)
        draw.line((12, 4, 10, 8), STEEL_LIGHT)
        draw.rectangle((7, 5, 8, 7), light)
    return paint


def generator_front(light):
    def paint(draw):
        draw.rectangle((3, 3, 12, 9), DARK)
        for x in (4, 6, 8, 10):
            draw.line((x, 4, x, 8), light)
    return paint


def block_textures():
    machine_faces("arc_smelter", smelter_front((74, 46, 40)), smelter_front((255, 140, 50)), (201, 92, 58))
    machine_faces("fabricator", fabricator_front((60, 90, 88)), fabricator_front(TEAL), TEAL)
    machine_faces("assembler", assembler_front((70, 74, 96)), assembler_front((140, 160, 255)), (108, 124, 214))
    machine_faces("combustion_generator", generator_front((84, 62, 44)), generator_front(GLOW), AMBER)

    image, draw = panel("machine_top")
    draw.ellipse((4, 4, 11, 11), STEEL_DARK)
    draw.line((5, 8, 10, 8), STEEL_LIGHT)
    draw.line((8, 5, 8, 10), STEEL_LIGHT)
    save("block/machine_top", image)
    save("block/machine_bottom", panel("machine_bottom", STEEL_DARK)[0])

    image, draw = panel("command_terminal_front", stripe=TEAL)
    draw.rectangle((2, 2, 13, 9), DARK)
    draw.line((4, 4, 9, 4), TEAL)
    draw.line((4, 6, 11, 6), shade(TEAL, -50))
    draw.line((4, 8, 7, 8), AMBER)
    draw.rectangle((4, 13, 11, 14), DARK)
    save("block/command_terminal_front", image)
    image, draw = panel("command_terminal_top")
    draw.rectangle((3, 3, 12, 12), DARK)
    draw.polygon(((7, 4), (8, 4), (11, 10), (4, 10)), TEAL)
    save("block/command_terminal_top", image)

    image, draw = panel("splitter_side", stripe=AMBER)
    draw.rectangle((3, 4, 12, 9), DARK)
    save("block/splitter_side", image)
    image, draw = panel("splitter_top")
    draw.line((7, 2, 7, 13), AMBER, 2)
    draw.line((2, 7, 13, 7), AMBER, 2)
    save("block/splitter_top", image)

    save("block/steel", panel("steel")[0])
    save("block/steel_dark", panel("steel_dark", STEEL_DARK)[0])
    hazard = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            hazard.putpixel((x, y), (*(AMBER if (x + y) % 8 < 4 else DARK), 255))
    save("block/hazard", hazard)

    # Belts scroll one chevron per loop. Texture "up" is the direction of travel.
    for name, chevron, frametime in (("conveyor_top", AMBER, 3), ("fast_conveyor_top", TEAL, 1)):
        strip = Image.new("RGBA", (16, 16 * 8))
        for frame in range(8):
            rng = random.Random(7)
            tile = Image.new("RGBA", (16, 16))
            draw = ImageDraw.Draw(tile)
            noisy(draw, rng, (0, 0, 15, 15), (44, 47, 55), 3)
            for x in range(2, 14):
                rise = min(x - 2, 13 - x)
                for base in (0, 8):
                    draw.point((x, (base + 6 - rise - frame) % 16), chevron)
            draw.rectangle((0, 0, 1, 15), STEEL)
            draw.rectangle((14, 0, 15, 15), STEEL)
            strip.paste(tile, (0, frame * 16))
        save(f"block/{name}", strip)
        write(ASSETS / f"textures/block/{name}.png.mcmeta", {"animation": {"frametime": frametime}})

    for name, ore in (("iron", (214, 166, 134)), ("copper", (222, 118, 72)), ("coal", (34, 34, 38))):
        for richness, veins in (("poor", 5), ("normal", 9), ("rich", 15)):
            rng = random.Random(zlib.crc32(f"{name}{richness}".encode()))
            image = Image.new("RGBA", (16, 16))
            draw = ImageDraw.Draw(image)
            noisy(draw, rng, (0, 0, 15, 15), (104, 102, 108), 10)
            for _ in range(veins):
                x, y = rng.randint(0, 13), rng.randint(0, 13)
                draw.rectangle((x, y, x + 2, y + 1), ore)
                draw.point((x, y), shade(ore, 34))
                draw.point((x + 2, y + 2 if y < 13 else y), shade(ore, -34))
            save(f"block/{name}_deposit_{richness}", image)


def item_textures():
    def item(name, paint):
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        paint(ImageDraw.Draw(image))
        save(f"item/{name}", image)

    iron, copper, steel = (206, 208, 214), (216, 120, 74), (120, 132, 152)

    def plate(color):
        def paint(d):
            d.polygon(((2, 9), (9, 3), (13, 6), (6, 12)), color, shade(color, -70))
            d.line((4, 9, 9, 5), shade(color, 30))
        return paint

    def rod(d):
        for offset, tone in ((0, -50), (1, 20), (2, -20)):
            d.line((2 + offset, 12, 11 + offset, 3), shade(iron, tone))

    def wire(d):
        d.ellipse((3, 3, 12, 12), outline=shade(copper, -50), width=3)
        d.ellipse((4, 4, 11, 11), outline=copper)
        d.line((11, 11, 14, 14), copper)

    def bolts(d):
        for x, y in ((3, 3), (9, 5), (5, 9)):
            d.rectangle((x, y, x + 3, y + 1), shade(iron, 10), shade(iron, -50))
            d.line((x + 1, y + 2, x + 1, y + 4), iron)
            d.line((x + 2, y + 2, x + 2, y + 4), shade(iron, -40))

    def cable(d):
        d.arc((2, 2, 13, 13), 40, 330, (38, 42, 52), 4)
        d.arc((3, 3, 12, 12), 40, 330, (72, 80, 96), 1)
        d.rectangle((11, 3, 13, 5), copper)
        d.rectangle((11, 10, 13, 12), copper)

    def braced(d):
        plate(shade(iron, -30))(d)
        d.line((5, 7, 10, 9), shade(iron, 20))
        for x, y in ((4, 9), (9, 4), (11, 6), (6, 11)):
            d.point((x, y), AMBER)

    def ingot(d):
        d.polygon(((2, 9), (5, 5), (13, 5), (14, 8), (11, 12), (3, 12)), steel, shade(steel, -55))
        d.line((5, 6, 12, 6), shade(steel, 50))
        d.line((4, 8, 11, 8), shade(steel, 20))

    def beam(d):
        d.polygon(((1, 10), (10, 2), (14, 4), (5, 13)), steel, shade(steel, -60))
        d.line((3, 11, 12, 4), shade(steel, -60))
        d.line((3, 9, 10, 3), shade(steel, 50))

    def rotor(d):
        d.ellipse((2, 2, 13, 13), shade(steel, -20), shade(steel, -70))
        d.line((7, 3, 7, 12), copper, 2)
        d.line((3, 7, 12, 7), copper, 2)
        d.ellipse((5, 5, 10, 10), iron, shade(iron, -70))
        d.point((7, 7), DARK)

    def motor(d):
        d.rectangle((3, 4, 11, 12), shade(TEAL, -40), shade(TEAL, -100))
        for x in (5, 7, 9):
            d.line((x, 5, x, 11), TEAL)
        d.rectangle((12, 7, 14, 9), iron)
        d.rectangle((4, 13, 10, 13), DARK)

    def board(d):
        d.rectangle((2, 3, 13, 12), (38, 92, 74), (22, 56, 46))
        d.rectangle((6, 6, 9, 9), DARK)
        for x, y in ((3, 5), (3, 8), (11, 5), (11, 9)):
            d.line((x, y, x + 1, y), AMBER)
        d.line((5, 11, 10, 11), copper)

    def guidance(d):
        d.polygon(((7, 1), (13, 5), (13, 11), (8, 14), (2, 11), (2, 5)), STEEL, STEEL_DARK)
        d.ellipse((4, 4, 11, 11), DARK)
        d.line((7, 5, 7, 10), TEAL)
        d.line((5, 7, 10, 7), TEAL)
        d.point((9, 5), AMBER)

    def scanner(d):
        d.rectangle((4, 1, 12, 9), STEEL, STEEL_DARK)
        d.rectangle((5, 2, 11, 7), DARK)
        d.arc((5, 3, 11, 9), 180, 360, TEAL)
        d.point((8, 5), AMBER)
        d.rectangle((6, 10, 9, 14), STEEL_DARK, DARK)

    for name, paint in {
        "iron_plate": plate(iron), "iron_rod": rod, "copper_wire": wire, "bolts": bolts, "insulated_cable": cable,
        "braced_plate": braced, "steel_ingot": ingot, "steel_beam": beam, "drive_rotor": rotor, "compact_motor": motor,
        "logic_board": board, "guidance_unit": guidance, "deposit_scanner": scanner,
    }.items():
        item(name, paint)
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/{name}"}})


# --- Models and block states ------------------------------------------------------------------

ROTATIONS = {"north": 0, "east": 90, "south": 180, "west": 270}


def tex(name):
    return f"{ID}:block/{name}"


def model(name, content):
    write(ASSETS / f"models/block/{name}.json", content)


def variant(name, rotation=0):
    return {"model": tex(name), "y": rotation} if rotation else {"model": tex(name)}


def item_from_block(name, source=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": tex(source or name)})


def box(start, end, texture, **overrides):
    faces = {side: {"texture": overrides.get(side, texture)} for side in ("north", "east", "south", "west", "up", "down")}
    return {"from": start, "to": end, "faces": faces}


def orientable(name, front, side, top):
    model(name, {"parent": "minecraft:block/orientable_with_bottom", "textures": {
        "front": tex(front), "side": tex(side), "top": tex(top), "bottom": tex("machine_bottom")}})


def facing_only(name):
    write(ASSETS / f"blockstates/{name}.json", {"variants": {f"facing={f}": variant(name, r) for f, r in ROTATIONS.items()}})
    item_from_block(name)


def facing_active(name, active_model):
    write(ASSETS / f"blockstates/{name}.json", {"variants": {
        f"active={str(active).lower()},facing={f}": variant(active_model if active else name, r)
        for active in (False, True) for f, r in ROTATIONS.items()}})
    item_from_block(name)


def block_models():
    for name in ("arc_smelter", "fabricator", "assembler", "combustion_generator"):
        orientable(name, f"{name}_front", f"{name}_side", "machine_top")
        orientable(f"{name}_active", f"{name}_front_active", f"{name}_side", "machine_top")
        facing_active(name, f"{name}_active")
    orientable("command_terminal", "command_terminal_front", "splitter_side", "command_terminal_top")
    facing_only("command_terminal")
    orientable("splitter", "splitter_side", "splitter_side", "splitter_top")
    facing_only("splitter")

    for name in ("conveyor", "fast_conveyor"):
        model(name, {"parent": "minecraft:block/block",
                     "textures": {"belt": tex(f"{name}_top"), "steel": tex("steel_dark"), "particle": tex("steel_dark")},
                     "elements": [box([0, 0, 0], [16, 4, 16], "#steel", up="#belt")]})
        facing_only(name)

    # Four corner posts, open sides, and a hazard lip on the side the top lift unloads through (north).
    model("conveyor_lift", {"parent": "minecraft:block/block",
                            "textures": {"steel": tex("steel"), "dark": tex("steel_dark"), "hazard": tex("hazard"), "particle": tex("steel")},
                            "elements": [
                                box([0, 0, 0], [16, 2, 16], "#dark"),
                                box([0, 2, 0], [2, 16, 2], "#steel"), box([14, 2, 0], [16, 16, 2], "#steel"),
                                box([0, 2, 14], [2, 16, 16], "#steel"), box([14, 2, 14], [16, 16, 16], "#steel"),
                                box([2, 2, 0], [14, 3, 1], "#hazard"),
                                box([2, 14, 14], [14, 16, 16], "#dark"),
                            ]})
    facing_only("conveyor_lift")

    model("deposit_drill", {"parent": "minecraft:block/block",
                            "textures": {"steel": tex("steel"), "dark": tex("steel_dark"), "hazard": tex("hazard"),
                                         "top": tex("machine_top"), "particle": tex("steel")},
                            "elements": [
                                box([0, 0, 0], [3, 10, 3], "#dark"), box([13, 0, 0], [16, 10, 3], "#dark"),
                                box([0, 0, 13], [3, 10, 16], "#dark"), box([13, 0, 13], [16, 10, 16], "#dark"),
                                box([6, 0, 6], [10, 4, 10], "#dark"), box([5, 4, 5], [11, 10, 11], "#steel"),
                                box([0, 10, 0], [16, 16, 16], "#steel", up="#top"),
                                box([4, 3, 0], [12, 10, 2], "#hazard"),
                            ]})
    facing_active("deposit_drill", "deposit_drill")

    model("power_pylon", {"parent": "minecraft:block/block",
                          "textures": {"steel": tex("steel"), "dark": tex("steel_dark"), "hazard": tex("hazard"), "particle": tex("steel")},
                          "elements": [
                              box([4, 0, 4], [12, 3, 12], "#dark"),
                              box([6, 3, 6], [10, 8, 10], "#hazard"),
                              box([7, 8, 7], [9, 30, 9], "#steel"),
                              box([2, 25, 7], [14, 27, 9], "#dark"),
                              box([2, 27, 7], [4, 29, 9], "#steel"), box([12, 27, 7], [14, 29, 9], "#steel"),
                          ],
                          "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -3, 0], "scale": [0.4, 0.4, 0.4]}}})
    facing_only("power_pylon")

    for ore in ("iron", "copper", "coal"):
        name = f"{ore}_deposit"
        for richness in ("poor", "normal", "rich"):
            model(f"{name}_{richness}", {"parent": "minecraft:block/cube_all", "textures": {"all": tex(f"{name}_{richness}")}})
        write(ASSETS / f"blockstates/{name}.json", {"variants": {f"richness={r}": variant(f"{name}_{r}") for r in ("poor", "normal", "rich")}})
        item_from_block(name, f"{name}_normal")


# --- Data: recipes, loot, tags, worldgen ------------------------------------------------------

BREAKABLE = ("command_terminal", "deposit_drill", "arc_smelter", "fabricator", "assembler", "combustion_generator",
             "power_pylon", "conveyor", "fast_conveyor", "conveyor_lift", "splitter")


def full_id(name):
    return name if ":" in name else f"{ID}:{name}"


def shaped(name, count, pattern, **keys):
    write(DATA / f"recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "key": {key: {"item": full_id(value)} for key, value in keys.items()},
        "pattern": pattern, "result": {"count": count, "id": full_id(name)}})


def machining(machine, result, count, inputs, time, power, tier):
    write(DATA / f"recipe/{machine}/{result.split(':')[-1]}.json", {
        "type": f"{ID}:machining", "machine": machine, "tier": tier,
        "inputs": [{"item": full_id(name), "count": n} for name, n in inputs],
        "result": {"id": full_id(result), "count": count}, "time": time, "power": power})


def recipes():
    iron, copper, redstone = "minecraft:iron_ingot", "minecraft:copper_ingot", "minecraft:redstone"
    furnace, coal = "minecraft:furnace", "minecraft:coal"

    # By hand: wasteful, but enough to get the first machines running.
    shaped("iron_plate", 1, ["I", "I"], I=iron)
    shaped("copper_wire", 2, ["C", "C"], C=copper)
    shaped("deposit_scanner", 1, [" C ", "IRI", " I "], C=copper, I=iron, R=redstone)
    shaped("command_terminal", 1, ["PCP", "PRP", "PPP"], P="iron_plate", C=copper, R=redstone)
    shaped("deposit_drill", 1, ["PRP", "PCP", " K "], P="iron_plate", R=redstone, C=copper, K="minecraft:iron_pickaxe")
    shaped("arc_smelter", 1, ["PPP", "PFP", "CRC"], P="iron_plate", F=furnace, C=copper, R=redstone)
    shaped("fabricator", 1, ["PPP", "RTR", "PCP"], P="iron_plate", R=redstone, T="minecraft:crafting_table", C=copper)
    shaped("combustion_generator", 1, ["PFP", "PRP", "CCC"], P="iron_plate", F=furnace, R=redstone, C=copper)
    shaped("power_pylon", 2, [" W ", " I ", " I "], W="copper_wire", I=iron)
    shaped("conveyor", 12, ["PPP", " R "], P="iron_plate", R=redstone)
    shaped("conveyor_lift", 3, ["PCP", "PCP", "PCP"], P="iron_plate", C="conveyor")
    shaped("splitter", 2, [" C ", "CRC", " C "], C="conveyor", R=redstone)
    # From machine-made parts.
    shaped("assembler", 1, ["BPB", "RFR", "BPB"], B="bolts", P="iron_plate", R=redstone, F="fabricator")
    shaped("fast_conveyor", 6, ["CCC", "SMS", "CCC"], C="conveyor", S="steel_beam", M="compact_motor")

    machining("smelter", iron, 1, [("minecraft:raw_iron", 1)], 40, 4, 0)
    machining("smelter", copper, 1, [("minecraft:raw_copper", 1)], 40, 4, 0)
    machining("smelter", "steel_ingot", 1, [(iron, 1), (coal, 1)], 60, 8, 2)

    machining("fabricator", "iron_plate", 1, [(iron, 1)], 40, 4, 0)
    machining("fabricator", "iron_rod", 2, [(iron, 1)], 40, 4, 0)
    machining("fabricator", "copper_wire", 2, [(copper, 1)], 30, 4, 0)
    machining("fabricator", "bolts", 4, [("iron_rod", 1)], 40, 4, 1)
    machining("fabricator", "insulated_cable", 1, [("copper_wire", 2)], 30, 4, 1)
    machining("fabricator", "steel_beam", 1, [("steel_ingot", 2)], 60, 8, 2)

    machining("assembler", "braced_plate", 1, [("iron_plate", 2), ("bolts", 6)], 80, 12, 1)
    machining("assembler", "drive_rotor", 1, [("iron_rod", 3), ("bolts", 12)], 100, 12, 2)
    machining("assembler", "compact_motor", 1, [("drive_rotor", 1), ("insulated_cable", 4)], 120, 15, 3)
    machining("assembler", "logic_board", 1, [("copper_wire", 6), ("minecraft:redstone", 2)], 100, 15, 3)
    machining("assembler", "guidance_unit", 1, [("logic_board", 2), ("steel_beam", 1)], 160, 20, 3)


def loot_and_tags():
    for name in BREAKABLE:
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write(RES / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{ID}:{name}" for name in BREAKABLE]})
    write(RES / "data/c/tags/item/ingots/steel.json", {"values": [f"{ID}:steel_ingot"]})


def worldgen():
    placed = []
    for ore, rarity in (("iron", 30), ("copper", 40), ("coal", 40)):
        name = f"{ore}_deposit"
        write(DATA / f"worldgen/configured_feature/{name}.json", {
            "type": f"{ID}:deposit", "config": {"state": {"Name": f"{ID}:{name}", "Properties": {"richness": "normal"}}}})
        write(DATA / f"worldgen/placed_feature/{name}.json", {
            "feature": f"{ID}:{name}",
            "placement": [{"type": "minecraft:rarity_filter", "chance": rarity}, {"type": "minecraft:in_square"},
                          {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]})
        placed.append(f"{ID}:{name}")
    write(DATA / "neoforge/biome_modifier/add_deposits.json", {
        "type": "neoforge:add_features", "biomes": "#minecraft:is_overworld", "features": placed, "step": "local_modifications"})


# --- Language ---------------------------------------------------------------------------------

def language():
    entries = {"itemGroup.pioneercore": "Pioneer Core"}
    blocks = {
        "command_terminal": ("Command Terminal", "Deliver goods to complete milestones and unlock recipes"),
        "deposit_drill": ("Deposit Drill", "Place on a deposit. Uses 5 kW, unloads through its front"),
        "arc_smelter": ("Arc Smelter", "Smelts ore and alloys. Unloads through its front"),
        "fabricator": ("Fabricator", "Shapes one material into parts. Unloads through its front"),
        "assembler": ("Assembler", "Combines two parts into one. Unloads through its front"),
        "combustion_generator": ("Combustion Generator", "Burns furnace fuel for up to 30 kW"),
        "power_pylon": ("Power Pylon", "Links to pylons within 16 blocks and machines within 8. Use it to reset a blown fuse"),
        "conveyor": ("Conveyor", "Carries 120 items per minute"),
        "fast_conveyor": ("Fast Conveyor", "Carries 300 items per minute"),
        "conveyor_lift": ("Conveyor Lift", "Stack to carry items up. The top one unloads forwards"),
        "splitter": ("Splitter", "Deals items out evenly to its other sides"),
    }
    for name, (title, tooltip) in blocks.items():
        entries[f"block.{ID}.{name}"] = title
        entries[f"block.{ID}.{name}.tooltip"] = tooltip
    entries[f"block.{ID}.deposit.tooltip"] = "Never runs out. Drill it, or chip pieces off with a pickaxe"
    for ore in ("iron", "copper", "coal"):
        entries[f"block.{ID}.{ore}_deposit"] = f"{ore.title()} Deposit"
    for name in ("iron_plate", "iron_rod", "copper_wire", "bolts", "insulated_cable", "braced_plate", "steel_ingot", "steel_beam",
                 "drive_rotor", "compact_motor", "logic_board", "guidance_unit", "deposit_scanner"):
        entries[f"item.{ID}.{name}"] = name.replace("_", " ").title()
    entries[f"item.{ID}.deposit_scanner.tooltip"] = "Use it to find the nearest deposits"
    entries.update({f"richness.{ID}.{r}": r for r in ("poor", "normal", "rich")})
    entries.update({f"direction.{ID}.{key}": text for key, text in {
        "n": "north", "ne": "north-east", "e": "east", "se": "south-east",
        "s": "south", "sw": "south-west", "w": "west", "nw": "north-west"}.items()})
    entries.update({f"milestone.{ID}.{key}": text for key, text in {
        "foothold": "Foothold", "foothold.reward": "bolts, insulated cable and braced plates",
        "production_line": "Production Line", "production_line.reward": "steel and drive rotors",
        "heavy_industry": "Heavy Industry", "heavy_industry.reward": "motors, logic boards and guidance units",
        "signal_home": "Signal Home", "signal_home.reward": "bragging rights: your factory is complete"}.items()})
    entries.update({f"message.{ID}.{key}": text for key, text in {
        "deposit": "%s (%s)",
        "network": "Power: %s of %s kW used",
        "fuse_reset": "Fuse reset. The network needs %s kW and has %s kW",
        "generator": "Output: %s kW, fuel left: %s",
        "no_power": "No power. Connect it to a running generator with a pylon",
        "drill.no_deposit": "There is no deposit under this drill",
        "drill.running": "%s: %s items per minute",
        "milestone": "Milestone %s of %s: %s",
        "goal": "%s %s/%s",
        "reward": "Unlocks: %s",
        "milestone_done": "Milestone complete: %s! Unlocked: %s",
        "all_done": "All milestones complete",
        "scanner.none": "No deposits in range. Explore and scan again",
        "scanner.found": "%s (%s): %s blocks %s, at %s %s %s"}.items()})
    entries.update({f"gui.{ID}.{key}": text for key, text in {
        "locked": "Tier %s", "locked.tooltip": "Unlocks after milestone %s",
        "pick_recipe": "Pick a recipe on the left",
        "rate": "%s per minute, %s kW", "powered": "Powered", "unpowered": "No power"}.items()})
    write(ASSETS / "lang/en_us.json", entries)


# --- Game test arena --------------------------------------------------------------------------

def test_arena():
    """Writes an empty 9x5x9 structure (stone floor) as binary NBT."""
    def name(text):
        return struct.pack(">H", len(text)) + text.encode()

    def tag(kind, key, payload):
        return bytes([kind]) + name(key) + payload

    def ints(values):
        return struct.pack(">bi", 3, len(values)) + b"".join(struct.pack(">i", v) for v in values)

    def compounds(values):
        return struct.pack(">bi", 10 if values else 0, len(values)) + b"".join(values)

    size = (9, 5, 9)
    blocks = [tag(9, "pos", ints((x, 0, z))) + tag(3, "state", struct.pack(">i", 0)) + b"\0" for x in range(9) for z in range(9)]
    palette = [tag(8, "Name", name("minecraft:stone")) + b"\0"]
    root = (tag(3, "DataVersion", struct.pack(">i", 3955)) + tag(9, "size", ints(size)) + tag(9, "palette", compounds(palette))
            + tag(9, "blocks", compounds(blocks)) + tag(9, "entities", compounds([])) + b"\0")
    path = DATA / "structure/arena.nbt"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(bytes([10]) + name("") + root, mtime=0))


if __name__ == "__main__":
    shutil.rmtree(RES, ignore_errors=True)
    for step in (block_textures, item_textures, block_models, recipes, loot_and_tags, worldgen, language, test_arena):
        step()
    print("Wrote", sum(1 for f in RES.rglob("*") if f.is_file()), "files to", RES)
