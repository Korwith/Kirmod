package net.minecraft.src;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.Minecraft;

/**
 * Kirmod: a collection of client tweaks configured from Options > Kirmod..., from chat commands
 * (through mod_CommandLib) or from .minecraft/config/Kirmod.cfg.
 *
 * Every feature is a KirModule in its own file; this class only keeps the list of modules and gives
 * each one its button, command and config entries. Modules with a category are in a submenu of the
 * settings screen; hovering over a button shows the module's tooltip (KirModule.getTooltip()):
 *   - KirModuleFurnaces        Efficient Furnaces (Performance)
 *   - KirModuleTileSuppressor  Tile Suppressor (Performance)
 *   - KirModuleSignTicking     Sign Ticking (Performance)
 *   - KirModuleTileEntityDistance  Tile Entity Render Distance (a slider, Performance)
 *   - KirModuleEntityDistance  Entity Render Distance (a slider, Performance)
 *   - KirModuleChests          Chest Models (Visuals; legacy chest textures live in kirmod/)
 *   - KirModuleFestiveChests   Festive Chests (Visuals; its textures live in kirmod/festive/)
 *   - KirModuleStorageBlocks   Legacy Storage Blocks (Visuals; its textures live in kirmod/storage/)
 *   - KirModuleStickyPistons   Sticky Piston Sides (Visuals; kirmod/sticky_piston_side.png)
 *   - KirModuleGrassColor      Global Grass Color (Visuals > Overworld)
 *   - KirModuleFoliageColor    Global Foliage Color (Visuals > Overworld; both built on KirModuleBiomeColor)
 *   - KirModuleBlockOutline    Block Outline (Visuals)
 *   - KirModuleHeldItemName    Held Item Name (Visuals; from InventoryManagerPlus)
 *   - KirModuleItems3D         3D Dropped Items (Visuals; 1.40)
 *   - KirModuleDynamicLights   Dynamic Lights (Visuals; 1.40; KirDynamicLights, KirLitChunkCache)
 *   - KirModuleBetaLighting    Beta Lighting (Visuals > Overworld)
 *   - KirModuleEndSky          End Overworld Sky (Visuals > End Dimension)
 *   - KirModuleEndWeather      End Weather (Visuals > End Dimension)
 *   - KirModuleIsometric       Isometric Screenshots (Camera)
 *   - KirModuleIsometricDirection  Isometric Direction (Camera)
 *   - KirModuleIsometricDistance   Isometric Distance (a slider, Camera)
 *   - KirModulePanorama        Panorama Screenshots (Camera; from PanoramaAssist; all four use KirCamera)
 *   - KirModuleMusic           Music Frequency (Music)
 *   - KirModuleMusicPitch      Music Pitch (a slider, Music)
 *   - KirModuleMusicOption     Order, Sound Test, 0x10c, Music Discs, Nether and End Soundtrack (Music)
 *
 * The Music category (1.36) is not listed in the settings screen: its modules are set in the Music screen
 * (GuiKirmodMusic, the header's "Music..."), where the soundtrack is picked. KirMusic plays the music.
 *   - KirModuleBackups         Auto Backup (Backups, 1.38; its panel has Backup Now and Browse Backups...)
 *   - KirModuleBackupLimit     Keep Backups (Backups)
 *   - KirModuleBackupIndicator Backup Indicator (Backups; the HUD icon, KirBackupHud)
 *
 * KirBackups makes the backups (.minecraft/backups/<world>/*.zip) and GuiKirmodBackups lists and restores them.
 *   - KirModuleRenderCrashGuard  Render Crash Guard (Other; from EndermanCrashFix)
 *   - KirModuleOptifineRenderFix OptiFine Render Fix (OptiFine Patches; KirPlayerManager sends chunks out to the render distance)
 *   - KirModuleMultiCoreChunks Multi-Core Chunks (OptiFine Patches; KirChunkBuilder, KirChunkCache, KirTessellator)
 *   - KirModuleLog4jFix        Log4j Exploit Fix (Security Fixes; 1.7 and later, which log through Log4j 2)
 *   - KirModuleHudBars         HUD Bars (Interface; 1.41, like the ones below: Kirmod Extras' before. KirHud draws them)
 *   - KirModuleHeartColor      Heart Color, KirModuleHardcoreHearts Hardcore Hearts, KirModuleXpBarColor XP Bar Color
 *   - KirModuleMobHealth       Mob Health, KirModuleSpawnDisplay Spawn Display, KirModuleSaturationDisplay Saturation Display
 *   - KirModuleNametagWalls    Nametags Through Walls, KirModuleMobNametags Mob Nametags
 *
 * KirRename adds /rename and /clearname (from InventoryManagerPlus).
 *
 * KirWorldHook and KirInteraction are the world-tick and click/pickup hooks several modules share;
 * KirRenderGlobal is the world renderer hook of Tile Entity Render Distance, Block Outline and Beta
 * Lighting (whose chunks KirWorldRenderer builds with KirRenderBlocks), and
 * KirCamera the view of Freecam and isometric screenshots.
 *
 * Plugins (KirPlugin) are other mods that add their own section of tabs to the settings screen's
 * sidebar, below Kirmod's: Kirmod Extras (mod_KirmodExtras) has every gameplay module (Kirmod's own
 * Gameplay tab moved there in 1.33), Minecart Speed and Freecam. Their modules use the same config file,
 * commands and hooks as Kirmod's own.
 * KirCapes (with its screen GuiKirmodCapes, Kirmod > Capes...) draws the cape the player picked, and
 * KirSkins (GuiKirmodSkins, Kirmod > Skins...) the skin.
 *
 * The module keys (those plugins add with registerModuleKey, such as Kirmod Extras' Instant XP Pickup K) are listed
 * in Options > Controls; each one switches its module and says so in chat. Kirmod watches them itself
 * (KirHotkey.poll), so they work under Forge too, whichever mod registered them. They and the keys
 * plugins handle themselves (registerPluginKey) are listed and rebound in the settings screen's Hotkeys
 * panel (1.28).
 *
 * Setting "KEY.enabled=false" in Kirmod.cfg switches a module off entirely: it is not installed, so
 * the blocks, renderers and hooks it would change stay vanilla (useful if another mod clashes with it).
 * Other mods can add their own modules with registerModule().
 *
 * Kirmod does not replace any base class, so it runs next to Forge and other jar mods.
 */
public class mod_Kirmod extends KirBaseMod
{
    public static final String CONFIG_FILE_NAME = "Kirmod.cfg";

