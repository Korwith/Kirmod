package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Block textures before Minecraft 1.5 (1.3.2 and 1.4.7, layers/atlas-textures): Kirmod's tiles live in
 * terrain.png, at sprite indices ModLoader hands out, and TextureFX animations (ModLoader.addAnimation) draw
 * them there. Minecraft 1.5's icon system has its own KirTextures.
 */
public class KirTextures
{
    /** From mod_Kirmod.load, once the modules are installed; before 1.5 the tiles are added in registerAnimations. */
    static void install()
    {
    }

    /**
     * Adds the texture pack hook, an animation that ticks KirTexturePacks even at the main menu, and the ones
     * that draw the Legacy chest, storage block and sticky piston tiles and the Textures group. ModLoader calls
     * mod_Kirmod.registerAnimation, and so this, again whenever the texture pack changes.
     */
    static void registerAnimations(Minecraft mc)
    {
        ModLoader.addAnimation(KirAnimations.getTickFX(mc));

        if (mod_Kirmod.CHEST_MODELS.isEnabled() && KirModuleChests.chestTop >= 0)
        {
            ModLoader.addAnimation(KirModuleChests.getTilesFX(mc));
        }

        if (mod_Kirmod.STORAGE_BLOCKS.isEnabled() && KirModuleStorageBlocks.hasTiles())
        {
            ModLoader.addAnimation(KirModuleStorageBlocks.getTilesFX(mc));
        }

        if (mod_Kirmod.RUBIES.isEnabled() && KirModuleRubies.hasTiles())
        {
            ModLoader.addAnimation(KirModuleRubies.getTilesFX(mc));
        }

//#if MC >= b1.0
        if (mod_Kirmod.STICKY_PISTONS.isEnabled() && KirModuleStickyPistons.hasTiles())
        {
            ModLoader.addAnimation(KirModuleStickyPistons.getTilesFX(mc));
        }
//#endif

        // The Textures group and Ruby Ore, drawn over vanilla's own tiles (1.37).
        if (KirModuleTexture.anyEnabled())
        {
            ModLoader.addAnimation(KirTerrainOverlay.get(mc));
        }
    }

    /** Called from mod_Kirmod's hooks; before 1.5 the texture pack hook's animation ticks mod_Kirmod.menuTick instead. */
    static void tick(Minecraft mc)
    {
    }
}
