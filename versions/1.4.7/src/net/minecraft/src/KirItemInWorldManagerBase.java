package net.minecraft.src;

/**
 * ItemInWorldManager with a per-tick hook under the same name in every version (Minecraft 1.4.7 copy).
 */
public class KirItemInWorldManagerBase extends ItemInWorldManager
{
    public KirItemInWorldManagerBase(World par1World)
    {
        super(par1World);
    }

    /** Called every server tick, from EntityPlayerMP.onUpdate. */
    protected void onServerTick()
    {
    }

    /** The player this manager belongs to. */
    protected EntityPlayerMP serverPlayer()
    {
        return this.thisPlayerMP;
    }

    public void updateBlockRemoving()
    {
        super.updateBlockRemoving();
        this.onServerTick();
    }
}
