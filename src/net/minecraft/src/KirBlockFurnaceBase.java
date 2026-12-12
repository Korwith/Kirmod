package net.minecraft.src;

/**
 * A furnace block that replaces original (KirUtil.replaceBlock), with the tile entity it makes under the same name in
 * every version (BlockContainer.getBlockEntity before 1.3, createNewTileEntity from 1.3). From 1.7 a block has no id
 * of its own to construct with, and makes its tile entity knowing the metadata.
 */
public class KirBlockFurnaceBase extends BlockFurnace
{
    public KirBlockFurnaceBase(Block original, boolean lit)
    {
//#if MC < 1.7
        super(KirUtil.constructSlot(KirCompat.blockId(original)), lit);
//#else
        super(lit);
//#endif
    }

    /** The furnace's tile entity. */
    protected TileEntity newTileEntity(World world)
    {
//#if MC < 1.3
        return super.getBlockEntity();
//#elif MC < 1.7
        return super.createNewTileEntity(world);
//#else
        return super.createNewTileEntity(world, 0);
//#endif
    }

//#if MC < 1.3
    public TileEntity getBlockEntity()
//#elif MC < 1.7
    public TileEntity createNewTileEntity(World par1World)
//#else
    public TileEntity createNewTileEntity(World par1World, int par2)
//#endif
    {
//#if MC < 1.3
        return this.newTileEntity((World)null);
//#else
        return this.newTileEntity(par1World);
//#endif
    }
}
