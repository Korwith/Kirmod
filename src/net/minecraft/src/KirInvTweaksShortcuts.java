//#if MC >= b1.0
package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

/**
 * Inventory Tweaks' click shortcuts: a key held while clicking a slot moves more than vanilla does.
 *
 * - one item (Ctrl), every stack of that kind (Ctrl + Shift), everything (Space), the stack to the section
 *   above or below (Up / Down, or the forward and back keys), to a hotbar slot (1 to 9), or drop it (Alt);
 *   with the right button instead of the left, to an empty slot only.
 *
 * The keys come from InvTweaks.cfg (KirInvTweaksConfig). Inventory Tweaks watched the mouse and then
 * threw the click away by re-creating LWJGL's mouse; here the click itself comes through Kirmod's click
 * hook (KirModule.onWindowClick), which runs the shortcut instead of it. Ported from Inventory Tweaks 1.43b
 * (InvTweaksHandlerShortcuts, MIT licence).
 */
public class KirInvTweaksShortcuts
{
    static final int MOVE_ALL_ITEMS = 0;
    static final int MOVE_EVERYTHING = 1;
    static final int MOVE_ONE_STACK = 2;
    static final int MOVE_ONE_ITEM = 3;
    static final int MOVE_UP = 4;
    static final int MOVE_DOWN = 5;
    static final int MOVE_TO_SPECIFIC_HOTBAR_SLOT = 6;
    static final int DROP = 7;

    private static final int[] HOTBAR_KEYS = new int[] {2, 3, 4, 5, 6, 7, 8, 9, 10, 79, 80, 81, 75, 76, 77, 71, 72, 73};

    private final Minecraft mc;
    private final KirInvTweaksConfig config;

    public KirInvTweaksShortcuts(Minecraft mc, KirInvTweaksConfig config)
    {
        this.mc = mc;
        this.config = config;
    }

    /** The key combinations of a shortcut, each an int[] of LWJGL key codes held together. */
    private List getMappings(int type)
    {
        List result = new ArrayList();
        String property = null;

        switch (type)
        {
            case MOVE_ALL_ITEMS:
                property = "shortcutKeyAllItems";
                break;

            case MOVE_EVERYTHING:
                property = "shortcutKeyEverything";
                break;

            case MOVE_ONE_ITEM:
                property = "shortcutKeyOneItem";
                break;

            case MOVE_UP:
                property = "shortcutKeyToUpperSection";
                result.add(new int[] {KirCompat.keyCode(this.mc.gameSettings.keyBindForward)});
                break;

            case MOVE_DOWN:
                property = "shortcutKeyToLowerSection";
                result.add(new int[] {KirCompat.keyCode(this.mc.gameSettings.keyBindBack)});
                break;

            case DROP:
                property = "shortcutKeyDrop";
                break;

            case MOVE_TO_SPECIFIC_HOTBAR_SLOT:
                for (int i = 0; i < HOTBAR_KEYS.length; ++i)
                {
                    result.add(new int[] {HOTBAR_KEYS[i]});
                }

                break;
        }

        if (property != null)
        {
            String value = this.config.getShortcut(property);
            String[] combos = value != null ? value.split("[ ]*,[ ]*") : new String[0];

            for (int i = 0; i < combos.length; ++i)
            {
                String[] names = combos[i].split("\\+");
                int[] codes = new int[names.length];

                for (int k = 0; k < names.length; ++k)
                {
                    codes[k] = Keyboard.getKeyIndex(names[k].trim().replace("KEY_", "").replace("ALT", "MENU"));
                }

                result.add(codes);
            }
        }

        return result;
    }

    /** The first combination of a shortcut whose keys are all held, or null. */
    int[] isShortcutDown(int type)
    {
        List mappings = this.getMappings(type);

        for (int i = 0; i < mappings.size(); ++i)
        {
            int[] codes = (int[])mappings.get(i);
            boolean down = codes.length > 0;

            for (int k = 0; k < codes.length && down; ++k)
            {
                // Left Ctrl doesn't count while AltGr (right Alt) is held: AltGr sends Left Ctrl too.
                down = codes[k] > 0 && Keyboard.isKeyDown(codes[k]) && (codes[k] != Keyboard.KEY_LCONTROL || !Keyboard.isKeyDown(Keyboard.KEY_RMENU));
            }

            if (down)
            {
                return codes;
            }
        }

        return null;
    }

