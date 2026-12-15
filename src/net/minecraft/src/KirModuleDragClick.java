//#if MC >= b1.0
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Drag Click: drag the held stack over slots, like later versions (see KirInventoryDrag). Right-drag is RMB
 * Tweak's feature; while RMB Tweak itself is installed, it is left to RMB Tweak so slots don't get two items.
 */
public class KirModuleDragClick extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "Right Only", "On"};

    private Boolean rmbTweak;

    public KirModuleDragClick()
    {
        super("dragClick", "Drag Click", "Drag Click", 2, "dragclick");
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
            "Hold a mouse button and drag the held stack over slots, like later versions.",
            describeValue("Off", "vanilla: only the slot under the press is clicked."),
            describeValue("Right Only", "right-drag puts one item into each slot passed over."),
            describeValue("On", "also left-drag: the stack is split evenly over the slots passed over, and the rest stays held. The slots show what they will get until you let go."),
            note("Only slots that are empty or hold the same kind are used. Press the other button during a left-drag to call it off."),
            KirCompat.VANILLA_INVENTORY_DRAG ? "§eMinecraft " + KirEdition.MC_VERSION + " drags stacks over slots itself, so this is off." : (this.hasRmbTweak() ? "§eRMB Tweak is installed, so right-drag is left to it." : KirInventoryClicks.availabilityNote())
        };
    }

    /** Not from 1.5, which drags stacks itself (KirCompat.VANILLA_INVENTORY_DRAG). */
    public boolean isAvailable()
    {
        return !KirCompat.VANILLA_INVENTORY_DRAG && KirInteraction.isClientAvailable();
    }

    private boolean hasRmbTweak()
    {
        if (this.rmbTweak == null)
        {
            this.rmbTweak = Boolean.valueOf(ModLoader.isModLoaded("mod_RMBTweak"));
        }

        return this.rmbTweak.booleanValue();
    }

    protected void onValueChanged()
    {
        KirInventoryDrag.cancel();
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() != 0 && !KirCompat.VANILLA_INVENTORY_DRAG)
        {
            KirInteraction.installClient(mc);
            KirInventoryDrag.update(mc);
        }
        else
        {
            KirInventoryDrag.clicksThisFrame = 0;
        }
    }

    public boolean onWindowClick(Minecraft mc, int windowId, int slot, int button, boolean shift, EntityPlayer player)
    {
        // Every click counts, shift-clicks too: a drag only starts on the first one since the last frame.
        boolean var7 = KirInventoryDrag.clicksThisFrame++ == 0;

        if (this.getValue() == 0 || shift || KirCompat.VANILLA_INVENTORY_DRAG)
        {
            return false;
        }

        Container var8 = KirInventoryClicks.getContainer(mc, windowId, player);
        return var8 != null && KirInventoryDrag.onClick(mc, var8, slot, button, player, this.getValue() == 2, !this.hasRmbTweak(), var7);
    }
}
//#endif
