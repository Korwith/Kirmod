# Kirmod development notes

The full build, layout, porting and per-version notes (formerly the README).

Performance enhancement and improvement mod for Minecraft Alpha 1.1.2_01 and 1.2.6, Beta 1.6.6 and 1.7.3, 1.0, 1.1, 1.2.3, 1.2.5,
1.3.2, 1.4.7, 1.5.2 (ModLoader), 1.6.4, 1.7.10, 1.8.8 and 1.8.9.

**[Downloads](https://github.com/Korwith/Kirmod/tree/downloads)** · [Kirmod Extras downloads](https://github.com/Korwith/Kirmod-Extras/tree/downloads)

## Installing

- **Beta 1.6.6, Beta 1.7.3, 1.0, 1.1, 1.2.5, 1.3.2, 1.4.7, 1.5.2**: install Risugami's ModLoader for that version, and put
  `mod_Kirmod-<version>-mc<minecraft>.zip` in `.minecraft/mods/` (Beta 1.7.3's file is `...-mcb1.7.3.zip`).
- **1.6.4, 1.7.10, 1.8.8, 1.8.9**: there is no ModLoader for these versions, so Kirmod brings a small one of its own: install the zip
  as a **jar mod** (MultiMC/Prism: *Edit instance > Version > Add to Minecraft.jar*; or copy its contents into
  `versions/<minecraft>/<minecraft>.jar` and delete `META-INF`). Kirmod's plugins (`mod_*` zips) then go in
  `.minecraft/mods/` as before.

OptiFine is optional and not inside Kirmod's zips (see OptiFine). Kirmod works without it; to get its video settings
in Kirmod's OptiFine tab, install the OptiFine build that [DOWNLOADS.md](../DOWNLOADS.md) links for your version into the
game jar (OptiFine only runs from there; with ModLoader on Beta 1.7.3–1.5.2, and delete `META-INF`). Without it the
OptiFine tab is grayed out.

## Building

Every push is built by GitHub Actions with [MCPCommit](https://github.com/Korwith/MCPCommit) (`Korwith/MCPCommit@main`,
so each run uses MCPCommit's main branch as it is at that moment): one build per Minecraft version in `versions/`,
regular and Lite, each giving `mod_Kirmod[-Lite]-<version>-mc<minecraft>.zip` in the run's artifacts (see
Installing). Pushing a tag like `v1.40` also publishes all of them as a GitHub release, and then each zip, unchanged,
as its own version of [Kirmod on Modrinth](https://modrinth.com/mod/kirmod) (`ci/modrinth.py`; Lite on the same page).

The tag names `KIRMOD_VERSION` and a build: `v1.40` is build 1, `v1.40-build2` is build 2 (the same version with
small changes). A tag that doesn't match `KIRMOD_VERSION` fails the run before anything is built. On Modrinth the
versions are named `Kirmod 1.40 build 2 for 1.7.10` / `Kirmod Lite 1.40 build 2 for 1.7.10`, numbered
`1.40-b2+1.7.10` / `1.40-b2-lite+1.7.10`. Re-running a tag's workflow uploads only what Modrinth doesn't have yet.
The token is the `MODRINTH_API_KEY` repository secret (scopes: Create versions, Read versions, Read projects).

`ci/layout.py <minecraft> [--lite]` lays out one build in `build/<minecraft>[-lite]/` and MCPCommit builds it:

```bash
python3 ci/layout.py 1.4.7 && python3 ../MCPCommit/backend/build_mod.py all --config build/1.4.7/omnimcp.json --out dist
```

(Python 3.8+, JDK 8. `python3 ci/layout.py --list` lists the versions.) The build never contains OptiFine.

### How the sources are laid out

| Path | What it is |
|---|---|
| `src/` | The code every version shares: nearly all of Kirmod, `KirCompat` and the `Kir*Base` classes included. Where versions differ, a class holds each version's lines between `//#if MC` lines (see below). A class only some versions have is wrapped in one `//#if` (the Integrated Server Off classes: `MC >= 1.3 && MC < 1.7`; the Icon-based block texture modules and `KirIconOverride`: `MC >= 1.5`). |
| `layers/atlas-textures/` | Code more than one version shares: the block texture modules of the versions before 1.5 (terrain.png tiles drawn by `TextureFX` animations, added through `KirAnimations`), and those versions' texture pack screen and `KirTexturePacks` (Alpha 1.1.2_01, which has no texture packs, on Kirmod's own pack list). Listed in the `layers.txt` of Beta 1.6.6 to 1.4.7. |
| `layers/texture-packs/` | The Texture Packs screen of 1.5.2 and later (`GuiKirmodTexturePacks`, `KirPackFiles`, `KirTexturePacks`) and `KirLegacyPack`, which serves the bundled 1.4 packs in those versions' layout (see Texture packs from 1.5). Listed in the `layers.txt` of 1.5.2, 1.6.4 and 1.7.10. |
| `versions/<minecraft>/src/` | What only that version has: stand-ins that replace a shared class whole and classes no other version could share (Alpha 1.1.2_01's texture pack classes, `KirPack*`: see porting-alpha.md). A version's own way of making a call goes in the shared class under `//#if MC`, never in a copy here. |
| `layers/pre-integrated-server/` | What the versions before 1.3 (Beta 1.6.6, 1.7.3, 1.0, 1.1, 1.2.5) share: no integrated server, so singleplayer runs on the client. Kirmod's frame hook is an `EntityRendererProxy` subclass and its world tick hook a `KirTileEntityList` (there is no profiler instance to hook), `KirInteraction`'s player controllers subclass each of `PlayerControllerSP`/`Creative`/`MP`, backups save on the client thread and hold the File IO thread during the copy, `KirTextField` stands in for `GuiTextField` (`renames.txt`), and the modules for what these versions lack say so (Integrated Server, OptiFine Render Fix, Rubies, End Overworld Sky, Multi-Core Chunks). |
| `layers/pre-1.2/` | What Alpha, Beta 1.6.6 and 1.7.3, 1.0 and 1.1 share on top of that: `KirBaseMod` (ModLoader's capitalized hooks). (Text trimming and wrapping, `KirFont`, is in `src/` behind `//#if MC < 1.2.4`: 1.2.3 needs it too.) |
| `layers/pre-1.0/` | What Alpha and Beta (1.6.6, 1.7.3) share: Beta Lighting as unavailable, plain chests (`KirModuleChests`), Beta's block renderer and player model (`KirRenderBlocks`, `KirSkinModel`), and Hardcore Hearts, XP Bar Color and Saturation Display as unavailable. |
| `layers/alpha/` | Alpha only: Kirmod's own ModLoader hooks on top of Risugami's Alpha ModLoader (`KirModLoader`, `KirBaseMod`, and a `KirFrameHook` that replaces the entity renderer), and capes (`KirAlphaCape`: Alpha draws none, so Kirmod's player renderer draws the chosen one as Beta does). See [porting-alpha.md](porting-alpha.md). |
| `layers/kirloader/` | Kirmod's own ModLoader (`ModLoader`, `ModLoaderHook`, and a `KirFrameHook` that uses it) for the versions Risugami's ModLoader never reached. Listed in the `layers.txt` of 1.6.4, 1.7.10, 1.8.8 and 1.8.9, with its `BaseMod` and `ModLoaderCompat`. |
| `layers/netty-server/` | 1.7.10, 1.8.8 and 1.8.9: the stand-ins of `KirLocalGame` and `KirLocalServer` saying Integrated Server Off is not ported from 1.7 (the integrated server's connection is Netty's from then). |
| `layers/no-chunk-builder/` | The stand-ins of `KirChunkBuilder` and `KirTessellator` for the versions without Multi-Core Chunks: before 1.3 (one `Vec3D` pool for every thread) and from 1.8 (the game builds chunks on worker threads itself). |
| `layers/1.8/` | 1.8.8 and 1.8.9: `KirTess` and `KirGL`, which keep 1.7's `Tessellator` and `GL11` calls for Kirmod's code on 1.8's `WorldRenderer` and `GlStateManager` (`renames.txt`: "Tessellator KirTess", "GL11 KirGL"), and 1.8's `KirRenderGlobal` with `KirTileRendererDispatcher`, `KirRenderChunks` and `KirLitRegionCache`, and `KirBlockModels`, the resource pack of Kirmod's block models (see the 1.8 section below). |
| `versions/<minecraft>/omnimcp.json` | MCP pack, ModLoader (`ModLoader-<minecraft>.zip` next to it for 1.4.7 and 1.5.2), patches. |
| `versions/<minecraft>/optifine.json` | The OptiFine build made for that version, linked from DOWNLOADS.md (never bundled): its file in [OptiArchive](https://github.com/Korwith/OptiArchive), the archive commit it is read from, and its sha256 (`ci/optifine.py --update` picks them). |
| `versions/<minecraft>/mappings.tsv.gz` | The version's MCP names and their obfuscated names, from `ci/extract_mappings.py`. |
| `versions/<minecraft>/invtweaks-tree.txt` | Items added in that version, added to Inventory Tweaks' default tree. |
| `versions/<minecraft>/renames.txt` | Before 1.3: vanilla classes the shared sources name otherwise (`Vec3 Vec3D`; `GuiTextField KirTextField`), renamed in every laid-out source. 1.8 renames `EntityClientPlayerMP` (merged into `EntityPlayerSP`), puts Kirmod's stand-ins in for `Tessellator` and `GL11` (the stand-in's own source is left alone, and an import of the old class elsewhere dropped), and renames one member, `member fontRenderer fontRendererObj` (Minecraft's font renderer, everywhere the sources use it). Alpha and Beta 1.6.6 add `members b1.7.3` (every member Kirmod names as Beta 1.7.3's MCP does is renamed to that version's name for the same searge number, in code only: MCP 4.1 left some of them unnamed, `StatFileWriter.writeStat` is `func_27184_a`), `keep <name>` (a name left out of that) and, for Alpha 1.1.2_01, `package -` (its classes are all in the default package: the laid-out sources go there too). |
| `versions/<minecraft>/names.txt` | Alpha 1.1.2_01: `<searge name> <name>` lines MCPCommit renames the decompiled game with (omnimcp.json's `names`), so it compiles under Alpha 1.2.6's names. Generated with its `mappings.tsv.gz` by `ci/extract_mappings.py` from the two decompiled workspaces (see porting-alpha.md); its `mappings.tsv.gz` has `A` lines (aliases) the member renames use. |
| `versions/<minecraft>/libraries/` | Alpha: compile-only copies of Risugami's `BaseMod`/`ModLoader` under their real names, never shipped (MCP 2.5 can't decompile ModLoader without renaming it for good). |
| `versions/<minecraft>/textures.txt` | 1.5.2 and later: images exported as block icons (`textures/blocks/kirmod_*.png`; under `assets/minecraft/` from 1.6, with a `root` line). |
| `versions/<minecraft>/remove.txt` | Paths of the build the version leaves out (none at the moment: a class only some versions have says so with a whole-file `//#if`). |
| `versions/<minecraft>/resources/kirmod/texturepacks/legacy.txt` | 1.5.2 and later: where that version finds each image of a 1.4 texture pack, from `ci/make_legacy_pack_map.py`. |

The layout copies `src/`, then each layer, then the version's folder over it (a file replaces the one of the same
path), keeps each source's lines for the version (`//#if MC`, below), and generates `KirNames.java`. Kirmod's sources are written as if every vanilla class were in
`net.minecraft.src` (as up to MCP 8); the layout corrects the imports for each version's own packages (1.6.4 has
`Minecraft` in `net.minecraft.src`; 1.7.10's MCP puts every class in a package), from the class names in
`versions/<minecraft>/mappings.tsv.gz`.

### One source for every version: `//#if MC`

A class is written once, even where versions differ. The lines that differ go between directives the layout reads,
nestable, with conditions on `MC`, the version being built:

```java
    public static int itemID(Item item)
    {
//#if MC < 1.4
        return item.shiftedIndex;
//#elif MC < 1.7
        return item.itemID;
//#else
        return Item.getIdFromItem(item);
//#endif
    }
```

- A condition is `MC <op> <version>` (`==`, `!=`, `>=`, `<=`, `>`, `<`), joined with `&&` and `||`. Versions compare
  as Minecraft versions: `b1.7.3` is before `1.0`, and `1.5` before `1.5.2`, so `MC >= 1.5` holds for 1.5.2 and
  `MC < 1.5` doesn't. Write `MC >= 1.5`/`MC < 1.5` for a range and `MC == 1.6.4` for one version.
- The lines of the other branches and the directives become empty lines in the build, so line numbers in compile
  errors match the source.
- A file left with no code at all for a version (everything inside one `//#if`, first line to last) isn't in that
  version's build: that is how a class says which versions have it (`//#if MC >= 1.3 && MC < 1.7` around
  `KirLocalController`, `//#if MC >= 1.3` around `KirChunkCache`).
- Keep directives out of comments: write a class or method comment once, saying where versions differ.
- A shared class that a version replaces with something else entirely (a stand-in saying a module is unavailable)
  can still live in `layers/` or `versions/<minecraft>/src/` under the same name; anything that is the same code with
  other vanilla names goes in the one shared file.

### Writing code that works on every version

- Write against 1.3.2's MCP names in `src/`. Where a vanilla name or call differs, add a method to `KirCompat`, with
  each version's call under `//#if MC` where they differ, and call that (`KirCompat.itemID(item)`,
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
- Mods extend `KirBaseMod`, not `BaseMod`, and call `registerKey`, `setInGameHook` and `setInGUIHook` through it:
  ModLoader before 1.2 capitalizes every hook (`OnTickInGame`, `KeyboardEvent`...; Beta 1.7.3 also has `Version()`, no
  `load()` and no partial ticks), and those versions' `KirBaseMod` (`layers/pre-1.2/`) passes them on to the hooks
  Kirmod implements.
- A module for something a version doesn't have stays registered (its key stays in Kirmod.cfg) and is marked with
  `unavailableBecause(reason)`: it shows as unavailable with that reason and never runs (`KirCompat.HAS_END`,
  `HAS_TITLE_PANORAMA`, `HAS_ITEM_NBT`, `SHARED_VEC3_POOL` say what a version has).
- `KirEdition.MC_VERSION` is the version being built, as players know it ("Beta 1.7.3"; `MC_ID` is "b1.7.3"); `KirEdition.TEXTURE_PACKS` says whether it has Kirmod's
  Texture Packs screen and bundled packs (every version but Lite).
- `ci/layout.py --lenient-names` only warns about reflected names a version lacks, for porting to a new version.

### The Minecraft versions

- **Beta 1.7.3, 1.0, 1.1, 1.2.5** (MCP 4.3, 5.0, 5.6 and 6.2, decompiled with JAD through wine; mappings from their
  CSVs, `ci/extract_mappings.py`) come before the integrated server: a singleplayer world is the client's own, ticked
  on its thread, so Integrated Server Off and OptiFine Render Fix have nothing to do. Multi-Core Chunks is unavailable:
  `Vec3D` has one static pool every thread shares, and water and lava take their flow vectors from it while a chunk
  is built. End Overworld Sky (and End Weather) is unavailable, since singleplayer's End is the saved world itself.
  No emeralds (Rubies) or ender chests before 1.3. Beta 1.7.3 also has no End (End Stone texture and End soundtrack
  are off), no title panorama (Panorama Screenshots), no item data (`/rename`), no creative mode, and is itself the
  lighting Beta Lighting brings back and has plain-block chests, so those two are off; its 64x64 skins are drawn on
  Beta's model (no outer layer). Everything else works: the settings screen, the OptiFine tab, Inventory and Click
  Tweaks, block textures, Tile Suppressor and Sign Ticking, Efficient Furnaces, Backups, the music player, skins,
  capes and texture packs, CommandLib.
- **Beta 1.6.6**: MCP 4.1 and ModLoader b1.6.6, laid out like Beta 1.7.3 (the same layers) with `members b1.7.3` in its
  `renames.txt` for the members MCP 4.1 left unnamed. What Beta 1.7 brought is left out with `//#if MC < b1.7`: no
  pistons (Sticky Piston Sides and Tile Suppressor's moving pistons), no removed flag on tile entities (a tile entity is
  gone when the world has another there, as in Alpha), tick hooks that return nothing in ModLoader b1.6.6
  (`KirBaseMod`), and Alpha's bricks and Beta's cobblestone are already its own tiles (both options unsupported). No
  OptiFine was made for it (only its forerunners OptiFog and Optimine), so it has no `optifine.json` and the OptiFine
  tab is unsupported, as on Alpha.
- **1.3.2**: MCP 7.2 with Risugami's ModLoader (downloaded from archive.org, checked by sha256).
- **1.4.7**: MCP 7.26a and ModLoader 1.4.7. Adds what 1.4 changed: click modes, anvil and beacon screens and
  items for Inventory Tweaks, command blocks and beacons that Tile Suppressor never freezes, beacon beams kept
  at their own distance by Tile Entity Distance, per-world `Vec3` pools (Multi-Core Chunks gives each worker
  its own), and the integrated server's 1.4 portal and respawn handling for Integrated Server Off. ModLoader
  1.4.7 has only 19 free terrain.png sprites (1.3.2: 32) and the Legacy tiles need 28, so Legacy Storage Blocks
  is unavailable on 1.4.7 (`KirTerrainSprites`: a module that can't get all its sprites stands aside instead of
  ModLoader stopping the game). Held Item Name is unavailable from 1.4, whose HUD shows the name itself.
  3D Dropped Items draws dropped items itself before 1.4 (`KirModuleItems3D.Renderer`, a copy of 1.5's
  `renderDroppedItem`); from 1.4 vanilla draws them in 3D with Fancy graphics, and Kirmod's renderer only sets
  `fancyGraphics` while vanilla's `RenderItem` draws a dropped item, so the setting picks flat, Fancy-only or always 3D.
- **1.5.2**: MCP 7.51 and ModLoader 1.5.2. Everything for 1.4.7, plus: the Legacy chest, storage block and
  sticky piston textures as icons of their own, the Textures group, Ruby Ore and the Ruby item and block drawn
  into vanilla's icons (`KirIconOverride`), trapped chests, hoppers, comparators and daylight sensors that Tile
  Suppressor never freezes, Integrated Server Off parking the server through 1.5's server log, the Texture Packs
  screen and bundled packs in 1.5's layout (see Texture packs from 1.5; 1.5 draws HD packs and their animations
  itself), and no Drag Click (1.5 drags stacks itself). Kirmod's button in Options sits beside Touchscreen Mode
  (1.5's Texture Packs button took the old place, and opens Kirmod's screen).
- **1.6.4**: MCP 8.11 and Kirmod's own ModLoader (`layers/kirloader`): `net.minecraft.client.main.Main` gets one line
  that starts it (`patches/client/main-loader-hook.patch`), so this build ships that class and is installed as a jar
  mod. It loads `mod_*` mods from the game jar and `.minecraft/mods/` and calls `load`, `modsLoaded`, the tick hooks,
  keys, `addRenderer` and `registerAnimation` (at startup and after each resource reload) as ModLoader did; the
  game's profiler sections tell it where a frame starts and ends. Everything for 1.5.2, with what 1.6 changed:
  resource packs (textures by `ResourceLocation`, Kirmod's own images still readable at `/kirmod/...` and replaceable
  by a pack under `assets/minecraft/kirmod/`), the block atlas made again once Kirmod's blocks are in (1.6 registers
  icons only when an atlas is made), the Textures group and Rubies drawn into the stitched atlas, chest models,
  skins and capes from the TextureManager, float health, chat components, the new items in Inventory Tweaks' tree,
  the bundled texture packs as resource packs (Kirmod's screen takes the place of the resource pack screen), and the
  Options button beside Touchscreen Mode (Resource Packs has the old place and id).
- **1.7.10**: MCP 9.08 and Kirmod's own ModLoader, as 1.6.4. Blocks and items are registry objects (Kirmod's
  replacements are put in the registries and their items), the atlas has mipmap levels, sound is SoundHandler's
  (vanilla's `MusicTicker` is held while Kirmod plays the music; the game's own Nether and End music join Kirmod's
  Nether and End soundtracks), the screenshot key is held off while Kirmod's camera keys are F2, OptiFine Render Fix
  sends up to 32 chunks a few at a time (1.7 stops at 20, all at once), Beta Lighting's chunk builder keeps 1.7's
  sorting of water faces, and the Options button sits beside Super Secret Settings. **Integrated Server Off is not
  ported to 1.7.10 yet** (its networking moved to Netty): the setting shows as unavailable and worlds run on the
  integrated server. Vanilla's resource pack screen stays (1.7 stacks packs); Kirmod's Texture Packs screen opens
  from Kirmod's settings and `/texturepack`, and puts one pack in use.

- **1.8.8, 1.8.9**: MCP 9.18 and Kirmod's own ModLoader, as 1.7.10. MCP never released a pack for 1.8.9: MCPCommit
  makes one from 9.18 (`backend/studio/derived/1.8.9-mcp918.txt`), since 1.8.9's classes are 1.8.8's but for the
  Realms notifications option (GameSettings, GuiScreen, GuiMainMenu and the Realms proxy changed members), so both
  versions build from the same sources. 1.8 rebuilt rendering: positions are `BlockPos` and sides `EnumFacing` (the
  shared code keeps x, y, z and side numbers, converted in `KirCompat` and the overrides), blocks are drawn from
  models built on worker threads, and every draw goes through `WorldRenderer` and `GlStateManager`. `KirTess` and
  `KirGL` (`layers/1.8`) keep Kirmod's 1.7 calls, the second so GlStateManager's cache of the bound texture, colour and
  capabilities never goes stale. `KirRenderGlobal` is 1.8's own: Block Outline's highlight redraws the block's model,
  Beta Lighting writes its lightmap in `setupTerrain` (Beta's smooth lighting corners are not done: 1.8 bakes its own),
  and for Dynamic Lights the chunks are `KirRenderChunks`, a copy of `RenderChunk.rebuildChunk` reading a
  `KirLitRegionCache`. Tile Entity Render Distance and Dynamic Lights on tile entities are in
  `KirTileRendererDispatcher`, which takes `TileEntityRendererDispatcher.instance`'s place (its constructor made
  protected only to compile, `patches/client/tile-entity-dispatcher-constructor.patch`, the class excluded). Swapped
  blocks (Efficient Furnaces) keep their own block states, which take the original's state ids, and the block models
  are found again after the swap (`KirTextures`). Legacy chests, Legacy Storage Blocks and Sticky Piston Sides draw
from block models: `KirBlockModels` (`layers/1.8`) is an in-memory resource pack in `Minecraft.defaultResourcePacks`,
just over the game's own, that serves the block states and models the three modules write (`model(path)`: storage
block and sticky piston models over vanilla's, using the `kirmod_*` textures of `textures.txt`; for chests a block state
file and a cube model per facing and double-chest side, with 1.7's tiles from `KirModuleChests.chestTile`, and item
models), and reloads the resources once a setting changes (also Festive Chests or Rubies under them). The chest blocks
are swapped for ones with a `kirmod_join` property set in `getActualState` (where a double chest's other half is) and
render type 3 while the Legacy models are loaded; otherwise they are built-in blocks (tile entity renderer only), as
vanilla's are. Everything that must match the loaded models (render type, bounds, the renderers, which then draw only
the breaking cracks) reads what `KirBlockModels` last loaded, never the setting. Players are drawn by RenderManager's skin renderers, so KirSkins'
  renderer takes both their places; 1.8 draws 64x64 skins itself, and a 64x32 skin Kirmod puts on is turned into the
  square layout as 1.8 does for downloads. The world hook's profiler sections are `blockEntities` and
  `pendingBlockEntities`, around `tickableTileEntities`. Not needed on 1.8 (`mod_Kirmod.markUnsupported`): Multi-Core
  Chunks, OptiFine Render Fix (the integrated server follows the render distance itself), 3D Dropped Items, Sign Ticking
  (signs don't tick). Not ported yet: Integrated Server Off (as 1.7.10). OptiFine for 1.8 only came as Ultra builds: their
  `optifine.json` pins the newest Ultra build (`ci/optifine.py` `ULTRA_ONLY`), which is fine there because Kirmod's
  Multi-Core Chunks, which Ultra's multi-core chunk loading clashes with, is unavailable on 1.8.

Up to 1.7.10 the builds make `Tessellator`'s constructor protected so `KirTessellator` compiles (`patches/client/`);
`Tessellator` is excluded, so the release never ships it (1.8's needs no change; its `TileEntityRendererDispatcher` is
made protected and excluded instead). Up to 1.5.2 Kirmod's own build ships no base class at all (it would break Forge);
1.6.4 to 1.8.9 ship only `Main`, with the line that starts Kirmod's ModLoader. `resources/`
goes into the zip as it is; no OptiFine class is in it (see OptiFine). The version comes from `mod_Kirmod.KIRMOD_VERSION`.

### Texture packs from 1.5

The bundled texture packs (`resources/kirmod/texturepacks/`, listed in `index.txt`) are 1.3/1.4 texture packs: every
block is a tile of the pack's `terrain.png` and every item a tile of `gui/items.png`. 1.5 reads one image per block and
item (`textures/blocks/stone.png`), and 1.6 reads resource packs, with every image under `assets/minecraft/textures/`
and a new name. Rather than shipping each pack three times, `KirLegacyPack` (`layers/texture-packs/`) answers the
game's requests from the old pack while it runs: the version's `legacy.txt` says which tile of `terrain.png` or
`items.png`, or which old image, each new image is; a tile is cut out at the pack's resolution (HD packs included).
GUI sheets the new version added to (widgets, icons, the inventory) are the pack's image over the game's, so the new
parts show; images the old packs never had (newer blocks and items, and the animated water, lava, fire, portal,
compass and clock) are the game's own. Each version's `KirTexturePacks` wraps it in that version's pack class: a
`TexturePackImplementation` in 1.5 (selected like 1.4's built-in packs, through the `skin` option), a resource pack
from 1.6, put in `Minecraft.defaultResourcePacks` over the game's own while it is in use (saved as `kirmod/PACK` in
the `skin` option in 1.6, in `resourcePacks` in 1.7). Kirmod's Texture Packs screen (`GuiKirmodTexturePacks`) is shared
by these versions and lists the bundled packs and the game's own (`texturepacks/` in 1.5, `resourcepacks/` from 1.6).

`legacy.txt` is made by matching images by their pixels, vanilla 1.4.7's tiles and files against each version's:

```bash
python3 ci/make_legacy_pack_map.py <folder with the 1.4.7, 1.5.2, 1.6.4 and 1.7.10 client jars unzipped by version>
```

(Pillow needed; the tables are committed, so CI doesn't run it.)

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

## OptiFine (1.40)

OptiFine is an **optional dependency**: no build carries it (Modrinth rejects mods that bundle OptiFine), and Kirmod
runs fine without it. Kirmod's settings have an **OptiFine** tab, which lists OptiFine's video settings when the player
has installed OptiFine, and is grayed out (not clickable; its tooltip says how to install OptiFine) when not. Without
OptiFine, Kirmod's OptiFine Patches (Multi-Core Chunks, OptiFine Render Fix) are under General instead.

**Which OptiFine.** The newest *standard* HD build each version has in
[Korwith/OptiArchive](https://github.com/Korwith/OptiArchive): never Ultra (`HD_U`), whose multi-core chunk loading
fights Kirmod's Multi-Core Chunks, nor the multi-threaded (`HD_MT`), Smooth (`HD_S`) or anti-aliasing (`HD_AA`) builds
of the years before 1.3, nor Light (`L`), which lacks most of the video settings.

| Minecraft | OptiFine |
|---|---|
| Beta 1.6.6 | none (only OptiFog and Optimine, which aren't OptiFine) |
| Beta 1.7.3 | beta_OptiFine_1.7.3_HD_G |
| 1.0 | OptiFine_1.0.0_HD_D3 |
| 1.1 | OptiFine_1.1_HD_D6 |
| 1.2.5 | OptiFine_1.2.5_HD_C6 |
| 1.3.2 | OptiFine_1.3.2_HD_B4 |
| 1.4.7 | OptiFine_1.4.6_HD_D5 (1.4.7 kept 1.4.6's obfuscation, so 1.4.6's builds are 1.4.7's) |
| 1.5.2 | OptiFine_1.5.2_HD_D5 |
| 1.6.4 | OptiFine_1.6.4_HD_D1 |
| 1.7.10 | OptiFine_1.7.10_HD_D1 |

`versions/<minecraft>/optifine.json` pins each one (file, OptiArchive commit, sha256), and `ci/downloads.py` links it
next to Kirmod's downloads in [DOWNLOADS.md](../DOWNLOADS.md). CI's first job also runs `ci/optifine.py --check`, which
warns when OptiArchive has a newer standard build than the pinned one; `python3 ci/optifine.py --update [minecraft...]`
pins it.

**The OptiFine tab** (`KirOptifine`) lists what OptiFine adds to Video Settings, as rows like Kirmod's own: first the
**OptiFine Patches** dropdown (Kirmod's Multi-Core Chunks and OptiFine Render Fix; closed until opened, then as it was
left), then a group per page of OptiFine's: the options it adds to Video Settings itself, then Details, World (Beta 1.7.3 to
1.1), Quality, Animations, Performance and Other, as the version's OptiFine has them. Each row is OptiFine's own option: its text and value, its slider or the click that
moves it to its next value (forwards only, as on OptiFine's screens), and OptiFine's own tooltip. They are read and
set through `GameSettings` as OptiFine's screens do and saved by the game (`optionsof.txt`; before OptiFine 1.2.5,
`options.txt`), so a change shows in
both places; Reset to Defaults and Kirmod.cfg leave them alone. The search box finds them too.

No OptiFine name is in Kirmod's code: each page is OptiFine's screen class (`GuiDetailSettingsOF`...), whose options
are the static array of options it lays out, and OptiFine's options are the ones it appends to the game's options
enum, from `FOG_FANCY` on, in every version (`KirCompat.optionsClass()` and the calls next to it, per version). Without
OptiFine running (not installed, or installed in `mods/` on Beta 1.7.3–1.5.2, where the game's classes win), the tab is
grayed out.

## Security Fixes (1.40)

A tab for fixes to security holes in Minecraft itself (`KirModule.CATEGORY_SECURITY`). Its one module, **Log4j Exploit
Fix** (`KirModuleLog4jFix`, key `log4jFix`, `/kirmod log4jfix`), is only in the versions that log through Log4j 2: 1.7.10,
1.8.8 and 1.8.9 (the class and its registration are `//#if MC >= 1.7`; Minecraft took up Log4j in 1.7). Their Log4j,
2.0-beta9, looks up every `${...}` in a logged message, chat lines included (`MessagePatternConverter` runs the
configuration's `StrSubstitutor` over it), and its `jndi` lookup loads and runs code from any server the text names:
Log4Shell, CVE-2021-44228. The fix takes `jndi` out of the lookup table (`Interpolator.lookups`; `strLookupMap` in later
Log4j) of every Log4j context, from `install()` (before any server is joined) and again every 200 frames in case Log4j
is configured again. It is all reflection, so a launcher's own patched Log4j (MultiMC and Prism ship 2.17+) is fine:
there the table has no live JNDI lookup and nothing changes. The tooltip says what the last check found.

It is on by default. Turning it off puts the lookups back, and asks first: `KirModule.getChangeWarning(value)` gives a
question and a line, which the settings screen asks as a yes/no question (`GuiKirmod`, `WARNING_ID`) before changing the
value; a chat command or hotkey changes it and says the warning in chat (`KirModule.setValue`).

## Dynamic Lights (1.40)

Held and dropped light-giving items (any block's own light, plus lava buckets, glowstone dust, blaze rods and powder,
magma cream), burning entities, blazes, magma cubes and lit TNT light the blocks around them (`KirModuleDynamicLights`,
Visuals; Off / Fast / Fancy). Nothing is written into the world, and no game class is patched:

- `KirDynamicLights.update` (render thread, every 500 ms or every tick) finds the sources within 128 blocks and
  publishes them as an unchanging array. A source that moved half a block, changed level or went away has the chunks
  its light reaches marked for a rebuild (`KirCompat.markBlocksForRenderUpdate`) at its old and new place.
- Every chunk Kirmod builds is read through `KirLitChunkCache` (`KirCompat.newChunkCache`, and Multi-Core Chunks'
  `KirChunkCache` extends it). It takes the sources that reach its area when made and raises the block light it
  reports: `getLightBrightnessForSkyBlocks` from 1.0 (in sixteenths of a level, so the light fades smoothly through
  the filtered lightmap), `getBrightness`/`getLightBrightness` in Beta 1.7.3.
- Chunks built on the render thread are built by `KirWorldRenderer`, so while Dynamic Lights is on the chunk renderers
  are swapped as for Beta Lighting (`KirRenderGlobal.wantsWorldRenderers`/`syncWorldRenderers`, shared by both
  modules). OptiFine's own chunk renderer (`WorldRenderer.globalChunkOffsetX`) can't be stood in for, so with it the
  light needs Multi-Core Chunks. `KirWorldRenderer` is one shared file for Beta 1.7.3 to 1.6.4 (1.7.10 keeps its copy).
- From 1.0 entities are lit through the lightmap: Render Crash Guard's `SafeRender` wrappers (now in place while either
  setting needs them; errors are caught only with Render Crash Guard on) and Kirmod's local player renderer raise the
  lightmap coordinates before drawing, and `KirRenderGlobal` draws tile entities itself at vanilla's 64 blocks with the
  light added. Other players and the first-person hand keep vanilla's light. Beta 1.7.3 lights blocks only.
- When the OptiFine in the game has its own `DYNAMIC_LIGHTS` option (`KirOptifine.hasOption`), the module is
  unavailable, so the world is never lit twice. None of the standard builds DOWNLOADS.md links is known to have it.

## The HUD (1.41)

HUD Bars, Heart Color, Hardcore Hearts, XP Bar Color, Mob Health, Spawn Display, Saturation Display, Nametags Through
Walls and Mob Nametags (Interface tab) were Kirmod Extras' until 1.41; their keys in `Kirmod.cfg` are the same, so their
values carry over. An Extras from before the move has the same classes and should be updated with Kirmod.

- `KirHud` takes the place of the game's own `GuiIngame` (never another mod's) once one of them is on, checked every
  frame by `mod_Kirmod.updateModules`. It changes the icon cells vanilla draws and draws the rest over the HUD.
- A module, a plugin's too, can draw on the HUD: `KirModule.drawsHud()` says when, `drawHud(...)` draws (Extras' Sleep
  Instant hint).
- Saturation Display (Off / Bar Above / Overlay / Text) draws over the food cells `KirHud` saw vanilla draw that frame, so
  its bar and overlay follow vanilla's shaking and are gone whenever the hunger bar is (Creative, mounts, HUD Bars). The
  air bubbles move up a row for Bar Above. `On`, the only style's name before, is read as Bar Above.
- Hardcore Hearts, XP Bar Color and Saturation Display are unavailable before 1.0 (stand-ins in `layers/pre-1.0/`), and
  Spawn Display on Alpha, which has no beds (`layers/alpha/`); on Beta 1.6.6 and 1.7.3 Spawn Display is listed but shows
  nothing yet (`KirCompat.bedSpawnLocation` starts at 1.0). On Beta 1.7.3 and before HUD Bars can only hide the armor
  bar: there is no hunger bar yet, and the armor bar is right of the hearts already.

Mob Nametags is not on the HUD: `KirMobNametagRenderer`, called by `KirRenderGlobal` after the entities, has the game's
own `renderLivingLabel` draw the tag in the world, as over players (Alpha has no such method: its `RenderPlayer` code is
repeated there). Mob Health is part of that tag: hearts from the icons texture between the name and the mob's head (the
name moves up for more than one row), on every tag, or without Mob Nametags on the mob looked at
(`KirModuleMobHealth.getTarget`). `KirCompat.mobHealth` reads the health: from 1.3 to 1.5 the client's mobs never lose
any, so it comes from the integrated server's, and before 1.6 on a multiplayer server it isn't known and not shown.
Alpha and Beta have no maximum health; `KirCompat.entityMaxHealth` has what each mob starts with. The names are the game's (`KirCompat.entityDisplayName`); the mobs aren't changed, so nothing is saved.

## Statistics screen and stats backups (1.40)

**The screen** (`GuiKirmodStats`) replaces vanilla's stats screen while **Statistics Screen** (Interface tab) is
Modern, the default: `mod_Kirmod.swapOptionsScreen` swaps an open `GuiStats` for it every frame, keeping the screen
vanilla's would return to (`KirCompat.statsParent`). It is laid out like Kirmod's other screens, with a sidebar:

- **Overview**: cards for time played, distance, blocks mined, items crafted, mobs killed (and deaths) and
  achievements, a pie chart of the distances, and one of the most mined, crafted, used (or, from 1.7, killed);
  clicking its title shows the next. The sidebar has a ring of the achievements earned.
- **General**: every general stat, grouped (time and sessions, movement with bars, combat, other).
- **Blocks**, **Items** and (1.7) **Mobs**: tables with icons, sorted by any column (click its header, again to flip),
  searched from the footer, or shown as a pie chart of the sorted column (Show Chart). Before 1.7 there are no kill
  stats per mob, so there is no Mobs tab.
- **Backups**: the stats backups, with Backup Now, Restore, Delete, Open Folder and the backup settings.

"Classic View" opens vanilla's screen over it (`GuiKirmodStats.classicOpen` keeps it from being swapped). From 1.7 the
server sends the stats when a stats screen asks: the screen asks too (`KirCompat.requestStats`), implements
`IProgressMeter` (1.7 only, `//#if` on the class line) and says it is loading until they come.

**Whose stats** (`KirStats`): before 1.7 the client keeps one set per launcher user (`.minecraft/stats/stats_USER_unsent.dat`,
for every world and server); from 1.7 the integrated server keeps the player's in each world (`saves/WORLD/stats/UUID.json`),
and in multiplayer the server has them, so backups are for singleplayer worlds only. Kirmod's files are in
`.minecraft/kirmod/stats/PROFILE/`: `user-NAME` before 1.7, `world-FOLDER-SEED` from 1.7 (the seed, so a new world
with an old one's folder name doesn't get its stats).

**Sealed files.** Each backup and the journal is text (`s:KEY=VALUE` lines, keys from `KirCompat.statKey`: numbers before
1.7, names from 1.7) ending in an HMAC-SHA256 seal keyed with the profile's folder name. A file that fails its seal is
never used; a backup that fails is deleted, and the Backups tab says how many were. The seal stops editing with a text
editor, not someone who reads this source.

**The journal** is the stats as Kirmod last saw them in game: written every 2 seconds when they changed, when the world
closes (from 1.7) and at exit (a shutdown hook). When the stats are first read (3 seconds after startup before 1.7,
after a world opens from 1.7) they are compared with it, or with the newest backup if the journal is missing or fails
its seal:

- higher than the journal by more than a few seconds of play could add (`KirStats.slack`; none for achievements):
  changed outside the game, **reset** to the journal;
- lower: lost (Minecraft loses stats in crashes), **restored** from the journal;
- higher by less than that: play after the journal's last write (a crash), kept.

The stats screen shows a notice saying which happened. Stats earned while playing without Kirmod count as changed
outside the game. Stats of another Minecraft version sharing `.minecraft` (keys this version doesn't have) are kept in
the journal and backups as they were.

**Setting the stats** (restore, reset): before 1.7 `KirCompat.setClientStats` rewrites `StatFileWriter`'s two maps (the
total, and the part not yet sent to Mojang's old stats server, which is what the game saves) by reflection and saves at
once. From 1.7 `KirCompat.setServerStats` writes the server's `StatisticsFile` map directly (so restored achievements
aren't announced in chat), saves it, updates the client's copy and sends the stats packet; it runs on the server thread
(a world tick, `KirModuleStatsBackups.onServerWorldTick`), or from the client while the game is paused (the stats screen pauses it) or after 2 seconds if that hook doesn't run.

**Settings** (Backups tab): **Stats Backup** (Off, 5 min to 2 hours of time played in a world, default 15 min; backs up
only if the stats changed; switching the module off in Kirmod.cfg turns the journal and the check off too) with a panel
(Backup Now, Statistics...), and **Keep Stats Backups** (5 to 50 or All automatic ones, default 10; Backup Now ones are
kept, "Pre-restore" ones up to 5). Restoring backs up the current stats first.

## Inventory Tweaks and Click Tweaks (1.39)

Both are built into Kirmod's settings since 1.39, as two groups of the **Convenience** tab (two tabs of their own
before):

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
