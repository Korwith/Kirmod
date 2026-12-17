//#if MC >= 1.5
package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.Map;
//#if MC >= 1.6
import net.minecraft.client.Minecraft;
//#endif

/**
 * Chest Models: "Legacy" draws chests, trapped chests and ender chests as plain 16x16x16 textured blocks with no
 * opening animation, which is also cheaper to render.
 *
 * The chest blocks are swapped for subclasses that switch to the normal block renderer in legacy mode,
 * and their tile entity renderers for ones that draw nothing in legacy mode. The renderers also swap in
 * the Festive Chests textures (KirModuleFestiveChests).
 *
 * From 1.5 (the versions before have their own, in layers/atlas-textures, layers/pre-integrated-server and
 * versions/b1.7.3): the Legacy tiles are icons of their own, kirmod_chest_top and so on (the images are exported to
 * textures/blocks/ by ci/layout.py, assets/minecraft/textures/blocks/ from 1.6, so a texture or resource pack can
 * replace them too), registered by the chest blocks when the texture map is stitched. The festive tiles are icons too
 * (kirmod_festive_*), so Festive Chests switches between them without stitching again. Trapped chests (new in 1.5)
 * use the chest's tiles: Legacy Minecraft had none.
 *
 * From 1.8 blocks are drawn from models: the chest blocks are swapped for ones drawn from a model (render type 3) while
 * Legacy chests are on, and KirBlockModels serves the models, one per facing and per side a double chest's other half
 * is on (the chest's JOIN, worked out in getActualState), with the same tiles as before (chestTile), and item models of
 * the same. The renderers are put in by Festive Chests too (installRenderers, from KirModuleFestiveChests.install),
 * which needs them whether or not this module is enabled.
 */
public class KirModuleChests extends KirModule
{
    private static final String[] VALUES = new String[] {"Normal", "Legacy"};

    /** The Legacy chest images are under this folder of the mod zip; see versions/1.5.2/textures.txt. */
    public static final String TEXTURE_DIR = "/kirmod/";

    /**
     * Festive Chests textures: chest.png, largechest.png and enderchest.png in the layout of /item/, and
     * Legacy tiles named like the plain ones, plus chest_double_top_{west,east,north,south}.png for the
     * halves of a double chest (plain double chests use chest_top.png there).
     */
    public static final String FESTIVE_DIR = TEXTURE_DIR + "festive/";

    /** The Legacy tiles, in the order of the icon arrays (TOP is also what the plain double chest tops use). */
    private static final String[] TILES = new String[] {
        "chest_top", "chest_side", "chest_front", "chest_double_front_left", "chest_double_front_right",
        "chest_double_back_left", "chest_double_back_right", "chest_double_top_west", "chest_double_top_east",
        "chest_double_top_north", "chest_double_top_south", "enderchest_top", "enderchest_side", "enderchest_front"
    };
    private static final int TOP = 0;
    private static final int SIDE = 1;
    private static final int FRONT = 2;
    private static final int DOUBLE_FRONT_LEFT = 3;
    private static final int DOUBLE_FRONT_RIGHT = 4;
    private static final int DOUBLE_BACK_LEFT = 5;
    private static final int DOUBLE_BACK_RIGHT = 6;
    private static final int DOUBLE_TOP_WEST = 7;
    private static final int DOUBLE_TOP_EAST = 8;
    private static final int DOUBLE_TOP_NORTH = 9;
    private static final int DOUBLE_TOP_SOUTH = 10;
    private static final int ENDER_TOP = 11;
    private static final int ENDER_SIDE = 12;
    private static final int ENDER_FRONT = 13;

    /** The Legacy tiles' icons, plain and festive; null until a chest block registered them. */
//#if MC < 1.7
    private static final Icon[] plainIcons = new Icon[TILES.length];
    private static final Icon[] festiveIcons = new Icon[TILES.length];
//#elif MC < 1.8
    private static final IIcon[] plainIcons = new IIcon[TILES.length];
    private static final IIcon[] festiveIcons = new IIcon[TILES.length];
//#endif

//#if MC < 1.7
    private static final Field fieldSpecialRenderers = KirUtil.findField(TileEntityRenderer.class, "specialRendererMap");
//#else
    private static final Field fieldSpecialRenderers = KirUtil.findField(TileEntityRendererDispatcher.class, "mapSpecialRenderers");
//#endif

    private boolean available = false;
//#if MC >= 1.8

