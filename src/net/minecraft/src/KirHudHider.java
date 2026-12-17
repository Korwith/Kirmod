package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Stands in for the game's HUD (mc.ingameGUI) while the screen is open: draws nothing, and passes
 * everything else (ticks, chat, the record message; from 1.8 also titles, the tab list and the spectator menu) on to
 * the real one, which is put back on close.
 */
public class KirHudHider extends GuiIngame
{
    private final Minecraft game;
    private final GuiIngame hud;

    KirHudHider(Minecraft mc, GuiIngame hud)
    {
        super(mc);
        this.game = mc;
        this.hud = hud;
    }

    /** Only the GL setup the screen drawn next relies on: the 2D projection and the state the HUD leaves. */
//#if MC < 1.8
    public void renderGameOverlay(float par1, boolean par2, int par3, int par4)
//#else
    public void renderGameOverlay(float par1)
//#endif
    {
        KirCompat.setupOverlay(this.game);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
    }

    public void updateTick()
    {
        this.hud.updateTick();
    }

    public void setRecordPlayingMessage(String par1Str)
    {
        this.hud.setRecordPlayingMessage(par1Str);
    }

    public GuiNewChat getChatGUI()
    {
        return this.hud.getChatGUI();
    }

    public int getUpdateCounter()
    {
        return this.hud.getUpdateCounter();
    }
//#if MC >= 1.8

    public void setRecordPlaying(String par1Str, boolean par2)
    {
        this.hud.setRecordPlaying(par1Str, par2);
    }

    public void setRecordPlaying(IChatComponent par1IChatComponent, boolean par2)
    {
        this.hud.setRecordPlaying(par1IChatComponent, par2);
    }

    public void displayTitle(String par1Str, String par2Str, int par3, int par4, int par5)
    {
        this.hud.displayTitle(par1Str, par2Str, par3, par4, par5);
    }

    public GuiSpectator getSpectatorGui()
    {
        return this.hud.getSpectatorGui();
    }

    public GuiPlayerTabOverlay getTabList()
    {
        return this.hud.getTabList();
    }

    /** Resets the title's timing; GuiIngame's constructor calls it too, before hud is set. */
    public void func_175177_a()
    {
        if (this.hud != null)
        {
            this.hud.func_175177_a();
        }
    }

    public void func_181029_i()
    {
        this.hud.func_181029_i();
    }
//#endif
}
