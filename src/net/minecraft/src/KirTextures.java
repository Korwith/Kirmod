//#if MC >= 1.5
package net.minecraft.src;

import net.minecraft.client.Minecraft;
//#if MC >= 1.6
import java.lang.reflect.Method;
//#endif

/**
 * Block textures from Minecraft 1.5 (layers/atlas-textures has the KirTextures before 1.5): the texture maps stitch
 * every block's icons from single images (textures/blocks/NAME.png): in 1.5 whenever the pack changes, from 1.6 from
 * the resource packs at startup and whenever the packs are reloaded. Kirmod's Legacy blocks register icons of their
 * own (kirmod_*, exported by ci/layout.py from versions/<version>/textures.txt, to assets/minecraft/textures/blocks/
 * from 1.6), and KirIconOverride draws the Textures group's images into vanilla's icons.
 */
public class KirTextures
{
    /** Nanoseconds between menu ticks: 20 a second. */
    private static final long TICK_NANOS = 50000000L;

    private static long nextTick;

    /** TextureMap.registerIcons: has every block and item register its icons. 1.6's and 1.7's maps run it only when they are made. */
//#if MC >= 1.6 && MC < 1.8
    private static final Method REGISTER_ICONS = KirUtil.findMethod(TextureMap.class, "registerIcons");

//#endif
    /**
     * From mod_Kirmod.load, once the modules are installed: KirIconOverride's icons, if a Textures group module or Rubies
     * may draw into them. In 1.5 that is before the texture maps are first stitched, and they are handed to ModLoader.
     * From 1.6 Kirmod's ModLoader loads the mods at the first frame, after the game made the block atlas, and a 1.6 atlas
     * has its blocks register their icons only when it is made, so it is made over here: the blocks Kirmod swapped in
     * (Legacy chests, storage blocks, sticky pistons) register their own icons (kirmod_*), and it is stitched. From 1.8
     * blocks are drawn from models, found by block state when the game loads its resources: the block models are found
     * again, so a block swapped in since (Efficient Furnaces) has the original's models.
     */
    static void install()
    {
        if (KirModuleTexture.anyEnabled())
        {
            KirIconOverride.install();
        }
//#if MC < 1.6
    }
//#endif

//#if MC < 1.6
    /** ModLoader 1.5.2 no longer calls registerAnimation; KirIconOverride hooks into the stitching instead. */
    static void registerAnimations(Minecraft mc)
    {
//#else
        Minecraft var0 = Minecraft.getMinecraft();

        try
        {
//#endif
//#if MC >= 1.6 && MC < 1.8
            Object var1 = var0.getTextureManager().getTexture(TextureMap.locationBlocksTexture);

            if (var1 instanceof TextureMap && REGISTER_ICONS != null)
            {
                REGISTER_ICONS.invoke(var1, new Object[0]);
                ((TextureMap)var1).loadTexture(var0.getResourceManager());
            }
//#elif MC >= 1.8
            if (var0.getBlockRendererDispatcher() != null)
            {
                var0.getBlockRendererDispatcher().getBlockModelShapes().reloadModels();
            }
//#endif
//#if MC >= 1.6
        }
        catch (Exception var2)
        {
//#endif
//#if MC >= 1.6 && MC < 1.8
            KirUtil.log("Could not stitch the block textures again; Kirmod's own block textures (Legacy chests, storage blocks, sticky pistons) are unavailable", var2);
//#elif MC >= 1.8
            KirUtil.log("Could not find the block models again; blocks Kirmod swapped in may be drawn without a model", var2);
//#endif
//#if MC >= 1.6
        }
//#endif
    }

    /**
     * In 1.5, called every frame from mod_Kirmod's hooks, which ModLoader 1.5.2 runs at the main menu too: runs
     * mod_Kirmod.menuTick 20 times a second (before 1.5 the texture pack hook's animation did). From 1.6 Kirmod's ModLoader
     * calls mod_Kirmod.registerAnimation, and so this, at startup and after every resource reload, once the atlases are
     * stitched again: Kirmod's images are drawn into them again.
     */
//#if MC >= 1.6
    static void registerAnimations(Minecraft mc)
    {
        KirIconOverride.stitched(mc);
    }

    /**
     * Called every frame from mod_Kirmod's hooks, which run at the main menu too: mod_Kirmod.menuTick 20 times a second,
     * and from 1.8 KirBlockModels, which loads Kirmod's block models again when they changed.
     */
//#endif
    static void tick(Minecraft mc)
    {
        long var1 = System.nanoTime();

        if (var1 - nextTick >= 0L)
        {
            nextTick = var1 + TICK_NANOS;
            mod_Kirmod.menuTick(mc);
            KirIconOverride.update(mc);
//#if MC >= 1.8
            KirBlockModels.update(mc);
//#endif
        }
    }

//#if MC < 1.6
    /** Stitches the texture maps again, e.g. after a Textures group module changed. */
//#else
    /** Reloads the resource packs, which stitches the texture maps again (the game's F3 + T). */
//#endif
    static void reload(Minecraft mc)
    {
//#if MC < 1.6
        if (mc != null && mc.renderEngine != null)
//#else
        if (mc != null && mc.getResourceManager() != null)
//#endif
        {
//#if MC < 1.6
            mc.renderEngine.refreshTextures();
            KirDarkMenus.reapply(mc);
//#else
            mc.refreshResources();
//#endif
        }
    }
}
//#endif
