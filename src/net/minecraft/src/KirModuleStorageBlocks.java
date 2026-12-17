//#if MC >= 1.5
package net.minecraft.src;

/**
 * Legacy Storage Blocks: "On" draws iron, gold, diamond and emerald blocks with the old Beta 1.1 tiles: a
 * shaded lower half on each side and a darker bottom.
 *
 * The four blocks are swapped for KirBlockStorage, which has a top, side and bottom tile of its own.
 * From 1.5 (layers/atlas-textures has the one before): the tiles are icons (kirmod_storage_iron_top and so on,
 * exported to textures/blocks/ by ci/layout.py), registered when the texture map is stitched; with Rubies on, the
 * emerald block uses the ruby ones (kirmod_ruby_ruby_top...). Rubies' plain Ruby Block is drawn into vanilla's
 * emerald block icon by KirIconOverride. From 1.8, where blocks are drawn from models, the blocks stay vanilla's and
 * their block models (models/block/iron_block.json...) are replaced by ones with those tiles, which KirBlockModels serves.
 */
public class KirModuleStorageBlocks extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final String TEXTURE_DIR = KirModuleChests.TEXTURE_DIR + "storage/";

    private boolean available = false;

    public KirModuleStorageBlocks()
    {
        super("legacyStorageBlocks", "Legacy Storage Blocks", "Legacy Storage", 0, "storageblocks", "legacystorage");
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Draws iron, gold, diamond and emerald blocks like old Minecraft: a shaded lower half on each side and a darker bottom.",
            describeValue("Off", "the blocks look as in your texture pack."),
            describeValue("On", "the old Beta 1.1 textures, and a matching emerald block. These replace your texture pack's.")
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

    /** True when the storage blocks use the Legacy tiles. */
    public boolean useLegacyTextures()
    {
        return this.getValue() == 1 && this.available && this.enabled;
    }

    /** From 1.8 KirBlockModels loads the models again, which redraws the world. */
    protected void onValueChanged()
    {
//#if MC < 1.8
        KirUtil.reloadRenderers();
//#endif
    }

//#if MC >= 1.8
    public void install()
    {
        this.available = KirBlockModels.install();
    }

    /** For KirBlockModels: a storage block's Legacy model (the ruby tiles on the emerald block when ruby), or null. */
    static String model(String path, boolean ruby)
    {
        String[] var2 = new String[] {"iron", "gold", "diamond", "emerald"};

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            if (path.equals("models/block/" + var2[var3] + "_block.json"))
            {
                String var4 = ruby && var3 == 3 ? "blocks/kirmod_ruby_ruby_" : "blocks/kirmod_storage_" + var2[var3] + "_";
                return "{\"parent\":\"block/cube_bottom_top\",\"textures\":{\"top\":\"" + var4 + "top\",\"side\":\"" + var4 + "side\",\"bottom\":\"" + var4 + "bottom\"}}";
            }
        }

        return null;
    }
//#else
    public void install()
    {
        try
        {
//#if MC < 1.7
            boolean var1 = replace(Block.blockIron, "iron");
            boolean var2 = replace(Block.blockGold, "gold");
            boolean var3 = replace(Block.blockDiamond, "diamond");
            boolean var4 = replace(Block.blockEmerald, "emerald");
//#else
            boolean var1 = replace(Blocks.iron_block, "iron");
            boolean var2 = replace(Blocks.gold_block, "gold");
            boolean var3 = replace(Blocks.diamond_block, "diamond");
            boolean var4 = replace(Blocks.emerald_block, "emerald");
//#endif
            this.available = var1 || var2 || var3 || var4;
        }
        catch (Exception var5)
        {
            KirUtil.log("Could not install legacy storage blocks", var5);
        }
    }

    /** Swaps one storage block for a KirBlockStorage with its three Legacy tiles. */
    private static boolean replace(Block original, String name) throws IllegalAccessException
    {
//#if MC < 1.7
        return KirUtil.replaceBlock(original, new KirBlockStorage(original.blockID, name));
//#else
        return KirUtil.replaceBlock(original, new KirBlockStorage(original, name));
//#endif
    }

//#if MC < 1.7
    public static class KirBlockStorage extends BlockOreStorage
//#else
    public static class KirBlockStorage extends BlockCompressed
//#endif
    {
        /** "iron", "gold", "diamond" or "emerald". */
        private final String name;

        /** Top, side and bottom; for the emerald block also the ruby ones. Null until registered. */
//#if MC < 1.7
        private final Icon[] icons = new Icon[3];
        private final Icon[] rubyIcons = new Icon[3];
//#else
        private final IIcon[] icons = new IIcon[3];
        private final IIcon[] rubyIcons = new IIcon[3];
//#endif

//#if MC < 1.7
        public KirBlockStorage(int par1, String name)
//#else
        public KirBlockStorage(Block original, String name)
//#endif
        {
//#if MC < 1.7
            super(KirUtil.constructSlot(par1));
//#else
            super(original.getMapColor(0));
//#endif
            this.name = name;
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
            String[] var2 = new String[] {"top", "side", "bottom"};

            for (int var3 = 0; var3 < 3; ++var3)
            {
                this.icons[var3] = par1IconRegister.registerIcon("kirmod_storage_" + this.name + "_" + var2[var3]);

                if (this.name.equals("emerald"))
                {
                    this.rubyIcons[var3] = par1IconRegister.registerIcon("kirmod_ruby_ruby_" + var2[var3]);
                }
            }
        }

        /** Side 0 is the bottom and 1 the top; the item in the inventory uses this too. */
//#if MC < 1.7
        public Icon getIcon(int par1, int par2)
//#else
        public IIcon getIcon(int par1, int par2)
//#endif
        {
            if (mod_Kirmod.STORAGE_BLOCKS.useLegacyTextures() && this.icons[0] != null)
            {
//#if MC < 1.7
                Icon[] var3 = this.rubyIcons[0] != null && mod_Kirmod.RUBIES.showRubies() ? this.rubyIcons : this.icons;
//#else
                IIcon[] var3 = this.rubyIcons[0] != null && mod_Kirmod.RUBIES.showRubies() ? this.rubyIcons : this.icons;
//#endif
                return var3[par1 == 1 ? 0 : (par1 == 0 ? 2 : 1)];
            }

            return super.getIcon(par1, par2);
        }
    }
//#endif
}
//#endif
