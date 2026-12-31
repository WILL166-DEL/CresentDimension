# Crescent Dimension 2.1

A Fabric mod for Minecraft Java 26.4 and 26.4.1. It adds a moonlit dimension with its own sky shader, 4 biomes, 12 creatures (including two bosses), 5 armor sets, 16 weapons and an in-game guide book.

## New in 2.1

- **Safe arrival:** no hostile creature appears within 150 blocks of a gate, or of the place where a player last arrived or respawned. Beyond that, there are at most a few at a time.
- **Moonwater:** the special glowing water. It fills seas, pools and waterfalls, heals you and lets you breathe.
- **The Eclipse Sovereign:** a main boss with 82 moving joints and attacks that break the land.
- **Twilight Chakram:** ricochets, homes in, and hits harder with distance and bounces. No long cooldown.
- **Crescent Guide:** every player gets this book the first time they join a world.

## What you need

| Needed | Version | Notes |
|---|---|---|
| Minecraft: Java Edition | 26.4 or 26.4.1 | 26.4.1 is the version it was tested on |
| Fabric Loader | 0.20.1 or newer | https://fabricmc.net/use/installer/ |
| **Fabric API** | 0.170.1+26.4.1 or newer for 26.4.1 | https://modrinth.com/mod/fabric-api/versions |
| Java | 25 or newer | Many launchers install this for you |

**Fabric API is the only other mod you need.** The shaders are built in, so you don't need Iris, OptiFine or a shader pack. Using it alongside Sodium, Iris or shader packs hasn't been tested. If something looks wrong, try again with only this mod and Fabric API.

It does not work on Forge, NeoForge or Bedrock Edition.

## Install

1. Install Fabric Loader for Minecraft 26.4.1.
2. On this repository's **Actions** tab, open the latest green **main** build. Download **CrescentDimension-mod** and unzip it.
3. Put the mod's `.jar` and the Fabric API `.jar` in the `mods` folder.
4. Start the Fabric version of the game, not plain 26.4.1.

**Multiplayer:** the server and every player need both files.

## Quick test (about 5 minutes)

Create a new **Creative** world with **cheats on**, then press **T** and enter these one at a time.

**1. Go to the dimension.** You arrive high up, so double-tap space to fly.
```
/execute in crescent:crescent run tp @s 0 150 0
```
Check that you see a ringed moon, a moving aurora and floating islands.

**2. Look at the items.** Open the **Crescent Dimension** tab in the creative inventory.

**3. Try the strongest armor.** Switch to Survival, wait a second, then double-tap space to fly.
```
/item replace entity @s armor.head with crescent:starforged_helmet
/item replace entity @s armor.chest with crescent:starforged_chestplate
/item replace entity @s armor.legs with crescent:starforged_leggings
/item replace entity @s armor.feet with crescent:starforged_boots
/gamemode survival
```

**4. Try a weapon.** Land first. The golem holds still so you can aim at it. Right-click to open a black hole.
```
/summon minecraft:iron_golem ~ ~ ~6 {NoAI:1b}
/item replace entity @s weapon.mainhand with crescent:gravity_maul
```

**5. Fight the main boss.** Go somewhere you don't mind being destroyed. Use the sigil on open ground.
```
/give @s crescent:eclipse_sigil
```
It won't answer in Peaceful difficulty or outside the Crescent Dimension.

**6. Go home.**
```
/execute in minecraft:overworld run tp @s 0 120 0
```

## Test the portal

Stand on flat ground in the Overworld in Creative. These commands build a frame in front of you and give you the lighter.
```
/fill ~2 ~-1 ~3 ~5 ~3 ~3 crescent:crystalline_block
/fill ~3 ~ ~3 ~4 ~2 ~3 minecraft:air
/give @s minecraft:flint_and_steel
```
1. Right-click the inside of the frame with the Flint & Steel. A purple portal should fill it.
2. Walk in. You should arrive in the Crescent Dimension beside a return portal.
3. Step out, then back in, to go home.
4. Break one frame block. The portal should disappear.

To build one by hand, the inside must be at least 2 wide and 3 tall. The corners are optional.

