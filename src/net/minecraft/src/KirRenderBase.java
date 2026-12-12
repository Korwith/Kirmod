package net.minecraft.src;

/**
 * An entity renderer. From 1.6 a renderer must name its entity's texture (getEntityTexture); Kirmod's renderers pass
 * drawing on to others, which bind their own. Before 1.6 nothing is added.
 */
public abstract class KirRenderBase extends Render
{
//#if MC >= 1.6
    protected ResourceLocation getEntityTexture(Entity par1Entity)
    {
        return null;
    }
//#endif
}
