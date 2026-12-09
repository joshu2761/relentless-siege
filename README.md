# Relentless Siege

Hostile mobs that don't give up. They dig through your walls, stack blocks to climb up to you, notice you through walls, blow holes in your base and smash your lights.

Relentless Siege recreates the gameplay of Funwayguy's **Epic Siege Mod** for modern Minecraft. It is a new implementation written from scratch. It contains none of Epic Siege Mod's code or assets, and it isn't affiliated with Funwayguy or endorsed by them.

| | |
|---|---|
| Minecraft | 26.3 |
| Loaders | Fabric (needs Fabric API), NeoForge, Forge |
| Java | 25 |
| Side | Server only. Single-player works too, because the integrated server runs it. |

## Features

| Feature | What mobs do | Default mobs |
|---|---|---|
| Awareness | Follow range of 64 blocks. They notice players within 12 blocks even through walls. | Zombies, husks, drowned, skeletons (all kinds), creepers, spiders, witches |
| Digging | When they can't path to their target, they break the blocks in the way, with crack animation. Speed depends on the item they hold, and some spawn with a pickaxe. | Zombie, husk, zombie villager |
| Pillaring | When the target is above them and out of reach, they jump and place cobblestone under themselves. | Zombie, husk, zombie villager |
| Griefing | When idle, they seek out and break torches, lanterns, glass and wooden doors. | Zombies, creeper |
| Creeper breaching | A creeper walled off from a nearby target walks up to the wall and blows it open. Some spawn charged, and some leave fire behind (napalm). | Creeper |
| Demolition | Some spawn carrying TNT, which they light at their feet when they reach you. | Zombie, husk |
| Fire arrows | Some skeleton arrows are on fire. | All skeletons |
| Webs | Spiders sometimes trap their target in a cobweb. | Spider, cave spider |
| Ender throw | An enderman's hit can teleport you a short distance. | Enderman |

Anything that changes blocks obeys the `mob_griefing` game rule.

## Configuration

`config/relentlesssiege.json` is created on first start, and every option is listed there. Restart the game or server to apply changes.

| Option | Default | Meaning |
|---|---|---|
| `followRange` | 64 | Follow range given to aware mobs |
| `xrayRange` | 12 | Range at which mobs sense players through walls (0 turns it off) |
| `diggingEnabled` | true | |
| `diggingTargetRange` | 48 | Mobs only dig toward targets this close |
| `diggingMaxHardness` | 20 | Blocks harder than this are never dug. Obsidian is 50, stone 1.5. |
| `diggingRequiresTool` | false | Mobs need the correct tool for blocks that require one |
| `diggingSpeedMultiplier` | 1.0 | 1.0 is roughly player speed with the same item |
| `diggingDropsItems` | true | |
| `diggingPickaxeChance` | 0.15 | Chance a digger spawns with a pickaxe |
| `pillaringEnabled` | true | |
| `pillarBlock` | minecraft:cobblestone | |
| `pillarMaxHeight` | 16 | Most blocks one mob stacks in one go |
| `griefingEnabled` | true | |
| `griefSearchRadius` | 10 | |
| `griefChancePerTick` | 0.01 | |
| `creeperBreachingEnabled` | true | |
| `creeperBreachRange` | 16 | |
| `creeperFuseTicks` | 30 | Vanilla is 30 |
| `creeperPoweredChance` | 0.05 | |
| `creeperNapalmChance` | 0.10 | |
| `skeletonFireArrowChance` | 0.25 | |
| `spiderWebChance` | 0.15 | |
| `spiderWebCooldownTicks` | 200 | |
| `endermanTeleportChance` | 0.3 | |
| `demolitionChance` | 0.05 | |
| `demolitionFuseTicks` | 40 | |

### Choosing mobs and blocks with tags

Which mobs get which behaviour is set by entity type tags, and which blocks they may break by block tags. Change them with a data pack:

| Tag | Type | Purpose |
|---|---|---|
| `relentlesssiege:aware` | entity_type | Long follow range and sensing through walls |
| `relentlesssiege:diggers` | entity_type | Digging |
| `relentlesssiege:pillarers` | entity_type | Pillaring |
| `relentlesssiege:griefers` | entity_type | Idle griefing |
| `relentlesssiege:demolitionists` | entity_type | Can spawn with TNT |
| `relentlesssiege:dig_blacklist` | block | Never dug. By default: obsidian, spawners, chests, barrels, beds, shulker boxes. |
| `relentlesssiege:griefable` | block | What griefers look for |

For example, to let skeletons dig too, add `data/relentlesssiege/tags/entity_type/diggers.json` to a data pack:

```json
{ "replace": false, "values": ["#minecraft:skeletons"] }
```

## Building

You need JDK 25. Forge's build plugin also uses a JDK 8, which it downloads unless Gradle can find one installed.

```bash
./gradlew build
```

The jars are written to `fabric/build/libs`, `neoforge/build/libs` and `forge/build/libs`.

To run a development game:

```bash
./gradlew :fabric:runClient
```

The same works with `:neoforge:runClient` and `:forge:runClient`.

## Project layout

The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template). A `forge` module was added to it.

- `common/`: all gameplay code, written against vanilla Minecraft only. Goals live in `ai/`, and the entry points in `SiegeCore`.
- `fabric/`, `neoforge/`, `forge/`: small entry points. Each loads the config and forwards two events to `SiegeCore`: an entity joining a world, and the end of a server tick.
- `common/src/main/resources/META-INF/accesstransformer.cfg` (NeoForge and Forge) and `relentlesssiege.accesswidener` (Fabric) open a few private Minecraft fields. Keep the two files in step.

## Updating to a new Minecraft version

1. Update the versions in `gradle.properties` and the plugin versions in `build.gradle`. The MultiLoader Template branch for the new version is a good reference.
2. Run `./gradlew build` and fix whatever no longer compiles in `common/`. The loader modules rarely need changes.

## License

MIT. See `LICENSE`.
