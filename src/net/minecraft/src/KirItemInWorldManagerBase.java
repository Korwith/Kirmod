//#if MC >= 1.3
package net.minecraft.src;

/**
 * ItemInWorldManager with a per-tick hook under the same name in every version.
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
//#if MC < 1.4
        return this.field_73090_b;
//#else
        return this.thisPlayerMP;
//#endif
    }

//#if MC < 1.4
    public void func_73075_a()
//#else
    public void updateBlockRemoving()
//#endif
    {
//#if MC < 1.4
        super.func_73075_a();
//#else
        super.updateBlockRemoving();
//#endif
        this.onServerTick();
    }
}
//#endif
