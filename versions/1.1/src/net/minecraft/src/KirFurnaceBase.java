package net.minecraft.src;

import java.lang.reflect.Method;

/**
 * A furnace tile entity with its state under the same names in every version (Minecraft 1.3.2 copy), for Efficient
 * Furnaces' KirFurnace.
 */
public class KirFurnaceBase extends TileEntityFurnace
{
    /** TileEntityFurnace.canSmelt, which is private. */
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "canSmelt");

    static boolean isAvailable()
    {
        return CAN_SMELT != null;
    }

    /** Ticks the fuel in the furnace still burns. */
    protected int burnTime()
    {
        return this.furnaceBurnTime;
    }

    protected void setBurnTime(int ticks)
    {
        this.furnaceBurnTime = ticks;
    }

    /** Ticks the item being smelted has cooked; 200 smelts it. */
    protected int cookTime()
    {
        return this.furnaceCookTime;
    }

    protected void setCookTime(int ticks)
    {
        this.furnaceCookTime = ticks;
    }

    /** Turns one input into its result. */
    protected void smelt()
    {
        this.smeltItem();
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
        return KirCompat.isRemote(this.worldObj);
    }

    protected int tileX()
    {
        return this.xCoord;
    }

    protected int tileY()
    {
        return this.yCoord;
    }

    protected int tileZ()
    {
        return this.zCoord;
    }

    /** Marks the furnace changed, so the world saves it. */
    protected void changed()
    {
        this.onInventoryChanged();
    }
}
