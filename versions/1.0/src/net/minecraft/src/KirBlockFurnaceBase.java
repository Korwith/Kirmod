package net.minecraft.src;

/**
 * A furnace block that replaces original (KirUtil.replaceBlock), with the tile entity it makes under the same name in
 * every version (Minecraft 1.2.5 copy: BlockContainer.getBlockEntity, createNewTileEntity from 1.3).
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
        return super.getBlockEntity();
    }

    public TileEntity getBlockEntity()
    {
        return this.newTileEntity((World)null);
    }
}