    /** Whether Kirmod's chest renderers are in (for Festive Chests). */
    private static boolean renderersInstalled = false;
//#endif

    public KirModuleChests()
    {
        super("chestModels", "Chest Models", "Chest Models", 0, "chests");
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Changes how chests, trapped chests and ender chests are drawn.",
            describeValue("Normal", "vanilla 3D chest models with an opening lid."),
            describeValue("Legacy", "plain full-block chests like old Minecraft, with no lid animation. Faster to draw when there are lots of chests. Trapped chests look like chests.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return this.available;
    }

    /** True when chests render as plain textured cubes (from 1.8: when their models are loaded). */
    public boolean useLegacyChests()
    {
//#if MC < 1.8
        return this.getValue() == 1 && this.available && this.enabled && plainIcons[TOP] != null;
//#else
        return KirBlockModels.legacyChests;
//#endif
    }

//#if MC >= 1.8
    /** Whether Legacy chests are on; KirBlockModels loads their models, and then useLegacyChests says so. */
    public boolean wantsLegacyChests()
    {
        return this.getValue() == 1 && this.available && this.enabled;
    }

//#endif
    /** From 1.8 KirBlockModels loads the models again, which redraws the world. */
    protected void onValueChanged()
    {
//#if MC < 1.8
        KirUtil.reloadRenderers();
//#endif
    }

//#if MC >= 1.8
    /** Puts Kirmod's chest and ender chest renderers in (Festive Chests' textures); returns whether they are in. */
    static boolean installRenderers()
    {
        if (!renderersInstalled && fieldSpecialRenderers != null)
        {
            try
            {
                Map var0 = (Map)fieldSpecialRenderers.get(TileEntityRendererDispatcher.instance);
                TileEntitySpecialRenderer var1 = new KirChestRenderer();
                TileEntitySpecialRenderer var2 = new KirEnderChestRenderer();
                var1.setRendererDispatcher(TileEntityRendererDispatcher.instance);
                var2.setRendererDispatcher(TileEntityRendererDispatcher.instance);
                var0.put(TileEntityChest.class, var1);
                var0.put(TileEntityEnderChest.class, var2);
                renderersInstalled = true;
            }
            catch (Exception var3)
            {
                KirUtil.log("Could not install the chest renderers", var3);
            }
        }

        return renderersInstalled;
    }

//#endif
    public void install()
    {
//#if MC >= 1.8
        if (!installRenderers() || !KirBlockModels.install())
        {
            return;
        }

        try
        {
            boolean var1 = addChest(Blocks.chest, new KirBlockChest(0));
            boolean var2 = addChest(Blocks.trapped_chest, new KirBlockChest(1));
            boolean var3 = addChest(Blocks.ender_chest, new KirBlockEnderChest());
            this.available = var1 && var2 && var3;
        }
        catch (Exception var4)
        {
            KirUtil.log("Could not install legacy chests", var4);
        }
    }

    /** Swaps a chest block for Kirmod's and has KirBlockModels draw it from the Legacy models while they are on. */
    private static boolean addChest(Block original, Block replacement) throws IllegalAccessException
    {
        if (!KirUtil.replaceBlock(original, replacement))
        {
            return false;
        }

        KirBlockModels.addChest(replacement, new StateNames(replacement instanceof KirBlockEnderChest));
        return true;
    }
//#else
        if (fieldSpecialRenderers == null)
        {
            KirUtil.log("Legacy chests are unavailable (tile entity renderers not found)", (Throwable)null);
            return;
        }

        try
        {
//#if MC < 1.7
            boolean var1 = KirUtil.replaceBlock(Block.chest, new KirBlockChest(Block.chest.blockID, 0));
            boolean var2 = KirUtil.replaceBlock(Block.chestTrapped, new KirBlockChest(Block.chestTrapped.blockID, 1));
            boolean var3 = KirUtil.replaceBlock(Block.enderChest, new KirBlockEnderChest(Block.enderChest.blockID));
            Map var4 = (Map)fieldSpecialRenderers.get(TileEntityRenderer.instance);
//#else
            boolean var1 = KirUtil.replaceBlock(Blocks.chest, new KirBlockChest(0));
            boolean var2 = KirUtil.replaceBlock(Blocks.trapped_chest, new KirBlockChest(1));
            boolean var3 = KirUtil.replaceBlock(Blocks.ender_chest, new KirBlockEnderChest());
            Map var4 = (Map)fieldSpecialRenderers.get(TileEntityRendererDispatcher.instance);
//#endif
            TileEntitySpecialRenderer var5 = new KirChestRenderer();
            TileEntitySpecialRenderer var6 = new KirEnderChestRenderer();
//#if MC < 1.7
            var5.setTileEntityRenderer(TileEntityRenderer.instance);
            var6.setTileEntityRenderer(TileEntityRenderer.instance);
//#else
            var5.func_147497_a(TileEntityRendererDispatcher.instance);
            var6.func_147497_a(TileEntityRendererDispatcher.instance);
//#endif
            var4.put(TileEntityChest.class, var5);
            var4.put(TileEntityEnderChest.class, var6);
            this.available = var1 && var2 && var3;
        }
        catch (Exception var7)
        {
            KirUtil.log("Could not install legacy chests", var7);
        }
    }
//#endif

//#if MC < 1.8
    /** Registers the Legacy tiles (called by each chest block; the texture map keeps one icon per name). */
//#if MC < 1.7
    private static void registerTiles(IconRegister register)
//#else
    private static void registerTiles(IIconRegister register)
//#endif
    {
        for (int var1 = 0; var1 < TILES.length; ++var1)
        {
            plainIcons[var1] = register.registerIcon(tileName(var1, false));
            festiveIcons[var1] = register.registerIcon(tileName(var1, true));
        }
    }

//#if MC < 1.7
    private static Icon tile(int index)
//#else
    private static IIcon tile(int index)
//#endif
    {
        return (mod_Kirmod.FESTIVE_CHESTS.isFestive() ? festiveIcons : plainIcons)[index];
    }

