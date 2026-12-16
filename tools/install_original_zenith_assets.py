#!/usr/bin/env python3
"""Install EXACT original source assets before building the Fabric 26.3 music mod.

The archive is provided by the project owner; GitHub Actions uses this
committed snapshot and does not download assets from unknown mirrors.
"""
from pathlib import Path
import hashlib, shutil, zipfile

ROOT = Path(__file__).resolve().parents[1]
ARCHIVE = ROOT / "tools" / "zenith-original-graphics-assets.zip"
SHA256 = "1d669700908367896cbb696740e1a6c52ea5962c609c6f1db75c2cd03ef4b3d0"
DEST = ROOT / "src" / "main" / "resources"

def install():
    if not ARCHIVE.is_file():
        raise FileNotFoundError("Required original Zenith assets ZIP missing.")
    if hashlib.sha256(ARCHIVE.read_bytes()).hexdigest() != SHA256:
        raise ValueError("Original Zenith assets were modified or corrupted.")
    with zipfile.ZipFile(ARCHIVE) as archive:
        files = archive.infolist()
        if len(files) != 52 or archive.testzip() is not None:
            raise ValueError("Expected 52 original valid graphics resources.")
        for item in files:
            parts = Path(item.filename).parts
            if len(parts) < 3 or parts[:2] != ("assets", "zenithmusic") or ".." in parts:
                raise ValueError("Unsafe ZIP path: " + item.filename)
        archive.extractall(DEST)
    asset_dir = DEST / "assets" / "zenithmusic"
    for name in ("bold", "regular", "medium", "semibold", "roundbold", "icons"):
        atlas = asset_dir / "textures" / "fonts" / "msdf" / f"{name}.png"
        metrics = asset_dir / "fonts" / "msdf" / f"{name}.json"
        if not atlas.is_file() or not metrics.is_file():
            raise ValueError("Missing original MTSDF atlas " + name)
    for name in ("model.params", "slow.params", "tf-0100.params"):
        if not (asset_dir / "models" / name).is_file():
            raise ValueError("Missing original model asset " + name)
    print("Validated and installed 52 ORIGINAL Zenith graphics resources.")

if __name__ == "__main__":
    install()
