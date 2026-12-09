package net.minecraft.src;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Texture packs, Minecraft 1.5.2: the built-in Console Edition packs and the texture pack screen
 * (GuiKirmodTexturePacks, in place of vanilla's). 1.5 texture packs are folders of single images
 * (textures/blocks/stone.png); the bundled packs are 1.3/1.4 packs (terrain.png and gui/items.png atlases), so each
 * is a BuiltinPack that serves them in 1.5's layout through KirLegacyPack, and the default textures for anything the
 * pack hasn't got. 1.5 draws HD packs and their animations itself.
 *
 * Vanilla's TexturePackList only knows the packs in .minecraft/texturepacks/, so it can't find a built-in pack when it
 * rescans the folder (at startup, or when vanilla's screen opens) and falls back to the default pack. The chosen pack
 * is saved as vanilla's "skin" option ("kirmod/PACK"), and update() puts it back whenever the list has lost it.
 * Without Kirmod the game just starts with the default pack. Custom packs are vanilla's: zips and folders in
 * .minecraft/texturepacks/. Importing one copies it there.
 */
public class KirTexturePacks
{
    public static final String ID_PREFIX = "kirmod/";

    /** Blocks and items GuiKirmodTexturePacks shows of the pack in use, by their paths in this version. */
    public static final String[] PREVIEW_BLOCKS = {"/textures/blocks/grass_side.png", "/textures/blocks/stone.png", "/textures/blocks/dirt.png", "/textures/blocks/wood.png", "/textures/blocks/stonebrick.png", "/textures/blocks/brick.png", "/textures/blocks/tree_side.png", "/textures/blocks/bookshelf.png"};
    public static final String[] PREVIEW_ITEMS = {"/textures/items/swordDiamond.png", "/textures/items/pickaxeIron.png", "/textures/items/apple.png", "/textures/items/diamond.png"};

    /** What the custom packs are called, and the folder they are in. */
    public static final String CUSTOM_KIND = "texture pack";
    public static final String CUSTOM_FOLDER = "texturepacks";

    private static List builtins;

    /** Block resolution (16, 32, 64...) per custom pack, read once. */
    private static final Map resolutions = new HashMap();

    /** The pack update() last saw selected, to notice changes. */
    private static ITexturePack lastPack;

    /* ------------------------------------------------------------------ Built-in packs */

    /** A texture pack bundled with the mod: a 1.4 pack served in 1.5's layout (KirLegacyPack). */
    public static class BuiltinPack extends TexturePackImplementation
    {
        public final KirLegacyPack legacy;

        BuiltinPack(KirLegacyPack legacy, ITexturePack defaultPack)
        {
            // The super constructor reads pack.png and pack.txt through func_98139_b, before legacy is set.
            super(ID_PREFIX + legacy.name, (File)null, ID_PREFIX + legacy.name, defaultPack);
            this.legacy = legacy;
        }

        private KirLegacyPack legacy()
        {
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

            if (var2 == null)
            {
                throw new FileNotFoundException(par1Str);
            }

            return var2;
        }

        public boolean func_98140_c(String par1Str)
        {
            return this.legacy().has(slash(par1Str), true);
        }

        public boolean isCompatible()
        {
            return true;
        }

        private static String slash(String path)
        {
            return path.startsWith("/") ? path : "/" + path;
        }
    }

    /** The built-in packs of every category, in the order of index.txt. */
    public static List getBuiltins()
    {
        if (builtins == null)
        {
            builtins = new ArrayList();
            ITexturePack var0 = (ITexturePack)ModLoader.getMinecraftInstance().texturePackList.availableTexturePacks().get(0);
            List var1 = KirLegacyPack.all();

            for (int var2 = 0; var2 < var1.size(); ++var2)
            {
                builtins.add(new BuiltinPack((KirLegacyPack)var1.get(var2), var0));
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

    /** "Built-in", "Other" (a bundled pack's category) or "Custom". */
    public static String getCategory(Object pack)
    {
        return pack instanceof BuiltinPack ? ((BuiltinPack)pack).legacy.category : (pack instanceof TexturePackDefault ? KirLegacyPack.CATEGORY_BUILTIN : "Custom");
    }

    /** The default pack (always first in vanilla's list). */
    public static Object getDefault(Minecraft mc)
    {
        return mc.texturePackList.availableTexturePacks().get(0);
    }

    /** The packs in .minecraft/texturepacks/, as vanilla lists them (rescanned by refreshCustom()). */
    public static List getCustom(Minecraft mc)
    {
        List var1 = mc.texturePackList.availableTexturePacks();
        return var1.size() > 1 ? var1.subList(1, var1.size()) : Collections.EMPTY_LIST;
    }

    /** Rescans .minecraft/texturepacks/, keeping a built-in pack selected. */
    public static void refreshCustom(Minecraft mc)
    {
        mc.texturePackList.updateAvaliableTexturePacks();
        restoreBuiltin(mc);
    }

    public static File getCustomDir(Minecraft mc)
    {
        File var1 = new File(KirCompat.gameDir(), CUSTOM_FOLDER);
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

        String var1 = ((ITexturePack)pack).getTexturePackFileName();

        if (pack instanceof TexturePackDefault || var1 == null)
        {
            return "Default";
        }

        return var1.toLowerCase().endsWith(".zip") ? var1.substring(0, var1.length() - 4) : var1;
    }

    /** The pack's description, both pack.txt lines for a custom pack. */
    public static String getDescription(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.getDescription();
        }

        ITexturePack var1 = (ITexturePack)pack;
        String var2 = var1.getFirstDescriptionLine();
        String var3 = var1.getSecondDescriptionLine();
        String var4 = ((var2 == null ? "" : var2) + " " + (var3 == null ? "" : var3)).trim();
        return var1.isCompatible() ? var4 : (var4 + " §c(made for Minecraft 1.4 or older: shows the default textures)").trim();
    }

    /** Pixels per block: 16, 32, 64... (0 if the pack has no readable block textures). */
    public static int getResolution(Object pack)
    {
        if (pack instanceof BuiltinPack)
        {
            return ((BuiltinPack)pack).legacy.resolution;
        }

        Integer var1 = (Integer)resolutions.get(pack);

        if (var1 == null)
        {
            ITexturePack var2 = (ITexturePack)pack;
            int var3 = readImageWidth(var2, "/textures/blocks/stone.png");

            if (var3 <= 0)
            {
                var3 = readImageWidth(var2, "/terrain.png") / 16;
            }

            var1 = Integer.valueOf(Math.max(0, var3));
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
        ((ITexturePack)pack).bindThumbnailTexture(mc.renderEngine);
    }

    /* ------------------------------------------------------------------ Selection */

    /** Switches to a pack and reloads every texture; a no-op if it is already on. */
    public static void select(Minecraft mc, Object pack)
    {
        ITexturePack var2 = getSelectedPack(mc);

        if (mc.texturePackList.setTexturePack((ITexturePack)pack))
        {
            lastPack = (ITexturePack)pack;
            reload(mc);
            releaseUnused(var2, (ITexturePack)pack);
        }
    }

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
    private static void reload(Minecraft mc)
    {
        mc.renderEngine.refreshTextures();
        KirDarkMenus.reapply(mc);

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
    }

    /* ------------------------------------------------------------------ Importing */

    /**
     * Copies a texture pack (a zip, or a folder with a pack.txt or textures) into .minecraft/texturepacks/ (as "NAME 2"
     * and so on if the name is taken), rescans the folder and returns the new pack. Throws with a message for the
     * player if the file is not a texture pack or can't be copied.
     */
    public static Object importPack(Minecraft mc, File file) throws IOException
    {
        boolean var2 = file.isDirectory();

        if (!file.exists())
        {
            throw new IOException("File not found: " + file.getName());
        }

        if (var2 ? !new File(file, "pack.txt").isFile() && !new File(file, "textures").isDirectory() && !new File(file, "terrain.png").isFile() : !file.getName().toLowerCase().endsWith(".zip"))
        {
            throw new IOException(file.getName() + " is not a texture pack (needs a .zip, or a folder with a pack.txt)");
        }

        File var3 = KirPackFiles.copyInto(file, getCustomDir(mc));

        if (var2 && !new File(var3, "pack.txt").exists())
        {
            // Vanilla only lists folders that have a pack.txt.
            KirPackFiles.writeText(new File(var3, "pack.txt"), var3.getName() + "\nImported texture pack\n");
        }

        refreshCustom(mc);
        List var4 = getCustom(mc);

        for (int var5 = 0; var5 < var4.size(); ++var5)
        {
            ITexturePack var6 = (ITexturePack)var4.get(var5);

            if (var6.getTexturePackFileName().equals(var3.getName()))
            {
                return var6;
            }
        }

        throw new IOException("Copied " + file.getName() + ", but the game didn't list it as a texture pack");
    }

    /* ------------------------------------------------------------------ Hooks */

    /**
     * Called every tick, from the GUI hook and mod_Kirmod.menuTick (which also runs at the main menu): swaps vanilla's
     * texture pack screen for Kirmod's, and keeps a built-in pack selected.
     */
    static void update(Minecraft mc)
    {
        if (!KirEdition.TEXTURE_PACKS || mc.texturePackList == null || mc.renderEngine == null)
        {
            return;
        }

        if (mc.currentScreen != null && mc.currentScreen.getClass() == GuiTexturePacks.class)
        {
            GuiKirmodTexturePacks.open(mc, ((GuiTexturePacks)mc.currentScreen).guiScreen);
        }

        boolean var1 = restoreBuiltin(mc);
        ITexturePack var2 = getSelectedPack(mc);

        if (var1)
        {
            // The textures in use are the default pack's (the list lost the built-in pack).
            reload(mc);
        }

        if (var2 != lastPack)
        {
            releaseUnused(lastPack, var2);
            lastPack = var2;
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
}
