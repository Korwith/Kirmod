package net.minecraft.src;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
//#if MC < 1.6
import java.util.Iterator;
//#endif
//#if MC >= 1.6
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.Set;
//#endif

/**
 * Texture packs from Minecraft 1.5: the built-in Console Edition packs and Kirmod's Texture Packs screen
 * (GuiKirmodTexturePacks, in place of vanilla's). The bundled packs are 1.3/1.4 packs (terrain.png and gui/items.png
 * atlases), so each is a BuiltinPack that serves them in the version's layout through KirLegacyPack, and the default
 * textures for anything the pack hasn't got. 1.5 draws HD packs and their animations itself.
 *
 * 1.5 texture packs are folders of single images (textures/blocks/stone.png). Vanilla's TexturePackList only knows the
 * packs in .minecraft/texturepacks/, so it can't find a built-in pack when it rescans the folder (at startup, or when
 * vanilla's screen opens) and falls back to the default pack. The chosen pack is saved as vanilla's "skin" option
 * ("kirmod/PACK"), and update() puts it back whenever the list has lost it. Custom packs are vanilla's: zips and
 * folders in .minecraft/texturepacks/. Importing one copies it there.
 *
 * 1.6 replaced texture packs with resource packs (assets/minecraft/textures/..., one image per block and item, under new
 * names), from .minecraft/resourcepacks/ (ResourcePackRepository), over the game's own. 1.6 uses one at a time; 1.7
 * stacks the ones vanilla's screen picks, and keeps that screen: Kirmod's opens from Kirmod's settings and
 * /texturepack, and picks one pack. A built-in pack isn't in that folder: while one is in use it is in Minecraft's
 * list of default packs (over the game's, as a pack from the folder would be), and no pack of the folder is. The
 * choice is saved in vanilla's "skin" option in 1.6 and its "resourcePacks" option (the list of packs in use) in 1.7:
 * "kirmod/PACK" for a built-in one; vanilla finds no such pack in the folder and leaves it out. update() makes the
 * packs in use match the option: at startup, and after vanilla's screen or the options changed it.
 *
 * Without Kirmod the game just starts with the default pack.
 */
public class KirTexturePacks
{
    public static final String ID_PREFIX = "kirmod/";

//#if MC < 1.6
    /** Blocks and items GuiKirmodTexturePacks shows of the pack in use, by their paths in this version. */
    public static final String[] PREVIEW_BLOCKS = {"/textures/blocks/grass_side.png", "/textures/blocks/stone.png", "/textures/blocks/dirt.png", "/textures/blocks/wood.png", "/textures/blocks/stonebrick.png", "/textures/blocks/brick.png", "/textures/blocks/tree_side.png", "/textures/blocks/bookshelf.png"};
    public static final String[] PREVIEW_ITEMS = {"/textures/items/swordDiamond.png", "/textures/items/pickaxeIron.png", "/textures/items/apple.png", "/textures/items/diamond.png"};
//#else
    /** Blocks and items GuiKirmodTexturePacks shows of the pack in use, by their paths in KirCompat's form. */
    public static final String[] PREVIEW_BLOCKS = {"/textures/blocks/grass_side.png", "/textures/blocks/stone.png", "/textures/blocks/dirt.png", "/textures/blocks/planks_oak.png", "/textures/blocks/cobblestone.png", "/textures/blocks/brick.png", "/textures/blocks/log_oak.png", "/textures/blocks/bookshelf.png"};
    public static final String[] PREVIEW_ITEMS = {"/textures/items/diamond_sword.png", "/textures/items/iron_pickaxe.png", "/textures/items/apple.png", "/textures/items/diamond.png"};
//#endif

    /** What the custom packs are called, and the folder they are in. */
//#if MC < 1.6
    public static final String CUSTOM_KIND = "texture pack";
    public static final String CUSTOM_FOLDER = "texturepacks";
//#else
    public static final String CUSTOM_KIND = "resource pack";
    public static final String CUSTOM_FOLDER = "resourcepacks";

