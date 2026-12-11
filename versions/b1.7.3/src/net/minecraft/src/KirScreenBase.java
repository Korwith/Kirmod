package net.minecraft.src;

/**
 * A screen of Kirmod's (Minecraft 1.3.2 copy). From 1.7 a screen that opens a GuiYesNo must say it takes its answer
 * (GuiYesNoCallback); before, every screen does.
 */
public class KirScreenBase extends GuiScreen
{

    /**
     * GuiYesNo's answer before 1.2 (named for the world list's delete question): passed to confirmClicked, which the
     * screens implement as from 1.2.
     */
    public void deleteWorld(boolean par1, int par2)
    {
        this.confirmClicked(par1, par2);
    }

    /** A yes/no question's answer (GuiScreen.confirmClicked from 1.2): id is the question's. */
    public void confirmClicked(boolean par1, int par2)
    {
    }
}
