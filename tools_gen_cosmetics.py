#!/usr/bin/env python3
"""Génère les modèles 3D des cosmétiques (Java) et leurs textures (PNG) à partir d'une seule spécification."""
import math, random, sys, os
from PIL import Image

OUT = sys.argv[1]  # racine du projet
JAVA = os.path.join(OUT, "src/main/java/fr/emero/mod/CosmeticModels.java")
TEX = os.path.join(OUT, "src/main/resources/assets/emero/textures/cosmetic")
os.makedirs(TEX, exist_ok=True)

GOLD = (236, 190, 48); GOLD_D = (170, 120, 22); GOLD_L = (255, 232, 130)
LEATHER = (146, 94, 52); LEATHER_D = (92, 58, 30)


class Cube:
    def __init__(s, x, y, z, w, h, d, color, grow=0.0, pat=None, tip=None):
        s.x, s.y, s.z, s.w, s.h, s.d = x, y, z, w, h, d
        s.color, s.grow, s.pat, s.tip = color, grow, pat, tip


class Part:
    def __init__(s, name, parent, pose=(0, 0, 0, 0, 0, 0), cubes=()):
        s.name, s.parent, s.pose, s.cubes = name, parent, pose, list(cubes)


MODELS = {}


ITEM_ONLY = set()


def model(mid, size=64, item_only=False):
    parts = []
    MODELS[mid] = (parts, size)
    if item_only:
        ITEM_ONLY.add(mid)
    return parts


# ───────────── Couronne : anneau d'or, pointes, gemmes ─────────────
p = model("hat-crown")
c = []
for (x, y, z, w, h, d) in [(-5, -10, -5, 10, 2, 1), (-5, -10, 4, 10, 2, 1), (-5, -10, -4, 1, 2, 8), (4, -10, -4, 1, 2, 8)]:
    c.append(Cube(x, y, z, w, h, d, GOLD, 0.05, "noise"))
p.append(Part("ring", None, cubes=c))
sp = []
heights = [3, 4, 6, 4, 3]
for i, xx in enumerate([-5, -2.5, 0, 2.5, 4]):
    for zz in (-5, 4):
        hh = heights[i]
        sp.append(Cube(xx, -10 - (hh - 1), zz, 1, hh - 1, 1, GOLD, 0, "noise"))
        sp.append(Cube(xx + 0.25, -10 - hh, zz + 0.25, 0.5, 1, 0.5, GOLD_L))
for zz in (-2.5, 1.5):
    for xx in (-5, 4):
        sp.append(Cube(xx, -12, zz, 1, 2, 1, GOLD, 0, "noise"))
        sp.append(Cube(xx + 0.25, -13, zz + 0.25, 0.5, 1, 0.5, GOLD_L))
p.append(Part("spikes", None, cubes=sp))
p.append(Part("gems", None, cubes=[
    Cube(-1, -9.7, -5.5, 2, 1.7, 0.7, (214, 30, 62), 0, "facet"),
    Cube(-5.5, -9.7, -1, 0.7, 1.7, 2, (46, 120, 232), 0, "facet"),
    Cube(4.8, -9.7, -1, 0.7, 1.7, 2, (46, 120, 232), 0, "facet"),
    Cube(-0.8, -12.2, -5.3, 1.6, 1.2, 0.6, (60, 220, 130), 0, "facet"),
]))

# ───────────── Chapeau d'explorateur : cuir, sangle, plume ─────────────
p = model("hat-explorer")
p.append(Part("hat", None, (0, 0, 0, -0.04, 0.0, 0.07), [
    Cube(-6.5, -9, -6.5, 13, 1, 13, LEATHER, 0, "noise"),
    Cube(-4.5, -13, -4.5, 9, 4, 9, (160, 106, 60), 0.05, "noise"),
    Cube(-3, -13.7, -3, 6, 0.7, 6, LEATHER_D, 0, "noise"),
    Cube(-4.8, -10.5, -4.8, 9.6, 1.5, 9.6, (74, 46, 26), 0, "stitch"),
    Cube(-1.2, -10.4, -5.3, 2.4, 1.3, 0.6, GOLD, 0, "noise"),
]))
p.append(Part("feather", "hat", (4.9, -10.6, -0.5, 0.0, 0.0, 0.55), [
    Cube(-0.4, -8, -1.2, 0.8, 8, 2.4, (50, 168, 96), 0, "grad", (226, 244, 120)),
    Cube(-0.6, -1, -0.5, 1.2, 1.5, 1.0, (60, 40, 22)),
]))


# ───────────── Capes : 4 segments + plis, pivot en haut ─────────────
def cape(mid, base, tip, trim, widths, collar_color, brooch, stars=False, tails=False, tail_pat="stars"):
    p = model(mid)
    parent = None
    for i in range(4):
        w = widths[i]
        a = w / 3.0
        zoff = 0.5 if i % 2 == 0 else 0.0
        pat = "stars" if stars else "grad"
        cs = [
            Cube(-w / 2, 0, 0.35 + zoff, a - 0.05, 4, 1, base, 0, pat, tip),
            Cube(-w / 2 + a, 0, zoff * 0.2, a - 0.05, 4, 1.05, base, 0, pat, tip),
            Cube(-w / 2 + 2 * a, 0, 0.35 + zoff, a, 4, 1, base, 0, pat, tip),
        ]
        if i == 3:
            cs.append(Cube(-w / 2, 3.2, -0.05, w, 0.8, 1.25, trim, 0, "noise"))
        pose = (0, 0.3, 2.15, 0.1, 0, 0) if i == 0 else (0, 4, 0, 0.07, 0, 0)
        p.append(Part("seg%d" % (i + 1), parent, pose, cs))
        parent = "seg%d" % (i + 1)
    if tails:
        for j, (xx, ln) in enumerate([(-2.6, 3.0), (-0.8, 5.0), (1.0, 3.5)]):
            p.append(Part("tail%d" % j, "seg4", (0, 4, 0.0, 0.06 * (j + 1), 0, 0), [
                Cube(xx, 0, 0.1, 1.9, ln, 1.0, tip, 0, tail_pat, tip)]))
    p.append(Part("collar", None, cubes=[
        Cube(-6, -0.7, -3, 12, 2.2, 6, collar_color, 0.05, "noise"),
        Cube(-6.1, 1.1, -3.1, 12.2, 0.5, 6.2, trim, 0, "noise"),
    ]))
    p.append(Part("brooch", None, cubes=brooch))


