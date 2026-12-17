package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.client.Minecraft;

/**
 * The chunks of 1.8's world renderer while Dynamic Lights wants them (KirRenderGlobal.loadRenderers puts Factory in
 * RenderGlobal.renderChunkFactory): 1.8's own chunks, display-list (Listed) or vertex-buffer (Vbo) ones as the game
 * uses, whose rebuildChunk reads the chunk through a KirLitRegionCache while Dynamic Lights lights chunks (and is
 * vanilla's otherwise). rebuild is a copy of 1.8's RenderChunk.rebuildChunk with that one change; it runs on the game's
 * chunk worker threads, as vanilla's does. Its private fields are read by reflection.
 */
public class KirRenderChunks
{
    private static final Field WORLD = KirUtil.findField(RenderChunk.class, "world");
    private static final Field POSITION = KirUtil.findField(RenderChunk.class, "position");
    private static final Field RENDER_GLOBAL = KirUtil.findField(RenderChunk.class, "renderGlobal");
    private static final Field LOCK_COMPILE_TASK = KirUtil.findField(RenderChunk.class, "lockCompileTask");
    private static final Field GLOBAL_TILE_ENTITIES = KirUtil.findField(RenderChunk.class, "field_181056_j");
    /** CompiledChunk.setLayerUsed, which is protected. */
    private static final java.lang.reflect.Method SET_LAYER_USED = KirUtil.findMethod(CompiledChunk.class, "setLayerUsed", new Class[] {EnumWorldBlockLayer.class});

    private KirRenderChunks()
    {
    }

    static boolean isAvailable()
    {
        return WORLD != null && POSITION != null && RENDER_GLOBAL != null && LOCK_COMPILE_TASK != null && GLOBAL_TILE_ENTITIES != null && SET_LAYER_USED != null;
    }

    /** Makes Kirmod's chunks, of the kind the game uses now (display lists, or vertex buffers with VBOs on). */
    static class Factory implements IRenderChunkFactory
    {
        final boolean vbo;

        Factory(boolean vbo)
        {
            this.vbo = vbo;
        }

        public RenderChunk makeRenderChunk(World par1World, RenderGlobal par2RenderGlobal, BlockPos par3BlockPos, int par4)
        {
            return (RenderChunk)(this.vbo ? new Vbo(par1World, par2RenderGlobal, par3BlockPos, par4) : new Listed(par1World, par2RenderGlobal, par3BlockPos, par4));
        }
    }

    static class Listed extends ListedRenderChunk
    {
        Listed(World par1World, RenderGlobal par2RenderGlobal, BlockPos par3BlockPos, int par4)
        {
            super(par1World, par2RenderGlobal, par3BlockPos, par4);
        }

        public void rebuildChunk(float par1, float par2, float par3, ChunkCompileTaskGenerator par4)
        {
            if (!rebuild(this, par1, par2, par3, par4))
            {
                super.rebuildChunk(par1, par2, par3, par4);
            }
        }
    }

    static class Vbo extends RenderChunk
    {
        Vbo(World par1World, RenderGlobal par2RenderGlobal, BlockPos par3BlockPos, int par4)
        {
            super(par1World, par2RenderGlobal, par3BlockPos, par4);
        }

        public void rebuildChunk(float par1, float par2, float par3, ChunkCompileTaskGenerator par4)
        {
            if (!rebuild(this, par1, par2, par3, par4))
            {
                super.rebuildChunk(par1, par2, par3, par4);
            }
        }
    }