    /*
     * Built-in modules, grouped by category: Performance, Visuals, Camera, OptiFine Patches, Interface, then Other. The registration
     * order below is the order of the buttons in GuiKirmod, and the submenu buttons are in order of each
     * category's first module.
     */
    public static final KirModuleFurnaces FURNACES = new KirModuleFurnaces();
    public static final KirModuleTileSuppressor TILE_SUPPRESSOR = new KirModuleTileSuppressor();
    public static final KirModuleSignTicking SIGN_TICKING = new KirModuleSignTicking();
    public static final KirModuleTileEntityDistance TILE_ENTITY_DISTANCE = new KirModuleTileEntityDistance();
    public static final KirModuleEntityDistance ENTITY_DISTANCE = new KirModuleEntityDistance();
    public static final KirModuleChests CHEST_MODELS = new KirModuleChests();
    public static final KirModuleFestiveChests FESTIVE_CHESTS = new KirModuleFestiveChests();
    public static final KirModuleStorageBlocks STORAGE_BLOCKS = new KirModuleStorageBlocks();
    public static final KirModuleRubies RUBIES = new KirModuleRubies();
//#if MC >= b1.7
    // Alpha and Beta 1.6.6 have no pistons (they came with Beta 1.7).
    public static final KirModuleStickyPistons STICKY_PISTONS = new KirModuleStickyPistons();
//#endif
    public static final KirModuleTexture ORE_OUTLINES = KirModuleTexture.oreOutlines();
    public static final KirModuleTexture GRASS_TEXTURE = KirModuleTexture.grass();
    public static final KirModuleTexture COBBLESTONE_TEXTURE = KirModuleTexture.cobblestone();
    public static final KirModuleTexture BRICKS_TEXTURE = KirModuleTexture.bricks();
    public static final KirModuleTexture MOB_SPAWNER_TEXTURE = KirModuleTexture.mobSpawner();
    public static final KirModuleTexture WOOL_TEXTURE = KirModuleTexture.wool();
    public static final KirModule END_STONE_TEXTURE = KirCompat.HAS_END ? KirModuleTexture.endStone() : KirModuleTexture.endStone().unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no End (it came with 1.0), so this is off.");
    public static final KirModuleTexture GRAVEL_TEXTURE = KirModuleTexture.gravel();
    public static final KirModuleTexture GLOWSTONE_TEXTURE = KirModuleTexture.glowstone();
//#if MC >= a1.2
    // Alpha 1.1.2 has no biomes: grass and leaves are one color.
    public static final KirModuleGrassColor GRASS_COLOR = new KirModuleGrassColor();
    public static final KirModuleFoliageColor FOLIAGE_COLOR = new KirModuleFoliageColor();
//#endif
    public static final KirModuleBlockOutline BLOCK_OUTLINE = new KirModuleBlockOutline();
    public static final KirModuleBetaLighting BETA_LIGHTING = new KirModuleBetaLighting();
//#if MC >= b1.0
    // Alpha's items have no names.
    public static final KirModuleHeldItemName HELD_ITEM_NAME = new KirModuleHeldItemName();
//#endif
    public static final KirModuleItems3D ITEMS_3D = new KirModuleItems3D();
    public static final KirModuleDynamicLights DYNAMIC_LIGHTS = new KirModuleDynamicLights();
//#if MC >= a1.2
    // Alpha 1.1.2 has no nether portals (they came with Alpha 1.2).
    public static final KirModulePortalWidth PORTAL_WIDTH = new KirModulePortalWidth();
    public static final KirModulePortalSounds PORTAL_SOUNDS = new KirModulePortalSounds();
//#endif
    public static final KirModuleEndSky END_SKY = new KirModuleEndSky();
    public static final KirModuleEndWeather END_WEATHER = new KirModuleEndWeather();
//#if MC >= b1.0
    // Alpha can't point the view at a camera (KirModuleIsometric).
    public static final KirModuleIsometric ISOMETRIC = new KirModuleIsometric();
    public static final KirModuleIsometricDirection ISOMETRIC_DIRECTION = new KirModuleIsometricDirection();
    public static final KirModuleIsometricDistance ISOMETRIC_DISTANCE = new KirModuleIsometricDistance();
    public static final KirModule PANORAMA = KirCompat.HAS_TITLE_PANORAMA ? new KirModulePanorama() : new KirModulePanorama().unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s title screen has no panorama (it came with 1.0), so these pictures have no use.");
//#endif
    public static final KirModuleBackups AUTO_BACKUP = new KirModuleBackups();
    public static final KirModuleBackupLimit BACKUP_LIMIT = new KirModuleBackupLimit();
    public static final KirModuleBackupIndicator BACKUP_HUD = new KirModuleBackupIndicator();
//#if MC >= b1.0
    // Alpha has no statistics (they came with Beta 1.5): these are left out there.
    public static final KirModuleStatsBackups STATS_BACKUP = new KirModuleStatsBackups();
    public static final KirModuleStatsBackupLimit STATS_BACKUP_LIMIT = new KirModuleStatsBackupLimit();
    public static final KirModuleStatsScreen STATS_SCREEN = new KirModuleStatsScreen();
//#endif
    public static final KirModuleMenuDarkness MENU_DARKNESS = new KirModuleMenuDarkness();
    public static final KirModuleMenuBlur MENU_BLUR = new KirModuleMenuBlur();
    public static final KirModuleDarkTheme DARK_THEME = new KirModuleDarkTheme();
    public static final KirModuleDarkThemeTint DARK_THEME_TINT = new KirModuleDarkThemeTint();

    /** The HUD (1.41; Kirmod Extras' before, with the same keys in Kirmod.cfg); KirHud draws them. */
    public static final KirModuleHudBars HUD_BARS = new KirModuleHudBars();
    public static final KirModuleHeartColor HEART_COLOR = new KirModuleHeartColor();
    public static final KirModuleHardcoreHearts HARDCORE_HEARTS = new KirModuleHardcoreHearts();
    public static final KirModuleXpBarColor XP_BAR_COLOR = new KirModuleXpBarColor();
    public static final KirModuleMobHealth MOB_HEALTH = new KirModuleMobHealth();
    public static final KirModuleSpawnDisplay SPAWN_DISPLAY = new KirModuleSpawnDisplay();
    public static final KirModuleSaturationDisplay SATURATION_DISPLAY = new KirModuleSaturationDisplay();
    public static final KirModuleNametagWalls NAMETAG_WALLS = new KirModuleNametagWalls();
    public static final KirModuleMobNametags MOB_NAMETAGS = new KirModuleMobNametags();

    public static final KirModuleShowUnsupported SHOW_UNSUPPORTED = new KirModuleShowUnsupported();
    public static final KirModuleMusic MUSIC_FREQUENCY = new KirModuleMusic();
    public static final KirModuleMusicPitch MUSIC_PITCH = new KirModuleMusicPitch();
    public static final KirModuleMusicOption MUSIC_ORDER = KirModuleMusicOption.order();
    public static final KirModuleMusicOption MUSIC_SOUND_TEST = KirModuleMusicOption.soundTest();
    public static final KirModuleMusicOption MUSIC_0X10C = KirModuleMusicOption.x10c();
    public static final KirModuleMusicOption MUSIC_DISCS = KirModuleMusicOption.discs();
    public static final KirModuleMusicOption MUSIC_ALBUM_ONLY = KirModuleMusicOption.albumOnly();
    public static final KirModuleMusicOption MUSIC_NETHER = KirModuleMusicOption.nether();
    public static final KirModule MUSIC_END = KirCompat.HAS_END ? KirModuleMusicOption.end() : KirModuleMusicOption.end().unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no End (it came with 1.0), so this is off.");
    public static final KirModuleRenderCrashGuard RENDER_CRASH_GUARD = new KirModuleRenderCrashGuard();
    public static final KirModuleIntegratedServer INTEGRATED_SERVER = new KirModuleIntegratedServer();
    public static final KirModuleOptifineRenderFix OPTIFINE_RENDER_FIX = new KirModuleOptifineRenderFix();
    public static final KirModuleMultiCoreChunks MULTICORE_CHUNKS = new KirModuleMultiCoreChunks();
//#if MC >= 1.7
    /** Security Fixes: Log4Shell, in the versions that log through Log4j 2 (from 1.7). On by default; turning it off asks. */
    public static final KirModuleLog4jFix LOG4J_FIX = new KirModuleLog4jFix();
//#endif

//#if MC >= b1.0
    /** Click Tweaks (1.39; the Kirmod Inventory plugin before). Left out on Alpha, whose inventory has no container. */
    public static final KirModuleMassShiftClick MASS_SHIFT_CLICK = new KirModuleMassShiftClick();
    public static final KirModuleShiftDropAll SHIFT_DROP_ALL = new KirModuleShiftDropAll();
    public static final KirModuleDragClick DRAG_CLICK = new KirModuleDragClick();
//#endif

