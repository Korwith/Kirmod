package net.minecraft.src;

//#if MC < b1.0
/**
 * Alpha has no Inventory Tweaks (its inventory screens move stacks themselves: there is no container to click through,
 * and no shift-click), so the tab is left out; the settings screen still names its category.
 */
public class KirModuleInvTweaks
{
    /** The tab, in Kirmod's own section of the sidebar. */
    public static final String CATEGORY = "Inventory Tweaks";
}
//#else
import java.io.File;
import net.minecraft.client.Minecraft;

/**
 * Inventory Tweaks (1.39), the first row of Kirmod's "Inventory Tweaks" tab: switches the whole of Kirmod's
 * Inventory Tweaks (KirInvTweaks) on or off. Its panel under the row, always open, shows the ruleset in use
 * and has the buttons of the original mod's settings screens: the rules, tree and shortcut-key files, the
 * shortcuts help, the next ruleset and reloading the files. The other options of the tab are
 * KirModuleInvTweaks.Option rows, read by KirInvTweaks through isOn().
 *
 * The first time Kirmod 1.39 starts, each option takes its value from the original mod's InvTweaks.cfg, if
 * there is one, so an existing setup carries over.
 */
public class KirModuleInvTweaks extends KirModule
{
    /** The tab, in Kirmod's own section of the sidebar. */
    public static final String CATEGORY = "Inventory Tweaks";

    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final KirModuleInvTweaks MAIN = new KirModuleInvTweaks();

    public static final Option MIDDLE_CLICK = new Option("invTweaksMiddleClick", "Middle-Click Sorting", "Middle-Click Sort", 1, "enableMiddleClick", new String[] {
        "Sort with the middle mouse button in chests and the inventory.",
        "On a chest's slots it sorts the chest; click again within 2 seconds to sort it in columns, then in rows. On your inventory's slots it sorts your inventory by the rules."
    });
    public static final Option CHEST_BUTTONS = new Option("invTweaksChestButtons", "Chest Buttons", "Chest Buttons", 1, "showChestButtons", new String[] {
        "Adds three small buttons at the top right of chests and dispensers: sort, sort in columns and sort in rows.",
        note("The \"...\" button that opens this tab is always there.")
    });
    public static final Option SHORTCUTS = new Option("invTweaksShortcuts", "Shortcuts", "Shortcuts", 1, "enableShortcuts", new String[] {
        "Click shortcuts to move items around: Ctrl + click moves one item, Ctrl + Shift + click every stack of that kind, Space + click everything, Alt + click drops, 1-9 + click moves to that hotbar slot, Up / Down + click to the section above or below. Right-click instead for an empty slot.",
        note("\"Shortcuts Help...\" below lists them; \"Shortcut Keys...\" changes the keys.")
    });
    public static final Option AUTO_REFILL = new Option("invTweaksAutoRefill", "Auto-Refill", "Auto-Refill", 1, "enableAutoRefill", new String[] {
        "When the stack in your hand runs out or your tool breaks, a stack like it from your inventory takes its place.",
        note("The rules file's \"autorefill\" lines limit which items it replaces.")
    });
    public static final Option SORT_ON_PICKUP = new Option("invTweaksSortOnPickup", "Sort on Pickup", "Sort on Pickup", 0, "enableSortingOnPickup", new String[] {
        "Moves what you pick up out of the hotbar to where the rules want it (or to the main inventory), so the hotbar doesn't fill up with everything you pick up."
    });
    public static final Option AUTO_EQUIP_ARMOR = new Option("invTweaksAutoEquipArmor", "Auto-Equip Armor", "Auto-Equip Armor", 0, "enableAutoEquipArmor", new String[] {
        "Sorting the inventory also puts on the best armor you carry.",
        note("On PvP servers, auto-refill and auto-equip armor are often considered cheating.")
    });
    public static final Option SOUNDS = new Option("invTweaksSounds", "Sounds", "Sounds", 1, "enableSounds", new String[] {
        "Plays a click when sorting and a plop when auto-refill replaces a stack."
    });

    private static final int BUTTON_H = 16;
    private static final int ROWS = 3;
    private static final int PANEL_H = 32 + ROWS * (BUTTON_H + 4) + 2;
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_TEXT_DIM = 0xA0A0A0;
    private static final int COLOR_BAD = 0xFF7070;
    private static final int COLOR_ACCENT = 0x94E4D3;

