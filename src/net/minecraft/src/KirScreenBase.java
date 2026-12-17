package net.minecraft.src;
//#if MC >= 1.8

import java.io.IOException;
//#endif

/**
 * A screen of Kirmod's. From 1.7 a screen that opens a GuiYesNo must say it takes its answer (GuiYesNoCallback);
 * GuiScreen.confirmClicked is that answer. Before, every screen does (before 1.2.4 the answer is deleteWorld, passed on
 * to confirmClicked below). From 1.8 GuiScreen's input methods may throw IOException (here they don't: Kirmod's screens
 * override them as before), and a mouse button let go is mouseReleased (passed on to mouseMovedOrUp, 1.7's name).
 */
//#if MC < 1.7
public class KirScreenBase extends GuiScreen
//#else
public class KirScreenBase extends GuiScreen implements GuiYesNoCallback
//#endif
{
//#if MC < 1.2.4

    /**
     * GuiYesNo's answer before 1.2.4 (named for the world list's delete question): passed to confirmClicked, which the
     * screens implement as from 1.2.4.
     */
    public void deleteWorld(boolean par1, int par2)
    {
        this.confirmClicked(par1, par2);
    }

    /** A yes/no question's answer (GuiScreen.confirmClicked from 1.2.4): id is the question's. */
    public void confirmClicked(boolean par1, int par2)
    {
    }
//#endif
//#if MC >= 1.8

    protected void keyTyped(char par1, int par2)
    {
        try
        {
            super.keyTyped(par1, par2);
        }
        catch (IOException var4)
        {
            throw new RuntimeException(var4);
        }
    }

    protected void mouseClicked(int par1, int par2, int par3)
    {
        try
        {
            super.mouseClicked(par1, par2, par3);
        }
        catch (IOException var5)
        {
            throw new RuntimeException(var5);
        }
    }

    protected void actionPerformed(GuiButton par1GuiButton)
    {
        try
        {
            super.actionPerformed(par1GuiButton);
        }
        catch (IOException var3)
        {
            throw new RuntimeException(var3);
        }
    }

    public void handleInput()
    {
        try
        {
            super.handleInput();
        }
        catch (IOException var2)
        {
            throw new RuntimeException(var2);
        }
    }

    public void handleMouseInput()
    {
        try
        {
            super.handleMouseInput();
        }
        catch (IOException var2)
        {
            throw new RuntimeException(var2);
        }
    }

    public void handleKeyboardInput()
    {
        try
        {
            super.handleKeyboardInput();
        }
        catch (IOException var2)
        {
            throw new RuntimeException(var2);
        }
    }

    protected final void mouseReleased(int par1, int par2, int par3)
    {
        this.mouseMovedOrUp(par1, par2, par3);
    }

    /** A mouse button let go (state is the button), or the mouse moved (state -1; 1.8 says neither). */
    protected void mouseMovedOrUp(int par1, int par2, int par3)
    {
        super.mouseReleased(par1, par2, par3);
    }
//#endif
}
