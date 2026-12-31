#!/usr/bin/env python3
"""Export the tested token snapshot, or materialize an imported snapshot in a separate directory."""
import argparse
import json
import math
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "uikit/core/src/commonMain/kotlin/ru/aequicor/uikit"
SNAPSHOT = ROOT / "shared/build/aurora/tokens.tsv"


def snapshot():
    if not SNAPSHOT.exists():
        raise SystemExit("First run ./gradlew :shared:jvmTest")
    tokens = {}
    for line in SNAPSHOT.read_text().splitlines():
        key, kind, raw = line.split("\t")
        if kind in ("argb", "fontFamily"):
            value = raw
        elif kind == "bezier":
            value = [float(v) for v in raw.split(",")]
        else:
            value = json.loads(raw)
        tokens[key] = dict(kind=kind, value=value)
    return tokens


def validate(data, reference):
    if data.get("format") != "aurora-1" or data["tokens"].keys() != reference.keys():
        raise ValueError("Incompatible version or missing/extra tokens")
    for key, entry in data["tokens"].items():
        kind, value = entry["kind"], entry["value"]
        if kind != reference[key]["kind"]:
            raise ValueError(key)
        if kind == "argb":
            valid = isinstance(value, str) and re.fullmatch("[0-9a-fA-F]{8}", value)
        elif kind == "fontFamily":
            valid = value == reference[key]["value"]
        elif kind == "bezier":
            valid = isinstance(value, list) and len(value) == 4 and all(
                type(v) in (int, float) and math.isfinite(v) and abs(v) <= 100 for v in value
            ) and all(0 <= value[i] <= 1 for i in (0, 2))
        else:
            valid = type(value) in (float, int) and math.isfinite(value) and 0 <= value <= 1_000_000
            if kind in ("percent", "ms", "fontWeight"):
                valid = valid and type(value) == int
            if kind == "percent":
                valid = valid and value <= 50
            if kind == "fontWeight":
                valid = valid and 1 <= value <= 1000
            if kind in ("sp", "number"):
                valid = valid and value > 0
        if not valid:
            raise ValueError(f"Invalid token {key}")


def dtcg(tokens):
    output = {}
    for path, entry in tokens.items():
        kind, value = entry["kind"], entry["value"]
        group = output
        parts = path.split(".")
        for part in parts[:-1]:
            group = group.setdefault(part, {})
        token = group[parts[-1]] = {}
        if kind == "argb":
            a, r, g, b = bytes.fromhex(value)
            kind, value = "color", dict(colorSpace="srgb", components=[x / 255 for x in (r, g, b)], alpha=a / 255)
        elif kind in ("sp", "dp", "percent"):
            token["$extensions"] = {"ru.aequicor.aurora": {"unit": kind}}
            if kind == "percent":
                kind, value = "number", value / 100
            else:
                kind, value = "dimension", dict(value=value, unit="px")
        elif kind == "ms":
            kind, value = "duration", dict(value=value, unit="ms")
        elif kind == "bezier":
            kind = "cubicBezier"
        token.update({"$type": kind, "$value": value})
    return output


