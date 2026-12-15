"""
Draws the LumenUI resource pack art (pixel icons, banner, bar, divider, buttons)
into src/main/pack. Run it after changing the art:  python3 tools/pack_art.py

Glyph code points here must match de.marwinius.lumenui.dialog.Glyph.
"""
import json
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "pack")
FONT_DIR = os.path.join(ROOT, "assets", "lumenui", "textures", "font")
SPRITES = os.path.join(ROOT, "assets", "minecraft", "textures", "gui", "sprites", "widget")

# --------------------------------------------------------------- icons (16x16)
# Letters map to colours in each icon's palette, '.' is transparent.
ICONS = [
    ("home", {"o": (232, 220, 200), "r": (214, 96, 80), "d": (120, 80, 50)}, [
        "................",
        ".......rr.......",
        "......rrrr......",
        ".....rrrrrr.....",
        "....rrrrrrrr....",
        "...rrrrrrrrrr...",
        "..rrrrrrrrrrrr..",
        "...oooooooooo...",
        "...oooooooooo...",
        "...oooodddooo...",
        "...oooodddooo...",
        "...oooodddooo...",
        "...oooodddooo...",
        "...oooodddooo...",
        "................",
        "................"]),
    ("shop", {"o": (60, 150, 80), "f": (110, 205, 120), "y": (242, 184, 75)}, [
        "................",
        "......oooo......",
        ".....o....o.....",
        ".....o....o.....",
        "...oooooooooo...",
        "...offffffffo...",
        "...offffffffo...",
        "...offfyyfffo...",
        "...offyffyffo...",
        "...offfyyfffo...",
        "...offffffffo...",
        "...offffffffo...",
        "...oooooooooo...",
        "................",
        "................",
        "................"]),
    ("quests", {"o": (120, 80, 50), "p": (236, 222, 190), "l": (150, 130, 100)}, [
        "................",
        "...oooooooooo...",
        "..opppppppppppo.",
        "...oppppppppo...",
        "...opllllllpo...",
        "...oppppppppo...",
        "...opllllllpo...",
        "...oppppppppo...",
        "...opllllppppo..",
        "...oppppppppo...",
        "...opllllllpo...",
        "...oppppppppo...",
        "..opppppppppppo.",
        "...oooooooooo...",
        "................",
        "................"]),
    ("leaderboard", {"y": (242, 184, 75), "d": (180, 120, 40), "w": (255, 240, 190)}, [
        "................",
        "...yyyyyyyyyy...",
        ".y.ywyyyyyyyy.y.",
        ".y.ywyyyyyyyy.y.",
        ".yyywyyyyyyyyyy.",
        "...ywyyyyyyyy...",
        "....yyyyyyyy....",
        ".....yyyyyy.....",
        "......yyyy......",
        ".......yy.......",
        ".......yy.......",
        ".....dddddd.....",
        "....dddddddd....",
        "....dddddddd....",
        "................",
        "................"]),
    ("settings", {"g": (170, 170, 180), "d": (90, 90, 100)}, [
        "................",
        ".......gg.......",
        "...gg..gg..gg...",
        "...ggggggggg....",
        "....ggggggggg...",
        "..ggggddddgggg..",
        "..gggd....dggg..",
        "gggggd....dggggg",
        "gggggd....dggggg",
        "..gggd....dggg..",
        "..ggggddddgggg..",
        "....ggggggggg...",
        "...ggggggggg....",
        "...gg..gg..gg...",
        ".......gg.......",
        "................"]),
    ("close", {"r": (230, 110, 100)}, [
        "................",
        "................",
        "...rr......rr...",
        "...rrr....rrr...",
        "....rrr..rrr....",
        ".....rrrrrr.....",
        "......rrrr......",
        "......rrrr......",
        ".....rrrrrr.....",
        "....rrr..rrr....",
        "...rrr....rrr...",
        "...rr......rr...",
        "................",
        "................",
        "................",
        "................"]),
    ("back", {"w": (220, 220, 230)}, [
        "................",
        "................",
        "......w.........",
        ".....ww.........",
        "....www.........",
        "...wwwwwwwwwww..",
        "..wwwwwwwwwwww..",
        "...wwwwwwwwwww..",
        "....www.........",
        ".....ww.........",
        "......w.........",
        "................",
        "................",
        "................",
        "................",
        "................"]),
    ("coin", {"c": (110, 220, 230), "w": (220, 250, 255), "d": (40, 140, 160)}, [
        "................",
        "................",
        ".......cc.......",
        "......cwwc......",
        ".....cwwccc.....",
        "....cwwccccc....",
        "...cwccccccdc...",
        "...ccccccccddc..",
        "....ccccccddc...",
        ".....ccccddc....",
        "......ccddc.....",
        ".......dd.......",
        "................",
        "................",
        "................",
        "................"]),
    ("check", {"g": (126, 224, 138)}, [
        "................",
        "................",
        "...........gg...",
        "..........ggg...",
        ".........ggg....",
        "........ggg.....",
        "..gg...ggg......",
        "..ggg.ggg.......",
        "...ggggg........",
        "....ggg.........",
        ".....g..........",
        "................",
        "................",
        "................",
        "................",
        "................"]),
]
ICON_START = 0xE001

# --------------------------------------------------------------- 5x7 pixel font for the banner
LETTERS = {
    "L": ["X....", "X....", "X....", "X....", "X....", "X....", "XXXXX"],
    "U": ["X...X", "X...X", "X...X", "X...X", "X...X", "X...X", ".XXX."],
    "M": ["X...X", "XX.XX", "X.X.X", "X.X.X", "X...X", "X...X", "X...X"],
    "E": ["XXXXX", "X....", "X....", "XXXX.", "X....", "X....", "XXXXX"],
    "N": ["X...X", "XX..X", "X.X.X", "X..XX", "X...X", "X...X", "X...X"],
}


