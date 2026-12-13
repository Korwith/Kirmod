package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Dynamic Lights (Kirmod 1.40): torches and other light-giving items held by players and mobs or lying on the ground,
 * burning entities, blazes, magma cubes and lit TNT light up the blocks around them as they move. From 1.0 they light
 * up entities and tile entities near them too.
 *
 * "Fast" moves the light every half second, "Fancy" every tick (OptiFine's two settings from 1.8). The light is added
 * while chunks are built (KirDynamicLights, KirLitChunkCache), so the chunks around a moving light are rebuilt as it
 * moves: Multi-Core Chunks builds them off the render thread. On the render thread chunks are built by KirWorldRenderer,
 * so while this is on the chunk renderers are swapped as for Beta Lighting (KirRenderGlobal.syncWorldRenderers);
 * OptiFine's own chunk renderer can't be swapped, so with it the light needs Multi-Core Chunks.
 *
 * OptiFine has a Dynamic Lights setting of its own in later versions: when the OptiFine in the game has it, this one
 * is unavailable, so the two never light the world twice.
 */
public class KirModuleDynamicLights extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "Fast", "Fancy"};

    private static Boolean optifineLights;
    private static Boolean optifineRenderer;

    private boolean active;

    public KirModuleDynamicLights()
    {
        super("dynamicLights", "Dynamic Lights", "Dynamic Lights", 0, "dynamiclights", "dynlights");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        if (hasOptifineDynamicLights())
        {
            return new String[] {
                "Held and dropped torches and other light sources light up what is around them as they move.",
                "§eThe OptiFine in this game has its own Dynamic Lights (in its Quality settings), so this one is off."
            };
        }

        return new String[] {
            "Held and dropped torches and other light sources light up what is around them as they move.",
            describeValue("Off", "vanilla, only placed blocks give light."),
            describeValue("Fast", "the light follows its source every half second."),
            describeValue("Fancy", "the light follows its source every tick."),
            KirCompat.HAS_LIGHTMAP
                ? note("Lights torches, glowstone, lava buckets and other light-giving items, burning mobs, blazes, magma cubes and lit TNT; nearby mobs and chests are lit too. The chunks near a moving light are rebuilt, so Multi-Core Chunks helps. With OptiFine, needs Multi-Core Chunks.")
                : note("Lights torches, glowstone, lava buckets and other light-giving items, burning mobs and lit TNT. Only blocks are lit (Beta 1.7.3 draws mobs in their own light). The chunks near a moving light are rebuilt.")
        };
    }

    public boolean isAvailable()
    {
        return KirRenderGlobal.isAvailable() && !hasOptifineDynamicLights() && super.isAvailable();
    }

    /** Whether the OptiFine in the game has its own Dynamic Lights option. */
    static boolean hasOptifineDynamicLights()
    {
        if (optifineLights == null)
        {
            optifineLights = Boolean.valueOf(KirOptifine.hasOption("DYNAMIC_LIGHTS"));
        }

        return optifineLights.booleanValue();
    }

    /** Whether WorldRenderer is OptiFine's (it builds chunks its own way, so KirWorldRenderer can't stand in for it). */
    static boolean hasOptifineRenderer()
    {
        if (optifineRenderer == null)
        {
            try
            {
                WorldRenderer.class.getDeclaredField("globalChunkOffsetX");
                optifineRenderer = Boolean.TRUE;
            }
            catch (Throwable var1)
            {
                optifineRenderer = Boolean.FALSE;
            }
        }

        return optifineRenderer.booleanValue();
    }

    private boolean isOn()
    {
        return this.enabled && this.getValue() > 0 && this.isAvailable();
    }

    /** Whether chunks built on the render thread should be KirWorldRenderers (see KirRenderGlobal.loadRenderers). */
    boolean wantsWorldRenderers()
    {
        return this.isOn() && !hasOptifineRenderer() && KirRenderGlobal.canSwapWorldRenderers();
    }

    /** Whether chunks are built with the dynamic light now. */
    boolean isActive()
    {
        return this.active;
    }

    /** Whether entities are lit now: from 1.0 (the lightmap), while there is any light. */
    boolean lightsEntities()
    {
        return KirCompat.HAS_LIGHTMAP && this.active;
    }

    public void update(Minecraft mc)
    {
        boolean var2 = this.isOn();

        if (var2)
        {
            KirRenderGlobal.install(mc);
        }

        KirRenderGlobal.syncWorldRenderers(mc);
        boolean var3 = false;

        if (var2 && mc.theWorld != null && mc.renderGlobal instanceof KirRenderGlobal)
        {
            Boolean var4 = ((KirRenderGlobal)mc.renderGlobal).hasKirWorldRenderers();
            var3 = mod_Kirmod.MULTICORE_CHUNKS.isActive() || !hasOptifineRenderer() && var4 != null && var4.booleanValue();
        }

        this.active = var3;
        KirDynamicLights.update(mc, var3, this.getValue() == 1 ? 500L : 50L);
        KirModuleRenderCrashGuard.syncWrappers();
    }
}
