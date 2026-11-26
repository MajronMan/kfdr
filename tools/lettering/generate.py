"""Builds kfdr's drafting lettering from NormStroke, an ISO 3098 type B single-line font (CC0).

NormStroke only exists as pen paths. This script strokes every path with a round pen of width
STROKE (ISO 3098 type B: d = h / 10, with cap height h = 720 units), slants it 15 degrees before
stroking so the pen stays round, moves the baseline to y = 0, tightens the spacing to the
standard's a = 2d, and draws the few glyphs the app needs that NormStroke lacks.

Run from the repository root, with fonttools and skia-pathops installed:

    python3 tools/lettering/generate.py

It writes shared/src/commonMain/composeResources/font/normstroke_slanted.ttf.
"""
import math
from pathlib import Path

import pathops
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

HERE = Path(__file__).parent
SOURCE = HERE / "NormStroke_pseudoclosed.ttf"
OUTPUT = HERE.parents[1] / "shared/src/commonMain/composeResources/font/normstroke_slanted.ttf"

FAMILY = "NormStroke Kfdr"
STYLE = "Italic"
SLANT_DEG = 15.0
CAP_HEIGHT = 720
STROKE = CAP_HEIGHT / 10
BASELINE = 40  # NormStroke draws its baseline at y = 40.
# NormStroke leaves 120 units either side of each stroke's centre line; with the pen's radius that
# is a gap of 168 between letters. The standard's 2d is 144, so each side loses 12.
TIGHTEN = 12


class OpenContours:
    """Pen filter for NormStroke's "pseudoclosed" contours: the closing segment is not drawn."""

    def __init__(self, pen):
        self.pen = pen

    def moveTo(self, p):
        self.pen.moveTo(p)

    def lineTo(self, p):
        self.pen.lineTo(p)

    def curveTo(self, *p):
        self.pen.curveTo(*p)

    def qCurveTo(self, *p):
        self.pen.qCurveTo(*p)

    def closePath(self):
        self.pen.endPath()

    def endPath(self):
        self.pen.endPath()

    def addComponent(self, *a):
        raise RuntimeError("components are decomposed by the glyph set")


def circle(pen, cx, cy, r):
    k = 0.5523 * r
    pen.moveTo((cx + r, cy))
    pen.curveTo((cx + r, cy + k), (cx + k, cy + r), (cx, cy + r))
    pen.curveTo((cx - k, cy + r), (cx - r, cy + k), (cx - r, cy))
    pen.curveTo((cx - r, cy - k), (cx - k, cy - r), (cx, cy - r))
    pen.curveTo((cx + k, cy - r), (cx + r, cy - k), (cx + r, cy))
    pen.closePath()


def line(pen, *points):
    pen.moveTo(points[0])
    for p in points[1:]:
        pen.lineTo(p)
    pen.endPath()


def dot(pen, x, y):
    # NormStroke's period is a 40-unit stroke; with the round pen it reads as a dot.
    line(pen, (x, y), (x, y + 40))


def tick(pen, x):
    """A quotation tick, as NormStroke draws its straight quote."""
    line(pen, (x, 600), (x + 40, 760))


def acute(width, top=720):
    """NormStroke's acute, centred over a glyph of [width]: 720 over lowercase, 960 over capitals."""
    return lambda p: line(p, (width / 2 - 80, top), (width / 2 + 80, top + 120))


def ogonek(x):
    """NormStroke's ogonek (from Ą): a short diagonal hanging from the baseline at [x]."""
    return lambda p: line(p, (x, 40), (x - 40, -120))


