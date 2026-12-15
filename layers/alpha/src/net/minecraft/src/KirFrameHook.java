package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * A hook that runs every frame, at the main menu too, for Alpha (layers/alpha). Alpha has no profiler and Risugami's
 * ModLoader for Alpha no EntityRendererProxy, so this replaces mc.entityRenderer with a subclass of the game's own: its
 * updateCameraAndRender draws each frame, after the game ticks (which is where keys open screens). Before the frame it
 * loads the mods the first time (KirModLoader) and runs mod_Kirmod.beforeFrame; after it, the mods' tick hooks.
 *
 * If the renderer can't be replaced (another mod replaced it already), KirBaseMod.OSDHook runs the hooks while in a
 * world instead.
 */
public class KirFrameHook extends EntityRenderer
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
        return mc != null && mc.entityRenderer instanceof KirFrameHook;
    }

    /** Replaces mc.entityRenderer. Game thread. */
    static void install(Minecraft mc)
    {
        if (failed || mc == null || mc.entityRenderer == null || mc.entityRenderer instanceof KirFrameHook)
        {
            return;
        }

        if (mc.entityRenderer.getClass() != EntityRenderer.class)
        {
            failed = true;
            KirUtil.log("The entity renderer is already replaced by another mod (" + mc.entityRenderer.getClass().getName() + "); Kirmod runs only in a world", (Throwable)null);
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
            KirUtil.log("Could not add the frame hook; Kirmod runs only in a world", var2);
        }
    }

    public void updateCameraAndRender(float par1)
    {
        try
        {
            KirModLoader.beforeFrame(this.game);
            mod_Kirmod.beforeFrame(this.game);
        }
        catch (Throwable var3)
        {
            logOnce(var3);
        }

        super.updateCameraAndRender(par1);

        try
        {
            KirModLoader.afterFrame(this.game, par1);
        }
        catch (Throwable var2)
        {
            logOnce(var2);
        }
    }

    private static void logOnce(Throwable error)
    {
        if (!errorLogged)
        {
            errorLogged = true;
            KirUtil.log("Frame hook failed", error);
        }
    }
}
