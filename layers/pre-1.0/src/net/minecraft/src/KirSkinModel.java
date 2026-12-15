package net.minecraft.src;

import org.lwjgl.opengl.GL11;

/**
 * The player model for 64x64 skins (Minecraft Beta 1.7.3 copy). Beta's ModelRenderer maps every box onto a 64x32
 * texture, so the vanilla boxes are kept and the texture is squeezed to its top half while they are drawn (a
 * texture matrix scale): the head, body, right arm and right leg show the skin's own texels, the left arm and leg
 * mirror the right ones as in Beta, and the outer layer (jacket, sleeves, trouser legs) isn't drawn.
 */
public class KirSkinModel extends ModelBiped
{
    /** The model RenderPlayer poses (held item, sneaking), copied before each render; may be null. */
    private final ModelBiped poseSource;

    public KirSkinModel(ModelBiped poseSource)
    {
        super(0.0F);
        this.poseSource = poseSource;
    }

    private static void beginSquare()
    {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glScalef(1.0F, 0.5F, 1.0F);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private static void endSquare()
    {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    public void render(float par1, float par2, float par3, float par4, float par5, float par6)
    {
        if (this.poseSource != null)
        {
            KirCompat.copyBipedPose(this.poseSource, this);
        }

        beginSquare();

        try
        {
            super.render(par1, par2, par3, par4, par5, par6);
        }
        finally
        {
            endSquare();
        }
    }

    /** Draws the right arm (the first-person hand). */
    public void renderRightArm(float scale)
    {
        beginSquare();

        try
        {
            this.bipedRightArm.render(scale);
        }
        finally
        {
            endSquare();
        }
    }
}