## Test the biomes and the shrine

Run these **inside** the Crescent Dimension. Click the green coordinates to teleport.
```
/locate biome crescent:crystal_wilds
/locate biome crescent:moonpetal_meadow
/locate biome crescent:lunar_grove
/locate biome crescent:umbral_barrens
```
Place a moon shrine, which has a loot chest, where you're standing:
```
/place feature crescent:moon_shrine
```

## Test the moonwater

```
/give @s crescent:moonwater_bucket
```
Pour it out in Survival, take some damage, then stand in it. You should heal about half a heart a second. An empty bucket picks it up again.

Only land that hasn't been explored yet gets the new seas, pools and waterfalls. In an old world, travel to new areas or start a new world.

## Test the safe zone

Enter the dimension in Survival with `/difficulty normal`, and wait. Nothing hostile should appear. Then travel more than 150 blocks away, and a few hostile creatures should start to turn up.

Creatures from spawn eggs and `/summon` are left alone while you're there, so you can still test them in the safe zone. The next time a player arrives, the zone is cleared again. Bosses you summon and creatures with name tags stay.

## Test the guide

Join a new world. The book should be in your inventory. Hold it and right-click. Hover over any recipe item to see its name. If you lose it, craft one from a Book and Raw Crystalline, or use `/give @s crescent:crescent_guide`.

## Test the creatures

Use the spawn eggs, or `/summon crescent:<name>`:

| Peaceful | Neutral | Hostile |
|---|---|---|
| `moon_grazer` | `eclipse_stag` | `umbral_stalker` |
| `lunar_moth` | | `spore_hulk` |
| `glimmer_fin` (put it in water) | | `rift_weaver` |
| `pebble_shell` | | `crescent_warden` (mini-boss) |
| `crescent_wisp` | | `eclipse_sovereign` (main boss) |
| `dusk_kin` (trader) | | |

Hostile creatures vanish if the difficulty is Peaceful. Use `/difficulty normal`.

**Trading:** right-click a Dusk Kin with Crescent Shards or Shimmering Fleece to buy. Sneak and right-click to see the next offer.
```
/give @s crescent:crescent_shard 64
/give @s crescent:shimmering_fleece 64
```

**The Crescent Warden** slams the ground, calls down falling stars, and summons 3 Umbral Stalkers at half health. To skip to that part:
```
/damage @e[type=crescent:crescent_warden,limit=1,sort=nearest] 220 minecraft:generic_kill
```

**The Eclipse Sovereign** has 1000 health and takes at most 30 damage from one hit (before its armor), so it can't be killed in a few blows. It changes phase at two thirds and one third of its health.

| What you see | Attack | How to avoid it |
|---|---|---|
| One arm drawn back | Claw sweep | Get behind it |
| Both arms raised | Ground slam, leaves a crater | Run out of the ring |
| Head back, glowing mouth | Eclipse breath | Run sideways or behind it |
| Tail pulled in | Tail spin | Back away |
| One foot lifted | The ground splits in a line | Step sideways |
| Crouch, wings up | Leaps onto you | Keep moving |
| Wings spread, roaring | Meteors | Keep moving, watch the rings |

To jump to its last phase, then to finish it:
```
/damage @e[type=crescent:eclipse_sovereign,limit=1,sort=nearest] 700 minecraft:generic_kill
/kill @e[type=crescent:eclipse_sovereign]
```
To keep it from breaking blocks: `/gamerule minecraft:mob_griefing false`

It never breaks gates, chests, obsidian or bedrock. It drops the Sovereign's Heart: right-click it for a minute of Strength, Resistance and Regeneration.

## Test the weapons

Get any of them with `/give @s crescent:<name>`. Hits only trigger a power when the attack bar is full.

