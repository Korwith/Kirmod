//#if MC >= 1.3 && MC < 1.7
package net.minecraft.src;

import java.lang.invoke.MethodHandle;
import net.minecraft.client.Minecraft;

/**
 * mc.thePlayer in a local game (Integrated Server Off, see KirLocalGame). It lives in the server's world,
 * so the game logic that ran for the integrated server's copy of the player (damage, healing, item drops,
 * portals, all statistics) runs for this one instead. EntityClientPlayerMP turned those off for the
 * client copy; they are called past its overrides here.
 */
public class KirLocalPlayer extends EntityClientPlayerMP
{
//#if MC < 1.6
    /** EntityPlayer.attackEntityFrom, EntityLiving.heal and EntityPlayer.damageEntity, called past EntityClientPlayerMP's overrides. */
    static final MethodHandle superAttackEntityFrom = KirLocalGame.findSuper(EntityPlayer.class, new Class[] {DamageSource.class, Integer.TYPE}, "attackEntityFrom");
    static final MethodHandle superHeal = KirLocalGame.findSuper(EntityLiving.class, new Class[] {Integer.TYPE}, "heal");
    static final MethodHandle superDamageEntity = KirLocalGame.findSuper(EntityPlayer.class, new Class[] {DamageSource.class, Integer.TYPE}, "damageEntity");
//#else
    /** EntityPlayer.attackEntityFrom, EntityLivingBase.heal and EntityPlayer.damageEntity, called past EntityClientPlayerMP's overrides. */
    static final MethodHandle superAttackEntityFrom = KirLocalGame.findSuper(EntityPlayer.class, new Class[] {DamageSource.class, Float.TYPE}, "attackEntityFrom");
    static final MethodHandle superHeal = KirLocalGame.findSuper(EntityLivingBase.class, new Class[] {Float.TYPE}, "heal");
    static final MethodHandle superDamageEntity = KirLocalGame.findSuper(EntityPlayer.class, new Class[] {DamageSource.class, Float.TYPE}, "damageEntity");
//#endif

    /** Set after the End's exit portal; the next respawn keeps everything (EntityPlayerMP.playerConqueredTheEnd). */
    boolean conqueredTheEnd;

    /** The game type saved with the player ("playerGameType", as EntityPlayerMP saves it), or null. */
    EnumGameType savedGameType;

    /** Whether the methods called past EntityClientPlayerMP's were found. */
    static boolean isAvailable()
    {
        return superAttackEntityFrom != null && superHeal != null && superDamageEntity != null;
    }

    public KirLocalPlayer(Minecraft mc, World world, Session session, NetClientHandler handler)
    {
        super(mc, world, session, handler);
    }

//#if MC < 1.6
    public boolean attackEntityFrom(DamageSource par1DamageSource, int par2)
//#else
    public boolean attackEntityFrom(DamageSource par1DamageSource, float par2)
//#endif
    {
//#if MC < 1.6
        return ((Boolean)KirLocalGame.invoke(superAttackEntityFrom, new Object[] {this, par1DamageSource, Integer.valueOf(par2)})).booleanValue();
//#else
        return ((Boolean)KirLocalGame.invoke(superAttackEntityFrom, new Object[] {this, par1DamageSource, Float.valueOf(par2)})).booleanValue();
//#endif
    }

//#if MC < 1.6
    public void heal(int par1)
//#else
    public void heal(float par1)
//#endif
    {
//#if MC < 1.6
        KirLocalGame.invoke(superHeal, new Object[] {this, Integer.valueOf(par1)});
//#else
        KirLocalGame.invoke(superHeal, new Object[] {this, Float.valueOf(par1)});
//#endif
    }

//#if MC < 1.6
    protected void damageEntity(DamageSource par1DamageSource, int par2)
//#else
    protected void damageEntity(DamageSource par1DamageSource, float par2)
//#endif
    {
//#if MC < 1.6
        KirLocalGame.invoke(superDamageEntity, new Object[] {this, par1DamageSource, Integer.valueOf(par2)});
//#else
        KirLocalGame.invoke(superDamageEntity, new Object[] {this, par1DamageSource, Float.valueOf(par2)});
//#endif
    }

//#if MC < 1.4
    public EntityItem dropOneItem()
//#else
    /** EntityPlayer's: one item, or the whole stack (par1). */
    public EntityItem dropOneItem(boolean par1)
//#endif
    {
//#if MC < 1.4
        return this.dropPlayerItemWithRandomChoice(this.inventory.decrStackSize(this.inventory.currentItem, 1), false);
//#else
        return this.dropPlayerItemWithRandomChoice(this.inventory.decrStackSize(this.inventory.currentItem, par1 && this.inventory.getCurrentItem() != null ? this.inventory.getCurrentItem().stackSize : 1), false);
//#endif
    }

