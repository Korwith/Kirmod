package net.minecraft.src;

import net.minecraft.server.MinecraftServer;

/**
 * A world of a local game (Integrated Server Off, see KirLocalGame). The same as the integrated server's,
 * except for what it would have sent to the client: entity effects and explosions happen right here, and
 * whatever the local player rides is moved by the world, not by the player's packets.
 */
public class KirLocalWorldServerMulti extends WorldServerMulti
{
    private EntityTracker tracker;

    public KirLocalWorldServerMulti(MinecraftServer server, ISaveHandler saveHandler, String name, int dimension, WorldSettings settings, WorldServer overworld, Profiler profiler)
    {
        super(server, saveHandler, name, dimension, settings, overworld, profiler, server.getLogAgent());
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

    /** World.newExplosion: with the particles, which the server leaves to its clients. */
    public Explosion newExplosion(Entity par1Entity, double par2, double par4, double par6, float par8, boolean par9, boolean par10)
    {
        Explosion var10 = new Explosion(this, par1Entity, par2, par4, par6, par8);
        var10.isFlaming = par9;
        var10.isSmoking = par10;
        var10.doExplosionA();
        var10.doExplosionB(true);
        return var10;
    }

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

    public IUpdatePlayerListBox getMinecartSoundUpdater(EntityMinecart par1EntityMinecart)
    {
        World var2 = KirLocalGame.clientWorldShowing(this);
        return var2 != null ? var2.getMinecartSoundUpdater(par1EntityMinecart) : null;
    }
}
