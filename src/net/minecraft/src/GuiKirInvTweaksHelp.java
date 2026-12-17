//#if MC >= b1.0
package net.minecraft.src;

import org.lwjgl.input.Keyboard;

/**
 * Inventory Tweaks' shortcuts help (its "?" screen), opened from the Inventory Tweaks panel in Kirmod's
 * settings: every click shortcut with its keys as InvTweaks.cfg sets them.
 */
public class GuiKirInvTweaksHelp extends KirScreenBase
{
    private final GuiScreen parent;

    public GuiKirInvTweaksHelp(GuiScreen parent)
    {
        this.parent = parent;
    }

    public void initGui()
    {
        KirCompat.buttons(this).clear();
        KirCompat.buttons(this).add(new GuiButton(0, this.width / 2 - 100, Math.min(this.height - 28, this.height / 6 + 168), "Done"));
    }

    protected void actionPerformed(GuiButton button)
    {
        if (button.id == 0)
        {
            this.mc.displayGuiScreen(this.parent);
        }
    }

    protected void keyTyped(char c, int key)
    {
        if (key == Keyboard.KEY_ESCAPE)
        {
            this.mc.displayGuiScreen(this.parent);
        }
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.mc.fontRenderer, "Inventory Tweaks: shortcuts", this.width / 2, 12, 0xFFFFFF);
        KirInvTweaksShortcuts shortcuts = KirInvTweaks.getShortcuts(this.mc);
        KirInvTweaks.getConfig().refresh();
        int y = Math.max(28, this.height / 6 - 2);
        int moves = 0xFFFF00;
        int targets = 0x00FF33;
        int crafting = 0xFF8800;
        String click = " + Click";
        this.drawLine("Move one stack", "LShift or RShift" + click, moves, y);
        y += 12;
        this.drawLine("  to the section above", keyName(KirCompat.keyCode(this.mc.gameSettings.keyBindForward)) + " or " + shortcuts.describe("shortcutKeyToUpperSection") + click, moves, y);
        y += 12;
        this.drawLine("  to the section below", keyName(KirCompat.keyCode(this.mc.gameSettings.keyBindBack)) + " or " + shortcuts.describe("shortcutKeyToLowerSection") + click, moves, y);
        y += 12;
        this.drawLine("Move one item", shortcuts.describe("shortcutKeyOneItem") + click, moves, y);
        y += 12;
        this.drawLine("Move all items of that kind", shortcuts.describe("shortcutKeyAllItems") + click, moves, y);
        y += 12;
        this.drawLine("Move everything", shortcuts.describe("shortcutKeyEverything") + click, moves, y);
        y += 19;
        this.drawLine("Move to a hotbar slot", "1-9" + click, targets, y);
        y += 12;
        this.drawLine("Move to an empty slot", "(any shortcut) + Right-click", targets, y);
        y += 12;
        this.drawLine("Drop", shortcuts.describe("shortcutKeyDrop") + click, targets, y);
        y += 19;
        this.drawLine("Craft all to the inventory", "LShift or RShift" + click, crafting, y);
        y += 12;
        this.drawLine("Craft one to the inventory", shortcuts.describe("shortcutKeyOneItem") + click, crafting, y);
        y += 19;
        this.drawLine("Pick a sorting ruleset", "1-9 + " + keyName(KirCompat.keyCode(KirInvTweaks.SORT_KEY)) + " (or hold it)", 0x88FFFF, y);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static String keyName(int code)
    {
        return KirHotkey.keyName(code);
    }

    private void drawLine(String label, String keys, int color, int y)
    {
        int labelX = Math.max(10, this.width / 2 - 190);
        int split = Math.max(this.width / 2 - 30, labelX + this.mc.fontRenderer.getStringWidth("Move all items of that kind") + 10);
        this.drawString(this.mc.fontRenderer, label, labelX, y, 0xFFFFFF);
        this.drawString(this.mc.fontRenderer, KirCompat.trimToWidth(this.mc.fontRenderer, keys, Math.max(20, this.width - split - 10)), split, y, color);
    }
}
//#endif
