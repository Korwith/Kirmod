package net.minecraft.src;

import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Inventory Tweaks, built into Kirmod (1.39): the 2012 mod by Jimeo Wan (Inventory Tweaks 1.43b for 1.3.2),
 * redone without its own mod class, so it needs no ModLoader hooks of its own, and set from Kirmod's
 * "Inventory Tweaks" tab (KirModuleInvTweaks and the options beside it). What it does:
 *
 * - sorts the inventory by the rules file with the sort key (R by default, in the Hotkeys panel), in game or
 *   in the inventory or a chest; holding the key a second switches to the next ruleset, the key and a number
 *   picks one;
 * - sorts chests with the middle mouse button (again within 2 seconds: in columns, then in rows) and adds
 *   the three sort buttons (and a "..." settings button) to chests and the inventory;
 * - click shortcuts (KirInvTweaksShortcuts), auto-refill of used-up stacks and broken tools, sorting on
 *   pickup and equipping better armor while sorting.
 *
 * Its stack moves are inventory clicks made past Kirmod's click hooks, so Click Tweaks never mistakes them
 * for the player's. It stays off while the original mod_InvTweaks is installed.
 *
 * Inventory Tweaks: Copyright (c) 2011-2012 Marwane Kalam-Alami (Jimeo Wan). Released under the MIT licence:
 * permission is granted to use, copy, modify, merge, publish, distribute, sublicense and sell copies, provided
 * the copyright and permission notice are included in all copies or substantial portions. THE SOFTWARE IS
 * PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND. The full notice is in kirmod/invtweaks/LICENSE.txt.
 */
public class KirInvTweaks
{
    /** Inventory Tweaks' button ids (Jimeo Wan's), so the original's checks still recognise them. */
    static final int BUTTON_ID = 54696386;

    /** The same name as Inventory Tweaks' key, so options.txt's binding of it carries over. */
    public static final KeyBinding SORT_KEY = KirCompat.newKeyBinding("Sort inventory", Keyboard.KEY_R);

    private static final long RULESET_SWAP_DELAY = 1000L;
    private static final long CHEST_ALGORITHM_SWAP_MAX_INTERVAL = 2000L;
    private static final long AUTO_REFILL_DELAY = 200L;

    private static final KirInvTweaksConfig config = new KirInvTweaksConfig();
    private static KirInvTweaksShortcuts shortcuts;
    private static Boolean originalInstalled;

    private static boolean sortKeyWasDown;
    private static long sortKeyPressedAt;
    private static boolean middleWasDown;
    private static int chestAlgorithm;
    private static long chestAlgorithmClickedAt;

    /** Auto-refill: the focused hotbar stack as of the last tick. */
    private static int storedStackId;
    private static int storedStackDamage = -1;
    private static int storedFocusedSlot = -1;
    private static int pendingRefillFrom = -1;
    private static int pendingRefillTo = -1;
    private static int pendingRefillId;
    private static long pendingRefillAt;

    /** Sort on pickup: the hotbar as of the last tick. */
    private static final ItemStack[] hotbarClone = new ItemStack[9];
    private static int lastTick = Integer.MIN_VALUE;
    private static EntityPlayer lastPlayer;

    public static KirInvTweaksConfig getConfig()
    {
        return config;
    }

    /** Whether the original Inventory Tweaks (mod_InvTweaks) is installed; Kirmod's then stays off. */
    public static boolean isOriginalInstalled()
    {
        if (originalInstalled == null)
        {
            boolean installed = false;

            try
            {
                installed = ModLoader.isModLoaded("mod_InvTweaks");
            }
            catch (Throwable e)
            {
                ;
            }

            originalInstalled = Boolean.valueOf(installed);
        }

        return originalInstalled.booleanValue();
    }

    /** A chat line starting "Inventory Tweaks:". */
    static void message(String text)
    {
        KirInteraction.queueClientMessage("\u00a77Inventory Tweaks:\u00a7r " + text);
    }

    static boolean isScreen(GuiScreen screen, String simpleName)
    {
        return screen != null && screen.getClass().getSimpleName().indexOf(simpleName) >= 0;
    }

