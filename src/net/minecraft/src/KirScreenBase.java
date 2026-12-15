package net.minecraft.src;

/**
 * A screen of Kirmod's. From 1.7 a screen that opens a GuiYesNo must say it takes its answer (GuiYesNoCallback);
 * GuiScreen.confirmClicked is that answer. Before, every screen does (before 1.2.4 the answer is deleteWorld, passed on
 * to confirmClicked below).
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
}