    public static class KirBlockChest extends BlockChest
    {
//#if MC < 1.7
        public KirBlockChest(int par1, int par2)
//#else
        public KirBlockChest(int par2)
//#endif
        {
//#if MC < 1.7
            super(KirUtil.constructSlot(par1), par2);
//#else
            super(par2);
//#endif
        }

//#if MC < 1.7
        public void registerIcons(IconRegister par1IconRegister)
//#else
        public void registerBlockIcons(IIconRegister par1IconRegister)
//#endif
        {
//#if MC < 1.7
            super.registerIcons(par1IconRegister);
//#else
            super.registerBlockIcons(par1IconRegister);
//#endif
            registerTiles(par1IconRegister);
        }

        public int getRenderType()
        {
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? 0 : super.getRenderType();
        }

        /** Vanilla's bounds (from 1.4 a chest is smaller than a block); Legacy chests are whole blocks. */
//#if MC < 1.7
        private final double[] vanillaBounds = new double[] {this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ};
//#else
        private final double[] vanillaBounds = new double[] {this.field_149759_B, this.field_149760_C, this.field_149754_D, this.field_149755_E, this.field_149756_F, this.field_149757_G};
//#endif

        public void setBlockBoundsBasedOnState(IBlockAccess par1IBlockAccess, int par2, int par3, int par4)
        {
            if (mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            }
            else
            {
                this.setVanillaBounds();
                super.setBlockBoundsBasedOnState(par1IBlockAccess, par2, par3, par4);
            }
        }

        public void setBlockBoundsForItemRender()
        {
            if (mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            }
            else
            {
                this.setVanillaBounds();
                super.setBlockBoundsForItemRender();
            }
        }

        private void setVanillaBounds()
        {
            this.setBlockBounds((float)this.vanillaBounds[0], (float)this.vanillaBounds[1], (float)this.vanillaBounds[2], (float)this.vanillaBounds[3], (float)this.vanillaBounds[4], (float)this.vanillaBounds[5]);
        }

        public boolean shouldSideBeRendered(IBlockAccess par1IBlockAccess, int par2, int par3, int par4, int par5)
        {
//#if MC < 1.7
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() && par1IBlockAccess.getBlockId(par2, par3, par4) == this.blockID ? false : super.shouldSideBeRendered(par1IBlockAccess, par2, par3, par4, par5);
//#else
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() && par1IBlockAccess.getBlock(par2, par3, par4) == this ? false : super.shouldSideBeRendered(par1IBlockAccess, par2, par3, par4, par5);
//#endif
        }

//#if MC < 1.7
        public Icon getBlockTexture(IBlockAccess par1IBlockAccess, int par2, int par3, int par4, int par5)
//#else
        public IIcon getIcon(IBlockAccess par1IBlockAccess, int par2, int par3, int par4, int par5)
//#endif
        {
//#if MC < 1.7
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? tile(getChestTile(par1IBlockAccess, par2, par3, par4, par5)) : super.getBlockTexture(par1IBlockAccess, par2, par3, par4, par5);
//#else
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? tile(getChestTile(par1IBlockAccess, par2, par3, par4, par5)) : super.getIcon(par1IBlockAccess, par2, par3, par4, par5);
//#endif
        }