    /** EntityPlayer's, which spawns the item (or, under Forge, holds it back while a toss is captured). */
    protected void joinEntityItemWithWorld(EntityItem par1EntityItem)
    {
        KirLocalGame.invoke(KirLocalGame.superJoinEntityItem, new Object[] {this, par1EntityItem});
    }

    public void sendChatMessage(String par1Str)
    {
        KirLocalGame.handleChat(this.mc, this, par1Str);
    }

    public void respawnPlayer()
    {
        KirLocalGame.respawn(this.mc);
    }

    /** EntityPlayerSP's: the cursor's item stays held, so the container drops it as on a server. */
    public void closeScreen()
    {
        KirCompat.setOpenContainer(this, KirCompat.inventoryContainer(this));
        this.mc.displayGuiScreen((GuiScreen)null);
    }

    /** Every statistic counts here, not just the ones the client counts itself. */
    public void addStat(StatBase par1StatBase, int par2)
    {
        if (par1StatBase != null)
        {
            if (par1StatBase.isIndependent)
            {
                super.addStat(par1StatBase, par2);
            }
            else
            {
                super.incrementStat(par1StatBase, par2);
            }
        }
    }

    public void writeEntityToNBT(NBTTagCompound par1NBTTagCompound)
    {
        super.writeEntityToNBT(par1NBTTagCompound);

        if (this.mc.playerController instanceof KirLocalController)
        {
            par1NBTTagCompound.setInteger("playerGameType", ((KirLocalController)this.mc.playerController).getGameType().getID());
        }
    }

    public void readEntityFromNBT(NBTTagCompound par1NBTTagCompound)
    {
        super.readEntityFromNBT(par1NBTTagCompound);

        if (par1NBTTagCompound.hasKey("playerGameType"))
        {
            EnumGameType var2 = EnumGameType.getByID(par1NBTTagCompound.getInteger("playerGameType"));
            this.savedGameType = var2 == EnumGameType.NOT_SET ? null : var2;
        }
    }

    public void sendMotionUpdates() {}

    public void sendPlayerAbilities() {}

    public void onUpdate()
    {
        super.onUpdate();

        if (!this.isDead && this.worldObj instanceof WorldServer)
        {
            // Item Magnet (Kirmod Extras), say.
            mod_Kirmod.tickServerPlayer(this);
        }
    }

//#if MC < 1.4
    /** EntityPlayerSP counts the time in a portal; going through is EntityPlayerMP's part. */
//#else
    /** Set by setInPortal, for EntityPlayerSP's portal swirl (see onLivingUpdate). */
    private boolean touchedPortal;

    public void setInPortal()
    {
        super.setInPortal();
        this.touchedPortal = this.inPortal;
    }

    /**
     * From 1.4, Entity.onEntityUpdate counts the time in a nether portal of a server world (this player's
     * world) and calls travelToDimension, clearing inPortal first; EntityPlayerSP, which draws the swirl,
     * then never sees it. So it gets the flag the portal block set.
     */
//#endif
    public void onLivingUpdate()
    {
//#if MC < 1.4
        boolean var1 = this.inPortal;
//#else
        if (this.touchedPortal)
        {
            this.inPortal = true;
            this.touchedPortal = false;
        }

//#endif
        super.onLivingUpdate();
//#if MC < 1.4

        if (var1 && this.timeInPortal >= 1.0F && this.ridingEntity == null && this.timeUntilPortal == 0 && this.worldObj instanceof WorldServer)
        {
            this.timeUntilPortal = 10;
            this.triggerAchievement(AchievementList.portal);
            KirLocalGame.requestDimension(this.dimension == -1 ? 0 : -1);
        }
//#endif
    }

//#if MC < 1.4
    /** EntityPlayerMP.travelToTheEnd: into the End, or out of it through the exit portal. */
    public void travelToTheEnd(int par1)
//#else
    /**
     * Entity.travelToDimension, called by a nether portal (from Entity.onEntityUpdate) and an End portal
     * (BlockEndPortal): EntityPlayerMP's, done by the local game. In the End, the exit portal shows the credits.
     */
    public void travelToDimension(int par1)
//#endif
    {
        if (this.dimension == 1 && par1 == 1)
        {
            if (!this.conqueredTheEnd)
            {
                this.triggerAchievement(AchievementList.theEnd2);
                this.conqueredTheEnd = true;
                KirLocalGame.requestCredits();
            }
        }
        else if (this.dimension != par1)
        {
//#if MC < 1.4
            this.triggerAchievement(AchievementList.theEnd);
//#else
            this.triggerAchievement(par1 == 1 || this.dimension == 1 ? AchievementList.theEnd : AchievementList.portal);
//#endif
            KirLocalGame.requestDimension(par1);
        }
    }
}
//#endif