    /* ------------------------------------------------------------------ Every frame */

    /** Every frame while Inventory Tweaks is On (KirModuleInvTweaks.update). */
    static void update(Minecraft mc)
    {
        EntityPlayer player = mc.thePlayer;

        if (player == null || player.inventory == null || mc.playerController == null)
        {
            return;
        }

        if (player != lastPlayer)
        {
            lastPlayer = player;
            storedFocusedSlot = -1;
            pendingRefillFrom = -1;
            cloneHotbar(player);
        }

        GuiScreen screen = mc.currentScreen;

        if (screen instanceof GuiContainer && KirModuleInvTweaks.MIDDLE_CLICK.isOn())
        {
            handleMiddleClick(mc, (GuiContainer)screen);
        }
        else
        {
            middleWasDown = Mouse.isButtonDown(2);
        }

        if (screen instanceof GuiContainer)
        {
            handleGuiLayout(mc, (GuiContainer)screen);
        }

        handleSortKey(mc, screen);
        runPendingRefill(mc);

        // Once per game tick from here on, like Inventory Tweaks' tick hook.
        int tick = player.ticksExisted;

        if (tick == lastTick)
        {
            return;
        }

        lastTick = tick;

        if (KirModuleInvTweaks.SORT_ON_PICKUP.isOn() && screen == null)
        {
            handlePickup(mc, player);
        }

        if (screen == null || screen.getClass() == GuiInventory.class)
        {
            cloneHotbar(player);
        }

        if (KirModuleInvTweaks.AUTO_REFILL.isOn())
        {
            handleAutoRefill(mc, player);
        }
    }

    /** Whether a screen's inventory can be sorted with the sort key: the inventory, crafting, furnace... */
    static boolean isValidInventory(GuiScreen screen)
    {
        return isStandardInventory(screen) || screen instanceof GuiContainer && !(screen instanceof GuiContainerCreative) && KirCompat.containerOf((GuiContainer)screen).inventorySlots.size() > 36;
    }

    static boolean isStandardInventory(GuiScreen screen)
    {
        if (screen == null)
        {
            return false;
        }

        Class type = screen.getClass();
        return type == GuiInventory.class || type == GuiCrafting.class || type == GuiFurnace.class || type == GuiBrewingStand.class || type == GuiEnchantment.class || type == GuiMerchant.class || type == GuiContainerCreative.class && KirCompat.containerOf((GuiContainer)screen).inventorySlots.size() == 46 || isRecipeBookScreen(screen) || KirCompat.isPlainInventoryScreen(screen);
    }

    /** Kirmod's Recipe Book swaps in subclasses of the inventory and crafting screens. */
    private static boolean isRecipeBookScreen(GuiScreen screen)
    {
        return screen instanceof GuiInventory || screen instanceof GuiCrafting;
    }

    /** Chests, dispensers and the chests of the mods Inventory Tweaks 1.43b knew. */
    static boolean isValidChest(GuiScreen screen)
    {
        if (screen == null)
        {
            return false;
        }

        if (screen instanceof GuiChest || screen instanceof GuiDispenser)
        {
            return true;
        }

        String[] names = new String[] {"GuiAlchChest", "GuiCondenser", "GUIChest", "GuiMultiPageChest", "GuiGoldSafe", "GuiLocker", "GuiDualLocker", "GuiSafe", "GuiCabinet", "GuiTower", "GuiBufferChest", "GuiRetriever", "GuiItemDetect", "GuiAlloyFurnace", "GuiDeploy", "GuiSorter", "GuiFilter", "GuiAdvBench", "GuiEject", "GuiPersonalChest", "GuiNuclearReactor", "GuiEnderChest", "GuiColorBox", "GuiLinkedColorBox"};

        for (int i = 0; i < names.length; ++i)
        {
            if (isScreen(screen, names[i]))
            {
                return true;
            }
        }

        return false;
    }

