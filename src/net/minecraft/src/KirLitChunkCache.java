//#if MC < 1.8
package net.minecraft.src;

/**
 * The ChunkCache every chunk Kirmod builds is made from (KirWorldRenderer, and Multi-Core Chunks through
 * KirChunkCache), with the same constructor in every version (1.5 adds how far around the area chunks are taken, which
 * is 1 as in vanilla's WorldRenderer).
 *
 * It adds Dynamic Lights' light to the block light it reports: it takes the sources that reach its area when it is made
 * (render thread), and they never change afterwards, so Multi-Core Chunks' workers can read it. Block rendering reads
 * all its light through one method: getLightBrightnessForSkyBlocks from 1.0, getBrightness and getLightBrightness in
 * Beta 1.7.3 (no lightmap; there the light is a brightness from the dimension's table). Without a source nearby it
 * reports exactly what ChunkCache does.
 */
public class KirLitChunkCache extends ChunkCache
{
    /** The Dynamic Lights sources that reach this area, null if none. */
    private final KirDynamicLights.Source[] lights;

//#if MC < 1.0
    private final float[] brightnessTable;

//#endif
    public KirLitChunkCache(World par1World, int x0, int y0, int z0, int x1, int y1, int z1)
    {
//#if MC < 1.5
        super(par1World, x0, y0, z0, x1, y1, z1);
//#else
        super(par1World, x0, y0, z0, x1, y1, z1, 1);
//#endif
        this.lights = KirDynamicLights.sourcesNear(x0, y0, z0, x1, y1, z1);
//#if MC < a1.2
        // One world, its light table a static of World's.
        this.brightnessTable = World.field_1042_i;
//#elif MC < 1.0
        this.brightnessTable = KirCompat.provider(par1World).lightBrightnessTable;
//#endif
    }

//#if MC < 1.0
//#if MC >= b1.0
    public float getBrightness(int par1, int par2, int par3, int par4)
    {
        float var5 = super.getBrightness(par1, par2, par3, par4);
        return this.lights == null ? var5 : Math.max(var5, KirDynamicLights.brightnessAt(this.lights, this.brightnessTable, par1, par2, par3));
    }
//#endif

    public float getLightBrightness(int par1, int par2, int par3)
    {
        float var4 = super.getLightBrightness(par1, par2, par3);
        return this.lights == null ? var4 : Math.max(var4, KirDynamicLights.brightnessAt(this.lights, this.brightnessTable, par1, par2, par3));
    }
//#else
    public int getLightBrightnessForSkyBlocks(int par1, int par2, int par3, int par4)
    {
        int var5 = super.getLightBrightnessForSkyBlocks(par1, par2, par3, par4);
        return this.lights == null ? var5 : KirDynamicLights.addLight(this.lights, var5, par1, par2, par3);
    }
//#endif
}
//#endif
