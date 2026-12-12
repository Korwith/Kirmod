# Porting Kirmod to b1.7.3, 1.0, 1.1 and 1.2.5

A plan of the changes needed to build and run Kirmod (with its bundled OptiFine and OptiFine tab) on Minecraft
Beta 1.7.3, 1.0, 1.1 and 1.2.5, alongside the current 1.3.2–1.7.10 builds. It was written from the repository at
commit `347a805`, the MCP packs and client jars already on disk, MCPCommit (`~/Documents/GitHub/MCPCommit`),
Risugami's ModLoader builds on archive.org and Korwith/OptiArchive at the commit Kirmod already pins
(`58e5b782…`). Statements marked **verify** were not checked against decompiled source yet.

**Status (2026-12-10): implemented.** All four versions lay out with strict names, compile, build through MCPCommit
(recompile and reobfuscation) with their OptiFine bundled, and were run obfuscated with ModLoader and OptiFine in the game
jar: startup, the frame hook, Kirmod's settings and Music screens, the OptiFine tab's pages, a new world (player
controller and world hook swapped in), a backup, and CommandLib. Where the work differs from the plan below:

- **Multi-Core Chunks is unavailable before 1.3** (option 3 of §6.3). Its builder, tessellator and chunk copy are
  stand-ins in `layers/pre-integrated-server` (`KirChunkBuilder`, `KirTessellator`; `KirChunkCache` is left out:
  it is wrapped in `//#if MC >= 1.3`).
