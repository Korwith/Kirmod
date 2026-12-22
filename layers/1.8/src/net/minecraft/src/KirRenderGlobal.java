package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * mc.renderGlobal swapped for a subclass (1.8 copy), for Block Outline, Beta Lighting, Dynamic Lights and KirRenderHook.
 *
 * 1.8 rebuilt the world renderer: chunks are built on worker threads (so Multi-Core Chunks has nothing to do) and drawn
 * by layer, and tile entities are drawn by TileEntityRendererDispatcher, whose distance check Tile Entity Render
 * Distance changes there (KirTileRendererDispatcher, installed with this). drawSelectionBox() draws Block Outline's
 * highlight instead of the black lines. setupTerrain(), the first call of a frame after EntityRenderer updates its
 * lightmap, puts Beta Lighting's lightmap in (Beta's smooth lighting, baked into chunks on older versions, is not done
 * on 1.8: its corners are 1.8's). For Dynamic Lights, loadRenderers() makes the chunks with KirRenderChunks.Factory,
 * whose chunks are built with Dynamic Lights' light. The KirRenderHook calls go around 1.8's passes: the sky, the solid and cutout layers
 * (pass 0), the entities, the translucent layer (pass 1), the clouds, and chunk updates. With all these settings at
 * their defaults it does exactly what vanilla does.
 *
 * The subclass is made without running RenderGlobal's constructor, which would allocate a second set of GL buffers,
 * and then gets every field of the original. It takes the original's place in mc.renderGlobal, among the world's
 * listeners and among the resource manager's reload listeners. It is only installed once one of those settings is
 * changed from its default.
 */
public class KirRenderGlobal extends RenderGlobal
{
    /** World.worldAccesses: the world's listeners, the renderer among them. */
    private static final Field fieldWorldAccesses = KirUtil.findField(World.class, "worldAccesses");
    private static final Field fieldReloadListeners = KirUtil.findField(SimpleReloadableResourceManager.class, "reloadListeners");
    private static final Field fieldRenderChunkFactory = KirUtil.findField(RenderGlobal.class, "renderChunkFactory");

    /** sun.misc.Unsafe and its allocateInstance(Class), which makes an object without a constructor. */
    private static Object unsafe;
    private static Method methodAllocateInstance;

    private static boolean failed = false;

    static
    {
        try
        {
            Class var0 = Class.forName("sun.misc.Unsafe");
            Field var1 = var0.getDeclaredField("theUnsafe");
            var1.setAccessible(true);
            unsafe = var1.get((Object)null);
            methodAllocateInstance = var0.getMethod("allocateInstance", new Class[] {Class.class});
        }
        catch (Exception var2)
        {
            KirUtil.log("Could not find sun.misc.Unsafe, Tile Entity Render Distance and Block Outline are unavailable", var2);
        }
    }

    /** Never called: install() makes the instance without a constructor. */
    private KirRenderGlobal(Minecraft par1Minecraft)
    {
        super(par1Minecraft);
    }

    public static boolean isAvailable()
    {
        return methodAllocateInstance != null && fieldWorldAccesses != null && fieldReloadListeners != null && !failed;
    }

    /** Swaps mc.renderGlobal for a KirRenderGlobal, and the tile entity dispatcher for Kirmod's. Cheap once done. */
    public static void install(Minecraft mc)
    {
        RenderGlobal var1 = mc.renderGlobal;

        if (var1 == null || var1 instanceof KirRenderGlobal || !isAvailable())
        {
            return;
        }

        if (var1.getClass() != RenderGlobal.class)
        {
            failed = true;
            KirUtil.log("The world renderer is already changed by another mod (" + var1.getClass().getName() + "), Tile Entity Render Distance and Block Outline are unavailable", (Throwable)null);
            return;
        }

        try
        {
            KirRenderGlobal var2 = (KirRenderGlobal)allocateInstance(KirRenderGlobal.class);
            KirUtil.copyFields(var1, var2);

            // The world reports block changes to its listeners, which include the renderer.
            if (mc.theWorld != null)
            {
                List var3 = (List)fieldWorldAccesses.get(mc.theWorld);
                int var4 = var3.indexOf(var1);

                if (var4 >= 0)
                {
                    var3.set(var4, var2);
                }
            }

            // It also makes its sky and buffers again after a resource reload.
            if (mc.getResourceManager() instanceof SimpleReloadableResourceManager)
            {
                List var5 = (List)fieldReloadListeners.get(mc.getResourceManager());
                int var6 = var5.indexOf(var1);

                if (var6 >= 0)
                {
                    var5.set(var6, var2);
                }
            }

            mc.renderGlobal = var2;
            KirTileRendererDispatcher.install();
        }
        catch (Exception var7)
        {
            failed = true;
            KirUtil.log("Could not hook into the world renderer", var7);
        }
    }

