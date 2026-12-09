# Kirmod
Performance enhancement and improvement mod for Minecraft 1.3.2, 1.4.7, 1.5.2 (ModLoader), 1.6.4 and 1.7.10.

## Installing

- **1.3.2, 1.4.7, 1.5.2**: install Risugami's ModLoader for that version, and put `mod_Kirmod-<version>-mc<minecraft>.zip`
  in `.minecraft/mods/`.
- **1.6.4, 1.7.10**: there is no ModLoader for these versions, so Kirmod brings a small one of its own: install the zip
  as a **jar mod** (MultiMC/Prism: *Edit instance > Version > Add to Minecraft.jar*; or copy its contents into
  `versions/<minecraft>/<minecraft>.jar` and delete `META-INF`). Kirmod's plugins (`mod_*` zips) then go in
  `.minecraft/mods/` as before.

## Building

Every push is built by GitHub Actions with [MCPCommit](https://github.com/Korwith/MCPCommit) (`Korwith/MCPCommit@main`,
so each run uses MCPCommit's main branch as it is at that moment): one build per Minecraft version in `versions/`,
regular and Lite, each giving `mod_Kirmod[-Lite]-<version>-mc<minecraft>.zip` in the run's artifacts (see
Installing). Pushing a tag like `v1.40` also publishes all of them as a GitHub release.

`ci/layout.py <minecraft> [--lite]` lays out one build in `build/<minecraft>[-lite]/` and MCPCommit builds it:

```bash
python3 ci/layout.py 1.4.7 && python3 ../MCPCommit/backend/build_mod.py all --config build/1.4.7/omnimcp.json --out dist
```

(Python 3.8+, JDK 8. `python3 ci/layout.py --list` lists the versions.)

### How the sources are laid out

| Path | What it is |
|---|---|
| `src/` | The code every version shares: nearly all of Kirmod. |
| `layers/atlas-textures/` | Code more than one version shares: the block texture modules of the versions before 1.5 (terrain.png tiles drawn by `TextureFX` animations). Listed in `versions/1.3.2/layers.txt` and `versions/1.4.7/layers.txt`. |
| `versions/<minecraft>/src/` | That version's own files: `KirCompat`, small `Kir*Base` classes, and its copies of the classes that differ too much to share (the Integrated Server Off classes, `KirPlayerManager`, the texture pack screen; for 1.5.2 the Icon-based block texture modules and `KirIconOverride`). |
| `layers/kirloader/` | Kirmod's own ModLoader (`ModLoader`, `ModLoaderHook`, and a `KirFrameHook` that uses it) for the versions Risugami's ModLoader never reached. Listed in `versions/1.6.4/layers.txt` and `versions/1.7.10/layers.txt`; each of them has its own `BaseMod` and `ModLoaderCompat`. |
| `versions/<minecraft>/omnimcp.json` | MCP pack, ModLoader (`ModLoader-<minecraft>.zip` next to it for 1.4.7 and 1.5.2), patches. |
| `versions/<minecraft>/mappings.tsv.gz` | The version's MCP names and their obfuscated names, from `ci/extract_mappings.py`. |
| `versions/<minecraft>/invtweaks-tree.txt` | Items added in that version, added to Inventory Tweaks' default tree. |
| `versions/<minecraft>/textures.txt`, `remove.txt` | 1.5.2 and later: images exported as block icons (`textures/blocks/kirmod_*.png`; under `assets/minecraft/` from 1.6, with a `root` line), and paths left out (the bundled texture packs). |

The layout copies `src/`, then each layer, then the version's folder over it (a file replaces the one of the same
path), and generates `KirNames.java`. Kirmod's sources are written as if every vanilla class were in
`net.minecraft.src` (as up to MCP 8); the layout corrects the imports for each version's own packages (1.6.4 has
`Minecraft` in `net.minecraft.src`; 1.7.10's MCP puts every class in a package), from the class names in
`versions/<minecraft>/mappings.tsv.gz`.

### Writing code that works on every version

- Write against 1.3.2's MCP names in `src/`. Where a vanilla name or call differs, add a method to **every**
  `versions/*/src/net/minecraft/src/KirCompat.java` and call that (`KirCompat.itemID(item)`,
  `KirCompat.openContainer(player)`, `KirCompat.windowClick(...)` with a `KirCompat.CLICK_*` mode...).
