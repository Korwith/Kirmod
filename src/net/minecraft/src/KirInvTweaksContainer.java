//#if MC >= b1.0
package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Mouse;

/**
 * The open container (or the player's own inventory when no screen is open) split into Inventory Tweaks'
 * sections (the int constants below): chest, crafting grid, armor, furnace slots..., and the player's 36
 * inventory slots, also as main inventory and hotbar. Moves stacks with ordinary inventory clicks, made the
 * way the player would make them (so servers see vanilla clicks) but past Kirmod's own click hooks, which
 * would otherwise take them for the player's (Drag Click, Mass Shift-Click). Ported from Inventory Tweaks
 * 1.43b (InvTweaksContainerManager, MIT licence).
 */
public class KirInvTweaksContainer
{
    public static final int DROP_SLOT = -999;

    /** The sections, as Inventory Tweaks names them. */
    public static final int INVENTORY = 0;
    public static final int INVENTORY_HOTBAR = 1;
    public static final int INVENTORY_NOT_HOTBAR = 2;
    public static final int CHEST = 3;
    public static final int CRAFTING_IN = 4;
    public static final int CRAFTING_OUT = 5;
    public static final int ARMOR = 6;
    public static final int FURNACE_IN = 7;
    public static final int FURNACE_OUT = 8;
    public static final int FURNACE_FUEL = 9;
    public static final int ENCHANTMENT = 10;
    public static final int BREWING_BOTTLES = 11;
    public static final int BREWING_INGREDIENT = 12;

    private static Field creativeSlotField;
    private static boolean creativeSlotFieldSearched;

    private final Minecraft mc;
    private final GuiContainer gui;
    private final Container container;

    /** Section (Integer) to its slots, in insertion order of the sections. */
    private final Map sections = new HashMap();
    private final List sectionOrder = new ArrayList();

    public KirInvTweaksContainer(Minecraft mc)
    {
        this.mc = mc;

        if (mc.currentScreen instanceof GuiContainer)
        {
            this.gui = (GuiContainer)mc.currentScreen;
            this.container = KirCompat.containerOf(this.gui);
        }
        else
        {
            this.gui = null;
            this.container = KirCompat.inventoryContainer(mc.thePlayer);
        }

        List slots = KirCompat.slots(this.container);
        int size = slots.size();
        boolean withInventory = true;

        if (this.container instanceof ContainerPlayer)
        {
            this.put(CRAFTING_OUT, slots.subList(0, 1));
            this.put(CRAFTING_IN, slots.subList(1, 5));
            this.put(ARMOR, slots.subList(5, 9));
        }
        else if (KirCompat.isCreativeContainer(this.container))
        {
            this.put(ARMOR, slots.subList(5, 9));
            --size;
        }
        else if (this.container instanceof ContainerChest || this.container instanceof ContainerDispenser)
        {
            this.put(CHEST, slots.subList(0, size - 36));
        }
        else if (this.container instanceof ContainerFurnace)
        {
            this.put(FURNACE_IN, slots.subList(0, 1));
            this.put(FURNACE_FUEL, slots.subList(1, 2));
            this.put(FURNACE_OUT, slots.subList(2, 3));
        }
        else if (this.container instanceof ContainerWorkbench)
        {
            this.put(CRAFTING_OUT, slots.subList(0, 1));
            this.put(CRAFTING_IN, slots.subList(1, 10));
        }
        else if (KirCompat.isEnchantingContainer(this.container))
        {
            this.put(ENCHANTMENT, slots.subList(0, 1));
        }
        else if (KirCompat.isBrewingContainer(this.container))
        {
            this.put(BREWING_BOTTLES, slots.subList(0, 3));
            this.put(BREWING_INGREDIENT, slots.subList(3, 4));
        }
        else if (this.gui != null && KirInvTweaks.isScreen(this.gui, "GuiCondenser"))
        {
            this.put(CHEST, slots.subList(1, size - 36));
        }
        else if (this.gui != null && KirInvTweaks.isScreen(this.gui, "GuiAdvBench"))
        {
            this.put(CRAFTING_IN, slots.subList(0, 9));
            this.put(CRAFTING_OUT, slots.subList(9, 10));
            this.put(CHEST, slots.subList(10, 28));
        }
        else if (size >= 36)
        {
            this.put(CHEST, slots.subList(0, size - 36));
        }
        else
        {
            withInventory = false;
            this.put(CHEST, slots.subList(0, size));
        }

        if (withInventory && size >= 36)
        {
            this.put(INVENTORY, slots.subList(size - 36, size));
            this.put(INVENTORY_NOT_HOTBAR, slots.subList(size - 36, size - 9));
            this.put(INVENTORY_HOTBAR, slots.subList(size - 9, size));
        }
    }