    /** Whether any shortcut's keys are held right now (a click then may be a shortcut). */
    boolean isAnyShortcutDown()
    {
        for (int type = 0; type <= DROP; ++type)
        {
            if (type != MOVE_ONE_STACK && this.isShortcutDown(type) != null)
            {
                return true;
            }
        }

        return false;
    }

    /**
     * A click on slotNumber (button 0 or 1) with shortcut keys held: runs the shortcut and returns true, or
     * returns false to leave the click to vanilla.
     */
    public boolean onClick(int slotNumber, int button)
    {
        KirInvTweaksContainer container = new KirInvTweaksContainer(this.mc);

        if (slotNumber < 0 || slotNumber >= KirCompat.slots(container.getContainer()).size())
        {
            return false;
        }

        Slot slot = container.getContainer().getSlot(slotNumber);
        ItemStack held = container.getHeldStack();

        if (!slot.getHasStack() && held == null)
        {
            return false;
        }

        Shortcut shortcut = new Shortcut();
        int number = KirInvTweaksContainer.getSlotNumber(slot);
        shortcut.fromSection = container.getSlotSection(number);
        shortcut.fromIndex = container.getSlotIndex(number);
        shortcut.fromStack = (slot.getHasStack() ? slot.getStack() : held).copy();

        if (this.isShortcutDown(MOVE_TO_SPECIFIC_HOTBAR_SLOT) != null)
        {
            shortcut.type = MOVE_TO_SPECIFIC_HOTBAR_SLOT;
        }
        else if (this.isShortcutDown(MOVE_ALL_ITEMS) != null)
        {
            shortcut.type = MOVE_ALL_ITEMS;
        }
        else if (this.isShortcutDown(MOVE_EVERYTHING) != null)
        {
            shortcut.type = MOVE_EVERYTHING;
        }
        else if (this.isShortcutDown(MOVE_ONE_ITEM) != null)
        {
            shortcut.type = MOVE_ONE_ITEM;
        }
        else if (this.isShortcutDown(MOVE_UP) != null || this.isShortcutDown(MOVE_DOWN) != null || this.isShortcutDown(DROP) != null)
        {
            shortcut.type = MOVE_ONE_STACK;
        }

        if (shortcut.fromSection == KirInvTweaksContainer.CRAFTING_OUT && shortcut.type == MOVE_ONE_ITEM)
        {
            shortcut.type = MOVE_ONE_STACK;
        }

        if (shortcut.fromSection == -1 || shortcut.fromIndex == -1 || shortcut.type == -1)
        {
            return false;
        }

        if (shortcut.type == MOVE_TO_SPECIFIC_HOTBAR_SLOT)
        {
            shortcut.toSection = KirInvTweaksContainer.INVENTORY_HOTBAR;
            int[] keys = this.isShortcutDown(MOVE_TO_SPECIFIC_HOTBAR_SLOT);

            try
            {
                shortcut.toIndex = Integer.parseInt(Keyboard.getKeyName(keys[0]).replace("NUMPAD", "")) - 1;
            }
            catch (NumberFormatException e)
            {
                return false;
            }
        }
        else
        {
            // The sections in screen order, top to bottom, for Up and Down.
            List ordered = new ArrayList();

            if (container.hasSection(KirInvTweaksContainer.CHEST))
            {
                ordered.add(Integer.valueOf(KirInvTweaksContainer.CHEST));
            }
            else if (container.hasSection(KirInvTweaksContainer.CRAFTING_IN))
            {
                ordered.add(Integer.valueOf(KirInvTweaksContainer.CRAFTING_IN));
            }
            else if (container.hasSection(KirInvTweaksContainer.FURNACE_IN))
            {
                ordered.add(Integer.valueOf(KirInvTweaksContainer.FURNACE_IN));
            }
            else if (container.hasSection(KirInvTweaksContainer.BREWING_INGREDIENT))
            {
                ItemStack stack = slot.getStack();

                if (stack != null)
                {
                    ordered.add(Integer.valueOf(KirCompat.itemId(stack) == 373 /* potion */ ? KirInvTweaksContainer.BREWING_BOTTLES : KirInvTweaksContainer.BREWING_INGREDIENT));
                }
            }
            else if (container.hasSection(KirInvTweaksContainer.ENCHANTMENT))
            {
                ordered.add(Integer.valueOf(KirInvTweaksContainer.ENCHANTMENT));
            }

            ordered.add(Integer.valueOf(KirInvTweaksContainer.INVENTORY_NOT_HOTBAR));
            ordered.add(Integer.valueOf(KirInvTweaksContainer.INVENTORY_HOTBAR));
            boolean up = this.isShortcutDown(MOVE_UP) != null;
            boolean down = this.isShortcutDown(MOVE_DOWN) != null;

            if (!up && !down)
            {
                boolean hasChest = ordered.contains(Integer.valueOf(KirInvTweaksContainer.CHEST));

                switch (shortcut.fromSection)
                {
                    case KirInvTweaksContainer.CHEST:
                        shortcut.toSection = KirInvTweaksContainer.INVENTORY;
                        break;

                    case KirInvTweaksContainer.INVENTORY_HOTBAR:
                        shortcut.toSection = hasChest ? KirInvTweaksContainer.CHEST : KirInvTweaksContainer.INVENTORY_NOT_HOTBAR;
                        break;

                    case KirInvTweaksContainer.CRAFTING_IN:
                    case KirInvTweaksContainer.FURNACE_IN:
                        shortcut.toSection = KirInvTweaksContainer.INVENTORY_NOT_HOTBAR;
                        break;

                    default:
                        shortcut.toSection = hasChest ? KirInvTweaksContainer.CHEST : KirInvTweaksContainer.INVENTORY_HOTBAR;
                }
            }
            else
            {
                int offset = (up ? -1 : 0) + (down ? 1 : 0);
                int from = ordered.indexOf(Integer.valueOf(shortcut.fromSection));
                shortcut.toSection = from != -1 ? ((Integer)ordered.get((ordered.size() + from + offset) % ordered.size())).intValue() : KirInvTweaksContainer.INVENTORY;
            }
        }

        shortcut.forceEmptySlot = button == 1;
        shortcut.drop = this.isShortcutDown(DROP) != null;
        this.run(container, shortcut, slot);
        return true;
    }

