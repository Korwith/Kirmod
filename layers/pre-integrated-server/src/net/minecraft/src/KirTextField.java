package net.minecraft.src;

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import org.lwjgl.input.Keyboard;

/**
 * A one-line text box with the API of Minecraft 1.3's GuiTextField (getText, setText, isFocused, textboxKeyTyped,
 * mouseClicked, drawTextBox...), for the versions before 1.3, whose GuiTextField is older and differs in every version
 * (b1.7.3 to 1.1 lack most of it; 1.2.5 has it under searge names). Kirmod's shared screens name GuiTextField; these
 * versions rename it to this class (versions/<version>/renames.txt), so the screens work the same everywhere.
 *
 * Draws like 1.3's: a black box with a grey border (unless the background is off), the text in light grey, and a
 * blinking cursor while focused. Typing, backspace, delete, the arrows, home, end, and copy, cut and paste of the
 * whole text (ctrl+A selects it, which the next key replaces) work as there.
 */
public class KirTextField extends Gui
{
    private final FontRenderer font;
    public int xPos;
    public int yPos;
    public int width;
    public int height;

    private String text = "";
    private int maxLength = 32;
    private int cursorCounter;
    private int cursor;
    private int scroll;
    private boolean allSelected;
    private boolean focused;
    private boolean background = true;
    private boolean enabled = true;

    public KirTextField(FontRenderer font, int x, int y, int width, int height)
    {
        this.font = font;
        this.xPos = x;
        this.yPos = y;
        this.width = width;
        this.height = height;
    }

    /** Counts frames for the cursor's blink (call from the screen's updateScreen). */
    public void updateCursorCounter()
    {
        ++this.cursorCounter;
    }

    public void setText(String text)
    {
        this.text = text == null ? "" : (text.length() > this.maxLength ? text.substring(0, this.maxLength) : text);
        this.cursor = this.text.length();
        this.allSelected = false;
    }

    public String getText()
    {
        return this.text;
    }

    public void setMaxStringLength(int length)
    {
        this.maxLength = length;

        if (this.text.length() > length)
        {
            this.text = this.text.substring(0, length);
            this.cursor = Math.min(this.cursor, length);
        }
    }

    public int getMaxStringLength()
    {
        return this.maxLength;
    }

    public void setEnableBackgroundDrawing(boolean draws)
    {
        this.background = draws;
    }

