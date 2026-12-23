<div align="center">

# Kirmod

**Performance and quality-of-life mod for classic Minecraft, from Alpha 1.1.2_01 to r1.8.9.**

[![Version](https://img.shields.io/badge/Kirmod-1.41-2ea44f?style=for-the-badge)](https://github.com/Korwith/Kirmod/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-a1.1.2_01%20→%201.8.9-8250df?style=for-the-badge)](#where-each-one-works)
[![Versions](https://img.shields.io/badge/Builds-15%20versions-1f6feb?style=for-the-badge)](#one-codebase-fifteen-versions)
[![OptiFine](https://img.shields.io/badge/OptiFine-optional-d9822b?style=for-the-badge)](https://github.com/Korwith/OptiArchive)

[![Download](https://img.shields.io/badge/Download-latest%20builds-2ea44f?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Korwith/Kirmod/tree/downloads)
[![Releases](https://img.shields.io/badge/Releases-tagged-1f6feb?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Korwith/Kirmod/releases)
[![Kirmod Extras](https://img.shields.io/badge/Kirmod%20Extras-downloads-8250df?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Korwith/Kirmod-Extras/tree/downloads)

</div>

---

## Install

| Minecraft | How |
|:--|:--|
| **Alpha 1.1.2_01 · Alpha 1.2.6** | Install Risugami's ModLoader for that version, then add the Kirmod zip as a **jar mod** too: Alpha's ModLoader only loads mods inside the game jar. A trimmed build: see [what Alpha leaves out](docs/porting-alpha.md#alpha-126-what-is-left-out). |
| **Beta 1.6.6 · Beta 1.7.3 · 1.0 · 1.1 · 1.2.3 · 1.2.5 · 1.3.2 · 1.4.7 · 1.5.2** | Install Risugami's ModLoader, then drop the Kirmod zip in `.minecraft/mods/`. |
| **1.6.4 · 1.7.10 · 1.8.8 · 1.8.9** | Install the zip as a **jar mod** (MultiMC/Prism: *Edit instance → Version → Add to Minecraft.jar*). It brings its own small ModLoader. |

- [![Kirmod](https://img.shields.io/badge/Kirmod-full-2ea44f?style=flat-square)](https://github.com/Korwith/Kirmod/tree/downloads) the full mod, with bundled texture packs, skin packs and capes.
- [![Lite](https://img.shields.io/badge/Kirmod-Lite-1f6feb?style=flat-square)](https://github.com/Korwith/Kirmod/tree/downloads) the same mod without them (under 1 MB instead of ~16 MB).
- [![OptiFine](https://img.shields.io/badge/OptiFine-optional-d9822b?style=flat-square)](https://github.com/Korwith/OptiArchive) never bundled; install it into the game jar to unlock Kirmod's OptiFine tab.

---

## Features

Everything is a setting in Kirmod's own searchable settings screen (or `/kirmod`), and every setting explains itself in its tooltip.

### Performance

| Feature | What it does |
|:--|:--|
| **Multi-Core Chunks** | Builds chunks on extra CPU threads instead of the render thread. Chunks load much faster and moving around stutters less. [How it works](#how-multi-core-chunks-works) |
| **Integrated Server Off** | Runs singleplayer on the client like before 1.3: no server thread, no packets, no second copy of the world. Zero block lag, less memory. |
| **OptiFine Render Fix** | Singleplayer only sends chunks within 160 blocks. This sends them out to your full render distance (up to 512 blocks), nearest first, without freezing. |
| **Efficient Furnaces** | Furnaces update every 2 or 4 ticks and catch up in one go. Same smelting time, fuel and output. |
| **Tile Suppressor** | Freezes furnaces (or all tile entities) near bedrock, so huge machine arrays cost nothing. |
| **Sign Ticking** | Skips the useless per-tick lookup of every sign. Big win on sign-heavy worlds. |
| **Entity / Tile Entity Distance** | Draw mobs, chests, signs and the like closer in for more FPS in busy areas. |
| **Render Crash Guard** | An entity that errors while drawing is skipped for that frame instead of crashing the game. |

### Inventory

| Feature | What it does |
|:--|:--|
| **Inventory Tweaks** | Built-in port of Inventory Tweaks 1.43b: rule-based sorting, chest buttons, middle-click sort, auto-refill, auto-equip armor. |
| **Mass Shift-Click** | Shift-click while holding a stack to move every stack of that kind at once. |
| **Drag Click** | Drag a stack across slots to split it, like later versions. |
| **Shift-Drop All** | Throw away every stack of a kind in one click. |

### Visuals

| Feature | What it does |
|:--|:--|
| **Beta Lighting** | The flicker-free grey light and stepped nights of Beta 1.7.3, on any version. |
| **Classic Textures** | Swap grass, cobblestone, bricks, spawners, wool, gravel and more back to their Alpha / Beta / Legacy looks. Plus Ore Outlines. |
| **End Overworld Sky** | Gives the End a blue sky, sun, moon, clouds and (optionally) rain. |
| **Portal Width · Portal Sounds** | Nether portals drawn 1 pixel thin or filling the whole block, and their hum (or every portal sound) muted. |
| **Global Grass / Foliage Color** | One biome's color everywhere, picked from a palette. |
| **Block Outline** | Highlight the targeted block console-style instead of the thin black line. |
| **3D Dropped Items** | Items on the ground drawn one pixel thick and turning, like 1.4+, on every version. Off, with Fancy graphics only, or always. |
| **Dynamic Lights** | Held and dropped torches, glowstone, lava buckets, burning mobs, blazes and lit TNT light up their surroundings as they move. Fast or Fancy. Steps aside for OptiFine's own Dynamic Lights. |
| **Dark Theme · Blur · Festive Chests** | A dark coat over every menu, blurred backgrounds, and chests wrapped as presents. |
| **Texture Packs · Skins · Capes** | Bundled packs (1.3/1.4 packs work on 1.5+ too), skin packs, and capes with `/skin` and `/cape`. |

### Interface

| Feature | What it does |
|:--|:--|
| **HUD Bars** | Hide the hunger bar, the armor bar, or both. |
| **Heart Color · Hardcore Hearts** | Recolor the hearts, or draw hardcore hearts in any world. Only the look changes. |
| **XP Bar Color** | Draw the experience bar and level number in another color, or as a rainbow, scrolling or still. Pick from a preview of each. |
| **Mob Health** | Mobs' health on their name tags, as a row of hearts, a number or both: every mob's with Mob Nametags on, otherwise that of the mob you look at. |
| **Saturation Display · Spawn Display** | Your saturation as a golden food bar above the hunger bar, a golden tint over the hunger bar, or a number; and the coordinates of your bed respawn point. |
| **Nametags Through Walls · Mob Nametags** | Player names shown through blocks up to a set distance, and names above every mob. |

All of these start off, and only replace the *vanilla* HUD: another mod's (like Forge's on 1.6.4 to 1.8.9) wins.

### Security Fixes

| Feature | What it does |
|:--|:--|
| **Log4j Exploit Fix** | 1.7.10, 1.8.8 and 1.8.9 log through Log4j 2, whose `${jndi:...}` lookups let anyone on a server run code on your computer with one chat message (Log4Shell, CVE-2021-44228). Kirmod removes that lookup at startup. On by default; turning it off asks first. |

### Utility

| Feature | What it does |
|:--|:--|
| **Auto Backup** | Zips your world every 5 min – 2 h while you keep playing, with a progress icon and a backup limit. |
| **Modern Statistics** | A new Statistics screen: overview cards, pie charts of how you travel and what you mine, craft and kill, sortable and searchable block, item (and 1.7 mob) tables. Classic View, or the setting, brings vanilla's back. |
| **Stats Backup** | Backs up your statistics and achievements on a timer, sealed so they can't be edited, and restores them in one click. Stats lost in a crash come back; stats edited outside the game are reset. |
| **Isometric & Panorama Screenshots** | F2 takes an aerial isometric shot, or six title-screen panorama images. |
| **Music Player** | Frequency, pitch, order, plus Nether and End soundtracks. |
| **Held Item Name · `/rename`** | Item name above the hotbar, and rename items client-side. |
| **CommandLib** | Client chat commands built in (`/kirmod`, `/cape`, `/skin`, `/rename`, `/panorama`...). |

### Where each one works

Most features work on every version. These are the exceptions:

| Feature | a1.1.2_01 | a1.2.6 | b1.6.6 | b1.7.3 | 1.0 | 1.1 | 1.2.3 | 1.2.5 | 1.3.2 | 1.4.7 | 1.5.2 | 1.6.4 | 1.7.10 | 1.8.8 | 1.8.9 |
|:--|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:| :-: | :-: |
| Multi-Core Chunks | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | — | — |
| Integrated Server Off | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Not yet | Not yet | Not yet |
| OptiFine Render Fix | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | — | — |
| End Overworld Sky | — | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Render Crash Guard | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Hardcore Hearts · XP Bar Color · Saturation Display · Spawn Display | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Legacy Storage Blocks | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Classic Textures: Bricks · Cobblestone | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Classic Textures: Grass · Mob Spawner · Gravel · Glowstone | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Classic Textures: Wool | — | — | — | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Beta Lighting | — | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Light only | Light only |
| Dynamic Lights | Blocks only | Blocks only | Blocks only | Blocks only | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Held Item Name | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | — | — | — | — | — | — |
| Drag Click | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | — | — | — | — | — |
| Inventory Tweaks · Mass Shift-Click · Shift-Drop All | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Modern Statistics · Stats Backup | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Isometric & Panorama Screenshots | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Capes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| OptiFine tab | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Untested | Untested |
| Global Grass / Foliage Color | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Texture Packs (screen and bundled packs) | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Portal Width · Portal Sounds | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Sticky Piston Sides | — | — | — | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Log4j Exploit Fix | — | — | — | — | — | — | — | — | — | — | — | — | Yes | Yes | Yes |

**Yes**: works · **—**: not needed or not possible there (vanilla already does it, or the version lacks it) · **Not yet**: not ported yet · **Untested**: there, but not tried with that version

On 1.8.8 and 1.8.9, Minecraft already builds chunks on several threads, sends chunks out to your whole render distance,
draws dropped items in 3D and no longer ticks signs, so Multi-Core Chunks, OptiFine Render Fix, 3D Dropped Items and Sign
Ticking have nothing to do there. Beta Lighting brings Beta's grey light and stepped nights, but smooth lighting keeps
1.8's corners (**Light only**). Legacy chests, Legacy Storage Blocks, Sticky Piston Sides and Portal Width come as block models of their
own on 1.8, so switching one of them reloads the game's resources (as F3 + T does), which takes a moment. OptiFine for 1.8 only came as Ultra builds, so
DOWNLOADS.md links the newest Ultra build there (elsewhere Kirmod never pins Ultra, whose multi-core chunk loading
clashes with Multi-Core Chunks; on 1.8 Kirmod has none, so OptiFine's runs). With it installed the OptiFine tab shows
its settings, but that hasn't been tried on 1.8 yet.

The settings screen hides what can't work in your version, and any tab left empty. To list those features anyway, grayed
out with the reason in their tooltip, turn on **Interface > Show Unsupported Features**.

---

## How Multi-Core Chunks works

Vanilla and OptiFine rebuild each dirty 16×16×16 chunk **on the render thread, inside the frame**, a few per frame. Far chunks fill in slowly and every rebuild costs frame time. Kirmod splits that work up:

```mermaid
flowchart LR
    A["Render thread<br/>snapshot dirty chunks<br/>(nearest first)"] -->|queue| B["Worker threads<br/>build geometry from<br/>the snapshot copy"]
    B -->|finished| C["Render thread<br/>upload to the GPU<br/>(within a time budget)"]
    C -. next frame .-> A
```

1. **Snapshot**: the render thread copies the chunk's blocks (a fraction of a millisecond), so workers never touch the live world.
2. **Build**: each worker runs vanilla's own chunk-building loop over its copy, into its own recording tessellator.
3. **Upload**: finished chunks are compiled into display lists on the render thread, the only part that needs OpenGL.

The old chunk stays on screen until the new one is ready, so nothing flickers, and a result is dropped if the chunk changed meanwhile. Modded blocks with their own renderers are still built the normal way. **Auto** uses one thread fewer than your CPU has cores. Before 1.3 it's unavailable: those versions keep their vectors in one pool every thread shares.

---

## One codebase, fifteen versions

Kirmod is written once. `ci/layout.py` assembles each version's sources, and [MCPCommit](https://github.com/Korwith/MCPCommit), our build tool, turns them into a mod.

```mermaid
flowchart TB
    subgraph K["Kirmod: ci/layout.py"]
        direction LR
        S["src/<br/>shared code"] --> L["layers/<br/>code a few versions share"] --> V["versions/MC/<br/>what only that version has"]
    end
    subgraph M["MCPCommit"]
        direction LR
        D["download MCP +<br/>vanilla jar"] --> C["decompile, add<br/>Kirmod, recompile"] --> R["reobfuscate"]
    end
    K -->|"build/MC/ + omnimcp.json"| M
    M --> Z["mod_Kirmod zip for that version"]
```

- **Layout:** stacks `src/`, `layers/` and the version's folder, keeps the lines meant for the version (`//#if MC >= 1.5` blocks, so a class that differs between versions is still one file), and writes an `omnimcp.json` recipe. A reflected name the version lacks fails the build.
- **MCPCommit:** downloads that version's MCP and jar, decompiles, adds Kirmod, recompiles and reobfuscates.
- **CI:** every push builds all **15 versions × 2 editions in parallel** and updates the [downloads branch](https://github.com/Korwith/Kirmod/tree/downloads).

Local build (MCPCommit cloned next to this repo, Python 3.8+, JDK 8):

```bash
python3 ci/layout.py 1.4.7 && python3 ../MCPCommit/backend/build_mod.py all --config build/1.4.7/omnimcp.json --out dist
```

More in [docs/development.md](docs/development.md).
