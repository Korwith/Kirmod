# Porting Kirmod to Alpha 1.2.6, Alpha 1.1.2_01 and 1.2.3

How Kirmod was taken to three more versions, what each one leaves out and why, and what is still open. Written
2026-12-15 from the client jars in `~/Downloads` (Mojang's sha1s), the MCP packs in
`~/Downloads/minecraftcoderpack/minecraftcoderpack/` and Risugami's ModLoader builds on archive.org (item
`risugamis-mod-loader-all-versions`).

**Status:**

| Version | MCP pack | ModLoader | State |
|:--|:--|:--|:--|
| **1.2.3** | mcp60 | `ModLoader-r1.2.3.00+build.1` | Builds through MCPCommit (regular and Lite). Nothing left out. |
| **Alpha 1.2.6** | mcp25 | `ModLoader-a1.2.6.00+build.2` (compiled against, not merged) | Builds through MCPCommit (regular and Lite) with three MCPCommit fixes (below). Trimmed: see the list. |
| **Alpha 1.1.2_01** | revengpack16 | `ModLoader-a1.1.2.01+build.1` (compiled against, not merged) | Builds through MCPCommit (regular and Lite) with MCPCommit's new RevEng reobfuscation and "names" (below). Trimmed further than a1.2.6. |

None of the three has been run in game yet: everything below was checked by compiling, reobfuscating and comparing
class files, not by playing. The strongest check: every class, field and method reference of the reobfuscated
Alpha zips resolves in the real game jar and Risugami's ModLoader for that version (a link check, which fails with 66
problems when an a1.2.6 zip is checked against the a1.1.2_01 jar).

---

## 1.2.3

1.2.3 sits between 1.1 and 1.2.5 and uses 1.2.5's layers (`layers/atlas-textures`, `layers/pre-integrated-server`).
Its ModLoader already has 1.2.5's lowercase API, so `src/KirBaseMod` works unchanged. What differs is that MCP 6.0
names fewer members than MCP 6.2, and a few calls changed in 1.2.4. The shared code says `MC < 1.2.4` for those:

- Like 1.1 (moved from `MC < 1.2` to `MC < 1.2.4`): GuiChat keeps its text in `message` and has no text field;
  `GuiYesNo` takes the yes/no labels; `Gui.drawRect` is an instance method; `GuiButton` width/height are protected
  fields; there's no FontRenderer trim/wrap (`KirFont`, now one file in `src/` behind `//#if MC < 1.2.4`); the
  lightmap units are `lightmapEnabled`/`lightmapDisabled`; `Tessellator.setTranslationD`; health is the `health`
  field; `RenderGlobal.clipRenderersByFrustrum` (bridged in `KirRenderGlobalBase`); yes/no answers arrive in
  `GuiScreen.deleteWorld` (bridged in `KirScreenBase`); and the chat input keeps no history.
- Unnamed in MCP 6.0 (a 1.2.3 line with the searge name): `dropPlayerItem`, the biome colors, `hasTileEntity`,
  `BiomeGenBase.jungle`, the head yaw (`prevRotationYaw2`/`3`).

**Checked:** an override comparison of the compiled classes against 1.2.5 differs only where expected:
`confirmClicked` comes through `deleteWorld`, the frustum method keeps its 1.2.3 spelling, and 1.2.5's extra chat
methods aren't overridden in GuiIngame. Before the `deleteWorld` bridge, Kirmod's yes/no dialogs never got their
answer on 1.2.3.

---

## Alpha 1.2.6

### The approach

Alpha is far enough back that "port everything" stops making sense. The approach is the existing build plus three
mechanisms, and features that Alpha cannot have are removed rather than faked:

1. **ModLoader without decompiling it.** MCP 2.5's RetroGuard script doesn't know ModLoader. A jar with ModLoader
   merged in decompiles with ModLoader's methods renamed (`func_100039_OSDHook`), and reobfuscation never names them
   back, so a mod built that way calls methods that don't exist in game. Instead, `omnimcp.json` merges nothing, and
   `versions/a1.2.6/libraries/` has compile-only copies of `BaseMod` and `ModLoader` under Risugami's real names
   (from `javap`). They are never shipped: the player's own ModLoader is used.