        /** Side 0 is the bottom and 1 the top; the item in the inventory uses this too. */
//#if MC < 1.7
        public Icon getIcon(int par1, int par2)
//#else
        public IIcon getIcon(int par1, int par2)
//#endif
        {
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? tile(par1 < 2 ? TOP : (par1 == 3 ? FRONT : SIDE)) : super.getIcon(par1, par2);
        }
    }

    public static class KirBlockEnderChest extends BlockEnderChest
    {
//#if MC < 1.7
        public KirBlockEnderChest(int par1)
//#else
        public KirBlockEnderChest()
//#endif
        {
//#if MC < 1.7
            super(KirUtil.constructSlot(par1));
//#else
            super();
//#endif
        }

//#if MC < 1.7
        public void registerIcons(IconRegister par1IconRegister)
//#else
        public void registerBlockIcons(IIconRegister par1IconRegister)
//#endif
        {
//#if MC < 1.7
            super.registerIcons(par1IconRegister);
//#else
            super.registerBlockIcons(par1IconRegister);
//#endif
            registerTiles(par1IconRegister);
        }

        public int getRenderType()
        {
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? 0 : super.getRenderType();
        }

        /** Vanilla's bounds (from 1.4 a chest is smaller than a block); Legacy chests are whole blocks. */
//#if MC < 1.7
        private final double[] vanillaBounds = new double[] {this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ};
//#else
        private final double[] vanillaBounds = new double[] {this.field_149759_B, this.field_149760_C, this.field_149754_D, this.field_149755_E, this.field_149756_F, this.field_149757_G};
//#endif

        public void setBlockBoundsBasedOnState(IBlockAccess par1IBlockAccess, int par2, int par3, int par4)
        {
            if (mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            }
            else
            {
                this.setVanillaBounds();
                super.setBlockBoundsBasedOnState(par1IBlockAccess, par2, par3, par4);
            }
        }

        public void setBlockBoundsForItemRender()
        {
            if (mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            }
            else
            {
                this.setVanillaBounds();
                super.setBlockBoundsForItemRender();
            }
        }

        private void setVanillaBounds()
        {
            this.setBlockBounds((float)this.vanillaBounds[0], (float)this.vanillaBounds[1], (float)this.vanillaBounds[2], (float)this.vanillaBounds[3], (float)this.vanillaBounds[4], (float)this.vanillaBounds[5]);
        }

//#if MC < 1.7
        public Icon getIcon(int par1, int par2)
//#else
        public IIcon getIcon(int par1, int par2)
//#endif
        {
            if (!mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                return super.getIcon(par1, par2);
            }

            // Metadata is the facing; it is 0 for the item, whose front is side 3.
            int var3 = par2 >= 2 && par2 <= 5 ? par2 : 3;
            return tile(par1 < 2 ? ENDER_TOP : (par1 == var3 ? ENDER_FRONT : ENDER_SIDE));
        }
    }
//#endif

    public static class KirChestRenderer extends TileEntityChestRenderer
    {
//#if MC < 1.8
        public void renderTileEntityAt(TileEntity par1TileEntity, double par2, double par4, double par6, float par8)
        {
            if (!mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                super.renderTileEntityAt(par1TileEntity, par2, par4, par6, par8);
            }
        }
//#else
        public void renderTileEntityAt(TileEntityChest par1TileEntityChest, double par2, double par4, double par6, float par8, int par9)
        {
            if (!mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                super.renderTileEntityAt(par1TileEntityChest, par2, par4, par6, par8, par9);
            }
            else
            {
                drawLegacyDamage(this, par2, par4, par6, par1TileEntityChest.adjacentChestXPos != null ? 2 : 1, par1TileEntityChest.adjacentChestZPos != null ? 2 : 1, par9);
            }
        }

