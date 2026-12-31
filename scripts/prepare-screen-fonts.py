"""Build the web fonts from Aurora's bundled static faces.

Run manually when the source fonts change. The generated TTFs are checked in,
so normal builds and the browser do not need Python or FreeType installed.

    python3 -m pip install fonttools==4.69.1 freetype-py==2.5.1
    python3 scripts/prepare-screen-fonts.py
"""
from ctypes import byref, c_short, c_ubyte
from pathlib import Path

from fontTools import varLib
from fontTools.designspaceLib import DesignSpaceDocument
from fontTools.otlLib.builder import buildStatTable
from fontTools.ttLib import TTFont
from fontTools.ttLib.tables._g_l_y_f import GlyphCoordinates
from freetype import FT_Outline, FT_Outline_EmboldenXY, FT_Vector

ROOT = Path(__file__).resolve().parents[1] / "uikit/core/src"
SOURCE = ROOT / "commonMain/composeResources/font"
OUTPUT = ROOT / "webMain/composeResources/font"
MAX_GRADE = 130


def thicken(font):
    """Increase stroke coverage without changing advances, kerning or baselines."""
    glyphs = font["glyf"]
    # A 100-unit weight step on these faces is about 0.02 em at the stem.
    strength = round(font["head"].unitsPerEm * MAX_GRADE / 5000)
    half = strength // 2
    for name in glyphs.keys():
        glyph = glyphs[name]
        if glyph.numberOfContours <= 0:  # Composites already share the adjusted outlines.
            continue
        size = len(glyph.coordinates)
        outline = FT_Outline(
            glyph.numberOfContours, size,
            (FT_Vector * size)(*(FT_Vector(x, y) for x, y in glyph.coordinates)),
            (c_ubyte * size)(*glyph.flags),
            (c_short * glyph.numberOfContours)(*glyph.endPtsOfContours), 0,
        )
        if FT_Outline_EmboldenXY(byref(outline), strength, strength):
            raise ValueError(f"Invalid outline for {name}")
        # FreeType expands towards the top right. Keep each glyph centered in its cell.
        glyph.coordinates = GlyphCoordinates(
            (outline.points[i].x - half, outline.points[i].y - half) for i in range(size)
        )

    for name in glyphs.keys():
        glyph = glyphs[name]
        if glyph.numberOfContours:
            glyph.recalcBounds(glyphs)
            advance, _ = font["hmtx"][name]
            font["hmtx"][name] = (advance, glyph.xMin)


def build(source, target, family, weights):
    design = DesignSpaceDocument()
    design.addAxisDescriptor(name="Weight", tag="wght", minimum=400, default=400, maximum=max(weights))
    design.addAxisDescriptor(name="Grade", tag="GRAD", minimum=0, default=0, maximum=MAX_GRADE)
    for grade in (0, MAX_GRADE):
        for weight, style in weights.items():
            path = SOURCE / f"{source}_{style}.ttf"
            font = TTFont(path, recalcTimestamp=False)
            if "STAT" in font:
                del font["STAT"]
            if grade:
                thicken(font)
            design.addSourceDescriptor(
                name=f"{family} {style} {grade}", path=str(path), font=font,
                location={"Weight": weight, "Grade": grade},
            )

    result, _, _ = varLib.build(design)
    result.recalcTimestamp = False
    names = result["name"]
    postscript = family.replace(" ", "") + "-Regular"
    for key, value in {
        1: family, 2: "Regular", 3: "1.000;AURR;" + postscript,
        4: family + " Regular", 5: "Version 1.000", 6: postscript,
        13: "Licensed under the SIL Open Font License, Version 1.1.",
        14: "https://openfontlicense.org",
    }.items():
        names.removeNames(nameID=key)
        names.setName(value, key, 3, 1, 0x409)
    buildStatTable(result, [
        dict(tag="wght", name="Weight", values=[
            dict(value=w, name=style.title(), flags=2 if w == 400 else 0)
            for w, style in weights.items()
        ]),
        dict(tag="GRAD", name="Grade"),
    ])
    result.save(OUTPUT / f"{target}.ttf")


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    build("inter", "aurora_screen", "Aurora Screen", {400: "regular", 500: "medium", 600: "semibold"})
    build("jetbrains_mono", "aurora_screen_mono", "Aurora Screen Mono", {400: "regular", 500: "medium"})