2. **Kirmod's own hooks (`layers/alpha`).** Risugami's ModLoader for Alpha has no tick hooks, keys or
   `getMinecraftInstance`, and it loads mods only from the game jar (no `mods/` folder), so Kirmod is a jar mod
   there. `KirModLoader` provides the ModLoader API Kirmod uses (`renames.txt` renames `ModLoader` to it in every
   source). `KirBaseMod` hands each mod to it. `AddRenderer` (called from RenderManager's constructor, on the game
   thread during `Minecraft.startGame`, before the main menu) finds the game as the game thread's Runnable and puts
   `KirFrameHook` (a subclass of EntityRenderer) in place of `mc.entityRenderer`. From then on Kirmod gets every
   frame, the main menu included. Mods load at the first frame, because the game's options don't exist yet during
   `startGame`. If another mod replaced the renderer first, `OSDHook` drives Kirmod while in a world.
3. **Beta 1.7.3's names, renamed by searge number.** MCP 2.5 leaves about a third of the members unnamed
   (`entityRenderer` is `field_9243_r`, `initGui` is `func_6448_a`). Searge numbers are stable from MCP 2 to MCP 4,
   so a `members b1.7.3` line in `versions/a1.2.6/renames.txt` makes `ci/layout.py` rename every member Kirmod names
   the b1.7.3 way to Alpha's name for the same number. That's 701 names, in code only, not in comments or text. A name
   is skipped when it would be ambiguous as a whole word; those few get an explicit `//#if MC < b1.0` line.
   `keep <name>` exempts names that Kirmod also calls on non-Minecraft classes (`Class.getResourceAsStream`, the sound
   library's `getPitch`). `ci/extract_mappings.py` reads Alpha's names table from a decompiled workspace
   (`conf/minecraft_rev.saffx` plus `conf/minecraft.rgs`, which holds the searge names).

Smaller pieces: `ci/optifine.version_key` sorts alpha before beta (it treated `a1.2.6` as release 1.2.6), and
`//#if` accepts `a`/`b` versions. `layers/pre-1.0` now holds the four classes b1.7.3 and Alpha share (they were
`versions/b1.7.3/src`). Layout writes non-ASCII characters as `\uXXXX`, because MCP 2.5 compiles with ISO-8859-1. The
compiled classes are the same for every version.

### Alpha 1.2.6: what is left out

Each line is left out because Alpha lacks what the feature works on. These features are not registered on Alpha, so
they don't appear in Kirmod's settings at all (`//#if MC >= b1.0`).

| Left out | Why Alpha can't have it |
|:--|:--|
| **Inventory Tweaks** (all 8 options and the sort key) | Alpha's inventory screens move stacks themselves in `GuiContainer.mouseClicked`: there is no container or `windowClick` to sort through, and no shift-click. |
| **Mass Shift-Click · Drag Click · Shift-Drop All** | Same: no container clicks to hook, no shift-click. |
| **Modern Statistics · Stats Backup · Keep Stats Backups** | No statistics or achievements before Beta 1.5. |
| **Isometric & Panorama Screenshots** (Camera tab) | The game always draws from the player: there is no `renderViewEntity` to point at a camera. |
| **Held Item Name · `/rename` · `/clearname`** | Alpha's items have no names. |
| **Sticky Pistons texture** | No pistons before Beta 1.7. |
| **OptiFine tab** | OptiFine starts with Beta 1.3; OptiArchive has nothing for Alpha. Hidden (`KirOptifine.EXISTS_FOR_VERSION`); grayed out with Show Unsupported Features on. |
| Already unavailable before 1.3 or 1.0 | Multi-Core Chunks, Integrated Server Off, OptiFine Render Fix, End Sky/Weather, Beta Lighting (Alpha already lights like Beta), Panorama, End stone texture and End music. |
| Unavailable: Alpha already looks like this (`mod_Kirmod.markUnsupported`) | Legacy Storage Blocks (Alpha's storage blocks are the Beta 1.1 tiles), and the Bricks, Cobblestone, Grass, Mob Spawner, Gravel and Glowstone textures, whose tiles are pixel-identical to Alpha's `terrain.png` (a1.1.2_01: no biome grass color, no glowstone). Wool: no colored wool before Beta 1.2. Render Crash Guard: no endermen before Beta 1.8. |

Modules a version can't use are hidden in the settings screen; **Interface > Show Unsupported Features** (off by default)
lists them grayed out, and a tab or group with nothing else in it with them (`mod_Kirmod.isShown`).

**Kept, with Alpha code:** Global Grass/Foliage Color (Alpha's `MobSpawnerBase` biomes color grass from temperature and
humidity like b1.7.3; the colormap has no setter, so its private array is overwritten), Auto Backup (the world keeps
its own folder, and the name is the folder: World1 to World5), Efficient Furnaces (private fields, by reflection),
Dynamic Lights (blocks only, as on b1.7.3), Kirmod's Texture Packs screen (Alpha 1.2 has texture packs), skins, capes
(see below), CommandLib (chat text is private: reflection), music, Classic Textures (Alpha's storage blocks are `BlockOreBlock`),
dark menus and the rest of the interface.

**Capes, backported.** Alpha draws no capes: players have no cloak URL, `ModelBiped` has no cape box and `RenderPlayer`
no cape code (all three came with Beta 1.0). Kirmod already puts its own renderer on the local player
(`KirSkins.PlayerRenderer`), so on Alpha that renderer draws the chosen cape itself: `layers/alpha/KirAlphaCape` is
Beta 1.7.3's `renderSpecials` cape code with its own 10x16x1 cape box, run from the override of `RenderPlayer`'s
specials (`func_4015_a`) before the held item. `KirCompat.setShownCape` stores the cape's texture key there instead of
a cloak URL. Beta swings the cape from positions `EntityPlayer` chases a quarter of the way each tick; Alpha's player
has none, so the chase runs at render time by elapsed time (the same quarter per 1/20 s). The Capes screen's preview
draws the same box. As on every version, only you see your cape. `KirCompat.vanillaCape` is null on Alpha: before, the
b1.7.3-to-Alpha member renames turned its `cloakUrl` into `skinUrl` (the same searge number), so it returned the skin.

**Checked:** strict layout (every reflected name resolves), MCPCommit recompile, reobfuscation and packaging (156
classes; `KirFrameHook` extends the obfuscated EntityRenderer `kb` and overrides its frame method `b(F)V`), and an
override comparison against b1.7.3 by searge number. Every difference is either the same method under Alpha's name or
a method Alpha doesn't have. The comparison found three real slips during the port, all fixed: GuiIngame's tick
(`func_555_a`), and RenderGlobal's `updateRenderers`/`sortAndRender`, which take an `EntityPlayer` in Alpha.

The MCPCommit fixes it needs are listed under [MCPCommit changes](#mcpcommit-changes).

---

## Alpha 1.1.2_01

### What stood in the way

The only pack is **revengpack16** (RevEng 1.6, the tool before MCP), which MCPCommit could decompile but not turn back
into a mod:

- **No reobfuscation.** Its readme says what it compiles "is not compatible with the original jar".
- **No package.** The decompiled classes sit in the default package, where Kirmod's `net.minecraft.src` sources can't
  name them.
- **Almost nothing named,** and MCP renumbered some classes' searge names after it (Minecraft's fields: `field_167_r`
  here is `field_9243_r`, `entityRenderer`, from Alpha 1.2), so the searge renames that work for a1.2.6 miss them.

### The approach

1. **MCPCommit reobfuscates RevEng** (`backend/studio/reveng_reobf.py`): an SRG table from the decompile's two jars
   (the original and RetroGuard's renamed copy keep the same class and member order, so pairing them gives every
   obfuscated name with its source name; the rgs alone lists many fields under two names), then MCP 4.3's RetroGuard
   in its reobfuscation mode, then a pass that moves `Minecraft` and `MinecraftApplet` back into
   `net/minecraft/client` (RevEng's sources are flat), leaving string literals alone. MCPCommit fetches MCP 4.3 for
   its RetroGuard as it fetches MCP 2.12 for jadretro.
2. **The game decompiles under a1.2.6's names** (MCPCommit's new `"names"` key, `versions/a1.1.2_01/names.txt`): each
   a1.1.2_01 member is matched to a1.2.6's by class and name, searge number, obfuscated name and type, or a type
   only one member has (`ci/extract_mappings.py`, with a1.2.6's workspace as the reference), and its searge name
   renamed to a1.2.6's name in the decompiled game (1,453 members). Searge names are unique, so the rename is safe;
   a name the class already uses is never given twice. After that a1.1.2_01 compiles Kirmod's Alpha code as a1.2.6
   does, through the same `members b1.7.3` renames.
3. **Default package:** `package -` in `renames.txt` makes `ci/layout.py` move Kirmod's sources into the default
   package (KirNames included, imports of Minecraft's classes dropped, `exclude` paths adjusted).
4. What RevEng named itself, unlike a1.2.6 (`options` for `gameSettings`, `x`/`y`/`z`/`world` on TileEntity,
   `xSize_ee`, `itemDmg`) gets a `//#if MC < a1.2` line, or a plain rename where the word means only that member
   (`gameSettings options`, `ThreadDownloadImageData DownloadImageThreadData`).

Its ModLoader calls only `AddRenderer` among the hooks Kirmod uses, which is enough for `layers/alpha`'s bootstrap
(there is no fallback if another mod replaced the entity renderer), and has no `getUniqueSpriteIndex`: `KirModLoader`
then hands out terrain tiles from the free tiles of Risugami's a1.2.6 table (Alpha only ever added tiles).

### Alpha 1.1.2_01: what is left out

Everything a1.2.6 leaves out, and also:

| Left out | Why |
|:--|:--|
| **Global Grass/Foliage Color** | No biomes and no colorizers before Alpha 1.2: grass and leaves are one color. |
| **Nether music** | No Nether before Alpha 1.2 (the music player always plays the overworld's). |
| **Screenshots from Kirmod** | No screenshot code in the game yet (only the Camera tab used it, already left out on Alpha). |

**Texture packs, backported.** Texture packs came with Alpha 1.2.2, so Alpha 1.1.2 has none. Kirmod brings back Alpha
1.2.2's pack classes as its own in `versions/a1.1.2_01/src` (`KirPackBase`, `KirPackDefault`, `KirPackCustom`,
`KirPackList`), which `renames.txt` puts in the place of `TexturePackBase`, `TexturePackDefault` and `TexturePackList`
in the shared sources. Kirmod's Texture Packs screen, the bundled packs, HD packs and `/texturepack` then work as on
a1.2.6. `KirTexturePacks.packs()` gives the list (`mc.texturePackList` elsewhere), and the choice is saved in
Kirmod.cfg as `texturepack` (there is no `skin` option yet).

The game's `RenderEngine` still reads every texture from its jar and isn't changed: `KirPackList` uploads the selected
pack's images into the textures the engine already made (its `textureMap`), all of them when the pack changes (after
vanilla's `refreshTextures`), and every texture loaded later the frame after it is (`syncTextures`, from
`KirTexturePacks.update`), with the `##` (column strip) and `%%` (clamped) forms handled as `getTexture` does. The font
is read once at startup, as in a1.2.6. The game has no `pack.png` or `unknown_pack.png`, so the default pack's
thumbnail is its grass block, and a pack without a `pack.png` gets its own grass block (or a gray tile). Packs are zips,
as in Alpha 1.2.2, or folders with a `pack.txt`. Kirmod Lite leaves Alpha 1.1.2 without packs: Lite keeps the game's
own texture pack screen, and there is none.

**Checked:** strict layout, the MCPCommit build (146 classes, Lite 138), the link check against
`a1.1.2_01.jar` + `ModLoader-a1.1.2.01+build.1` (0 problems), and an override comparison against a1.2.6: the same
overrides by name, except the texture pack classes left out and the two hooks a1.1.2's BaseMod lacks.

**Checked for the cape and texture pack backports (2026-12-17):** MCPCommit builds (a1.2.6 160 classes; a1.1.2_01
161 classes and 1898 resources, Lite 149), a link check of both zips against the game jars (a1.2.6 with
ModLoader a1.2.6: 0 problems; a1.1.2_01: only Risugami's `BaseMod`, not checked), and the player renderer's cape
override lands on `RenderPlayer`'s obfuscated specials method in both. **Not run in game.**

---

## MCPCommit changes

All local in `~/Documents/GitHub/MCPCommit`, unpushed. CI uses `Korwith/MCPCommit@main`, so they must be pushed there
before CI can build the Alpha versions:

- `backend/studio/py2compat.py`: a package's `__init__.py` counts as package code for Python 2's implicit relative
  imports. Without it MCP 2.12's `obfuscathon` (which imports `construct`) fails: no MCP 2.x pack could reobfuscate.
- `backend/build_mod.py`:
  - `write_mcp2_obf_lists`: MCP 2.x reobfuscates only the classes in `conf/client_obfuscation.txt` (its users wrote
    them by hand); MCPCommit writes the mod's classes there.
  - `"names"` (`apply_names`): per side, a file of `<searge name> <name>` lines applied to the decompiled game, in the
    workspace cache key; RevEng packs only, since MCPCommit writes their reobfuscation table itself.
  - Fetches MCP 4.3 for RevEng 1.4-1.6 packs (its RetroGuard).
- `backend/studio/mods.py`: reads MCP 2.x's class table (`minecraft_rev.saffx`), and finds a class the mod added under
  its package-less name.
- `backend/studio/legacy.py` + new `backend/studio/reveng_reobf.py`: the Reobfuscate step for RevEng 1.4-1.6 (the
  "rgs" generation).
