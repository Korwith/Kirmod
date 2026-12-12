//#if MC >= 1.3 && MC < 1.7
package net.minecraft.src;

/**
 * An ender pearl thrown by the local player (Integrated Server Off). Vanilla only teleports a thrower that
 * is a network player (EntityPlayerMP); this one teleports the local player the same way.
 */
public class KirLocalEnderPearl extends EntityEnderPearl
{
    public KirLocalEnderPearl(World world, KirLocalPlayer thrower)
    {
        super(world, thrower);
    }

    protected void onImpact(MovingObjectPosition par1MovingObjectPosition)
    {
        super.onImpact(par1MovingObjectPosition);
        Entity var2 = KirCompat.thrower(this);

        if (!KirCompat.isRemote(this.worldObj) && var2 instanceof KirLocalPlayer && var2.worldObj == this.worldObj && !var2.isDead)
        {
            KirLocalPlayer var3 = (KirLocalPlayer)var2;
            var3.setPositionAndUpdate(this.posX, this.posY, this.posZ);
            var3.fallDistance = 0.0F;
            var3.attackEntityFrom(DamageSource.fall, 5);
        }
    }
}
//#endif
