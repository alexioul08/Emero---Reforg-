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


def model(mid, size=64):
    parts = []
    MODELS[mid] = (parts, size)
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
def cape(mid, base, tip, trim, widths, collar_color, brooch, stars=False, tails=False):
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
                Cube(xx, 0, 0.1, 1.9, ln, 1.0, tip, 0, "stars", tip)]))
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

   static final String[] IDS = {""" + ", ".join('"%s"' % k for k in MODELS) + """};

   static LayerDefinition definition(String id) {
      return switch (id) {"""]
for k in MODELS:
    java.append('         case "%s" -> %s();' % (k, k.replace("-", "_")))
java.append("""         default -> throw new IllegalArgumentException(id);
      };
   }
""")

for mid, (parts, size) in MODELS.items():
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    rnd = random.Random(sum(ord(ch) for ch in mid))
    allc = [cb for pt in parts for cb in pt.cubes]
    pos = pack(allc, size)
    for ci, cb in enumerate(allc):
        u, v, w, h = pos[ci]
        paint(img, cb, u, v, w, h, rnd)
    img.save(os.path.join(TEX, mid + ".png"))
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
print("ok", len(MODELS), "modèles")
