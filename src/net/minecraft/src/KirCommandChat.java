package net.minecraft.src;

/**
 * The chat screen of mod_CommandLib (GuiCommandLibChat): client commands run on enter instead of being sent to the
 * server. Before 1.2.4 GuiChat starts empty and keeps its text in a String (message).
 */
public class KirCommandChat extends GuiChat
{
//#if MC < b1.0
    private static final java.lang.reflect.Field MESSAGE = KirUtil.findField(GuiChat.class, "message");

//#endif
    public KirCommandChat(String par1Str)
    {
//#if MC < b1.0
        try
        {
            // Private in Alpha.
            MESSAGE.set(this, par1Str == null ? "" : par1Str);
        }
        catch (Exception var3)
        {
            ;
        }
//#elif MC < 1.2.4
        this.message = par1Str == null ? "" : par1Str;
//#else
        super(par1Str);
//#endif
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

//#if MC < 1.8
        super.keyTyped(par1, par2);
//#else
        try
        {
            super.keyTyped(par1, par2);
        }
        catch (java.io.IOException var4)
        {
            throw new RuntimeException(var4);
        }
//#endif
    }
}
