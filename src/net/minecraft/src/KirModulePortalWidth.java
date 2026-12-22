//#if MC >= a1.2
package net.minecraft.src;

/**
 * Portal Width: how thick a nether portal's purple sheet is drawn. Vanilla's is 4 pixels thick (0.375 to 0.625 of the
 * block across the portal); "Thin" makes it 1 pixel, "Full Block" fills the block.
 *
 * The portal block is swapped for a subclass (KirUtil.replaceBlock) whose setBlockBoundsBasedOnState lets vanilla pick
 * the portal's direction, then sets the thickness across it. The game draws a portal block with those bounds and
 * outlines it with them; collision is none either way and an entity is in the portal by block position, so only the look
 * changes. Alpha 1.1.2 has no portals (they came with Alpha 1.2), so this module is left out there. From 1.8, where
 * blocks are drawn from models, KirBlockModels also serves the portal's two models (portal_ns, portal_ew) with the
 * thickness changed.
 */
public class KirModulePortalWidth extends KirModule
{
    private static final String[] VALUES = new String[] {"Vanilla", "Thin", "Full Block"};

    /** Half the thickness for each value, in blocks; vanilla's 0.125 for "Vanilla". */
    private static final float[] HALF_WIDTHS = new float[] {0.125F, 0.03125F, 0.5F};

    /** The portal block id (every version keeps it). */
    private static final int PORTAL_ID = 90;

    private boolean available = false;

    public KirModulePortalWidth()
    {
        super("portalWidth", "Portal Width", "Portal Width", 0, "portalwidth", "portalthickness");
    }

    public String getCategory()
    {
        return CATEGORY_NETHER;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How thick the purple sheet of a nether portal is.",
            describeValue("Vanilla", "4 pixels thick, as in vanilla."),
            describeValue("Thin", "1 pixel thick, a flat sheet."),
            describeValue("Full Block", "fills the whole block, flush with the obsidian frame."),
            note("Only the look and the outline change: you go through a portal exactly as before.")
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

    /** Half the portal's thickness in blocks: 0.125 (vanilla) unless set otherwise. */
    public float halfWidth()
    {
        return this.available && this.enabled ? HALF_WIDTHS[this.getValue()] : HALF_WIDTHS[0];
    }

    /** The value the portal is drawn with (0 vanilla): what KirBlockModels loads from 1.8. */
    public int widthValue()
    {
        return this.available && this.enabled ? this.getValue() : 0;
    }

    /** Before 1.8 the chunks are built again with the new bounds; from 1.8 KirBlockModels loads the models again. */
    protected void onValueChanged()
    {
//#if MC < 1.8
        KirUtil.reloadRenderers();
//#endif
    }

    public void install()
    {
        try
        {
            Block var1 = KirCompat.block(PORTAL_ID);

            if (!(var1 instanceof BlockPortal))
            {
                KirUtil.log("Portal Width is unavailable: block " + PORTAL_ID + " is not a portal", (Throwable)null);
                return;
            }

//#if MC < 1.5
            this.available = KirUtil.replaceBlock(var1, new KirBlockPortal(var1.blockID, var1.blockIndexInTexture));
//#elif MC < 1.7
            this.available = KirUtil.replaceBlock(var1, new KirBlockPortal(var1.blockID));
//#else
            this.available = KirUtil.replaceBlock(var1, new KirBlockPortal());
//#endif
//#if MC >= 1.8
            this.available = this.available && KirBlockModels.install();
//#endif
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not install Portal Width", var3);
        }
    }

//#if MC >= 1.8
    /**
     * For KirBlockModels: the portal model with the thickness of value (1 Thin, 2 Full Block), or null. Vanilla's two
     * models with only the "from" and "to" across the portal changed (6 and 10 of 16 in vanilla's). A resource pack the
     * player picks still comes first, as it does over vanilla's models.
     */
    static String model(String path, int value)
    {
        boolean var2 = path.equals("models/block/portal_ns.json");

        if (value == 0 || !var2 && !path.equals("models/block/portal_ew.json"))
        {
            return null;
        }

        float var3 = HALF_WIDTHS[value] * 16.0F;
        String var4 = number(8.0F - var3);
        String var5 = number(8.0F + var3);
        String var6 = var2 ? "[0,0," + var4 + "],\"to\":[16,16," + var5 + "]" : "[" + var4 + ",0,0],\"to\":[" + var5 + ",16,16]";
        String var7 = "{\"uv\":[0,0,16,16],\"texture\":\"#portal\"}";
        String var8 = var2 ? "\"north\":" + var7 + ",\"south\":" + var7 : "\"east\":" + var7 + ",\"west\":" + var7;
        return "{\"textures\":{\"particle\":\"blocks/portal\",\"portal\":\"blocks/portal\"},\"elements\":[{\"from\":" + var6 + ",\"faces\":{" + var8 + "}}]}";
    }

    private static String number(float value)
    {
        return value == (float)(int)value ? Integer.toString((int)value) : Float.toString(value);
    }

//#endif
    /** The portal block, with its thickness across the portal from the setting. */
    public static class KirBlockPortal extends BlockPortal
    {
//#if MC < 1.5
        public KirBlockPortal(int par1, int par2)
//#elif MC < 1.7
        public KirBlockPortal(int par1)
//#else
        public KirBlockPortal()
//#endif
        {
//#if MC < 1.5
            super(KirUtil.constructSlot(par1), par2);
//#elif MC < 1.7
            super(KirUtil.constructSlot(par1));
//#else
            super();
//#endif
        }

//#if MC < 1.8
        public void setBlockBoundsBasedOnState(IBlockAccess par1IBlockAccess, int par2, int par3, int par4)
//#else
        public void setBlockBoundsBasedOnState(IBlockAccess par1IBlockAccess, BlockPos par2BlockPos)
//#endif
        {
//#if MC < 1.8
            super.setBlockBoundsBasedOnState(par1IBlockAccess, par2, par3, par4);
//#else
            super.setBlockBoundsBasedOnState(par1IBlockAccess, par2BlockPos);
//#endif
            float var5 = mod_Kirmod.PORTAL_WIDTH.halfWidth();

            if (var5 == HALF_WIDTHS[0])
            {
                return;
            }

            // Vanilla's sheet spans the whole block along the portal and is thin across it.
//#if MC < 1.4
            boolean var6 = this.maxX - this.minX > 0.5D;
//#else
            boolean var6 = this.getBlockBoundsMaxX() - this.getBlockBoundsMinX() > 0.5D;
//#endif

            if (var6)
            {
                this.setBlockBounds(0.0F, 0.0F, 0.5F - var5, 1.0F, 1.0F, 0.5F + var5);
            }
            else
            {
                this.setBlockBounds(0.5F - var5, 0.0F, 0.0F, 0.5F + var5, 1.0F, 1.0F);
            }
        }
    }
}
//#endif