- Where a vanilla method you override changed its name or signature, extend the version's base class instead
  (`KirPlayerControllerBase.kirWindowClick`, `KirItemInWorldManagerBase.onServerTick`,
  `KirRenderPlayerBase.renderArm`, `KirProfilerBase.lastSectionName`, `KirChunkCacheBase`,
  `KirPlayerFileDataBase`, `KirRenderBlocksBase`, `KirRenderGlobalBase`, `KirRenderBase`, `KirScreenBase`,
  `KirFurnaceBase`, `KirBlockFurnaceBase`), or add one the same way. Sources have no `@Override`, so a vanilla
  signature that changes in a new version silently stops being overridden: compare which methods override vanilla
  ones in each version's build when porting.
- Blocks and items are objects from 1.7 (their ids remain): look them up with `KirCompat.block(id)`,
  `KirCompat.item(id)`, `KirCompat.blockIdAt(world, x, y, z)`, `KirCompat.itemId(stack)`, and name vanilla's own
  by id. Chat messages, textures (`KirCompat.bindTexture(mc, "/gui/gui.png")` takes the path from before 1.6),
  sounds (`KirSound`), skins and capes (`KirCompat.addPlayerTexture`...) and the GUI fields 1.7's MCP leaves
  unnamed (`KirCompat.buttonX`, `guiLeft`...) all go through these classes.
- Reflection: `KirUtil.findField(RenderGlobal.class, "worldRenderers")`, `findMethod`, `setStaticField`... take
  the MCP name only, as a string literal. The layout looks each one up in the version's mappings and writes
  the obfuscated name into `KirNames`; a name the version doesn't have fails the layout (and so CI) instead
  of quietly switching the feature off in game. `KirUtil.replaceBlock`/`replaceItem` need no name at all.
- `KirEdition.MC_VERSION` is the version being built; `KirEdition.TEXTURE_PACKS` says whether it has Kirmod's
  Texture Packs screen (not Lite, not from 1.5).
- `ci/layout.py --lenient-names` only warns about reflected names a version lacks, for porting to a new version.

### The Minecraft versions

- **1.3.2**: MCP 7.2 with Risugami's ModLoader (downloaded from archive.org, checked by sha256).
- **1.4.7**: MCP 7.26a and ModLoader 1.4.7. Adds what 1.4 changed: click modes, anvil and beacon screens and
  items for Inventory Tweaks, command blocks and beacons that Tile Suppressor never freezes, beacon beams kept
  at their own distance by Tile Entity Distance, per-world `Vec3` pools (Multi-Core Chunks gives each worker
  its own), and the integrated server's 1.4 portal and respawn handling for Integrated Server Off. ModLoader
  1.4.7 has only 19 free terrain.png sprites (1.3.2: 32) and the Legacy tiles need 28, so Legacy Storage Blocks
  is unavailable on 1.4.7 (`KirTerrainSprites`: a module that can't get all its sprites stands aside instead of
  ModLoader stopping the game). Held Item Name is unavailable from 1.4, whose HUD shows the name itself.
- **1.5.2**: MCP 7.51 and ModLoader 1.5.2. Everything for 1.4.7, plus: the Legacy chest, storage block and
  sticky piston textures as icons of their own, the Textures group, Ruby Ore and the Ruby item and block drawn
  into vanilla's icons (`KirIconOverride`), trapped chests, hoppers, comparators and daylight sensors that Tile
  Suppressor never freezes, Integrated Server Off parking the server through 1.5's server log, and no Texture
  Packs screen or Drag Click (1.5 does HD texture packs and stack dragging itself). Kirmod's button in Options sits
  beside Touchscreen Mode (1.5's Texture Packs button took the old place).
- **1.6.4**: MCP 8.11 and Kirmod's own ModLoader (`layers/kirloader`): `net.minecraft.client.main.Main` gets one line
  that starts it (`patches/client/main-loader-hook.patch`), so this build ships that class and is installed as a jar
  mod. It loads `mod_*` mods from the game jar and `.minecraft/mods/` and calls `load`, `modsLoaded`, the tick hooks,
  keys, `addRenderer` and `registerAnimation` (at startup and after each resource reload) as ModLoader did; the
  game's profiler sections tell it where a frame starts and ends. Everything for 1.5.2, with what 1.6 changed:
  resource packs (textures by `ResourceLocation`, Kirmod's own images still readable at `/kirmod/...` and replaceable
  by a pack under `assets/minecraft/kirmod/`), the block atlas made again once Kirmod's blocks are in (1.6 registers
  icons only when an atlas is made), the Textures group and Rubies drawn into the stitched atlas, chest models,
  skins and capes from the TextureManager, float health, chat components, the new items in Inventory Tweaks' tree,
  and the Options button beside Touchscreen Mode (Resource Packs has the old place and id).