cape("cape-emerald", (24, 140, 86), (10, 80, 56), GOLD, [10, 10, 10, 10], (16, 104, 64),
     [Cube(-2.6, 0.2, -3.5, 1.4, 1.4, 0.6, GOLD_L, 0, "facet"), Cube(1.2, 0.2, -3.5, 1.4, 1.4, 0.6, GOLD_L, 0, "facet"),
      Cube(-1.2, 0.6, -3.4, 2.4, 0.4, 0.3, GOLD_D)])
cape("cape-dusk", (60, 44, 132), (150, 78, 186), (200, 200, 230), [10, 9, 8, 6], (38, 28, 96),
     [Cube(3.0, 0.2, -3.5, 1.7, 1.7, 0.6, (236, 236, 255), 0, "facet"), Cube(3.0, 0.6, -3.55, 0.9, 0.9, 0.5, (38, 28, 96))],
     stars=True, tails=True)

# ───────────── Sac d'aventurier : cuir, rouleau de couchage, lanterne ─────────────
p = model("back-satchel")
p.append(Part("bag", None, cubes=[
    Cube(-4, 3, 2.2, 8, 8, 3.5, LEATHER, 0, "stitch"),
    Cube(-4.2, 2.6, 5.4, 8.4, 4.2, 0.8, LEATHER_D, 0, "stitch"),
    Cube(-1, 5.2, 6.1, 2, 1.7, 0.5, GOLD, 0, "noise"),
    Cube(-4.9, 6, 3, 1, 4, 2.4, (120, 76, 40), 0, "stitch"),
    Cube(3.9, 6, 3, 1, 4, 2.4, (120, 76, 40), 0, "stitch"),
]))
p.append(Part("roll", None, cubes=[
    Cube(-5, 0.1, 2.0, 10, 3, 3, (176, 56, 56), 0, "noise"),
    Cube(-2.2, -0.1, 1.9, 1, 3.2, 3.2, (60, 40, 22)),
    Cube(1.4, -0.1, 1.9, 1, 3.2, 3.2, (60, 40, 22)),
]))
p.append(Part("straps", None, cubes=[
    Cube(-3.4, 0, 2.0, 1.4, 4, 0.45, LEATHER_D), Cube(2.0, 0, 2.0, 1.4, 4, 0.45, LEATHER_D),
    Cube(-3.4, -0.45, -2.45, 1.4, 0.45, 4.9, LEATHER_D), Cube(2.0, -0.45, -2.45, 1.4, 0.45, 4.9, LEATHER_D),
    Cube(-3.4, 0, -2.45, 1.4, 8, 0.45, LEATHER_D), Cube(2.0, 0, -2.45, 1.4, 8, 0.45, LEATHER_D),
]))
p.append(Part("lantern", None, (4.9, 8.2, 4.3, 0, 0, 0), [
    Cube(-0.8, 0, -0.8, 1.6, 2.4, 1.6, (255, 214, 90), 0, "facet"),
    Cube(-1.0, -0.4, -1.0, 2.0, 0.5, 2.0, (50, 44, 40)),
    Cube(-1.0, 2.3, -1.0, 2.0, 0.5, 2.0, (50, 44, 40)),
]))

# ───────────── Ailes dorées : os + plumes en éventail ─────────────
p = model("back-wings", 64)
for side, sg in (("L", 1), ("R", -1)):
    p.append(Part("wing" + side, None, (sg * 2.2, 1.5, 2.6, 0.0, sg * 0.55, sg * -0.18), [
        Cube(0 if sg > 0 else -9, -0.6, -0.6, 9, 1.2, 1.2, GOLD_D, 0, "noise")]))
    lens = [8, 10.5, 12, 10, 7]
    for i, ln in enumerate(lens):
        px = sg * (1.2 + i * 1.8)
        ang = sg * (-0.10 - i * 0.14)
        p.append(Part("f%s%d" % (side, i), "wing" + side, (px, 0.2, 0.0, 0.0, 0.0, ang), [
            Cube(-0.8, 0, -0.3, 1.6, ln, 0.6, (255, 240, 196), 0, "grad", (232, 168, 40))]))
        p.append(Part("c%s%d" % (side, i), "wing" + side, (px, 0.1, -0.5, 0.0, 0.0, ang * 0.9), [
            Cube(-0.7, 0, -0.2, 1.4, ln * 0.5, 0.5, (255, 252, 232), 0, "grad", (255, 224, 140))]))


# ───────────── Armure d'Émero (4 pièces) : vert émeraude, or, gemmes ─────────────
EM = (28, 150, 98); EM_D = (14, 96, 66); EM_L = (60, 214, 150); GEM = (80, 255, 190)


def mirror(cubes):
    return [Cube(-(c.x + c.w), c.y, c.z, c.w, c.h, c.d, c.color, c.grow, c.pat, c.tip) for c in cubes]


p = model("armor-helm", 128)
p.append(Part("shell", None, cubes=[
    Cube(-4.7, -8.9, -4.7, 9.4, 3.1, 9.4, EM, 0, "noise"),
    Cube(-4.8, -6.3, -4.8, 9.6, 0.7, 9.6, GOLD, 0, "noise"),
    Cube(-5.3, -7.2, -2.6, 0.7, 4.4, 5.2, EM_D, 0, "noise"),
    Cube(4.6, -7.2, -2.6, 0.7, 4.4, 5.2, EM_D, 0, "noise"),
    Cube(-1.1, -8.3, -5.3, 2.2, 2.0, 0.6, GEM, 0, "facet"),
]))
p.append(Part("crest", None, cubes=[
    Cube(-0.6, -11.4, -4.2, 1.2, 2.6, 8.4, EM_L, 0, "noise"),
    Cube(-0.5, -12.6, -2.2, 1.0, 1.4, 4.4, GOLD, 0, "noise"),
]))
for side, sg in (("L", 1), ("R", -1)):
    p.append(Part("blade" + side, None, (sg * 5.0, -7.2, 0.0, 0.0, 0.0, sg * -0.7), [
        Cube(0 if sg > 0 else -4.5, -0.6, -2.0, 4.5, 1.2, 4.0, GOLD, 0, "noise"),
        Cube(3 if sg > 0 else -5.5, -0.4, -1.0, 2.5, 0.8, 2.0, GOLD_L)]))