    private void put(int section, List slots)
    {
        Integer key = Integer.valueOf(section);

        if (!this.sections.containsKey(key))
        {
            this.sectionOrder.add(key);
        }

        this.sections.put(key, slots);
    }

    public Container getContainer()
    {
        return this.container;
    }

    /** Whether this is the player's inventory and a module keeps its crafting grid as storage (KirModule.keepsCraftingGrid). */
    public boolean keepsCraftingGrid()
    {
        return this.container instanceof ContainerPlayer && this.hasSection(CRAFTING_IN) && mod_Kirmod.keepsCraftingGrid(this.mc.thePlayer);
    }

    public boolean hasSection(int section)
    {
        return this.sections.containsKey(Integer.valueOf(section));
    }

    public List getSlots(int section)
    {
        return (List)this.sections.get(Integer.valueOf(section));
    }

    public int getSize(int section)
    {
        return this.hasSection(section) ? this.getSlots(section).size() : 0;
    }

    public ItemStack getHeldStack()
    {
        return this.mc.thePlayer.inventory.getItemStack();
    }

    /* ------------------------------------------------------------------ Moving stacks */

    /**
     * Moves the stack at (srcSection, srcIndex) onto (destSection, destIndex): swapped with what is there,
     * or merged into it. destIndex DROP_SLOT throws it. Returns false if it could not be done whole.
     */
    public boolean move(int srcSection, int srcIndex, int destSection, int destIndex)
    {
        ItemStack srcStack = this.getItemStack(srcSection, srcIndex);
        ItemStack destStack = this.getItemStack(destSection, destIndex);

        if (srcStack == null && destIndex != DROP_SLOT)
        {
            return false;
        }

        if (srcSection == destSection && srcIndex == destIndex)
        {
            return true;
        }

        if (this.getHeldStack() != null)
        {
            int empty = this.getFirstEmptyIndex(INVENTORY);

            if (empty == -1)
            {
                return false;
            }

            this.leftClick(INVENTORY, empty);
        }

        if (destStack != null && srcStack != null && KirCompat.itemId(srcStack) == KirCompat.itemId(destStack) && (srcStack.getMaxStackSize() == 1 || KirCompat.hasTag(srcStack) || KirCompat.hasTag(destStack)))
        {
            // Unstackable or tagged items of one id would merge or refuse to swap: go round an empty slot.
            int slotNumber = this.getFirstEmptyUsableSlotNumber();
            int tempSection = this.getSlotSection(slotNumber);
            int tempIndex = this.getSlotIndex(slotNumber);

            if (tempIndex == -1)
            {
                return false;
            }

            this.leftClick(destSection, destIndex);
            this.leftClick(tempSection, tempIndex);
            this.leftClick(srcSection, srcIndex);
            this.leftClick(destSection, destIndex);
            this.leftClick(tempSection, tempIndex);
            this.leftClick(srcSection, srcIndex);
        }
        else
        {
            this.leftClick(srcSection, srcIndex);
            this.leftClick(destSection, destIndex);

            if (this.getHeldStack() != null)
            {
                this.leftClick(srcSection, srcIndex);
                return false;
            }
        }

        return true;
    }

    /** Moves up to amount items of (srcSection, srcIndex) onto (destSection, destIndex), one right-click each. */
    public boolean moveSome(int srcSection, int srcIndex, int destSection, int destIndex, int amount)
    {
        ItemStack source = this.getItemStack(srcSection, srcIndex);

        if (source == null || srcSection == destSection && srcIndex == destIndex)
        {
            return true;
        }

        ItemStack destination = this.getItemStack(destSection, destIndex);
        int size = source.stackSize;
        int moved = Math.min(amount, size);

        if (destination != null && !destination.isItemEqual(source))
        {
            return false;
        }

        this.leftClick(srcSection, srcIndex);

        for (int i = 0; i < moved; ++i)
        {
            this.rightClick(destSection, destIndex);
        }

        if (moved < size)
        {
            this.leftClick(srcSection, srcIndex);
        }

        return true;
    }

    /** Puts the held stack down on an empty slot; true if nothing is held afterwards. */
    public boolean putHoldItemDown(int section, int index)
    {
        if (this.getHeldStack() == null)
        {
            return true;
        }

        if (this.getItemStack(section, index) != null)
        {
            return false;
        }

        this.leftClick(section, index);
        return true;
    }

    public void leftClick(int section, int index)
    {
        this.click(section, index, false);
    }

    public void rightClick(int section, int index)
    {
        this.click(section, index, true);
    }

    public void click(int section, int index, boolean right)
    {
        int slot = this.indexToSlot(section, index);

        if (slot != -1)
        {
            mod_Kirmod.windowClickDirect(this.mc, this.container.windowId, slot, right ? 1 : 0, KirCompat.CLICK_PICKUP, this.mc.thePlayer);
        }
    }