    private void run(KirInvTweaksContainer container, Shortcut shortcut, Slot clicked)
    {
        if (container.getHeldStack() != null)
        {
            // A held stack goes down on the clicked slot first.
            int number = KirInvTweaksContainer.getSlotNumber(clicked);
            container.putHoldItemDown(container.getSlotSection(number), container.getSlotIndex(number));

            if (container.getHeldStack() != null)
            {
                return;
            }
        }

        if (shortcut.type == MOVE_TO_SPECIFIC_HOTBAR_SLOT)
        {
            container.move(shortcut.fromSection, shortcut.fromIndex, shortcut.toSection, shortcut.toIndex);
            return;
        }

        int toIndex = this.getNextTargetIndex(container, shortcut);

        if (toIndex == -1)
        {
            return;
        }

        switch (shortcut.type)
        {
            case MOVE_ONE_STACK:
                Slot slot = container.getSlot(shortcut.fromSection, shortcut.fromIndex);

                if (shortcut.fromSection != KirInvTweaksContainer.CRAFTING_OUT && shortcut.toSection != KirInvTweaksContainer.ENCHANTMENT)
                {
                    for (int guard = 0; slot.getHasStack() && toIndex != -1 && guard < 64; ++guard)
                    {
                        boolean success = container.move(shortcut.fromSection, shortcut.fromIndex, shortcut.toSection, toIndex);
                        int next = this.getNextTargetIndex(container, shortcut);
                        toIndex = !success && !shortcut.drop && next == toIndex ? -1 : next;
                    }
                }
                else
                {
                    container.move(shortcut.fromSection, shortcut.fromIndex, shortcut.toSection, toIndex);
                }

                break;

            case MOVE_ONE_ITEM:
                container.moveSome(shortcut.fromSection, shortcut.fromIndex, shortcut.toSection, toIndex, 1);
                break;

            case MOVE_ALL_ITEMS:
                this.moveAll(container, shortcut, shortcut.fromStack);

                if (shortcut.fromSection == KirInvTweaksContainer.INVENTORY_NOT_HOTBAR && shortcut.toSection == KirInvTweaksContainer.CHEST)
                {
                    shortcut.fromSection = KirInvTweaksContainer.INVENTORY_HOTBAR;
                    this.moveAll(container, shortcut, shortcut.fromStack);
                }

                break;

            case MOVE_EVERYTHING:
                // Only the clicked section, as in Inventory Tweaks 1.43b (its second pass named the same section).
                this.moveAll(container, shortcut, (ItemStack)null);
                break;
        }
    }