        static ResourceLocation destroyStage(int stage)
        {
            return DESTROY_STAGES[stage];
        }
//#endif

//#if MC < 1.6
        protected void bindTextureByName(String par1Str)
//#else
        protected void bindTexture(ResourceLocation par1ResourceLocation)
//#endif
        {
//#if MC < 1.6
            super.bindTextureByName(getModelTexture(par1Str));
//#else
            bindModelTexture(this, par1ResourceLocation);
        }

        void bindVanillaTexture(ResourceLocation location)
        {
            super.bindTexture(location);
//#endif
        }
    }

    public static class KirEnderChestRenderer extends TileEntityEnderChestRenderer
    {
//#if MC < 1.8
        public void renderTileEntityAt(TileEntity par1TileEntity, double par2, double par4, double par6, float par8)
        {
            if (!mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                super.renderTileEntityAt(par1TileEntity, par2, par4, par6, par8);
            }
        }
//#else
        public void renderTileEntityAt(TileEntityEnderChest par1TileEntityEnderChest, double par2, double par4, double par6, float par8, int par9)
        {
            if (!mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                super.renderTileEntityAt(par1TileEntityEnderChest, par2, par4, par6, par8, par9);
            }
            else
            {
                drawLegacyDamage(this, par2, par4, par6, 1, 1, par9);
            }
        }
//#endif

//#if MC < 1.6
        protected void bindTextureByName(String par1Str)
//#else
        protected void bindTexture(ResourceLocation par1ResourceLocation)
//#endif
        {
//#if MC < 1.6
            super.bindTextureByName(getModelTexture(par1Str));
//#else
            bindModelTexture(this, par1ResourceLocation);
        }

        void bindVanillaTexture(ResourceLocation location)
        {
            super.bindTexture(location);
//#endif
        }
    }

//#if MC >= 1.6
    /** The chest model textures Festive Chests replaces, and its images for them (in the layout of 1.5's /item/). */
    private static final String[] FESTIVE_MODELS = new String[] {
        "textures/entity/chest/normal.png", "chest.png",
        "textures/entity/chest/normal_double.png", "largechest.png",
        "textures/entity/chest/ender.png", "enderchest.png"
    };

//#endif
    /**
     * Binds the texture to draw a chest model with in place of a vanilla one: Festive Chests' for the plain chests and
     * ender chests (trapped chests and the game's own Christmas chests stay as they are).
     */
//#if MC < 1.6
    private static String getModelTexture(String path)
//#else
    private static void bindModelTexture(TileEntitySpecialRenderer renderer, ResourceLocation location)
//#endif
    {
//#if MC < 1.6
        return mod_Kirmod.FESTIVE_CHESTS.isFestive() && path.startsWith("/item/") && path.indexOf('/', 6) < 0 && !path.startsWith("/item/xmas") && !path.startsWith("/item/largexmas") ? FESTIVE_DIR + path.substring(6) : path;
//#else
        if (mod_Kirmod.FESTIVE_CHESTS.isFestive() && location != null && "minecraft".equals(location.getResourceDomain()))
        {
            for (int var2 = 0; var2 < FESTIVE_MODELS.length; var2 += 2)
            {
                if (FESTIVE_MODELS[var2].equals(location.getResourcePath()))
                {
                    KirCompat.bindTexture(Minecraft.getMinecraft(), FESTIVE_DIR + FESTIVE_MODELS[var2 + 1]);
                    return;
                }
            }
        }

        if (renderer instanceof KirChestRenderer)
        {
            ((KirChestRenderer)renderer).bindVanillaTexture(location);
        }
        else
        {
            ((KirEnderChestRenderer)renderer).bindVanillaTexture(location);
        }
//#endif
    }

//#if MC < 1.8
    /** Legacy tile for one face of a chest in the world, joining double chests (of the same block only). */
    private static int getChestTile(IBlockAccess world, int x, int y, int z, int side)
    {
//#if MC < 1.7
        int var5 = world.getBlockId(x, y, z);
//#else
        Block var5 = world.getBlock(x, y, z);
//#endif
        int var6 = world.getBlockMetadata(x, y, z);
        int var7 = var6 >= 2 && var6 <= 5 ? var6 : 3;
        int var8 = 0;
        int var9 = 0;

//#if MC < 1.7
        if (world.getBlockId(x - 1, y, z) == var5)
//#else
        if (world.getBlock(x - 1, y, z) == var5)
//#endif
        {
            var8 = -1;
        }
//#if MC < 1.7
        else if (world.getBlockId(x + 1, y, z) == var5)
//#else
        else if (world.getBlock(x + 1, y, z) == var5)
//#endif
        {
            var8 = 1;
        }
//#if MC < 1.7
        else if (world.getBlockId(x, y, z - 1) == var5)
//#else
        else if (world.getBlock(x, y, z - 1) == var5)
//#endif
        {
            var9 = -1;
        }
//#if MC < 1.7
        else if (world.getBlockId(x, y, z + 1) == var5)
//#else
        else if (world.getBlock(x, y, z + 1) == var5)
//#endif
        {
            var9 = 1;
        }

        return chestTile(var7, var8, var9, side);
    }
//#endif

