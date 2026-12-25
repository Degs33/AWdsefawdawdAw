# Dawnward

An original gem-magic mod for Minecraft Forge 1.20.1 (Java 17).

## Status
Version 0.1.0: project setup and ward mechanics, with a first-pass procedural renderer.
Not yet compiled: check the Actions tab after pushing.

## Controls (hold the Dawn Ward; all rebindable)
| Key | Action |
|---|---|
| Right-click | Summon and block |
| R | Throw / recall |
| G | Place (default limit 3) |
| Up / Down | Resize (the placed ward you aim at, otherwise your own) |
| B | Bubble on / off |
| H | Move and turn a placed ward to where you face |
| J | Dismiss the aimed ward, or all placed wards |

Recipe: gold on top and both sides, a shield in the centre, an amethyst shard below.
Settings: `config/dawnward-common.toml`.
Placed wards disappear when their owner leaves or the area unloads.

## Roadmap
1. Formation and dissolve particles, richer ward animation
2. Aurora Sails: chestplate item and momentum flight with stamina
3. Sail renderer and player poses
4. Sounds, HUD, more config
5. Multiplayer and performance testing

## Build
`gradle build` with Gradle 8.8 and JDK 17. The jar is written to `build/libs/`.
