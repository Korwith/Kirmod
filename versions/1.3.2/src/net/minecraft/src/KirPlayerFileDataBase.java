package net.minecraft.src;

/**
 * An IPlayerFileData that passes everything on to another (Minecraft 1.3.2 copy: readPlayerData returns nothing until 1.5).
 * Subclasses override what they add to.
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

    public void readPlayerData(EntityPlayer par1EntityPlayer)
    {
        this.parent.readPlayerData(par1EntityPlayer);
    }

    public String[] getAvailablePlayerDat()
    {
        return this.parent.getAvailablePlayerDat();
    }
}