    /** How many slots a row of the chest has, for sorting in rows and columns. */
    static int getContainerRowSize(GuiContainer gui)
    {
        if (gui instanceof GuiChest)
        {
            return 9;
        }

        if (gui instanceof GuiDispenser)
        {
            return 3;
        }

        if (isScreen(gui, "GuiAlchChest") || isScreen(gui, "GuiCondenser") || isScreen(gui, "GuiMultiPageChest"))
        {
            return 13;
        }

        if (isScreen(gui, "GUIChest"))
        {
            try
            {
                return ((Integer)gui.getClass().getMethod("getRowLength", new Class[0]).invoke(gui, new Object[0])).intValue();
            }
            catch (Exception e)
            {
                return 9;
            }
        }

        if (isScreen(gui, "GuiLocker") || isScreen(gui, "GuiDualLocker") || isScreen(gui, "GuiTower") || isScreen(gui, "GuiSorter"))
        {
            return 8;
        }

        if (isScreen(gui, "GuiBufferChest"))
        {
            return 4;
        }

        if (isScreen(gui, "GuiRetriever") || isScreen(gui, "GuiItemDetect") || isScreen(gui, "GuiAlloyFurnace") || isScreen(gui, "GuiDeploy") || isScreen(gui, "GuiFilter") || isScreen(gui, "GuiEject"))
        {
            return 3;
        }

        if (isScreen(gui, "GuiNuclearReactor"))
        {
            return (KirCompat.containerOf(gui).inventorySlots.size() - 36) / 6;
        }

        return 9;
    }

    /* ------------------------------------------------------------------ Sorting */

    /** Sorts the player's inventory by the rules (the sort key, or a middle click on the inventory). */
    static void sortInventory(Minecraft mc)
    {
        if (!config.refresh())
        {
            return;
        }

        try
        {
            new KirInvTweaksSorter(mc, config, KirInvTweaksContainer.INVENTORY, KirInvTweaksSorter.ALGORITHM_INVENTORY, 9, KirModuleInvTweaks.AUTO_EQUIP_ARMOR.isOn()).sort();
        }
        catch (RuntimeException e)
        {
            KirUtil.log("Inventory Tweaks: sorting the inventory failed", e);
            message("\u00a7cFailed to sort the inventory: " + e);
        }

        playClick(mc);
        storedStackId = 0;
    }

    /** Sorts the open chest: plainly, in columns or in rows (KirInvTweaksSorter.ALGORITHM_...). */
    static void sortChest(Minecraft mc, int algorithm)
    {
        if (!config.refresh() || !(mc.currentScreen instanceof GuiContainer))
        {
            return;
        }

        try
        {
            new KirInvTweaksSorter(mc, config, KirInvTweaksContainer.CHEST, algorithm, getContainerRowSize((GuiContainer)mc.currentScreen), false).sort();
        }
        catch (RuntimeException e)
        {
            KirUtil.log("Inventory Tweaks: sorting the container failed", e);
            message("\u00a7cFailed to sort the container: " + e);
        }
    }

    private static void handleSortKey(Minecraft mc, GuiScreen screen)
    {
        int code = KirCompat.keyCode(SORT_KEY);
        boolean down = code != 0 && KirHotkey.isDown(code) && !(screen instanceof GuiChat) && !(screen instanceof GuiKirmod);
        long now = System.currentTimeMillis();

        if (down && !sortKeyWasDown && (screen == null || isValidChest(screen) || isValidInventory(screen)))
        {
            sortInventory(mc);
        }

        if (down)
        {
            // The sort key and a number: that ruleset (1 to 9, numpad too).
            int picked = getHeldNumber();

            if (picked >= 0 && config.refresh())
            {
                String name = config.switchRuleset(picked);

                if (name != null)
                {
                    message("'" + name + "' enabled");
                    sortKeyPressedAt = Long.MAX_VALUE;
                }
            }

            if (sortKeyPressedAt == 0L)
            {
                sortKeyPressedAt = now;
            }
            else if (sortKeyPressedAt != Long.MAX_VALUE && now - sortKeyPressedAt > RULESET_SWAP_DELAY)
            {
                // Held a second: the next ruleset, and sort again with it.
                if (config.refresh())
                {
                    String name = config.nextRuleset();

                    if (name != null)
                    {
                        message("'" + name + "' enabled");

                        if (screen == null || isValidChest(screen) || isValidInventory(screen))
                        {
                            sortInventory(mc);
                        }
                    }
                }

                sortKeyPressedAt = now;
            }
        }
        else
        {
            sortKeyPressedAt = 0L;
        }

        sortKeyWasDown = down;
    }