p = model("armor-chest", 128)
p.append(Part("torso", None, cubes=[
    Cube(-4.6, -0.3, -2.7, 9.2, 7.4, 5.4, EM, 0, "noise"),
    Cube(-0.8, -0.35, -2.8, 1.6, 7.4, 0.3, GOLD, 0, "noise"),
    Cube(-4.7, 7.1, -2.8, 9.4, 1.8, 5.6, GOLD, 0, "noise"),
    Cube(-4.6, 8.9, -2.7, 9.2, 2.6, 5.4, EM_D, 0, "noise"),
    Cube(-5.2, -1.2, -3.2, 10.4, 1.5, 6.4, EM_D, 0, "noise"),
    Cube(-1.4, 1.6, -3.2, 2.8, 2.8, 0.5, GEM, 0, "facet"),
]))
paul = [Cube(-4.4, -2.8, -3.0, 5.8, 1.6, 6.0, EM, 0, "noise"),
        Cube(-4.9, -1.4, -3.3, 6.8, 1.3, 6.6, EM_D, 0, "noise"),
        Cube(-5.3, -4.3, -0.6, 1.2, 2.4, 1.2, GOLD, 0, "noise"),
        Cube(-4.1, 5.8, -2.7, 5.2, 3.0, 5.4, EM, 0, "noise"),
        Cube(-4.2, 5.6, -2.8, 5.4, 0.7, 5.6, GOLD, 0, "noise")]
p = model("armor-pauld-r", 128)
p.append(Part("pad", None, cubes=paul))
p = model("armor-pauld-l", 128)
p.append(Part("pad", None, cubes=mirror(paul)))

p = model("armor-legs", 64)
p.append(Part("guard", None, cubes=[
    Cube(-2.6, -0.2, -2.6, 5.2, 5.0, 5.2, EM, 0, "noise"),
    Cube(-2.7, 4.7, -3.1, 5.4, 2.4, 1.0, GOLD, 0, "noise"),
    Cube(-2.6, 4.8, -2.6, 5.2, 2.4, 5.2, EM_D, 0, "noise"),
    Cube(-1.0, 0.6, -2.9, 2.0, 2.0, 0.4, GEM, 0, "facet"),
]))
p = model("armor-boots", 64)
p.append(Part("boot", None, cubes=[
    Cube(-2.6, 8.0, -2.6, 5.2, 3.6, 5.2, EM_D, 0, "noise"),
    Cube(-2.7, 10.3, -3.5, 5.4, 1.5, 1.1, GOLD, 0, "noise"),
    Cube(-2.8, 11.5, -3.1, 5.6, 0.6, 6.2, (30, 40, 36), 0, "noise"),
    Cube(-0.5, 8.4, 2.6, 1.0, 3.0, 2.0, GOLD, 0, "noise"),
    Cube(-2.7, 7.6, -2.7, 5.4, 0.6, 5.4, GOLD_D, 0, "noise"),
]))

# ───────────── Emotes : accessoires 3D animés au-dessus de la tête ─────────────
SKIN = (255, 208, 90)
p = model("emote-wave")
p.append(Part("hand", None, (0, -16, 0, 0, 0, 0), [
    Cube(-2, -4, -0.6, 4, 4, 1.2, SKIN, 0, "noise"),
    Cube(2, -3.2, -0.6, 1.4, 2.4, 1.2, SKIN, 0, "noise"),
    Cube(-2, -7, -0.5, 0.9, 3, 1, SKIN, 0, "noise"), Cube(-0.9, -7.8, -0.5, 0.9, 3.8, 1, SKIN, 0, "noise"),
    Cube(0.2, -7.4, -0.5, 0.9, 3.4, 1, SKIN, 0, "noise"), Cube(1.2, -6.5, -0.5, 0.9, 2.5, 1, SKIN, 0, "noise"),
    Cube(-2.2, 0, -0.8, 4.4, 1.2, 1.6, (60, 190, 255), 0, "noise"),
]))
for i, (px, py, col) in enumerate([(-5, -21, (255, 245, 150)), (5, -20, (150, 230, 255)), (0, -24, (255, 190, 220))]):
    p.append(Part("spark%d" % i, None, (px, py, 0, 0, 0, 0.78), [Cube(-0.8, -0.8, -0.8, 1.6, 1.6, 1.6, col, 0, "facet")]))

p = model("emote-cheer")
p.append(Part("trophy", None, (0, -15, 0, 0, 0, 0), [
    Cube(-2.5, -6, -2.5, 5, 3.4, 5, GOLD, 0, "facet"),
    Cube(-3.6, -5.4, -0.6, 1.2, 2.4, 1.2, GOLD_D), Cube(2.4, -5.4, -0.6, 1.2, 2.4, 1.2, GOLD_D),
    Cube(-0.7, -2.6, -0.7, 1.4, 2.0, 1.4, GOLD_D),
    Cube(-2.2, -0.6, -2.2, 4.4, 1.2, 4.4, (120, 78, 40), 0, "noise"),
    Cube(-1.2, -5.2, -2.7, 2.4, 1.2, 0.4, GOLD_L),
]))
p.append(Part("ring", None, (0, -18, 0, 0, 0, 0)))
for i, col in enumerate([(255, 90, 110), (90, 200, 255), (255, 225, 90), (120, 255, 160), (255, 140, 220), (180, 140, 255)]):
    a = i * math.pi / 3
    p.append(Part("conf%d" % i, "ring", (math.cos(a) * 6.0, math.sin(i * 1.7) * 2.5, math.sin(a) * 6.0, 0.4 * i, 0.3 * i, 0), [
        Cube(-0.9, -0.9, -0.3, 1.8, 1.8, 0.6, col, 0, "facet")]))

p = model("emote-dance")
p.append(Part("orbit", None, (0, -17, 0, 0, 0, 0)))
for i, col in enumerate([(255, 143, 184), (110, 220, 255), (255, 226, 110)]):
    a = i * 2 * math.pi / 3
    p.append(Part("note%d" % i, "orbit", (math.cos(a) * 6.5, 0, math.sin(a) * 6.5, 0, 0, 0), [
        Cube(-1.4, 0, -0.5, 2.8, 2.0, 1.0, col, 0, "facet"),
        Cube(0.5, -5, -0.4, 0.9, 5.2, 0.8, col),
        Cube(0.5, -5, -0.4, 2.6, 1.1, 0.8, col)]))

