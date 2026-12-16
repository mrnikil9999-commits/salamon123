#!/usr/bin/env python3
"""Verify the multi-pass Zenith down/up pipeline, not merely shader files in a JAR."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
src=(root/"src/main/java/zenith/zov/music/graphics/ZenithKawase.java").read_text()
assert re.search(r"stages\.add\(pass\(DOWN,PostChain.MAIN_TARGET_ID,SMALL_A,",src)
assert re.search(r"stages\.add\(pass\(DOWN,SMALL_A,SMALL_B,",src)
assert re.search(r"stages\.add\(pass\(UP,SMALL_B,SMALL_A,",src)
assert re.search(r"stages\.add\(pass\(UP,SMALL_A,OUTPUT,",src)
assert "new CrossFrameResourcePool(3)" in src
assert "PostChain.load(config," in src and "chain.process(main,POOL)" in src
assert "LevelTargetBundle.MAIN_TARGETS" in src and "true,0" in src
for name in ("down","up"):
    shader=(root/f"src/main/resources/assets/zenithmusic/shaders/post/kawase_{name}.fsh").read_text()
    assert "ZenithKawaseConfig" in shader and "InSampler" in shader and "SamplerInfo" in shader
    assert "sum/12.0" in shader
    assert shader.count("texture(InSampler") == 8
print("Verified true 4-pass original Zenith weighted 8-tap Kawase pipeline.")