    /** The number key (1 to 9, top row or numpad) held, as a ruleset index from 0, or -1. */
    private static int getHeldNumber()
    {
        for (int i = 0; i < 9; ++i)
        {
            if (Keyboard.isKeyDown(Keyboard.KEY_1 + i))
            {
                return i;
            }
        }

        int[] numpad = new int[] {Keyboard.KEY_NUMPAD1, Keyboard.KEY_NUMPAD2, Keyboard.KEY_NUMPAD3, Keyboard.KEY_NUMPAD4, Keyboard.KEY_NUMPAD5, Keyboard.KEY_NUMPAD6, Keyboard.KEY_NUMPAD7, Keyboard.KEY_NUMPAD8, Keyboard.KEY_NUMPAD9};

        for (int i = 0; i < numpad.length; ++i)
        {
            if (Keyboard.isKeyDown(numpad[i]))
            {
                return i;
            }
        }

        return -1;
    }

    /** Middle click: on a chest sorts it (again within 2 s: in columns, then in rows), else the inventory. */
    private static void handleMiddleClick(Minecraft mc, GuiContainer gui)
    {
        boolean down = Mouse.isButtonDown(2);

        if (down && !middleWasDown)
        {
            KirInvTweaksContainer container = new KirInvTweaksContainer(mc);
            Slot slot = container.getSlotAtMousePosition();
            int section = slot != null ? container.getSlotSection(KirInvTweaksContainer.getSlotNumber(slot)) : -1;

            if (isValidChest(gui))
            {
                if (section == KirInvTweaksContainer.CHEST)
                {
                    playClick(mc);
                    long now = System.currentTimeMillis();

                    if (now - chestAlgorithmClickedAt > CHEST_ALGORITHM_SWAP_MAX_INTERVAL)
                    {
                        chestAlgorithm = 0;
                    }

                    sortChest(mc, chestAlgorithm);
                    chestAlgorithm = (chestAlgorithm + 1) % 3;
                    chestAlgorithmClickedAt = now;
                }
                else if (section == KirInvTweaksContainer.INVENTORY_HOTBAR || section == KirInvTweaksContainer.INVENTORY_NOT_HOTBAR)
                {
                    sortInventory(mc);
                }
            }
            else if (isValidInventory(gui))
            {
                sortInventory(mc);
            }
        }

        middleWasDown = down;
    }

    /** Adds the sort buttons to chests, and the "..." settings button to them and the inventory screens. */
    private static void handleGuiLayout(Minecraft mc, GuiContainer gui)
    {
        boolean chest = isValidChest(gui);
        List buttons = KirCompat.buttons(gui);

        if (!chest && (!isStandardInventory(gui) || gui instanceof GuiEnchantment || gui instanceof GuiContainerCreative))
        {
            return;
        }

        for (int i = 0; i < buttons.size(); ++i)
        {
            if (buttons.get(i) instanceof KirInvTweaksButton)
            {
                return;
            }
        }

        int id = BUTTON_ID;
        int right = KirCompat.guiLeft(gui) + KirCompat.guiWidth(gui);
        int y = KirCompat.guiTop(gui) + 5;

        if (!chest)
        {
            buttons.add(new KirInvTweaksButton(id, right - 15, y, KirInvTweaksButton.SETTINGS, "Inventory settings"));
            return;
        }

        chestAlgorithmClickedAt = 0L;
        boolean tall = isScreen(gui, "GuiAlchChest") || isScreen(gui, "GuiMultiPageChest") || isScreen(gui, "GUIChest");
        int x = right - 16;
        buttons.add(new KirInvTweaksButton(id++, tall ? x + 22 : x - 1, tall ? y - 3 : y, KirInvTweaksButton.SETTINGS, "Inventory settings"));

        if (KirModuleInvTweaks.CHEST_BUTTONS.isOn())
        {
            buttons.add(new KirInvTweaksButton(id++, tall ? x + 22 : x - 13, tall ? y + 12 : y, KirInvTweaksButton.SORT_ROWS, "Sort in rows"));
            buttons.add(new KirInvTweaksButton(id++, tall ? x + 22 : x - 25, tall ? y + 25 : y, KirInvTweaksButton.SORT_COLUMNS, "Sort in columns"));
            buttons.add(new KirInvTweaksButton(id++, tall ? x + 22 : x - 37, tall ? y + 38 : y, KirInvTweaksButton.SORT_DEFAULT, "Default sorting"));
        }
    }

