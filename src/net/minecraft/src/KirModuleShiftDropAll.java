//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Shift-Drop All: shift-clicking outside the screen while holding a stack throws every stack of that kind
 * away, from the side of the screen the held stack came from (InventoryManagerPlus did this too).
 */
public class KirModuleShiftDropAll extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleShiftDropAll()
    {
        super("shiftDropAll", "Shift-Drop All", "Shift-Drop All", 0, "shiftdropall");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_CLICK_TWEAKS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shift-click outside the inventory screen while holding a stack to throw away every stack of that kind.",
            describeValue("Off", "vanilla: only the held stack is thrown."),
            describeValue("On", "the held stack and every stack like it, from the side it was picked up from (a chest, or your inventory)."),
            note("Off by default, as it is easy to empty a chest by accident."),
            KirInventoryClicks.availabilityNote()
        };
    }

    public boolean isAvailable()
    {
        return KirInteraction.isClientAvailable();
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 1)
        {
            KirInteraction.installClient(mc);
        }
    }

    public boolean onWindowClick(Minecraft mc, int windowId, int slot, int button, boolean shift, EntityPlayer player)
    {
        if (this.getValue() != 1 || slot != -999 || button != 0 || !KirInventoryClicks.isShiftDown())
        {
            return false;
        }

        Container var7 = KirInventoryClicks.getContainer(mc, windowId, player);
        return var7 != null && KirInventoryClicks.dropAll(mc, var7, player);
    }
}
//#endif