    /** Whether loadRenderers can make Kirmod's chunks (KirRenderChunks), for Dynamic Lights. */
    static boolean canSwapWorldRenderers()
    {
        return isAvailable() && fieldRenderChunkFactory != null && KirRenderChunks.isAvailable();
    }

    /** Whether the chunks should be Kirmod's: Dynamic Lights wants them (Beta Lighting needs none on 1.8). */
    static boolean wantsWorldRenderers()
    {
        return mod_Kirmod.DYNAMIC_LIGHTS.wantsWorldRenderers();
    }

    /** Whether Kirmod's chunks are built with Dynamic Lights' light now; otherwise as vanilla builds them. */
    static boolean buildsChunks()
    {
        return mod_Kirmod.DYNAMIC_LIGHTS.isActive();
    }

    /**
     * Makes the chunks again if they aren't Kirmod's and should be, or the other way round (a setting that needs them was
     * switched, or the renderer was only just installed). Returns whether it did. Called by the modules that use them,
     * every frame.
     */
    static boolean syncWorldRenderers(Minecraft mc)
    {
        if (mc.theWorld == null || !(mc.renderGlobal instanceof KirRenderGlobal))
        {
            return false;
        }

        Boolean var1 = ((KirRenderGlobal)mc.renderGlobal).hasKirWorldRenderers();

        if (var1 != null && var1.booleanValue() != wantsWorldRenderers())
        {
            KirUtil.reloadRenderers();
            return true;
        }

        return false;
    }

    /** Whether the chunks are Kirmod's, or null if they can't be (no world, or no hook). */
    Boolean hasKirWorldRenderers()
    {
        return canSwapWorldRenderers() && Minecraft.getMinecraft().theWorld != null ? Boolean.valueOf(this.chunkFactory() instanceof KirRenderChunks.Factory) : null;
    }

    /**
     * Makes the chunks, with Kirmod's factory while Dynamic Lights wants it (and vanilla's otherwise). Vanilla makes a
     * factory of its own only when VBOs were switched; then the chunks are made again with Kirmod's.
     */
    public void loadRenderers()
    {
        boolean var1 = wantsWorldRenderers() && canSwapWorldRenderers();

        if (fieldRenderChunkFactory == null)
        {
            super.loadRenderers();
            return;
        }

        boolean var2 = OpenGlHelper.useVbo();
        Object var3 = this.chunkFactory();

        if (var1 != var3 instanceof KirRenderChunks.Factory || var3 instanceof KirRenderChunks.Factory && ((KirRenderChunks.Factory)var3).vbo != var2)
        {
            this.setChunkFactory(var1 ? new KirRenderChunks.Factory(var2) : (Object)(var2 ? new VboChunkFactory() : new ListChunkFactory()));
        }

        super.loadRenderers();

        if (var1 && !(this.chunkFactory() instanceof KirRenderChunks.Factory))
        {
            this.setChunkFactory(new KirRenderChunks.Factory(OpenGlHelper.useVbo()));
            super.loadRenderers();
        }
    }

    /** Queues every chunk for a rebuild. */
    void markAllRenderersForUpdate()
    {
        this.loadRenderers();
    }

