package net.minecraft.src;

/**
 * A furnace block that replaces original (KirUtil.replaceBlock), with the tile entity it makes under the same name in
 * every version (Minecraft 1.4.7 copy).
 */
public class KirBlockFurnaceBase extends BlockFurnace
{
    public KirBlockFurnaceBase(Block original, boolean lit)
    {
        super(KirUtil.constructSlot(KirCompat.blockId(original)), lit);
    }

    /** The furnace's tile entity. */
    protected TileEntity newTileEntity(World world)
    {
        return super.createNewTileEntity(world);
    }

    public TileEntity createNewTileEntity(World par1World)
    {
        return this.newTileEntity(par1World);
    }
}
