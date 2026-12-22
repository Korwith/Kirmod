package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Kirmod's block models on 1.8, which draws blocks from JSON models instead of asking them for icons: the models of
 * Legacy chests (KirModuleChests), Legacy Storage Blocks (KirModuleStorageBlocks), Sticky Piston Sides
 * (KirModuleStickyPistons) and Portal Width (KirModulePortalWidth, the portal's thickness). This is a resource pack that lives in memory, in Minecraft.defaultResourcePacks just over
 * the game's own (so a resource pack the player picks still comes first), and serves the block states and models those
 * modules write (their model(path)) while they are on; their textures are the kirmod_* images ci/layout.py exports to
 * assets/minecraft/textures/blocks/ (versions/1.8.x/textures.txt), which the game reads from the mod's zip.
 *
 * The game reads models only when it loads its resources, so update() (20 times a second, KirTextures.tick) reloads
 * them (the game's F3 + T) once one of those settings, or Festive Chests or Rubies under them, changed. What the models
 * were last loaded with is kept here (legacyChests...), and everything that has to match the models (the chests'
 * render type, their tile entity renderers) reads that, never the setting itself, so nothing is drawn with a model that
 * isn't loaded yet. While Legacy chests are off the chest blocks are "built-in" blocks for the game, as vanilla's are
 * (drawn by their tile entity renderers only, with no model looked up); while on, they are drawn from their models.
 */
public class KirBlockModels implements IResourcePack
{
    private static final Field fieldDefaultPacks = KirUtil.findField(Minecraft.class, "defaultResourcePacks");
    private static final Field fieldBuiltInBlocks = KirUtil.findField(BlockStateMapper.class, "setBuiltInBlocks");

    private static final KirBlockModels instance = new KirBlockModels();
    private static boolean installed = false;
    private static boolean failed = false;

    /** What the loaded models are: Legacy chests (festive or not), Legacy Storage Blocks (ruby emerald block or not), Sticky Piston Sides, Portal Width's value. */
    static boolean legacyChests = false;
    static boolean festiveChests = false;
    static boolean legacyStorage = false;
    static boolean rubyStorage = false;
    static boolean stickySides = false;
    static int portalWidth = 0;

    /** The chest blocks KirModuleChests swapped in: built-in blocks while Legacy chests are off. */
    private static final List chests = new ArrayList();

    private KirBlockModels()
    {
    }

    /** Puts the pack in the game's default packs, once; returns whether it is there. */
    static boolean install()
    {
        if (!installed && !failed)
        {
            try
            {
                List var0 = (List)fieldDefaultPacks.get(Minecraft.getMinecraft());
                var0.add(Math.min(1, var0.size()), instance);
                installed = true;
            }
            catch (Exception var1)
            {
                failed = true;
                KirUtil.log("Could not add Kirmod's block models, Legacy chests, Legacy Storage Blocks, Sticky Piston Sides and Portal Width are unavailable", var1);
            }
        }

        return installed;
    }

    /**
     * Has the game draw a chest block from the models (mapper names each block state's model) while Legacy chests are
     * on, and as a built-in block, like vanilla's chests, while they are off.
     */
    static void addChest(Block block, IStateMapper mapper)
    {
        BlockModelShapes var2 = Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes();
        var2.registerBlockWithStateMapper(block, mapper);
        chests.add(block);
        setChestsBuiltIn(var2, !legacyChests);
    }

    private static void setChestsBuiltIn(BlockModelShapes shapes, boolean builtIn)
    {
        try
        {
            Set var2 = (Set)fieldBuiltInBlocks.get(shapes.getBlockStateMapper());

            if (builtIn)
            {
                var2.addAll(chests);
            }
            else
            {
                var2.removeAll(chests);
            }
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not change how chests are drawn", var3);
        }
    }

    /** 20 times a second: loads the models again once what they should be changed. */
    static void update(Minecraft mc)
    {
        if (!installed || !KirCompat.texturesReady(mc) || mc.getBlockRendererDispatcher() == null)
        {
            return;
        }

        boolean var1 = mod_Kirmod.CHEST_MODELS.wantsLegacyChests();
        boolean var2 = var1 && mod_Kirmod.FESTIVE_CHESTS.isFestive();
        boolean var3 = mod_Kirmod.STORAGE_BLOCKS.useLegacyTextures();
        boolean var4 = var3 && mod_Kirmod.RUBIES.showRubies();
        boolean var5 = mod_Kirmod.STICKY_PISTONS.useStickySide();
        int var6 = mod_Kirmod.PORTAL_WIDTH.widthValue();

        if (var1 == legacyChests && var2 == festiveChests && var3 == legacyStorage && var4 == rubyStorage && var5 == stickySides && var6 == portalWidth)
        {
            return;
        }

        legacyChests = var1;
        festiveChests = var2;
        legacyStorage = var3;
        rubyStorage = var4;
        stickySides = var5;
        portalWidth = var6;
        setChestsBuiltIn(mc.getBlockRendererDispatcher().getBlockModelShapes(), !var1);

        try
        {
            mc.refreshResources();
        }
        catch (Exception var7)
        {
            KirUtil.log("Could not load the block models again", var7);
        }
    }

    /** One file of the pack, or null: a path under assets/minecraft/ ("models/block/iron_block.json"). */
    private static String file(String path)
    {
        String var1 = null;

        if (legacyChests)
        {
            var1 = KirModuleChests.model(path, festiveChests);
        }

        if (var1 == null && legacyStorage)
        {
            var1 = KirModuleStorageBlocks.model(path, rubyStorage);
        }

        if (var1 == null && stickySides)
        {
            var1 = KirModuleStickyPistons.model(path);
        }

        if (var1 == null && portalWidth != 0)
        {
            var1 = KirModulePortalWidth.model(path, portalWidth);
        }

        return var1;
    }

    /** A file of the packs under this one (the game's, or a resource pack's), as text; null if there is none. */
    static String readVanilla(String path)
    {
        try
        {
            InputStream var1 = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(path)).getInputStream();

            try
            {
                ByteArrayOutputStream var2 = new ByteArrayOutputStream();
                byte[] var3 = new byte[4096];
                int var4;

                while ((var4 = var1.read(var3)) > 0)
                {
                    var2.write(var3, 0, var4);
                }

                return new String(var2.toByteArray(), "UTF-8");
            }
            finally
            {
                var1.close();
            }
        }
        catch (Exception var8)
        {
            KirUtil.log("Could not read " + path, var8);
            return null;
        }
    }

    /** A block model of a full block with a texture per side (down, up, north, south, west, east), blocks/NAME each. */
    static String cube(String particle, String[] sides)
    {
        String[] var2 = new String[] {"down", "up", "north", "south", "west", "east"};
        StringBuilder var3 = new StringBuilder("{\"parent\":\"block/cube\",\"textures\":{\"particle\":\"blocks/").append(particle).append('"');

        for (int var4 = 0; var4 < 6; ++var4)
        {
            var3.append(",\"").append(var2[var4]).append("\":\"blocks/").append(sides[var4]).append('"');
        }

        return var3.append("}}").toString();
    }

    /** An item model drawn as a block model ("block/NAME"), held as the game holds blocks. */
    static String itemOf(String blockModel)
    {
        return "{\"parent\":\"" + blockModel + "\",\"display\":{\"thirdperson\":{\"rotation\":[10,-45,170],\"translation\":[0,1.5,-2.75],\"scale\":[0.375,0.375,0.375]}}}";
    }

    public InputStream getInputStream(ResourceLocation location) throws IOException
    {
        String var2 = "minecraft".equals(location.getResourceDomain()) ? file(location.getResourcePath()) : null;

        if (var2 == null)
        {
            throw new FileNotFoundException(location.toString());
        }

        return new ByteArrayInputStream(var2.getBytes("UTF-8"));
    }

    public boolean resourceExists(ResourceLocation location)
    {
        return "minecraft".equals(location.getResourceDomain()) && file(location.getResourcePath()) != null;
    }

    public Set getResourceDomains()
    {
        return Collections.singleton("minecraft");
    }

    /** No pack.mcmeta: no languages or other sections. */
    public IMetadataSection getPackMetadata(IMetadataSerializer par1IMetadataSerializer, String par2Str) throws IOException
    {
        return null;
    }

    public BufferedImage getPackImage() throws IOException
    {
        throw new FileNotFoundException("pack.png");
    }

    public String getPackName()
    {
        return "Kirmod block models";
    }
}
