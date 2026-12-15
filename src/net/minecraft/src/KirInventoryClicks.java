//#if MC >= b1.0
package net.minecraft.src;

import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

/**
 * Click Tweaks (the Kirmod Inventory plugin until Kirmod 1.39, now built in): the clicks behind Mass
 * Shift-Click, Shift-Drop All and Drag Click, made the way the player would make them:
 * through mc.playerController.windowClick, so the client's container predicts each one and the server
 * (integrated or remote, vanilla or not) receives normal click packets and checks them as usual.
 *
 * A container's slots are split into two sides: the container's own slots (chest, furnace, dispenser, any
 * mod's) and the player's 36 inventory slots. In a screen with no storage of its own (the inventory, a
 * crafting table) the sides are the main inventory and the hotbar. A crafting grid (the inventory's 2x2,
 * a crafting table's 3x3, any InventoryCrafting) is a side of its own and is filled like a container (1.3);
 * grids and container storage never trade with each other. Crafting results and armor slots are on no
 * side, so shift-clicks there stay vanilla.
 */
public class KirInventoryClicks
{
    /**
     * The grey line at the end of the Click Tweaks tooltips: why they are unavailable, if they are. They need
     * Kirmod's player controller, which another mod's own controller would keep out.
     */
    static String availabilityNote()
    {
        return KirInteraction.isClientAvailable() ? KirModule.note("Click Tweaks (built into Kirmod since 1.39).") : "\u00a7cUnavailable: another mod has replaced the player controller.";
    }

    static final int NONE = -1;
    static final int CONTAINER = 0;
    static final int PLAYER = 1;
    static final int MAIN = 2;
    static final int HOTBAR = 3;
    static final int GRID = 4;

    /** The container and slot the held stack was picked up from. */
    private static Container originContainer;
    private static int originSlot = -1;

    /** True while one of Click Tweaks' own clicks is going out; the modules then leave it alone. */
    static boolean ownClick = false;