    /** Moves every stack of the from section (every one like stackToMatch, if not null) to the to section. */
    private void moveAll(KirInvTweaksContainer container, Shortcut shortcut, ItemStack stackToMatch)
    {
        int toIndex = this.getNextTargetIndex(container, shortcut);
        List slots = container.getSlots(shortcut.fromSection);

        for (int i = 0; i < slots.size() && toIndex != -1; ++i)
        {
            Slot slot = (Slot)slots.get(i);

            if (!slot.getHasStack() || stackToMatch != null && !areSameItemType(stackToMatch, slot.getStack()))
            {
                continue;
            }

            int fromIndex = container.getSlotIndex(KirInvTweaksContainer.getSlotNumber(slot));

            for (int guard = 0; slot.getHasStack() && toIndex != -1 && (shortcut.fromSection != shortcut.toSection || fromIndex != toIndex) && guard < 64; ++guard)
            {
                boolean success = container.move(shortcut.fromSection, fromIndex, shortcut.toSection, toIndex);
                int next = this.getNextTargetIndex(container, shortcut);
                toIndex = !success && !shortcut.drop && next == toIndex ? -1 : next;
            }
        }
    }

    private static boolean areSameItemType(ItemStack a, ItemStack b)
    {
        return a.isItemEqual(b) || a.isItemStackDamageable() && KirCompat.itemId(a) == KirCompat.itemId(b);
    }

    /** Where the next stack goes: a stack like it with room, else an empty slot (-999 to drop), or -1. */
    private int getNextTargetIndex(KirInvTweaksContainer container, Shortcut shortcut)
    {
        if (shortcut.drop)
        {
            return KirInvTweaksContainer.DROP_SLOT;
        }

        int result = -1;

        if (!shortcut.forceEmptySlot)
        {
            List slots = container.getSlots(shortcut.toSection);

            for (int i = 0; slots != null && i < slots.size(); ++i)
            {
                ItemStack stack = ((Slot)slots.get(i)).getStack();

                if (stack != null && !KirCompat.hasTag(stack) && stack.isItemEqual(shortcut.fromStack) && stack.stackSize < stack.getMaxStackSize())
                {
                    result = i;
                    break;
                }
            }
        }

        if (result == -1)
        {
            result = container.getFirstEmptyIndex(shortcut.toSection);
        }

        if (result == -1 && shortcut.toSection == KirInvTweaksContainer.FURNACE_IN)
        {
            shortcut.toSection = KirInvTweaksContainer.FURNACE_FUEL;
            result = container.getFirstEmptyIndex(shortcut.toSection);
        }

        return result;
    }

    /** Short labels of a shortcut's keys for the help screen: "LCONTROL + LSHIFT or RCONTROL + RSHIFT". */
    String describe(String property)
    {
        String value = this.config.getShortcut(property);
        return value == null ? "-" : shortKeyNames(value.replaceAll("[ ]*,[ ]*", " or ").replaceAll("[ ]*\\+[ ]*", " + "));
    }

    /** LCONTROL to LCtrl and so on, so the help screen's lines fit. */
    static String shortKeyNames(String text)
    {
        return text.replaceAll("CONTROL", "Ctrl").replaceAll("SHIFT", "Shift").replaceAll("MENU", "Alt").replaceAll("ALT", "Alt").replaceAll("SPACE", "Space");
    }

    private static class Shortcut
    {
        int type = -1;
        int fromSection = -1;
        int fromIndex = -1;
        ItemStack fromStack;
        int toSection = -1;
        int toIndex = -1;
        boolean drop;
        boolean forceEmptySlot;
    }
}
//#endif
