package net.minecraft.src;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * Block textures from Minecraft 1.6 (1.7.10's copy, as 1.6.4's): the texture maps stitch every block's icons from the resource
 * packs' single images (textures/blocks/NAME.png) at startup and whenever the packs are reloaded. Kirmod's Legacy
 * blocks register icons of their own (kirmod_*, exported to assets/minecraft/textures/blocks/ by ci/layout.py from
 * versions/1.7.10/textures.txt), and KirIconOverride draws the Textures group's images into vanilla's icons.
 */
public class KirTextures
{
    /** Nanoseconds between menu ticks: 20 a second. */
    private static final long TICK_NANOS = 50000000L;

    private static long nextTick;

    /** TextureMap.registerIcons: has every block and item register its icons. 1.6's and 1.7's maps run it only when they are made. */
    private static final Method REGISTER_ICONS = KirUtil.findMethod(TextureMap.class, "registerIcons");

    /**
     * From mod_Kirmod.load, once the modules are installed: KirIconOverride's icons, if a Textures group module or Rubies
     * may draw into them. Kirmod's ModLoader loads the mods at the first frame, after the game made the block atlas, and a
     * 1.6 atlas has its blocks register their icons only when it is made, so it is made over here: the blocks Kirmod
     * swapped in (Legacy chests, storage blocks, sticky pistons) register their own icons (kirmod_*), and it is stitched.
     */
    static void install()
    {
        if (KirModuleTexture.anyEnabled())
        {
            KirIconOverride.install();
        }

        Minecraft var0 = Minecraft.getMinecraft();

        try
        {
            Object var1 = var0.getTextureManager().getTexture(TextureMap.locationBlocksTexture);

            if (var1 instanceof TextureMap && REGISTER_ICONS != null)
            {
                REGISTER_ICONS.invoke(var1, new Object[0]);
                ((TextureMap)var1).loadTexture(var0.getResourceManager());
            }
        }
        catch (Exception var2)
        {
            KirUtil.log("Could not stitch the block textures again; Kirmod's own block textures (Legacy chests, storage blocks, sticky pistons) are unavailable", var2);
        }
    }

    /**
     * Kirmod's ModLoader calls mod_Kirmod.registerAnimation, and so this, at startup and after every resource reload,
     * once the atlases are stitched again: Kirmod's images are drawn into them again.
     */
    static void registerAnimations(Minecraft mc)
    {
        KirIconOverride.stitched(mc);
    }

    /** Called every frame from mod_Kirmod's hooks, which run at the main menu too: mod_Kirmod.menuTick 20 times a second. */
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

    /** Reloads the resource packs, which stitches the texture maps again (the game's F3 + T). */
    static void reload(Minecraft mc)
    {
        if (mc != null && mc.getResourceManager() != null)
        {
            mc.refreshResources();
        }
    }
}
