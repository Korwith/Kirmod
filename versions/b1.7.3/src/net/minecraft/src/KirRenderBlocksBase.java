package net.minecraft.src;

import java.lang.reflect.Field;

/**
 * The texture side of KirRenderBlocks' Beta smooth lighting, which differs from 1.5 (Minecraft 1.3.2 copy:
 * textures are terrain.png sprite indices).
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
        int var6 = block.getBlockTexture(this.blockAccess, x, y, z, side);
        this.drawFace(block, side, x, y, z, var6);
        return side >= 2 && fancyGrass && var6 == 3 && !this.hasOverride();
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
