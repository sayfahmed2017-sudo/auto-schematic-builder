# Auto Schematic Builder

A small Fabric client mod project for Minecraft Java Edition 1.21.11. It reads Sponge `.schem` files and places blocks using ordinary block-use actions and items from the hotbar.

## Commands

- `/autobuild load <file>` loads `<file>.schem` from `.minecraft/schematics` (the `.schem` suffix is optional).
- `/autobuild start` begins or resumes placement.
- `/autobuild stop` pauses placement.

The first start sets the schematic origin one block in front of the player. Keep the required blocks in the hotbar and move within five blocks of the next placement. The mod pauses when it needs a block you do not have in the hotbar or when the next block is out of reach. A multiplayer server must allow the block placements.

## Current limits

- Supports Sponge v2/v3 `.schem` block palettes and block data.
- Uses each block's default state; schematic properties such as stair direction, sign text, inventories, entities, and block-entity data are not copied.
- Places one block every four ticks and relies on normal game/server placement rules. It does not teleport, walk the player, or create items.

## Build the JAR on GitHub

You do not need Java or Gradle installed on your PC for this method. The workflow at `.github/workflows/build.yml` runs the build on a GitHub Actions computer and saves the finished JAR as a downloadable workflow artifact.

1. Create a repository on GitHub.
2. Upload the contents of this project folder to the repository, including the `.github/workflows/build.yml` file.
3. Open the repository's **Actions** tab and select **Build mod JAR**. You can also start it with **Run workflow**; pushing project files to the repository starts it automatically.
4. When the run finishes successfully, open it and download the `auto-schematic-builder` artifact. The JAR inside it is `auto-schematic-builder-1.0.0.jar`.

Java 21, Gradle 9.2.1, and Fabric build dependencies are downloaded and used by GitHub's runner; nothing is installed on your PC by this workflow. The mod's build has not yet been run, so the first GitHub Actions run is needed to confirm it compiles.
