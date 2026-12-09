package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * RenderGlobal with its block outline under the same name in every version (Minecraft 1.7.10 copy): a subclass
 * overrides drawBlockSelection and calls vanillaDrawBlockSelection for vanilla's outline.
 */
public class KirRenderGlobalBase extends RenderGlobal
{
    public KirRenderGlobalBase(Minecraft par1Minecraft)
    {
        super(par1Minecraft);
    }

    /** Draws the outline of the block (or entity) the player looks at; pass 0 is the outline. */
    protected void drawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
        this.vanillaDrawBlockSelection(player, target, pass, partialTicks);
    }

    protected final void vanillaDrawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
        super.drawSelectionBox(player, target, pass, partialTicks);
    }

    public void drawSelectionBox(EntityPlayer par1EntityPlayer, MovingObjectPosition par2MovingObjectPosition, int par3, float par4)
    {
        this.drawBlockSelection(par1EntityPlayer, par2MovingObjectPosition, par3, par4);
    }

    /** RenderGlobal.updateRenderers: rebuilds the chunks that need it, nearest the viewer (the view entity) first. */
    protected boolean kirUpdateRenderers(Entity viewer, boolean all)
    {
        return this.vanillaUpdateRenderers(viewer, all);
    }

    protected final boolean vanillaUpdateRenderers(Entity viewer, boolean all)
    {
        return super.updateRenderers((EntityLivingBase)viewer, all);
    }

    public boolean updateRenderers(EntityLivingBase par1, boolean par2)
    {
        return this.kirUpdateRenderers(par1, par2);
    }

    /** RenderGlobal.sortAndRender: draws one pass of the chunks (0 solid, 1 translucent). */
    protected int kirSortAndRender(Entity viewer, int pass, double partialTicks)
    {
        return this.vanillaSortAndRender(viewer, pass, partialTicks);
    }

    protected final int vanillaSortAndRender(Entity viewer, int pass, double partialTicks)
    {
        return super.sortAndRender((EntityLivingBase)viewer, pass, partialTicks);
    }

    public int sortAndRender(EntityLivingBase par1, int par2, double par3)
    {
        return this.kirSortAndRender(par1, par2, par3);
    }

    /** RenderGlobal.renderEntities: entities and tile entities; viewer is the view entity from 1.7, only passed on. */
    protected void kirRenderEntities(Object viewer, ICamera camera, float partialTicks)
    {
        this.vanillaRenderEntities(viewer, camera, partialTicks);
    }

    protected final void vanillaRenderEntities(Object viewer, ICamera camera, float partialTicks)
    {
        super.renderEntities((EntityLivingBase)viewer, camera, partialTicks);
    }

    public void renderEntities(EntityLivingBase par1, ICamera par2, float par3)
    {
        this.kirRenderEntities(par1, par2, par3);
    }
}