    /** Minecraft.defaultResourcePacks: the packs under the folder's (the game's own), where a built-in pack goes. */
    private static final Field fieldDefaultPacks = KirUtil.findField(Minecraft.class, "defaultResourcePacks");
//#endif

    private static List builtins;
//#if MC >= 1.6

    /** The built-in pack in Minecraft's default packs, or null. */
    private static BuiltinPack active;
//#endif

    /** Block resolution (16, 32, 64...) per custom pack, read once. */
    private static final Map resolutions = new HashMap();

//#if MC < 1.6
    /** The pack update() last saw selected, to notice changes. */
    private static ITexturePack lastPack;
//#else
    /** GL textures of the icons of the packs that have no texture of their own (built-in packs, Default). */
    private static final Map icons = new HashMap();
//#endif

    /* ------------------------------------------------------------------ Built-in packs */

//#if MC < 1.6
    /** A texture pack bundled with the mod: a 1.4 pack served in 1.5's layout (KirLegacyPack). */
    public static class BuiltinPack extends TexturePackImplementation
//#elif MC < 1.7
    /** A texture pack bundled with the mod: a 1.4 pack served as a 1.6 resource pack (KirLegacyPack). */
    public static class BuiltinPack implements ResourcePack
//#else
    /** A texture pack bundled with the mod: a 1.4 pack served as a resource pack (KirLegacyPack). */
    public static class BuiltinPack implements IResourcePack
//#endif
    {
        public final KirLegacyPack legacy;

//#if MC < 1.6
        BuiltinPack(KirLegacyPack legacy, ITexturePack defaultPack)
//#else
        BuiltinPack(KirLegacyPack legacy)
//#endif
        {
//#if MC < 1.6
            // The super constructor reads pack.png and pack.txt through func_98139_b, before legacy is set.
            super(ID_PREFIX + legacy.name, (File)null, ID_PREFIX + legacy.name, defaultPack);
//#endif
            this.legacy = legacy;
        }

//#if MC < 1.6
        private KirLegacyPack legacy()
//#else
        public InputStream getInputStream(ResourceLocation par1ResourceLocation) throws IOException
//#endif
        {
//#if MC < 1.6
            if (this.legacy != null)
            {
                return this.legacy;
            }

            String var1 = this.getTexturePackID().substring(ID_PREFIX.length());
            List var2 = KirLegacyPack.all();

            for (int var3 = 0; var3 < var2.size(); ++var3)
            {
                if (((KirLegacyPack)var2.get(var3)).name.equals(var1))
                {
                    return (KirLegacyPack)var2.get(var3);
                }
            }

            throw new IllegalStateException("No built-in texture pack " + var1);
        }

        protected InputStream func_98139_b(String par1Str) throws IOException
        {
            InputStream var2 = this.legacy().open(slash(par1Str), true, "");
//#else
            InputStream var2 = "minecraft".equals(par1ResourceLocation.getResourceDomain()) ? this.legacy.open(par1ResourceLocation.getResourcePath(), false, "/assets/minecraft/") : null;
//#endif

            if (var2 == null)
            {
//#if MC < 1.6
                throw new FileNotFoundException(par1Str);
//#else
                throw new FileNotFoundException(par1ResourceLocation.toString());
//#endif
            }

            return var2;
        }

//#if MC < 1.6
        public boolean func_98140_c(String par1Str)
//#else
        public boolean resourceExists(ResourceLocation par1ResourceLocation)
//#endif
        {
//#if MC < 1.6
            return this.legacy().has(slash(par1Str), true);
//#else
            return "minecraft".equals(par1ResourceLocation.getResourceDomain()) && this.legacy.has(par1ResourceLocation.getResourcePath(), false);
//#endif
        }

//#if MC < 1.6
        public boolean isCompatible()
//#else
        public Set getResourceDomains()
//#endif
        {
//#if MC < 1.6
            return true;
//#else
            return Collections.singleton("minecraft");
//#endif
        }

//#if MC < 1.6
        private static String slash(String path)
//#else
        /** No pack.mcmeta: a 1.4 pack has no languages or other sections. */
//#endif
//#if MC == 1.6.4
        public MetadataSection getPackMetadata(MetadataSerializer par1MetadataSerializer, String par2Str) throws IOException
//#elif MC >= 1.7
        public IMetadataSection getPackMetadata(IMetadataSerializer par1MetadataSerializer, String par2Str) throws IOException
//#endif
        {
//#if MC < 1.6
            return path.startsWith("/") ? path : "/" + path;
//#else
            return null;
        }

        public BufferedImage getPackImage() throws IOException
        {
            return this.legacy.getIcon();
        }

        public String getPackName()
        {
            return ID_PREFIX + this.legacy.name;
//#endif
        }
    }