# ═════════════ Nouveaux cosmétiques du Pass ═════════════
# ── Chapeau de sorcier ──
p = model("hat-wizard")
NAVY = (46, 36, 120); VIO = (130, 70, 190)
p.append(Part("hat", None, cubes=[
    Cube(-7, -9, -7, 14, 1, 14, NAVY, 0, "stars"),
    Cube(-4.5, -12, -4.5, 9, 3, 9, NAVY, 0, "stars"),
    Cube(-3.5, -15, -3.5, 7, 3, 7, (70, 50, 150), 0, "stars"),
    Cube(-2.5, -18, -2.5, 5, 3, 5, (100, 60, 170), 0, "stars"),
    Cube(-4.9, -10.6, -4.9, 9.8, 1.6, 9.8, GOLD, 0, "noise"),
    Cube(-1.3, -10.5, -5.4, 2.6, 1.4, 0.6, GOLD_L, 0, "facet"),
]))
p.append(Part("tip", None, (0, -18, 0, 0, 0, 0.0), [
    Cube(-1.6, -3, -1.6, 3.2, 3, 3.2, VIO, 0, "stars"), Cube(-0.9, -5.6, -0.9, 1.8, 2.6, 1.8, (170, 110, 230), 0, "stars"),
    Cube(-0.5, -7.2, -0.5, 1, 1.6, 1, GOLD_L, 0, "facet")]))

# ── Casque viking ──
p = model("hat-viking")
IRON = (150, 156, 168); BONE = (236, 226, 200)
cs = [Cube(-4.6, -10.5, -4.6, 9.2, 3, 9.2, IRON, 0, "noise"), Cube(-4.9, -8.7, -4.9, 9.8, 1.2, 9.8, (110, 84, 40), 0, "stitch"),
      Cube(-0.8, -8, -5.2, 1.6, 4.5, 0.8, IRON, 0, "noise"), Cube(-1, -10.8, -4.9, 2, 1, 9.8, (100, 106, 118), 0, "noise")]
for sg in (1, -1):
    x = lambda a, wd: (a if sg > 0 else -(a + wd))
    cs += [Cube(x(4.6, 2), -9.5, -1, 2, 2, 2, BONE, 0, "noise"), Cube(x(6.1, 2), -11.5, -1, 2, 3, 2, BONE, 0, "noise"),
           Cube(x(7.3, 1.6), -14.5, -0.8, 1.6, 3.4, 1.6, (250, 242, 220), 0, "noise")]
p.append(Part("helm", None, cubes=cs))

# ── Halo céleste ──
p = model("hat-halo")
ring = []
for k in range(12):
    a = k * math.pi / 6
    ring.append(Cube(5 * math.cos(a) - 1.2, -0.45, 5 * math.sin(a) - 1.2, 2.4, 0.9, 2.4, (255, 238, 160), 0, "noise"))
p.append(Part("halo", None, (0, -13, 0, 0, 0, 0), ring + [Cube(x, -1.6, z, 0.8, 0.8, 0.8, (255, 255, 240)) for x, z in [(-6, 0), (5.2, 0), (0, -6), (0, 5.2)]]))

# ── Haut-de-forme ──
p = model("hat-tophat")
p.append(Part("hat", None, cubes=[
    Cube(-6, -9, -6, 12, 1, 12, (30, 30, 36), 0, "noise"), Cube(-4.5, -17, -4.5, 9, 8, 9, (36, 36, 44), 0, "noise"),
    Cube(-4.7, -11, -4.7, 9.4, 2, 9.4, (160, 30, 40), 0, "stitch"), Cube(-1, -10.6, -5.2, 2, 1.4, 0.5, GOLD, 0, "facet"),
    Cube(-2.6, -16.4, -4.8, 1.2, 5, 0.3, (90, 90, 108), 0, "noise"), Cube(-4.6, -17.6, -4.6, 9.2, 0.7, 9.2, (22, 22, 28), 0, "noise")]))

# ── Couronne de feuilles ──
p = model("hat-leaf")
cs = [Cube(-4.8, -9.6, -4.8, 9.6, 1.2, 9.6, (60, 110, 50), 0, "noise")]
for i, xx in enumerate([-4.6, -2.3, 0, 2.3, 4.0]):
    hh = 3.2 + (i % 3) * 0.9
    cs += [Cube(xx, -9.6 - hh, -5.4, 1.5, hh, 0.6, (60 + i * 12, 150 - i * 6, 60), 0, "grad", (150, 210, 90)),
           Cube(xx, -9.6 - hh, 4.8, 1.5, hh, 0.6, (60 + i * 12, 150 - i * 6, 60), 0, "grad", (150, 210, 90))]
for i, zz in enumerate([-3.2, -0.8, 1.6]):
    cs += [Cube(-5.4, -13.2 + i * 0.6, zz, 0.6, 3.6 - i * 0.6, 1.5, (70, 150, 70), 0, "grad", (160, 215, 100)),
           Cube(4.8, -13.2 + i * 0.6, zz, 0.6, 3.6 - i * 0.6, 1.5, (70, 150, 70), 0, "grad", (160, 215, 100))]
cs += [Cube(-0.8, -13, -5.8, 1.6, 1.6, 0.8, (230, 60, 80), 0, "facet"), Cube(3.0, -11.8, -5.8, 1.2, 1.2, 0.8, (255, 250, 240), 0, "facet"),
       Cube(-4.2, -11.8, -5.8, 1.2, 1.2, 0.8, (255, 200, 70), 0, "facet")]
p.append(Part("wreath", None, cubes=cs))

# ── Tricorne de pirate ──
p = model("hat-pirate")
BLK = (42, 34, 34)
p.append(Part("hat", None, cubes=[
    Cube(-4.7, -11, -4.7, 9.4, 2.6, 9.4, BLK, 0, "noise"),
    Cube(-6, -12.6, -6, 12, 3, 1.4, BLK, 0, "noise"), Cube(-6, -12.6, 4.6, 12, 3, 1.4, BLK, 0, "noise"),
    Cube(-6, -12.6, -4.6, 1.4, 3, 9.2, BLK, 0, "noise"), Cube(4.6, -12.6, -4.6, 1.4, 3, 9.2, BLK, 0, "noise"),
    Cube(-6.1, -12.9, -6.1, 12.2, 0.5, 1.6, GOLD, 0, "noise"), Cube(-6.1, -12.9, 4.5, 12.2, 0.5, 1.6, GOLD, 0, "noise"),
    Cube(-1.8, -12.4, -6.5, 3.6, 2.4, 0.5, (240, 240, 235), 0, "noise"),
    Cube(-1.2, -11.8, -6.6, 0.9, 0.9, 0.3, (20, 20, 24)), Cube(0.3, -11.8, -6.6, 0.9, 0.9, 0.3, (20, 20, 24)),
    Cube(-0.5, -10.7, -6.6, 1, 0.8, 0.3, (20, 20, 24))]))