    /**
     * The icon (from 1.8 the texture under blocks/) of a Legacy tile: kirmod_festive_* when festive, otherwise kirmod_*,
     * whose double chest tops are the single chest's.
     */
    private static String tileName(int index, boolean festive)
    {
        return festive ? "kirmod_festive_" + TILES[index] : "kirmod_" + TILES[index >= DOUBLE_TOP_WEST && index <= DOUBLE_TOP_SOUTH ? TOP : index];
    }

    /**
     * The Legacy tile of one side (0 the bottom, 1 the top, 2 to 5 north, south, west, east) of a chest whose front is on
     * side facing, with the other half of its double chest dx, dz away (both 0 for a single chest).
     */
    private static int chestTile(int facing, int dx, int dz, int side)
    {
        if (side < 2)
        {
            // Top and bottom: the half on the side away from the other chest.
            return dx != 0 ? (dx < 0 ? DOUBLE_TOP_EAST : DOUBLE_TOP_WEST) : (dz < 0 ? DOUBLE_TOP_SOUTH : (dz > 0 ? DOUBLE_TOP_NORTH : TOP));
        }

        if (dx == 0 && dz == 0)
        {
            return side == facing ? FRONT : SIDE;
        }

        // The ends of a double chest use the single chest side.
        if (dx != 0 ? side == 4 || side == 5 : side == 2 || side == 3)
        {
            return SIDE;
        }

        // Direction to the right of someone looking at this face from outside.
        int var4 = side == 3 ? 1 : (side == 2 ? -1 : 0);
        int var5 = side == 4 ? 1 : (side == 5 ? -1 : 0);
        boolean var6 = dx * var4 + dz * var5 < 0;
        return side == facing ? (var6 ? DOUBLE_FRONT_RIGHT : DOUBLE_FRONT_LEFT) : (var6 ? DOUBLE_BACK_RIGHT : DOUBLE_BACK_LEFT);
    }
//#if MC >= 1.8

    /** The horizontal facings by name, in the order of their side numbers (2 to 5). */
    private static final String[] FACINGS = new String[] {"north", "south", "west", "east"};

    /** Where a double chest's other half is, by KirBlockChest.JOIN: none, west, east, north, south (x and z). */
    private static final int[] JOIN_X = new int[] {0, -1, 1, 0, 0};
    private static final int[] JOIN_Z = new int[] {0, 0, 0, -1, 1};

    /**
     * Names the Legacy model of each chest block state for the game (while Legacy chests are on): the variant
     * "north_0" (facing and JOIN) of the block state file kirmod_legacy_chest, or "north" of kirmod_legacy_ender_chest.
     */
    static class StateNames extends StateMapperBase
    {
        private final boolean ender;

        StateNames(boolean ender)
        {
            this.ender = ender;
        }

        protected ModelResourceLocation getModelResourceLocation(IBlockState state)
        {
            if (this.ender)
            {
                return new ModelResourceLocation("minecraft:kirmod_legacy_ender_chest", ((EnumFacing)state.getValue(BlockEnderChest.FACING)).getName());
            }

            return new ModelResourceLocation("minecraft:kirmod_legacy_chest", ((EnumFacing)state.getValue(BlockChest.FACING)).getName() + "_" + state.getValue(KirBlockChest.JOIN));
        }
    }

