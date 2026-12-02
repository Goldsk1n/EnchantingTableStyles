# Building Enchanting Table Styles

One source tree, built for several Minecraft versions and loaders with [Stonecutter](https://stonecutter.kikugie.dev/)
0.10, following the layout of rotgruengelb's stonecutter-mod-template (MIT) without its Kotlin, KSP and publishing tooling.

## Supported versions

| Jar | Minecraft | Loader floor | Fabric API floor | Java |
| --- | --- | --- | --- | --- |
| `1.20.1-forge` | 1.20.1 | Forge 47.1.3 | | 17 |
| `1.21.1-neoforge` | 1.21.1 | NeoForge 21.1.125 | | 21 |
| `1.21.1-fabric` | 1.21.1 | Fabric Loader 0.15.11 | 0.102.0+1.21.1 | 21 |
| `26.3-neoforge` | 26.3.x | NeoForge 26.3.0.76 (the first non-beta) | | 25 |
| `26.3-fabric` | 26.3.x | Fabric Loader 0.19.3 | 0.161.0+26.3 (older ones crash on the released 26.3) | 25 |
| `26.2-fabric` | 26.2 | Fabric Loader 0.19.3 | 0.152.1+26.2 (the first for the released 26.2) | 25 |

Fabric nodes compile against their Fabric API floor (`deps.fabric_api_floor`) and run dev on the newest;
`-Pfabric_floor=true` runs dev on the floors. NeoForge and Forge compile and run on one version (`deps.neoforge`,
`deps.forge`, the newest), so check their floors before a release by running on them: Forge 47.4 added
`ResourceLocation.fromNamespaceAndPath`, which a jar compiled against it would call and older Forge lacks
(`core/RenderSettings` switches per version).

## Layout

- `src/main/java/com/goldskinmc/enchantingtablestyles/`
  - `core/`: shared by every node, no loader or game-object code: paint packing, the colour methods (`Shade`, `Spread`,
    `Lift`), the client's paint table (`ClientPaint`), the crafted looks (`Variants`). Kept to Java 17.
  - `common/`: the mod itself, written once for every loader and version: chunk and item paint (`ChunkPaint`,
    `ItemPaint`), the payloads (`PaintNetwork`), the server's paint (`PaintServer`), the part recipe (`DyeParts.craft`,
    `PartRecipe`, `data/enchantingtablestyles/recipe/part.json`: a dye on the cloth, a book and a dye on the book, a
    material on the corners, a stone on the base), the tooltip lines. `common/client/`: areas, the atlas sources
    (`RegionSprites`, `LiftedSprites`), the book overlay, paint from the server and the placement guess
    (`ClientPaintSync`). `common/mixin/`: block changes, block placement and the book (`enchantingtablestyles.mixins.json`).
    `common/compat/jei`, `common/compat/emi`: the recipe viewers' plugins (JEI only on 26.x, which has no EMI). What
    differs between versions is Stonecutter comments (`//? if >=1.21 {`); what it needs from a loader goes through
    `Platform` and `client/ClientPlatform`.
  - `neoforge/`, `forge/` (1.20.1), `fabric/legacy/` (Fabric before 26.x), `fabric/modern/` (Fabric 26.x): only what
    differs by loader: registration, where a chunk's paint is kept, the payloads' registration, the game's events handed
    to `PaintServer`, the model wrappers, the atlas source types, the configs, the dye clicks and the tooltip.
  - 26.x quads carry no vertex colour, so there the paint is overlay quads (`Areas.overlay`), items get theirs through
    `common/mixin26/ItemModelMixin`, and `ResourceLocation` becomes `Identifier` (a replacement in the Fabric build).
    26.2 differs from 26.3 in a few client calls (`//? if >=26.3 {` ... `//?} else if >=26 {`): an item layer takes its
    quads as a list, quad materials have no glint sheets, and model submits end with a crumbling overlay.
- `src/main/resources/`: assets (the areas' masks under `regions/`), `META-INF/neoforge.mods.toml`, `META-INF/mods.toml`
  (Forge), `fabric.mod.json`, `pack.mcmeta` (Forge), the mixin configs; each build script keeps only its own.
- `src/test/java/`: the core's tests, run on every node.
- `versions/<minecraft>-<loader>/gradle.properties`: each node's dependencies and Java version.
- `build.neoforge.gradle.kts` (ModDevGradle), `build.forge.gradle.kts` (ModDevGradle's legacy Forge plugin),
  `build.fabric.gradle.kts` (Fabric Loom through loom-back-compat); `settings.gradle.kts` names the nodes,
  `stonecutter.gradle.kts` sets the active node and the `fabric`, `neoforge`, `forge` constants.

Loader code is kept apart by package: each build script leaves the other loaders' packages out of its source set. New
features go in `common/`; a loader package grows only when a loader lacks something.

The developer's tools (Brush, Scraper, `/enchantingtablestyles` commands, whole-face paint) stay in the code but are off
in releases: the JVM property `-Denchantingtablestyles.devtools=true` turns them on before 26.x (`common/Ids.DEV_TOOLS`);
26.x builds leave them out.

## Commands

Gradle runs on Java 25 (Stonecutter 0.10 needs it) and Gradle 9.8.2; each node compiles with its own Java through
toolchains.

```bash
./gradlew build                      # every node
./gradlew :1.20.1-forge:build        # one node
./gradlew :1.21.1-neoforge:runClient # a node's client
./gradlew "Set active project to 1.20.1-forge"   # rewrite src/ for another node (Stonecutter), then back
```

Jars: `versions/<node>/build/libs/enchantingtablestyles-<loader>-<minecraft>-<version>.jar`. First builds download each node's
Minecraft and mappings (several minutes each).

Dev runs only, never shipped: `-Pdev_jei=true` and `-Pdev_emi=true` load a recipe viewer, `-Pdev_top=true` The One
Probe (26.3 NeoForge, 1.21.1 Fabric).