    /* ------------------------------------------------------------------ Slots */

    /** The slot under the mouse in the open screen, or null. */
    public Slot getSlotAtMousePosition()
    {
        if (this.gui == null)
        {
            return null;
        }

        ScaledResolution res = KirCompat.scaledResolution(this.mc);
        int x = Mouse.getX() * res.getScaledWidth() / this.mc.displayWidth - KirCompat.guiLeft(this.gui);
        int y = res.getScaledHeight() - Mouse.getY() * res.getScaledHeight() / this.mc.displayHeight - 1 - KirCompat.guiTop(this.gui);
        List slots = KirCompat.slots(this.container);

        for (int i = 0; i < slots.size(); ++i)
        {
            Slot slot = (Slot)slots.get(i);

            if (x >= slot.xDisplayPosition - 1 && x < slot.xDisplayPosition + 17 && y >= slot.yDisplayPosition - 1 && y < slot.yDisplayPosition + 17)
            {
                return slot;
            }
        }

        return null;
    }

    public int getFirstEmptyIndex(int section)
    {
        List slots = this.getSlots(section);

        for (int i = 0; slots != null && i < slots.size(); ++i)
        {
            if (!((Slot)slots.get(i)).getHasStack())
            {
                return i;
            }
        }

        return -1;
    }

    public Slot getSlot(int section, int index)
    {
        List slots = this.getSlots(section);
        return slots != null ? (Slot)slots.get(index) : null;
    }

    /** The index within its section (not INVENTORY: the hotbar or the main part) of a slot number, or -1. */
    public int getSlotIndex(int slotNumber)
    {
        Iterator it = this.sectionOrder.iterator();

        while (it.hasNext())
        {
            int section = ((Integer)it.next()).intValue();

            if (section != INVENTORY)
            {
                List slots = this.getSlots(section);

                for (int i = 0; i < slots.size(); ++i)
                {
                    if (getSlotNumber((Slot)slots.get(i)) == slotNumber)
                    {
                        return i;
                    }
                }
            }
        }

        return -1;
    }

    /** The section (not INVENTORY) of a slot number, or -1. */
    public int getSlotSection(int slotNumber)
    {
        Iterator it = this.sectionOrder.iterator();

        while (it.hasNext())
        {
            int section = ((Integer)it.next()).intValue();

            if (section != INVENTORY)
            {
                List slots = this.getSlots(section);

                for (int i = 0; i < slots.size(); ++i)
                {
                    if (getSlotNumber((Slot)slots.get(i)) == slotNumber)
                    {
                        return section;
                    }
                }
            }
        }

        return -1;
    }

    public ItemStack getItemStack(int section, int index)
    {
        int slot = this.indexToSlot(section, index);
        return slot >= 0 && slot < KirCompat.slots(this.container).size() ? this.container.getSlot(slot).getStack() : null;
    }

    private int getFirstEmptyUsableSlotNumber()
    {
        Iterator it = this.sectionOrder.iterator();
        boolean skipGrid = this.keepsCraftingGrid();

        while (it.hasNext())
        {
            int section = ((Integer)it.next()).intValue();

            if (skipGrid && section == CRAFTING_IN)
            {
                // Grid kept as storage: a stack left there by a failed swap would look like the player put it there.
                continue;
            }

            List slots = this.getSlots(section);

            for (int i = 0; i < slots.size(); ++i)
            {
                Slot slot = (Slot)slots.get(i);

                if (slot.getClass() == Slot.class && !slot.getHasStack())
                {
                    return getSlotNumber(slot);
                }
            }
        }

        return -1;
    }

    private int indexToSlot(int section, int index)
    {
        if (index == DROP_SLOT)
        {
            return DROP_SLOT;
        }

        List slots = this.getSlots(section);

        if (slots == null || index < 0 || index >= slots.size())
        {
            return -1;
        }

        return getSlotNumber((Slot)slots.get(index));
    }

    /** A slot's number; the creative inventory's slots wrap the real one. */
    static int getSlotNumber(Slot slot)
    {
        if (KirCompat.isCreativeSlot(slot))
        {
            if (!creativeSlotFieldSearched)
            {
                creativeSlotFieldSearched = true;
                Field[] fields = slot.getClass().getDeclaredFields();

                for (int i = 0; i < fields.length; ++i)
                {
                    if (fields[i].getType() == Slot.class)
                    {
                        fields[i].setAccessible(true);
                        creativeSlotField = fields[i];
                        break;
                    }
                }
            }

            try
            {
                Slot inner = creativeSlotField != null ? (Slot)creativeSlotField.get(slot) : null;

                if (inner != null)
                {
                    return inner.slotNumber;
                }
            }
            catch (Exception e)
            {
                ;
            }
        }

        return slot.slotNumber;
    }
}
//#endif