# ── Capes ──
cape("cape-flame", (196, 48, 20), (255, 196, 40), (255, 224, 110), [10, 10, 9, 8], (130, 28, 14),
     [Cube(-1.4, 0.2, -3.5, 2.8, 2.2, 0.6, (255, 140, 0), 0, "facet"), Cube(-0.6, 0.6, -3.55, 1.2, 1.2, 0.5, (255, 240, 120))], tails=True, tail_pat="grad")
cape("cape-royal", (150, 20, 44), (90, 10, 32), (244, 244, 248), [10, 10, 10, 10], (240, 240, 246),
     [Cube(-2.6, 0.3, -3.5, 1.5, 1.5, 0.6, GOLD, 0, "facet"), Cube(1.1, 0.3, -3.5, 1.5, 1.5, 0.6, GOLD, 0, "facet"),
      Cube(-1.8, 0.7, -3.4, 3.6, 0.4, 0.3, GOLD_D), Cube(-0.6, 0.0, -3.7, 1.2, 1.2, 0.5, (214, 30, 62), 0, "facet")])
cape("cape-cosmos", (22, 16, 64), (96, 44, 150), (120, 220, 255), [10, 10, 9, 7], (30, 24, 84),
     [Cube(2.6, 0.1, -3.5, 2.0, 2.0, 0.6, (120, 220, 255), 0, "facet"), Cube(2.2, 0.9, -3.55, 3.2, 0.5, 0.5, (255, 240, 180))],
     stars=True, tails=True)


# ── Ailes (os + plumes ou membranes) ──
def wings2(mid, bone, bl, lens, fa, fb, ca, cb, step=1.8, fw=1.6, spread=0.55, thick=1.2):
    p = model(mid, 64)
    for side, sg in (("L", 1), ("R", -1)):
        p.append(Part("wing" + side, None, (sg * 2.2, 1.5, 2.6, 0.0, sg * spread, sg * -0.18), [
            Cube(0 if sg > 0 else -bl, -thick / 2, -thick / 2, bl, thick, thick, bone, 0, "noise")]))
        for i, ln in enumerate(lens):
            px = sg * (1.2 + i * step)
            ang = sg * (-0.10 - i * 0.14)
            p.append(Part("f%s%d" % (side, i), "wing" + side, (px, 0.2, 0.0, 0.0, 0.0, ang), [
                Cube(-fw / 2, 0, -0.3, fw, ln, 0.6, fa, 0, "grad", fb)]))
            p.append(Part("c%s%d" % (side, i), "wing" + side, (px, 0.1, -0.5, 0.0, 0.0, ang * 0.9), [
                Cube(-fw / 2 + 0.1, 0, -0.2, fw - 0.2, ln * 0.45, 0.5, ca, 0, "grad", cb)]))


wings2("back-bat", (70, 40, 96), 8, [6, 9.5, 11.5, 9.5, 6], (58, 30, 80), (140, 56, 130), (96, 44, 120), (170, 80, 160), step=1.7, fw=1.8)
wings2("back-dragon", (92, 46, 30), 11, [9, 12, 14.5, 12, 8], (170, 30, 30), (252, 130, 30), (200, 60, 30), (255, 190, 60), step=2.2, fw=2.0, spread=0.62, thick=1.8)

# ── Réacteur dorsal ──
p = model("back-jetpack")
MET = (150, 160, 176)
p.append(Part("tanks", None, cubes=[
    Cube(-4.2, 1, 2.2, 3.6, 9, 3.6, MET, 0, "noise"), Cube(0.6, 1, 2.2, 3.6, 9, 3.6, MET, 0, "noise"),
    Cube(-4.4, 0.4, 2.0, 4.0, 1.4, 4.0, (190, 50, 50), 0, "noise"), Cube(0.4, 0.4, 2.0, 4.0, 1.4, 4.0, (190, 50, 50), 0, "noise"),
    Cube(-3.2, 10, 2.9, 2, 1.6, 2, (50, 54, 62), 0, "noise"), Cube(1.2, 10, 2.9, 2, 1.6, 2, (50, 54, 62), 0, "noise"),
    Cube(-4.2, 4.4, 2.0, 8.4, 1.2, 4.0, (80, 86, 98), 0, "stitch"), Cube(-1.2, 3, 5.7, 2.4, 4, 0.8, (70, 200, 230), 0, "facet")]))
p.append(Part("straps", None, cubes=[Cube(-3.4, 0, 2.0, 1.2, 4, 0.4, LEATHER_D), Cube(2.2, 0, 2.0, 1.2, 4, 0.4, LEATHER_D),
                                       Cube(-3.4, -0.4, -2.4, 1.2, 0.4, 4.8, LEATHER_D), Cube(2.2, -0.4, -2.4, 1.2, 0.4, 4.8, LEATHER_D),
                                       Cube(-3.4, 0, -2.4, 1.2, 8, 0.4, LEATHER_D), Cube(2.2, 0, -2.4, 1.2, 8, 0.4, LEATHER_D)]))
for nm, xx in (("flameL", -2.2), ("flameR", 2.2)):
    p.append(Part(nm, None, (xx, 11.6, 3.9, 0, 0, 0), [Cube(-0.9, 0, -0.9, 1.8, 2.6, 1.8, (255, 140, 30), 0, "grad", (255, 240, 120)),
                                                       Cube(-0.5, 2.4, -0.5, 1.0, 1.6, 1.0, (255, 230, 120), 0, "grad", (255, 255, 230))]))

# ── Carquois d'archer ──
p = model("back-quiver")
p.append(Part("quiver", None, cubes=[
    Cube(0, -0.2, 2.4, 4.6, 10.5, 3.2, (130, 82, 44), 0, "stitch"), Cube(-0.2, -0.6, 2.2, 5.0, 1.1, 3.6, (80, 50, 28), 0, "noise"),
    Cube(0.3, 4.5, 5.5, 4.0, 1.2, 0.5, GOLD, 0, "noise")]))
