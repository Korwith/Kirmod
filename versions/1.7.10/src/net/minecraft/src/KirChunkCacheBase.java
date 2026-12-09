package net.minecraft.src;

/**
 * ChunkCache with the same constructor in every version, and the chunk workers' own Vec3 pools before 1.7 (Minecraft 1.7.10 copy): 1.5 adds how far around the area chunks are taken, which is 1 as in vanilla's WorldRenderer.
 */
public class KirChunkCacheBase extends ChunkCache
{
    public KirChunkCacheBase(World par1World, int x0, int y0, int z0, int x1, int y1, int z1)
    {
        super(par1World, x0, y0, z0, x1, y1, z1, 1);
    }

    /** The tile entity at x, y, z (IBlockAccess.getTileEntity): a subclass overrides copiedTileEntity. */
    public TileEntity getTileEntity(int par1, int par2, int par3)
    {
        return this.copiedTileEntity(par1, par2, par3);
    }

    protected TileEntity copiedTileEntity(int par1, int par2, int par3)
    {
        return super.getTileEntity(par1, par2, par3);
    }

}