    /** The built-in packs of every category, in the order of index.txt. */
    public static List getBuiltins()
    {
        if (builtins == null)
        {
            builtins = new ArrayList();
//#if MC < 1.6
            ITexturePack var0 = (ITexturePack)ModLoader.getMinecraftInstance().texturePackList.availableTexturePacks().get(0);
            List var1 = KirLegacyPack.all();
//#else
            List var0 = KirLegacyPack.all();
//#endif

//#if MC < 1.6
            for (int var2 = 0; var2 < var1.size(); ++var2)
//#else
            for (int var1 = 0; var1 < var0.size(); ++var1)
//#endif
            {
//#if MC < 1.6
                builtins.add(new BuiltinPack((KirLegacyPack)var1.get(var2), var0));
//#else
                builtins.add(new BuiltinPack((KirLegacyPack)var0.get(var1)));
//#endif
            }
        }

        return builtins;
    }

    /** The built-in packs in one category, in the order of index.txt. */
    public static List getBuiltins(String category)
    {
        List var1 = getBuiltins();
        ArrayList var2 = new ArrayList();

        for (int var3 = 0; var3 < var1.size(); ++var3)
        {
            BuiltinPack var4 = (BuiltinPack)var1.get(var3);

            if (var4.legacy.category.equals(category))
            {
                var2.add(var4);
            }
        }

        return var2;
    }

//#if MC >= 1.6
    private static BuiltinPack findBuiltin(String packName)
    {
        List var1 = getBuiltins();

        for (int var2 = 0; packName != null && var2 < var1.size(); ++var2)
        {
            BuiltinPack var3 = (BuiltinPack)var1.get(var2);

            if (var3.getPackName().equals(packName))
            {
                return var3;
            }
        }

        return null;
    }

//#endif
    /** "Built-in", "Other" (a bundled pack's category) or "Custom". */
    public static String getCategory(Object pack)
    {
//#if MC < 1.6
        return pack instanceof BuiltinPack ? ((BuiltinPack)pack).legacy.category : (pack instanceof TexturePackDefault ? KirLegacyPack.CATEGORY_BUILTIN : "Custom");
//#elif MC < 1.7
        return pack instanceof BuiltinPack ? ((BuiltinPack)pack).legacy.category : (pack instanceof ResourcePackRepositoryEntry ? "Custom" : KirLegacyPack.CATEGORY_BUILTIN);
//#else
        return pack instanceof BuiltinPack ? ((BuiltinPack)pack).legacy.category : (pack instanceof ResourcePackRepository.Entry ? "Custom" : KirLegacyPack.CATEGORY_BUILTIN);
//#endif
    }

//#if MC < 1.6
    /** The default pack (always first in vanilla's list). */
//#else
    /** The game's own pack. */
//#endif
    public static Object getDefault(Minecraft mc)
    {
//#if MC < 1.6
        return mc.texturePackList.availableTexturePacks().get(0);
//#else
        return mc.getResourcePackRepository().rprDefaultResourcePack;
//#endif
    }

