package net.minecraft.src;

import java.lang.reflect.Method;

/**
 * A furnace tile entity with its state under the same names in every version, for Efficient Furnaces' KirFurnace. The
 * furnace fields have searge names in 1.7's MCP.
 */
public class KirFurnaceBase extends TileEntityFurnace
{
    /** TileEntityFurnace.canSmelt, which is private. */
//#if MC < 1.7
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "canSmelt");
//#else
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "func_145948_k");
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
//#else
        return CAN_SMELT != null;
//#endif
    }

    /** Ticks the fuel in the furnace still burns. */
    protected int burnTime()
    {
//#if MC < b1.0
        return KirUtil.getInt(BURN_TIME, this, 0);
//#elif MC < 1.7
        return this.furnaceBurnTime;
//#else
        return this.field_145956_a;
//#endif
    }

    protected void setBurnTime(int ticks)
    {
//#if MC < b1.0
        KirUtil.setInt(BURN_TIME, this, ticks);
//#elif MC < 1.7
        this.furnaceBurnTime = ticks;
//#else
        this.field_145956_a = ticks;
//#endif
    }

    /** Ticks the item being smelted has cooked; 200 smelts it. */
    protected int cookTime()
    {
//#if MC < b1.0
        return KirUtil.getInt(COOK_TIME, this, 0);
//#elif MC < 1.7
        return this.furnaceCookTime;
//#else
        return this.field_145961_j;
//#endif
    }

    protected void setCookTime(int ticks)
    {
//#if MC < b1.0
        KirUtil.setInt(COOK_TIME, this, ticks);
//#elif MC < 1.7
        this.furnaceCookTime = ticks;
//#else
        this.field_145961_j = ticks;
//#endif
    }

    /** Turns one input into its result. */
    protected void smelt()
    {
//#if MC < 1.7
        this.smeltItem();
//#else
        this.func_145949_j();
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
//#else
        return this.worldObj.isClient;
//#endif
    }

    protected int tileX()
    {
//#if MC < a1.2
        return this.x;
//#elif MC < 1.7
        return this.xCoord;
//#else
        return this.field_145851_c;
//#endif
    }

    protected int tileY()
    {
//#if MC < a1.2
        return this.y;
//#elif MC < 1.7
        return this.yCoord;
//#else
        return this.field_145848_d;
//#endif
    }

    protected int tileZ()
    {
//#if MC < a1.2
        return this.z;
//#elif MC < 1.7
        return this.zCoord;
//#else
        return this.field_145849_e;
//#endif
    }

    /** Marks the furnace changed, so the world saves it. */
    protected void changed()
    {
        this.onInventoryChanged();
    }
}
