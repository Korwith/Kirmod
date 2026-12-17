//#if MC < 1.8
package net.minecraft.src;

//#if MC < 1.5
import java.lang.reflect.Field;

/**
 * The texture side of KirRenderBlocks' Beta smooth lighting, which differs from 1.5. Before 1.5: textures are
 * terrain.png sprite indices.
 */
public class KirRenderBlocksBase extends RenderBlocks
{
    private static final Field fieldOverrideBlockTexture = KirUtil.findField(RenderBlocks.class, "overrideBlockTexture");

    public KirRenderBlocksBase(IBlockAccess par1IBlockAccess)
    {
        super(par1IBlockAccess);
    }

    static boolean isTextureAvailable()
    {
        return fieldOverrideBlockTexture != null;
    }

    private boolean hasOverride()
    {
        return KirUtil.getInt(fieldOverrideBlockTexture, this, -1) >= 0;
    }

    /** Whether the sides of block take its color: not grass' (only their overlay), nor a breaking crack. */
    protected boolean tintsSides(Block block)
    {
        return block.blockIndexInTexture != 3 && !this.hasOverride();
    }

    /** Draws one face of block with its texture; true if it was a grass side, which gets the overlay on top. */
    protected boolean drawFace(Block block, int side, int x, int y, int z)
    {
//#if MC < b1.0
        // Alpha has no grass side overlay (it came with Beta 1.2's fancy grass); blockAccess is private.
        int var6 = block.getBlockTexture(KirCompat.renderBlocksWorld(this), x, y, z, side);
        this.drawFace(block, side, x, y, z, var6);
        return false;
//#else
        int var6 = block.getBlockTexture(this.blockAccess, x, y, z, side);
        this.drawFace(block, side, x, y, z, var6);
        return side >= 2 && fancyGrass && var6 == 3 && !this.hasOverride();
//#endif
    }

    /** The grass side overlay, which takes the biome color, over the face drawFace just drew. */
    protected void drawGrassOverlay(Block block, int side, int x, int y, int z)
    {
        this.drawFace(block, side, x, y, z, 38);
    }

    private void drawFace(Block block, int side, int x, int y, int z, int texture)
    {
        switch (side)
        {
            case 0:
                this.renderBottomFace(block, (double)x, (double)y, (double)z, texture);
                break;

            case 1:
                this.renderTopFace(block, (double)x, (double)y, (double)z, texture);
                break;

            case 2:
                this.renderEastFace(block, (double)x, (double)y, (double)z, texture);
                break;

            case 3:
                this.renderWestFace(block, (double)x, (double)y, (double)z, texture);
                break;

            case 4:
                this.renderNorthFace(block, (double)x, (double)y, (double)z, texture);
                break;

            default:
                this.renderSouthFace(block, (double)x, (double)y, (double)z, texture);
        }
    }
}
//#else
/**
 * The texture side of KirRenderBlocks' Beta smooth lighting, which differs from 1.5. From 1.5: textures are Icons, and
 * the faces are named by axis.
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
//#if MC < 1.7
        Icon var6 = this.getBlockIcon(block, this.blockAccess, x, y, z, side);
//#else
        IIcon var6 = this.getBlockIcon(block, this.blockAccess, x, y, z, side);
//#endif
        this.drawFace(block, side, x, y, z, var6);
        return side >= 2 && fancyGrass && var6.getIconName().equals("grass_side") && !this.hasOverrideBlockTexture();
    }

    /** The grass side overlay, which takes the biome color, over the face drawFace just drew. */
    protected void drawGrassOverlay(Block block, int side, int x, int y, int z)
    {
//#if MC < 1.7
        this.drawFace(block, side, x, y, z, BlockGrass.getIconSideOverlay());
//#else
        this.drawFace(block, side, x, y, z, BlockGrass.func_149990_e());
//#endif
    }

//#if MC < 1.7
    private void drawFace(Block block, int side, int x, int y, int z, Icon icon)
//#else
    private void drawFace(Block block, int side, int x, int y, int z, IIcon icon)
//#endif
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
//#endif
//#endif
