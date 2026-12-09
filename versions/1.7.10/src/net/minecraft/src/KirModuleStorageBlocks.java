package net.minecraft.src;

/**
 * Legacy Storage Blocks: "On" draws iron, gold, diamond and emerald blocks with the old Beta 1.1 tiles: a
 * shaded lower half on each side and a darker bottom.
 *
 * The four blocks are swapped for KirBlockStorage, which has a top, side and bottom tile of its own.
 * Minecraft 1.5.2's copy: the tiles are icons (kirmod_storage_iron_top and so on, exported to
 * textures/blocks/ by ci/layout.py), registered when the texture map is stitched; with Rubies on, the emerald
 * block uses the ruby ones (kirmod_ruby_ruby_top...). Rubies' plain Ruby Block is drawn into vanilla's
 * blockEmerald icon by KirIconOverride.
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

    protected void onValueChanged()
    {
        KirUtil.reloadRenderers();
    }

    public void install()
    {
        try
        {
            boolean var1 = replace(Blocks.iron_block, "iron");
            boolean var2 = replace(Blocks.gold_block, "gold");
            boolean var3 = replace(Blocks.diamond_block, "diamond");
            boolean var4 = replace(Blocks.emerald_block, "emerald");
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
        return KirUtil.replaceBlock(original, new KirBlockStorage(original, name));
    }

    public static class KirBlockStorage extends BlockCompressed
    {
        /** "iron", "gold", "diamond" or "emerald". */
        private final String name;

        /** Top, side and bottom; for the emerald block also the ruby ones. Null until registered. */
        private final IIcon[] icons = new IIcon[3];
        private final IIcon[] rubyIcons = new IIcon[3];

        public KirBlockStorage(Block original, String name)
        {
            super(original.getMapColor(0));
            this.name = name;
        }

        public void registerBlockIcons(IIconRegister par1IconRegister)
        {
            super.registerBlockIcons(par1IconRegister);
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
        public IIcon getIcon(int par1, int par2)
        {
            if (mod_Kirmod.STORAGE_BLOCKS.useLegacyTextures() && this.icons[0] != null)
            {
                IIcon[] var3 = this.rubyIcons[0] != null && mod_Kirmod.RUBIES.showRubies() ? this.rubyIcons : this.icons;
                return var3[par1 == 1 ? 0 : (par1 == 0 ? 2 : 1)];
            }

            return super.getIcon(par1, par2);
        }
    }
}