    /** Removes the buttons (Chest Buttons switched Off, say); handleGuiLayout adds them back as they should be. */
    static void resetButtons(Minecraft mc)
    {
        if (mc.currentScreen != null)
        {
            List buttons = KirCompat.buttons(mc.currentScreen);

            for (int i = buttons.size() - 1; i >= 0; --i)
            {
                if (buttons.get(i) instanceof KirInvTweaksButton)
                {
                    buttons.remove(i);
                }
            }
        }
    }

    /** The "..." button: puts a held stack down and opens Kirmod's Inventory Tweaks tab. */
    static void openSettings(Minecraft mc)
    {
        if (mc.currentScreen instanceof GuiContainer && mc.thePlayer.inventory.getItemStack() != null)
        {
            KirInvTweaksContainer container = new KirInvTweaksContainer(mc);

            for (int i = container.getSize(KirInvTweaksContainer.INVENTORY) - 1; i >= 0; --i)
            {
                if (container.getItemStack(KirInvTweaksContainer.INVENTORY, i) == null)
                {
                    container.leftClick(KirInvTweaksContainer.INVENTORY, i);
                    break;
                }
            }
        }

        config.refresh();
        mc.displayGuiScreen(new GuiKirmod(mc.currentScreen, KirModuleInvTweaks.CATEGORY));
    }

    /* ------------------------------------------------------------------ Click shortcuts */

    /** A click from Kirmod's click hook (KirModuleInvTweaks.onWindowClick); true if a shortcut took it. */
    static boolean onWindowClick(Minecraft mc, int windowId, int slot, int button, EntityPlayer player)
    {
        GuiScreen screen = mc.currentScreen;

        if (!(screen instanceof GuiContainer) || screen instanceof GuiContainerCreative || slot < 0 || button > 1 || KirCompat.openContainer(player) == null || KirCompat.openContainer(player).windowId != windowId)
        {
            return false;
        }

        if (!isValidChest(screen) && !isStandardInventory(screen))
        {
            return false;
        }

        if (shortcuts == null)
        {
            shortcuts = new KirInvTweaksShortcuts(mc, config);
        }

        if (!shortcuts.isAnyShortcutDown())
        {
            return false;
        }

        try
        {
            return shortcuts.onClick(slot, button);
        }
        catch (RuntimeException e)
        {
            KirUtil.log("Inventory Tweaks: a shortcut failed", e);
            message("\u00a7cFailed to trigger the shortcut: " + e);
            return true;
        }
    }

    static KirInvTweaksShortcuts getShortcuts(Minecraft mc)
    {
        if (shortcuts == null)
        {
            shortcuts = new KirInvTweaksShortcuts(mc, config);
        }

        return shortcuts;
    }

    /* ------------------------------------------------------------------ Auto-refill and pickups */