    /**
     * For KirBlockModels: the Legacy block states, block models (kirmod_chest_<facing>_<join>, kirmod_ender_chest_<facing>,
     * a full block with a tile per side) and the item models of chests, trapped chests and ender chests; null for another path.
     */
    static String model(String path, boolean festive)
    {
        if (path.equals("blockstates/kirmod_legacy_chest.json") || path.equals("blockstates/kirmod_legacy_ender_chest.json"))
        {
            boolean var2 = path.indexOf("ender") >= 0;
            StringBuilder var3 = new StringBuilder();

            for (int var4 = 0; var4 < FACINGS.length; ++var4)
            {
                for (int var5 = 0; var5 < (var2 ? 1 : JOIN_X.length); ++var5)
                {
                    String var6 = var2 ? FACINGS[var4] : FACINGS[var4] + "_" + var5;
                    var3.append(var3.length() > 0 ? "," : "").append('"').append(var6).append("\":{\"model\":\"").append(var2 ? "kirmod_ender_chest_" : "kirmod_chest_").append(var6).append("\"}");
                }
            }

            return "{\"variants\":{" + var3 + "}}";
        }

        if (path.startsWith("models/block/kirmod_chest_") || path.startsWith("models/block/kirmod_ender_chest_"))
        {
            boolean var7 = path.startsWith("models/block/kirmod_ender_chest_");
            String[] var8 = path.substring(path.lastIndexOf('/') + 1, path.length() - 5).split("_");
            int var9 = indexOf(FACINGS, var8[var7 ? 3 : 2]);
            int var10 = var7 ? 0 : (var8.length > 3 && var8[3].length() == 1 ? var8[3].charAt(0) - '0' : -1);

            if (var9 < 0 || var10 < 0 || var10 >= JOIN_X.length)
            {
                return null;
            }

            String[] var11 = new String[6];

            for (int var12 = 0; var12 < 6; ++var12)
            {
                int var13 = var7 ? (var12 < 2 ? ENDER_TOP : (var12 == var9 + 2 ? ENDER_FRONT : ENDER_SIDE)) : chestTile(var9 + 2, JOIN_X[var10], JOIN_Z[var10], var12);
                var11[var12] = tileName(var13, festive);
            }

            return KirBlockModels.cube(tileName(var7 ? ENDER_SIDE : SIDE, festive), var11);
        }

        if (path.equals("models/item/chest.json") || path.equals("models/item/trapped_chest.json"))
        {
            return KirBlockModels.itemOf("block/kirmod_chest_north_0");
        }

        return path.equals("models/item/ender_chest.json") ? KirBlockModels.itemOf("block/kirmod_ender_chest_north") : null;
    }

    private static int indexOf(String[] names, String name)
    {
        for (int var2 = 0; var2 < names.length; ++var2)
        {
            if (names[var2].equals(name))
            {
                return var2;
            }
        }

        return -1;
    }

    /**
     * The chest and trapped chest (1.8): drawn from the Legacy models while they are loaded, as a full block, with no
     * side drawn between the halves of a double chest; JOIN says where the other half is (only in the state the game
     * draws, from getActualState; a chest is kept in the world by its facing alone).
     */
    public static class KirBlockChest extends BlockChest
    {
        public static final PropertyInteger JOIN = PropertyInteger.create("kirmod_join", 0, 4);

        public KirBlockChest(int par1)
        {
            super(par1);
        }

        protected BlockState createBlockState()
        {
            return new BlockState(this, new IProperty[] {FACING, JOIN});
        }

        public int getRenderType()
        {
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? 3 : super.getRenderType();
        }

        public IBlockState getActualState(IBlockState par1IBlockState, IBlockAccess par2IBlockAccess, BlockPos par3BlockPos)
        {
            if (!mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                return par1IBlockState;
            }

            int var4 = par2IBlockAccess.getBlockState(par3BlockPos.west()).getBlock() == this ? 1 : (par2IBlockAccess.getBlockState(par3BlockPos.east()).getBlock() == this ? 2 : (par2IBlockAccess.getBlockState(par3BlockPos.north()).getBlock() == this ? 3 : (par2IBlockAccess.getBlockState(par3BlockPos.south()).getBlock() == this ? 4 : 0)));
            return par1IBlockState.withProperty(JOIN, Integer.valueOf(var4));
        }

        public void setBlockBoundsBasedOnState(IBlockAccess par1IBlockAccess, BlockPos par2BlockPos)
        {
            if (mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            }
            else
            {
                super.setBlockBoundsBasedOnState(par1IBlockAccess, par2BlockPos);
            }
        }

        public boolean shouldSideBeRendered(IBlockAccess par1IBlockAccess, BlockPos par2BlockPos, EnumFacing par3EnumFacing)
        {
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() && par1IBlockAccess.getBlockState(par2BlockPos).getBlock() == this ? false : super.shouldSideBeRendered(par1IBlockAccess, par2BlockPos, par3EnumFacing);
        }
    }

