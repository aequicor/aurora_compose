"""Capture exactly the Heartbeat-v2 source used by the geometry test in an isolated tree."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile

REVISION = "da87a37bf67eef35cb2d67ae7fc83f9ef0df216f"
HOVER_REVISION = "ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47"
HERE = Path(__file__).resolve().parent
DEST = Path("desktopApp/build/visual-gate/agent-chat/heartbeat-golos").resolve()
TEST_PATH = "src/jvmTest/kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("heartbeat", type=Path, nargs="?", default=Path("../Heartbeat-v2"))
    parser.add_argument("--offline", action="store_true")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--hover", action="store_true", help="Record the six native pointer trajectories")
    mode.add_argument("--paired", action="store_true", help="Record the prompt, answer and disclosure together")
    mode.add_argument("--wizard", action="store_true", help="Record the three-step settings dropdown")
    mode.add_argument("--quotes", action="store_true", help="Record native text/quote caret transitions")
    args = parser.parse_args()
    revision = HOVER_REVISION if args.hover or args.paired or args.quotes else REVISION
    if args.paired:
        test = "PairedMotionReferenceTest"
        manifest = json.loads((HERE / "paired-reference.json").read_text())
        manifest.update(json.loads((HERE / "markdown-reference.json").read_text()))
        dest = DEST.parents[1] / "chat-motion/heartbeat"
        folder = "paired-motion"
    elif args.quotes:
        test = "InlineQuoteReferenceTest"
        folder = "inline-quote"
        manifest = json.loads((HERE / "inline-quote-reference.json").read_text())
        dest = DEST.parents[1] / "ai-chat/quote/heartbeat"
    elif args.wizard:
        test = "WizardReferenceTest"
        folder = "wizard"
        wizard = json.loads((HERE / "wizard-reference.json").read_text())
        revision = wizard["revision"]
        manifest = wizard["captures"]
        dest = DEST.parents[1] / "ai-chat/wizard/heartbeat"
    elif args.hover:
        test = "HoverReferenceTest"
        folder = "hover-chat"
        manifest = json.loads((HERE / "hover-reference.json").read_text())
        dest = DEST.parents[1] / "chat-hover/heartbeat"
    else:
        test = "ChatReferenceCaptureTest"
        folder = "golos-chat"
        entries = json.loads((HERE / "heartbeat.json").read_text())
        manifest = {v["file"]: v["sha256"] for v in entries.values()}
        dest = DEST
    with tempfile.TemporaryDirectory(prefix="aurora-hb-capture-") as work:
        root = Path(work)
        source = root / "source.tar"
        subprocess.run(["git", "-C", str(args.heartbeat), "archive", "-o", str(source), revision,
                        "--", ".", ":!design/previews", ":!site"], check=True)
        subprocess.run(["tar", "-xf", str(source), "-C", str(root)], check=True)
        module = root / "features/ai-studio/ui/compose"
        fixture = module / TEST_PATH / (test + ".kt")
        fixture.parent.mkdir(exist_ok=True, parents=True)
        shutil.copyfile(HERE / (fixture.name + ".in"), fixture)
        if args.wizard:
            component = module / TEST_PATH.replace("jvmTest", "commonMain") / "AuroraChatEngineParameters.kt"
            for item, key in [(fixture, "fixture"), (component, "source")]:
                if hashlib.sha256(item.read_bytes()).hexdigest() != wizard[key]:
                    raise ValueError(f"Unexpected wizard reference source in {item.name}")
        if args.quotes:
            # Construct immutable domain values in their declaring module. Only the
            # isolated test build receives this factory. The editor is unchanged.
            factory = root / ("features/ai-studio/impl/src/jvmMain/kotlin/io/github/aequicor/"
                              "heartbeat/features/aistudio/presentation/chat/InlineQuoteFixture.kt")
            factory.parent.mkdir(exist_ok=True, parents=True)
            shutil.copyfile(HERE / "InlineQuoteFixture.kt.in", factory)
        gradle = root / ("gradlew.bat" if os.name == "nt" else "gradlew")
        cmd = [str(gradle), "--no-configuration-cache", "--console=plain", "--max-workers=3",
               ":features:ai-studio:ui:compose:jvmTest", "--tests", "*" + test, "--rerun"]
        if args.offline:
            cmd.append("--offline")
        subprocess.run(cmd, cwd=root, check=True)
        rendered = module / "build" / folder
        for name, expected in manifest.items():
            file = rendered / name
            if hashlib.sha256(file.read_bytes()).hexdigest() != expected:
                raise ValueError(f"Reference mismatch for {file.name}. Check Skia and platform fonts.")
        dest.mkdir(exist_ok=True, parents=True)
        for name in manifest:
            shutil.copyfile(rendered / name, dest / name)
        print(f"{len(manifest)} verified reference files in {dest}")


if __name__ == "__main__":
    main()