    public boolean getEnableBackgroundDrawing()
    {
        return this.background;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public boolean isFocused()
    {
        return this.focused;
    }

    public void setFocused(boolean focused)
    {
        if (focused && !this.focused)
        {
            this.cursorCounter = 0;
        }

        this.focused = focused;
    }

    public void setCursorPositionEnd()
    {
        this.cursor = this.text.length();
        this.allSelected = false;
    }

    /** Inserts text at the cursor (replacing everything when it is all selected). */
    public void writeText(String typed)
    {
        StringBuilder var2 = new StringBuilder();

        for (int var3 = 0; var3 < typed.length(); ++var3)
        {
            char var4 = typed.charAt(var3);

            if (var4 >= ' ' && var4 != 127 && var4 != '§')
            {
                var2.append(var4);
            }
        }

        if (this.allSelected)
        {
            this.text = "";
            this.cursor = 0;
            this.allSelected = false;
        }

        String var5 = var2.toString();
        int var6 = this.maxLength - this.text.length();

        if (var5.length() > var6)
        {
            var5 = var5.substring(0, Math.max(0, var6));
        }

        this.text = this.text.substring(0, this.cursor) + var5 + this.text.substring(this.cursor);
        this.cursor += var5.length();
    }

    /** A key typed while focused; returns whether the box used it. */
    public boolean textboxKeyTyped(char typed, int key)
    {
        if (!this.enabled || !this.focused)
        {
            return false;
        }

        boolean var3 = KirUtil.ctrlDown();

        if (var3 && key == Keyboard.KEY_A)
        {
            this.allSelected = true;
            this.cursor = this.text.length();
            return true;
        }

        if (var3 && (key == Keyboard.KEY_C || key == Keyboard.KEY_X))
        {
            setClipboard(this.text);

            if (key == Keyboard.KEY_X)
            {
                this.setText("");
            }

            return true;
        }

        if (var3 && key == Keyboard.KEY_V)
        {
            this.writeText(clipboard());
            return true;
        }

        switch (key)
        {
            case Keyboard.KEY_BACK:
                if (this.allSelected)
                {
                    this.setText("");
                }
                else if (this.cursor > 0)
                {
                    this.text = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
                    --this.cursor;
                }

                return true;

            case Keyboard.KEY_DELETE:
                if (this.allSelected)
                {
                    this.setText("");
                }
                else if (this.cursor < this.text.length())
                {
                    this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
                }

                return true;

            case Keyboard.KEY_LEFT:
                this.allSelected = false;
                this.cursor = Math.max(0, this.cursor - 1);
                return true;

            case Keyboard.KEY_RIGHT:
                this.allSelected = false;
                this.cursor = Math.min(this.text.length(), this.cursor + 1);
                return true;

            case Keyboard.KEY_HOME:
                this.allSelected = false;
                this.cursor = 0;
                return true;

            case Keyboard.KEY_END:
                this.setCursorPositionEnd();
                return true;

            default:
                if (typed >= ' ' && typed != 127 && typed != '§')
                {
                    this.writeText(Character.toString(typed));
                    return true;
                }

                return false;
        }
    }

    /** A click: focuses the box if it is inside, else unfocuses it. */
    public void mouseClicked(int x, int y, int button)
    {
        boolean var4 = x >= this.xPos && x < this.xPos + this.width && y >= this.yPos && y < this.yPos + this.height;
        this.setFocused(this.enabled && var4);

        if (this.focused && button == 0)
        {
            int var5 = x - this.textLeft() + this.font.getStringWidth(this.text.substring(0, this.scroll));
            this.allSelected = false;
            this.cursor = this.text.length();

            for (int var6 = 0; var6 <= this.text.length(); ++var6)
            {
                if (this.font.getStringWidth(this.text.substring(0, var6)) > var5)
                {
                    this.cursor = Math.max(0, var6 - 1);
                    break;
                }
            }
        }
    }

    private int textLeft()
    {
        return this.background ? this.xPos + 4 : this.xPos;
    }

    private int innerWidth()
    {
        return this.background ? this.width - 8 : this.width;
    }

    public void drawTextBox()
    {
        if (this.background)
        {
            drawRect(this.xPos - 1, this.yPos - 1, this.xPos + this.width + 1, this.yPos + this.height + 1, 0xFFA0A0A0);
            drawRect(this.xPos, this.yPos, this.xPos + this.width, this.yPos + this.height, 0xFF000000);
        }

        // Scrolls so the cursor stays in view.
        int var1 = this.innerWidth();
        this.scroll = Math.min(this.scroll, this.cursor);

        while (this.scroll < this.cursor && this.font.getStringWidth(this.text.substring(this.scroll, this.cursor)) > var1)
        {
            ++this.scroll;
        }

        String var2 = this.text.substring(this.scroll);

        while (var2.length() > 0 && this.font.getStringWidth(var2) > var1)
        {
            var2 = var2.substring(0, var2.length() - 1);
        }

        int var3 = this.textLeft();
        int var4 = this.background ? this.yPos + (this.height - 8) / 2 : this.yPos;
        int var5 = this.enabled ? 0xE0E0E0 : 0x707070;

        if (this.allSelected && var2.length() > 0)
        {
            drawRect(var3 - 1, var4 - 1, var3 + this.font.getStringWidth(var2) + 1, var4 + 9, 0xFF3060C0);
        }

        this.font.drawStringWithShadow(var2, var3, var4, var5);

        if (this.focused && this.cursorCounter / 6 % 2 == 0)
        {
            int var6 = var3 + this.font.getStringWidth(this.text.substring(this.scroll, Math.min(this.text.length(), Math.max(this.scroll, this.cursor))));

            if (this.cursor >= this.text.length())
            {
                this.font.drawStringWithShadow("_", var6, var4, var5);
            }
            else
            {
                drawRect(var6, var4 - 1, var6 + 1, var4 + 9, 0xFFD0D0D0);
            }
        }
    }

    private static String clipboard()
    {
        try
        {
            Transferable var0 = Toolkit.getDefaultToolkit().getSystemClipboard().getContents((Object)null);

            if (var0 != null && var0.isDataFlavorSupported(DataFlavor.stringFlavor))
            {
                return (String)var0.getTransferData(DataFlavor.stringFlavor);
            }
        }
        catch (Exception var1)
        {
            ;
        }

        return "";
    }

    private static void setClipboard(String text)
    {
        try
        {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), (java.awt.datatransfer.ClipboardOwner)null);
        }
        catch (Exception var2)
        {
            ;
        }
    }
}
