#!/usr/bin/env python3
"""Make each app's drawings.json from the one source (DRW-001 to DRW-008 and DRW-010 in
specs/areas/drawings.md).

    python3 -I scripts/build-drawings.py            write both apps' copies
    python3 -I scripts/build-drawings.py --check    fail if either copy differs from the source

Both modes first check the source and name every fault in it. A copy is the source with each glass's
ice and the garnish shapes that depend on its size worked out (DRW-008). Lemon, Lime and Orange in the
ingredient map must have their rinds' colors (DRW-010). `--root` points either mode at another
copy of the repository.
"""

from __future__ import annotations

import argparse
import importlib.util
import json
import math
import re
import sys
from pathlib import Path

SOURCE = "specs/data/drawings.json"
INGREDIENTS = "specs/data/iba/ingredient-map.json"
COPIES = ("ios/HomeBar/Resources/drawings.json", "android/app/src/main/assets/drawings.json")
VERSION = 4

# What a shape can be, and how many numbers it takes. `path` is a string instead.
NUMBERS = {"rect": 4, "circle": 3}
KINDS = ("path", *NUMBERS)
SHAPE_KEYS = (*KINDS, "paint", "corner", "turn", "about", "stroke", "round")
RECT_ONLY = ("corner", "turn", "about")
ROLES = ("glass", "liquid", "ice", "stem")
COLOR = re.compile(r"#[0-9A-Fa-f]{6}")

FILE_KEYS = ("drawingsVersion", "colors", "fruits", "glasses", "shapes", "garnishes")
# What only the source has at the top: what is drawn once and placed by each glass.
SOURCE_KEYS = (*FILE_KEYS, "ice")
RIM_KEYS = ("left", "right", "top")
# What a glass gives the shapes worked out for it (DRW-008).
SIZES = ("sliceRadius", "pineappleRadius", "passionFruitRadius", "peelScale", "celeryLean", "celeryLeafScale", "celeryOverRim")
GLASS_KEYS = ("shapes", "rim", "seeThrough", "ice", "places", *SIZES)
# A cube's corner radius: this, or a quarter of its side if that is less.
ICE_CORNER = 5
# The mound is one closed curve around (0, 0): its start and two cubic curves.
MOUND_POINTS = 7
SIZED = ("slice", "pineapple", "peel", "passion-fruit", "celery", "salt-rim", "sugar-rim")
# The place of a salt or sugar rim, the middle of the glass's rim. It is worked out too.
RIM_PLACE = "rim"
# The places along the rim a garnish in front can try, and how many points the edge has.
SPOTS = ("right", "left", "middle")
EDGE_POINTS = 3
# A fruit's colors, which a peel's and a slice's shapes are painted in by name.
FRUIT_PARTS = ("peel", "rind", "flesh")
# The celery stalk: half its width at the foot and at the top, and where each vein starts above the foot
# and stops below the top.
CELERY_FOOT, CELERY_TOP = 6, 5
CELERY_VEINS, VEIN_FROM, VEIN_SHORT = (-1.7, 2), 2.5, 2
# Its leaves, at a leaf scale of 1, around a point this far down the stalk from its top.
CELERY_LEAF_DOWN = 1.5
CELERY_LEAF = (
    (-1.5, 1), (-14.5, 1), (-18.5, -8), (-14.5, -14), (-6.5, -14), (-0.5, -9), (0.5, -2), (0.5, -12), (2.5, -18),
    (7.5, -20), (12.5, -15), (12.5, -8), (8.5, -2), (12.5, -8), (17.5, -10), (22.5, -8), (22.5, -1), (16.5, 2),
    (8.5, 1),
)
# The quarter slice of pineapple, at this radius. Its point is half a radius from the middle of the arc.
PINEAPPLE_RADIUS = 32
# Each seed of the passion fruit half: its center, as fractions of the radius, and its turn.
SEEDS = (
    (0.499, 0.106, 88), (0.278, 0.428, 165), (-0.106, 0.499, 178), (-0.428, 0.278, 75), (-0.499, -0.106, 88),
    (-0.278, -0.428, 165), (0.106, -0.499, 178), (0.428, -0.278, 75), (0.176, 0.148, 116), (-0.216, 0.079, 88),
    (0.04, -6.8 / 30, 176),
)

