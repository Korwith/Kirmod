package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Texture packs, Minecraft 1.7.10: the built-in Console Edition packs and Kirmod's Texture Packs screen
 * (GuiKirmodTexturePacks). From 1.6 texture packs are resource packs (assets/minecraft/textures/..., one image per
 * block and item, under new names); the bundled packs are 1.3/1.4 packs, so each is a BuiltinPack, a resource pack
 * that serves them in this layout through KirLegacyPack.
 *
 * 1.7 stacks the resource packs of .minecraft/resourcepacks/ (ResourcePackRepository) that vanilla's screen picks over
 * the game's own, and keeps it: Kirmod's screen opens from Kirmod's settings and /texturepack, and picks one pack. A
 * built-in pack isn't in that folder: while one is in use it is in Minecraft's list of default packs (over the game's,
 * as a pack from the folder would be), and no pack of the folder is. The choice is saved in vanilla's
 * "resourcePacks" option, which lists the names of the packs in use ("kirmod/PACK" for a built-in one; vanilla finds
 * no such pack in the folder and leaves it out). update() makes the packs in use match the option: at startup, and
 * after vanilla's screen changed it (which takes the built-in pack away). Without Kirmod the game just starts with
 * the default pack.
 */
public class KirTexturePacks
{
    public static final String ID_PREFIX = "kirmod/";

    /** Blocks and items GuiKirmodTexturePacks shows of the pack in use, by their paths in KirCompat's form. */
    public static final String[] PREVIEW_BLOCKS = {"/textures/blocks/grass_side.png", "/textures/blocks/stone.png", "/textures/blocks/dirt.png", "/textures/blocks/planks_oak.png", "/textures/blocks/cobblestone.png", "/textures/blocks/brick.png", "/textures/blocks/log_oak.png", "/textures/blocks/bookshelf.png"};
    public static final String[] PREVIEW_ITEMS = {"/textures/items/diamond_sword.png", "/textures/items/iron_pickaxe.png", "/textures/items/apple.png", "/textures/items/diamond.png"};

    /** What the custom packs are called, and the folder they are in. */
    public static final String CUSTOM_KIND = "resource pack";
    public static final String CUSTOM_FOLDER = "resourcepacks";

    /** Minecraft.defaultResourcePacks: the packs under the folder's (the game's own), where a built-in pack goes. */
    private static final Field fieldDefaultPacks = KirUtil.findField(Minecraft.class, "defaultResourcePacks");

    private static List builtins;

    /** The built-in pack in Minecraft's default packs, or null. */
    private static BuiltinPack active;

    /** Block resolution (16, 32, 64...) per custom pack, read once. */
    private static final Map resolutions = new HashMap();

    /** GL textures of the icons of the packs that have no texture of their own (built-in packs, Default). */
    private static final Map icons = new HashMap();

    /* ------------------------------------------------------------------ Built-in packs */

    /** A texture pack bundled with the mod: a 1.4 pack served as a resource pack (KirLegacyPack). */
    public static class BuiltinPack implements IResourcePack
    {
        public final KirLegacyPack legacy;

        BuiltinPack(KirLegacyPack legacy)
        {
            this.legacy = legacy;
        }

        public InputStream getInputStream(ResourceLocation par1ResourceLocation) throws IOException
        {
            InputStream var2 = "minecraft".equals(par1ResourceLocation.getResourceDomain()) ? this.legacy.open(par1ResourceLocation.getResourcePath(), false, "/assets/minecraft/") : null;

            if (var2 == null)
            {
                throw new FileNotFoundException(par1ResourceLocation.toString());
            }

            return var2;
        }

        public boolean resourceExists(ResourceLocation par1ResourceLocation)
        {
            return "minecraft".equals(par1ResourceLocation.getResourceDomain()) && this.legacy.has(par1ResourceLocation.getResourcePath(), false);
        }

        public Set getResourceDomains()
        {
            return Collections.singleton("minecraft");
        }

        /** No pack.mcmeta: a 1.4 pack has no languages or other sections. */
        public IMetadataSection getPackMetadata(IMetadataSerializer par1MetadataSerializer, String par2Str) throws IOException
        {
            return null;
        }

        public BufferedImage getPackImage() throws IOException
        {
            return this.legacy.getIcon();
        }

        public String getPackName()
        {
            return ID_PREFIX + this.legacy.name;
        }
    }