    /**
     * When the held hotbar stack runs out or the tool breaks (or a bowl is left from stew), the best stack
     * like it from the inventory takes its place, after a short delay as in Inventory Tweaks.
     */
    private static void handleAutoRefill(Minecraft mc, EntityPlayer player)
    {
        ItemStack current = player.inventory.getCurrentItem();
        int currentId = current == null ? 0 : KirCompat.itemId(current);
        int currentDamage = current == null ? 0 : current.getItemDamage();
        int focusedSlot = player.inventory.currentItem + 27;

        if (currentId != storedStackId || currentDamage != storedStackDamage)
        {
            if (storedFocusedSlot != focusedSlot)
            {
                storedFocusedSlot = focusedSlot;
            }
            else if ((current == null || currentId == 281 /* bowl */ && storedStackId == 282 /* mushroom stew */) && storedStackId != 0 && (mc.currentScreen == null || mc.currentScreen instanceof GuiEditSign) && config.refresh() && config.isAutoRefillAllowed(storedStackId, storedStackDamage))
            {
                try
                {
                    scheduleRefill(mc, focusedSlot, storedStackId, storedStackDamage);
                }
                catch (RuntimeException e)
                {
                    KirUtil.log("Inventory Tweaks: auto-refill failed", e);
                }
            }
        }

        storedStackId = currentId;
        storedStackDamage = currentDamage;
    }

    /** Finds the replacement for the emptied hotbar slot (inventory index slot) and schedules the move. */
    private static void scheduleRefill(Minecraft mc, int slot, int wantedId, int wantedDamage)
    {
        KirInvTweaksContainer container = new KirInvTweaksContainer(mc);
        KirInvTweaksTree tree = config.getTree();
        ItemStack replacement = null;
        int replacementSlot = -1;

        if (!tree.isItemUnknown(wantedId, wantedDamage))
        {
            // The rules that could put something in this slot: the lost item's own, then the slot's rules.
            List matching = new java.util.ArrayList();
            List items = tree.getItems(wantedId, wantedDamage);

            for (int i = 0; i < items.size(); ++i)
            {
                matching.add(new KirInvTweaksRule(tree, "d" + (slot - 26), ((KirInvTweaksTree.Item)items.get(i)).name, 36, 9));
            }

            List rules = config.getRules();

            for (int i = 0; i < rules.size(); ++i)
            {
                KirInvTweaksRule rule = (KirInvTweaksRule)rules.get(i);

                if (rule.getType() == KirInvTweaksRule.SLOT || rule.getType() == KirInvTweaksRule.COLUMN)
                {
                    int[] preferred = rule.getPreferredSlots();

                    for (int k = 0; k < preferred.length; ++k)
                    {
                        if (preferred[k] == slot)
                        {
                            matching.add(rule);
                            break;
                        }
                    }
                }
            }

            for (int r = 0; r < matching.size() && replacement == null; ++r)
            {
                KirInvTweaksRule rule = (KirInvTweaksRule)matching.get(r);

                for (int i = 0; i < 36; ++i)
                {
                    ItemStack candidate = container.getItemStack(KirInvTweaksContainer.INVENTORY, i);

                    if (candidate != null && tree.matches(tree.getItems(KirCompat.itemId(candidate), candidate.getItemDamage()), rule.getKeyword()) && (replacement == null || replacement.stackSize > candidate.stackSize || replacement.stackSize == candidate.stackSize && replacement.getMaxStackSize() == 1 && replacement.getItemDamage() < candidate.getItemDamage()))
                    {
                        replacement = candidate;
                        replacementSlot = i;
                    }
                }
            }
        }
        else
        {
            for (int i = 0; i < 36; ++i)
            {
                ItemStack candidate = container.getItemStack(KirInvTweaksContainer.INVENTORY, i);

                if (candidate != null && KirCompat.itemId(candidate) == wantedId && candidate.getItemDamage() == wantedDamage)
                {
                    replacement = candidate;
                    replacementSlot = i;
                    break;
                }
            }
        }

        if (replacement != null)
        {
            pendingRefillFrom = replacementSlot;
            pendingRefillTo = slot;
            pendingRefillId = KirCompat.itemId(replacement);
            pendingRefillAt = System.currentTimeMillis() + AUTO_REFILL_DELAY;
        }
    }

