//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Mass Shift-Click: shift-clicking a slot while holding a stack gathers that stack and every stack of that
 * kind on the clicked slot's side (like InventoryManagerPlus's GuiContainer for 1.3.2). The work is
 * in KirInventoryClicks; this hooks it into Kirmod's inventory clicks (Kirmod 1.29).
 */
public class KirModuleMassShiftClick extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleMassShiftClick()
    {
        super("massShiftClick", "Mass Shift-Click", "Mass Shift-Click", 1, "massshiftclick");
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
            "Pick up a stack, then shift-click with it: it and every stack of that kind go to the side you clicked.",
            "Shift-click a chest slot and they all go into the chest; shift-click your inventory and they all come out of the chest. In the inventory screen the sides are the main inventory and the hotbar.",
            "Shift-click a crafting grid slot (inventory or crafting table) and every stack of that kind from your inventory fills the grid, like a chest.",
            describeValue("Off", "vanilla: a shift-click while holding a stack moves the clicked slot's stack only."),
            describeValue("On", "moves the whole kind. Only stacks that would stack with it (same damage, enchantments and name) are moved; what doesn't fit stays put."),
            note("Never takes from crafting, furnace or trade results. Works on servers too."),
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
        Container var7 = KirInventoryClicks.getContainer(mc, windowId, player);

        if (var7 == null)
        {
            return false;
        }

        KirInventoryClicks.track(var7, slot, player);
        return this.getValue() == 1 && shift && slot >= 0 && KirInventoryClicks.moveAll(mc, var7, slot, player);
    }
}
//#endif