# Numbers each path command takes. Both apps' readers know these and no others.
PATH_COMMANDS = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "S": 4, "A": 7, "Z": 0}
PATH_TOKEN = re.compile(r"[A-Za-z]|-?(?:[0-9]*\.[0-9]+|[0-9]+)")


def catalog_lists() -> dict:
    """What a look can name (CAT-062, CAT-069, CAT-070), as the catalog's own script lists it. `none` is
    left out of the ice: it draws nothing."""
    sys.dont_write_bytecode = True
    path = Path(__file__).resolve().parent / "convert-iba-catalog.py"
    spec = importlib.util.spec_from_file_location("convert_iba_catalog", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return {
        "glasses": module.GLASSES,
        "garnishes": module.GARNISHES,
        "ices": tuple(kind for kind in module.ICES if kind != "none"),
        "fruits": module.FRUITS,
        "with_fruit": module.FRUIT_SHAPES,
    }


def unique_keys(pairs: list) -> dict:
    keys = [key for key, _ in pairs]
    repeated = sorted({key for key in keys if keys.count(key) > 1})
    if repeated:
        raise ValueError(f"repeated key {', '.join(repeated)}")
    return dict(pairs)


def is_number(value) -> bool:
    return isinstance(value, (int, float)) and not isinstance(value, bool) and math.isfinite(value)


def are_numbers(value, count: int) -> bool:
    return isinstance(value, list) and len(value) == count and all(map(is_number, value))


def is_path(data) -> bool:
    """Whether [data] is path data both apps can read: a move first, and each command's numbers whole."""
    if not isinstance(data, str) or PATH_TOKEN.sub("", data).strip(" ,"):
        return False
    tokens = PATH_TOKEN.findall(data)
    if not tokens or tokens[0] not in ("M", "m"):
        return False
    at = 0
    while at < len(tokens):
        takes = PATH_COMMANDS.get(tokens[at].upper())
        end = at + 1
        while end < len(tokens) and not tokens[end].isalpha():
            end += 1
        given = end - at - 1
        if takes is None or (given != 0 if takes == 0 else given == 0 or given % takes):
            return False
        # An arc is part of a circle: its two radii are the same.
        if takes == 7 and any(float(tokens[i]) != float(tokens[i + 1]) for i in range(at + 1, end, 7)):
            return False
        at = end
    return True


def shape_faults(shape, paints) -> list[str]:
    if not isinstance(shape, dict):
        return ["is not an object"]
    faults = [f"has an unknown key {key}" for key in shape if key not in SHAPE_KEYS]
    kinds = [kind for kind in KINDS if kind in shape]
    if len(kinds) != 1:
        faults.append(f"needs exactly one of path, rect and circle, and has {len(kinds)}")
    for kind in kinds:
        if kind == "path":
            if not is_path(shape["path"]):
                faults.append("has a path the apps can't read")
        elif not are_numbers(shape[kind], NUMBERS[kind]):
            faults.append(f"has a {kind} that isn't {NUMBERS[kind]} numbers")
    for key in RECT_ONLY:
        if key in shape and "rect" not in shape:
            faults.append(f"has a {key} and isn't a rect")
    for key in ("corner", "turn", "stroke"):
        if key in shape and not is_number(shape[key]):
            faults.append(f"has a {key} that isn't a number")
    if "about" in shape and not are_numbers(shape["about"], 2):
        faults.append("has an about that isn't 2 numbers")
    if "round" in shape and not isinstance(shape["round"], bool):
        faults.append("has a round that isn't true or false")
    if shape.get("paint") not in paints:
        faults.append(f"has the paint {shape.get('paint')!r}, which is neither a role nor a named color")
    return faults


def list_faults(shapes, paints) -> list[str]:
    if not isinstance(shapes, list) or not shapes:
        return ["has no list of shapes"]
    return [f"shape {n} {fault}" for n, shape in enumerate(shapes, 1) for fault in shape_faults(shape, paints)]


def is_color(value) -> bool:
    """One color, or one for light and one for dark."""
    if isinstance(value, dict) and set(value) != {"light", "dark"}:
        return False
    values = value.values() if isinstance(value, dict) else [value]
    return all(isinstance(one, str) and COLOR.fullmatch(one) for one in values)


def fruit_faults(fruits: dict, listed: tuple) -> list[str]:
    faults = [f"{name}: the fruit has no colors" for name in listed if name not in fruits]
    faults += [f"{name}: not a fruit in CAT-062" for name in fruits if name not in listed]
    for name, parts in fruits.items():
        if not isinstance(parts, dict) or set(parts) != set(FRUIT_PARTS) or not all(map(is_color, parts.values())):
            faults.append(f"fruit {name}: isn't a peel, a rind and a flesh color")
    return faults


def color_faults(colors: dict) -> list[str]:
    faults = []
    for name, color in colors.items():
        values = [color]
        if isinstance(color, dict):
            if set(color) != {"light", "dark"}:
                faults.append(f"color {name}: needs a light and a dark, and nothing else")
            values = color.values()
        if not all(isinstance(value, str) and COLOR.fullmatch(value) for value in values):
            faults.append(f"color {name}: isn't # and six hex digits")
        if name in ROLES or name in FRUIT_PARTS:
            faults.append(f"color {name}: has the name of a role or of a fruit's color")
    return faults


def cube_faults(cubes, where: str) -> list[str]:
    if not isinstance(cubes, list):
        return [f"{where} is missing or not a list"]
    return [
        f"{where} {number} isn't an x, a y, a side above 0 and a turn"
        for number, cube in enumerate(cubes, 1)
        if not are_numbers(cube, 4) or cube[2] <= 0
    ]


def ice_faults(ice, see_through, kinds: tuple) -> list[str]:
    """What is wrong with where one glass puts each kind of ice."""
    if not isinstance(ice, dict):
        return ["ice is missing or not an object"]
    faults = [f"has no place for {kind} ice" for kind in kinds if kind not in ice]
    faults += [f"ice {kind}: not a kind of ice in CAT-069" for kind in ice if kind not in kinds]
    for kind in kinds:
        if kind not in ice:
            continue
        if kind != "crushed":
            faults += cube_faults(ice[kind], f"ice {kind}")
            if ice[kind] == []:
                faults.append(f"ice {kind} draws nothing")
            continue
        crushed = ice[kind]
        if not isinstance(crushed, dict) or set(crushed) - {"mound", "cubes"}:
            faults.append("ice crushed isn't a mound and cubes")
            continue
        mound = crushed.get("mound")
        if (
            not isinstance(mound, dict)
            or set(mound) != {"at", "scale"}
            or not are_numbers(mound["at"], 2)
            or not are_numbers(mound["scale"], 2)
            or min(mound["scale"]) <= 0
        ):
            faults.append("ice crushed: mound isn't an at and a scale above 0")
        if "cubes" in crushed:
            faults += cube_faults(crushed["cubes"], "ice crushed cubes")
            if see_through is False:
                faults.append("ice crushed has cubes on a glass that can't be seen through")
    return faults


def place_faults(places, rules: dict) -> list[str]:
    """What is wrong with where one glass puts each garnish (DRW-006). [rules] are sound."""
    if not isinstance(places, dict):
        return ["places is missing or not an object"]
    faults = []
    if RIM_PLACE in places:
        faults.append(f"place {RIM_PLACE} is worked out from the rim, so it can't be given")
    wanted = {name: rule for name, rule in rules.items() if rule.get("at") != RIM_PLACE}
    faults += [f"has no place for {name}" for name in wanted if name not in places]
    faults += [f"place {name}: no garnish goes there" for name in places if name not in wanted and name != RIM_PLACE]
    for name, rule in wanted.items():
        if name not in places:
            continue
        at = places[name]
        if "tries" not in rule:
            if not isinstance(at, list) or len(at) != EDGE_POINTS or not all(are_numbers(one, 2) for one in at):
                faults.append(f"place {name} isn't {EDGE_POINTS} points")
        elif not isinstance(at, dict) or set(at) != set(rule["tries"]):
            faults.append(f"place {name} isn't a point for each of {', '.join(rule['tries'])}")
        else:
            faults += [f"place {name} {spot} isn't 2 numbers" for spot, one in at.items() if not are_numbers(one, 2)]
    return faults


def rule_faults(rule) -> list[str]:
    """What is wrong with how one garnish finds its place (DRW-006)."""
    if isinstance(rule, dict) and set(rule) == {"at"} and rule["at"] in ("edge", RIM_PLACE):
        return []
    tries = rule.get("tries") if isinstance(rule, dict) and set(rule) == {"tries"} else None
    if isinstance(tries, list) and tries and all(spot in SPOTS for spot in tries) and len(set(tries)) == len(tries):
        return []
    return [f'isn\'t an "at" of edge or {RIM_PLACE}, or a list of places to try']


def glass_faults(glass, paints: tuple, rules: dict, lists: dict) -> list[str]:
    if not isinstance(glass, dict):
        return ["is not an object"]
    faults = [f"unknown key {key}" for key in glass if key not in GLASS_KEYS]
    faults += list_faults(glass.get("shapes"), paints)
    see_through = glass.get("seeThrough")
    if not isinstance(see_through, bool):
        faults.append("seeThrough isn't true or false")
    faults += ice_faults(glass.get("ice"), see_through, lists["ices"])
    rim = glass.get("rim")
    if not isinstance(rim, dict) or set(rim) != set(RIM_KEYS) or not all(map(is_number, rim.values())):
        faults.append("rim isn't a left, a right and a top")
    elif rim["left"] >= rim["right"]:
        faults.append("rim has its left at or past its right")
    faults += place_faults(glass.get("places"), rules)
    faults += [f"{key} isn't a number above 0" for key in SIZES if not is_number(glass.get(key)) or glass[key] <= 0]
    if is_number(glass.get("celeryLean")) and glass["celeryLean"] >= 90:
        faults.append("celeryLean isn't below 90")
    return faults


def shape_use_faults(source: dict, lists: dict) -> list[str]:
    """Each garnish has one shape of its name, painted in roles, named colors and, for a peel and a slice,
    its fruit's colors."""
    paints = (*ROLES, *source["colors"])
    shapes = {**source["shapes"], **sized(next(iter(source["glasses"].values())))}
    faults = [f"shape {name}: is worked out for each glass, so it can't be given" for name in SIZED if name in source["shapes"]]
    faults += [f"{name}: the garnish has no shape" for name in lists["garnishes"] if name not in shapes]
    faults += [f"shape {name}: no garnish uses it" for name in shapes if name not in lists["garnishes"]]
    for name, drawn in shapes.items():
        allowed = (*paints, *FRUIT_PARTS) if name in lists["with_fruit"] else paints
        faults += [f"shape {name}: {fault}" for fault in list_faults(drawn, allowed)]
    return faults


def source_faults(source, lists: dict) -> list[str]:
    if not isinstance(source, dict):
        return ["the file is not an object"]
    faults = [f"unknown key {key}" for key in source if key not in SOURCE_KEYS]
    if type(source.get("drawingsVersion")) is not int or source["drawingsVersion"] != VERSION:
        faults.append(f"drawingsVersion is {source.get('drawingsVersion')!r}, expected {VERSION}")
    missing = [key for key in SOURCE_KEYS[1:] if not isinstance(source.get(key), dict)]
    if missing:
        return faults + [f"{key} is missing or not an object" for key in missing]

    faults += color_faults(source["colors"])
    faults += fruit_faults(source["fruits"], lists["fruits"])
    mound = source["ice"].get("mound")
    if set(source["ice"]) != {"mound"}:
        faults.append("ice isn't a mound")
    elif not isinstance(mound, list) or len(mound) != MOUND_POINTS or not all(are_numbers(at, 2) for at in mound):
        faults.append(f"ice: mound isn't {MOUND_POINTS} points")
    for key, one, listed in (("glasses", "glass", lists["glasses"]), ("garnishes", "garnish", lists["garnishes"])):
        faults += [f"{name}: the {one} has no drawing" for name in listed if name not in source[key]]
        faults += [f"{name}: not a {one} in CAT-062" for name in source[key] if name not in listed]
    rules = {}
    for name, rule in source["garnishes"].items():
        found = rule_faults(rule)
        faults += [f"{name}: {fault}" for fault in found]
        if not found:
            rules[name] = rule
    paints = (*ROLES, *source["colors"])
    for name, glass in source["glasses"].items():
        faults += [f"{name}: {fault}" for fault in glass_faults(glass, paints, rules, lists)]
    if faults:
        return faults
    # Every glass is sound, so the shapes can be worked out and checked.
    return shape_use_faults(source, lists)


# The garnish shapes that depend on a glass (DRW-008), each around its own point.


def number(value: float):
    """At most 4 decimals, and none for a whole number."""
    short = round(value, 4)
    return int(short) if short == int(short) else short


def pair(across: float, down: float) -> str:
    return f"{number(across)} {number(down)}"


def turned(degrees: float, points: list, down: float = 0) -> list:
    """`points` moved down by `down`, then turned clockwise about (0, 0)."""
    sine, cosine = math.sin(math.radians(degrees)), math.cos(math.radians(degrees))
    return [(x * cosine - (y + down) * sine, x * sine + (y + down) * cosine) for x, y in points]


def curve(points: list) -> str:
    """A closed path of one start and any number of cubic curves."""
    return f"M{pair(*points[0])}C{' '.join(pair(*point) for point in points[1:])}Z"


def slice_shapes(radius: float) -> list:
    reach = radius * 0.8
    shapes = [
        {"circle": [0, 0, number(radius)], "paint": "rind"},
        {"circle": [0, 0, number(reach)], "paint": "flesh"},
    ]
    for degrees in (0, 45, 90, 135):
        across, down = reach * math.cos(math.radians(degrees)), reach * math.sin(math.radians(degrees))
        shapes.append({"path": f"M{pair(-across, -down)}L{pair(across, down)}", "paint": "rind", "stroke": 2.4})
    return shapes


def peel_shapes(scale: float) -> list:
    curl = ((-16, 20), (-26, 4), (-18, -16), (0, -16), (18, -16), (24, 4), (12, 10), (0, 16), (-8, 2), (2, -4))
    path = f"M{pair(*(scale * v for v in curl[0]))}C" + " ".join(pair(scale * x, scale * y) for x, y in curl[1:])
    return [{"path": path, "paint": "peel", "stroke": number(7 * scale), "round": True}]


def celery_shapes(lean: float, leaf_scale: float, rise: float) -> list:
    """A stalk from its foot, leaning right, whose top is [rise] above it."""
    sine, cosine = math.sin(math.radians(lean)), math.cos(math.radians(lean))
    length = rise / cosine

    def at(across: float, along: float) -> tuple:
        """A point [across] from the stalk's middle line and [along] it from the foot."""
        return (across * cosine + along * sine, across * sine - along * cosine)

    def level(across: float, up: float) -> tuple:
        """A point level with the others at the same height [up] the stalk."""
        return (across / cosine + up * sine, -up * cosine)

    stalk = [level(-CELERY_FOOT, 0), at(-CELERY_TOP, length), at(CELERY_TOP, length), level(CELERY_FOOT, 0)]
    veins = "".join(
        f"M{pair(*level(across, VEIN_FROM))}L{pair(*at(across, length - VEIN_SHORT))}" for across in CELERY_VEINS
    )
    stem = length - CELERY_LEAF_DOWN
    leaf = [at(across * leaf_scale, stem - down * leaf_scale) for across, down in CELERY_LEAF]
    return [
        {"path": "M" + "L".join(pair(*point) for point in stalk) + "Z", "paint": "celery"},
        {"path": veins, "paint": "celery-vein", "stroke": 1.8, "round": True},
        {"path": curve(leaf), "paint": "leaf"},
    ]


def pineapple_shapes(radius: float) -> list:
    """A quarter slice: rind with scales along the curve, the flesh, its core and its fibers."""
    scale = radius / PINEAPPLE_RADIUS

    def place(data: str) -> str:
        """Path data of absolute commands, drawn at [PINEAPPLE_RADIUS], at this glass's radius."""
        return PATH_TOKEN.sub(lambda m: m[0] if m[0].isalpha() else str(number(float(m[0]) * scale)), data)

    return [
        {
            "path": place(
                "M-14.74 -14.95L-15.24 -17.3L-12.87 -22.54L-8.24 -17.98L-4.77 -22.57L-1.27 -17.09L3.14 -20.79"
                "L5.33 -14.66L10.45 -17.29L11.23 -10.84L16.81 -12.26L16.13 -5.79L21.88 -5.93L19.78 0.22"
                "L25.42 1.36L22 6.89L19.65 7.39Z"
            ),
            "paint": "pineapple-scale",
        },
        {"path": place("M-8.71 13.42L-15.37 -17.88C1.92 -21.56 18.91 -10.52 22.59 6.77Z"), "paint": "pineapple-rind"},
        {"path": place("M-8.71 13.42L-14.45 -13.58C0.46 -16.75 15.11 -7.23 18.28 7.68Z"), "paint": "pineapple"},
        {"path": place("M-8.71 13.42L-10.17 6.57C-6.39 5.77 -2.67 8.18 -1.87 11.96Z"), "paint": "pineapple-core"},
        {
            "path": place(
                "M12.41 3.12L6.57 5.97M7.46 -3.63L2.99 1.09M0.28 -8.29L-2.21 -2.29M-7.89 -10.07L-8.12 -3.57"
                "M2.87 4.69L-1.13 7.7M-1.25 0.99L-3.82 5.28M-6.45 -0.9L-7.23 4.04"
            ),
            "paint": "pineapple-fiber",
            "stroke": number(2.5 * scale),
            "round": True,
        },
    ]


def salt_shapes(width: float) -> list:
    """A band as wide as the rim, with coarse grains standing out of it."""
    count = max(1, round(width / 9))
    step = (width + 6) / count
    shapes = [{"rect": [number(-width / 2 - 4), -3, number(width + 8), 9], "corner": 2, "paint": "salt"}]
    for index in range(count):
        across = -width / 2 - 3 + (index + 0.5) * step
        down, turn = ((-2.5, 18), (0.5, 40), (-3.5, -12), (-0.5, 30))[index % 4]
        shapes.append({"rect": [number(across - 3), number(down - 3), 6, 6], "turn": turn, "paint": "salt"})
        down, turn = ((0, 20), (3, 45), (1, 10), (-1, 35))[index % 4]
        shapes.append(
            {
                "rect": [number(across - 1.5), down, 3, 3],
                "turn": turn,
                "about": [number(across), 1.5],
                "paint": "salt-shade",
            }
        )
    return shapes


def sugar_shapes(width: float) -> list:
    """A band as wide as the rim, dotted with grains in two rows."""
    count = max(5, round(width / 8))
    step = (width - 2) / count
    shapes = [{"rect": [number(-width / 2 - 4), -5, number(width + 8), 13], "corner": 6.5, "paint": "sugar"}]
    for index in range(count):
        across = number(1 - width / 2 + (index + 0.5) * step)
        shapes.append({"circle": [across, 3.5 if index % 2 else -1, 1.4], "paint": "sugar-grain"})
    return shapes


def cube_shape(cube: list) -> dict:
    across, down, side, turn = cube
    box = [number(across), number(down), number(side), number(side)]
    corner = number(min(ICE_CORNER, side / 4))
    return {"rect": box, "corner": corner, "turn": number(turn), "paint": "ice"}


def mound_shape(points: list, at: list, scale: list) -> dict:
    placed = [(at[0] + x * scale[0], at[1] + y * scale[1]) for x, y in points]
    return {"path": curve(placed), "paint": "ice"}


def iced(glass: dict, mound: list) -> dict:
    """Each kind of ice on this glass: what is behind the glass (`above`) and on its drink (`inside`)."""
    side = "inside" if glass["seeThrough"] else "above"
    drawn = {}
    for kind, places in glass["ice"].items():
        drawn[kind] = {"above": [], "inside": []}
        if kind == "crushed":
            drawn[kind]["above"] = [mound_shape(mound, **places["mound"])]
            drawn[kind]["inside"] = [cube_shape(cube) for cube in places.get("cubes", [])]
        else:
            drawn[kind][side] = [cube_shape(cube) for cube in places]
    return drawn


def passion_shapes(radius: float) -> list:
    shapes = [
        {"circle": [0, 0, number(radius * share)], "paint": paint}
        for share, paint in ((1, "passion-skin"), (0.86, "passion-pith"), (0.7, "passion-pulp"))
    ]
    wide, long = radius * 0.135, radius * 0.23
    for across, down, turn in SEEDS:
        box = [number(across * radius - wide / 2), number(down * radius - long / 2), number(wide), number(long)]
        shapes.append({"rect": box, "corner": number(wide / 2), "turn": turn, "paint": "passion-seed"})
    return shapes


def sized(glass: dict) -> dict:
    width = glass["rim"]["right"] - glass["rim"]["left"]
    return {
        "slice": slice_shapes(glass["sliceRadius"]),
        "pineapple": pineapple_shapes(glass["pineappleRadius"]),
        "peel": peel_shapes(glass["peelScale"]),
        "passion-fruit": passion_shapes(glass["passionFruitRadius"]),
        "celery": celery_shapes(
            glass["celeryLean"],
            glass["celeryLeafScale"],
            glass["places"]["celery"]["middle"][1] - glass["rim"]["top"] + glass["celeryOverRim"],
        ),
        "salt-rim": salt_shapes(width),
        "sugar-rim": sugar_shapes(width),
    }


def shipped(source: dict) -> dict:
    """What the apps read: the source, with each glass's sizes turned into shapes."""
    glasses = {}
    for name, glass in source["glasses"].items():
        rim = glass["rim"]
        glasses[name] = {
            "shapes": glass["shapes"],
            "rim": rim,
            "seeThrough": glass["seeThrough"],
            "places": {**glass["places"], RIM_PLACE: [number((rim["left"] + rim["right"]) / 2), rim["top"]]},
            "sized": sized(glass),
            "ice": iced(glass, source["ice"]["mound"]),
        }
    return {**{key: source[key] for key in FILE_KEYS}, "glasses": glasses}


def laid_out(value, indent: str = "") -> str:
    """JSON with one shape, place or color to a line, so a change to a drawing reads as one line."""
    line = json.dumps(value)
    inside = value.values() if isinstance(value, dict) else value if isinstance(value, list) else ()
    a_piece = isinstance(value, dict) and ("paint" in value or "shape" in value)
    if a_piece or (len(line) <= 100 and not any(isinstance(one, dict) for one in inside)):
        return line
    deeper = indent + "  "
    if isinstance(value, dict):
        lines = [f"{deeper}{json.dumps(key)}: {laid_out(one, deeper)}" for key, one in value.items()]
        return "{\n" + ",\n".join(lines) + f"\n{indent}}}"
    return "[\n" + ",\n".join(deeper + laid_out(one, deeper) for one in value) + f"\n{indent}]"


def written(source: dict) -> bytes:
    return f"{laid_out(shipped(source))}\n".encode("utf-8")


def ingredient_faults(fruits: dict, ingredients: list) -> list[str]:
    """A lemon on the ingredient list matches the one on a glass (DRW-010, CAT-071)."""
    colors = {i.get("name"): str(i.get("color")) for i in ingredients}
    faults = []
    for name, fruit in (("Lemon", "lemon"), ("Lime", "lime"), ("Orange", "orange")):
        rind = fruits[fruit]["rind"]
        if colors.get(name, "").upper() != rind.upper():
            faults.append(f"{name}: its color in {INGREDIENTS} is {colors.get(name)}, and its rind here is {rind}")
    return faults


def main() -> int:
    parser = argparse.ArgumentParser(description="Make both apps' drawings.json from the source.")
    parser.add_argument("--check", action="store_true", help="fail if a shipped copy differs")
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent.parent)
    args = parser.parse_args()

    try:
        source = json.loads((args.root / SOURCE).read_text(encoding="utf-8"), object_pairs_hook=unique_keys)
    except (OSError, ValueError) as error:
        print(f"build-drawings: {SOURCE}: {error}", file=sys.stderr)
        return 1
    faults = source_faults(source, catalog_lists())
    if not faults:
        try:
            ingredients = json.loads((args.root / INGREDIENTS).read_text(encoding="utf-8"))["ingredients"]
        except (OSError, ValueError, KeyError) as error:
            print(f"build-drawings: {INGREDIENTS}: {error}", file=sys.stderr)
            return 1
        faults = ingredient_faults(source["fruits"], ingredients)
    for fault in faults:
        print(f"build-drawings: {SOURCE}: {fault}", file=sys.stderr)
    if faults:
        return 1

    drawings = written(source)
    if args.check:
        stale = [c for c in COPIES if not (args.root / c).is_file() or (args.root / c).read_bytes() != drawings]
        for copy in stale:
            print(f"build-drawings: {copy} differs from {SOURCE}; run `make drawings`", file=sys.stderr)
        if not stale:
            print("Both drawings copies match their source.")
        return 1 if stale else 0
    for copy in COPIES:
        (args.root / copy).write_bytes(drawings)
        print(f"Wrote {copy}.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