    /** The packs in .minecraft/resourcepacks/, as vanilla lists them (rescanned by refreshCustom()). */
    public static List getCustom(Minecraft mc)
    {
//#if MC < 1.6
        List var1 = mc.texturePackList.availableTexturePacks();
        return var1.size() > 1 ? var1.subList(1, var1.size()) : Collections.EMPTY_LIST;
//#else
        return mc.getResourcePackRepository().getRepositoryEntriesAll();
//#endif
    }

//#if MC < 1.6
    /** Rescans .minecraft/texturepacks/, keeping a built-in pack selected. */
//#else
    /** Rescans .minecraft/resourcepacks/. */
//#endif
    public static void refreshCustom(Minecraft mc)
    {
//#if MC < 1.6
        mc.texturePackList.updateAvaliableTexturePacks();
        restoreBuiltin(mc);
//#else
        mc.getResourcePackRepository().updateRepositoryEntriesAll();
//#endif
    }

    public static File getCustomDir(Minecraft mc)
    {
//#if MC < 1.6
        File var1 = new File(KirCompat.gameDir(), CUSTOM_FOLDER);
//#else
        File var1 = mc.getResourcePackRepository().getDirResourcepacks();
//#endif
        var1.mkdirs();
        return var1;
    }

    /** The display name of a pack: the folder name for built-in packs, the file name otherwise. */
    public static String getName(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.name;
        }

//#if MC < 1.6
        String var1 = ((ITexturePack)pack).getTexturePackFileName();

        if (pack instanceof TexturePackDefault || var1 == null)
//#elif MC < 1.7
        if (!(pack instanceof ResourcePackRepositoryEntry))
//#else
        if (!(pack instanceof ResourcePackRepository.Entry))
//#endif
        {
            return "Default";
        }

//#if MC == 1.6.4
        String var1 = ((ResourcePackRepositoryEntry)pack).getResourcePackName();
//#elif MC >= 1.7
        String var1 = ((ResourcePackRepository.Entry)pack).getResourcePackName();
//#endif
        return var1.toLowerCase().endsWith(".zip") ? var1.substring(0, var1.length() - 4) : var1;
    }

    /** The pack's description (pack.txt's second line, or pack.mcmeta's). */
    public static String getDescription(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.getDescription();
        }

//#if MC < 1.6
        ITexturePack var1 = (ITexturePack)pack;
        String var2 = var1.getFirstDescriptionLine();
        String var3 = var1.getSecondDescriptionLine();
        String var4 = ((var2 == null ? "" : var2) + " " + (var3 == null ? "" : var3)).trim();
        return var1.isCompatible() ? var4 : (var4 + " §c(made for Minecraft 1.4 or older: shows the default textures)").trim();
//#elif MC < 1.7
        return pack instanceof ResourcePackRepositoryEntry ? ((ResourcePackRepositoryEntry)pack).getTexturePackDescription() : "The default look of Minecraft";
//#else
        return pack instanceof ResourcePackRepository.Entry ? ((ResourcePackRepository.Entry)pack).getTexturePackDescription() : "The default look of Minecraft";
//#endif
    }

    /** Pixels per block: 16, 32, 64... (0 if the pack has no readable block textures). */
    public static int getResolution(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.resolution;
        }

//#if MC == 1.6.4
        if (!(pack instanceof ResourcePackRepositoryEntry))
//#elif MC >= 1.7
        if (!(pack instanceof ResourcePackRepository.Entry))
//#endif
//#if MC >= 1.6
        {
            return 16;
        }

