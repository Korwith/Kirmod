package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Stands in for the game's HUD (mc.ingameGUI) while the screen is open: draws nothing, and passes
 * everything else (ticks, chat, the record message) on to the real one, which is put back on close.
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
    public void renderGameOverlay(float par1, boolean par2, int par3, int par4)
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
}
