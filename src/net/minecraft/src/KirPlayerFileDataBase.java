//#if MC >= 1.3
package net.minecraft.src;

/**
 * An IPlayerFileData that passes everything on to another (readPlayerData returns nothing until 1.5, the data from
 * 1.5). Subclasses override what they add to.
 */
public class KirPlayerFileDataBase implements IPlayerFileData
{
    protected final IPlayerFileData parent;

    public KirPlayerFileDataBase(IPlayerFileData parent)
    {
        this.parent = parent;
    }

    public void writePlayerData(EntityPlayer par1EntityPlayer)
    {
        this.parent.writePlayerData(par1EntityPlayer);
    }

//#if MC < 1.5
    public void readPlayerData(EntityPlayer par1EntityPlayer)
//#else
    public NBTTagCompound readPlayerData(EntityPlayer par1EntityPlayer)
//#endif
    {
//#if MC < 1.5
        this.parent.readPlayerData(par1EntityPlayer);
//#else
        return this.parent.readPlayerData(par1EntityPlayer);
//#endif
    }

    public String[] getAvailablePlayerDat()
    {
        return this.parent.getAvailablePlayerDat();
    }
}
//#endif