for i, (x0, z0, h) in enumerate([(0.5, 3.0, 5.0), (1.6, 3.6, 6.2), (2.7, 3.0, 4.6), (3.5, 3.9, 5.6)]):
    p.append(Part("arrow%d" % i, None, cubes=[Cube(x0, -0.6 - h, z0, 0.6, h, 0.6, (170, 128, 76), 0, "noise"),
                                              Cube(x0 - 0.3, -0.6 - h - 0.2, z0 - 0.2, 1.2, 1.6, 1.0, (210, 50, 50) if i % 2 else (245, 245, 240), 0, "noise")]))
p.append(Part("straps", None, cubes=[Cube(-3.4, 0, 2.0, 1.2, 4, 0.4, LEATHER_D), Cube(2.2, 0, 2.0, 1.2, 4, 0.4, LEATHER_D),
                                       Cube(-3.4, -0.4, -2.4, 1.2, 0.4, 4.8, LEATHER_D), Cube(2.2, -0.4, -2.4, 1.2, 0.4, 4.8, LEATHER_D),
                                       Cube(-3.4, 0, -2.4, 1.2, 8, 0.4, LEATHER_D), Cube(2.2, 0, -2.4, 1.2, 8, 0.4, LEATHER_D)]))

# ── Sac de mineur ──
p = model("back-miner")
p.append(Part("pack", None, cubes=[
    Cube(-4.2, 2, 2.2, 8.4, 9.5, 3.4, (126, 104, 70), 0, "stitch"), Cube(-4.4, 1.6, 4.9, 8.8, 3.4, 0.9, (96, 78, 50), 0, "stitch"),
    Cube(-1, 3.6, 5.7, 2, 1.6, 0.5, (190, 190, 200), 0, "noise"), Cube(-4.9, 6.5, 3, 0.8, 4, 2.4, (96, 78, 50), 0, "stitch"),
    Cube(4.1, 6.5, 3, 0.8, 4, 2.4, (96, 78, 50), 0, "stitch"),
    Cube(3.2, -4.2, 5.4, 0.9, 12, 0.9, (140, 98, 56), 0, "noise"), Cube(1.4, -4.6, 5.2, 4.6, 1.3, 1.3, (170, 176, 190), 0, "noise"),
    Cube(0.8, -4.4, 5.3, 1.0, 1.0, 1.0, (140, 146, 160)), Cube(5.6, -4.4, 5.3, 1.0, 1.0, 1.0, (140, 146, 160))]))
p.append(Part("lamp", None, (-2.0, 0.4, 3.8, 0, 0, 0), [Cube(-1, -2.4, -1, 2, 2.4, 2, (255, 206, 90), 0, "facet"), Cube(-1.2, -2.8, -1.2, 2.4, 0.5, 2.4, (50, 44, 40)),
                                                             Cube(-1.2, -0.2, -1.2, 2.4, 0.5, 2.4, (50, 44, 40))]))
p.append(Part("straps", None, cubes=[Cube(-3.4, 0, 2.0, 1.2, 4, 0.4, LEATHER_D), Cube(2.2, 0, 2.0, 1.2, 4, 0.4, LEATHER_D),
                                       Cube(-3.4, -0.4, -2.4, 1.2, 0.4, 4.8, LEATHER_D), Cube(2.2, -0.4, -2.4, 1.2, 0.4, 4.8, LEATHER_D),
                                       Cube(-3.4, 0, -2.4, 1.2, 8, 0.4, LEATHER_D), Cube(2.2, 0, -2.4, 1.2, 8, 0.4, LEATHER_D)]))

# ───────────── Modèles réservés à l'objet (pas de rendu sur le joueur) ─────────────
def aura_item(mid, col):
    p = model(mid, 64, True)
    lt = tuple(min(255, int(v * 1.3)) for v in col)
    p.append(Part("orb", None, cubes=[
        Cube(-2.5, -2.5, -2.5, 5, 5, 5, col, 0, "facet"),
        Cube(-1.5, -5.5, -1.5, 3, 3, 3, lt, 0, "facet"), Cube(-1.5, 2.5, -1.5, 3, 3, 3, lt, 0, "facet"),
        Cube(-5.5, -1.5, -1.5, 3, 3, 3, lt, 0, "facet"), Cube(2.5, -1.5, -1.5, 3, 3, 3, lt, 0, "facet"),
        Cube(-1.5, -1.5, -5.5, 3, 3, 3, lt, 0, "facet"), Cube(-1.5, -1.5, 2.5, 3, 3, 3, lt, 0, "facet"),
        Cube(-0.6, -0.6, -2.7, 1.2, 1.2, 0.4, (255, 255, 255)),
    ]))
    p.append(Part("sparks", None, cubes=[Cube(x, y, z, 1, 1, 1, (255, 255, 235)) for x, y, z in
                                          [(-6.5, -4, 0), (5.5, 4, 1), (3, -6.5, -2), (-3, 6, -1), (0, 5.5, 5)]]))


aura_item("aura-ember", (255, 138, 61)); aura_item("aura-frost", (155, 227, 255)); aura_item("aura-royal", (255, 209, 102))


def frame_item(mid, col):
    p = model(mid, 64, True)
    dk = tuple(int(v * 0.6) for v in col)
    p.append(Part("frame", None, cubes=[
        Cube(-6, -6, -1, 12, 2, 2, col, 0, "noise"), Cube(-6, 4, -1, 12, 2, 2, col, 0, "noise"),
        Cube(-6, -4, -1, 2, 8, 2, col, 0, "noise"), Cube(4, -4, -1, 2, 8, 2, col, 0, "noise"),
        Cube(-4, -4, -0.4, 8, 8, 0.6, (24, 30, 40), 0, "stars"),
        Cube(-3, 1, -1.3, 6, 2, 0.5, dk, 0, "noise"),
        Cube(-6.4, -6.4, -1.3, 1.6, 1.6, 2.6, (255, 240, 170), 0, "facet"), Cube(4.8, -6.4, -1.3, 1.6, 1.6, 2.6, (255, 240, 170), 0, "facet"),
        Cube(-6.4, 4.8, -1.3, 1.6, 1.6, 2.6, (255, 240, 170), 0, "facet"), Cube(4.8, 4.8, -1.3, 1.6, 1.6, 2.6, (255, 240, 170), 0, "facet"),
    ]))


frame_item("frame-bronze", (201, 139, 85)); frame_item("frame-gold", (255, 209, 102))