    /** 1.8's rebuildChunk with Dynamic Lights' light; false (nothing done) when the chunk should be built as vanilla does. */
    static boolean rebuild(RenderChunk chunk, float x, float y, float z, ChunkCompileTaskGenerator generator)
    {
        if (!mod_Kirmod.DYNAMIC_LIGHTS.isActive())
        {
            return false;
        }

        World var5;
        BlockPos var6;
        RenderGlobal var7;
        ReentrantLock var8;
        Set var9;

        try
        {
            var5 = (World)WORLD.get(chunk);
            var6 = (BlockPos)POSITION.get(chunk);
            var7 = (RenderGlobal)RENDER_GLOBAL.get(chunk);
            var8 = (ReentrantLock)LOCK_COMPILE_TASK.get(chunk);
            var9 = (Set)GLOBAL_TILE_ENTITIES.get(chunk);
        }
        catch (Exception var33)
        {
            return false;
        }

        CompiledChunk var10 = new CompiledChunk();
        BlockPos var11 = var6.add(15, 15, 15);
        IBlockAccess var12;
        generator.getLock().lock();

        try
        {
            if (generator.getStatus() != ChunkCompileTaskGenerator.Status.COMPILING)
            {
                return true;
            }

            var12 = new KirLitRegionCache(var5, var6.add(-1, -1, -1), var11.add(1, 1, 1), 1);
            generator.setCompiledChunk(var10);
        }
        finally
        {
            generator.getLock().unlock();
        }

        VisGraph var13 = new VisGraph();
        HashSet var14 = new HashSet();

        if (!var12.extendedLevelsInChunkCache())
        {
            ++RenderChunk.renderChunksUpdated;
            boolean[] var15 = new boolean[EnumWorldBlockLayer.values().length];
            BlockRendererDispatcher var16 = Minecraft.getMinecraft().getBlockRendererDispatcher();
            Iterator var17 = BlockPos.getAllInBoxMutable(var6, var11).iterator();

            while (var17.hasNext())
            {
                BlockPos.MutableBlockPos var18 = (BlockPos.MutableBlockPos)var17.next();
                IBlockState var19 = var12.getBlockState(var18);
                Block var20 = var19.getBlock();

                if (var20.isOpaqueCube())
                {
                    var13.func_178606_a(var18);
                }

                if (var20.hasTileEntity())
                {
                    TileEntity var21 = var12.getTileEntity(new BlockPos(var18));
                    TileEntitySpecialRenderer var22 = TileEntityRendererDispatcher.instance.getSpecialRenderer(var21);

                    if (var21 != null && var22 != null)
                    {
                        var10.addTileEntity(var21);

                        if (var22.func_181055_a())
                        {
                            var14.add(var21);
                        }
                    }
                }

                EnumWorldBlockLayer var23 = var20.getBlockLayer();
                int var24 = var23.ordinal();

                if (var20.getRenderType() != -1)
                {
                    WorldRenderer var25 = generator.getRegionRenderCacheBuilder().getWorldRendererByLayerId(var24);

                    if (!var10.isLayerStarted(var23))
                    {
                        var10.setLayerStarted(var23);
                        // RenderChunk.preRenderBlocks
                        var25.begin(7, DefaultVertexFormats.BLOCK);
                        var25.setTranslation((double)(-var6.getX()), (double)(-var6.getY()), (double)(-var6.getZ()));
                    }

                    var15[var24] |= var16.renderBlock(var19, var18, var12, var25);
                }
            }

            EnumWorldBlockLayer[] var26 = EnumWorldBlockLayer.values();

            for (int var27 = 0; var27 < var26.length; ++var27)
            {
                EnumWorldBlockLayer var28 = var26[var27];

                if (var15[var28.ordinal()])
                {
                    try
                    {
                        SET_LAYER_USED.invoke(var10, new Object[] {var28});
                    }
                    catch (Exception var34)
                    {
                        throw new RuntimeException(var34);
                    }
                }

                if (var10.isLayerStarted(var28))
                {
                    // RenderChunk.postRenderBlocks: the water's faces are sorted for the viewer, as vanilla does.
                    WorldRenderer var29 = generator.getRegionRenderCacheBuilder().getWorldRendererByLayer(var28);

                    if (var28 == EnumWorldBlockLayer.TRANSLUCENT && !var10.isLayerEmpty(var28))
                    {
                        var29.func_181674_a(x, y, z);
                        var10.setState(var29.func_181672_a());
                    }

                    var29.finishDrawing();
                }
            }
        }

        var10.setVisibility(var13.computeVisibility());
        var8.lock();

        try
        {
            HashSet var30 = new HashSet(var14);
            HashSet var31 = new HashSet(var9);
            var30.removeAll(var9);
            var31.removeAll(var14);
            var9.clear();
            var9.addAll(var14);
            var7.func_181023_a(var31, var30);
        }
        finally
        {
            var8.unlock();
        }

        return true;
    }
}
