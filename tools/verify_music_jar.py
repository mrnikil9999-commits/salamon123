#!/usr/bin/env python3
"""Verify the shipped main mod JAR includes original assets and no ASM shadow copies."""
from pathlib import Path
import sys, zipfile, json
root = Path(__file__).resolve().parents[1]
jars = [p for p in (root / "build" / "libs").glob("*.jar")
        if not p.name.endswith("-sources.jar")]
if len(jars) != 1:
    raise SystemExit("Expected exactly one main JAR: " + str(jars))
required = [
    "fabric.mod.json",
    "zenith/zov/music/MusicRenderer.class",
    "zenith/zov/music/graphics/ZenithSdf.class",
    "zenith/zov/music/graphics/ZenithMsdfFont.class",
    "zenith/zov/music/graphics/ZenithBackdropBlur.class",
    "zenith/zov/music/graphics/ZenithKawase.class",
    "assets/zenithmusic/shaders/post/kawase_down.fsh",
    "assets/zenithmusic/shaders/post/kawase_up.fsh",
    "assets/zenithmusic/shaders/core/zenith_glass_blur.fsh",
    "assets/zenithmusic/shaders/core/zenith_msdf.fsh",
    "assets/zenithmusic/shaders/core/zenith_squircle.fsh",
    "assets/zenithmusic/textures/icons/avatarmusic.png",
    "assets/zenithmusic/models/model.params",
    "assets/zenithmusic/models/slow.params",
    "assets/zenithmusic/models/tf-0100.params",
]
for name in ("bold", "regular", "medium", "semibold", "roundbold", "icons"):
    required.append(f"assets/zenithmusic/fonts/msdf/{name}.json")
    required.append(f"assets/zenithmusic/textures/fonts/msdf/{name}.png")
with zipfile.ZipFile(jars[0]) as jar:
    names = set(jar.namelist())
    missing = [n for n in required if n not in names]
    if missing:
        raise SystemExit("Missing required mod resources: " + repr(missing))
    if any(n.startswith(("org/objectweb/asm/", "org/spongepowered/asm/")) for n in names):
        raise SystemExit("Unsafe ASM/Mixin classes bundled in mod jar.")
    meta = json.loads(jar.read("fabric.mod.json"))
    if meta.get("id") != "zenithmusic" or "26.3" not in str(meta.get("depends", {}).get("minecraft", "")):
        raise SystemExit("Wrong mod metadata/version.")
    if jar.testzip() is not None:
        raise SystemExit("Corrupt JAR")
    count = sum(n.startswith("assets/zenithmusic/") for n in names)
print(f"Verified {jars[0].name} — {jars[0].stat().st_size} bytes and {count} packaged graphics resource entries.")
