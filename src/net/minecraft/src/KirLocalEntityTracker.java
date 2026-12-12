//#if MC >= 1.3 && MC < 1.7
package net.minecraft.src;

/**
 * The entity tracker of a local world (Integrated Server Off, see KirLocalGame). A server's tracker sends
 * entities to the players watching them; the local player sees the world's own entities, so there is
 * nothing to send. (The vanilla one would also treat the local player as a network player and crash.)
 */
public class KirLocalEntityTracker extends EntityTracker
{
    public KirLocalEntityTracker(WorldServer world)
    {
        super(world);
    }

    public void addEntityToTracker(Entity par1Entity) {}

    public void addEntityToTracker(Entity par1Entity, int par2, int par3) {}

    public void addEntityToTracker(Entity par1Entity, int par2, int par3, boolean par4) {}

    public void removeEntityFromAllTrackingPlayers(Entity par1Entity) {}

//#if MC < 1.4
    public void processOutstandingEntries() {}
//#else
    public void updateTrackedEntities() {}

    public void func_85172_a(EntityPlayerMP par1EntityPlayerMP, Chunk par2Chunk) {}
//#endif

    public void sendPacketToAllPlayersTrackingEntity(Entity par1Entity, Packet par2Packet) {}

    public void sendPacketToAllAssociatedPlayers(Entity par1Entity, Packet par2Packet) {}

//#if MC < 1.5
    public void removeAllTrackingPlayers(EntityPlayerMP par1EntityPlayerMP) {}
//#else
    public void removePlayerFromTrackers(EntityPlayerMP par1EntityPlayerMP) {}
//#endif
}
//#endif
