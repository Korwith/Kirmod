package net.minecraft.src;

/**
 * A furnace block that replaces original (KirUtil.replaceBlock), with the tile entity it makes under the same name in
 * every version (Minecraft 1.7.10 copy). From 1.7 a block has no id of its own to construct with, and makes its tile entity knowing the metadata; the furnace fields have searge names in its MCP.
 */
public class KirBlockFurnaceBase extends BlockFurnace
{
    public KirBlockFurnaceBase(Block original, boolean lit)
    {
        super(lit);
    }

    /** The furnace's tile entity. */
    protected TileEntity newTileEntity(World world)
    {
        return super.createNewTileEntity(world, 0);
    }

    public TileEntity createNewTileEntity(World par1World, int par2)
    {
        return this.newTileEntity(par1World);
    }
}
