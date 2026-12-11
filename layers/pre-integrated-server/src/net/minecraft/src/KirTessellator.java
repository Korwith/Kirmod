package net.minecraft.src;

/**
 * Multi-Core Chunks' tessellator (copy for the versions before 1.3): never put in, since Multi-Core Chunks is
 * unavailable before 1.3 (see KirChunkBuilder). Only what the rest of Kirmod asks of it.
 */
final class KirTessellator
{
    /** The world a chunk is being built from on the render thread (see KirRenderGlobal.updateRenderers), or null. */
    static IBlockAccess renderThreadBlocks;

    private KirTessellator()
    {
    }

    static boolean isAvailable()
    {
        return false;
    }

    static boolean isInstanceFinal()
    {
        return false;
    }

    static boolean installProxy()
    {
        return false;
    }
}