//#endif
        Integer var1 = (Integer)resolutions.get(pack);

        if (var1 == null)
        {
//#if MC < 1.6
            ITexturePack var2 = (ITexturePack)pack;
            int var3 = readImageWidth(var2, "/textures/blocks/stone.png");
//#elif MC < 1.7
            ResourcePack var2 = ((ResourcePackRepositoryEntry)pack).getResourcePack();
//#else
            IResourcePack var2 = ((ResourcePackRepository.Entry)pack).getResourcePack();
//#endif
//#if MC >= 1.6
            int var3 = 0;
//#endif

//#if MC < 1.6
            if (var3 <= 0)
//#else
            try
//#endif
            {
//#if MC < 1.6
                var3 = readImageWidth(var2, "/terrain.png") / 16;
//#else
                var3 = KirPackFiles.readImageWidth(var2.getInputStream(new ResourceLocation("textures/blocks/stone.png")));
            }
            catch (Exception var5)
            {
                ;
//#endif
            }

//#if MC < 1.6
            var1 = Integer.valueOf(Math.max(0, var3));
//#else
            var1 = Integer.valueOf(var3);
//#endif
            resolutions.put(pack, var1);
        }

        return var1.intValue();
    }

    /** Forgets the cached resolution of custom packs, e.g. after a pack in the folder was replaced. */
    public static void forgetResolutions()
    {
        resolutions.clear();
    }

    /** Binds the pack's pack.png. */
    public static void bindIcon(Minecraft mc, Object pack)
    {
//#if MC < 1.6
        ((ITexturePack)pack).bindThumbnailTexture(mc.renderEngine);
//#elif MC < 1.7
        if (pack instanceof ResourcePackRepositoryEntry)
//#else
        if (pack instanceof ResourcePackRepository.Entry)
//#endif
//#if MC >= 1.6
        {
//#endif
//#if MC == 1.6.4
            ((ResourcePackRepositoryEntry)pack).bindTexturePackIcon(mc.getTextureManager());
//#elif MC >= 1.7
            ((ResourcePackRepository.Entry)pack).bindTexturePackIcon(mc.getTextureManager());
//#endif
//#if MC >= 1.6
            return;
        }

        Integer var2 = (Integer)icons.get(pack);

        if (var2 == null)
        {
            BufferedImage var3 = null;

            try
            {
//#endif
//#if MC == 1.6.4
                var3 = ((ResourcePack)pack).getPackImage();
//#elif MC >= 1.7
                var3 = ((IResourcePack)pack).getPackImage();
//#endif
//#if MC >= 1.6
            }
            catch (Exception var5)
            {
                ;
            }

            var2 = Integer.valueOf(var3 != null ? KirCompat.newTexture(mc, var3) : -1);
            icons.put(pack, var2);
        }

        if (var2.intValue() >= 0)
        {
            KirCompat.bindTexture(mc, var2.intValue());
        }
        else
        {
            KirCompat.bindTexture(mc, "/textures/misc/unknown_pack.png");
        }
//#endif
    }

    /* ------------------------------------------------------------------ Selection */

    /** Switches to a pack and reloads the resources; a no-op if it is already on. */
    public static void select(Minecraft mc, Object pack)
    {
//#if MC < 1.6
        ITexturePack var2 = getSelectedPack(mc);
//#else
        if (same(pack, getSelected(mc)))
        {
            return;
        }
//#endif

//#if MC < 1.6
        if (mc.texturePackList.setTexturePack((ITexturePack)pack))
//#elif MC < 1.7
        ResourcePackRepository var2 = mc.getResourcePackRepository();
//#elif MC < 1.8
        // One pack, in place of the packs vanilla's screen stacked.
        mc.getResourcePackRepository().func_148527_a(pack instanceof ResourcePackRepository.Entry ? Collections.singletonList(pack) : Collections.emptyList());
        mc.gameSettings.resourcePacks.clear();
//#else
        // One pack, in place of the packs vanilla's screen stacked.
        mc.getResourcePackRepository().setRepositories(pack instanceof ResourcePackRepository.Entry ? Collections.singletonList((ResourcePackRepository.Entry)pack) : Collections.<ResourcePackRepository.Entry>emptyList());
        mc.gameSettings.resourcePacks.clear();
//#endif

//#if MC == 1.6.4
        if (pack instanceof ResourcePackRepositoryEntry)
//#elif MC >= 1.7
        if (pack instanceof ResourcePackRepository.Entry)
//#endif
        {
//#if MC < 1.6
            lastPack = (ITexturePack)pack;
            reload(mc);
            releaseUnused(var2, (ITexturePack)pack);
//#elif MC < 1.7
            var2.setRepositoryEntries(new ResourcePackRepositoryEntry[] {(ResourcePackRepositoryEntry)pack});
            mc.gameSettings.skin = ((ResourcePackRepositoryEntry)pack).getResourcePackName();
//#else
            mc.gameSettings.resourcePacks.add(((ResourcePackRepository.Entry)pack).getResourcePackName());
//#endif
//#if MC >= 1.6
        }
//#endif
//#if MC == 1.6.4
        else
//#elif MC >= 1.7
        else if (pack instanceof BuiltinPack)
//#endif
//#if MC >= 1.6
        {
//#endif
//#if MC == 1.6.4
            var2.setRepositoryEntries(new ResourcePackRepositoryEntry[0]);
            mc.gameSettings.skin = pack instanceof BuiltinPack ? ((BuiltinPack)pack).getPackName() : "Default";
//#elif MC >= 1.7
            mc.gameSettings.resourcePacks.add(((BuiltinPack)pack).getPackName());
//#endif
//#if MC >= 1.6
        }

        mc.gameSettings.saveOptions();
        setActive(mc, pack instanceof BuiltinPack ? (BuiltinPack)pack : null);
        reload(mc);
    }