| Weapon | How to use it | What should happen | Cooldown |
|---|---|---|---|
| `tidal_fang_sword` | Hit 3 times | Tidal wave, heals you | - |
| `crescent_scythe` | Hit | Hurts and pulls in everything nearby | - |
| `starfall_warhammer` | Hit | Shockwave knocks others away | - |
| `leviathans_gill_trident` | Right-click | Dash that drags mobs in | 3 s |
| `eclipse_glaive` | Right-click | Shadow dash, brief invisibility | 4 s |
| `rift_silk_daggers` | Right-click a mob | Teleport behind it. Hits also poison | 3.5 s |
| `void_siphon_staff` | Right-click near mobs | Drains their health to heal you | 4.5 s |
| `comet_spear` | Right-click | Fly forward as a burning comet | 5.5 s |
| `eclipse_katana` | Right-click | Dash, then delayed slashes | 5 s |
| `moonbreaker_axe` | Right-click | Throws a crescent wave | 4.5 s |
| `starcaller_staff` | Right-click a spot | Meteor shower | 10 s |
| `aurora_blade` | Right-click | Aurora beam. Hits can give you a blessing | 3.5 s |
| `gravity_maul` | Right-click | Black hole that collapses | 13 s |
| `twilight_chakram` | Right-click, again and again | Bounces off blocks up to 12 times, turns toward hostile mobs after each bounce, then returns. The bar above your hotbar shows damage, distance and ricochets | 0.2 s |
| | Sneak + right-click with a disc in the air | Jump to the disc and cut everything around you | 0.4 s |
| | Sneak + right-click with none in the air | Twilight Storm: eight discs | 0.6 s |
| `bubble_stream_bow` | Shoot a mob | Traps it in rising bubbles | - |
| `lunar_phase_bow` | Shoot a hostile mob | Arrow homes in, then a moonbeam strikes | - |

The bows need arrows in Survival: `/give @s minecraft:arrow 64`

## Test the armor

Piece names are `crescent:<set>_helmet`, `_chestplate`, `_leggings` and `_boots`.

| Set | Full set power | How to check it |
|---|---|---|
| `moonweave` | Vanish while sneaking, heal in moonlight | Sneak and look at yourself with F5 |
| `celestite` | Leap into the sky, glide down | Sneak while standing on the ground |
| `eclipse` | Strength II and a burning aura | Stand near a hostile mob |
| `axolotl` | +20 hearts, Resistance III | Look at your health bar |
| `starforged` | Flight, +20 hearts, saves you when your health gets very low | Double-tap space in Survival |

Taking off Starforged armor should end the flight and let you drift down slowly.

## Shaders

They turn on by themselves in the Crescent Dimension. Press **K** to switch between **full**, **sky only** and **off**. Use "off" on phones or slow computers.

## Playing it in Survival

1. Mine **Crystalline Ore** in the Overworld below Y 64 with an iron pickaxe or better, then smelt it.
2. Craft Crystalline Blocks (4 ingots each). The smallest portal needs 10 blocks, so 40 ingots.
3. In the Crescent Dimension, look for these ores:

| Ore | Height | Pickaxe |
|---|---|---|
| Celestite | Y 70 to 215, including floating islands | Iron |
| Axolotl Geode | Y 6 to 48 | Diamond |
| Eclipse | Y 4 to 34 | Diamond |

4. Find a **moon shrine** or beat the **Crescent Warden** for smithing templates and Eclipse Cores.
5. Upgrade Netherite armor to Axolotl, then Axolotl to Starforged, in a smithing table.
6. Craft an **Eclipse Sigil** (4 Eclipse Ingots, 2 Eclipse Cores, 2 Phase Silk, 1 Lunar Crystal) and face the **Eclipse Sovereign**.

## If something goes wrong

| Problem | Try this |
|---|---|
| The game won't start and mentions Fabric API | Put Fabric API for your exact Minecraft version in `mods` |
| It mentions Java | Set the launcher to use Java 25 |
| No Crescent Dimension tab | Check you started the Fabric version and used the right `mods` folder |
| "Unknown" item or creature in a command | The mod isn't loaded, or the name is misspelled |
| Commands are refused | Turn cheats on for that world |
| Very low frame rate | Press **K** until it says off, and lower the render distance |

For anything else, keep `logs/latest.log` (and any file in `crash-reports`) from your game folder. It shows what failed.

## Build it yourself

Pushing to GitHub builds the jar automatically. On a computer with Java 25, run `./gradlew build` and look in `build/libs`.
