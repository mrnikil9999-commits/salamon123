#!/usr/bin/env python3
"""Verify the Minecraft 26.3 binary ABI the custom 4-pass chain uses at runtime."""
from pathlib import Path
import os,subprocess,sys,zipfile

SEARCH=(Path.cwd()/".gradle",Path.home()/".gradle"/"caches")
targets=[
"net/minecraft/client/renderer/PostChain.class",
"net/minecraft/client/renderer/ShaderManager.class",
]
jars=[]
for root in SEARCH:
    if root.exists():
        jars.extend(p for p in root.rglob("*.jar") if p.is_file() and p.stat().st_size>8_000_000)
if not jars:
    raise SystemExit("Cannot find cached Minecraft 26.3 jar for ABI verification")

found=None
for file in jars:
    try:
        with zipfile.ZipFile(file) as z:
            if all(p in z.namelist() for p in targets):
                found=file
                break
    except Exception:
        continue
if found is None:
    raise SystemExit("Minecraft 26.3 client jar missing from Gradle cache")
print("Verifying original 26.3 client bytecode:",found)
specs=[
("net.minecraft.client.renderer.PostChain",
 ("persistentTargets", "process(", "load(")),
("net.minecraft.client.renderer.ShaderManager",
 ("postChainProjection", "postChainProjectionMatrixBuffer"))
]
for classname,expected in specs:
    result=subprocess.run(["javap","-p","-classpath",str(found),classname],
                          text=True,capture_output=True,check=True)
    for symbol in expected:
        if symbol not in result.stdout:
            print(result.stdout)
            raise SystemExit(f"26.3 post-chain ABI mismatch: {classname}.{symbol}")
    print("  Verified:", classname, ", ".join(expected))
print("ABI check passed.")