def icons_png():
    img = Image.new("RGBA", (16 * len(ICONS), 16), (0, 0, 0, 0))
    for i, (_, palette, rows) in enumerate(ICONS):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row[:16]):
                if ch in palette:
                    img.putpixel((i * 16 + x, y), palette[ch] + (255,))
    return img


def banner_png():
    # "LUMEN" in gold at 2x with a dark shadow, plus a small diamond either side.
    w, h = 128, 16
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gold, shade, dark = (242, 184, 75, 255), (200, 140, 50, 255), (40, 30, 20, 200)
    text_w = len("LUMEN") * 12 - 2
    x0, y0 = (w - text_w) // 2, 1
    for li, ch in enumerate("LUMEN"):
        for y, row in enumerate(LETTERS[ch]):
            for x, px in enumerate(row):
                if px != "X":
                    continue
                for dy in range(2):
                    for dx in range(2):
                        X, Y = x0 + li * 12 + x * 2 + dx, y0 + y * 2 + dy
                        if X + 1 < w and Y + 1 < h:
                            img.putpixel((X + 1, Y + 1), dark)
                for dy in range(2):
                    for dx in range(2):
                        X, Y = x0 + li * 12 + x * 2 + dx, y0 + y * 2 + dy
                        img.putpixel((X, Y), gold if y < 4 else shade)
    for cx in (x0 - 10, x0 + text_w + 9):
        for dy, half in ((-2, 0), (-1, 1), (0, 2), (1, 1), (2, 0)):
            for dx in range(-half, half + 1):
                img.putpixel((cx + dx, 7 + dy), gold)
    return img


def bar_png():
    # Two white glyphs (tinted by text colour): a full segment and an empty one.
    img = Image.new("RGBA", (16, 8), (0, 0, 0, 0))
    for y in range(1, 7):
        for x in range(0, 6):
            img.putpixel((x, y), (255, 255, 255, 255))
    for y in range(1, 7):
        for x in range(8, 14):
            edge = y in (1, 6) or x in (8, 13)
            img.putpixel((x, y), (255, 255, 255, 255 if edge else 70))
    return img


def divider_png():
    img = Image.new("RGBA", (200, 2), (0, 0, 0, 0))
    for x in range(200):
        a = int(255 * min(1.0, min(x, 199 - x) / 30))
        img.putpixel((x, 0), (255, 255, 255, a))
    return img


def button_png(fill, border, light):
    img = Image.new("RGBA", (200, 20), fill + (255,))
    for x in range(200):
        img.putpixel((x, 0), border + (255,))
        img.putpixel((x, 19), border + (255,))
        img.putpixel((x, 1), light + (255,))
    for y in range(20):
        img.putpixel((0, y), border + (255,))
        img.putpixel((199, y), border + (255,))
    return img


def main():
    os.makedirs(FONT_DIR, exist_ok=True)
    os.makedirs(SPRITES, exist_ok=True)
    icons_png().save(os.path.join(FONT_DIR, "icons.png"))
    banner_png().save(os.path.join(FONT_DIR, "banner.png"))
    bar_png().save(os.path.join(FONT_DIR, "bar.png"))
    divider_png().save(os.path.join(FONT_DIR, "divider.png"))

    # Dialog buttons are vanilla buttons, so these restyle buttons in every screen while the pack is on.
    slice_meta = {"gui": {"scaling": {"type": "nine_slice", "width": 200, "height": 20, "border": 3}}}
    for name, img in (
            ("button", button_png((31, 29, 46), (90, 78, 138), (52, 48, 72))),
            ("button_highlighted", button_png((44, 40, 66), (192, 139, 255), (70, 64, 96))),
            ("button_disabled", button_png((24, 23, 32), (50, 48, 60), (30, 29, 40)))):
        img.save(os.path.join(SPRITES, name + ".png"))
        with open(os.path.join(SPRITES, name + ".png.mcmeta"), "w") as f:
            json.dump(slice_meta, f, indent=2)

    chars = "".join(chr(ICON_START + i) for i in range(len(ICONS)))
    font = {"providers": [
        {"type": "bitmap", "file": "lumenui:font/icons.png", "ascent": 8, "height": 9, "chars": [chars]},
        {"type": "bitmap", "file": "lumenui:font/banner.png", "ascent": 12, "height": 16, "chars": [""]},
        {"type": "bitmap", "file": "lumenui:font/bar.png", "ascent": 7, "height": 8, "chars": [""]},
        {"type": "bitmap", "file": "lumenui:font/divider.png", "ascent": 1, "height": 2, "chars": [""]},
    ]}
    font_dir = os.path.join(ROOT, "assets", "lumenui", "font")
    os.makedirs(font_dir, exist_ok=True)
    with open(os.path.join(font_dir, "ui.json"), "w") as f:
        json.dump(font, f, indent=2)

    with open(os.path.join(ROOT, "pack.mcmeta"), "w") as f:
        json.dump({"pack": {
            "description": "LumenUI menus",
            # 1.21.6 (63) and newer. Old clients read pack_format/supported_formats, new ones min/max_format.
            "pack_format": 63,
            "supported_formats": [63, 140],
            "min_format": 63,
            "max_format": 140,
        }}, f, indent=2)
    banner_png().resize((128, 16)).crop((0, 0, 128, 16)).save(os.path.join(ROOT, "pack.png"))
    print("pack art written to", os.path.abspath(ROOT))


if __name__ == "__main__":
    main()
