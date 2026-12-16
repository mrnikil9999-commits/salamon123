# Zenith Music Island — Minecraft 26.3 Fabric

**Version 1.5.0 — dual Kawase implementation:** the old one-pass 81-tap
radial glass shader has been replaced with four real PostChain GPU passes
using the original eight-point `kawase_down` and `kawase_up` weighted
kernels, at 1/2 -> 1/4 -> 1/2 -> full resolution. The final texture is
SDF-masked inside the music pill/player; the world is not blurred.
The pipeline rebuilds on framebuffer resize and catches runtime GPU errors,
disabling only blur instead of crashing the client.

**Verification note:** GitHub Actions compiles and packages the mod and its
original Zenith assets. A live Minecraft renderer test (real Windows session
and OpenGL/Vulkan GPU) is still required to establish full visual parity.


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

## Original source assets and reproducible builds

The original Zenith atlas PNGs/JSON, textures, models and legacy shader files are now tracked as individual files in the repository under `src/main/resources/assets/zenithmusic/` (restored from the user's previous source-based build). Every normal GitHub Actions build includes them without fetching external artifacts.

- Six original MTSDF font atlases: PNGs and matching JSON kerning/metrics.
- Five original Zenith icon/texture PNGs.
- Three model `.params` files from the original client (included for source
  completeness, **not executed** by the music-only overlay).
- All legacy original shader sources and includes, retained under
  `assets/zenithmusic/zenith_1_21_8_original/`.
- Functional 26.3 adaptations: SDF/squircle, rounded album artwork, MSDF
  font pipeline, single-pass 81-tap blurred-glass rendering and original cubic
  easing timings. The old 1.21.8 shaders in the reference folder are **not**
  loadable by 26.3 unchanged.

Use **M** to toggle the card, **J/K/L** to control music, **O** for the island.
While the card is open, **G** toggles glass, **V** toggles waves, **B** toggles
blur, **H** switches between the original Zenith font rasterizer and Minecraft's
fallback font (useful for diagnosing a driver-specific font rendering problem). All remaining settings are in `config/zenith-music-island.json`.

A normal GitHub Actions build now includes the original graphics assets by
default. Rendering under a real OpenGL/Vulkan display and all Windows media
sessions still need hands-on testing. The original multi-pass Kawase pipeline,
Zenith's other client modules and neural models' runtime are **not**
represented as fully ported here.
