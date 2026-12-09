#!/usr/bin/env python3
"""Génère textures, modèles, définitions d'objets, tables de butin et textes des objets physiques d'Émero."""
import json, os, random, re, sys
from PIL import Image, ImageDraw

ROOT = sys.argv[1]
A = os.path.join(ROOT, "src/main/resources/assets/emero")
D = os.path.join(ROOT, "src/main/resources/data")
for d in ("textures/item", "textures/block", "models/item", "models/block", "items", "blockstates", "equipment",
          "textures/entity/equipment/humanoid", "textures/entity/equipment/humanoid_leggings", "lang"):
    os.makedirs(os.path.join(A, d), exist_ok=True)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, ensure_ascii=False, indent=1)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3])


def rgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


EM = (40, 190, 120); EM_L = (110, 240, 170); EM_D = (16, 96, 66); GOLD = (240, 196, 60); GOLD_D = (170, 120, 24)
DARK = (28, 34, 40); LEATH = (150, 96, 52)

# ───────────── cosmétiques (lus dans Cosmetics.java) ─────────────
src = open(os.path.join(ROOT, "src/main/java/emero/Cosmetics.java"), encoding="utf-8").read()
COS = re.findall(r'add\("([a-z-]+)", Slot\.(\w+), "([^"]+)", (\d), (\d+), 0x([0-9A-Fa-f]{8}), "([^"]+)"\)', src)