    /** Whether a shift key is held (vanilla never sends shift for clicks outside the screen). */
    static boolean isShiftDown()
    {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    /**
     * The open container if this click came from a container screen the player is using, or null. The
     * creative inventory sends its own packets for its item list, so it is left alone.
     */
    static Container getContainer(Minecraft mc, int windowId, EntityPlayer player)
    {
        if (ownClick || !(mc.currentScreen instanceof GuiContainer) || KirCompat.isCreativeScreen(mc.currentScreen) || player == null || player.inventory == null)
        {
            return null;
        }

        Container var3 = KirCompat.openContainer(player);
        return var3 != null && var3.windowId == windowId ? var3 : null;
    }

    /** Remembers where the held stack comes from; called with every click before it happens. */
    static void track(Container container, int slot, EntityPlayer player)
    {
        if (container != originContainer)
        {
            originContainer = container;
            originSlot = -1;
        }

        if (player.inventory.getItemStack() == null && slot >= 0 && slot < KirCompat.slots(container).size() && container.getSlot(slot).getHasStack())
        {
            originSlot = slot;
        }
    }

    /** The side of the slot the held stack came from, or NONE if it isn't known. */
    static int getOriginSide(Container container, EntityPlayer player)
    {
        return container == originContainer && originSlot >= 0 && originSlot < KirCompat.slots(container).size() ? getSide(container, player, container.getSlot(originSlot)) : NONE;
    }

    /**
     * Shift-click slotNumber while holding a stack: the held stack and every stack like it end up on the
     * clicked slot's side. The held stack goes on the clicked slot first (if it fits there), then onto the
     * other slots of that side; then every stack like it on the other side is picked up and put down there
     * too. Stacks are merged onto stacks like them before empty slots are used. What doesn't fit stays
     * where it was; a held stack that doesn't fit is put back where it came from.
     *
     * @return false if the click isn't one this handles, and should stay vanilla
     */
    static boolean moveAll(Minecraft mc, Container container, int slotNumber, EntityPlayer player)
    {
        ItemStack var4 = player.inventory.getItemStack();

        if (var4 == null || slotNumber < 0 || slotNumber >= KirCompat.slots(container).size())
        {
            return false;
        }

        Slot var5 = container.getSlot(slotNumber);
        int var6 = getSide(container, player, var5);

        if (var6 == NONE)
        {
            return false;
        }

        ItemStack var7 = var4.copy();

        // 1. The held stack: the clicked slot, then the rest of its side.
        if (canPlace(var5, var7))
        {
            click(mc, container, slotNumber, 0, player);
        }

        fillSide(mc, container, var6, var7, player);

        // 2. Every stack like it on the other side, while there is room.
        for (int var8 = 0; var8 < KirCompat.slots(container).size() && player.inventory.getItemStack() == null; ++var8)
        {
            Slot var9 = container.getSlot(var8);
            int var10 = getSide(container, player, var9);

            // isItemValid skips output slots (crafting, furnace and trade results): taking from them crafts or smelts.
            if (gathersFrom(var6, var10) && isSameKind(var9.getStack(), var7) && var9.isItemValid(var9.getStack()))
            {
                click(mc, container, var8, 0, player);
                fillSide(mc, container, var6, var7, player);

                if (player.inventory.getItemStack() != null)
                {
                    // The side is full: put the rest back and stop.
                    click(mc, container, var8, 0, player);
                    break;
                }
            }
        }

        // 3. The clicked side was full to begin with: the held stack goes back where it came from.
        if (player.inventory.getItemStack() != null && originContainer == container && originSlot >= 0 && originSlot != slotNumber && canPlace(container.getSlot(originSlot), var7))
        {
            click(mc, container, originSlot, 0, player);
        }

        return true;
    }

    /** Puts the held stack down on side: onto stacks like it first, then into empty slots, in slot order. */
    private static void fillSide(Minecraft mc, Container container, int side, ItemStack kind, EntityPlayer player)
    {
        for (int var5 = 0; var5 < 2 && player.inventory.getItemStack() != null; ++var5)
        {
            for (int var6 = 0; var6 < KirCompat.slots(container).size() && player.inventory.getItemStack() != null; ++var6)
            {
                Slot var7 = container.getSlot(var6);

                if (getSide(container, player, var7) == side && (var5 == 0 ? var7.getHasStack() : !var7.getHasStack()) && canPlace(var7, kind))
                {
                    click(mc, container, var6, 0, player);
                }
            }
        }
    }

    /**
     * Shift-click outside the screen while holding a stack: drops it, and every stack like it from the side
     * it came from (from the whole inventory if that isn't known).
     */
    static boolean dropAll(Minecraft mc, Container container, EntityPlayer player)
    {
        ItemStack var3 = player.inventory.getItemStack();

        if (var3 == null)
        {
            return false;
        }

        int var4 = getOriginSide(container, player);
        ItemStack var5 = var3.copy();
        click(mc, container, -999, 0, player);

        for (int var6 = 0; var6 < KirCompat.slots(container).size() && player.inventory.getItemStack() == null; ++var6)
        {
            Slot var7 = container.getSlot(var6);
            int var8 = getSide(container, player, var7);

            if ((var4 == NONE ? var8 == PLAYER || var8 == MAIN || var8 == HOTBAR : var8 == var4) && isSameKind(var7.getStack(), var5) && var7.isItemValid(var7.getStack()))
            {
                click(mc, container, var6, 0, player);

                if (player.inventory.getItemStack() != null)
                {
                    click(mc, container, -999, 0, player);
                }
            }
        }

        return true;
    }

    /** A click on a slot (button 0 left, 1 right), as the player would make it, past every module's click hook. */
    static void click(Minecraft mc, Container container, int slot, int button, EntityPlayer player)
    {
        boolean var5 = ownClick;
        ownClick = true;

        try
        {
            mod_Kirmod.windowClickDirect(mc, container.windowId, slot, button, KirCompat.CLICK_PICKUP, player);
        }
        finally
        {
            ownClick = var5;
        }
    }

    /** Whether a left click on slot puts (some of) stack down, without swapping. */
    static boolean canPlace(Slot slot, ItemStack stack)
    {
        if (!slot.isItemValid(stack))
        {
            return false;
        }

        ItemStack var2 = slot.getStack();
        return var2 == null || isSameKind(var2, stack) && var2.stackSize < getLimit(slot, var2);
    }

    /** How many of stack the slot can hold. */
    static int getLimit(Slot slot, ItemStack stack)
    {
        return Math.min(stack.getMaxStackSize(), slot.getSlotStackLimit());
    }

    /** Same item, damage value and NBT (enchantments, names): stacks that would stack. */
    static boolean isSameKind(ItemStack a, ItemStack b)
    {
        return a != null && b != null && KirCompat.itemId(a) == KirCompat.itemId(b) && a.getItemDamage() == b.getItemDamage() && KirCompat.stackTagsEqual(a, b);
    }

    /**
     * Whether a mass shift-click onto side to takes stacks from side from: every other side, except that a
     * crafting grid and a container's storage leave each other alone (a grid is filled from the player's
     * inventory, a chest never empties into it).
     */
    static boolean gathersFrom(int to, int from)
    {
        return from != NONE && from != to && !(to == GRID && from == CONTAINER) && !(to == CONTAINER && from == GRID);
    }

    /** The side of the screen slot is on: CONTAINER/PLAYER, MAIN/HOTBAR, GRID or NONE (see the class comment). */
    static int getSide(Container container, EntityPlayer player, Slot slot)
    {
        InventoryPlayer var3 = player.inventory;

        if (KirCompat.slotInventory(slot) instanceof InventoryCrafting)
        {
            return GRID;
        }

        if (KirCompat.slotInventory(slot) != var3)
        {
            return isStorage(slot) ? CONTAINER : NONE;
        }

        int var4 = getInventoryIndex(slot, var3);

        if (var4 < 0 || var4 >= 36)
        {
            return NONE;
        }

        return hasStorage(container, var3) ? PLAYER : (var4 < 9 ? HOTBAR : MAIN);
    }

    /** Whether the container has slots of its own besides crafting grids (a chest, a furnace...). */
    private static boolean hasStorage(Container container, InventoryPlayer inventory)
    {
        List var2 = KirCompat.slots(container);

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            Slot var4 = (Slot)var2.get(var3);

            if (KirCompat.slotInventory(var4) != inventory && isStorage(var4))
            {
                return true;
            }
        }

        return false;
    }

    private static boolean isStorage(Slot slot)
    {
        return !(KirCompat.slotInventory(slot) instanceof InventoryCrafting) && !(KirCompat.slotInventory(slot) instanceof InventoryCraftResult);
    }

    /** The slot's index in the player's inventory (0-8 hotbar, 9-35 main, 36-39 armor), or -1. */
    private static int getInventoryIndex(Slot slot, InventoryPlayer inventory)
    {
        for (int var2 = 0; var2 < 40; ++var2)
        {
            if (KirCompat.isSlotInInventory(slot, inventory, var2))
            {
                return var2;
            }
        }

        return -1;
    }
}
//#endif
