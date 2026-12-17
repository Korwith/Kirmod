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
 * From 1.8 blocks are drawn from models, and Legacy chests (which need their own models, joining double chests) are
 * not ported yet: Chest Models is unavailable there (mod_Kirmod.markUnsupported), and only the renderers, which Festive
 * Chests needs, are put in (installRenderers, from KirModuleFestiveChests.install).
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

    /** True when chests render as plain textured cubes. */
    public boolean useLegacyChests()
    {
//#if MC < 1.8
        return this.getValue() == 1 && this.available && this.enabled && plainIcons[TOP] != null;
//#else
        return false;
//#endif
    }

    protected void onValueChanged()
    {
        KirUtil.reloadRenderers();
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
        this.available = installRenderers();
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
            boolean var2 = var1 >= DOUBLE_TOP_WEST && var1 <= DOUBLE_TOP_SOUTH;
            plainIcons[var1] = register.registerIcon("kirmod_" + TILES[var2 ? TOP : var1]);
            festiveIcons[var1] = register.registerIcon("kirmod_festive_" + TILES[var1]);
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

        if (side < 2)
        {
            // Top and bottom: the half on the side away from the other chest.
            return var8 != 0 ? (var8 < 0 ? DOUBLE_TOP_EAST : DOUBLE_TOP_WEST) : (var9 < 0 ? DOUBLE_TOP_SOUTH : (var9 > 0 ? DOUBLE_TOP_NORTH : TOP));
        }

        if (var8 == 0 && var9 == 0)
        {
            return side == var7 ? FRONT : SIDE;
        }

        // The ends of a double chest use the single chest side.
        if (var8 != 0 ? side == 4 || side == 5 : side == 2 || side == 3)
        {
            return SIDE;
        }

        // Direction to the right of someone looking at this face from outside.
        int var10 = side == 3 ? 1 : (side == 2 ? -1 : 0);
        int var11 = side == 4 ? 1 : (side == 5 ? -1 : 0);
        boolean var12 = var8 * var10 + var9 * var11 < 0;
        return side == var7 ? (var12 ? DOUBLE_FRONT_RIGHT : DOUBLE_FRONT_LEFT) : (var12 ? DOUBLE_BACK_RIGHT : DOUBLE_BACK_LEFT);
    }
//#endif
}
//#endif
