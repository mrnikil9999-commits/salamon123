# Zenith Music Island — Minecraft 26.3 Fabric

**Version 1.1.0:** New SDF-squircle shader implementation for the 26.3 deferred GUI pipeline; the source Zenith superellipse distance function, 150ms CUBIC_IN_OUT width, 300ms CUBIC_OUT expansion/progress, 50ms CUBIC_OUT wave and 100ms hover curves. Requires game runtime validation on OpenGL and Vulkan. Full original Kawase blur and MSDF atlas font restoration are still pending. This is a technical upgrade, not a claim that the full original engine has been ported.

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
