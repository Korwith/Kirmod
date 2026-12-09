package net.minecraft.src;

/**
 * Sticky Piston Sides: "On" gives sticky pistons a side texture of their own, with the wooden head painted
 * slime green, so they can be told from normal pistons from the side. In vanilla both use piston_side.
 *
 * The sticky piston block is swapped for a subclass that returns the new icon for its sides, and the piston
 * head for one that does the same for a sticky head (metadata bit 8), so an extended or moving sticky piston
 * matches. Minecraft 1.5.2's copy: the icon is kirmod_sticky_piston_side (kirmod/sticky_piston_side.png,
 * exported to textures/blocks/ by ci/layout.py), registered when the texture map is stitched.
 */
public class KirModuleStickyPistons extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final String TEX_STICKY_SIDE = KirModuleChests.TEXTURE_DIR + "sticky_piston_side.png";

    /** The sticky side icon; null until the sticky piston registered it. */
    static IIcon stickySide;

    private boolean available = false;

    public KirModuleStickyPistons()
    {
        super("stickyPistonSides", "Sticky Piston Sides", "Sticky Sides", 0, "stickysides", "stickypistons");
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Gives sticky pistons their own side texture, with a slime green head, so you can tell them from normal pistons from the side.",
            describeValue("Off", "sticky pistons look like normal pistons from the side, as in vanilla."),
            describeValue("On", "the head of a sticky piston is green on its sides too, extended or not."),
            note("Texture from Programmer Art Redstone Tweaks (Vanilla Tweaks' Sticky Piston Sides).")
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

    public boolean useStickySide()
    {
        return this.getValue() == 1 && this.available && this.enabled && stickySide != null;
    }

    protected void onValueChanged()
    {
        KirUtil.reloadRenderers();
    }

    public void install()
    {
        try
        {
            Block var1 = Blocks.sticky_piston;
            boolean var2 = KirUtil.replaceBlock(var1, new KirBlockStickyPiston());
            Block var3 = Blocks.piston_head;
            KirUtil.replaceBlock(var3, new KirBlockPistonHead());
            this.available = var2;
        }
        catch (Exception var5)
        {
            KirUtil.log("Could not install sticky piston sides", var5);
        }
    }

    public static class KirBlockStickyPiston extends BlockPistonBase
    {
        public KirBlockStickyPiston()
        {
            super(true);
        }

        public void registerBlockIcons(IIconRegister par1IconRegister)
        {
            super.registerBlockIcons(par1IconRegister);
            stickySide = par1IconRegister.registerIcon("kirmod_sticky_piston_side");
        }

        public IIcon getIcon(int par1, int par2)
        {
            IIcon var3 = super.getIcon(par1, par2);
            return var3 == this.blockIcon && mod_Kirmod.STICKY_PISTONS.useStickySide() ? stickySide : var3;
        }
    }

    public static class KirBlockPistonHead extends BlockPistonExtension
    {
        public KirBlockPistonHead()
        {
            super();
        }

        /** Metadata bit 8 marks the head of a sticky piston; its sides are the piston's side icon. */
        public IIcon getIcon(int par1, int par2)
        {
            IIcon var3 = super.getIcon(par1, par2);
            return (par2 & 8) != 0 && var3 == BlockPistonBase.func_150074_e("piston_side") && mod_Kirmod.STICKY_PISTONS.useStickySide() ? stickySide : var3;
        }
    }
}
