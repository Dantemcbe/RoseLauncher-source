<p align="center">
  <img src="images/Rose_Icon.png" alt="RoseLauncher" width="128" />
</p>

<h1 align="center">RoseLauncher</h1>

<p align="center">
  Minecraft Bedrock tools for Android<br />
  <strong>Author: DanteKT</strong> · <a href="https://t.me/DanteKT">Telegram @DanteKT</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 9+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&amp;logoColor=white" alt="Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/Version-2.5-8B5CF6" alt="Version 2.5" />
</p>

RoseLauncher combines a Minecraft Bedrock network relay, configurable gameplay modules, and floating controls in an Android app. Manage accounts, connect to servers or Realms, and adjust modules through an in-game overlay.

Based on the **NovaClient** source code.

## New native client — development updates

The new RoseLauncher client is **native, not proxy-based**. Follow **[the official Telegram channel @RoseLauncher](https://t.me/RoseLauncher)** for development progress, previews, and announcements about the new client. Updates on the new native client are posted **only there**.

The features below describe the source version in this repository.

## Interface & design

A dark interface with violet accents, cyan highlights, pink details, rounded glass-style cards, and animated controls. The launcher uses Jetpack Compose and Material 3, with dedicated pages for launching, accounts, servers, Realms, settings, and app information.

Choose one of three overlay styles:

| Style | Design |
| --- | --- |
| **Rose** | Glass-style panels, glowing accents, and dedicated module settings. |
| **ClickGUI** | Category panels with toggles, sliders, and key bindings. |
| **Classic** | A compact module browser with configuration controls. |

Floating shortcut buttons and keyboard bindings provide quick access to modules. HUD components include a minimap, target information, keystrokes, and a pie-chart overlay.

## Modules

| Category | Module | Features |
| --- | --- | --- |
| Combat | **AimAssist** | Target tracking with configurable range and camera rotation. |
| Combat | **KillAura** | Automated attacks with configurable targeting settings. |
| Visual | **ESP** | Entity boxes, names, distances, tracers, colors, and 2D, 3D, or corner styles. |
| Visual | **BlockESP** | Highlights ores, ancient debris, storage blocks, and spawners using parsed chunk data. |
| Misc | **ChestStealer** | Automates transfers from container inventories. |
| Misc | **ChunkDebug** | Tools for inspecting chunk data. |
| Misc | **PacketLogger** | Packet logging for inspecting network traffic. |

## Launcher features

- Account management and Microsoft sign-in.
- Server connections and a dedicated Realms browser.
- Named configurations with import and export.
- Configurable module settings and keyboard shortcuts.
- Bedrock protocol codecs and version detection in the relay.
- Packet inspection and connection diagnostics.

## Project structure

```text
app/                 Android launcher, modules, overlays, and UI
relay/               Bedrock relay and connection handling
  logger/            Packet and RakNet logging
  Protocol/          Bedrock protocol codecs
  Network/           Network transports
gradle/              Wrapper and dependency versions
images/              Project artwork
```

Application package: `com.dantekt.roselauncher` · Relay package: `com.dantekt.roserelay`.

## License

See [LICENSE](LICENSE), [source notices](SOURCE_NOTICES.md), and the license files included with individual components for their terms and original attribution.
