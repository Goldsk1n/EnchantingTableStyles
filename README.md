# Enchanting Table Styles

Style the vanilla enchanting table in survival: its cloth and book cover in any dye, its corners in another material,
its base in another stone. It stays the vanilla table.

**Download:** [CurseForge](https://www.curseforge.com/minecraft/mc-mods/enchanting-table-styles). Changes: [CHANGELOG.md](CHANGELOG.md).
**Community and support:** [Discord](https://discord.gg/HAtMB7UQss). Bugs: [GitHub Issues](https://github.com/Goldsk1n/EnchantingTableStyles/issues).

## What changes

| Part | Changed with | How |
| --- | --- | --- |
| Cloth | any of the 16 dyes | right-click the table with the dye, or craft the table with it |
| Book | any of the 16 dyes | right-click the floating book with the dye, or craft the table with a book and the dye |
| Corners | an armor trim material: iron, copper, gold or netherite ingot, diamond, emerald, lapis lazuli, nether quartz, redstone dust, amethyst shard | craft the table with it |
| Base | crying obsidian, blackstone or deepslate | craft the table with it |

A dye used by right-click is used up outside creative; crafting uses up what is in the grid. Each craft changes one
part and keeps the others. Red dye, a book with brown dye, a diamond and obsidian bring back the vanilla look.

- The table stays the vanilla block and enchants as one, so enchanting mods keep working with it. Broken, it drops an
  enchanting table that keeps its look and stacks with others of the same look.
- The tooltip names the parts that were changed (Book: Black, Cloth: Blue, Corners: Gold, Base: Deepslate).
- JEI and EMI list every craft and explain the right-clicks on the table's information page.
- Colours follow the textures in use: dyes take the shading of the matching wool, the book that of leather armor, the
  corners and base their block's own texture, so resource packs carry over.
- A book dyed by Scholar or Colorful Books crafts with the table on its own, giving the cover its nearest dye.

## Settings

| Setting | Where | Default |
| --- | --- | --- |
| `cloth`, `cover`, `corners`, `base`: which parts players may change | common config (`parts`); on Fabric `config/enchantingtablestyles-common.properties` | all on |
| `paintBook`: draw the book's dyed cover | client config; on Fabric `config/enchantingtablestyles-client.properties` | on |

A part switched off keeps the look it has and takes no dye, material or stone.

## How it works

The look is data on the vanilla block, kept with the chunk and sent to players with it; nothing replaces the block.
Masks in `assets/enchantingtablestyles/regions/` mark the areas of the table's textures (cloth, corners, base, the
book's cover), and the client draws those areas again over the vanilla model, recoloured. Only the enchanting table's
models are wrapped. A resource pack that redraws the table keeps its own art; its areas are found by colour where the
pack keeps vanilla's layout (Better Enchanting Table), or the pack can ship masks in the same format.

Works with Sodium or Embeddium, Iris or Oculus, ModernFix, Easy Magic (its table takes the same looks), JEI and EMI.

## Requirements

| Jar | Minecraft | Loader | Java |
| --- | --- | --- | --- |
| `1.20.1-forge` | 1.20.1 | Forge 47.1.3 or newer | 17 |
| `1.21.1-neoforge` | 1.21.1 | NeoForge 21.1.125 or newer | 21 |
| `1.21.1-fabric` | 1.21.1 | Fabric Loader 0.15.11+, Fabric API 0.102.0+ | 21 |
| `26.3-neoforge` | 26.3.x | NeoForge 26.3.0.76 or newer | 25 |
| `26.3-fabric` | 26.3.x | Fabric Loader 0.19.3+, Fabric API 0.161.0+ | 25 |
| `26.2-fabric` | 26.2 | Fabric Loader 0.19.3+, Fabric API 0.152.1+ | 25 |

Needed on both the server and the clients.

## Building

One source tree for every version, built with [Stonecutter](https://stonecutter.kikugie.dev/). Gradle runs on JDK 25;
each version compiles with its own Java. Details in [docs/build.md](docs/build.md).

```bash
./gradlew build                        # every jar, in versions/<version>/build/libs
./gradlew :1.21.1-neoforge:build       # one version
./gradlew :1.21.1-neoforge:runClient   # dev client
```

`-Pdev_jei=true` or `-Pdev_emi=true` adds a recipe viewer to dev runs, `-Pdev_top=true` The One Probe.

## Licence

[MIT](LICENSE).
