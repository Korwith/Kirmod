package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * The hook that runs mod_Kirmod.beforeFrame every frame right before it is drawn, at the main menu too (see
 * src/'s KirFrameHook). With Kirmod's own ModLoader (layers/kirloader) the game's profiler is already ModLoader's
 * hook, which sees that point, so this is one of its frame listeners instead of a profiler of its own.
 */
public class KirFrameHook
{
    private static boolean installed;
    private static boolean errorLogged;

    /** Whether the hook is in place, so the per-frame work runs from it. */
    static boolean isActive(Minecraft mc)
    {
        return installed && ModLoader.isHooked();
    }

    /** Adds the listener (once). Main thread. */
    static void install(final Minecraft mc)
    {
        if (installed || mc == null)
        {
            return;
        }

        installed = true;
        ModLoader.addFrameListener(new Runnable()
        {
            public void run()
            {
                try
                {
                    mod_Kirmod.beforeFrame(mc);
                }
                catch (Throwable var2)
                {
                    if (!KirFrameHook.errorLogged)
                    {
                        KirFrameHook.errorLogged = true;
                        KirUtil.log("Frame hook failed", var2);
                    }
                }
            }
        });
    }
}
