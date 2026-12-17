package net.minecraft.src;

/**
 * Multi-Core Chunks' builder for the versions that can't have it (before 1.3) or don't need it (from 1.8): unavailable,
 * so this only answers the rest of Kirmod. Before 1.3 Vec3D has one static pool that every thread shares and the main
 * thread empties each tick, and water and lava take their flow vectors from it while a chunk is built, so chunks can't
 * be built on other threads safely (KirCompat.SHARED_VEC3_POOL); from 1.3 each thread, or each worker, has its own pool.
 * From 1.8 the game builds chunks on worker threads itself (ChunkRenderDispatcher).
 */
final class KirChunkBuilder
{
    static volatile int builtOnWorkers = 0;
    static volatile int builtOnRenderThread = 0;

    private KirChunkBuilder()
    {
    }

    static boolean isAvailable()
    {
        return false;
    }

    static int getWorkerCount()
    {
        return 0;
    }

    static void setWorkerCount(int count)
    {
    }

    static void stop(RenderGlobal renderGlobal)
    {
    }

    static void invalidate()
    {
    }

    /** Never called (no workers): KirRenderGlobal updates the renderers itself. */
    static boolean update(RenderGlobal renderGlobal, Entity viewer)
    {
        return false;
    }
}
