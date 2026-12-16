#!/usr/bin/env python3
"""Copy the user's OWN original Zenith font resources into this 26.3 music-only port.

Usage:
    python tools/import_original_zenith_assets.py "/path/to/extracted/Zenith"
    python tools/import_original_zenith_assets.py "zenith 1.21.8 ported dynamic island src.zip"

The supplied file is a RAR5 archive despite its .zip extension. For that
case install libarchive / bsdtar (Windows: 7-Zip) first. Original font
resource files are *not* downloaded or recreated from another source.
"""
import argparse
import hashlib
import pathlib
import shutil
import subprocess
import tempfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
FONT_NAMES = ("bold", "regular", "medium", "semibold", "roundbold", "icons")
SHADER_NAMES = (
    "squircle", "squircle_texture", "msdf_font", "blur",
    "kawase_down", "kawase_up",
)

def locate(path):
    if (path / "src/main/resources/assets/zenith/fonts/msdf").exists():
        return path / "src/main/resources/assets/zenith"
    folders = list(path.rglob("src/main/resources/assets/zenith/fonts/msdf"))
    if not folders:
        raise FileNotFoundError("Не найдены оригинальные ресурсы Zenith fonts/msdf в архиве.")
    return folders[0].parents[2]

def copy_assets(original):
    font_dir = original / "fonts/msdf"
    if not font_dir.is_dir():
        raise FileNotFoundError(f"Original MSDF font directory missing: {font_dir}")
    out_fonts = ROOT / "src/main/resources/assets/zenithmusic/fonts/msdf"
    out_textures = ROOT / "src/main/resources/assets/zenithmusic/textures/fonts/msdf"
    out_fonts.mkdir(parents=True, exist_ok=True)
    out_textures.mkdir(parents=True, exist_ok=True)
    copied = []
    for font in FONT_NAMES:
        png=font_dir / (font + ".png")
        js=font_dir / (font + ".json")
        if not (png.is_file() and js.is_file()):
            raise FileNotFoundError(f"Original Zenith atlas incomplete: {font}")
        dest_png=out_textures / png.name
        dest_js=out_fonts / js.name
        shutil.copyfile(png, dest_png)
        shutil.copyfile(js, dest_js)
        copied.extend((dest_png, dest_js))
    # Keep untouched original shader sources for audit and future migration.
    # These are reference-only. Active 26.3 shaders live under
    # assets/zenithmusic/shaders/core/zenith_*.vsh/.fsh.
    shader_dir=original / "shaders/core"
    dest_ref=ROOT / "src/main/resources/assets/zenithmusic/zenith_1_21_8_original"
    for shader in SHADER_NAMES:
        source=shader_dir/shader
        if not source.is_dir():
            raise FileNotFoundError(f"Original shader resource missing: {shader}")
        dest=dest_ref/shader
        shutil.copytree(source,dest,dirs_exist_ok=True)
        copied.extend(p for p in dest.rglob("*") if p.is_file())
    for name in ("common.glsl","uniforms.glsl"):
        source=original / "shaders/include" / name
        if source.exists():
            dest=dest_ref/"include"/name
            dest.parent.mkdir(parents=True,exist_ok=True)
            shutil.copyfile(source,dest)
            copied.append(dest)
    for path in copied:
        print(path.relative_to(ROOT).as_posix(), hashlib.sha256(path.read_bytes()).hexdigest())
    print(f"Imported {len(copied)} ORIGINAL resource files from the user's archive.")

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source",type=pathlib.Path)
    args=parser.parse_args()
    source=args.source.resolve()
    if source.is_dir():
        copy_assets(locate(source))
    elif source.is_file():
        with tempfile.TemporaryDirectory(prefix="zenith_original_") as temporary:
            tmp=pathlib.Path(temporary)
            # Archive may be RAR5 even when named *.zip. bsdtar handles it.
            try:
                subprocess.run(["bsdtar","-xf",str(source),"-C",str(tmp)],check=True)
            except FileNotFoundError as e:
                raise RuntimeError("Установите libarchive-tools (bsdtar) для распаковки RAR5.") from e
            copy_assets(locate(tmp))
    else:
        raise FileNotFoundError(source)

if __name__=="__main__":
    main()