- **End Overworld Sky and End Weather are unavailable before 1.3** for now (§11's open question): the sky-only
  rework is a follow-up.
- **Festive Chests is unavailable on b1.7.3** (it follows Chest Models, which is redundant there).
- A second layer, `layers/pre-1.2`, holds what b1.7.3, 1.0 and 1.1 share (`KirFont`, `KirBaseMod`,
  `KirWorldRenderer`). `KirCommandChat` and `KirRenderGlobalBase` started there and are now single `src/` files
  with `//#if MC < 1.2` lines (see development.md, One source for every version).
- `versions/<mc>/renames.txt` (§4.4's option) renames `Vec3` to `Vec3D` and `GuiTextField` to Kirmod's own
  `KirTextField` (the 1.3 API) in every laid-out source.
- Modules for what a version lacks use `KirModule.unavailableBecause(reason)` (`KirCompat.HAS_END`,
  `HAS_TITLE_PANORAMA`, `HAS_ITEM_NBT`, `SHARED_VEC3_POOL`).
- MCPCommit needed one fix: MCP 4.x logs its reobfuscated class names as `CL: <deobf> <obf>`, which
  `studio/mods.py` didn't read, so b1.7.3's packaging found no classes.

Contents:

1. [The short version](#1-the-short-version)
2. [Inputs: jars, MCP packs, ModLoader, OptiFine](#2-inputs)
3. [Toolchain: MCPCommit with the older MCP packs](#3-toolchain-mcpcommit-with-the-older-mcp-packs)
4. [Repository and CI changes](#4-repository-and-ci-changes)
5. [ModLoader API differences](#5-modloader-api-differences)
6. [Engine differences that affect shared code](#6-engine-differences-that-affect-shared-code)
7. [Feature by feature: keep, adapt, redundant or unavailable](#7-feature-by-feature)
8. [OptiFine on these versions](#8-optifine-on-these-versions)
9. [Notes for each version](#9-notes-for-each-version)
10. [Order of work and how to verify](#10-order-of-work-and-how-to-verify)
11. [Risks and open questions](#11-risks-and-open-questions)

---

## 1. The short version

- **All four versions came before the integrated server (1.3).** Singleplayer runs on the client thread in one
  world, the way Kirmod's *Integrated Server Off* setting imitates. Everything Kirmod built around the integrated
  server either becomes simpler (Backups, `/rename`, Sneak Place, Tile Suppressor) or has nothing to do (Integrated
  Server Off, OptiFine Render Fix, `KirPlayerManager`, the `KirLocal*` classes).
- **The profiler hooks don't carry over.** Kirmod hooks frames and world ticks by putting its own `Profiler`
  subclass in `mc.mcProfiler` and each world's profiler (`KirFrameHook`, `KirWorldHook`). Beta 1.7.3 has no
  `Profiler`. In 1.0–1.2.5 it is a class of **static** methods (checked with `javap`: `Profiler.startSection`,
  `endSection` are `public static`), so there is no instance to replace. Pre-1.3 builds need another hook (§6.2).
- **ModLoader exists for every target, but its API changes.** 1.2.5's matches 1.3.2's. 1.0 and 1.1 capitalize
  every hook (`OnTickInGame`, `KeyboardEvent`, `RegisterKey`…). b1.7.3 also has no `load()`, uses `Version()`
  instead of `getVersion()`, and its tick hooks get no partial ticks. MCP sources have no `@Override`, so a
  lowercase `onTickInGame` in `mod_Kirmod` would quietly never run. A `KirBaseMod` adapter per version fixes it (§5).
- **OptiFine is available for all four** in OptiArchive, but the file names don't fit `ci/optifine.py`'s pattern.
  Its options enum still starts at `FOG_FANCY` in every version (checked), so `KirOptifine` mostly works, but
  b1.7.3–1.1 have a *World* page (`GuiWorldSettingsOF`) that the tab doesn't list. Before 1.2.5, OptiFine keeps
  its options in `options.txt` instead of `optionsof.txt` (§8).
- **MCPCommit can already build all four.** The packs are `mcp43`, `mcp50`, `mcp56` and `mcp62`, which use JAD
  through wine (MCPCommit's action installs wine for them). JAD output differs from Fernflower's, so Kirmod's
  patches have to be made again for these versions. mcp43, mcp50 and mcp56 have no `client.srg`, so
  `ci/extract_mappings.py` needs a CSV-only path (§3).
- **Several features act on things these versions don't have:** emeralds (Rubies), ender chests, the End (End
  Overworld Sky, End Weather, End Stone texture, End soundtrack), brewing and enchanting, creative mode in b1.7.3,
  item NBT in b1.7.3 (`/rename`), the title panorama in b1.7.3, the lightmap in b1.7.3 (Beta Lighting is how
  b1.7.3 already looks), and chest models in b1.7.3 (chests are plain blocks, as in Kirmod's Legacy mode). §7 has
  the full list.

Suggested order: **1.2.5 first** (closest to 1.3.2: lowercase ModLoader, a `client.srg`, Anvil chunks), then
**1.1**, then **1.0**, then **b1.7.3** (largest gap: no Profiler, lightmap, End, NBT, creative mode or Anvil).

---

## 2. Inputs

### Client jars (in `~/Downloads`; each MD5 matches the one its MCP pack expects)

| Version | File | SHA-1 | MD5 (= pack's `MD5Client`) |
|---|---|---|---|
| b1.7.3 | `b1.7.3.jar` | `43db9b498cb67058d2e12d394e6507722e71bb45` | `eae3353fdaa7e10a59b4cb5b45bfa10d` |
| 1.0 | `1.0.0.jar` | `b679fea27f2284836202e9365e13a82552092e5d` | `3820d222b95d0b8c520d9596a756a6e6` |
| 1.1 | `1.1.jar` | `f690d4136b0026d452163538495b9b0e8513d718` | `e92302d2acdba7c97e0d8df1e10d2006` |
| 1.2.5 | `1.2.5.jar` | `4a2fac7504182a97dcbcd7560c6392d7c8139928` | `8e8778078a175a33603a585257f28563` |

All four are signed (`META-INF/MOJANG_C.*`, `CODESIGN.*` in 1.2.5): delete `META-INF` when installing into the jar,
as today.

### MCP packs (in `~/Downloads/minecraftcoderpack/minecraftcoderpack/`)

| Version | Pack | MCPCommit folder / generation | Mappings | Decompiler |
|---|---|---|---|---|
| b1.7.3 | `b1.7.3/mcp43.zip` | `b1.7.3` / `mcp3` | `classes.csv`, `fields.csv`, `methods.csv` (with `notch` and `sig` columns); no `client.srg` | JAD (+ optional FF patches, `README-FF.txt`) |
| 1.0 | `1.0.0/mcp50.zip` | `1.0.0` (shown as `1.0`) / `mcp5` | as mcp43 | JAD |
| 1.1 | `1.1.0/mcp56.zip` | `1.1.0` (shown as `1.1`) / `mcp5` | as mcp43 | JAD (+ AStyle) |
| 1.2.5 | `1.2.5/mcp62.zip` | `1.2.5` / `mcp6` | `client.srg` + 4-column `fields.csv`/`methods.csv`, `params.csv` | JAD (+ AStyle), MCInjector |

### ModLoader (Risugami's, archive.org item `risugamis-mod-loader-all-versions`)

| Version | File | SHA-256 |
|---|---|---|
| b1.7.3 | `ModLoader-b1.7.3.00+build.1.jar` | `1ed9e6df2b06158758097656ea90c740e631de3d1d7f019881e3bffdbbae83f1` |
| 1.0 | `ModLoader-r1.0.0.00+build.1.jar` | `4ae25c442c0ae724507084d1f7592269af904ecfeff6b7219dc771d1d659e15f` |
| 1.1 | `ModLoader-r1.1.0.00+build.1.jar` | `8f0710dcdd6e7c2dd5d2797eb083fa88bf6e99a9356293826e3feb50b2d09e7b` |
| 1.2.5 | `ModLoader-r1.2.5.00+build.1.jar` | `9014c0fc67afd724913c5755196f407ca05c590907abf6a6f3acab48e585d59d` |

Use them like 1.3.2 does, as a `jar_mods` entry `{"url": "https://archive.org/download/risugamis-mod-loader-all-versions/<file>", "sha256": …}`
(URL-encode the `+`). Each one replaces 9–13 vanilla classes, ships `EntityRendererProxy`, and replaces
`RenderBlocks`, which OptiFine also replaces (see §8).

### OptiFine (Korwith/OptiArchive, commit `58e5b78294e59ea9286abcd79d8cd22c11dd980f`)

| Version | Newest standard HD build | SHA-256 | Pages |
|---|---|---|---|
| b1.7.3 | `b1.7.3/beta_OptiFine_1.7.3_HD_G.zip` | `47df260a369eb2f79750ec24e4cfd9da93b9aac076f97a1332302974f19e6024` | Details, World, Animations, Other |
| 1.0 | `1.0.0/OptiFine_1.0.0_HD_D3.zip` | `f400b4e5fe09ec4de660afb17d6b49de41e691074b49396e4c23ffc383e91844` | Details, World, Animations, Other |
| 1.1 | `1.1/OptiFine_1.1_HD_D6.zip` | `891830e3da4b10a2724bdbcde07e4f4e68d70750bd2618294a6f7da0b35173c2` | Details, World, Quality, Performance, Animations, Other |
| 1.2.5 | `1.2.5/OptiFine_1.2.5_HD_C6.zip` | `7d67b32c758156f6dabe0693dec9b35c1092126e391b7961c6375a4846a4f354` | Details, Quality, Performance, Animations, Other (same as 1.3.2) |

Editions to **exclude**, following the existing "never Ultra" rule: `HD_MT_*` (the multi-threaded builds of this
era, which would clash with Multi-Core Chunks just as Ultra does), `HD_U_*` (1.2.5's only C7 is `HD_U_C7`),
`HD_S_*` (Smooth), `HD_AA_*` (anti-aliasing builds), `L`/`L_*` (Light), `*_MTL`, and the b1.7.3 `OptiFog_Optimine`
and `Optimine` predecessors.

---

## 3. Toolchain: MCPCommit with the older MCP packs

MCPCommit already lists every pack in `PACK_INDEX` (`backend/build_mod.py`), classifies them (`studio/knowledge.py`:
mcp43 → `mcp3`, mcp50/56 → `mcp5`, mcp62 → `mcp6`) and runs JAD through wine for those generations
(`JAD_GENERATIONS`; `action.yml` installs wine when `prepare` says `wine=true`). Nothing in MCPCommit has to change
for a first build. Things to know:

1. **`omnimcp.json`'s `minecraft`:** use MCPCommit's names: `b1.7.3`, `1.0` (or `1.0.0`), `1.1` (or `1.1.0`), `1.2.5`.
   `catalog.DISPLAY_VERSION` maps `1.0.0`↔`1.0` and `1.1.0`↔`1.1`. Kirmod's folders should be `versions/b1.7.3`,
   `versions/1.0`, `versions/1.1` and `versions/1.2.5`.
2. **Offline metadata:** builds on this machine need `cache/meta/versions/<mc>.json` (see the local MCP resources
   memory). Copy 1.3.2's json for each version and change the ids, or let MCPCommit fetch Mojang's manifest, which
   still lists b1.7.3, 1.0, 1.1 and 1.2.5. Build with `MCPWB_DATA=<scratch>` so the user's own workspace isn't touched.
3. **JAD output differs from Fernflower's.** Local variables are `i`, `j`, `flag`… instead of `var1`/`par1`, loops and
   switches are shaped differently, and the MCP 4.x/5.x packs have no `params.csv`. So:
   - `patches/client/tessellator-constructor.patch` has to be made again for each version from its decompiled
     `Tessellator.java`. It is still needed: `Tessellator`'s constructor is private and `instance` is
     `public static final` in all four (checked with `javap`).
   - Copies of vanilla code inside Kirmod (`KirRenderBlocks`' smooth lighting, `KirWorldRenderer`,
     `KirChunkCache`, `KirRenderGlobal`'s tile entity loop…) must be compared against JAD's decompile of *that*
     version, not 1.3.2's Fernflower output.
   - To get more readable sources while porting, mcp43–mcp62 can also decompile with Fernflower
     (`README-FF.txt`, `*_ff.patch`) if `fernflower.jar` is placed in `runtime/bin`. That's only a reading aid
     (MCPCommit's CI path is JAD); the build must still compile against what CI decompiles.
4. **Unnamed and differently named members.** These packs leave many members unnamed (`func_27174_a` is b1.7.3's
   `windowClick`) and name others differently from MCP 7.2. Searge numbers also differ by version
   (`func_1148_a`…). Shared code must reach such members through `KirCompat`, or through `KirUtil.findField/findMethod`
   with a name the version's mapping has. Run `ci/layout.py <mc> --lenient-names` first to get the list of reflected
   names each version lacks.
5. **`ci/extract_mappings.py` needs a CSV-only path** for mcp43/mcp50/mcp56:
   - classes: `classes.csv` (`name`, `notch`, `supername`, `package`, `side`); keep `side == "0"` (client).
     `Minecraft`/`MinecraftApplet` are in `net/minecraft/client`, everything else in `net/minecraft/src`.
   - fields/methods: `fields.csv`/`methods.csv` give `searge`, `name`, `notch`, `sig` (MCP names), `notchsig`,
     `classname`, `classnotch`, `package`, `side` on one row. Write the same `F`/`M`/`C` lines as today (MCP
     name and searge name both, descriptor in MCP class names).
   - mcp62 has `client.srg` (with CRLF line endings: strip `\r`) and 4-column CSVs with a `side` column: the
     current code should work, after the `\r` fix.
6. **Java.** Keep `"java": 8`. MCP 4–6's `recompile` targets old source levels; check what MCPCommit passes for
   these generations. These versions run on Java 8 under MultiMC/Prism with LWJGL 2.9.x.
7. **Building and testing a version locally** (same as today):
   ```bash
   python3 ci/layout.py 1.2.5 && MCPWB_DATA=/tmp/kirmod-mcp python3 ../MCPCommit/backend/build_mod.py all --config build/1.2.5/omnimcp.json --out dist
   ```

---

## 4. Repository and CI changes

### 4.1 New version folders

For each of `versions/b1.7.3`, `versions/1.0`, `versions/1.1` and `versions/1.2.5`:

| File | Contents |
|---|---|
| `omnimcp.json` | `minecraft`, `mcp` (`mcp43`/`mcp50`/`mcp56`/`mcp62`), `jar_mods` with the ModLoader URL+sha256 from §2, `exclude: ["net/minecraft/src/Tessellator"]`, and the same `filename`/`java`/`sources_zip` as 1.3.2. |
| `optifine.json` | file, commit and sha256 from §2. |
| `layers.txt` | `layers/atlas-textures` plus the new `layers/pre-integrated-server` (§4.2). |
| `mappings.tsv.gz` | from the extended `ci/extract_mappings.py`. |
| `patches/client/tessellator-constructor.patch` | made again against JAD's decompile. |
| `remove.txt` | shared classes that make no sense on the version (§4.3). |
| `invtweaks-tree.txt` | see §7 (Inventory Tweaks): these versions need *fewer* items than the default tree, not more. |
| `src/net/minecraft/src/` | `KirCompat`, `KirBaseMod`, `ModLoaderCompat`-style helpers, the `Kir*Base` classes, `KirSound`, `KirTexturePacks`, `GuiKirmodTexturePacks`, and per-version copies listed in §6–§7. |

### 4.2 A new shared layer: `layers/pre-integrated-server/`

Code that all four versions share and 1.3.2+ don't need:

- `KirLocalGame` stub (as 1.7.10 has one) that reports Integrated Server Off as having nothing to do, with a text
  of its own: *"Minecraft X has no integrated server: singleplayer already runs on the client."*
- The pre-1.3 frame hook and world tick hook (§6.2).
- `KirInteraction` without its server half: on these versions the client's player controller acts on the real
  world, so Sneak Place, Painting Picker, Item Magnet and `runOnServer` just run on the client thread.
- The pre-1.3 `KirBackups` (§7, Backups).
- A `GuiChat` input accessor and chat printing through `GuiIngame.chatMessageList` (§6.6).

b1.7.3 is the odd one out in several places (no Profiler, lightmap, End, NBT, creative mode); keep its differences
in `versions/b1.7.3/src` instead of adding a second layer.

### 4.3 What the layout leaves out (`remove.txt`)

Every pre-1.3 build: `KirLocalController`, `KirLocalCommands`, `KirLocalEnderPearl`, the version folders'
`KirLocalServer`, `KirLocalWorld*`, `KirLocalNetHandler`, `KirLocalPlayer`, `KirLocalEntityTracker`,
`KirPlayerManager`, `KirItemInWorldManagerBase`, `KirPlayerFileDataBase` (simply don't create them in the new
version folders). `KirModuleIntegratedServer` and `KirModuleOptifineRenderFix` stay so their settings keep their
place in `Kirmod.cfg`, but report `isAvailable() == false` (§7). b1.7.3 also leaves out `KirModuleEndSky`'s
`SkyChunk`/`Provider` code, through a b1.7.3 copy of `KirModuleEndSky` that is only an unavailable switch.

### 4.4 `ci/layout.py`

- `versions()` sorts with `sorted()` on strings, which is fine; anything that parses versions as numbers must
  accept `b1.7.3`. Add a shared `version_key()` (`b` → before every release) and use it everywhere.
- `fix_imports` works as it is: in all four MCPs only `Minecraft`/`MinecraftApplet` are outside `net.minecraft.src`,
  as in 1.3.2.
- Optional: a per-version **type rename table** (`versions/<mc>/renames.txt`, e.g. `Vec3 Vec3D`), applied to the
  laid-out sources, would let shared files that name `Vec3` compile on versions where the class is `Vec3D`. The
  alternative is to keep `Vec3` out of shared code behind `KirCompat`. Only `KirModuleEndSky`, `KirCamera`,
  `KirChunkBuilder`, `KirLocalController` and `KirInteraction` name `Vec3`, so routing it through `KirCompat` is
  probably simpler.
- `KirEdition.MC_VERSION` is shown to players ("Minecraft 1.3.2 lighting…", "Minecraft b1.7.3"). Add a display
  form (`Beta 1.7.3`) next to the raw id.

### 4.5 `ci/optifine.py`

- `STANDARD` only matches `OptiFine_<mc>_HD_<letter><digits>`. It needs to also accept
  - a `beta_` prefix and an `mc` without the `b` (`beta_OptiFine_1.7.3_HD_G.zip` → Minecraft `b1.7.3`),
  - a letter without digits (`HD_G`, `HD_D`, `HD_C`), ranked below the same letter with digits
    (`D` < `D2` < `D3`),

  while still rejecting `_MT_`, `_S_`, `_AA_`, `_U_`, `_L`, `_MTL` and the OptiFog/Optimine files.
- `ARCHIVE_FOLDER`: add `{'1.0': '1.0.0'}` (OptiArchive's folder). `b1.7.3`, `1.1` and `1.2.5` match as they are.
- `versions()` sorts with `int(x)` for each part, which raises on `b1.7.3`: use the shared version key.

### 4.6 CI (`.github/workflows/deploy.yml`) and the README

- The build matrix comes from `ci/layout.py --list`, so the new folders join it on their own. Each new job will
  install wine (JAD), which takes longer. Check that MCPCommit's cache key includes the pack.
- README: add the four versions to the title line, *Installing* (Risugami's ModLoader for each; the jar-install path
  for OptiFine), *The Minecraft versions* (one paragraph each, as for 1.4.7–1.7.10, listing what's unavailable) and
  the OptiFine table.

---

## 5. ModLoader API differences

Checked with `javap` on each ModLoader jar:

| | b1.7.3 | 1.0 / 1.1 | 1.2.5 (= 1.3.2) |
|---|---|---|---|
| Version | `abstract String Version()` | `abstract String getVersion()` | `getVersion()` |
| Init | **no `load()`**: mods set up in their constructor | `abstract void load()` | `load()` |
| After all mods | `ModsLoaded()` | `ModsLoaded()` | `modsLoaded()` |
| Game tick | `boolean OnTickInGame(Minecraft)` (**no partial ticks**) | `OnTickInGame(float, Minecraft)` | `onTickInGame(float, Minecraft)` |
| GUI tick | `OnTickInGUI(Minecraft, GuiScreen)` | `OnTickInGUI(float, Minecraft, GuiScreen)` | `onTickInGUI(float, Minecraft, GuiScreen)` |
| Keys | `KeyboardEvent(KeyBinding)` / `ModLoader.RegisterKey` | same | `keyboardEvent` / `registerKey` |
| Renderers | `AddRenderer(Map)` | same | `addRenderer` |
| Animations | `RegisterAnimation(Minecraft)` | same | `registerAnimation` |
| Hooks | `ModLoader.SetInGameHook`, `SetInGUIHook` | same | `setInGameHook`, `setInGUIHook` |
| Unchanged | `addAnimation`, `getUniqueSpriteIndex`, `loadImage`, `addOverride`, `getMinecraftInstance`, `getLogger`, `isModLoaded` | | |

`mod_Kirmod` and `mod_CommandLib` use `getVersion`, `load`, `registerAnimation`, `keyboardEvent`, `addRenderer`,
`onTickInGame` and `onTickInGUI`, and call `ModLoader.registerKey`, `setInGameHook` and `setInGUIHook`.

**Change:** `mod_Kirmod` and `mod_CommandLib` (in `src/`) extend **`KirBaseMod`** instead of `BaseMod`, and the
static calls go through `ModLoaderCompat` (or `KirCompat`):

- 1.2.5–1.5.2 (Risugami's): `abstract class KirBaseMod extends BaseMod {}`, empty.
- 1.6.4/1.7.10 (kirloader): the same, over kirloader's `BaseMod`.
- 1.0/1.1: `KirBaseMod` overrides the capitalized hooks and forwards them to the lowercase methods Kirmod
  implements (`OnTickInGame(float, Minecraft)` → `onTickInGame`, `KeyboardEvent` → `keyboardEvent`,
  `AddRenderer`, `RegisterAnimation`, `ModsLoaded`). It declares the lowercase ones as overridable no-ops.
- b1.7.3: as 1.0/1.1, plus `Version()` → `getVersion()`, the constructor calls `load()`, and the tick hooks pass
  `mc.timer.renderPartialTicks` (read by reflection: `Minecraft.timer` is private) as the partial ticks.
  **Verify** that everything `load()` needs exists when ModLoader b1.7.3 constructs mods (its `init()` runs from
  the first `OnTick`, so it should).

Also **verify** with each version's ModLoader:

- whether it loads zips from `.minecraft/mods/`, which the install instructions rely on;
- how many terrain.png sprites `getUniqueSpriteIndex("/terrain.png")` can hand out. 1.4.7's ModLoader had only 19,
  which is why Legacy Storage Blocks is unavailable there. Read the `usedTerrainSprites` table from each decompiled
  `ModLoader`. `KirTerrainSprites` already lets a module stand aside when it can't get all its sprites.

Kirmod's plugins (Kirmod Extras, Storage Spaces, SEUS…) extend `BaseMod` themselves and need their own pre-1.3
builds. That is outside this port, but `KirBaseMod` should be public so they can use it too.

---

## 6. Engine differences that affect shared code

Vanilla classes Kirmod uses (from `src/`, `layers/atlas-textures` and `versions/1.3.2`) that the target versions
don't have, from the MCP class lists (client side):

- **Missing in b1.7.3:** `BlockEnderChest`, `CommandException`, `ContainerBrewingStand`, `ContainerCreative`,
  `ContainerEnchantment`, `DamageSource`, `Direction`, `EntityEnderPearl`, `EntityPlayerMP`, `EntityThrowable`,
  `EntityTracker`, `EnumGameType`, `EnumOS`, `ExtendedBlockStorage`, `GuiBrewingStand`, `GuiContainerCreative`,
  `GuiEnchantment`, `GuiMerchant`, `GuiNewChat`, `GuiWinGame`, `ICommandSender`, `IPlayerFileData`,
  `IntegratedPlayerList`, `IntegratedServer`, `IntegratedServerListenThread`, `ItemInWorldManager`, `LongHashMap`,
  `MemoryConnection`, `MinecraftServer`, `NetServerHandler`, `NumberInvalidException`, `OpenGlHelper`,
  `Packet203AutoComplete`, `Packet205ClientCommand`, `PlayerInstance`, `PlayerManager`, `PlayerNotFoundException`,
  `Profiler`, `ServerConfigurationManager`, `SlotCreativeInventory`, `TexturePackImplementation`,
  `ThreadServerApplication`, `ThreadedFileIOBase`, `TileEntityChestRenderer`, `TileEntityEndPortal`,
  `TileEntityEnderChest`, `TileEntityEnderChestRenderer`, `Vec3`, `Vec3Pool`, `WorldManager`, `WorldProviderEnd`,
  `WorldServer`, `WorldServerMulti`, `WorldSettings`, `WorldType`, `WrongUsageException`.
- **Missing in 1.0 and 1.1:** the 1.3 server/command/chat classes above, plus `BlockEnderChest`, `EnumGameType`,
  `EnumOS`, `ExtendedBlockStorage`, `GuiMerchant`, `GuiNewChat`, `SlotCreativeInventory`,
  `TexturePackImplementation`, `TileEntityEnderChest(Renderer)`, `Vec3`, `Vec3Pool`, `WorldType`.
- **Missing in 1.2.5:** the same as 1.0/1.1, but 1.2.5 has `ExtendedBlockStorage` (Anvil) and `WorldType`.

### 6.1 No integrated server

Kirmod classes in `src/` that use the server classes: `KirBackups`, `KirModuleBackups`, `GuiKirmodBackups`,
`KirWorldHook`, `KirInteraction`, `KirLocalGame`, `KirModuleIntegratedServer`, `KirModuleOptifineRenderFix`,
`KirRename`, `KirLocalCommands`, `KirLocalController`, `KirLocalEnderPearl`, `KirModuleEndSky` (`WorldServer`).
Each needs a pre-1.3 copy, or its server parts moved behind `KirCompat`, so `src/` compiles without them. Before 1.3:

- `mc.theWorld` in singleplayer *is* the saved world (`World` in b1.7.3–1.2.5; `WorldClient` only in multiplayer).
  Anything that edits "only the client's copy" now edits the real world. This matters for End Overworld Sky (§7).
- The player controller is `PlayerControllerSP` (survival) or `PlayerControllerCreative` (1.0+), and acts on the
  world directly. Kirmod's `KirPlayerController` swap has to subclass whichever is in use; it can no longer be
  assumed to be `PlayerControllerMP`. `KirPlayerControllerBase` needs a version copy, and `KirCompat.windowClick`
  keeps 1.3.2's signature (`int, int, int, boolean, EntityPlayer` in 1.0–1.2.5; b1.7.3's is the unnamed
  `func_27174_a`, **verify** its signature).
- Game mode: there is no `EnumGameType`. b1.7.3 has no creative mode at all; 1.0–1.2.5 tell by
  `playerController.isInCreativeMode()` or `WorldInfo.gameType` (an int).

### 6.2 Frame and world tick hooks (the Profiler)

- **Frame hook (`KirFrameHook`).** 1.3.2 runs `mod_Kirmod.beforeFrame` from the `"display"` profiler section.
  Before 1.3, replace **`mc.entityRenderer`** with a subclass whose `updateCameraAndRender(float)` calls
  `beforeFrame` and then `super`. Risugami's ModLoader already puts its own `EntityRendererProxy` there (it is in
  every target's ModLoader jar), so subclass **`EntityRendererProxy`** and copy the instance's fields over, as
  `KirRenderGlobal` does, so ModLoader's tick still runs. OptiFine replaces `EntityRenderer` itself, which the
  proxy (and so Kirmod's subclass) extends, so this works with OptiFine. Keep the current fallback, doing the frame
  work from ModLoader's tick hooks one frame late, in case the swap fails.
- **World tick hook (`KirWorldHook`).** 1.3.2 moves frozen tile entities out of `loadedTileEntityList` between the
  `"tileEntities"` and `"pendingTileEntities"` sections. Before 1.3, replace the world's `loadedTileEntityList`
  with a `KirTileEntityList extends ArrayList` whose `iterator()` (called once per `World.updateEntities`) skips
  frozen tile entities (Tile Suppressor) and signs (Sign Ticking). **Verify** in each version's decompiled
  `World.updateEntities` that the loop uses `iterator()` and removes through `Iterator.remove()`, and that the field
  isn't final. Item Magnet/Sneak Place/minecart work at the `"regular"` section moves to `onTickInGame`, which
  runs once per tick on the same thread as the world before 1.3.
- 1.0–1.2.5's static `Profiler` is still there for the F3 pie chart. `KirProfilerBase.lastSectionName` can read
  its static state, or return null.

### 6.3 Chunk data and Multi-Core Chunks

- **Chunk storage.** b1.7.3, 1.0 and 1.1 store a chunk as `byte[] blocks` (32768, Y up to 128) with `NibbleArray`
  `data`, `skylightMap` and `blocklightMap`. 1.2.5 has Anvil's `ExtendedBlockStorage` (256 high) as 1.3.2 does.
  `KirChunkCache` (`src/`) copies `ExtendedBlockStorage` arrays for the chunk workers: it needs a copy for b1.7.3,
  1.0 and 1.1 that clones the four flat arrays. **Verify** the `NibbleArray` constructor per version (it took
  `(int, int)` before 1.2).
- **`Vec3` and its pool.** Before 1.3 the class is `Vec3D`, with one **static** pool (`Vec3D.createVector`) that the
  main thread resets each tick (`Vec3D.initialize()`). 1.3.2 has a pool per thread, which is why Multi-Core Chunks
  can just clear the worker's pool. `AxisAlignedBB`'s pool works the same way. Chunk building reaches `Vec3D`
  through fluid rendering (`BlockFluid.getFlowVector`, **verify** others). A static pool shared between threads
  can't be made safe from outside, so pick one:
  1. workers build fluid blocks (render type 4) under a lock that the main thread also takes around
     `Vec3D.initialize()`, or
  2. fluids are left to the render thread: a worker marks the chunk and the main thread draws its fluid pass, or
  3. Multi-Core Chunks is unavailable before 1.3.

  Option 1 is the smallest change. Measure how often workers block on it.
- **Tessellator.** As in 1.3.2: `instance` is `static final`, so with a vanilla jar `KirTessellator` must go in at
  startup by reflection (`KirModuleMultiCoreChunks.install()`). OptiFine 1.2.5 has Connected Textures with
  sub-tessellators, like 1.3.2; b1.7.3–1.1 OptiFine has no CTM, so `getSubTessellator` doesn't exist there (only
  override it by name where it does).
- **World height 128** before 1.2: check anything that loops to 256 or assumes 16 sections (`KirChunkBuilder`,
  `KirModuleEndSky`'s sky light, `KirCamera`'s isometric framing, `KirBackups` restore).

### 6.4 Lighting and the lightmap

- 1.0–1.2.5 have `OpenGlHelper` and the 16×16 lightmap, as in 1.3.2 (the lightmap arrived in Beta 1.8).
- b1.7.3 has **no lightmap**: brightness is worked out per vertex from `World.getLightBrightness`.
  `KirCompat.uploadLightmap` becomes a no-op. `KirChunkBuilder`, `KirInventoryDrag` and `KirRenderGlobal` use
  `OpenGlHelper` (texture units for the lightmap) and need b1.7.3 copies that skip it, or a `KirCompat`
  `hasLightmap()`. Tessellator brightness (`setBrightness`) doesn't exist in b1.7.3 either: check `KirTessellator`'s
  recording mode, which copies the brightness buffer.

### 6.5 Textures and texture packs

- All four use the terrain.png/items.png atlases with `TextureFX` animations, like 1.3.2 and 1.4.7, so
  `layers/atlas-textures` applies. Tile positions are mostly 1.3.2's, but each version's terrain.png lacks the
  later blocks: build a list per version of the tiles `KirTerrainOverlay` and the Legacy tiles use and **verify**
  each against the version's own terrain.png (sticky piston side tile 106/108, chest tiles, storage blocks…).
- Texture packs: there is no `TexturePackImplementation` before 1.3. The classes are `TexturePackBase`,
  `TexturePackDefault` and `TexturePackCustom`, plus `TexturePackFolder` in 1.2.5, selected through
  `TexturePackList` and the `skin` option. `versions/1.3.2/src/.../KirTexturePacks.java` (889 lines) and
  `GuiKirmodTexturePacks.java` (840) need a pre-1.3 copy. `KirLegacyPack` isn't needed: the bundled 1.3/1.4 packs
  are already in these versions' layout, and tiles of blocks the version lacks are simply never drawn.
- HD packs need OptiFine (or MCPatcher), as on 1.3.2. Since OptiFine is bundled, the README can say so.
- `KirCompat.bindTexture` paths (`/gui/gui.png`, `/terrain.png`) are the same.

### 6.6 Chat and commands (CommandLib)

- There is no `GuiNewChat`: chat lines are `GuiIngame.chatMessageList` (`ChatLine`) and `addChatMessage`.
  `GuiKirmod` uses `GuiNewChat`, so route that through `KirCompat.printChat` and friends.
- `GuiChat` keeps its text in a `String message` field (b1.7.3–1.2.5, **verify** 1.2.5), not a `GuiTextField`.
  `KirCompat.chatInput(GuiChat)` returns a `GuiTextField` today. Change it to return a small `KirChatInput` (get,
  set, cursor) that each version implements. CommandLib's `GuiCommandLibChat extends GuiChat` must be redone per
  version for the older `keyTyped`/`drawScreen`.
- There are no `ICommandSender`, `CommandException`, `WrongUsageException`, `NumberInvalidException` or
  `PlayerNotFoundException`. CommandLib's own `ClientCommandException` should be its only exception type in
  shared code. The vanilla-style commands in `KirLocalCommands` disappear with the integrated server.
- There is no server tab completion (`Packet203AutoComplete`): complete only CommandLib's own commands, on the
  client.
- In multiplayer, unknown `/` commands still go to the server through `Packet3Chat` (`mc.thePlayer.sendChatMessage`).
  In singleplayer before 1.3 vanilla has no commands, so anything CommandLib doesn't know just prints its usage.

### 6.7 Smaller compatibility items

| Kirmod uses | Before 1.3 | Change |
|---|---|---|
| `EnumOS` (`KirCompat.isMac`/`isWindows`) | `EnumOS2`/`Minecraft.getOs()` (**verify** name) | per-version `KirCompat`, or `System.getProperty("os.name")` |
| `Direction` (Chest Models, Isometric, mod_Kirmod), b1.7.3 only | missing | a tiny `KirDirection` copy in `src/`, used everywhere |
| `LongHashMap` (End sky chunk map), b1.7.3 only | missing | n/a: End Sky is unavailable on b1.7.3 |
| `ThreadedFileIOBase` (Backups), b1.7.3 only | missing: saving is synchronous | nothing to wait for on b1.7.3 |
| `Session` (Capes' account fetch) | `Session(username, sessionId)` from launcher arguments | **verify** what MultiMC/Prism pass to legacy versions. Account capes may need the access token from elsewhere or be unavailable. Gallery/folder/file capes work. |
| `ItemStack` NBT (`stackTagCompound`) | b1.7.3 has none (`stackSize`, `animationsToGo`, `itemID`, `itemDamage` only) | `/rename` unavailable on b1.7.3 |
| `GuiScreen.controlList`, `GuiButton` fields | same as 1.3.2 | — |
| `ScaledResolution` constructor | `(GameSettings, int, int)` | per-version `KirCompat.scaledResolution` |
| `RenderItem.renderItemIntoGUI` | signature differs | per-version `KirCompat` |
| `GameSettings` options enum (`EnumOptions`) | present; OptiFine appends from `FOG_FANCY` | — |

---

## 7. Feature by feature

Legend: **Keep**: works with compat changes only. **Adapt**: needs version-specific code. **Redundant**: the
version already behaves this way (show it as unavailable, with that reason). **Unavailable**: changes something
the version doesn't have.

| Feature | b1.7.3 | 1.0 | 1.1 | 1.2.5 | Why |
|---|---|---|---|---|---|
| **Integrated Server (Off)** | Redundant | Redundant | Redundant | Redundant | The integrated server came in 1.3; singleplayer already runs on the client. |
| **OptiFine Render Fix** | Unavailable | Unavailable | Unavailable | Unavailable | It makes the *integrated server* send chunks out to OptiFine's render distance. Before 1.3 the singleplayer chunk provider loads whatever the renderers ask for, and OptiFine's Load Far / Preloaded Chunks cover the rest. In multiplayer the server's view distance applies, as now. |
| **Multi-Core Chunks** | Adapt (hard) | Adapt | Adapt | Adapt | Static `Vec3D` pool (§6.3); old chunk arrays (b1.7.3–1.1); no brightness in b1.7.3's Tessellator. Exclude OptiFine `HD_MT` builds. |
| **Beta Lighting** | Redundant | Keep | Keep | Keep | b1.7.3 *is* Beta lighting (no lightmap, no flicker, stepped darkness). In 1.0–1.2.5 the lightmap exists as in 1.3.2. **Verify** 1.0's smooth lighting code against `KirRenderBlocks`' copy. |
| **End Overworld Sky** | Unavailable | Adapt (rework) | Adapt (rework) | Adapt (rework) | No End before 1.0. From 1.0 the End exists, but in singleplayer `mc.theWorld` is the *real* End, so swapping its `WorldProvider` and replacing chunks with `SkyChunk` would change saved sky light, mob spawning and weather. Either draw the sky only (hook `RenderGlobal.renderSky`/`EntityRenderer` fog and colors, leave the provider alone) or allow it only in multiplayer. |
| **End Weather** | Unavailable | follows End Sky | follows End Sky | follows End Sky | Only a switch read by End Sky. |
| **End soundtrack** (Music options) | Unavailable | Keep | Keep | Keep | No End in b1.7.3; hide the option. |
| **Nether soundtrack** | Keep | Keep | Keep | Keep | The Nether exists in all four. |
| **Rubies** | Unavailable | Unavailable | Unavailable | Unavailable | Emeralds, emerald ore and the emerald block came in 1.3, and so did the unused ruby icon in `gui/items.png`. |
| **Legacy Storage Blocks** | Adapt | Adapt | Adapt | Adapt | Iron, gold and diamond blocks apply; drop the emerald block (1.3). Check ModLoader's free sprites (§5). |
| **Sticky Piston Sides** | Keep | Keep | Keep | Keep | Sticky pistons exist since Beta 1.7. **Verify** the side tile. |
| **Chest Models** | Redundant | Adapt | Adapt | Adapt | b1.7.3 has no chest model (`TileEntityChestRenderer` is missing): chests are terrain.png blocks, which is what "Legacy" imitates. 1.0–1.2.5 have the model but no ender chests (1.3): drop the ender chest swap, block and renderer from their copy of `KirModuleChests`. |
| **Festive Chests** | Adapt | Adapt | Adapt | Adapt | No ender chests anywhere. b1.7.3 can only do it on the Legacy (tile) path: point the chest tiles at the festive images through `KirTerrainOverlay`. |
| **Textures group** (Ore Outlines, Grass, Cobblestone, Bricks, Mob Spawner, Wool, Gravel, Glowstone) | Adapt | Keep | Keep | Keep | All exist. Check each Kirpack image against the version's own tile: some older textures *are* b1.7.3's (show those as matching vanilla). |
| **End Stone texture** | Unavailable | Keep | Keep | Keep | No End stone before 1.0. |
| **Emerald ore outline** (KirTerrainOverlay case) | Unavailable | Unavailable | Unavailable | Unavailable | Emerald ore is 1.3. |
| **Global Grass / Foliage Color** | Adapt | Adapt | Adapt | Keep | Filling the colormap with one color works in every version (`ColorizerGrass`/`ColorizerFoliage` exist). Before 1.2, colors come from `WorldChunkManager` temperature/humidity, not biome methods, so `KirCompat.biomeGrassColor`/`singleBiome` need old code. Jungle leaves are 1.2+; vines arrived in Beta 1.8 (so not in b1.7.3). |
| **Block Outline** | Keep | Keep | Keep | Keep | `RenderGlobal.drawSelectionBox` exists; **verify** its signature. |
| **Entity Render Distance** | Keep | Keep | Keep | Keep | `Entity.renderDistanceWeight` exists in all four. |
| **Tile Entity Render Distance** | Keep | Keep | Keep | Keep | Remove enchantment tables (1.0) from b1.7.3's description and list. |
| **Tile Suppressor** | Adapt | Adapt | Adapt | Adapt | New tick hook (§6.2). The "never freeze" list loses beacons and command blocks (1.4); b1.7.3 also has no brewing stands, enchanting tables or end portals. Before 1.3 it also works on the real world in singleplayer, with no server-thread caveat. |
| **Sign Ticking** | Adapt | Adapt | Adapt | Adapt | Same new tick hook. |
| **Efficient Furnaces** | Keep | Keep | Keep | Keep | `TileEntityFurnace`/`BlockFurnace` exist; the block swap and the `"Furnace"` tile entity name apply as in 1.3.2, now to the singleplayer world itself. |
| **Render Crash Guard** | Keep | Keep | Keep | Keep | Wraps `RenderManager`, which exists. |
| **Held Item Name** | Keep | Keep | Keep | Keep | Vanilla only shows the name from 1.4, so it's useful on all four. |
| **Isometric Screenshots** | Keep | Keep | Keep | Keep | `ScreenShotHelper` and F2 exist. Note 128-high worlds before 1.2. |
| **Panorama Screenshots** | Unavailable | Keep | Keep | Keep | b1.7.3's title screen has no panorama (none in the jar), so the six pictures have no use there. 1.0+ jars have `title/bg/panorama0–5.png`. |
| **Auto Backup / Keep Backups / Backup Indicator / Backups browser** | Adapt | Adapt | Adapt | Adapt | No server thread and no `canNotSave`. Save on the client thread (`World.saveWorld(true, …)`), then stop chunk writes during the copy by wrapping the world's `IChunkLoader` in one that holds saves until the copy is done. b1.7.3 writes synchronously (no `ThreadedFileIOBase`); 1.0+ must wait for the IO thread as today. Restore uses the version's `ISaveFormat` (McRegion before 1.2, Anvil in 1.2.5). |
| **Inventory Tweaks** | Adapt | Adapt | Adapt | Adapt | No merchant (1.3) anywhere. b1.7.3 has no brewing stand, enchanting or creative inventory. 1.0–1.2.5's creative inventory is the old one (no `SlotCreativeInventory`, no tabs): `isCreativeContainer`/`isCreativeSlot` need old code. The default tree names items the version lacks: confirm `KirInvTweaksTree` skips unknown ids, or give each version a list of removals. |
| **Mass Shift-Click / Shift-Drop All** | Keep | Keep | Keep | Keep | `windowClick` with a shift flag, as in 1.3.2. |
| **Drag Click** | Keep | Keep | Keep | Keep | Vanilla drags only from 1.5. |
| **Dark Theme / Tint, Background Darkness / Blur** | Keep | Keep | Keep | Keep | GL11 only. **Verify** `glCopyTexSubImage2D` and the blur's texture setup without `OpenGlHelper` on b1.7.3. |
| **Music player** (frequency, pitch, order, soundtracks) | Adapt | Keep | Keep | Keep | `SoundManager`/`SoundPool` exist with the same `BgMusic` source. b1.7.3 has two records (13, cat); 1.0 has the records Beta 1.9 added. Label the vanilla soundtrack with the display version. |
| **Skin Packs / Capes** | Adapt | Keep | Keep | Keep | `Entity.skinUrl`/`cloakUrl`/`EntityPlayer.playerCloakUrl` and `RenderEngine`'s download map exist in all four. Account capes depend on the session (§6.7). |
| **Texture Packs screen + bundled packs** | Adapt | Adapt | Adapt | Adapt | Old `TexturePackBase` API (§6.5); no `KirLegacyPack`. |
| **CommandLib** (`/kirmod`, `/cape`, `/texturepack`…) | Adapt | Adapt | Adapt | Adapt | §6.6. |
| **`/rename`, `/clearname`** | Unavailable | Adapt | Adapt | Adapt | b1.7.3 items have no NBT. 1.0–1.2.5: write `customName` to the held stack on the client thread in singleplayer; multiplayer stays unsupported, as now. Vanilla doesn't show the name until 1.4, so Kirmod's tooltip has to. |
| **OptiFine tab** | Adapt | Adapt | Adapt | Keep | Add the *World* page, and options live in `options.txt` before 1.2.5 (§8). |
| Kirmod Extras hooks: **Sneak Place, Painting Picker, Item Magnet** | Adapt | Adapt | Adapt | Adapt | No server side: the client controller does the work in singleplayer. |
| Kirmod Extras hook: **XP Pickup** | Unavailable | Adapt | Adapt | Adapt | No experience orbs before Beta 1.8. |

Every module that is Unavailable or Redundant on a version keeps its config key and returns
`isAvailable() == false` with a reason, as Held Item Name and Drag Click do now
(`"Minecraft <version> …, so this is off."`). Then `Kirmod.cfg` files can move between versions.

---

## 8. OptiFine on these versions

1. **Pin the builds** in §2 (`versions/<mc>/optifine.json`) once `ci/optifine.py` understands the names (§4.5).
2. **Installing:** as on 1.3.2, OptiFine only runs from the game jar. Order: vanilla → ModLoader → Kirmod's zip
   (with OptiFine inside) → delete `META-INF`. The only class both ModLoader and OptiFine replace is
   `RenderBlocks` (b1.7.3 `cv`, 1.0 `acr`, 1.1 `uc`, 1.2.5 `vl`), and OptiFine's copy calls ModLoader's hooks
   (it names `ModLoader`; 1.0+ OptiFine also has `Reflector`), so OptiFine must come **after** ModLoader.
   Kirmod's zip already puts OptiFine there.
3. **`ci/optifine.py unpack`'s clash check** passes: OptiFine's named classes (`Config`, `Reflector`,
   `CustomColorizer`, `ConnectedTextures`, `NaturalTextures`, `RandomMobs`, `TextureHD*`, `Gui*SettingsOF`,
   `ItemRendererHD`, `VersionCheckThread`…) don't share a name with any of Kirmod's.
4. **`KirOptifine` changes:**
   - Add `{"GuiWorldSettingsOF", "World"}` to `PAGES` (b1.7.3, 1.0 and 1.1 have it; it's skipped where it doesn't
     exist, **verify** that `getPages` skips missing classes and doesn't fail).
   - Each page's options are a `private static <EnumOptions>[] enumOptions` field in all four versions (checked),
     as `KirOptifine` expects.
   - OptiFine's options start at `FOG_FANCY` in all four versions (checked from each OptiFine's `EnumOptions`), so
     `FIRST_OPTION` holds. 1.0 and later OptiFine also add a trailing obfuscated constant after its own; **verify**
     it isn't listed as a row.
   - Saving: from 1.2.5 OptiFine writes `optionsof.txt`; b1.7.3–1.1 OptiFine writes its options into
     `options.txt` with vanilla's. The tab should keep calling `GameSettings.saveOptions()` and change its help text
     for these versions.
   - Option sets differ: b1.7.3 has no Connected/Natural Textures, Custom Colors, Random Mobs, AA/AF; 1.0 adds
     particles, Better Snow, Fullscreen Mode; 1.1 adds Custom Colors, Connected Textures, AA/AF levels; 1.2.5 adds Render Distance Fine,
     Animated Textures and Natural Textures, close to 1.3.2's set. The tab reads them from the game, so nothing is hard-coded.
5. **OptiFine Patches dropdown:** on these versions it holds Multi-Core Chunks only (OptiFine Render Fix is
   unavailable, §7). If one entry looks odd, show the dropdown open, or move Multi-Core Chunks to Performance.
6. **Never bundle `HD_MT_*`**: those are the multi-threaded chunk loaders of this era, the same conflict with
   Multi-Core Chunks as Ultra.
7. **Testing with OptiFine:** as in the existing recipe: merge the built zip over the unsigned vanilla jar
   (with ModLoader), launch `net.minecraft.client.Minecraft` (these versions start from `Minecraft.main` /
   `MinecraftApplet`, not `net.minecraft.client.main.Main`), with LWJGL 2.9.x natives, and a scratch `mod_KirTest`
   written against obfuscated names.

---

## 9. Notes for each version

### 1.2.5 (mcp62): start here

- ModLoader's API is 1.3.2's (lowercase), so `KirBaseMod` is empty.
- Mappings: `client.srg` exists; just strip CRLF.
- Anvil chunks (`ExtendedBlockStorage`, 256 high), `WorldType`, lightmap, End, brewing and enchanting all exist.
  The differences from 1.3.2 are the integrated server, the static Profiler, `Vec3D`, the old chat, the
  `TexturePackBase` API, no ender chests, no emeralds, the old creative inventory and the old command handling.
- OptiFine 1.2.5 HD_C6 has the same pages as 1.3.2's and writes `optionsof.txt`.

### 1.1 (mcp56)

- Everything for 1.2.5, plus: capitalized ModLoader hooks (`KirBaseMod` forwards them), a CSV-only mappings
  extraction, pre-Anvil chunk arrays (128 high, McRegion saves), and biome colors from `WorldChunkManager`.
- OptiFine 1.1 HD_D6 adds the World page, and its options go in `options.txt`.

### 1.0 (mcp50)

- As 1.1. OptiFine 1.0 HD_D3 has Details, World, Animations and Other only.

### b1.7.3 (mcp43): last

- As 1.0, plus: `Version()`, no `load()`, tick hooks without partial ticks; no Profiler at all; no lightmap or
  `OpenGlHelper`; no End, ender pearls, brewing, enchanting, experience or creative mode; no NBT on items; no chest
  model; no title panorama; no `Direction`, `LongHashMap`, `ThreadedFileIOBase`, `DamageSource`,
  `EntityThrowable` or `GuiWinGame`; `windowClick` unnamed.
- OptiFine b1.7.3 HD_G: Details, World, Animations and Other; options in `options.txt`. It replaces
  `GameSettings`, `EnumOptions`, `GuiVideoSettings` and `RenderBlocks`, among others.
- Beta Lighting, Chest Models and Integrated Server are **redundant** here. End Sky/Weather, End soundtrack, End
  Stone texture, Rubies, `/rename`, Panorama Screenshots and XP Pickup are **unavailable**.

---

## 10. Order of work and how to verify

1. **Tooling** (no Kirmod code yet):
   - Extend `ci/extract_mappings.py` (CSV-only path, CRLF) and generate `mappings.tsv.gz` for all four.
   - Fix `ci/optifine.py` (names, version sort, `ARCHIVE_FOLDER`); pin with `--update b1.7.3 1.0 1.1 1.2.5` and
     check the result against §2.
   - Add a shared version sort key to `ci/layout.py`.
   - Run MCPCommit's decompile for each version (`MCPWB_DATA=<scratch>`), with ModLoader as a jar mod, and keep the
     sources for reading.
2. **Version folders:** `omnimcp.json`, `optifine.json`, `layers.txt`, the Tessellator patch per version.
3. **`KirBaseMod` + `ModLoaderCompat`** in every version (1.3.2–1.7.10 get the empty one), and switch `mod_Kirmod`
   and `mod_CommandLib` to it. Rebuild the existing five versions and run the override checker to make sure nothing
   changed.
4. **`layers/pre-integrated-server`:** the `KirLocalGame` stub, the new frame hook (EntityRendererProxy subclass)
   and world hook (`KirTileEntityList`), the client-only `KirInteraction`, pre-1.3 backups, the chat accessor.
5. **1.2.5:** `KirCompat` (start from 1.3.2's, 171 public methods) and the `Kir*Base` classes. Build with
   `--lenient-names`, then fix each missing name until the strict layout passes. Mark the unavailable modules.
6. **1.1, then 1.0:** chunk array copies, biome colors, capitalized hooks.
7. **b1.7.3:** no-lightmap rendering paths, stub modules, `Version()`/no `load()`, `Direction`.
8. **OptiFine tab:** World page, `options.txt` text.
9. **README and CI.**

Verify each version, as for 1.3.2–1.7.10:

- **Strict layout passes** (no `--lenient-names`): every reflected name exists.
- **Override check:** compare which Kirmod methods override vanilla ones in each new build against 1.3.2's. Any
  method that overrides in 1.3.2 but not in the new build is a silent break (the capitalized ModLoader hooks are the
  first case it will catch).
- **Deobfuscated runtime test** with a scratch `mod_KirTest` in `mods/`, keeping the game unpaused with an empty
  non-pausing `GuiScreen`, and `KirCompat.saveScreenshot` for pictures: start a world, open Kirmod's screen,
  switch every available module on and off, run `/kirmod`, make a backup and restore it, build chunks with
  Multi-Core Chunks on (watch for `Vec3D` corruption: wrong water flow, crashes in `BlockFluid`), and check that
  frozen furnaces stay frozen.
- **Obfuscated test with OptiFine** (§8.7): the OptiFine tab lists every page, a change shows in OptiFine's own
  screen and survives a restart (`options.txt` / `optionsof.txt`).
- **From `mods/` without OptiFine:** the tab says how to install it; everything else works.

---

## 11. Risks and open questions

- **`Vec3D`'s static pool and Multi-Core Chunks** is the biggest technical risk (§6.3). If locking fluids costs too
  much, make Multi-Core Chunks unavailable before 1.3 rather than ship rare corruption.
- **End Overworld Sky in 1.0–1.2.5 singleplayer** touches the real world (§7). Decide between sky-only rendering
  and multiplayer-only.
- **ModLoader's free terrain sprites** on each version may rule out Legacy tiles, as on 1.4.7.
- **Account capes** on legacy launchers depend on what session the launcher passes.
- **JAD decompile quirks:** MCP's JAD patches make the vanilla sources compile, but JAD sometimes produces
  different but equivalent code. When Kirmod copies a vanilla method (smooth lighting, the tile entity loop, the
  world renderer), copy it from this version's decompile, not 1.3.2's.
- **Plugins** (Kirmod Extras, Storage Spaces, SEUS shaders, Recipe Book…) need their own pre-1.3 ports;
  `KirBaseMod` and the frame/render hooks should be public API for them.
- **Release naming:** zips are `mod_Kirmod-<version>-mc<minecraft>.zip`. `mcb1.7.3` reads oddly but is
  unambiguous; keep the MCP-style id in file names and use "Beta 1.7.3" in the game.
