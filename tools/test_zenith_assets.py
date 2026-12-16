#!/usr/bin/env python3
"""Check that the original Zenith graphical resources are present before packaging."""
import json
import pathlib
import struct
ROOT=pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/zenithmusic"
NAMES=("bold","regular","medium","semibold","roundbold","icons")
for name in NAMES:
    atlas=ROOT/"fonts/msdf"/(name+".json")
    png=ROOT/"textures/fonts/msdf"/(name+".png")
    if not atlas.is_file() or not png.is_file():
        raise SystemExit(f"Missing original Zenith font atlas: {name}")
    meta=json.loads(atlas.read_text(encoding="utf-8"))
    data=png.read_bytes()
    if data[:8]!=b"\x89PNG\r\n\x1a\n":
        raise SystemExit(f"Invalid original Zenith PNG: {name}")
    width,height=struct.unpack(">II",data[16:24])
    if (width,height)!=(meta["atlas"]["width"],meta["atlas"]["height"]):
        raise SystemExit(f"Atlas dimensions mismatch: {name}: {(width,height)}")
    if not any(g["unicode"]==65 for g in meta["glyphs"]):
        raise SystemExit(f"Missing expected glyph from {name}")
    print(f"Verified original Zenith {name} atlas: {width}x{height}, {len(meta['glyphs'])} glyphs")
for resource in ("textures/icons/avatarmusic.png","zenith_1_21_8_original/shaders/core/squircle/fragment.fsh",
                 "zenith_1_21_8_original/shaders/core/msdf_font/fragment.fsh",
                 "zenith_1_21_8_original/shaders/core/kawase_down/fragment.fsh",
                 "zenith_1_21_8_original/shaders/core/kawase_up/fragment.fsh"):
    if not (ROOT/resource).is_file():
        raise SystemExit(f"Missing original Zenith resource: {resource}")
print("All original Zenith music graphics resource tests passed.")
