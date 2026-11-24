# Corz Lite — Minecraft 1.21.11

An original starter client-style Fabric mod. It is **not** the official Corz Client and does not contain Corz's proprietary code or assets.

## Included in this starter
- `/corz` opens a simple ClickGUI.
- GUI switches for FPS display, coordinates and sprint-assist state.
- `/corz fps true|false` and `/corz coords true|false`.

## Important status
This is a starter project, **not a finished full-featured client**. The FPS/coordinates HUD rendering and actual sprint automation still need implementation and testing. Do not upload it to Modrinth as a finished release yet.

## Build a JAR on Windows
You need Java 21 and Gradle installed, plus an internet connection for Gradle to download Fabric/Minecraft dependencies.

1. Open this folder in a terminal.
2. Run `gradle build`.
3. The remapped mod JAR should appear in `build/libs/` (choose the JAR without `-dev` in its name).

If `gradle` is not recognized, install Gradle or open the project in IntelliJ IDEA and use its Gradle integration.

## Install for testing
Use Minecraft Java Edition 1.21.11 with Fabric Loader and Fabric API. Put the built JAR in `%appdata%\\.minecraft\\mods`.

## Toolchain
Minecraft 1.21.11, Java 21, Fabric Loader 0.18.1, Fabric API 0.141.1+1.21.11, Fabric Loom 1.14.10.