    private static final List modules = new ArrayList();
    private static final Properties config = new Properties();
    private static boolean loaded = false;
    private static GuiScreen screenToOpen;

    /** The sidebar sections, Kirmod's first. */
    private static final List plugins = new ArrayList();

    /** Module keys waiting for load() to register them with ModLoader (see registerModuleKey). */
    private static final List KEYS = new ArrayList();

    /** The loaded mod, which ModLoader sends the module keys to; null before load(). */
    private static mod_Kirmod instance;

    static
    {
        markUnsupported();
        plugins.add(KirPlugin.KIRMOD);
        registerModule(FURNACES);
        registerModule(TILE_SUPPRESSOR);
        registerModule(SIGN_TICKING);
        registerModule(TILE_ENTITY_DISTANCE);
        registerModule(ENTITY_DISTANCE);
        registerModule(CHEST_MODELS);
        registerModule(FESTIVE_CHESTS);
        registerModule(STORAGE_BLOCKS);
        registerModule(RUBIES);
//#if MC >= b1.7
        registerModule(STICKY_PISTONS);
//#endif
        registerModule(ORE_OUTLINES);
        registerModule(GRASS_TEXTURE);
        registerModule(COBBLESTONE_TEXTURE);
        registerModule(BRICKS_TEXTURE);
        registerModule(MOB_SPAWNER_TEXTURE);
        registerModule(WOOL_TEXTURE);
        registerModule(END_STONE_TEXTURE);
        registerModule(GRAVEL_TEXTURE);
        registerModule(GLOWSTONE_TEXTURE);
//#if MC >= a1.2
        registerModule(GRASS_COLOR);
        registerModule(FOLIAGE_COLOR);
//#endif
        registerModule(BLOCK_OUTLINE);
//#if MC >= b1.0
        registerModule(HELD_ITEM_NAME);
//#endif
        registerModule(ITEMS_3D);
        registerModule(DYNAMIC_LIGHTS);
        registerModule(BETA_LIGHTING);
//#if MC >= a1.2
        registerModule(PORTAL_WIDTH);
        registerModule(PORTAL_SOUNDS);
//#endif
        registerModule(END_SKY);
        registerModule(END_WEATHER);
//#if MC >= b1.0
        registerModule(ISOMETRIC);
        registerModule(ISOMETRIC_DIRECTION);
        registerModule(ISOMETRIC_DISTANCE);
        registerModule(PANORAMA);
//#endif
        registerModule(OPTIFINE_RENDER_FIX);
        registerModule(MULTICORE_CHUNKS);
//#if MC >= b1.0
        // Inventory Tweaks before Click Tweaks: its click shortcuts get a click first (1.39).
        registerModule(KirModuleInvTweaks.MAIN);
        registerModule(KirModuleInvTweaks.MIDDLE_CLICK);
        registerModule(KirModuleInvTweaks.CHEST_BUTTONS);
        registerModule(KirModuleInvTweaks.SHORTCUTS);
        registerModule(KirModuleInvTweaks.AUTO_REFILL);
        registerModule(KirModuleInvTweaks.SORT_ON_PICKUP);
        registerModule(KirModuleInvTweaks.AUTO_EQUIP_ARMOR);
        registerModule(KirModuleInvTweaks.SOUNDS);
        registerModule(MASS_SHIFT_CLICK);
        registerModule(SHIFT_DROP_ALL);
        registerModule(DRAG_CLICK);
        registerOwnKey(KirModuleInvTweaks.CATEGORY, KirInvTweaks.SORT_KEY, "Sorts your inventory by the rules (Inventory Tweaks). Hold it a second for the next ruleset; with a number key, picks that ruleset.");
//#endif
        registerModule(AUTO_BACKUP);
        registerModule(BACKUP_LIMIT);
        registerModule(BACKUP_HUD);
//#if MC >= b1.0
        registerModule(STATS_BACKUP);
        registerModule(STATS_BACKUP_LIMIT);
//#endif
        registerModule(MENU_DARKNESS);
        registerModule(MENU_BLUR);
        registerModule(DARK_THEME);
        registerModule(DARK_THEME_TINT);
        registerModule(HUD_BARS);
        registerModule(HEART_COLOR);
        registerModule(HARDCORE_HEARTS);
        registerModule(XP_BAR_COLOR);
        registerModule(MOB_HEALTH);
        registerModule(SPAWN_DISPLAY);
        registerModule(SATURATION_DISPLAY);
        registerModule(NAMETAG_WALLS);
        registerModule(MOB_NAMETAGS);
        registerModule(SHOW_UNSUPPORTED);
//#if MC >= b1.0
        registerModule(STATS_SCREEN);
//#endif
        registerModule(MUSIC_FREQUENCY);
        registerModule(MUSIC_PITCH);
        registerModule(MUSIC_ORDER);
        registerModule(MUSIC_SOUND_TEST);
        registerModule(MUSIC_0X10C);
        registerModule(MUSIC_DISCS);
        registerModule(MUSIC_ALBUM_ONLY);
        registerModule(MUSIC_NETHER);
        registerModule(MUSIC_END);
        registerModule(RENDER_CRASH_GUARD);
        registerModule(INTEGRATED_SERVER);
//#if MC >= 1.7
        registerModule(LOG4J_FIX);
//#endif
    }

    /**
     * Marks the modules that change nothing in this Minecraft version (unavailableBecause): they never run, and the
     * settings screen lists them, grayed out, only while Show Unsupported Features is on. The textures were compared
     * with each version's own terrain.png: an option whose tiles the version already has would switch between two
     * identical pictures.
     */
    private static void markUnsupported()
    {
//#if MC < 1.0
        RENDER_CRASH_GUARD.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no endermen (they came with Beta 1.8), whose held blocks are what this guards against, so this is off.");
        MOB_SPAWNER_TEXTURE.unavailableBecause(alreadyLooksLikeThis("mob spawner"));
        GRAVEL_TEXTURE.unavailableBecause(alreadyLooksLikeThis("gravel"));
//#if MC < a1.2
        GRASS_TEXTURE.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " doesn't color grass by biome (that came with Alpha 1.2), so Beta's gray grass top would stay gray.");
        GLOWSTONE_TEXTURE.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no glowstone (it came with Alpha 1.2), so this is off.");
//#else
        GRASS_TEXTURE.unavailableBecause(alreadyLooksLikeThis("grass"));
        GLOWSTONE_TEXTURE.unavailableBecause(alreadyLooksLikeThis("glowstone"));
//#endif
//#endif
//#if MC < b1.0
        // Alpha's iron, gold and diamond blocks are the Beta 1.1 tiles Legacy Storage Blocks draws.
        STORAGE_BLOCKS.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s storage blocks already have these textures (Beta 1.2 changed them), so this changes nothing.");
        WOOL_TEXTURE.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no colored wool (it came with Beta 1.2), so this is off.");
//#elif MC < 1.2.4
        WOOL_TEXTURE.unavailableBecause(alreadyLooksLikeThis("colored wool"));
//#endif
//#if MC < b1.7
        // Beta 1.7 changed the brick and cobblestone tiles: Alpha and Beta 1.6.6 have the ones these options bring back.
        BRICKS_TEXTURE.unavailableBecause(alreadyLooksLikeThis("bricks"));
        COBBLESTONE_TEXTURE.unavailableBecause(alreadyLooksLikeThis("cobblestone"));
//#endif
//#if MC >= 1.8
        MULTICORE_CHUNKS.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " builds chunks on worker threads of its own (it came with 1.8), so this has nothing to do.");
        OPTIFINE_RENDER_FIX.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + "'s integrated server sends chunks out to your whole render distance itself (up to 32 chunks), so this has nothing to do.");
        SIGN_TICKING.unavailableBecause("Signs don't tick in Minecraft " + KirEdition.MC_VERSION + " (only tile entities that need it do, from 1.8), so this has nothing to skip.");
        ITEMS_3D.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " draws dropped items as 3D models itself, with Fast graphics too, so this changes nothing.");