    private Object chunkFactory()
    {
        try
        {
            return fieldRenderChunkFactory.get(this);
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    private void setChunkFactory(Object factory)
    {
        try
        {
            fieldRenderChunkFactory.set(this, factory);
        }
        catch (IllegalAccessException var3)
        {
            KirUtil.log("Could not change the chunk factory", var3);
        }
    }

    /** Makes an instance of cls without running a constructor; for swapping objects via copyFields. */
    static Object allocateInstance(Class cls) throws Exception
    {
        return methodAllocateInstance.invoke(unsafe, new Object[] {cls});
    }

    public void updateChunks(long par1)
    {
        KirRenderHook var3 = KirRenderHook.hook;

        if (var3 != null && var3.skip(KirRenderHook.SKIP_CHUNK_UPDATES))
        {
            return;
        }

        super.updateChunks(par1);
    }

    public void setupTerrain(Entity par1Entity, double par2, ICamera par4ICamera, int par5, boolean par6)
    {
        if (mod_Kirmod.BETA_LIGHTING.isActive())
        {
            mod_Kirmod.BETA_LIGHTING.uploadLightmap(ModLoader.getMinecraftInstance());
        }

        super.setupTerrain(par1Entity, par2, par4ICamera, par5, par6);
    }

    /** The solid and both cutout layers are pass 0 of KirRenderHook, the translucent layer pass 1. */
    public int renderBlockLayer(EnumWorldBlockLayer par1, double par2, int par4, Entity par5Entity)
    {
        KirRenderHook var6 = KirRenderHook.hook;

        if (var6 == null)
        {
            return super.renderBlockLayer(par1, par2, par4, par5Entity);
        }

        boolean var7 = par1 == EnumWorldBlockLayer.TRANSLUCENT;

        if (var7 && var6.skip(KirRenderHook.SKIP_TRANSLUCENT))
        {
            return 0;
        }

        if (var7 || par1 == EnumWorldBlockLayer.SOLID)
        {
            var6.beforeTerrain(var7 ? 1 : 0);
        }

        try
        {
            return super.renderBlockLayer(par1, par2, par4, par5Entity);
        }
        finally
        {
            if (var7 || par1 == EnumWorldBlockLayer.CUTOUT)
            {
                var6.afterTerrain(var7 ? 1 : 0);
            }
        }
    }

    public void renderSky(float par1, int par2)
    {
        KirRenderHook var3 = KirRenderHook.hook;

        if (var3 == null)
        {
            super.renderSky(par1, par2);
            return;
        }

        if (var3.skip(KirRenderHook.SKIP_SKY))
        {
            return;
        }

        var3.beforeSky(par1);

        try
        {
            super.renderSky(par1, par2);
        }
        finally
        {
            var3.afterSky(par1);
        }
    }

    public void renderClouds(float par1, int par2)
    {
        KirRenderHook var3 = KirRenderHook.hook;

        if (var3 == null)
        {
            super.renderClouds(par1, par2);
            return;
        }

        if (var3.skip(KirRenderHook.SKIP_CLOUDS))
        {
            return;
        }

        var3.beforeClouds(par1);

        try
        {
            super.renderClouds(par1, par2);
        }
        finally
        {
            var3.afterClouds(par1);
        }
    }

    public void renderEntities(Entity par1Entity, ICamera par2ICamera, float par3)
    {
        KirRenderHook var4 = KirRenderHook.hook;

        if (var4 == null)
        {
            super.renderEntities(par1Entity, par2ICamera, par3);
            KirMobNametagRenderer.render(Minecraft.getMinecraft(), par3);
            KirChunkBorderRenderer.render(Minecraft.getMinecraft(), par3);
            return;
        }

        if (var4.skip(KirRenderHook.SKIP_ENTITIES))
        {
            return;
        }

        var4.beforeEntities(par3);

        try
        {
            super.renderEntities(par1Entity, par2ICamera, par3);
        }
        finally
        {
            var4.afterEntities(par3);
        }

        KirMobNametagRenderer.render(Minecraft.getMinecraft(), par3);
        // F3 + G (KirF3Keybinds).
        KirChunkBorderRenderer.render(Minecraft.getMinecraft(), par3);
    }

    public void drawSelectionBox(EntityPlayer par1EntityPlayer, MovingObjectPosition par2MovingObjectPosition, int par3, float par4)
    {
        if (par3 == 0 && KirCompat.isBlockHit(par2MovingObjectPosition) && mod_Kirmod.BLOCK_OUTLINE.isHighlight())
        {
            mod_Kirmod.BLOCK_OUTLINE.drawHighlight(par1EntityPlayer, par2MovingObjectPosition, par4);
        }
        else
        {
            super.drawSelectionBox(par1EntityPlayer, par2MovingObjectPosition, par3, par4);
        }
    }
}
