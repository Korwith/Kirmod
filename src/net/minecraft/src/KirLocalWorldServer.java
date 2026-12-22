//#if MC >= 1.3 && MC < 1.7
package net.minecraft.src;

import net.minecraft.server.MinecraftServer;

/**
 * A world of a local game (Integrated Server Off, see KirLocalGame). The same as the integrated server's,
 * except for what it would have sent to the client: entity effects and explosions happen right here, and
 * whatever the local player rides is moved by the world, not by the player's packets.
 */
public class KirLocalWorldServer extends WorldServer
{
    private EntityTracker tracker;

    public KirLocalWorldServer(MinecraftServer server, ISaveHandler saveHandler, String name, int dimension, WorldSettings settings, Profiler profiler)
    {
//#if MC < 1.5
        super(server, saveHandler, name, dimension, settings, profiler);
//#else
        super(server, saveHandler, name, dimension, settings, profiler, server.getLogAgent());
//#endif
    }

    public EntityTracker getEntityTracker()
    {
        if (this.tracker == null)
        {
            this.tracker = new KirLocalEntityTracker(this);
        }

        return this.tracker;
    }

    public void setEntityState(Entity par1Entity, byte par2)
    {
        super.setEntityState(par1Entity, par2);
        KirLocalGame.playEntityState(par1Entity, par2);
    }

    public void updateEntityWithOptionalForce(Entity par1Entity, boolean par2)
    {
        if (!KirLocalGame.updateRiddenEntity(this, par1Entity, par2))
        {
            super.updateEntityWithOptionalForce(par1Entity, par2);
        }
    }

    public boolean spawnEntityInWorld(Entity par1Entity)
    {
        return super.spawnEntityInWorld(KirLocalGame.replaceSpawned(this, par1Entity));
    }

//#if MC < 1.5
    /*
     * Before 1.5 a server world only tells its listeners (the renderer among them) about a block change in a
     * chunk whose deferRender is set, which Packet51MapChunk sets once the chunk is sent to a client, and a
     * metadata change only for blocks with Block.requiresSelfNotify. A local game sends no chunks, so the
     * renderer never heard of a change: the block stayed drawn until the world was loaded again. These
     * notify it the way WorldClient (isRemote) does, for every change, unless World already did.
     */
    public boolean setBlock(int par1, int par2, int par3, int par4)
    {
        boolean var5 = super.setBlock(par1, par2, par3, par4);
        KirLocalWorldServer.afterBlockSet(this, var5, par1, par2, par3);
        return var5;
    }

    public boolean setBlockAndMetadataWithUpdate(int par1, int par2, int par3, int par4, int par5, boolean par6)
    {
        boolean var7 = super.setBlockAndMetadataWithUpdate(par1, par2, par3, par4, par5, par6);
        KirLocalWorldServer.afterBlockSet(this, var7 && par6, par1, par2, par3);
        return var7;
    }

    public boolean setBlockMetadata(int par1, int par2, int par3, int par4)
    {
        boolean var5 = super.setBlockMetadata(par1, par2, par3, par4);
        KirLocalWorldServer.afterMetadataSet(this, var5, par1, par2, par3);
        return var5;
    }

    /** Redraws a changed block unless World.setBlock already did (the chunk was sent to a client). */
    static void afterBlockSet(World world, boolean changed, int x, int y, int z)
    {
        if (changed && !world.getChunkFromChunkCoords(x >> 4, z >> 4).deferRender)
        {
            KirCompat.markBlockForUpdate(world, x, y, z);
        }
    }

    /** Redraws a block whose metadata changed unless World.setBlockMetadata already did. */
    static void afterMetadataSet(World world, boolean changed, int x, int y, int z)
    {
        if (changed)
        {
            Chunk var5 = world.getChunkFromChunkCoords(x >> 4, z >> 4);

            if (!var5.deferRender || !Block.requiresSelfNotify[var5.getBlockID(x & 15, y, z & 15) & 4095])
            {
                KirCompat.markBlockForUpdate(world, x, y, z);
            }
        }
    }
//#endif

    /** World.newExplosion: with the particles, which the server leaves to its clients. */
//#if MC < 1.4
    public Explosion newExplosion(Entity par1Entity, double par2, double par4, double par6, float par8, boolean par9)
//#else
    public Explosion newExplosion(Entity par1Entity, double par2, double par4, double par6, float par8, boolean par9, boolean par10)
//#endif
    {
        Explosion var10 = new Explosion(this, par1Entity, par2, par4, par6, par8);
        var10.isFlaming = par9;
//#if MC >= 1.4
        var10.isSmoking = par10;
//#endif
        var10.doExplosionA();
        var10.doExplosionB(true);
        return var10;
    }
//#if MC >= 1.4

    /**
     * Client effects that World leaves out and WorldClient draws (from 1.4): a firework's burst (from
     * EntityFireworkRocket.handleHealthUpdate, which KirLocalGame.playEntityState calls in this world) and a
     * minecart's rolling sound. Done by the client world showing this one.
     */
    public void func_92088_a(double par1, double par3, double par5, double par7, double par9, double par11, NBTTagCompound par13NBTTagCompound)
    {
        World var14 = KirLocalGame.clientWorldShowing(this);

        if (var14 != null)
        {
            var14.func_92088_a(par1, par3, par5, par7, par9, par11, par13NBTTagCompound);
        }
    }

//#endif
//#if MC >= 1.4 && MC < 1.6
    public IUpdatePlayerListBox func_82735_a(EntityMinecart par1EntityMinecart)
//#elif MC >= 1.6
    public IUpdatePlayerListBox getMinecartSoundUpdater(EntityMinecart par1EntityMinecart)
//#endif
//#if MC >= 1.4
    {
        World var2 = KirLocalGame.clientWorldShowing(this);
//#endif
//#if MC >= 1.4 && MC < 1.6
        return var2 != null ? var2.func_82735_a(par1EntityMinecart) : null;
//#elif MC >= 1.6
        return var2 != null ? var2.getMinecartSoundUpdater(par1EntityMinecart) : null;
//#endif
//#if MC >= 1.4
    }
//#endif
}
//#endif