//#endif
    /** The pack in use: a built-in pack, the top one of the folder's packs in use (the last), or Default. */
//#if MC >= 1.6
    public static Object getSelected(Minecraft mc)
    {
        if (active != null)
        {
            return active;
        }

        List var1 = mc.getResourcePackRepository().getRepositoryEntries();
//#endif
//#if MC == 1.6.4
        return var1.isEmpty() ? getDefault(mc) : var1.get(0);
//#elif MC >= 1.7
        return var1.isEmpty() ? getDefault(mc) : var1.get(var1.size() - 1);
//#endif
//#if MC >= 1.6
    }

    /** Whether two packs of these lists are the same pack (the folder's are made again when it is rescanned). */
    public static boolean same(Object a, Object b)
    {
        return a == b || a != null && a.equals(b);
    }

    /** Puts a built-in pack (or none) in Minecraft's default packs, over the game's own. */
    private static void setActive(Minecraft mc, BuiltinPack pack)
    {
        if (pack == active)
        {
            return;
        }

        try
        {
            List var2 = (List)fieldDefaultPacks.get(mc);

            if (active != null)
            {
                var2.remove(active);
                active.legacy.release();
            }

            if (pack != null)
            {
                var2.add(pack);
            }

            active = pack;
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not change the built-in texture pack", var3);
//#endif
        }
    }

//#if MC < 1.6
    public static Object getSelected(Minecraft mc)
    {
        return getSelectedPack(mc);
    }

    private static ITexturePack getSelectedPack(Minecraft mc)
    {
        return mc.texturePackList.getSelectedTexturePack();
    }

    /** Whether two packs of these lists are the same pack. */
    public static boolean same(Object a, Object b)
    {
        return a == b;
    }

    /** If the saved choice is a built-in pack that the list lost, selects it again (without saving). */
    private static boolean restoreBuiltin(Minecraft mc)
    {
        String var1 = mc.gameSettings.skin;

        if (var1 == null || !var1.startsWith(ID_PREFIX) || getSelectedPack(mc) instanceof BuiltinPack && var1.equals(getSelectedPack(mc).getTexturePackFileName()))
        {
            return false;
        }

        List var2 = getBuiltins();

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            BuiltinPack var4 = (BuiltinPack)var2.get(var3);

            if (var4.getTexturePackFileName().equals(var1))
            {
                TexturePackList.setSelectedTexturePack(mc.texturePackList, var4);
                return true;
            }
        }

        return false;
    }

    /** Reloads the textures of the pack in use, as vanilla's screen does. */
