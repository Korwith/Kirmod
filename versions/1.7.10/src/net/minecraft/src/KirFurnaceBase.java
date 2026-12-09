package net.minecraft.src;

import java.lang.reflect.Method;

/**
 * A furnace tile entity with its state under the same names in every version (Minecraft 1.7.10 copy), for Efficient
 * Furnaces' KirFurnace. From 1.7 a block has no id of its own to construct with, and makes its tile entity knowing the metadata; the furnace fields have searge names in its MCP.
 */
public class KirFurnaceBase extends TileEntityFurnace
{
    /** TileEntityFurnace.canSmelt, which is private. */
    private static final Method CAN_SMELT = KirUtil.findMethod(TileEntityFurnace.class, "func_145948_k");

    static boolean isAvailable()
    {
        return CAN_SMELT != null;
    }

    /** Ticks the fuel in the furnace still burns. */
    protected int burnTime()
    {
        return this.field_145956_a;
    }

    protected void setBurnTime(int ticks)
    {
        this.field_145956_a = ticks;
    }

    /** Ticks the item being smelted has cooked; 200 smelts it. */
    protected int cookTime()
    {
        return this.field_145961_j;
    }

    protected void setCookTime(int ticks)
    {
        this.field_145961_j = ticks;
    }

    /** Turns one input into its result. */
    protected void smelt()
    {
        this.func_145949_j();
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
        return this.worldObj.isClient;
    }

    protected int tileX()
    {
        return this.field_145851_c;
    }

    protected int tileY()
    {
        return this.field_145848_d;
    }

    protected int tileZ()
    {
        return this.field_145849_e;
    }

    /** Marks the furnace changed, so the world saves it. */
    protected void changed()
    {
        this.onInventoryChanged();
    }
}
