package net.minecraft.src;

/**
 * F3 + Esc (KirF3Keybinds): pauses the game like the pause menu (in singleplayer) but shows only "Game Paused" at the
 * top, over the world without darkening it, as modern Minecraft does. Esc goes back to the game.
 */
public class GuiKirmodPaused extends KirScreenBase
{
    public void drawScreen(int par1, int par2, float par3)
    {
        this.drawCenteredString(this.mc.fontRenderer, "Game Paused", this.width / 2, 10, 16777215);
        super.drawScreen(par1, par2, par3);
    }
}