//#endif
    }

    /** The reason for a texture option whose tiles this version already has. */
    private static String alreadyLooksLikeThis(String what)
    {
        return "Minecraft " + KirEdition.MC_VERSION + "'s " + what + " already looks like this, so this changes nothing.";
    }

    /** Kirmod's own version; omnimcp.json reads it from here for the file name. */
    public static final String KIRMOD_VERSION = "1.40";

    public String getVersion()
    {
        return KIRMOD_VERSION + " for " + KirEdition.MC_VERSION;
    }

    public String getPriorities()
    {
        return "after:mod_CommandLib";
    }

    public void load()
    {
        loadConfig();
        loaded = true;

        // Plugins registered before Kirmod loaded: whether the player switched them off (1.41).
        for (int var2 = 0; var2 < plugins.size(); ++var2)
        {
            loadPluginState((KirPlugin)plugins.get(var2));
        }

        Iterator var1 = modules.iterator();

        while (var1.hasNext())
        {
            startModule((KirModule)var1.next());
        }

        KirTextures.install();

        // Writes the defaults, including the KEY.enabled switches, on first start.
        saveConfig();
        if (!KirEdition.LITE)
        {
            KirSkins.load();
            KirCapes.load();
        }

        setInGameHook(this, true, false);
        setInGUIHook(this, true, false);

        instance = this;

        for (int var2 = 0; var2 < KEYS.size(); ++var2)
        {
            registerKeyWithModLoader((KeyBinding)KEYS.get(var2));
        }

        KEYS.clear();

        registerMainCommand();
//#if MC >= b1.0
        KirRename.registerCommands();
//#endif

        if (!KirEdition.LITE)
        {
            KirCapes.registerCommand();
            KirSkins.registerCommand();
        }

        if (KirEdition.TEXTURE_PACKS)
        {
            KirTexturePacks.registerCommand();
        }
    }

    /**
     * Called by ModLoader at startup and whenever the texture pack changes: the block texture modules' part
     * (KirTextures, which differs before and after Minecraft 1.5), the frame hook and the dark menus.
     */
    public void registerAnimation(Minecraft mc)
    {
        KirTextures.registerAnimations(mc);
        KirFrameHook.install(mc);

        // The earliest point the menus can be darkened at startup, and again after a pack change (1.37).
        KirDarkMenus.reapply(mc);
    }

    /**
     * Module keys are not handled here: KirHotkey.poll watches them every frame. ModLoader would only send
     * Kirmod the keys registered while Kirmod itself was loading (under Forge), not a plugin's.
     */
    public void keyboardEvent(KeyBinding key)
    {
    }

    /** Draws the player's own entity with KirSkins' renderer, which handles 64x64 skins (players' renderers from 1.8). */
    public void addRenderer(Map renderers)
    {
//#if MC < 1.8
        renderers.put(KirCompat.localPlayerClass(), new KirSkins.PlayerRenderer());
//#else
        KirSkins.installRenderers();
//#endif
    }

    public boolean onTickInGame(float partialTicks, Minecraft mc)
    {
        KirFrameHook.install(mc);
        KirTextures.tick(mc);

        // ModLoader runs this after the frame is drawn; with the frame hook in place beforeFrame does the work.
        if (!KirFrameHook.isActive(mc))
        {
            frame(mc);
        }

        // After the frame is drawn, so the backup icon shows over the game and other screens (1.38).
        if (AUTO_BACKUP.isEnabled())
        {
            try
            {
                KirBackupHud.drawHud(mc);
            }
            catch (Throwable var4)
            {
                ;
            }
        }

        // The modern debug screen lines the version lacks, over its own (KirF3Info).
        try
        {
            KirF3Info.draw(mc);
        }
        catch (Throwable var5)
        {
            ;
        }

        return true;
    }

    public boolean onTickInGUI(float partialTicks, Minecraft mc, GuiScreen screen)
    {
        KirFrameHook.install(mc);
        KirTextures.tick(mc);
        swapOptionsScreen(mc);

        // onTickInGame already did it this frame if the player is in a world. From 1.5 ModLoader also calls
        // this at the main menu, where there is no player.
        if (!KirFrameHook.isActive(mc) && mc.thePlayer != null && mc.thePlayer.worldObj == null)
        {
            frame(mc);
        }

        return true;
    }

    /**
     * 20 times a second, at the main menu too (from KirTextures: before 1.5 an animation ticks it, from 1.5
     * ModLoader's hooks): the texture pack hook, the dark menus, and the music player while there is no world.
     */
    static void menuTick(Minecraft mc)
    {
        try
        {
            KirTexturePacks.update(mc);
            KirLocalGame.install(mc);
            KirHotkey.applyPluginStates(mc);

            // Where the frame hook is missing, this is what adds the Kirmod button at the main menu.
            swapOptionsScreen(mc);

            // Keeps the menus dark, also at the main menu where mod_Kirmod's hooks don't run (1.37).
            KirDarkMenus.tick(mc);

            // In a world mod_Kirmod's tick runs the music player; at the main menu only this does (1.36). The same
            // for the stats journal and check (1.40): before 1.7 the stats are there at the main menu too.
            if (mc.theWorld == null)
            {
                KirMusic.update(mc);
//#if MC >= b1.0

                if (STATS_BACKUP.enabled)
                {
                    STATS_BACKUP.update(mc);
                }
//#endif
            }
        }
        catch (Throwable var2)
        {
            KirUtil.log("Menu tick failed", var2);
        }
    }

    /**
     * Every frame right before it is drawn (KirFrameHook, 1.37), at the main menu too: screens swapped or
     * textures changed here are already in the frame, so nothing flickers for a frame.
     */
    static void beforeFrame(Minecraft mc)
    {
        // At the main menu too: there is no player there, so frame() doesn't run.
        swapOptionsScreen(mc);

        if (mc.thePlayer != null)
        {
            frame(mc);
        }

        if (DARK_THEME.enabled)
        {
            KirDarkMenus.update(mc);
        }
    }

    /**
     * Swaps an open vanilla options screen for GuiKirmodOptions (its Kirmod... button), with or without a world, and
     * vanilla's stats screen for Kirmod's (GuiKirmodStats, 1.40) while Statistics Screen is Modern.
     */
    static void swapOptionsScreen(Minecraft mc)
    {
        if (mc.currentScreen != null && mc.currentScreen.getClass() == GuiOptions.class)
        {
            GuiKirmodOptions.replace(mc, (GuiOptions)mc.currentScreen);
        }

//#if MC >= b1.0
        GuiKirmodStats.swap(mc);
//#endif
    }

    /** The per-frame work while a player exists: from beforeFrame, or from ModLoader's hooks without it. */
    private static void frame(Minecraft mc)
    {
        // Commands run while GuiChat is still open and GuiChat closes itself afterwards, so the
        // settings screen is opened once the chat is gone.
        if (screenToOpen != null && mc.currentScreen == null)
        {
            mc.displayGuiScreen(screenToOpen);
            screenToOpen = null;
        }

        swapOptionsScreen(mc);

        // Keys of plugins switched off stay unbound, also ones registered or rebound since (1.41).
        KirHotkey.applyPluginStates(mc);

        // Only keeps track of held keys while a screen is open; a key held as a screen closes doesn't fire.
        KirHotkey.poll(mc);
        KirF3Keybinds.update(mc);
        updateModules(mc);
    }

    private static void updateModules(Minecraft mc)
    {
        Iterator var1 = modules.iterator();

        while (var1.hasNext())
        {
            KirModule var2 = (KirModule)var1.next();

            if (var2.isEnabled() && var2.getMissingReason() == null)
            {
                var2.update(mc);
            }
        }

        KirHud.install(mc);
        KirInteraction.showClientMessages(mc);

        if (!KirEdition.LITE)
        {
            KirCapes.update(mc);
            KirSkins.update(mc);
        }

        KirTexturePacks.update(mc);

        try
        {
            KirMusic.update(mc);
        }
        catch (Throwable var3)
        {
            KirUtil.log("Music player failed", var3);
        }
    }

    /** Whether load() has run (Kirmod.cfg is read). */
    static boolean isLoaded()
    {
        return loaded;
    }

    /** Opens a screen once chat is closed; for commands, which run while GuiChat is still open. */
    static void openScreenNextTick(GuiScreen screen)
    {
        screenToOpen = screen;
    }

    /* ------------------------------------------------------------------ Modules */

    /**
     * Adds a module. Modules registered before Kirmod loads are started from load(); ones registered
     * later (from another mod's load(), say) are started straight away.
     */
    public static void registerModule(KirModule module)
    {
        registerModule(KirPlugin.KIRMOD, module);
    }

    /** Adds a module to a plugin's section of the sidebar (see KirPlugin); registers the plugin if needed. */
    public static void registerModule(KirPlugin plugin, KirModule module)
    {
        if (findModule(module.getKey()) != null)
        {
            KirUtil.log("Module '" + module.getKey() + "' registered twice, ignoring the second one", (Throwable)null);
            return;
        }

        registerPlugin(plugin);
        module.plugin = plugin;
        modules.add(module);

        if (loaded)
        {
            startModule(module);
            saveConfig();
        }
    }

    /** Adds a plugin's section to the sidebar, below the ones already there. Registering it again does nothing. */
    public static void registerPlugin(KirPlugin plugin)
    {
        if (!plugins.contains(plugin))
        {
            plugins.add(plugin);
            KirUtil.log("Plugin " + plugin.getName() + " " + plugin.getVersion() + " registered", (Throwable)null);

            if (loaded)
            {
                loadPluginState(plugin);
            }
        }
    }

    /** Reads whether the player switched a plugin off (plugin.NAME.enabled in Kirmod.cfg). */
    private static void loadPluginState(KirPlugin plugin)
    {
        if (plugin.canBeDisabled())
        {
            plugin.active = !"false".equalsIgnoreCase(config.getProperty(plugin.getConfigKey(), "true").trim());

            if (!plugin.active)
            {
                KirUtil.log("Plugin " + plugin.getName() + " is switched off in Kirmod's Plugins tab", (Throwable)null);
            }
        }
    }

    /** Whether any plugin besides Kirmod itself is registered: the settings screen then has the Plugins tab (1.41). */
    public static boolean hasPlugins()
    {
        return plugins.size() > 1;
    }

    /** Whether a plugin is switched on (see KirPlugin.isActive). New in Kirmod 1.41. */
    public static boolean isPluginActive(KirPlugin plugin)
    {
        return plugin.active;
    }

    /**
     * Switches a plugin off or on while the game runs (Kirmod's Plugins tab, 1.41) and saves the choice: its modules
     * stop or start running, its sidebar section and keys go or come back, and KirPlugin.onActiveChanged is called.
     * Kirmod itself can't be switched off.
     */
    public static void setPluginActive(KirPlugin plugin, boolean active)
    {
        if (!plugin.canBeDisabled() || plugin.active == active)
        {
            return;
        }

        KirUtil.log("Plugin " + plugin.getName() + " switched " + (active ? "on" : "off"), (Throwable)null);
        Minecraft var2 = ModLoader.getMinecraftInstance();

        // Its keys: unbound after the plugin hears it is off (so it can still save them), bound again before it hears it is on.
        if (active)
        {
            plugin.active = true;
            KirHotkey.applyPluginStates(var2);
        }

        try
        {
            plugin.onActiveChanged(active);
        }
        catch (Throwable var3)
        {
            KirUtil.log("Plugin " + plugin.getName() + " failed when switched " + (active ? "on" : "off"), var3);
        }

        if (!active)
        {
            plugin.active = false;
            KirHotkey.applyPluginStates(var2);
        }

        setSetting(plugin.getConfigKey(), String.valueOf(active));
    }

    /** Every registered plugin, Kirmod first, in sidebar order. */
    public static List getPlugins()
    {
        return Collections.unmodifiableList(plugins);
    }

    /**
     * Adds a key to Options > Controls and to the Hotkeys panel that switches module to its next value and
     * says so in chat, while no screen is open. A module switched off in the config gets no key. Kirmod
     * watches the key itself (KirHotkey.poll), so it works under ModLoader and Forge alike.
     */
    public static void registerModuleKey(KeyBinding key, KirModule module)
    {
        KirHotkey.addModuleKey(key, module);

        if (!module.enabled || !modules.contains(module))
        {
            return;
        }

        if (instance != null)
        {
            registerKeyWithModLoader(key);
        }
        else
        {
            KEYS.add(key);
        }
    }

    /**
     * Lists a key the plugin's own mod registered (ModLoader.registerKey) and handles in Kirmod's Hotkeys
     * panel, where it can be seen and rebound. Kirmod does nothing when it is pressed. group (or null) puts
     * it in a labelled group under the plugin's name; description is its tooltip. New in Kirmod 1.28.
     */
    public static void registerPluginKey(KirPlugin plugin, String group, KeyBinding key, String description)
    {
        registerPluginKey(plugin, group, key, description, 0);
    }

    /**
     * The same for a key pressed while another is held (modifier, an LWJGL key code), such as Debug Overlays'
     * F3 + G. The panel shows it as "F3 + G" and rebinds only the second key. It clashes only with other combos
     * on the same keys, and while the modifier is held, Kirmod's module keys on the same key don't fire. Such a
     * key is usually not one of the game's KeyBindings (not in Controls), so the plugin saves it itself. New in
     * Kirmod 1.31.
     */
    public static void registerPluginKey(KirPlugin plugin, String group, KeyBinding key, String description, int modifier)
    {
        registerPlugin(plugin);
        KirHotkey.addPluginKey(plugin, group, key, description, modifier);
    }

    /**
     * A key Kirmod handles itself (not a module's): listed in the Hotkeys panel under Kirmod, in group, and in
     * Options > Controls. New in Kirmod 1.39, for Inventory Tweaks' sort key.
     */
    static void registerOwnKey(String group, KeyBinding key, String description)
    {
        KirHotkey.addPluginKey(KirPlugin.KIRMOD, group, key, description, 0);

        if (instance != null)
        {
            registerKeyWithModLoader(key);
        }
        else
        {
            KEYS.add(key);
        }
    }

    /**
     * Only so the key is in Options > Controls and options.txt: under Forge its key events go to whichever
     * mod is loading now, and Kirmod's own keyboardEvent ignores them either way.
     */
    private static void registerKeyWithModLoader(KeyBinding key)
    {
        registerKey(instance, key, false);
    }

    /** Reads the module's config entries, then installs it and registers its command if it is enabled. */
    private static void startModule(KirModule module)
    {
        module.enabled = !"false".equalsIgnoreCase(config.getProperty(module.getKey() + ".enabled", "true").trim());
        String var1 = config.getProperty(module.getKey());

        if (var1 != null)
        {
            module.loadValue(module.findValue(var1));
        }

        if (!module.enabled)
        {
            KirUtil.log(module.getTitle() + " is switched off in " + CONFIG_FILE_NAME, (Throwable)null);
            return;
        }

        // A module for something this Minecraft version doesn't have keeps its setting but never runs.
        if (module.getMissingReason() != null)
        {
            return;
        }

        try
        {
            module.install();
        }
        catch (Throwable var3)
        {
            KirUtil.log("Could not install " + module.getTitle(), var3);
        }

        if (module.getCommandName() != null)
        {
            registerModuleCommand(module);
        }
    }

    /** Every registered module, enabled or not, in button order. */
    public static List getModules()
    {
        return Collections.unmodifiableList(modules);
    }

    /** The modules shown in the settings screen. */
    public static List getEnabledModules()
    {
        ArrayList var0 = new ArrayList();
        Iterator var1 = modules.iterator();

        while (var1.hasNext())
        {
            KirModule var2 = (KirModule)var1.next();

            if (var2.enabled)
            {
                var0.add(var2);
            }
        }

        return var0;
    }

    /** The enabled modules of one of Kirmod's own categories (null for the main screen), in button order. */
    public static List getEnabledModules(String category)
    {
        return getEnabledModules(KirPlugin.KIRMOD, category);
    }

    /**
     * Whether the settings screens list a module: an enabled one that works in this game (KirModule.isSupported), or
     * any enabled one while Show Unsupported Features is on (grayed out then).
     */
    public static boolean isShown(KirModule module)
    {
        return module.enabled && module.plugin.active && (module.isSupported() || SHOW_UNSUPPORTED.showsUnsupported());
    }

    /** The modules of one of a plugin's categories the settings screen lists (isShown), in button order. */
    public static List getEnabledModules(KirPlugin plugin, String category)
    {
        ArrayList var1 = new ArrayList();
        Iterator var2 = getEnabledModules().iterator();

        while (var2.hasNext())
        {
            KirModule var3 = (KirModule)var2.next();

            if (var3.plugin == plugin && isShown(var3) && (category == null ? var3.getCategory() == null : category.equals(var3.getCategory())))
            {
                var1.add(var3);
            }
        }

        return var1;
    }

    /**
     * The categories with a button on the screen of category parent (null for the main screen): those
     * with at least one listed module (isShown) in them or in a category under them, in order of their first
     * module. A category whose every module is unsupported is left out while Show Unsupported Features is off.
     */
    public static List getCategories(String parent)
    {
        return getCategories(KirPlugin.KIRMOD, parent);
    }

    /** Like getCategories(String), for one plugin's section of the sidebar. */
    public static List getCategories(KirPlugin plugin, String parent)
    {
        ArrayList var1 = new ArrayList();
        Iterator var2 = getEnabledModules().iterator();

        while (var2.hasNext())
        {
            KirModule var6 = (KirModule)var2.next();

            if (var6.plugin != plugin || !isShown(var6))
            {
                continue;
            }

            String var3 = var6.getCategory();

            // The Music screen has these (1.36), not the settings screen.
            if (KirModule.CATEGORY_MUSIC.equals(var3))
            {
                continue;
            }

            // Walks up from the module's category: the top one for the sidebar, else the one right under parent.
            String var5 = null;
            String var4 = var3;
            int var7 = 0;

            while (var4 != null && var7++ < 16)
            {
                String var8 = plugin.getParentCategory(var4);

                if (parent == null ? var8 == null : parent.equals(var8))
                {
                    var5 = var4;
                    break;
                }

                var4 = var8;
            }

            if (var5 != null && !var1.contains(var5))
            {
                var1.add(var5);
            }
        }

        return var1;
    }

    /** Finds a module by key or title, ignoring case, spaces and punctuation. Returns null if unknown. */
    public static KirModule findModule(String name)
    {
        Iterator var1 = modules.iterator();

        while (var1.hasNext())
        {
            KirModule var2 = (KirModule)var1.next();

            if (var2.matches(name))
            {
                return var2;
            }
        }

        return null;
    }

    /** The registered module with this exact config key (from any plugin), or null. Cheap enough per frame. */
    public static KirModule getModule(String key)
    {
        for (int var1 = 0; var1 < modules.size(); ++var1)
        {
            KirModule var2 = (KirModule)modules.get(var1);

            if (var2.getKey().equals(key))
            {
                return var2;
            }
        }

        return null;
    }

    /* ------------------------------------------------------------------ Server hooks for modules */

    /** Runs every enabled module's onServerWorldTick; from KirWorldHook, on the server thread. */
    static void tickServerWorld(World world)
    {
        for (int var1 = 0; var1 < modules.size(); ++var1)
        {
            KirModule var2 = (KirModule)modules.get(var1);

            if (var2.isEnabled())
            {
                try
                {
                    var2.onServerWorldTick(world);
                }
                catch (RuntimeException var4)
                {
                    KirUtil.log(var2.getTitle() + " failed in the world tick", var4);
                }
            }
        }
    }

    /** Runs every enabled module's onServerWorldTickEnd; from KirWorldHook, on the server thread. */
    static void tickServerWorldEnd(World world)
    {
        for (int var1 = 0; var1 < modules.size(); ++var1)
        {
            KirModule var2 = (KirModule)modules.get(var1);

            if (var2.isEnabled())
            {
                try
                {
                    var2.onServerWorldTickEnd(world);
                }
                catch (RuntimeException var4)
                {
                    KirUtil.log(var2.getTitle() + " failed in the world tick", var4);
                }
            }
        }
    }

    /** Whether any enabled module wants onServerPlayerTick. */
    /** Whether an enabled module wants this right-click to use the item instead of activating the block (KirModule.usesItemInsteadOfActivating). */
    public static boolean usesItemInsteadOfActivating(EntityPlayer player, ItemStack stack)
    {
        for (int var2 = 0; var2 < modules.size(); ++var2)
        {
            KirModule var3 = (KirModule)modules.get(var2);

            if (var3.isEnabled() && var3.usesItemInsteadOfActivating(player, stack))
            {
                return true;
            }
        }

        return false;
    }

    /** Whether an enabled module keeps the player's inventory crafting grid as storage (KirModule.keepsCraftingGrid). */
    public static boolean keepsCraftingGrid(EntityPlayer player)
    {
        for (int var1 = 0; var1 < modules.size(); ++var1)
        {
            KirModule var2 = (KirModule)modules.get(var1);

            try
            {
                if (var2.isEnabled() && var2.keepsCraftingGrid(player))
                {
                    return true;
                }
            }
            catch (RuntimeException var3)
            {
                KirUtil.log(var2.getTitle() + " failed answering about the crafting grid", var3);
            }
        }

        return false;
    }

    /** Asks the enabled modules about a right-click on a block (KirModule.onRightClickBlock); true if one dealt with it. */
    static boolean handleRightClickBlock(Minecraft mc, EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side)
    {
        for (int var8 = 0; var8 < modules.size(); ++var8)
        {
            KirModule var9 = (KirModule)modules.get(var8);

            if (var9.isEnabled() && var9.onRightClickBlock(mc, player, world, stack, x, y, z, side))
            {
                return true;
            }
        }

        return false;
    }

    /** Lets the enabled modules add to the host player's saved data (KirModule.onSaveHostPlayer). */
    static void saveHostPlayer(EntityPlayer player, NBTTagCompound tag)
    {
        for (int var2 = 0; var2 < modules.size(); ++var2)
        {
            KirModule var3 = (KirModule)modules.get(var2);

            if (var3.isEnabled())
            {
                try
                {
                    var3.onSaveHostPlayer(player, tag);
                }
                catch (RuntimeException var5)
                {
                    KirUtil.log(var3.getTitle() + " failed saving the player", var5);
                }
            }
        }
    }

    /** Whether an enabled module draws on the HUD now (KirModule.drawsHud), so KirHud is needed. */
    static boolean drawsHud()
    {
        for (int var0 = 0; var0 < modules.size(); ++var0)
        {
            KirModule var1 = (KirModule)modules.get(var0);

            if (var1.isEnabled() && var1.isSupported() && var1.drawsHud())
            {
                return true;
            }
        }

        return false;
    }

    /** Lets the enabled modules draw over the HUD (KirModule.drawHud); from KirHud. */
    static void drawHud(Minecraft mc, int width, int height, float partialTicks)
    {
        for (int var4 = 0; var4 < modules.size(); ++var4)
        {
            KirModule var5 = (KirModule)modules.get(var4);

            if (var5.isEnabled() && var5.isSupported() && var5.drawsHud())
            {
                var5.drawHud(mc, width, height, partialTicks);
            }
        }
    }

    static boolean hasServerPlayerTicks()
    {
        for (int var0 = 0; var0 < modules.size(); ++var0)
        {
            KirModule var1 = (KirModule)modules.get(var0);

            if (var1.isEnabled() && var1.hasServerPlayerTick())
            {
                return true;
            }
        }

        return false;
    }

    /** True while a module's onWindowClick runs; its own clicks then go straight through. */
    private static boolean inWindowClick = false;

    /**
     * Asks the enabled modules about an inventory click (KirModule.onWindowClick); true if one did it. mode is
     * the click's KirCompat.CLICK_* mode. Only plain clicks and shift-clicks go to the modules: the other modes
     * of 1.4 and later (hotbar keys, middle click, Q, and 1.5's drag and double-click) go straight to vanilla.
     */
    static boolean handleWindowClick(Minecraft mc, int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        if (inWindowClick || mode != KirCompat.CLICK_PICKUP && mode != KirCompat.CLICK_SHIFT)
        {
            return false;
        }

        boolean shift = mode == KirCompat.CLICK_SHIFT;

        inWindowClick = true;

        try
        {
            for (int var6 = 0; var6 < modules.size(); ++var6)
            {
                KirModule var7 = (KirModule)modules.get(var6);

                if (var7.isEnabled() && var7.onWindowClick(mc, windowId, slot, button, shift, player))
                {
                    return true;
                }
            }
        }
        catch (RuntimeException var8)
        {
            KirUtil.log("An inventory click hook failed", var8);
        }
        finally
        {
            inWindowClick = false;
        }

        return false;
    }

    /**
     * An inventory click past every module's click hook (1.39): for clicks a module or Inventory Tweaks makes
     * itself, which Drag Click or Mass Shift-Click must not take for the player's own.
     */
    static ItemStack windowClickDirect(Minecraft mc, int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        boolean var6 = inWindowClick;
        inWindowClick = true;

        try
        {
//#if MC < b1.0
            return null;
//#else
            return KirCompat.windowClick(mc.playerController, windowId, slot, button, mode, player);
//#endif
        }
        finally
        {
            inWindowClick = var6;
        }
    }

    /** Runs onServerPlayerTick of the enabled modules that want it, for the host player. */
    static void tickServerPlayer(EntityPlayer player)
    {
        for (int var1 = 0; var1 < modules.size(); ++var1)
        {
            KirModule var2 = (KirModule)modules.get(var1);

            if (var2.isEnabled() && var2.hasServerPlayerTick())
            {
                var2.onServerPlayerTick(player);
            }
        }
    }

    public static void resetAll()
    {
        Iterator var0 = getEnabledModules().iterator();

        while (var0.hasNext())
        {
            ((KirModule)var0.next()).resetValue();
        }
    }

    /* ------------------------------------------------------------------ Options screen */

    /** The vanilla options screen plus a "Kirmod..." button in the free slot next to Snooper Settings. */
    public static class GuiKirmodOptions extends GuiOptions
    {
        private static final java.lang.reflect.Field fieldParent = KirCompat.optionsParentField();

        public GuiKirmodOptions(GuiScreen par1GuiScreen, GameSettings par2GameSettings)
        {
            super(par1GuiScreen, par2GameSettings);
        }

        /** Swaps an open vanilla options screen for this one, keeping the screen it returns to. */
        static void replace(Minecraft mc, GuiOptions screen)
        {
            if (fieldParent != null)
            {
                try
                {
                    mc.displayGuiScreen(new GuiKirmodOptions((GuiScreen)fieldParent.get(screen), mc.gameSettings));
                }
                catch (Exception var3)
                {
                    KirUtil.log("Could not add the Kirmod button to the options screen", var3);
                }
            }
        }

        /** The Kirmod button's id: not one of vanilla's (1.6's Resource Packs button is 105). */
        private static final int BUTTON_ID = 4105;

        public void initGui()
        {
            super.initGui();
            int[] var1 = KirCompat.optionsButtonPosition(this.width, this.height);
            List var2 = KirCompat.buttons(this);

            // Before 1.3 the screen is one centred column with no free slot: a full-width vanilla button in the
            // Kirmod button's place is narrowed into the other half of its row, mirroring the Kirmod button.
            int var9 = this.width / 2 * 2 - var1[0] - 150;

            for (int var3 = 0; var3 < var2.size(); ++var3)
            {
                GuiButton var4 = (GuiButton)var2.get(var3);
                int var5 = KirCompat.buttonX(var4);
                int var6 = KirCompat.buttonY(var4);
                int var7 = KirCompat.buttonWidth(var4);

                if (var7 > 150 && var5 < var1[0] + 150 && var5 + var7 > var1[0] && var6 < var1[1] + 20 && var6 + KirCompat.buttonHeight(var4) > var1[1])
                {
                    GuiButton var8 = new GuiButton(var4.id, var9, var6, 150, 20, var4.displayString);
                    var8.enabled = var4.enabled;
                    var2.set(var3, var8);
                }
            }

            var2.add(new GuiButton(BUTTON_ID, var1[0], var1[1], 150, 20, "Kirmod..."));
        }

        protected void actionPerformed(GuiButton par1GuiButton)
        {
            if (par1GuiButton.enabled && par1GuiButton.id == BUTTON_ID)
            {
                this.mc.gameSettings.saveOptions();
                this.mc.displayGuiScreen(new GuiKirmod(this));
            }
            else
            {
//#if MC < 1.8
                super.actionPerformed(par1GuiButton);
//#else
                try
                {
                    super.actionPerformed(par1GuiButton);
                }
                catch (java.io.IOException var3)
                {
                    throw new RuntimeException(var3);
                }
//#endif
            }
        }
    }

    /* ------------------------------------------------------------------ Config */

    private static File getConfigFile()
    {
        return new File(KirCompat.gameDir(), "config/" + CONFIG_FILE_NAME);
    }

    private static void loadConfig()
    {
        File var0 = getConfigFile();

        if (!var0.exists())
        {
            return;
        }

        try
        {
            FileInputStream var1 = new FileInputStream(var0);

            try
            {
                config.load(var1);
            }
            finally
            {
                var1.close();
            }
        }
        catch (IOException var6)
        {
            KirUtil.log("Could not read " + var0, var6);
        }
    }

    /** A Kirmod.cfg entry that isn't a module value, such as the chosen cape. */
    public static String getSetting(String key, String defaultValue)
    {
        return config.getProperty(key, defaultValue);
    }

    /** Sets a Kirmod.cfg entry that isn't a module value, without saving yet (the next saveConfig() writes it). */
    public static void setSettingQuietly(String key, String value)
    {
        config.setProperty(key, value);
    }

    /** Removes a Kirmod.cfg entry that isn't a module value, without saving yet. */
    static void removeSettingQuietly(String key)
    {
        config.remove(key);
    }

    /** Sets and saves a Kirmod.cfg entry that isn't a module value. */
    public static void setSetting(String key, String value)
    {
        config.setProperty(key, value);
        saveConfig();
    }

    /** Writes every module's value and enabled switch. Entries of modules not loaded right now are kept. */
    public static void saveConfig()
    {
        if (!loaded)
        {
            return;
        }

        Iterator var0 = modules.iterator();

        while (var0.hasNext())
        {
            KirModule var1 = (KirModule)var0.next();
            config.setProperty(var1.getKey(), var1.getValueName());
            config.setProperty(var1.getKey() + ".enabled", String.valueOf(var1.enabled));
        }

        File var2 = getConfigFile();

        try
        {
            var2.getParentFile().mkdirs();
            FileOutputStream var3 = new FileOutputStream(var2);

            try
            {
                config.store(var3, "Kirmod settings. KEY.enabled=false switches a module off completely (takes effect on restart).");
            }
            finally
            {
                var3.close();
            }
        }
        catch (IOException var8)
        {
            KirUtil.log("Could not write " + var2, var8);
        }
    }

    /* ------------------------------------------------------------------ Commands */

    private static void registerMainCommand()
    {
        mod_CommandLib.registerCommand(new ClientCommand("kirmod", "[gui | list | get <option> | set <option> <value> | reset [option]]", "Kirmod settings", "km")
        {
            public void execute(String[] args)
            {
                String var2 = args.length > 0 ? args[0].toLowerCase() : "list";

                if (var2.equals("gui"))
                {
                    mod_Kirmod.openScreenNextTick(new GuiKirmod((GuiScreen)null));
                }
                else if (var2.equals("list"))
                {
                    this.reply("§eKirmod settings:");
                    Iterator var3 = mod_Kirmod.modules.iterator();

                    while (var3.hasNext())
                    {
                        KirModule var4 = (KirModule)var3.next();
                        this.reply(var4.getKey() + ": " + (var4.enabled ? "§a" + var4.getValueName() : "§8switched off in " + CONFIG_FILE_NAME));
                    }
                }
                else if (var2.equals("get") && args.length == 2)
                {
                    showOption(this, parseModule(args[1]));
                }
                else if (var2.equals("set") && args.length >= 3)
                {
                    setFromArgs(this, parseModule(args[1]), args, 2);
                }
                else if (var2.equals("reset") && args.length <= 2)
                {
                    if (args.length == 2)
                    {
                        KirModule var5 = parseModule(args[1]);
                        var5.resetValue();
                        this.reply(var5.getDisplayString());
                    }
                    else
                    {
                        resetAll();
                        this.reply("All Kirmod settings reset to their defaults.");
                    }
                }
                else
                {
                    this.failUsage();
                }
            }
        });
    }

    /** One command per module: no argument shows it, an argument sets it. */
    private static void registerModuleCommand(final KirModule module)
    {
        mod_CommandLib.registerCommand(new ClientCommand(module.getCommandName(), "[value]", "Shows or sets " + module.getTitle(), module.getCommandAliases())
        {
            public void execute(String[] args)
            {
                if (!module.plugin.active)
                {
                    throw new ClientCommandException(module.getTitle() + " belongs to " + module.plugin.getName() + ", which is switched off in Kirmod's Plugins tab.");
                }

                if (args.length == 0)
                {
                    showOption(this, module);
                }
                else
                {
                    setFromArgs(this, module, args, 0);
                }
            }
        });
    }

    private static KirModule parseModule(String name)
    {
        KirModule var1 = findModule(name);

        if (var1 != null && var1.enabled && !var1.plugin.active)
        {
            throw new ClientCommandException(var1.getTitle() + " belongs to " + var1.plugin.getName() + ", which is switched off in Kirmod's Plugins tab.");
        }

        if (var1 == null || !var1.enabled)
        {
            StringBuilder var2 = new StringBuilder();
            Iterator var3 = getEnabledModules().iterator();

            while (var3.hasNext())
            {
                var2.append(var2.length() > 0 ? ", " : "").append(((KirModule)var3.next()).getKey());
            }

            throw new ClientCommandException((var1 == null ? "Unknown option '" + name + "'" : var1.getTitle() + " is switched off in " + CONFIG_FILE_NAME) + ". Options: " + var2);
        }

        return var1;
    }

    /** Sets a module from args[from..], joined with spaces so multi-word values like biome names work. */
    private static void setFromArgs(ClientCommand command, KirModule module, String[] args, int from)
    {
        StringBuilder var4 = new StringBuilder();

        for (int var5 = from; var5 < args.length; ++var5)
        {
            var4.append(var5 > from ? " " : "").append(args[var5]);
        }

        int var6 = module.findValue(var4.toString());

        if (var6 < 0)
        {
            throw new ClientCommandException("Unknown value '" + var4 + "' for " + module.getTitle() + ". Values: " + joinValues(module));
        }

        module.setValue(var6);
        command.reply(module.getDisplayString());
    }

    private static void showOption(ClientCommand command, KirModule module)
    {
        command.reply(module.getDisplayString());
        command.reply("§7Values: " + joinValues(module));
    }

    private static String joinValues(KirModule module)
    {
        String[] var1 = module.getValueNames();
        StringBuilder var2 = new StringBuilder();

        for (int var3 = 0; var3 < var1.length; ++var3)
        {
            var2.append(var3 > 0 ? ", " : "").append(var1[var3]);
        }

        return var2.toString();
    }
}