def theme_item(mid, cols):
    p = model(mid, 64, True)
    p.append(Part("pal", None, cubes=[
        Cube(-6, 3, -6, 12, 1.5, 12, (40, 46, 58), 0, "noise"),
        Cube(-5, 0, -5, 4.5, 3, 4.5, cols[0], 0, "grad", cols[1]), Cube(0.5, 0, -5, 4.5, 3, 4.5, cols[1], 0, "grad", cols[2]),
        Cube(-5, 0, 0.5, 4.5, 3, 4.5, cols[2], 0, "grad", cols[3]), Cube(0.5, 0, 0.5, 4.5, 3, 4.5, cols[3], 0, "grad", cols[0]),
        Cube(-1, -3, -1, 2, 3, 2, (230, 235, 245), 0, "facet"),
    ]))


theme_item("theme-aurore", [(92, 230, 200), (60, 200, 255), (150, 255, 210), (40, 160, 190)])
theme_item("theme-crepuscule", [(198, 161, 255), (120, 80, 220), (60, 44, 132), (230, 130, 200)])

# ───────────────────────── textures ─────────────────────────
def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def pack(cubes, size):
    items = []
    for ci, cb in enumerate(cubes):
        w = math.ceil(2 * cb.d + 2 * cb.w) + 1
        h = math.ceil(cb.d + cb.h) + 1
        items.append((h, w, ci))
    items.sort(reverse=True)
    x = y = rowh = 0
    pos = {}
    for h, w, ci in items:
        if x + w > size:
            x = 0; y += rowh; rowh = 0
        if y + h > size:
            raise SystemExit("texture trop petite")
        pos[ci] = (x, y, w, h)
        x += w; rowh = max(rowh, h)
    return pos


