package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Block textures from Minecraft 1.5 (1.5.2's copy): the texture maps stitch every block's icons from single
 * images (textures/blocks/NAME.png) whenever the pack changes. Kirmod's Legacy blocks register icons of their
 * own (kirmod_*, exported by ci/layout.py from versions/1.5.2/textures.txt), and KirIconOverride draws the
 * Textures group's images into vanilla's icons. Before 1.5, layers/atlas-textures has its own KirTextures.
 */
public class KirTextures
{
    /** Nanoseconds between menu ticks: 20 a second. */
    private static final long TICK_NANOS = 50000000L;

    private static long nextTick;

    /**
     * From mod_Kirmod.load, once the modules are installed and before the texture maps are first stitched:
     * hands KirIconOverride's icons to ModLoader if a Textures group module or Rubies may draw into them.
     */
    static void install()
    {
        if (KirModuleTexture.anyEnabled())
        {
            KirIconOverride.install();
        }
    }

    /** ModLoader 1.5.2 no longer calls registerAnimation; KirIconOverride hooks into the stitching instead. */
    static void registerAnimations(Minecraft mc)
    {
    }

    /**
     * Called every frame from mod_Kirmod's hooks, which ModLoader 1.5.2 runs at the main menu too: runs
     * mod_Kirmod.menuTick 20 times a second (before 1.5 the texture pack hook's animation did).
     */
    static void tick(Minecraft mc)
    {
        long var1 = System.nanoTime();

        if (var1 - nextTick >= 0L)
        {
            nextTick = var1 + TICK_NANOS;
            mod_Kirmod.menuTick(mc);
            KirIconOverride.update(mc);
        }
    }

    /** Stitches the texture maps again, e.g. after a Textures group module changed. */
    static void reload(Minecraft mc)
    {
        if (mc != null && mc.renderEngine != null)
        {
            mc.renderEngine.refreshTextures();
            KirDarkMenus.reapply(mc);
        }
    }
}
