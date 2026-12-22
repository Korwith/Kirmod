package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * mc.renderGlobal swapped for a subclass, for Tile Entity Render Distance, Block Outline, Beta Lighting and Dynamic
 * Lights.
 *
 * renderEntities() renders the tile entities itself, with Kirmod's distance instead of vanilla's 64
 * blocks (TileEntityRenderer.renderTileEntity has the 64 built in, and its constructor is private, so it
 * can't be subclassed), and with Dynamic Lights' light on them. drawSelectionBox() draws Block Outline's
 * highlight instead of the black lines. For Beta Lighting and Dynamic Lights, loadRenderers() swaps the chunk
 * renderers for KirWorldRenderers; clipRenderersByFrustum() (the first call of a frame after EntityRenderer
 * updates its lightmap) puts Beta's lightmap in. updateRenderers() hands chunk rebuilds to KirChunkBuilder for
 * Multi-Core Chunks. With all these settings at their defaults it does exactly what vanilla does.
 *
 * The subclass is made without running RenderGlobal's constructor, which would allocate a second set of
 * GL display lists, and then gets every field of the original (as KirInteraction does with the player
 * controller). It is only installed once one of those settings is changed from its default.
 */
public class KirRenderGlobal extends KirRenderGlobalBase
{
    private static final Field fieldStartupCounter = KirUtil.findField(RenderGlobal.class, "renderEntitiesStartupCounter");
    private static final Field fieldWorldRenderers = KirUtil.findField(RenderGlobal.class, "worldRenderers");
    private static final Field fieldSortedWorldRenderers = KirUtil.findField(RenderGlobal.class, "sortedWorldRenderers");
    private static final Field fieldWorldRenderersToUpdate = KirUtil.findField(RenderGlobal.class, "worldRenderersToUpdate");
    /** World.worldAccesses: the world's listeners, the renderer among them (protected from 1.7). */
//#if MC < a1.2
    private static final Field fieldWorldAccesses = KirUtil.findField(World.class, "field_1032_s");
//#else
    private static final Field fieldWorldAccesses = KirUtil.findField(World.class, "worldAccesses");
//#endif

    /** sun.misc.Unsafe and its allocateInstance(Class), which makes an object without a constructor. */
    private static Object unsafe;
    private static Method methodAllocateInstance;

    private static boolean failed = false;

    /** Set if swapping the chunk renderers failed once, so it isn't retried every frame. */
    private static boolean swapFailed = false;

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
        return methodAllocateInstance != null && fieldStartupCounter != null && !failed;
    }

    /** Swaps mc.renderGlobal for a KirRenderGlobal. Cheap once done. */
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

            mc.renderGlobal = var2;
        }
        catch (Exception var5)
        {
            failed = true;
            KirUtil.log("Could not hook into the world renderer", var5);
        }
    }

    /** Whether loadRenderers can swap in KirWorldRenderers (for Beta Lighting and Dynamic Lights). */
    static boolean canSwapWorldRenderers()
    {
        return isAvailable() && !swapFailed && fieldWorldRenderers != null && fieldSortedWorldRenderers != null && fieldWorldRenderersToUpdate != null;
    }

    /** Whether the chunk renderers should be KirWorldRenderers: Beta Lighting or Dynamic Lights wants them. */
    static boolean wantsWorldRenderers()
    {
        return mod_Kirmod.BETA_LIGHTING.wantsWorldRenderers() || mod_Kirmod.DYNAMIC_LIGHTS.wantsWorldRenderers();
    }

    /**
     * Whether a KirWorldRenderer builds its chunk itself now (Beta's smooth lighting or Dynamic Lights); otherwise it
     * calls vanilla's updateRenderer.
     */
    static boolean buildsChunks()
    {
        return mod_Kirmod.BETA_LIGHTING.isSmoothActive() || mod_Kirmod.DYNAMIC_LIGHTS.isActive();
    }

    /**
     * Reloads the chunk renderers if they aren't KirWorldRenderers and should be, or the other way round (a setting
     * that needs them was switched, or the renderer was only just installed). Returns whether it reloaded them.
     * Called by the modules that use them, every frame.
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

    /** Makes an instance of cls without running a constructor; for swapping objects via copyFields. */
    static Object allocateInstance(Class cls) throws Exception
    {
        return methodAllocateInstance.invoke(unsafe, new Object[] {cls});
    }

    public void loadRenderers()
    {
        KirChunkBuilder.invalidate();
        super.loadRenderers();

        if (wantsWorldRenderers() && canSwapWorldRenderers())
        {
            this.swapWorldRenderers();
        }
    }

    /** Replaces every chunk renderer with a KirWorldRenderer, in all three lists that hold them. */
    private void swapWorldRenderers()
    {
        try
        {
            WorldRenderer[] var1 = (WorldRenderer[])fieldWorldRenderers.get(this);
            WorldRenderer[] var2 = (WorldRenderer[])fieldSortedWorldRenderers.get(this);
            List var3 = (List)fieldWorldRenderersToUpdate.get(this);

            if (var1 == null)
            {
                return;
            }

            IdentityHashMap var4 = new IdentityHashMap();

            for (int var5 = 0; var5 < var1.length; ++var5)
            {
                WorldRenderer var6 = KirWorldRenderer.wrap(var1[var5]);
                var4.put(var1[var5], var6);
                var1[var5] = var6;
            }

            for (int var5 = 0; var2 != null && var5 < var2.length; ++var5)
            {
                if (var4.containsKey(var2[var5]))
                {
                    var2[var5] = (WorldRenderer)var4.get(var2[var5]);
                }
            }

            for (int var5 = 0; var5 < var3.size(); ++var5)
            {
                if (var4.containsKey(var3.get(var5)))
                {
                    var3.set(var5, var4.get(var3.get(var5)));
                }
            }
        }
        catch (Exception var7)
        {
            swapFailed = true;
            KirUtil.log("Could not swap the chunk renderers, Beta Lighting's smooth lighting and Dynamic Lights are unavailable", var7);
        }
    }

    /**
     * Whether the chunk renderers are KirWorldRenderers, or null if there are none yet (no world).
     */
    Boolean hasKirWorldRenderers()
    {
        if (!canSwapWorldRenderers())
        {
            return null;
        }

        try
        {
            WorldRenderer[] var1 = (WorldRenderer[])fieldWorldRenderers.get(this);
            return var1 != null && var1.length > 0 ? Boolean.valueOf(var1[0] instanceof KirWorldRenderer) : null;
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    /** Queues every chunk for a rebuild, as Beta's RenderGlobal.updateAllRenderers did. */
    void markAllRenderersForUpdate()
    {
        if (!canSwapWorldRenderers())
        {
            return;
        }

        try
        {
            WorldRenderer[] var1 = (WorldRenderer[])fieldWorldRenderers.get(this);
            List var2 = (List)fieldWorldRenderersToUpdate.get(this);

            for (int var3 = 0; var1 != null && var3 < var1.length; ++var3)
            {
                if (var1[var3] != null && !var1[var3].needsUpdate)
                {
                    var2.add(var1[var3]);
                    var1[var3].markDirty();
                }
            }
        }
        catch (IllegalAccessException var4)
        {
            ;
        }
    }

    /**
     * Multi-Core Chunks schedules the chunk rebuilds itself while it is on. Chunks built here on the render
     * thread pass their quads to KirRenderHook.onChunkQuad (via KirTessellator).
     */
    protected boolean kirUpdateRenderers(Entity viewer, boolean all)
    {
        KirRenderHook var3 = KirRenderHook.hook;
        IBlockAccess var4 = KirTessellator.renderThreadBlocks;

        if (var3 != null && var3.skip(KirRenderHook.SKIP_CHUNK_UPDATES))
        {
            return true;
        }

        if (var3 != null && var3.wantsChunkQuads())
        {
            KirTessellator.renderThreadBlocks = ModLoader.getMinecraftInstance().theWorld;
        }

        try
        {
            if (mod_Kirmod.MULTICORE_CHUNKS.isActive())
            {
                return KirChunkBuilder.update(this, viewer);
            }

            return this.vanillaUpdateRenderers(viewer, all);
        }
        finally
        {
            KirTessellator.renderThreadBlocks = var4;
        }
    }

    /** How deep inside sortAndRender the render thread is (it calls renderAllRenderLists itself). */
    private int sortDepth;

    protected int kirSortAndRender(Entity viewer, int par2, double par3)
    {
        KirRenderHook var5 = KirRenderHook.hook;

        if (var5 == null)
        {
            return this.vanillaSortAndRender(viewer, par2, par3);
        }

        if (par2 == 1 && var5.skip(KirRenderHook.SKIP_TRANSLUCENT))
        {
            return 0;
        }

        var5.beforeTerrain(par2);
        ++this.sortDepth;

        try
        {
            return this.vanillaSortAndRender(viewer, par2, par3);
        }
        finally
        {
            --this.sortDepth;
            var5.afterTerrain(par2);
        }
    }

    /** Fancy graphics draw the water a second time with this, straight from EntityRenderer. */
    public void renderAllRenderLists(int par1, double par2)
    {
        KirRenderHook var4 = KirRenderHook.hook;

        if (var4 == null || this.sortDepth > 0)
        {
            super.renderAllRenderLists(par1, par2);
            return;
        }

        if (par1 == 1 && var4.skip(KirRenderHook.SKIP_TRANSLUCENT))
        {
            return;
        }

        var4.beforeTerrain(par1);

        try
        {
            super.renderAllRenderLists(par1, par2);
        }
        finally
        {
            var4.afterTerrain(par1);
        }
    }

    public void renderSky(float par1)
    {
        KirRenderHook var2 = KirRenderHook.hook;

        if (var2 == null)
        {
            super.renderSky(par1);
            return;
        }

        if (var2.skip(KirRenderHook.SKIP_SKY))
        {
            return;
        }

        var2.beforeSky(par1);

        try
        {
            super.renderSky(par1);
        }
        finally
        {
            var2.afterSky(par1);
        }
    }

    public void renderClouds(float par1)
    {
        KirRenderHook var2 = KirRenderHook.hook;

        if (var2 == null)
        {
            super.renderClouds(par1);
            return;
        }

        if (var2.skip(KirRenderHook.SKIP_CLOUDS))
        {
            return;
        }

        var2.beforeClouds(par1);

        try
        {
            super.renderClouds(par1);
        }
        finally
        {
            var2.afterClouds(par1);
        }
    }

    public void clipRenderersByFrustum(ICamera par1ICamera, float par2)
    {
        if (mod_Kirmod.BETA_LIGHTING.isActive())
        {
            mod_Kirmod.BETA_LIGHTING.uploadLightmap(ModLoader.getMinecraftInstance());
        }

        super.clipRenderersByFrustum(par1ICamera, par2);
    }

    protected void kirRenderEntities(Object viewer, ICamera par2ICamera, float par3)
    {
        KirRenderHook var5 = KirRenderHook.hook;

        if (var5 == null)
        {
            this.renderEntitiesDistance(viewer, par2ICamera, par3);
            afterEntities(par3);
            return;
        }

        if (var5.skip(KirRenderHook.SKIP_ENTITIES))
        {
            return;
        }

        var5.beforeEntities(par3);

        try
        {
            this.renderEntitiesDistance(viewer, par2ICamera, par3);
        }
        finally
        {
            var5.afterEntities(par3);
        }

        afterEntities(par3);
    }

    /** Mob Nametags and Mob Health, then F3 + B and F3 + G (KirF3Keybinds): hitboxes before 1.4, chunk borders. */
    private static void afterEntities(float partialTicks)
    {
        Minecraft var1 = ModLoader.getMinecraftInstance();
        KirMobNametagRenderer.render(var1, partialTicks);
        KirEntityHitboxRenderer.render(var1, partialTicks);
        KirChunkBorderRenderer.render(var1, partialTicks);
    }

    private void renderEntitiesDistance(Object viewer, ICamera par2ICamera, float par3)
    {
        int var4 = mod_Kirmod.TILE_ENTITY_DISTANCE.getDistance();

        if (var4 <= 0 && mod_Kirmod.DYNAMIC_LIGHTS.lightsEntities())
        {
            // Tile entities are drawn here for Dynamic Lights, at vanilla's distance.
            var4 = 64;
        }

        if (var4 <= 0)
        {
            this.vanillaRenderEntities(viewer, par2ICamera, par3);
            return;
        }

        // Vanilla renders nothing for a couple of frames after loading renderers.
        boolean var5 = this.getStartupCounter() > 0;
//#if MC < b1.0
        List var6 = this.field_1458_a;
        this.field_1458_a = Collections.EMPTY_LIST;
//#else
        List var6 = this.tileEntities;
        this.tileEntities = Collections.EMPTY_LIST;
//#endif

        try
        {
            this.vanillaRenderEntities(viewer, par2ICamera, par3);
        }
        finally
        {
//#if MC < b1.0
            this.field_1458_a = var6;
//#else
            this.tileEntities = var6;
//#endif
        }

        if (!var5)
        {
            this.renderTileEntities(var6, (double)var4, par3);
        }
    }

    /** The tile entity part of renderEntities, with a distance limit of maxDistance blocks. */
    private void renderTileEntities(List tileEntities, double maxDistance, float partialTicks)
    {
        Minecraft var5 = ModLoader.getMinecraftInstance();
        World var7 = KirCompat.tileRenderWorld();

        if (var7 == null)
        {
            return;
        }

        KirCompat.profilerStart(var7, "tileentities");
        double var8 = maxDistance * maxDistance;
        // Standard item lighting is still on from the entities.
        KirCompat.enableLightmap(var5, partialTicks);
        Iterator var10 = tileEntities.iterator();

        while (var10.hasNext())
        {
            TileEntity var11 = (TileEntity)var10.next();

            // A tile entity vanilla draws further than 64 blocks (a beacon's beam) keeps its own distance if longer.
            double var13 = KirCompat.renderDistanceSq(var11);

            if (KirCompat.tileRenderDistanceSq(var11) < (var13 > 4096.0D ? Math.max(var8, var13) : var8))
            {
                KirCompat.lightTileEntity(var7, var11);
//#if MC >= 1.0
                KirDynamicLights.lightTileEntity(var7, var11);
//#endif
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                KirCompat.renderTileEntityAt(var11, partialTicks);
            }
        }

        KirCompat.disableLightmap(var5, partialTicks);
        KirCompat.profilerEnd(var7);
    }

    private int getStartupCounter()
    {
        try
        {
            return fieldStartupCounter.getInt(this);
        }
        catch (IllegalAccessException var2)
        {
            return 0;
        }
    }

    protected void drawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
        if (pass == 0 && KirCompat.isBlockHit(target) && mod_Kirmod.BLOCK_OUTLINE.isHighlight())
        {
            mod_Kirmod.BLOCK_OUTLINE.drawHighlight(player, target, partialTicks);
        }
        else
        {
            this.vanillaDrawBlockSelection(player, target, pass, partialTicks);
        }
    }
}
