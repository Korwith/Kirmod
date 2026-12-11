package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Stands in for the game's HUD (mc.ingameGUI) while Kirmod's screens are open: draws nothing, and passes everything
 * else (ticks, chat, the record message) on to the real one, which is put back on close. Copy for the versions before
 * 1.3, whose chat lives in GuiIngame itself (GuiNewChat from 1.3); Minecraft 1.2.5 copy, whose chat also keeps the
 * lines sent (func_50013_c) and scrolls.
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

    public void clearChatMessages()
    {
        this.hud.clearChatMessages();
    }

    public void addChatMessage(String par1Str)
    {
        this.hud.addChatMessage(par1Str);
    }

    public void setRecordPlayingMessage(String par1Str)
    {
        this.hud.setRecordPlayingMessage(par1Str);
    }

    public java.util.List func_50013_c()
    {
        return this.hud.func_50013_c();
    }

    public void func_50014_d()
    {
        this.hud.func_50014_d();
    }

    public void func_50011_a(int par1)
    {
        this.hud.func_50011_a(par1);
    }

    public ChatClickData func_50012_a(int par1, int par2)
    {
        return this.hud.func_50012_a(par1, par2);
    }

    public boolean isChatOpen()
    {
        return this.hud.isChatOpen();
    }

    public void addChatMessageTranslate(String par1Str)
    {
        this.hud.addChatMessageTranslate(par1Str);
    }
}