class Icon:
    def __init__(s):
        s.im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); s.d = ImageDraw.Draw(s.im)

    def px(s, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16: s.im.putpixel((x, y), tuple(c[:3]) + (255,))

    def rect(s, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1): s.px(x, y, c)

    def outline(s):
        base = s.im.copy()
        for y in range(16):
            for x in range(16):
                if base.getpixel((x, y))[3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < 16 and 0 <= ny < 16 and base.getpixel((nx, ny))[3] > 0:
                            s.im.putpixel((x, y), (20, 24, 30, 255)); break
        return s

    def save(s, path): s.outline().im.save(path)


def hat_crown(c):
    i = Icon(); i.rect(2, 9, 13, 12, GOLD); i.rect(2, 12, 13, 12, GOLD_D)
    for x in (2, 6, 9, 13): i.rect(x, 5, x, 8, GOLD)
    i.rect(7, 3, 8, 8, GOLD); i.px(7, 2, (255, 240, 150)); i.px(2, 4, (255, 240, 150)); i.px(13, 4, (255, 240, 150))
    i.px(7, 10, (214, 30, 62)); i.px(8, 10, (214, 30, 62)); i.px(4, 10, (46, 120, 232)); i.px(11, 10, (46, 120, 232)); return i


def hat_explorer(c):
    i = Icon(); i.rect(1, 10, 14, 11, LEATH); i.rect(4, 5, 11, 9, (170, 112, 62)); i.rect(4, 8, 11, 8, (74, 46, 26))
    i.rect(5, 4, 10, 4, (120, 78, 40)); i.px(12, 5, (50, 168, 96)); i.px(13, 4, (50, 168, 96)); i.px(13, 3, (226, 244, 120)); i.px(7, 8, GOLD); return i


def cape(c):
    i = Icon(); col = rgb(c)
    i.rect(4, 2, 11, 3, shade(col, 0.7)); i.rect(3, 4, 12, 7, col); i.rect(2, 8, 13, 12, shade(col, 0.85)); i.rect(2, 13, 13, 13, GOLD)
    i.rect(7, 4, 8, 12, shade(col, 1.2)); i.px(6, 3, GOLD); i.px(9, 3, GOLD); return i


def satchel(c):
    i = Icon(); i.rect(3, 6, 12, 13, LEATH); i.rect(3, 4, 12, 7, (110, 70, 36)); i.rect(7, 7, 8, 8, GOLD)
    i.rect(2, 3, 13, 4, (176, 56, 56)); i.rect(4, 9, 4, 12, (120, 76, 40)); i.rect(11, 9, 11, 12, (120, 76, 40)); return i


def wings(c):
    i = Icon(); col = rgb(c)
    for k, y in enumerate((3, 5, 7, 9)):
        for side in (0, 1):
            for x in range(1 + k // 2, 7):
                px = x if side == 0 else 15 - x
                i.px(px, y + (x // 3), shade(col, 1.25 - 0.1 * k) if x < 5 else (255, 255, 235))
    i.rect(7, 3, 8, 12, GOLD_D); return i


def aura(c):
    i = Icon(); col = rgb(c)
    for r, f in ((6, 0.5), (4, 0.8), (2, 1.2)):
        for y in range(16):
            for x in range(16):
                if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= r * r: i.px(x, y, shade(col, f))
    i.px(7, 7, (255, 255, 255)); i.px(8, 7, (255, 255, 255)); return i


def frame(c):
    i = Icon(); col = rgb(c)
    i.rect(1, 3, 14, 12, col); i.rect(3, 5, 12, 10, (20, 26, 34)); i.rect(1, 3, 14, 3, shade(col, 1.3)); i.rect(5, 7, 10, 8, (200, 215, 225)); return i


def theme(c):
    i = Icon(); col = rgb(c)
    i.rect(2, 2, 7, 7, col); i.rect(8, 2, 13, 7, shade(col, 0.6)); i.rect(2, 8, 7, 13, shade(col, 1.3)); i.rect(8, 8, 13, 13, (22, 30, 44)); return i


def emote(c):
    i = Icon(); col = rgb(c)
    i.rect(2, 3, 13, 10, (240, 246, 250)); i.rect(4, 11, 6, 12, (240, 246, 250)); i.rect(3, 4, 12, 9, shade(col, 0.9))
    i.px(5, 6, (255, 255, 255)); i.px(7, 6, (255, 255, 255)); i.px(9, 6, (255, 255, 255)); i.px(11, 6, (255, 255, 255)); i.rect(5, 8, 11, 8, (255, 255, 255)); return i


DRAW = {"hat-crown": hat_crown, "hat-explorer": hat_explorer, "back-satchel": satchel, "back-wings": wings}
SLOTDRAW = {"CAPE": cape, "AURA": aura, "FRAME": frame, "THEME": theme, "EMOTE": emote}
lang_fr, lang_en = {}, {}
RAR = ["", "", "", ""]


def item_json(name, parent="minecraft:item/generated"):
    w(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"emero:item/{name}"}})
    w(f"{A}/models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"emero:item/{name}"}})


for cid, slot, nm, rar, lvl, colh, blurb in COS:
    if slot == "ARMOR": continue
    name = cid.replace("-", "_")
    fn = DRAW.get(cid) or SLOTDRAW.get(slot)
    fn(int(colh, 16)).save(f"{A}/textures/item/{name}.png")
    item_json(name)
    lang_fr[f"item.emero.{name}"] = nm
    lang_en[f"item.emero.{name}"] = nm

# ───────────── armure d'Émero ─────────────
def armor_icon(kind):
    i = Icon()
    if kind == "helmet":
        i.rect(3, 4, 12, 9, EM); i.rect(3, 4, 12, 4, EM_L); i.rect(3, 10, 5, 12, EM_D); i.rect(10, 10, 12, 12, EM_D); i.rect(7, 2, 8, 4, GOLD); i.rect(7, 6, 8, 7, (80, 255, 190))
    elif kind == "chestplate":
        i.rect(2, 3, 13, 5, EM_L); i.rect(3, 6, 12, 13, EM); i.rect(0, 3, 3, 7, EM_D); i.rect(12, 3, 15, 7, EM_D); i.rect(7, 4, 8, 12, GOLD); i.rect(3, 11, 12, 11, GOLD_D); i.px(7, 7, (80, 255, 190))
    elif kind == "leggings":
        i.rect(3, 2, 12, 5, EM); i.rect(3, 6, 6, 14, EM); i.rect(9, 6, 12, 14, EM); i.rect(3, 2, 12, 2, GOLD); i.rect(3, 9, 6, 9, GOLD_D); i.rect(9, 9, 12, 9, GOLD_D)
    else:
        i.rect(2, 7, 6, 13, EM); i.rect(9, 7, 13, 13, EM); i.rect(1, 12, 6, 13, EM_D); i.rect(9, 12, 14, 13, EM_D); i.rect(2, 7, 6, 7, EM_L); i.rect(9, 7, 13, 7, EM_L); i.rect(1, 13, 6, 13, GOLD); i.rect(9, 13, 14, 13, GOLD)
    return i

for kind, name, fr in (("helmet", "emero_helmet", "Casque d'Émero"), ("chestplate", "emero_chestplate", "Plastron d'Émero"),
                       ("leggings", "emero_leggings", "Jambières d'Émero"), ("boots", "emero_boots", "Bottes d'Émero")):
    armor_icon(kind).save(f"{A}/textures/item/{name}.png"); item_json(name)
    lang_fr[f"item.emero.{name}"] = fr; lang_en[f"item.emero.{name}"] = fr

w(f"{A}/equipment/emero.json", {"layers": {"humanoid": [{"texture": "emero:emero"}], "humanoid_leggings": [{"texture": "emero:emero"}]}})


def armor_sheet(path, dark):
    rnd = random.Random(7 if not dark else 9)
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(64):
            n = rnd.randint(-10, 10)
            base = shade(EM_D if dark else EM, 1.0 + (y % 8 - 4) * 0.015)
            if y % 8 == 0 or x % 16 == 0: base = shade(GOLD_D if y % 16 == 0 else EM_D, 1.0)
            im.putpixel((x, y), tuple(max(0, min(255, v + n)) for v in base) + (255,))
    # liserés dorés : bas de casque, ceinture, genoux, bottes
    for x in range(64):
        for y in (7, 8, 23, 24, 31):
            im.putpixel((x, y), GOLD + (255,))
    im.save(path)

armor_sheet(f"{A}/textures/entity/equipment/humanoid/emero.png", False)
armor_sheet(f"{A}/textures/entity/equipment/humanoid_leggings/emero.png", True)

# ───────────── outils ─────────────
def tool_icon(kind):
    i = Icon()
    for k in range(10): i.px(3 + k, 12 - k, LEATH)       # manche
    if kind == "pickaxe":
        for x in range(2, 14): i.px(x, 2 + (abs(x - 8) // 2), EM)
        i.rect(7, 2, 9, 3, EM_L); i.px(2, 4, EM_D); i.px(13, 4, EM_D)
    elif kind == "sword":
        for k in range(9): i.px(5 + k, 10 - k, EM); i.px(6 + k, 10 - k, EM_L)
        i.rect(3, 9, 6, 9, GOLD); i.rect(4, 8, 4, 11, GOLD)
    else:
        i.rect(7, 2, 12, 6, EM); i.rect(7, 2, 12, 2, EM_L); i.rect(10, 7, 12, 8, EM_D)
    return i

for kind, name, fr in (("pickaxe", "emero_pickaxe", "Pioche d'Émero"), ("sword", "emero_sword", "Épée d'Émero"), ("axe", "emero_axe", "Hache d'Émero")):
    tool_icon(kind).save(f"{A}/textures/item/{name}.png"); item_json(name, "minecraft:item/handheld")
    lang_fr[f"item.emero.{name}"] = fr; lang_en[f"item.emero.{name}"] = fr

# ───────────── amulettes ─────────────
def amulet(col):
    i = Icon(); c = col
    for k in range(4): i.px(5 + k, 1 + k, (200, 200, 210)); i.px(10 - k, 1 + k, (200, 200, 210))
    for y in range(16):
        for x in range(16):
            if 5 <= y <= 14 and (x - 7.5) ** 2 + (y - 9.5) ** 2 <= 20: i.px(x, y, GOLD if (x - 7.5) ** 2 + (y - 9.5) ** 2 > 12 else c)
    i.px(7, 8, (255, 255, 255)); return i

for name, col, fr in (("amulet_speed", (90, 210, 255), "Amulette de vitesse"), ("amulet_night_vision", (170, 120, 255), "Amulette de vision nocturne"),
                      ("amulet_haste", (255, 160, 70), "Amulette de célérité")):
    amulet(col).save(f"{A}/textures/item/{name}.png"); item_json(name)
    lang_fr[f"item.emero.{name}"] = fr; lang_en[f"item.emero.{name}"] = fr

# ───────────── blocs décoratifs ─────────────
def block_tex(name, kind):
    rnd = random.Random(hash(name) & 0xFFFF); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = rnd.randint(-8, 8)
            if kind == "bricks":
                row = y // 4; off = 4 if row % 2 else 0
                mortar = y % 4 == 3 or (x + off) % 8 == 7
                c = shade(EM_D, 0.7) if mortar else shade(EM, 1.0 + (row % 2) * 0.08)
            elif kind == "polished":
                edge = x in (0, 15) or y in (0, 15)
                c = shade(EM_L, 0.85) if edge else shade(EM, 1.0 + 0.1 * (1 - (abs(x - 8) + abs(y - 8)) / 16))
            else:
                edge = x in (0, 15) or y in (0, 15) or x in (7, 8) or y in (7, 8)
                c = (150, 120, 40) if edge else (255, 245, 170 - abs(x - 8) * 6)
            im.putpixel((x, y), tuple(max(0, min(255, v + (n if kind != "lamp" else n // 2))) for v in c) + (255,))
    im.save(f"{A}/textures/block/{name}.png")

for name, kind, fr in (("emerald_bricks", "bricks", "Briques d'émeraude"), ("polished_emerald", "polished", "Émeraude polie"), ("emerald_lamp", "lamp", "Lampe d'émeraude")):
    block_tex(name, kind)
    w(f"{A}/blockstates/{name}.json", {"variants": {"": {"model": f"emero:block/{name}"}}})
    w(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"emero:block/{name}"}})
    w(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"emero:block/{name}"}})
    w(f"{D}/emero/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"emero:{name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}], "random_sequence": f"emero:blocks/{name}"})
    lang_fr[f"block.emero.{name}"] = fr; lang_en[f"block.emero.{name}"] = fr

tag = f"{D}/minecraft/tags/block/mineable/pickaxe.json"
w(tag, {"values": ["emero:bank_terminal", "emero:emerald_bricks", "emero:polished_emerald", "emero:emerald_lamp"]})

# onglets créatifs
for k, fr, en in (("cosmetics", "Émero · Cosmétiques", "Émero · Cosmetics"), ("blocks", "Émero · Blocs", "Émero · Blocks"),
                  ("effects", "Émero · Effets", "Émero · Effects"), ("gear", "Émero · Armures et outils", "Émero · Armor & tools")):
    lang_fr[f"itemGroup.emero.{k}"] = fr; lang_en[f"itemGroup.emero.{k}"] = en

for code, add in (("fr_fr", lang_fr), ("en_us", lang_en)):
    p = f"{A}/lang/{code}.json"
    cur = json.load(open(p, encoding="utf-8"))
    cur.update(add)
    w(p, cur)
print("ok", len(lang_fr), "textes")