    /** Makes the scheduled auto-refill move once its delay is over (Inventory Tweaks used a thread). */
    private static void runPendingRefill(Minecraft mc)
    {
        if (pendingRefillFrom < 0 || System.currentTimeMillis() < pendingRefillAt)
        {
            return;
        }

        int from = pendingRefillFrom;
        int to = pendingRefillTo;
        pendingRefillFrom = -1;

        if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiEditSign))
        {
            return;
        }

        KirInvTweaksContainer container = new KirInvTweaksContainer(mc);
        ItemStack stack = container.getItemStack(KirInvTweaksContainer.INVENTORY, from);
        ItemStack target = container.getItemStack(KirInvTweaksContainer.INVENTORY, to);

        // The replacement must still be there, and the slot still empty (or holding the bowl left from stew).
        if (from == to || stack == null || KirCompat.itemId(stack) != pendingRefillId || target != null && KirCompat.itemId(target) != 281 /* bowl */)
        {
            return;
        }

        if (container.move(KirInvTweaksContainer.INVENTORY, from, KirInvTweaksContainer.INVENTORY, to))
        {
            if (KirModuleInvTweaks.SOUNDS.isOn())
            {
                KirCompat.playUiSound(mc, "mob.chickenplop", 1.4F, 0.5F);
            }

            // What came out of the hotbar slot (the bowl) goes to an empty main inventory slot.
            if (container.getItemStack(KirInvTweaksContainer.INVENTORY, from) != null && from >= 27)
            {
                for (int j = 0; j < 36; ++j)
                {
                    if (container.getItemStack(KirInvTweaksContainer.INVENTORY, j) == null)
                    {
                        container.move(KirInvTweaksContainer.INVENTORY, from, KirInvTweaksContainer.INVENTORY, j);
                        break;
                    }
                }
            }
        }
    }

    private static void cloneHotbar(EntityPlayer player)
    {
        ItemStack[] main = player.inventory.mainInventory;

        for (int i = 0; i < 9; ++i)
        {
            hotbarClone[i] = main[i] != null ? main[i].copy() : null;
        }
    }

    /**
     * Sort on pickup: a stack picked up into an empty hotbar slot is moved to where the rules want it (else
     * the first empty main slot), so the hotbar doesn't fill up with whatever is picked up.
     */
    private static void handlePickup(Minecraft mc, EntityPlayer player)
    {
        ItemStack[] main = player.inventory.mainInventory;
        int picked = -1;

        for (int i = 0; i < 9; ++i)
        {
            if (main[i] != null && main[i].animationsToGo > 0 && hotbarClone[i] == null)
            {
                picked = i + 27;
            }
        }

        if (picked == -1 || !config.refresh())
        {
            return;
        }

        KirInvTweaksContainer container = new KirInvTweaksContainer(mc);
        ItemStack stack = container.getItemStack(KirInvTweaksContainer.INVENTORY, picked);

        if (stack == null)
        {
            return;
        }

        KirInvTweaksTree tree = config.getTree();
        List items = tree.getItems(KirCompat.itemId(stack), stack.getItemDamage());
        List rules = config.getRules();
        boolean moveIt = true;

        for (int r = 0; r < rules.size() && moveIt; ++r)
        {
            KirInvTweaksRule rule = (KirInvTweaksRule)rules.get(r);

            if (!tree.matches(items, rule.getKeyword()))
            {
                continue;
            }

            int[] preferred = rule.getPreferredSlots();

            for (int k = 0; k < preferred.length; ++k)
            {
                int target = preferred[k];

                if (target == picked)
                {
                    // The rules want it right where it landed.
                    moveIt = false;
                    break;
                }

                if (container.getItemStack(KirInvTweaksContainer.INVENTORY, target) == null && container.move(KirInvTweaksContainer.INVENTORY, picked, KirInvTweaksContainer.INVENTORY, target))
                {
                    return;
                }
            }
        }

        if (moveIt)
        {
            for (int i = 0; i < 36; ++i)
            {
                if (container.getItemStack(KirInvTweaksContainer.INVENTORY, i) == null && container.move(KirInvTweaksContainer.INVENTORY, picked, KirInvTweaksContainer.INVENTORY, i))
                {
                    break;
                }
            }
        }
    }

    static void playClick(Minecraft mc)
    {
        if (KirModuleInvTweaks.SOUNDS.isOn())
        {
            KirCompat.playUiSound(mc, "random.click", 0.6F, 1.8F);
        }
    }
}
