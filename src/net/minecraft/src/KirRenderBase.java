package net.minecraft.src;

/**
 * An entity renderer. From 1.6 a renderer must name its entity's texture (getEntityTexture); Kirmod's renderers pass
 * drawing on to others, which bind their own. Before 1.6 nothing is added. From 1.8 a renderer is made with the
 * render manager, which this passes on.
 */
public abstract class KirRenderBase extends Render
{
//#if MC >= 1.8
    protected KirRenderBase()
    {
        super(KirCompat.renderManager());
    }

//#endif
//#if MC >= 1.6
    protected ResourceLocation getEntityTexture(Entity par1Entity)
    {
        return null;
    }
//#endif
}
