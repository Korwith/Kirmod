//#if MC >= 1.5
package net.minecraft.src;

/**
 * Sticky Piston Sides: "On" gives sticky pistons a side texture of their own, with the wooden head painted
 * slime green, so they can be told from normal pistons from the side. In vanilla both use piston_side.
 *
 * The sticky piston block is swapped for a subclass that returns the new icon for its sides, and the piston
 * head for one that does the same for a sticky head (metadata bit 8), so an extended or moving sticky piston
 * matches. From 1.5 (layers/atlas-textures has the one before): the icon is kirmod_sticky_piston_side
 * (kirmod/sticky_piston_side.png, exported to textures/blocks/ by ci/layout.py), registered when the texture map is
 * stitched. From 1.8, where blocks are drawn from models, the blocks stay vanilla's and KirBlockModels serves sticky
 * piston models with that side: the piston, its inventory model, and the head, whose arm keeps piston_side as 1.7's
 * renderer draws it (vanilla's head models take the arm from the side texture too, so the head's model is vanilla's
 * with the arm's faces on a texture of their own).
 */
public class KirModuleStickyPistons extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final String TEX_STICKY_SIDE = KirModuleChests.TEXTURE_DIR + "sticky_piston_side.png";

    /** The sticky side icon; null until the sticky piston registered it. */
//#if MC < 1.7
    static Icon stickySide;
//#elif MC < 1.8
    static IIcon stickySide;
//#endif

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
//#if MC < 1.8
        return this.getValue() == 1 && this.available && this.enabled && stickySide != null;
//#else
        return this.getValue() == 1 && this.available && this.enabled;
//#endif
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

    /** For KirBlockModels: a sticky piston model with the sticky side, or null. */
    static String model(String path)
    {
        String var1 = "\"side\":\"blocks/kirmod_sticky_piston_side\"";
        String var2 = "\"platform\":\"blocks/piston_top_sticky\"";

        if (path.equals("models/block/sticky_piston.json"))
        {
            return "{\"parent\":\"block/piston\",\"textures\":{\"bottom\":\"blocks/piston_bottom\"," + var1 + "," + var2 + "}}";
        }

        if (path.equals("models/block/piston_inventory_sticky.json"))
        {
            return "{\"parent\":\"block/cube_bottom_top\",\"textures\":{\"bottom\":\"blocks/piston_bottom\"," + var1 + ",\"top\":\"blocks/piston_top_sticky\"}}";
        }

        if (path.equals("models/block/piston_head_sticky.json") || path.equals("models/block/piston_head_short_sticky.json"))
        {
            String var3 = path.indexOf("short") >= 0 ? "block/kirmod_piston_head_short" : "block/kirmod_piston_head";
            return "{\"parent\":\"" + var3 + "\",\"textures\":{\"unsticky\":\"blocks/piston_top_normal\"," + var1 + ",\"arm\":\"blocks/piston_side\"," + var2 + "}}";
        }

        if (path.equals("models/block/kirmod_piston_head.json") || path.equals("models/block/kirmod_piston_head_short.json"))
        {
            return armOnItsOwn(KirBlockModels.readVanilla(path.replace("kirmod_", "")));
        }

        return null;
    }

    /** A piston head model with "#arm" for "#side" on the faces after its first element (the head itself): the arm's. */
    private static String armOnItsOwn(String model)
    {
        int var1 = model == null ? -1 : model.indexOf("\"from\"");
        int var2 = var1 < 0 ? -1 : model.indexOf("\"from\"", var1 + 1);
        return var2 < 0 ? model : model.substring(0, var2) + model.substring(var2).replace("\"#side\"", "\"#arm\"");
    }
//#else
    public void install()
    {
        try
        {
//#if MC < 1.7
            Block var1 = Block.pistonStickyBase;
            boolean var2 = KirUtil.replaceBlock(var1, new KirBlockStickyPiston(var1.blockID));
            Block var3 = Block.pistonExtension;
            KirUtil.replaceBlock(var3, new KirBlockPistonHead(var3.blockID));
//#else
            Block var1 = Blocks.sticky_piston;
            boolean var2 = KirUtil.replaceBlock(var1, new KirBlockStickyPiston());
            Block var3 = Blocks.piston_head;
            KirUtil.replaceBlock(var3, new KirBlockPistonHead());
//#endif
            this.available = var2;
        }
        catch (Exception var5)
        {
            KirUtil.log("Could not install sticky piston sides", var5);
        }
    }

    public static class KirBlockStickyPiston extends BlockPistonBase
    {
//#if MC < 1.7
        public KirBlockStickyPiston(int par1)
//#else
        public KirBlockStickyPiston()
//#endif
        {
//#if MC < 1.7
            super(KirUtil.constructSlot(par1), true);
//#else
            super(true);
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
            stickySide = par1IconRegister.registerIcon("kirmod_sticky_piston_side");
        }

//#if MC < 1.7
        public Icon getIcon(int par1, int par2)
//#else
        public IIcon getIcon(int par1, int par2)
//#endif
        {
//#if MC < 1.7
            Icon var3 = super.getIcon(par1, par2);
//#else
            IIcon var3 = super.getIcon(par1, par2);
//#endif
            return var3 == this.blockIcon && mod_Kirmod.STICKY_PISTONS.useStickySide() ? stickySide : var3;
        }
    }

    public static class KirBlockPistonHead extends BlockPistonExtension
    {
//#if MC < 1.7
        public KirBlockPistonHead(int par1)
//#else
        public KirBlockPistonHead()
//#endif
        {
//#if MC < 1.7
            super(KirUtil.constructSlot(par1));
//#else
            super();
//#endif
        }

        /** Metadata bit 8 marks the head of a sticky piston; its sides are the piston's side icon. */
//#if MC < 1.7
        public Icon getIcon(int par1, int par2)
//#else
        public IIcon getIcon(int par1, int par2)
//#endif
        {
//#if MC < 1.7
            Icon var3 = super.getIcon(par1, par2);
//#endif
//#if MC < 1.6
            return (par2 & 8) != 0 && var3 == BlockPistonBase.func_94496_b("piston_side") && mod_Kirmod.STICKY_PISTONS.useStickySide() ? stickySide : var3;
//#elif MC < 1.7
            return (par2 & 8) != 0 && var3 == BlockPistonBase.getPistonBaseIcon("piston_side") && mod_Kirmod.STICKY_PISTONS.useStickySide() ? stickySide : var3;
//#else
            IIcon var3 = super.getIcon(par1, par2);
            return (par2 & 8) != 0 && var3 == BlockPistonBase.func_150074_e("piston_side") && mod_Kirmod.STICKY_PISTONS.useStickySide() ? stickySide : var3;
//#endif
        }
    }
//#endif
}
//#endif
