package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * RenderGlobal with its block outline under the same name in every version (copy for the versions before 1.2, whose
 * RenderGlobal.clipRenderersByFrustum is spelled clipRenderersByFrustrum: bridged below): a subclass
 * overrides drawBlockSelection and calls vanillaDrawBlockSelection for vanilla's outline. drawSelectionBox takes the
 * held item until 1.6.
 */
public class KirRenderGlobalBase extends RenderGlobal
{
    private ItemStack selectionItem;

    public KirRenderGlobalBase(Minecraft par1Minecraft)
    {
        super(par1Minecraft, par1Minecraft.renderEngine);
    }

    /** Draws the outline of the block (or entity) the player looks at; pass 0 is the outline. */
    protected void drawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
        this.vanillaDrawBlockSelection(player, target, pass, partialTicks);
    }

    protected final void vanillaDrawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
        super.drawSelectionBox(player, target, pass, this.selectionItem, partialTicks);
    }

    public void drawSelectionBox(EntityPlayer par1EntityPlayer, MovingObjectPosition par2MovingObjectPosition, int par3, ItemStack par4ItemStack, float par5)
    {
        this.selectionItem = par4ItemStack;
        this.drawBlockSelection(par1EntityPlayer, par2MovingObjectPosition, par3, par5);
    }

    /** RenderGlobal.updateRenderers: rebuilds the chunks that need it, nearest the viewer (the view entity) first. */
    protected boolean kirUpdateRenderers(Entity viewer, boolean all)
    {
        return this.vanillaUpdateRenderers(viewer, all);
    }

    protected final boolean vanillaUpdateRenderers(Entity viewer, boolean all)
    {
        return super.updateRenderers((EntityLiving)viewer, all);
    }

    public boolean updateRenderers(EntityLiving par1, boolean par2)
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
        return super.sortAndRender((EntityLiving)viewer, pass, partialTicks);
    }

    public int sortAndRender(EntityLiving par1, int par2, double par3)
    {
        return this.kirSortAndRender(par1, par2, par3);
    }

    /** RenderGlobal.renderEntities: entities and tile entities; viewer is the camera position (a Vec3) until 1.7, only passed on. */
    protected void kirRenderEntities(Object viewer, ICamera camera, float partialTicks)
    {
        this.vanillaRenderEntities(viewer, camera, partialTicks);
    }

    protected final void vanillaRenderEntities(Object viewer, ICamera camera, float partialTicks)
    {
        super.renderEntities((Vec3)viewer, camera, partialTicks);
    }

    public void renderEntities(Vec3 par1, ICamera par2, float par3)
    {
        this.kirRenderEntities(par1, par2, par3);
    }

    /** RenderGlobal.clipRenderersByFrustrum (clipRenderersByFrustum from 1.2), which the game calls: passed to the 1.2 name. */
    public void clipRenderersByFrustrum(ICamera par1ICamera, float par2)
    {
        this.clipRenderersByFrustum(par1ICamera, par2);
    }

    /** What a subclass overrides, under the 1.2 name; vanilla's frustum clipping. */
    public void clipRenderersByFrustum(ICamera par1ICamera, float par2)
    {
        super.clipRenderersByFrustrum(par1ICamera, par2);
    }
}
