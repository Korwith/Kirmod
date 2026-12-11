package net.minecraft.src;

/**
 * Beta Lighting's chunk renderer (Minecraft Beta 1.7.3 copy): not needed, since Beta 1.7.3 already builds its chunks
 * with Beta's smooth lighting (KirModuleBetaLighting is unavailable here). wrap() leaves the vanilla renderer in place.
 */
public class KirWorldRenderer extends WorldRenderer
{
    /** Never called: nothing makes one. */
    private KirWorldRenderer(World par1World, java.util.List par2List, int par3, int par4, int par5, int par6)
    {
        super(par1World, par2List, par3, par4, par5, 16, par6);
    }

    /** The renderer itself: there is nothing to replace it with. */
    static WorldRenderer wrap(WorldRenderer renderer) throws Exception
    {
        return renderer;
    }
}