//#endif
    private static void reload(Minecraft mc)
    {
//#if MC < 1.6
        mc.renderEngine.refreshTextures();
//#else
        // Also builds the chunks again, for the pack's grass and foliage colors.
        mc.refreshResources();
//#endif
        KirDarkMenus.reapply(mc);
//#if MC < 1.6

        if (mc.theWorld != null)
        {
            // Chunks keep the old pack's grass and foliage colors until they are built again.
            KirUtil.reloadRenderers();
        }
    }

    /** A built-in pack no longer in use lets go of its atlases. */
    private static void releaseUnused(ITexturePack old, ITexturePack now)
    {
        if (old instanceof BuiltinPack && old != now)
        {
            ((BuiltinPack)old).legacy.release();
        }
//#endif
    }

    /* ------------------------------------------------------------------ Importing */

    /**
     * Copies a resource pack (a zip, or a folder with a pack.mcmeta) into .minecraft/resourcepacks/ (as "NAME 2" and
     * so on if the name is taken), rescans the folder and returns the new pack. Throws with a message for the player
     * if the file is not a resource pack or can't be copied.
     */
    public static Object importPack(Minecraft mc, File file) throws IOException
    {
        boolean var2 = file.isDirectory();

        if (!file.exists())
        {
            throw new IOException("File not found: " + file.getName());
        }

//#if MC < 1.6
        if (var2 ? !new File(file, "pack.txt").isFile() && !new File(file, "textures").isDirectory() && !new File(file, "terrain.png").isFile() : !file.getName().toLowerCase().endsWith(".zip"))
//#else
        if (var2 ? !new File(file, "pack.mcmeta").isFile() && !new File(file, "assets").isDirectory() : !file.getName().toLowerCase().endsWith(".zip"))
//#endif
        {
//#if MC < 1.6
            throw new IOException(file.getName() + " is not a texture pack (needs a .zip, or a folder with a pack.txt)");
//#else
            throw new IOException(file.getName() + " is not a resource pack (needs a .zip, or a folder with a pack.mcmeta)");
//#endif
        }

        File var3 = KirPackFiles.copyInto(file, getCustomDir(mc));

//#if MC < 1.6
        if (var2 && !new File(var3, "pack.txt").exists())
//#else
        if (var2 && !new File(var3, "pack.mcmeta").exists())
//#endif
        {
//#if MC < 1.6
            // Vanilla only lists folders that have a pack.txt.
            KirPackFiles.writeText(new File(var3, "pack.txt"), var3.getName() + "\nImported texture pack\n");
//#else
            // Vanilla only lists folders that have a pack.mcmeta.
            KirPackFiles.writeText(new File(var3, "pack.mcmeta"), "{\"pack\": {\"pack_format\": 1, \"description\": \"Imported resource pack\"}}\n");
//#endif
        }

        refreshCustom(mc);
        List var4 = getCustom(mc);

        for (int var5 = 0; var5 < var4.size(); ++var5)
        {
//#if MC < 1.6
            ITexturePack var6 = (ITexturePack)var4.get(var5);
//#elif MC < 1.7
            ResourcePackRepositoryEntry var6 = (ResourcePackRepositoryEntry)var4.get(var5);
//#else
            ResourcePackRepository.Entry var6 = (ResourcePackRepository.Entry)var4.get(var5);
//#endif

//#if MC < 1.6
            if (var6.getTexturePackFileName().equals(var3.getName()))
//#else
            if (var6.getResourcePackName().equals(var3.getName()))
//#endif
            {
                return var6;
            }
        }

//#if MC < 1.6
        throw new IOException("Copied " + file.getName() + ", but the game didn't list it as a texture pack");
//#else
        throw new IOException("Copied " + file.getName() + ", but the game didn't list it as a resource pack");
//#endif
    }

    /* ------------------------------------------------------------------ Hooks */

    /**
     * Called every tick, from the GUI hook and mod_Kirmod.menuTick (which also runs at the main menu). 1.5 and 1.6: swaps
     * vanilla's texture (1.6: resource) pack screen for Kirmod's, and keeps a built-in pack selected (1.6: makes the
     * built-in pack in use match the "skin" option). 1.7: makes the built-in pack in use match the "resourcePacks" option;
     * vanilla's screen stays, for stacking packs.
     */
    static void update(Minecraft mc)
    {
//#if MC < 1.6
        if (!KirEdition.TEXTURE_PACKS || mc.texturePackList == null || mc.renderEngine == null)
//#else
        if (!KirEdition.TEXTURE_PACKS || fieldDefaultPacks == null || !KirCompat.texturesReady(mc))
//#endif
        {
            return;
        }

//#if MC < 1.6
        if (mc.currentScreen != null && mc.currentScreen.getClass() == GuiTexturePacks.class)
//#elif MC < 1.7
        if (mc.currentScreen != null && mc.currentScreen.getClass() == GuiScreenTemporaryResourcePackSelect.class)
//#else
        BuiltinPack var1 = null;

        for (int var2 = 0; var1 == null && var2 < mc.gameSettings.resourcePacks.size(); ++var2)
//#endif
        {
//#if MC < 1.6
            GuiKirmodTexturePacks.open(mc, ((GuiTexturePacks)mc.currentScreen).guiScreen);
//#elif MC < 1.7
            GuiKirmodTexturePacks.open(mc, ((GuiScreenTemporaryResourcePackSelect)mc.currentScreen).field_110347_a);
//#else
            var1 = findBuiltin((String)mc.gameSettings.resourcePacks.get(var2));
//#endif
        }

//#if MC < 1.6
        boolean var1 = restoreBuiltin(mc);
        ITexturePack var2 = getSelectedPack(mc);
//#elif MC < 1.7
        BuiltinPack var1 = findBuiltin(mc.gameSettings.skin);
//#endif

//#if MC < 1.6
        if (var1)
//#else
        if (var1 != active)
//#endif
        {
//#if MC < 1.6
            // The textures in use are the default pack's (the list lost the built-in pack).
//#else
            if (var1 != null)
            {
//#endif
//#if MC == 1.6.4
                mc.getResourcePackRepository().setRepositoryEntries(new ResourcePackRepositoryEntry[0]);
//#elif MC >= 1.7 && MC < 1.8
                mc.getResourcePackRepository().func_148527_a(Collections.emptyList());
//#elif MC >= 1.8
                mc.getResourcePackRepository().setRepositories(Collections.<ResourcePackRepository.Entry>emptyList());
//#endif
//#if MC >= 1.6
            }

            setActive(mc, var1);
//#endif
            reload(mc);
//#if MC < 1.6
        }

        if (var2 != lastPack)
        {
            releaseUnused(lastPack, var2);
            lastPack = var2;
//#endif
        }
    }

    /** Opens Kirmod's Texture Packs screen (Options > Kirmod... > Texture Packs...). */
    static void openScreen(Minecraft mc, GuiScreen parent)
    {
        GuiKirmodTexturePacks.open(mc, parent);
    }

    static void registerCommand()
    {
        KirPackFiles.registerCommand();
    }
//#if MC < 1.6

    /* ------------------------------------------------------------------ Helpers */

    /** The width of an image in a pack (not the default's), read from its header only; 0 if it can't be read. */
    private static int readImageWidth(ITexturePack pack, String path)
    {
        try
        {
            return KirPackFiles.readImageWidth(pack.func_98137_a(path, false));
        }
        catch (Exception var3)
        {
            return 0;
        }
    }
//#endif
}