# Added glyphs, in NormStroke's own coordinates (baseline at y = 40, x-height 520, cap 760):
# name -> (unicode, base glyph or None, advance width (None: the base's), drawing added to the base).
EXTRA = {
    "periodcentered": (0x00B7, None, 240, lambda p: dot(p, 120, 260)),
    "endash": (0x2013, None, 720, lambda p: line(p, (120, 280), (600, 280))),
    "emdash": (0x2014, None, 1000, lambda p: line(p, (120, 280), (880, 280))),
    "ellipsis": (0x2026, None, 600, lambda p: (dot(p, 120, 40), dot(p, 300, 40), dot(p, 480, 40))),
    "guilsinglleft": (0x2039, None, 440, lambda p: line(p, (320, 160), (120, 280), (320, 400))),
    "guilsinglright": (0x203A, None, 440, lambda p: line(p, (120, 160), (320, 280), (120, 400))),
    "degree": (0x00B0, None, 400, lambda p: circle(p, 200, 660, 80)),
    "minus": (0x2212, None, 560, lambda p: line(p, (120, 280), (440, 280))),
    # Typographic quotes: phones substitute them as people type notes.
    "quoteleft": (0x2018, None, 280, lambda p: tick(p, 120)),
    "quoteright": (0x2019, None, 280, lambda p: tick(p, 120)),
    "quotedblleft": (0x201C, None, 400, lambda p: (tick(p, 120), tick(p, 240))),
    "quotedblright": (0x201D, None, 400, lambda p: (tick(p, 120), tick(p, 240))),
    # Polish letters NormStroke lacks, from its own acute, dot and ogonek.
    "aogonek": (0x0105, "a", None, ogonek(440)),
    "eogonek": (0x0119, "e", None, ogonek(400)),
    "Eogonek": (0x0118, "E", None, ogonek(480)),
    "sacute": (0x015B, "s", None, None),  # acute added below, once the base width is known
    "zacute": (0x017A, "z", None, None),
    "zdotaccent": (0x017C, "z", None, lambda p: dot(p, 280, 700)),
    "Lslash": (0x0141, "L", None, lambda p: line(p, (40, 340), (240, 480))),  # the bar of NormStroke's ł
}


def stroked(draw, skew):
    centre = pathops.Path()
    # Baseline to 0, then slant about the baseline: x' = x + (y - BASELINE) * tan(slant).
    draw(TransformPen(centre.getPen(), (1, 0, skew, 1, -BASELINE * skew - TIGHTEN, -BASELINE)))
    tt = TTGlyphPen(None)
    if len(centre) > 0:
        centre.stroke(STROKE, pathops.LineCap.ROUND_CAP, pathops.LineJoin.ROUND_JOIN, 4)
        centre.convertConicsToQuads()
        centre.simplify(fix_winding=True)
        centre.draw(Cu2QuPen(tt, max_err=1.0, reverse_direction=True))
    return tt.glyph()


def main():
    skew = math.tan(math.radians(SLANT_DEG))
    font = TTFont(SOURCE)
    glyphs = font.getGlyphSet()
    glyf, hmtx = font["glyf"], font["hmtx"]
    cmap = font.getBestCmap()

    built = {name: stroked(lambda pen, n=name: glyphs[n].draw(OpenContours(pen)), skew) for name in font.getGlyphOrder()}
    widths = {name: hmtx[name][0] for name in built}
    for name, (code, base, width, extra) in EXTRA.items():
        if code in cmap:
            continue
        width = width if width is not None else hmtx[base][0]
        if extra is None:
            extra = acute(width)

        def draw(pen, base=base, extra=extra):
            if base is not None:
                glyphs[base].draw(OpenContours(pen))
            extra(pen)

        built[name] = stroked(draw, skew)
        widths[name] = width
        font.setGlyphOrder(font.getGlyphOrder() + [name])
        for table in font["cmap"].tables:
            if table.isUnicode():
                table.cmap[code] = name

    for name, g in built.items():
        glyf[name] = g
        g.recalcBounds(glyf)
        width = max(0, widths[name] - 2 * TIGHTEN) if widths[name] else 0
        hmtx[name] = (width, getattr(g, "xMin", 0))

    names = font["name"]
    for rec in list(names.names):
        value = {1: FAMILY, 16: FAMILY, 2: STYLE, 17: STYLE, 4: f"{FAMILY} {STYLE}", 6: f"{FAMILY}-{STYLE}".replace(" ", "")}
        if rec.nameID in value:
            names.setName(value[rec.nameID], rec.nameID, rec.platformID, rec.platEncID, rec.langID)

    ascent, descent = 900, 260
    font["hhea"].ascent, font["hhea"].descent, font["hhea"].lineGap = ascent, -descent, 0
    os2 = font["OS/2"]
    os2.sTypoAscender, os2.sTypoDescender, os2.sTypoLineGap = ascent, -descent, 0
    os2.usWinAscent, os2.usWinDescent = ascent, descent
    os2.sCapHeight, os2.sxHeight = CAP_HEIGHT, 480
    font["post"].italicAngle = -SLANT_DEG
    font.save(OUTPUT)
    print(f"wrote {OUTPUT.relative_to(HERE.parents[1])}")


if __name__ == "__main__":
    main()
