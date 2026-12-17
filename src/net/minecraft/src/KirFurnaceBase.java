package net.minecraft.src;

import java.lang.reflect.Method;

/**
 * A furnace tile entity with its state under the same names in every version, for Efficient Furnaces' KirFurnace. The
 * furnace fields have searge names in 1.7's MCP, and are private from 1.8, where an item takes as long to smelt as
 * getCookTime says (cookTotal; 200 ticks for every item in vanilla) and the tick is update() (tick).
 */
public class KirFurnaceBase extends TileEntityFurnace
{
    /** TileEntityFurnace.canSmelt, which is private. */
//#if MC < 1.7
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "canSmelt");
//#elif MC < 1.8
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "func_145948_k");
//#else
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "canSmelt");
    private static final java.lang.reflect.Field BURN_TIME = KirUtil.findField(TileEntityFurnace.class, "furnaceBurnTime");
    private static final java.lang.reflect.Field COOK_TIME = KirUtil.findField(TileEntityFurnace.class, "cookTime");
    private static final java.lang.reflect.Field TOTAL_COOK_TIME = KirUtil.findField(TileEntityFurnace.class, "totalCookTime");
    private static final java.lang.reflect.Field STACKS = KirUtil.findField(TileEntityFurnace.class, "furnaceItemStacks");
//#endif

//#if MC < b1.0
    /** The furnace's times, private in Alpha. */
    private static final java.lang.reflect.Field BURN_TIME = KirUtil.findField(TileEntityFurnace.class, "furnaceBurnTime");
    private static final java.lang.reflect.Field COOK_TIME = KirUtil.findField(TileEntityFurnace.class, "furnaceCookTime");

//#endif
    static boolean isAvailable()
    {
//#if MC < b1.0
        return CAN_SMELT != null && BURN_TIME != null && COOK_TIME != null;
//#elif MC < 1.8
        return CAN_SMELT != null;
//#else
        return CAN_SMELT != null && BURN_TIME != null && COOK_TIME != null && TOTAL_COOK_TIME != null && STACKS != null;
//#endif
    }

    /** Ticks the fuel in the furnace still burns. */
    protected int burnTime()
    {
//#if MC < b1.0
        return KirUtil.getInt(BURN_TIME, this, 0);
//#elif MC < 1.7
        return this.furnaceBurnTime;
//#elif MC < 1.8
        return this.field_145956_a;
//#else
        return KirUtil.getInt(BURN_TIME, this, 0);
//#endif
    }

    protected void setBurnTime(int ticks)
    {
//#if MC < b1.0
        KirUtil.setInt(BURN_TIME, this, ticks);
//#elif MC < 1.7
        this.furnaceBurnTime = ticks;
//#elif MC < 1.8
        this.field_145956_a = ticks;
//#else
        KirUtil.setInt(BURN_TIME, this, ticks);
//#endif
    }

    /** Ticks the item being smelted has cooked; 200 smelts it. */
    protected int cookTime()
    {
//#if MC < b1.0
        return KirUtil.getInt(COOK_TIME, this, 0);
//#elif MC < 1.7
        return this.furnaceCookTime;
//#elif MC < 1.8
        return this.field_145961_j;
//#else
        return KirUtil.getInt(COOK_TIME, this, 0);
//#endif
    }

    protected void setCookTime(int ticks)
    {
//#if MC < b1.0
        KirUtil.setInt(COOK_TIME, this, ticks);
//#elif MC < 1.7
        this.furnaceCookTime = ticks;
//#elif MC < 1.8
        this.field_145961_j = ticks;
//#else
        KirUtil.setInt(COOK_TIME, this, ticks);
//#endif
    }

    /** Ticks an item takes to smelt: 200 (from 1.8 what getCookTime said for the item in the furnace). */
    protected int cookTotal()
    {
//#if MC < 1.8
        return 200;
//#else
        return KirUtil.getInt(TOTAL_COOK_TIME, this, 200);
//#endif
    }

    /** One tick of the furnace's own update (updateEntity; update from 1.8). */
    protected void vanillaTick()
    {
//#if MC < 1.8
        super.updateEntity();
//#else
        super.update();
//#endif
    }

    /** Turns one input into its result (from 1.8 after taking the next item's smelting time, as update() does). */
    protected void smelt()
    {
//#if MC < 1.7
        this.smeltItem();
//#elif MC < 1.8
        this.func_145949_j();
//#else
        try
        {
            ItemStack[] var1 = (ItemStack[])STACKS.get(this);
            TOTAL_COOK_TIME.setInt(this, this.getCookTime(var1[0]));
        }
        catch (IllegalAccessException var2)
        {
            throw new RuntimeException(var2);
        }

        this.smeltItem();
//#endif
    }

    protected boolean canSmeltNow()
    {
        try
        {
            return ((Boolean)CAN_SMELT.invoke(this, new Object[0])).booleanValue();
        }
        catch (Exception var2)
        {
            throw new RuntimeException("Kirmod could not call TileEntityFurnace.canSmelt", var2);
        }
    }

    /** Whether this is the client's copy of the furnace. */
    protected boolean isClientSide()
    {
//#if MC < a1.2
        return KirCompat.isRemote(this.world);
//#elif MC < 1.2
        return KirCompat.isRemote(this.worldObj);
//#elif MC < 1.7
        return this.worldObj.isRemote;
//#elif MC < 1.8
        return this.worldObj.isClient;
//#else
        return this.worldObj.isRemote;
//#endif
    }

    protected int tileX()
    {
//#if MC < a1.2
        return this.x;
//#elif MC < 1.7
        return this.xCoord;
//#elif MC < 1.8
        return this.field_145851_c;
//#else
        return this.pos.getX();
//#endif
    }

    protected int tileY()
    {
//#if MC < a1.2
        return this.y;
//#elif MC < 1.7
        return this.yCoord;
//#elif MC < 1.8
        return this.field_145848_d;
//#else
        return this.pos.getY();
//#endif
    }

    protected int tileZ()
    {
//#if MC < a1.2
        return this.z;
//#elif MC < 1.7
        return this.zCoord;
//#elif MC < 1.8
        return this.field_145849_e;
//#else
        return this.pos.getZ();
//#endif
    }

    /** Marks the furnace changed, so the world saves it. */
    protected void changed()
    {
//#if MC < 1.8
        this.onInventoryChanged();
//#else
        this.markDirty();
//#endif
    }
}
