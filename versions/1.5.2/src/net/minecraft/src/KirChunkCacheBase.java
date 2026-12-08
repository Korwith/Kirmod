package net.minecraft.src;

/**
 * ChunkCache with the same constructor in every version (Minecraft 1.5.2 copy): 1.5 adds how far around the area chunks are taken, which is 1 as in vanilla's WorldRenderer.
 */
public class KirChunkCacheBase extends ChunkCache
{
    public KirChunkCacheBase(World par1World, int x0, int y0, int z0, int x1, int y1, int z1)
    {
        super(par1World, x0, y0, z0, x1, y1, z1, 1);
    }
}
