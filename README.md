# Crescent Dimension 2.0 (Fabric, Minecraft 26.4)

A moonlit fourth dimension with its own sky shader, four biomes, floating islands, 11 animated creatures, a boss, 5 armor sets and 16 weapons.

## Install
Needs Java 25, Fabric Loader 0.20.1+ and Fabric API for 26.4. Put the jar and Fabric API in `mods`. In multiplayer, the server and every player need the mod.

## Get there
Build a frame of Crystalline Blocks (inside at least 2 wide x 3 tall, corners optional) and use Flint & Steel on it.
Quick test with cheats: `/execute in crescent:crescent run tp @s 0 150 0`

## Shaders
The sky and moonlight bloom are built in and switch on by themselves in the Crescent Dimension. Press **K** to switch between full, sky only, and off. Use "off" on phones or slow computers.

## Build
Pushing to GitHub builds the jar: open **Actions**, pick the latest run, download **CrescentDimension-mod**.
On a computer with Java 25: `./gradlew build`, then look in `build/libs`.
