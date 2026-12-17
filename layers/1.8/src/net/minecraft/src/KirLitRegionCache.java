package net.minecraft.src;

/**
 * The block cache a 1.8 chunk is built from (RegionRenderCache) with Dynamic Lights' light added, as KirLitChunkCache does
 * on the older versions: it takes the sources that reach its area when it is made (render thread), which never change
 * afterwards, so 1.8's chunk worker threads can read it. Block rendering reads all its light through getCombinedLight.
 * Without a source nearby it reports exactly what RegionRenderCache does.
 */
public class KirLitRegionCache extends RegionRenderCache
{
    /** The Dynamic Lights sources that reach this area, null if none. */
    private final KirDynamicLights.Source[] lights;

    public KirLitRegionCache(World par1World, BlockPos par2BlockPos, BlockPos par3BlockPos, int par4)
    {
        super(par1World, par2BlockPos, par3BlockPos, par4);
        this.lights = KirDynamicLights.sourcesNear(par2BlockPos.getX(), par2BlockPos.getY(), par2BlockPos.getZ(), par3BlockPos.getX(), par3BlockPos.getY(), par3BlockPos.getZ());
    }

    public int getCombinedLight(BlockPos par1BlockPos, int par2)
    {
        int var3 = super.getCombinedLight(par1BlockPos, par2);
        return this.lights == null ? var3 : KirDynamicLights.addLight(this.lights, var3, par1BlockPos.getX(), par1BlockPos.getY(), par1BlockPos.getZ());
    }
}
