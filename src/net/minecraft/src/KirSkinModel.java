package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * The player model for 64x64 skins: the vanilla parts mapped onto a 64x64 texture, the left arm and leg
 * with their own texels instead of mirrored right ones, and the outer layer (jacket, sleeves, trouser
 * legs) as slightly larger boxes. The outer boxes are children of their limb, so they move with it.
 */
public class KirSkinModel extends ModelBiped
{
    public ModelRenderer bipedBodyWear;
    public ModelRenderer bipedRightArmWear;
    public ModelRenderer bipedLeftArmWear;
    public ModelRenderer bipedRightLegWear;
    public ModelRenderer bipedLeftLegWear;

    /**
     * The model RenderPlayer poses (held item, sneaking, bow), copied before each render; may be null. The limb
     * angles are copied back to it after each render, for the items RenderPlayer attaches to its limbs.
     */
    private final ModelBiped poseSource;

    public KirSkinModel(ModelBiped poseSource)
    {
        super(0.0F);
        this.poseSource = poseSource;
        // The vanilla parts were built for a 64x32 texture; build them again for 64x64. The cloak and
        // ears keep theirs, since they are drawn with the cape texture.
        this.boxList.clear();
        this.textureHeight = 64;
        this.bipedHead = new ModelRenderer(this, 0, 0);
        this.bipedHead.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.0F);
        this.bipedHeadwear = new ModelRenderer(this, 32, 0);
        this.bipedHeadwear.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.5F);
        this.bipedBody = new ModelRenderer(this, 16, 16);
        this.bipedBody.addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, 0.0F);
        this.bipedBodyWear = this.addWear(this.bipedBody, 16, 32, -4.0F, 0.0F, -2.0F, 8);
        this.bipedRightArm = new ModelRenderer(this, 40, 16);
        this.bipedRightArm.addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, 0.0F);
        this.bipedRightArm.setRotationPoint(-5.0F, 2.0F, 0.0F);
        this.bipedRightArmWear = this.addWear(this.bipedRightArm, 40, 32, -3.0F, -2.0F, -2.0F, 4);
        this.bipedLeftArm = new ModelRenderer(this, 32, 48);
        this.bipedLeftArm.addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, 0.0F);
        this.bipedLeftArm.setRotationPoint(5.0F, 2.0F, 0.0F);
        this.bipedLeftArmWear = this.addWear(this.bipedLeftArm, 48, 48, -1.0F, -2.0F, -2.0F, 4);
        this.bipedRightLeg = new ModelRenderer(this, 0, 16);
        this.bipedRightLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, 0.0F);
        this.bipedRightLeg.setRotationPoint(-2.0F, 12.0F, 0.0F);
        this.bipedRightLegWear = this.addWear(this.bipedRightLeg, 0, 32, -2.0F, 0.0F, -2.0F, 4);
        this.bipedLeftLeg = new ModelRenderer(this, 16, 48);
        this.bipedLeftLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, 0.0F);
        this.bipedLeftLeg.setRotationPoint(2.0F, 12.0F, 0.0F);
        this.bipedLeftLegWear = this.addWear(this.bipedLeftLeg, 0, 48, -2.0F, 0.0F, -2.0F, 4);
    }

    /** Adds an outer-layer box, a quarter texel larger all round, as a child of a part. */
    private ModelRenderer addWear(ModelRenderer parent, int u, int v, float x, float y, float z, int width)
    {
        ModelRenderer var8 = new ModelRenderer(this, u, v);
        var8.addBox(x, y, z, width, 12, 4, 0.25F);
        parent.addChild(var8);
        return var8;
    }

    /**
     * Sets the models various rotation angles then renders the model.
     */
    public void render(Entity par1Entity, float par2, float par3, float par4, float par5, float par6, float par7)
    {
        if (this.poseSource != null)
        {
            KirCompat.copyBipedPose(this.poseSource, this);
        }

        super.render(par1Entity, par2, par3, par4, par5, par6, par7);

        if (this.poseSource != null)
        {
            // RenderPlayer attaches the held item and head items to its own model's arm and head, drawn
            // after this: give that model the pose just drawn, or those items stay where it was last posed.
            KirCompat.copyBipedAngles(this, this.poseSource);
        }
    }

    /** Draws the right arm (the first-person hand). */
    public void renderRightArm(float scale)
    {
        this.bipedRightArm.render(scale);
    }
}
