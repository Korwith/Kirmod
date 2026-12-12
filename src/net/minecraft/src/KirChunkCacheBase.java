//#if MC >= 1.3
package net.minecraft.src;

/**
 * ChunkCache with the same constructor in every version, and the chunk workers' own Vec3 pools before 1.7. 1.5 adds
 * how far around the area chunks are taken, which is 1 as in vanilla's WorldRenderer.
 */
public class KirChunkCacheBase extends ChunkCache
{
    public KirChunkCacheBase(World par1World, int x0, int y0, int z0, int x1, int y1, int z1)
    {
//#if MC < 1.5
        super(par1World, x0, y0, z0, x1, y1, z1);
//#else
        super(par1World, x0, y0, z0, x1, y1, z1, 1);
//#endif
    }

//#if MC < 1.7
    /** The tile entity at x, y, z (IBlockAccess.getBlockTileEntity): a subclass overrides copiedTileEntity. */
    public TileEntity getBlockTileEntity(int par1, int par2, int par3)
//#else
    /** The tile entity at x, y, z (IBlockAccess.getTileEntity): a subclass overrides copiedTileEntity. */
    public TileEntity getTileEntity(int par1, int par2, int par3)
//#endif
    {
        return this.copiedTileEntity(par1, par2, par3);
    }

    protected TileEntity copiedTileEntity(int par1, int par2, int par3)
    {
//#if MC < 1.7
        return super.getBlockTileEntity(par1, par2, par3);
//#else
        return super.getTileEntity(par1, par2, par3);
//#endif
    }

//#if MC < 1.7
    /**
     * Each worker's own Vec3 pool. From 1.4, vanilla keeps one pool per world (World.getWorldVec3Pool), which
     * isn't thread-safe; block rendering reaches it through IBlockAccess.getWorldVec3Pool, so this cache
     * hands each worker thread its own (sized like vanilla's world pool). Not used in 1.3.2, whose pools are
     * per thread already.
     */
    private static final ThreadLocal threadVec3Pool = new ThreadLocal()
    {
        protected Object initialValue()
        {
            return new Vec3Pool(300, 2000);
        }
    };

    public Vec3Pool getWorldVec3Pool()
    {
        return (Vec3Pool)threadVec3Pool.get();
    }

    /** Empties the calling thread's pool after a build (KirCompat.clearBuilderVec3Pool). */
    static void clearThreadVec3Pool()
    {
        ((Vec3Pool)threadVec3Pool.get()).clear();
    }
//#endif
}
//#endif