    private static final String[] BUTTONS = new String[] {"Edit Rules...", "Edit Tree...", "Shortcut Keys...", "Shortcuts Help...", "Next Ruleset", "Reload Files"};

    private KirModuleInvTweaks()
    {
        super("invTweaks", "Inventory Tweaks", "Inventory Tweaks", 1, "invtweaks", "inventorytweaks");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Inventory Tweaks, built in: sorts your inventory by a rules file with the sort key (" + KirHotkey.keyName(KirCompat.keyCode(KirInvTweaks.SORT_KEY)) + ", in the Hotkeys panel), sorts chests, adds click shortcuts and refills your hand as stacks run out.",
            "Holding the sort key a second switches to the next ruleset of the rules file; the sort key with a number picks one.",
            describeValue("Off", "none of it: the rows below do nothing."),
            describeValue("On", "as the rows below set it."),
            KirInvTweaks.isOriginalInstalled() ? "\u00a7cThe original Inventory Tweaks mod is installed, so this stays off. Remove its zip from mods to use this one." : note("Uses the original's files in .minecraft/config (InvTweaksRules.txt, InvTweaksTree.txt, InvTweaks.cfg). Inventory Tweaks by Jimeo Wan, MIT licence.")
        };
    }

    public boolean isAvailable()
    {
        return !KirInvTweaks.isOriginalInstalled() && KirInteraction.isClientAvailable();
    }

    public void install()
    {
        importFromInvTweaks(this, "enabled");
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 1 && !KirInvTweaks.isOriginalInstalled())
        {
            KirInteraction.installClient(mc);
            KirInvTweaks.update(mc);
        }
    }

    protected void onValueChanged()
    {
        KirInvTweaks.resetButtons(ModLoader.getMinecraftInstance());
    }

    public boolean onWindowClick(Minecraft mc, int windowId, int slot, int button, boolean shift, EntityPlayer player)
    {
        return SHORTCUTS.isOn() && KirInvTweaks.onWindowClick(mc, windowId, slot, button, player);
    }

    /** Whether Inventory Tweaks as a whole is on. */
    static boolean isActive()
    {
        return MAIN.isEnabled() && MAIN.getValue() == 1 && MAIN.isAvailable();
    }

    /**
     * The first time this version runs, takes a module's value from InvTweaks.cfg's property (true/false), if
     * the original mod left one. "enabled" (the main switch) has none: it is On.
     */
    static void importFromInvTweaks(KirModule module, String property)
    {
        if (mod_Kirmod.getSetting(module.getKey(), (String)null) != null)
        {
            return;
        }

        String value = KirInvTweaks.getConfig().getProperty(property);

        if ("true".equalsIgnoreCase(value))
        {
            module.loadValue(1);
        }
        else if ("false".equalsIgnoreCase(value))
        {
            module.loadValue(0);
        }
    }

    /* ------------------------------------------------------------------ The panel under the row */

    public boolean isPreviewAlwaysOpen()
    {
        return true;
    }

    public int getPreviewHeight(int width)
    {
        return PANEL_H;
    }

    public void drawPreview(Minecraft mc, int left, int y, int right, int mouseX, int mouseY)
    {
        FontRenderer font = mc.fontRenderer;
        KirInvTweaksConfig config = KirInvTweaks.getConfig();
        boolean loaded = config.refresh();
        int width = right - left - 12;
        String line1;
        String line2;
        int color2 = COLOR_TEXT_DIM;

        if (config.getError() != null)
        {
            line1 = "\u00a7cThe rules or tree file has an error";
            line2 = config.getError();
            color2 = COLOR_BAD;
        }
        else if (!loaded)
        {
            line1 = "No rules loaded";
            line2 = "";
        }
        else
        {
            line1 = "Ruleset: \u00a7l" + config.getRulesetName() + "\u00a7r" + (config.getRulesetCount() > 1 ? "\u00a77  (" + (config.getRulesetIndex() + 1) + " of " + config.getRulesetCount() + ")" : "");
            line2 = config.getRules().size() + " rules, " + config.getLockedCount() + " locked slots, sort key " + KirHotkey.keyName(KirCompat.keyCode(KirInvTweaks.SORT_KEY));

            if (!config.getInvalidKeywords().isEmpty())
            {
                line2 = "Unknown keywords: " + config.getInvalidKeywords();
                color2 = COLOR_BAD;
            }
        }

        font.drawString(KirCompat.trimToWidth(font, line1, width), left + 6, y + 6, COLOR_TEXT);
        font.drawString(KirCompat.trimToWidth(font, line2, width), left + 6, y + 17, color2);
        int half = (right - left - 12 - 4) / 2;

        for (int i = 0; i < BUTTONS.length; ++i)
        {
            int bx = i % 2 == 0 ? left + 6 : right - 6 - half;
            int by = y + 32 + i / 2 * (BUTTON_H + 4);
            boolean enabled = i != 4 || config.getRulesetCount() > 1;
            KirModuleBackups.drawButton(font, bx, by, bx + half, BUTTONS[i], enabled, isOver(mouseX, mouseY, bx, by, bx + half, by + BUTTON_H));
        }
    }

    public boolean previewClicked(int left, int y, int right, int mouseX, int mouseY, int button)
    {
        if (button != 0)
        {
            return false;
        }

        Minecraft mc = ModLoader.getMinecraftInstance();
        KirInvTweaksConfig config = KirInvTweaks.getConfig();
        int half = (right - left - 12 - 4) / 2;

        for (int i = 0; i < BUTTONS.length; ++i)
        {
            int bx = i % 2 == 0 ? left + 6 : right - 6 - half;
            int by = y + 32 + i / 2 * (BUTTON_H + 4);

            if (!isOver(mouseX, mouseY, bx, by, bx + half, by + BUTTON_H))
            {
                continue;
            }

            switch (i)
            {
                case 0:
                    config.refresh();
                    openFile(KirInvTweaksConfig.getRulesFile());
                    return true;

                case 1:
                    config.refresh();
                    openFile(KirInvTweaksConfig.getTreeFile());
                    return true;

                case 2:
                    KirInvTweaksConfig.writeDefaultProps();
                    openFile(KirInvTweaksConfig.getPropsFile());
                    return true;

                case 3:
                    mc.displayGuiScreen(new GuiKirInvTweaksHelp(mc.currentScreen));
                    return true;

                case 4:
                    return config.refresh() && config.nextRuleset() != null;

                case 5:
                    config.reload();
                    return true;
            }
        }

        return false;
    }

    private static boolean isOver(int mouseX, int mouseY, int left, int top, int right, int bottom)
    {
        return mouseX >= left && mouseX < right && mouseY >= top && mouseY < bottom;
    }

    /** Opens a text file in the system's editor. */
    static void openFile(File file)
    {
        String path = file.getAbsolutePath();

        try
        {
            if (KirCompat.isMac())
            {
                Runtime.getRuntime().exec(new String[] {"/usr/bin/open", "-t", path});
            }
            else if (KirCompat.isWindows())
            {
                Runtime.getRuntime().exec(new String[] {"cmd.exe", "/C", "start", "\"Open file\"", path});
            }
            else
            {
                Runtime.getRuntime().exec(new String[] {"xdg-open", path});
            }
        }
        catch (Exception e)
        {
            KirUtil.log("Could not open " + path, e);
            KirInvTweaks.message("\u00a7cCould not open " + path);
        }
    }

    /** One Off/On option of the Inventory Tweaks tab; does something only while Inventory Tweaks is On. */
    public static class Option extends KirModule
    {
        private final String property;
        private final String[] tooltip;

        Option(String key, String title, String buttonTitle, int defaultValue, String property, String[] tooltip)
        {
            super(key, title, buttonTitle, defaultValue, (String)null);
            this.property = property;
            this.tooltip = tooltip;
        }

        public String[] getValueNames()
        {
            return VALUES;
        }

        public String getCategory()
        {
            return CATEGORY;
        }

        public String[] getTooltip()
        {
            return this.tooltip;
        }

        public boolean isAvailable()
        {
            return MAIN.isAvailable();
        }

        public void install()
        {
            importFromInvTweaks(this, this.property);
        }

        protected void onValueChanged()
        {
            KirInvTweaks.resetButtons(ModLoader.getMinecraftInstance());
        }

        /** Whether this option is on and Inventory Tweaks is too. */
        public boolean isOn()
        {
            return this.isEnabled() && this.getValue() == 1 && isActive();
        }
    }
}
//#endif
