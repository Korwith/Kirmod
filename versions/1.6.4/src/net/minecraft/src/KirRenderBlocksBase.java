package net.minecraft.src;

/**
 * The texture side of KirRenderBlocks' Beta smooth lighting, which differs from 1.5 (Minecraft 1.5.2 copy:
 * textures are Icons, and the faces are named by axis).
 */
public class KirRenderBlocksBase extends RenderBlocks
{
    public KirRenderBlocksBase(IBlockAccess par1IBlockAccess)
    {
        super(par1IBlockAccess);
    }

    static boolean isTextureAvailable()
    {
        return true;
    }

    /** Whether the sides of block take its color: not grass' (only their overlay), nor a breaking crack. */
    protected boolean tintsSides(Block block)
    {
        return !this.getBlockIcon(block).getIconName().equals("grass_top") && !this.hasOverrideBlockTexture();
    }

    /** Draws one face of block with its texture; true if it was a grass side, which gets the overlay on top. */
    protected boolean drawFace(Block block, int side, int x, int y, int z)
    {
        Icon var6 = this.getBlockIcon(block, this.blockAccess, x, y, z, side);
        this.drawFace(block, side, x, y, z, var6);
        return side >= 2 && fancyGrass && var6.getIconName().equals("grass_side") && !this.hasOverrideBlockTexture();
    }

    /** The grass side overlay, which takes the biome color, over the face drawFace just drew. */
    protected void drawGrassOverlay(Block block, int side, int x, int y, int z)
    {
        this.drawFace(block, side, x, y, z, BlockGrass.getIconSideOverlay());
    }

    private void drawFace(Block block, int side, int x, int y, int z, Icon icon)
    {
        switch (side)
        {
            case 0:
                this.renderFaceYNeg(block, (double)x, (double)y, (double)z, icon);
                break;

            case 1:
                this.renderFaceYPos(block, (double)x, (double)y, (double)z, icon);
                break;

            case 2:
                this.renderFaceZNeg(block, (double)x, (double)y, (double)z, icon);
                break;

            case 3:
                this.renderFaceZPos(block, (double)x, (double)y, (double)z, icon);
                break;

            case 4:
                this.renderFaceXNeg(block, (double)x, (double)y, (double)z, icon);
                break;

            default:
                this.renderFaceXPos(block, (double)x, (double)y, (double)z, icon);
        }
    }
}
