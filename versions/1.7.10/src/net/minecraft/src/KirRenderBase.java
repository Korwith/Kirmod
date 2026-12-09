package net.minecraft.src;

/**
 * An entity renderer (Minecraft 1.7.10 copy). From 1.6 a renderer must name its entity's texture (getEntityTexture);
 * Kirmod's renderers pass drawing on to others, which bind their own.
 */
public abstract class KirRenderBase extends Render
{
    protected ResourceLocation getEntityTexture(Entity par1Entity)
    {
        return null;
    }
}