    /** The built-in packs of every category, in the order of index.txt. */
    public static List getBuiltins()
    {
        if (builtins == null)
        {
            builtins = new ArrayList();
            List var0 = KirLegacyPack.all();

            for (int var1 = 0; var1 < var0.size(); ++var1)
            {
                builtins.add(new BuiltinPack((KirLegacyPack)var0.get(var1)));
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

    /** "Built-in", "Other" (a bundled pack's category) or "Custom". */
    public static String getCategory(Object pack)
    {
        return pack instanceof BuiltinPack ? ((BuiltinPack)pack).legacy.category : (pack instanceof ResourcePackRepository.Entry ? "Custom" : KirLegacyPack.CATEGORY_BUILTIN);
    }

    /** The game's own pack. */
    public static Object getDefault(Minecraft mc)
    {
        return mc.getResourcePackRepository().rprDefaultResourcePack;
    }

    /** The packs in .minecraft/resourcepacks/, as vanilla lists them (rescanned by refreshCustom()). */
    public static List getCustom(Minecraft mc)
    {
        return mc.getResourcePackRepository().getRepositoryEntriesAll();
    }

    /** Rescans .minecraft/resourcepacks/. */
    public static void refreshCustom(Minecraft mc)
    {
        mc.getResourcePackRepository().updateRepositoryEntriesAll();
    }

    public static File getCustomDir(Minecraft mc)
    {
        File var1 = mc.getResourcePackRepository().getDirResourcepacks();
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

        if (!(pack instanceof ResourcePackRepository.Entry))
        {
            return "Default";
        }

        String var1 = ((ResourcePackRepository.Entry)pack).getResourcePackName();
        return var1.toLowerCase().endsWith(".zip") ? var1.substring(0, var1.length() - 4) : var1;
    }

    /** The pack's description (pack.txt's second line, or pack.mcmeta's). */
    public static String getDescription(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.getDescription();
        }

        return pack instanceof ResourcePackRepository.Entry ? ((ResourcePackRepository.Entry)pack).getTexturePackDescription() : "The default look of Minecraft";
    }

    /** Pixels per block: 16, 32, 64... (0 if the pack has no readable block textures). */
    public static int getResolution(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.resolution;
        }

        if (!(pack instanceof ResourcePackRepository.Entry))
        {
            return 16;
        }

        Integer var1 = (Integer)resolutions.get(pack);

        if (var1 == null)
        {
            IResourcePack var2 = ((ResourcePackRepository.Entry)pack).getResourcePack();
            int var3 = 0;

            try
            {
                var3 = KirPackFiles.readImageWidth(var2.getInputStream(new ResourceLocation("textures/blocks/stone.png")));
            }
            catch (Exception var5)
            {
                ;
            }

            var1 = Integer.valueOf(var3);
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
        if (pack instanceof ResourcePackRepository.Entry)
        {
            ((ResourcePackRepository.Entry)pack).bindTexturePackIcon(mc.getTextureManager());
            return;
        }

        Integer var2 = (Integer)icons.get(pack);

        if (var2 == null)
        {
            BufferedImage var3 = null;

            try
            {
                var3 = ((IResourcePack)pack).getPackImage();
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
    }

    /* ------------------------------------------------------------------ Selection */

    /** Switches to a pack and reloads the resources; a no-op if it is already on. */
    public static void select(Minecraft mc, Object pack)
    {
        if (same(pack, getSelected(mc)))
        {
            return;
        }

        // One pack, in place of the packs vanilla's screen stacked.
        mc.getResourcePackRepository().func_148527_a(pack instanceof ResourcePackRepository.Entry ? Collections.singletonList(pack) : Collections.emptyList());
        mc.gameSettings.resourcePacks.clear();

        if (pack instanceof ResourcePackRepository.Entry)
        {
            mc.gameSettings.resourcePacks.add(((ResourcePackRepository.Entry)pack).getResourcePackName());
        }
        else if (pack instanceof BuiltinPack)
        {
            mc.gameSettings.resourcePacks.add(((BuiltinPack)pack).getPackName());
        }

        mc.gameSettings.saveOptions();
        setActive(mc, pack instanceof BuiltinPack ? (BuiltinPack)pack : null);
        reload(mc);
    }

    /** The pack in use: a built-in pack, the top one of the folder's packs in use (the last), or Default. */
    public static Object getSelected(Minecraft mc)
    {
        if (active != null)
        {
            return active;
        }

        List var1 = mc.getResourcePackRepository().getRepositoryEntries();
        return var1.isEmpty() ? getDefault(mc) : var1.get(var1.size() - 1);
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
        }
    }

    private static void reload(Minecraft mc)
    {
        // Also builds the chunks again, for the pack's grass and foliage colors.
        mc.refreshResources();
        KirDarkMenus.reapply(mc);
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

        if (var2 ? !new File(file, "pack.mcmeta").isFile() && !new File(file, "assets").isDirectory() : !file.getName().toLowerCase().endsWith(".zip"))
        {
            throw new IOException(file.getName() + " is not a resource pack (needs a .zip, or a folder with a pack.mcmeta)");
        }

        File var3 = KirPackFiles.copyInto(file, getCustomDir(mc));

        if (var2 && !new File(var3, "pack.mcmeta").exists())
        {
            // Vanilla only lists folders that have a pack.mcmeta.
            KirPackFiles.writeText(new File(var3, "pack.mcmeta"), "{\"pack\": {\"pack_format\": 1, \"description\": \"Imported resource pack\"}}\n");
        }

        refreshCustom(mc);
        List var4 = getCustom(mc);

        for (int var5 = 0; var5 < var4.size(); ++var5)
        {
            ResourcePackRepository.Entry var6 = (ResourcePackRepository.Entry)var4.get(var5);

            if (var6.getResourcePackName().equals(var3.getName()))
            {
                return var6;
            }
        }

        throw new IOException("Copied " + file.getName() + ", but the game didn't list it as a resource pack");
    }

    /* ------------------------------------------------------------------ Hooks */

    /**
     * Called every tick, from the GUI hook and mod_Kirmod.menuTick (which also runs at the main menu): makes the
     * built-in pack in use match the "resourcePacks" option. Vanilla's screen stays, for stacking packs.
     */
    static void update(Minecraft mc)
    {
        if (!KirEdition.TEXTURE_PACKS || fieldDefaultPacks == null || !KirCompat.texturesReady(mc))
        {
            return;
        }

        BuiltinPack var1 = null;

        for (int var2 = 0; var1 == null && var2 < mc.gameSettings.resourcePacks.size(); ++var2)
        {
            var1 = findBuiltin((String)mc.gameSettings.resourcePacks.get(var2));
        }

        if (var1 != active)
        {
            if (var1 != null)
            {
                mc.getResourcePackRepository().func_148527_a(Collections.emptyList());
            }

            setActive(mc, var1);
            reload(mc);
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
}