    /** The ender chest (1.8): drawn from the Legacy models while they are loaded, as a full block. */
    public static class KirBlockEnderChest extends BlockEnderChest
    {
        /** Vanilla's bounds (smaller than a block), which BlockEnderChest only sets once. */
        private final double[] vanillaBounds = new double[] {this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ};

        public KirBlockEnderChest()
        {
            super();
        }

        public int getRenderType()
        {
            return mod_Kirmod.CHEST_MODELS.useLegacyChests() ? 3 : super.getRenderType();
        }

        public void setBlockBoundsBasedOnState(IBlockAccess par1IBlockAccess, BlockPos par2BlockPos)
        {
            if (mod_Kirmod.CHEST_MODELS.useLegacyChests())
            {
                this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
            }
            else
            {
                this.setBlockBounds((float)this.vanillaBounds[0], (float)this.vanillaBounds[1], (float)this.vanillaBounds[2], (float)this.vanillaBounds[3], (float)this.vanillaBounds[4], (float)this.vanillaBounds[5]);
            }
        }
    }

    /**
     * What a chest's tile entity renderer draws of a Legacy chest (1.8), which the world renderer leaves to it: the
     * cracks while it is being broken (destroyStage 0 to 9; -1 otherwise), over the whole block, or both blocks of a
     * double chest (the world renderer passes its west or north half: the other is sizeX or sizeZ 2 away).
     */
    private static void drawLegacyDamage(TileEntitySpecialRenderer renderer, double x, double y, double z, int sizeX, int sizeZ, int destroyStage)
    {
        if (destroyStage < 0)
        {
            return;
        }

        if (renderer instanceof KirChestRenderer)
        {
            ((KirChestRenderer)renderer).bindVanillaTexture(KirChestRenderer.destroyStage(destroyStage));
        }
        else
        {
            ((KirEnderChestRenderer)renderer).bindVanillaTexture(KirChestRenderer.destroyStage(destroyStage));
        }

        double var9 = x + (double)sizeX;
        double var11 = y + 1.0D;
        double var13 = z + (double)sizeZ;
        Tessellator var15 = Tessellator.instance;
        var15.startDrawingQuads();
        var15.addVertexWithUV(x, y, z, 0.0D, 0.0D);
        var15.addVertexWithUV(var9, y, z, 1.0D, 0.0D);
        var15.addVertexWithUV(var9, y, var13, 1.0D, 1.0D);
        var15.addVertexWithUV(x, y, var13, 0.0D, 1.0D);
        var15.addVertexWithUV(x, var11, var13, 0.0D, 1.0D);
        var15.addVertexWithUV(var9, var11, var13, 1.0D, 1.0D);
        var15.addVertexWithUV(var9, var11, z, 1.0D, 0.0D);
        var15.addVertexWithUV(x, var11, z, 0.0D, 0.0D);
        var15.addVertexWithUV(var9, var11, z, 0.0D, 0.0D);
        var15.addVertexWithUV(var9, y, z, 0.0D, 1.0D);
        var15.addVertexWithUV(x, y, z, 1.0D, 1.0D);
        var15.addVertexWithUV(x, var11, z, 1.0D, 0.0D);
        var15.addVertexWithUV(x, var11, var13, 0.0D, 0.0D);
        var15.addVertexWithUV(x, y, var13, 0.0D, 1.0D);
        var15.addVertexWithUV(var9, y, var13, 1.0D, 1.0D);
        var15.addVertexWithUV(var9, var11, var13, 1.0D, 0.0D);
        var15.addVertexWithUV(x, var11, z, 0.0D, 0.0D);
        var15.addVertexWithUV(x, y, z, 0.0D, 1.0D);
        var15.addVertexWithUV(x, y, var13, 1.0D, 1.0D);
        var15.addVertexWithUV(x, var11, var13, 1.0D, 0.0D);
        var15.addVertexWithUV(var9, var11, var13, 0.0D, 0.0D);
        var15.addVertexWithUV(var9, y, var13, 0.0D, 1.0D);
        var15.addVertexWithUV(var9, y, z, 1.0D, 1.0D);
        var15.addVertexWithUV(var9, var11, z, 1.0D, 0.0D);
        var15.draw();
    }
//#endif
}
//#endif
