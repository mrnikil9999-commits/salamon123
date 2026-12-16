# Zenith Dynamic Island — Fabric 26.3

Client-side animated HUD for **Minecraft Java Edition 26.3** using **Fabric Loader 0.20.1**, **Fabric API 0.166.2+26.3**, and **Java 25**.

## Features
- Animated centered Dynamic Island.
- Time, XYZ and health information, with an animated health bar.
- Notifications for joining and taking damage.
- Compact mode, four accents, and customizable appearance.
- Local JSON config saved at `config/zenith-dynamic-island.json`.
- Key mapping in Minecraft Controls: **Right Shift** = settings, **O** = toggle HUD, **P** = sample notification.
- Uses Fabric HUD API without old intrusive mixins.

## How to get the JAR
Go to **Actions** → **Build Minecraft 26.3 Fabric** → newest successful run → **Artifacts** → `zenith-dynamic-island-26.3`. Install the main (non-sources) JAR in the Minecraft 26.3 Fabric `mods` directory alongside Fabric API.

## Building locally
Requires **JDK 25** and **Gradle 9.8.2**. Run `gradle build`; JARs will be in `build/libs/`.

## Scope of the port
This is a clean, functional **26.3 client HUD core** with a refreshed renderer and settings. It is **not a full automatic port of the archived 1.21.8 Zenith client**: old combat modules, wardrobe, shaders, game hooks and obsolete mixins are not part of this build. Those features need their own manual API migrations and tests. The original source archive stays unchanged.

Minecraft 26.3 requires **Java 25**. A build targeting Java 21 cannot run Minecraft 26.3.