def paint(img, cb, u, v, w, h, rnd):
    px = img.load()
    d = cb.d
    for yy in range(h):
        for xx in range(w):
            if yy < d:  # dessus (clair) / dessous (sombre)
                f = 1.18 if (d <= xx < d + cb.w) else 0.62
                t = 0.0
            else:
                f = 0.9 if (xx // max(1, int(d + cb.w))) % 2 else 1.0
                t = max(0.0, min(1.0, (yy - d) / max(0.5, cb.h)))
            col = cb.color
            if cb.pat == "grad" and cb.tip:
                col = tuple(int(a + (b - a) * t) for a, b in zip(cb.color, cb.tip))
            col = shade(col, f)
            if cb.pat:
                n = rnd.randint(-9, 9)
                col = tuple(max(0, min(255, q + n)) for q in col)
            if cb.pat == "stitch" and yy >= d and (xx + yy) % 4 == 0:
                col = shade(col, 0.7)
            if cb.pat == "stars" and rnd.random() < 0.07:
                col = (255, 255, 235)
            if cb.pat == "facet":
                if (xx + yy) % 3 == 0:
                    col = shade(col, 1.25)
                elif (xx - yy) % 3 == 0:
                    col = shade(col, 0.8)
            if u + xx < img.width and v + yy < img.height:
                px[u + xx, v + yy] = col + (255,)


def jf(v):
    s = ("%.3f" % v).rstrip("0").rstrip(".")
    if s in ("", "-0"):
        s = "0"
    return s + "F"


java = ["""package fr.emero.mod;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

/** GÉNÉRÉ par gen_cosmetics.py — modèles 3D (multi-cubes) des cosmétiques. Ne pas modifier à la main. */
final class CosmeticModels {
   private CosmeticModels() {
   }

   static ModelLayerLocation loc(String id) {
      return new ModelLayerLocation(Identifier.fromNamespaceAndPath("emero", id), "main");
   }

   static Identifier texture(String id) {
      return Identifier.fromNamespaceAndPath("emero", "textures/cosmetic/" + id + ".png");
   }

   static final String[] IDS = {""" + ", ".join('"%s"' % k for k in MODELS if k not in ITEM_ONLY) + """};

   static LayerDefinition definition(String id) {
      return switch (id) {"""]
for k in MODELS:
    if k in ITEM_ONLY: continue
    java.append('         case "%s" -> %s();' % (k, k.replace("-", "_")))
java.append("""         default -> throw new IllegalArgumentException(id);
      };
   }
""")

POS = {}
for mid, (parts, size) in MODELS.items():
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    rnd = random.Random(sum(ord(ch) for ch in mid))
    allc = [cb for pt in parts for cb in pt.cubes]
    pos = pack(allc, size)
    for ci, cb in enumerate(allc):
        u, v, w, h = pos[ci]
        paint(img, cb, u, v, w, h, rnd)
    img.save(os.path.join(TEX, mid + ".png"))
    POS[mid] = pos
    if mid in ITEM_ONLY:
        continue
    java.append("   private static LayerDefinition %s() {" % mid.replace("-", "_"))
    java.append("      MeshDefinition mesh = new MeshDefinition();")
    java.append("      PartDefinition root = mesh.getRoot();")
    idx = 0
    for pt in parts:
        par = "root" if pt.parent is None else "p_" + pt.parent
        b = "CubeListBuilder.create()"
        for cb in pt.cubes:
            u, v, _, _ = pos[idx]
            idx += 1
            g = "CubeDeformation.NONE" if cb.grow == 0 else "new CubeDeformation(%s)" % jf(cb.grow)
            b += "\n         .texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s, %s)" % (
                u, v, jf(cb.x), jf(cb.y), jf(cb.z), jf(cb.w), jf(cb.h), jf(cb.d), g)
        x, y, z, rx, ry, rz = pt.pose
        java.append("      PartDefinition p_%s = %s.addOrReplaceChild(\"%s\", %s,\n         PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s));" % (
            pt.name, par, pt.name, b, jf(x), jf(y), jf(z), jf(rx), jf(ry), jf(rz)))
    java.append("      return LayerDefinition.create(mesh, %d, %d);" % (size, size))
    java.append("   }\n")
java.append("}")
open(JAVA, "w").write("\n".join(java) + "\n")

# ───────────── modèles 3D des objets (même cubes que sur le joueur) ─────────────
import json
A = os.path.join(OUT, "src/main/resources/assets/emero")
ITEM_NAME = {"armor-helm": "emero_helmet", "armor-chest": "emero_chestplate", "armor-legs": "emero_leggings", "armor-boots": "emero_boots"}
COMPOSE = {"armor-chest": [("armor-chest", 0, 0, 0), ("armor-pauld-r", -5, 2, 0), ("armor-pauld-l", 5, 2, 0)],
           "armor-legs": [("armor-legs", -1.9, 12, 0), ("armor-legs", 1.9, 12, 0)],
           "armor-boots": [("armor-boots", -1.9, 12, 0), ("armor-boots", 1.9, 12, 0)]}


def collect(mid, dx=0, dy=0, dz=0):
    """Cubes d'un modèle avec la position absolue de chaque pièce (les rotations sont ignorées)."""
    parts, size = MODELS[mid]
    offs = {None: (0, 0, 0)}
    out = []
    ci = 0
    for pt in parts:
        po = offs[pt.parent]
        o = (po[0] + pt.pose[0], po[1] + pt.pose[1], po[2] + pt.pose[2])
        offs[pt.name] = o
        for cb in pt.cubes:
            out.append((mid, size, ci, cb, o[0] + dx, o[1] + dy, o[2] + dz))
            ci += 1
    return out


def face_uv(u0, v0, w, h, d, S):
    k = 16.0 / S
    def r(a, b, c, e): return [round(a * k, 4), round(b * k, 4), round(c * k, 4), round(e * k, 4)]
    return {
        "north": r(u0 + d, v0 + d, u0 + d + w, v0 + d + h),
        "south": r(u0 + 2 * d + w, v0 + d, u0 + 2 * d + 2 * w, v0 + d + h),
        "east": r(u0, v0 + d, u0 + d, v0 + d + h),
        "west": r(u0 + d + w, v0 + d, u0 + 2 * d + w, v0 + d + h),
        "up": r(u0 + d, v0, u0 + d + w, v0 + d),
        "down": r(u0 + d + w, v0, u0 + d + 2 * w, v0 + d),
    }


for mid in MODELS:
    if mid in ("armor-pauld-r", "armor-pauld-l"):
        continue
    name = ITEM_NAME.get(mid, mid.replace("-", "_"))
    if mid in COMPOSE:
        cubes = [c for (m, dx, dy, dz) in COMPOSE[mid] for c in collect(m, dx, dy, dz)]
    else:
        cubes = collect(mid)
    # texture : un atlas par modèle ; pour les assemblages, on utilise celui du modèle principal
    if mid in COMPOSE:
        cubes = [c for c in cubes if c[0] == mid]  # les pièces annexes ont leur propre atlas : pour rester simple, seules celles du modèle principal sont dessinées avec lui
        extra = [c for (m, dx, dy, dz) in COMPOSE[mid] if m != mid for c in collect(m, dx, dy, dz)]
    else:
        extra = []
    allc = cubes + extra
    # boîte englobante dans l'espace de l'objet : x et y inversés (même transformation que le rendu sur le joueur)
    lo = [1e9] * 3; hi = [-1e9] * 3
    for (_, _, _, cb, ox, oy, oz) in allc:
        x0, x1 = -(ox + cb.x + cb.w), -(ox + cb.x)
        y0, y1 = -(oy + cb.y + cb.h), -(oy + cb.y)
        z0, z1 = oz + cb.z, oz + cb.z + cb.d
        for i, (a, b) in enumerate(((x0, x1), (y0, y1), (z0, z1))):
            lo[i] = min(lo[i], a); hi[i] = max(hi[i], b)
    ctr = [(lo[i] + hi[i]) / 2 for i in range(3)]
    dim = max(hi[i] - lo[i] for i in range(3))
    sc = min(1.6, 14.0 / dim)
    # une texture par modèle source : les cubes d'un assemblage viennent de plusieurs atlas, on les fusionne
    atlases = sorted({c[0] for c in allc})
    textures = {}
    for k, m in enumerate(atlases):
        tname = "%s_tex%d" % (name, k) if len(atlases) > 1 else name + "_model"
        src_png = os.path.join(TEX, m + ".png")
        dst_dir = os.path.join(A, "textures/item")
        os.makedirs(dst_dir, exist_ok=True)
        Image.open(src_png).save(os.path.join(dst_dir, tname + ".png"))
        textures[m] = ("t%d" % k, "emero:item/" + tname, MODELS[m][1])
    elems = []
    for (m, size, ci, cb, ox, oy, oz) in allc:
        u0, v0, _, _ = POS[m][ci]
        x0, x1 = -(ox + cb.x + cb.w), -(ox + cb.x)
        y0, y1 = -(oy + cb.y + cb.h), -(oy + cb.y)
        z0, z1 = oz + cb.z, oz + cb.z + cb.d
        key = textures[m][0]
        uv = face_uv(u0, v0, cb.w, cb.h, cb.d, size)
        elems.append({
            "from": [round(8 + sc * (x0 - ctr[0]), 3), round(8 + sc * (y0 - ctr[1]), 3), round(8 + sc * (z0 - ctr[2]), 3)],
            "to": [round(8 + sc * (x1 - ctr[0]), 3), round(8 + sc * (y1 - ctr[1]), 3), round(8 + sc * (z1 - ctr[2]), 3)],
            "faces": {f: {"uv": uv[f], "texture": "#" + key} for f in ("north", "south", "east", "west", "up", "down")}})
    tex = {v[0]: v[1] for v in textures.values()}
    tex["particle"] = list(tex.values())[0]
    model_json = {"parent": "minecraft:block/block", "textures": tex, "elements": elems,
                  "display": {"gui": {"rotation": [28, 215, 0], "scale": [0.85, 0.85, 0.85]},
                              "ground": {"scale": [0.5, 0.5, 0.5], "translation": [0, 3, 0]},
                              "fixed": {"rotation": [0, 180, 0], "scale": [0.75, 0.75, 0.75]},
                              "thirdperson_righthand": {"rotation": [0, 0, 0], "scale": [0.45, 0.45, 0.45], "translation": [0, 3, 1]},
                              "firstperson_righthand": {"rotation": [0, -30, 0], "scale": [0.5, 0.5, 0.5], "translation": [1, 2, 0]},
                              "head": {"rotation": [0, 180, 0], "scale": [1, 1, 1]}}}
    os.makedirs(os.path.join(A, "models/item"), exist_ok=True)
    json.dump(model_json, open(os.path.join(A, "models/item", name + ".json"), "w"), indent=1)
    os.makedirs(os.path.join(A, "items"), exist_ok=True)
    json.dump({"model": {"type": "minecraft:model", "model": "emero:item/" + name}}, open(os.path.join(A, "items", name + ".json"), "w"))
print("objets 3D :", len([m for m in MODELS if m not in ("armor-pauld-r", "armor-pauld-l")]))
print("ok", len(MODELS), "modèles")