def kotlin(tokens, dest):
    """Emit a standalone provider with an explicit host font and touch scale."""
    def standalone(code):
        return code.replace("import ru.aequicor.uikit.tokens.AuroraInternalApi\n", "").replace("@AuroraInternalApi\n", "")

    dest.mkdir(parents=True, exist_ok=True)
    values = {key: t["value"] for key, t in tokens.items()}
    for name in ("AuroraColors", "AuroraSpacing", "AuroraShapes", "AuroraMotion", "AuroraTypography"):
        path = SOURCE / "tokens" / (name + ".kt")
        (dest / path.name).write_text(standalone(path.read_text()))
    (dest / "ThemeMode.kt").write_text((SOURCE / "theme/ThemeMode.kt").read_text())
    (dest / "AuroraFocus.kt").write_text(
        (ROOT / "shared/uikit/design/focus/commonMain/AuroraFocus.kt").read_text()
    )
    for name in ("AuroraIndication.kt", "KeyboardFocus.kt"):
        (dest / name).write_text(standalone((SOURCE / "primitives" / name).read_text()))
    def fields(prefix):
        return {k[len(prefix)+1:]: v for k, v in values.items() if k.startswith(prefix + ".")}
    def args(mapping):
        return "".join(f"    {key} = {expr},\n" for key, expr in mapping.items())
    palette = "package ru.aequicor.uikit.tokens\n\nimport androidx.compose.ui.graphics.Color\n\n"
    for mode in ("light", "dark", "monochromeLight", "monochromeDark"):
        palette += f"fun aurora{mode[0].upper() + mode[1:]}Colors() = AuroraColors(\n"
        palette += args({k: f"Color(0x{v})" for k,v in fields("colors."+mode).items()}) + ")\n"
    (dest / "AuroraColorSchemes.kt").write_text(palette)
    depth = "package ru.aequicor.uikit.tokens\n\nimport androidx.compose.ui.unit.dp\n\nobject AuroraDepth {\n"
    depth += "".join(f"    val {k} = {v}.dp\n" for k,v in fields("depth").items())
    (dest / "AuroraDepth.kt").write_text(depth + "}\n")
    shape_file = dest / "AuroraShapes.kt"
    shape_file.write_text(re.sub(r"percent = \d+", "percent = " + str(values["shapes.pill"]), shape_file.read_text()))
    src = (SOURCE / "theme/AuroraTheme.kt").read_text().split("@Composable\nfun AuroraTheme(")[0]
    src = "\n".join(s for s in src.splitlines() if not s.startswith(("import aurora_compose", "import ru.aequicor.aurora.core.resources", "import org.jetbrains.compose.resources", "import ru.aequicor.getPlatform")))
    src = src.replace("getPlatform().usesTouchLayout", "false").replace("import androidx.compose.ui.text.font.FontVariation",
        "import androidx.compose.ui.unit.dp\nimport androidx.compose.foundation.shape.RoundedCornerShape\n"
        "import androidx.compose.animation.core.*\nimport kotlin.time.Duration.Companion.milliseconds")
    src += "\n\nprivate val spacing = AuroraSpacing(\n" + args({k:f"{v}.dp" for k,v in fields("spacing").items()}) + ")\n"
    src += "private val shapes = AuroraShapes(\n" + args({k:f"RoundedCornerShape({v}.dp)" for k,v in fields("shapes").items() if k!="pill"}) + ")\n"
    motion = {}
    for k,v in fields("motion").items():
        if isinstance(v,list):
            motion[k] = "CubicBezierEasing(" + ", ".join(f"{x}f" for x in v) + ")"
        elif "." not in k:
            motion[k] = f"{v}.milliseconds"
        elif k.endswith(".stiffness"):
            name = k.split(".")[0]
            ratio = values[f"motion.{name}.dampingRatio"]
            motion[name] = f"spring(stiffness = {v}f, dampingRatio = {ratio}f)"
    src += "private val motion = AuroraMotion(\n" + args(motion) + ")\n"
    for mode in ("desktop","touch"):
        styles = {}
        for key in fields("type."+mode):
            name = key.split(".")[0]
            group = fields(f"type.{mode}.{name}")
            styles[name] = f'base.{name}.copy(fontSize = {group["size"]}.sp, lineHeight = {group["lineHeight"]}.sp, fontWeight = FontWeight({group["weight"]}))'
        src += f"private fun {mode}Type(base: AuroraTypography) = base.copy(\n" + args(styles) + ")\n"
    src += """
@Composable
fun AuroraTheme(themeMode: ThemeMode, font: FontFamily = FontFamily.SansSerif, touch: Boolean = false,
                palette: AuroraPalette = LocalAuroraPalette.current, content: @Composable () -> Unit) {
    val colors = when (palette) {
        AuroraPalette.Classic -> if (themeMode.isDark) auroraDarkColors() else auroraLightColors()
        AuroraPalette.Monochrome -> if (themeMode.isDark) auroraMonochromeDarkColors() else auroraMonochromeLightColors()
    }
    val typography = remember(font, touch) {
        val base = AuroraTypography.heartbeat(font, touch)
        if (touch) touchType(base) else desktopType(base)
    }
    val parent = LocalFocusNavigation.current
    val navigation = parent ?: remember { FocusNavigation() }
    CompositionLocalProvider(
        LocalAuroraPalette provides palette,
        LocalFocusNavigation provides navigation,
        LocalIndication provides remember { AuroraIndication() },
        LocalTextSelectionColors provides TextSelectionColors(colors.info, colors.info.copy(alpha = .25f)),
        LocalAuroraColors provides colors, LocalAuroraTypography provides typography,
        LocalAuroraSpacing provides spacing, LocalAuroraShapes provides shapes,
        LocalAuroraMotion provides motion, LocalContentColor provides colors.textPrimary,
        LocalTextStyle provides typography.body,
    ) {
        if (parent == null) Box(navigation.observer, propagateMinConstraints = true) { content() }
        else content()
    }
}
"""
    (dest / "AuroraTheme.kt").write_text(standalone(src))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--import-json", type=Path)
    parser.add_argument("--out", type=Path, default=ROOT / "build/aurora-theme")
    args = parser.parse_args()
    defaults = snapshot()
    data = json.loads(args.import_json.read_text()) if args.import_json else dict(format="aurora-1", tokens=defaults)
    validate(data, defaults)
    out = args.out
    out.mkdir(parents=True, exist_ok=True)
    kotlin(data["tokens"], out / "kotlin")
    for name, content in [("aurora.json", data), ("aurora.tokens.json", dtcg(data["tokens"]))]:
        (out / name).write_text(json.dumps(content, indent=2, ensure_ascii=False, allow_nan=False) + "\n")
    print(f"{len(defaults)} tokens written to {out}")


if __name__ == "__main__":
    main()
