package net.minecraft.src;

/**
 * The chat screen of mod_CommandLib (GuiCommandLibChat): client commands run on enter instead of being sent to the
 * server. The chat screen differs between versions; this copy is for Minecraft 1.2 and later.
 */
public class KirCommandChat extends GuiChat
{
    public KirCommandChat(String par1Str)
    {
        super(par1Str);
    }

    protected void keyTyped(char par1, int par2)
    {
        if (par2 == 28)
        {
            String var3 = KirCompat.chatText(this).trim();

            if (var3.length() > 0 && mod_CommandLib.dispatch(var3))
            {
                KirCompat.addSentMessage(this.mc, var3);
                this.mc.displayGuiScreen((GuiScreen)null);
                return;
            }
        }

        super.keyTyped(par1, par2);
    }
}