- **1.7.10**: MCP 9.08 and Kirmod's own ModLoader, as 1.6.4. Blocks and items are registry objects (Kirmod's
  replacements are put in the registries and their items), the atlas has mipmap levels, sound is SoundHandler's
  (vanilla's `MusicTicker` is held while Kirmod plays the music; the game's own Nether and End music join Kirmod's
  Nether and End soundtracks), the screenshot key is held off while Kirmod's camera keys are F2, OptiFine Render Fix
  sends up to 32 chunks a few at a time (1.7 stops at 20, all at once), Beta Lighting's chunk builder keeps 1.7's
  sorting of water faces, and the Options button sits beside Super Secret Settings. **Integrated Server Off is not
  ported to 1.7.10 yet** (its networking moved to Netty): the setting shows as unavailable and worlds run on the
  integrated server.

All of them make `Tessellator`'s constructor protected so `KirTessellator` compiles (`patches/client/`);
`Tessellator` is excluded, so the release never ships it. Up to 1.5.2 no base class is shipped at all (it would
break Forge); 1.6.4 and 1.7.10 ship only `Main`, with the one line that starts Kirmod's ModLoader. `resources/` goes
into the zip as it is. The version comes from `mod_Kirmod.KIRMOD_VERSION`.

### CommandLib

CommandLib, the client chat command library (`mod_CommandLib`, `ClientCommand`, `ClientCommandException`), is part
of Kirmod's `src/` and ships in every build, so `/kirmod`, `/cape`, `/rename` and the rest work on every version
without a separate mod. Remove the old `mod_CommandLib-1.0.zip` from `mods/`: its classes have the same names. The
class names, API and `config/CommandLib.cfg` are unchanged, so Kirmod Extras and Storage Spaces still compile against
`src/`.

### Kirmod Lite

Every build also has a Lite variant, `mod_Kirmod-Lite-<version>-mc<minecraft>.zip`. It is the same mod
without the Texture Packs, Skin Packs and Capes screens, their header buttons and commands, and the bundled packs and
capes, so it is much smaller. The block textures (chests, storage blocks, rubies, sticky pistons) and HD texture pack
support stay, and vanilla's texture pack screen works as usual. `ci/layout.py --lite` lays it out: `KirEdition.LITE`
set to `true`, `resources/` without `kirmod/texturepacks`, `skins` and `capes`, and an `omnimcp.json` that leaves the
three screens' classes out of the zip.

## Inventory Tweaks and Click Tweaks (1.39)

Two inventory tabs are built into Kirmod's settings since 1.39:

- **Inventory Tweaks** (`KirInvTweaks*`, `KirModuleInvTweaks`): a port of Inventory Tweaks 1.43b by Jimeo Wan
  (MIT licence, notice in `resources/kirmod/invtweaks/LICENSE.txt`). Sorting by rules with the sort key (the original's
  "Sort inventory" binding, so options.txt carries over), the chest sort buttons and middle-click sorting, click
  shortcuts, auto-refill, sort on pickup and auto-equip armor. It reads the original's files in `.minecraft/config`
  (`InvTweaksRules.txt`, `InvTweaksTree.txt`, `InvTweaks.cfg`) and takes its first settings from `InvTweaks.cfg`. It
  stays off while the original `mod_InvTweaks` is installed.
- **Click Tweaks** (`KirModuleMassShiftClick`, `KirModuleShiftDropAll`, `KirModuleDragClick`): the former
  `mod_KirmodInventory` plugin. Remove `mod_KirmodInventory-*.zip` from `mods/`: its classes have the same names.

Drag Click now only starts a drag on the player's own press (the first inventory click since the last frame, on the
slot under the mouse). Before, a sort button's clicks, made while the mouse button was still down, started a
left-drag, and Inventory Tweaks then dropped the held stack into the player's inventory.
