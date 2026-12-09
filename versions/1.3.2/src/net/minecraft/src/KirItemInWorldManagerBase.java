package net.minecraft.src;

/**
 * ItemInWorldManager with a per-tick hook under the same name in every version (Minecraft 1.3.2 copy).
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
        return this.field_73090_b;
    }

    public void func_73075_a()
    {
        super.func_73075_a();
        this.onServerTick();
    }
}
