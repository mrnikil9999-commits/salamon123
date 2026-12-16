# Zenith Music Island — Minecraft 26.3 Fabric

**Version 1.3.0:** Original 52-file graphics resource snapshot is committed in `tools/zenith-original-graphics-assets.zip` and automatically unpacked/verified by the GitHub Actions build. This includes all original Zenith MSDF PNG/JSON metrics, icons, legacy shader sources, and the 3 neural model files; the music UI now registers its MTSDF atlas textures directly to avoid resource-location incompatibilities in 26.3. The compiled JAR has original assets and safe library packaging without ASM duplicates. **This is not a verified 100% port of the whole Zenith graphical engine:** non-music graphics modules, multi-pass Kawase and models' runtime implementations are not part of this music-only mod. OpenGL/Vulkan visuals remain unverified in a live Minecraft session.

**Music-only** port of the original Zenith Dynamic Island music components from the supplied Minecraft 1.21.8 archive. Replaces the earlier demo HUD completely: **no clock, XYZ, health, event popups, wardrobe or other Zenith client modules**.

The original reference code was `MusicStatus.java` and `MusicPlayerCard.java` from the Zenith archive. The port retains the 15px music pill, 10px album art, title ellipsis, 4 oscillating purple bars, 160 × 95 player-card layout, artwork/title/artist/progress/play/pause/previous/next, muted dark glass palette and optional light liquid-glass treatment. Rendering and input are rewritten for 26.3 because 1.21.8's `DrawContext`, shader pipeline and input events no longer work.

## Requirements

- Minecraft **26.3**, **Fabric Loader 0.20.1**, **Fabric API 0.169.0+26.3**, **Java 25**.
- A media player exposing an operating system media session. **Windows** media sessions are the primary supported target (Spotify / supported browser players); Linux MPRIS may work when D-Bus is available. MediaPlayerInfo does **not** support macOS.
- No separate MediaPlayerInfo installation is required; the library and dependencies are embedded in the mod.

## Usage

- **M** — open interactive music card; click ▶/Ⅱ, previous/next. Esc closes.
- **J** — previous; **K** — play/pause; **L** — next.
- **O** — show/hide island.
- Customize colors, scale, y-offset, waves, auto-hide and glass in `config/zenith-music-island.json` while Minecraft is closed (settings auto-load on next launch).
- The island auto-hides if no active media session exists, and appears when the platform exposes media information.

## Download

[Latest GitHub Actions build](https://github.com/mrnikil9999-commits/salamon123/actions/workflows/build.yml) → successful run → Artifacts → `zenith-music-island-26.3`. Install the main non-sources JAR in the `mods` folder, together with Fabric API.

## Source and licenses

- Original concept and UI geometry: user-provided Zenith 1.21.8 sources; these are not the rest of the Zenith client.
- Media session backend: [Redstonecrafter0/MediaPlayerInfo](https://github.com/Redstonecrafter0/MediaPlayerInfo), version 0.1.0, **AGPL-3.0**. Its unmodified bytecode and native runtime components are embedded, with its source publicly available at the link.
- The Zenith source archive originally specifies *All rights reserved*. Redistribute the port only if you have the requisite rights to the original source.
- System-media control works only where MediaPlayerInfo and the player support it. A passing Gradle build is not equivalent to a verified run in Minecraft / Spotify on a user's machine.

## Reproducing original Zenith font assets

The music mod supports Zenith's exact MTSDF atlas, glyph metrics, Unicode and kerning. The source archive was uploaded to the ChatGPT conversation and its original PNG files are **not included in this GitHub branch** by default. Therefore normal GitHub Actions builds can fall back to the vanilla font. To import the original files from the user's supplied archive (which is RAR5 despite its .zip filename):

```bash
python tools/import_original_zenith_assets.py "path/to/zenith 1.21.8 ported dynamic island src.zip"
gradle clean build
```

This imports all six original MTSDF atlas PNG/JSON pairs, plus original shader source reference copies, leaving unrelated client modules out of the mod. It **does not** mean the original multi-pass Kawase pipeline is already running: the current port uses the original Zenith 81-sample rounded blur kernel with a separate safe GPU snapshot, rather than a multi-pass Kawase down/up chain. The GPU snapshot requires a working graphics backend and needs runtime testing in the user's Minecraft modpack. All copyright remains with its owners.
