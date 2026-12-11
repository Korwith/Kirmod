package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * A hook that runs every frame right before it is drawn, at the main menu too (copy for the versions before 1.3).
 *
 * From 1.3 Kirmod hooks the profiler's "display" section. Before 1.3 there is no profiler instance to replace (b1.7.3
 * has none, 1.0 to 1.2.5 a class of static methods), so mc.entityRenderer is replaced instead: its
 * updateCameraAndRender draws each frame, after the game ticks (which is where keys open screens). Risugami's ModLoader
 * already put its EntityRendererProxy there, which runs ModLoader's tick hooks after the frame; this subclass of it runs
 * mod_Kirmod.beforeFrame first and then the proxy, so ModLoader's hooks still run. It takes over the renderer's state
 * (OptiFine's own EntityRenderer included, which the proxy extends).
 *
 * If the renderer can't be replaced (another mod replaced it already), mod_Kirmod keeps doing its per-frame work from
 * ModLoader's hooks, one frame late.
 */
public class KirFrameHook extends EntityRendererProxy
{
    private static boolean failed;
    private static boolean errorLogged;

    private final Minecraft game;

    private KirFrameHook(Minecraft mc)
    {
        super(mc);
        this.game = mc;
    }

    /** Whether the hook is in place, so the per-frame work runs from it. */
    static boolean isActive(Minecraft mc)
    {
        return mc.entityRenderer instanceof KirFrameHook;
    }

    /** Replaces mc.entityRenderer (once ModLoader's proxy is there). Main thread. */
    static void install(Minecraft mc)
    {
        if (failed || mc == null || mc.entityRenderer == null || mc.entityRenderer instanceof KirFrameHook)
        {
            return;
        }

        // ModLoader puts its proxy in when it starts; until then there is nothing to take over.
        if (mc.entityRenderer.getClass() != EntityRendererProxy.class)
        {
            if (mc.entityRenderer.getClass() != EntityRenderer.class)
            {
                failed = true;
                KirUtil.log("The entity renderer is already replaced by another mod (" + mc.entityRenderer.getClass().getName() + "); menus may flicker for a frame", (Throwable)null);
            }

            return;
        }

        try
        {
            KirFrameHook var1 = new KirFrameHook(mc);
            KirUtil.copyFields(mc.entityRenderer, var1);
            mc.entityRenderer = var1;
        }
        catch (Throwable var2)
        {
            failed = true;
            KirUtil.log("Could not add the frame hook; menus may flicker for a frame", var2);
        }
    }

    public void updateCameraAndRender(float par1)
    {
        try
        {
            mod_Kirmod.beforeFrame(this.game);
        }
        catch (Throwable var3)
        {
            if (!errorLogged)
            {
                errorLogged = true;
                KirUtil.log("Frame hook failed", var3);
            }
        }

        super.updateCameraAndRender(par1);
    }
}
