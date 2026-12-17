//#if MC < 1.8
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * RenderGlobal with its block outline under the same name in every version: a subclass overrides drawBlockSelection
 * and calls vanillaDrawBlockSelection for vanilla's outline. Before 1.2.4 RenderGlobal.clipRenderersByFrustum is spelled
 * clipRenderersByFrustrum: bridged below.
 */
public class KirRenderGlobalBase extends RenderGlobal
{
//#if MC < 1.6
    private ItemStack selectionItem;

//#endif
    public KirRenderGlobalBase(Minecraft par1Minecraft)
    {
//#if MC < 1.6
        super(par1Minecraft, par1Minecraft.renderEngine);
//#else
        super(par1Minecraft);
//#endif
    }

    /** Draws the outline of the block (or entity) the player looks at; pass 0 is the outline. */
    protected void drawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
        this.vanillaDrawBlockSelection(player, target, pass, partialTicks);
    }

    protected final void vanillaDrawBlockSelection(EntityPlayer player, MovingObjectPosition target, int pass, float partialTicks)
    {
//#if MC < 1.6
        super.drawSelectionBox(player, target, pass, this.selectionItem, partialTicks);
//#else
        super.drawSelectionBox(player, target, pass, partialTicks);
//#endif
    }

//#if MC < 1.6
    public void drawSelectionBox(EntityPlayer par1EntityPlayer, MovingObjectPosition par2MovingObjectPosition, int par3, ItemStack par4ItemStack, float par5)
//#else
    public void drawSelectionBox(EntityPlayer par1EntityPlayer, MovingObjectPosition par2MovingObjectPosition, int par3, float par4)
//#endif
    {
//#if MC < 1.6
        this.selectionItem = par4ItemStack;
        this.drawBlockSelection(par1EntityPlayer, par2MovingObjectPosition, par3, par5);
//#else
        this.drawBlockSelection(par1EntityPlayer, par2MovingObjectPosition, par3, par4);
//#endif
    }

    /** RenderGlobal.updateRenderers: rebuilds the chunks that need it, nearest the viewer (the view entity) first. */
    protected boolean kirUpdateRenderers(Entity viewer, boolean all)
    {
        return this.vanillaUpdateRenderers(viewer, all);
    }

    protected final boolean vanillaUpdateRenderers(Entity viewer, boolean all)
    {
//#if MC < b1.0
        return super.updateRenderers((EntityPlayer)viewer, all);
//#elif MC < 1.6
        return super.updateRenderers((EntityLiving)viewer, all);
//#else
        return super.updateRenderers((EntityLivingBase)viewer, all);
//#endif
    }

//#if MC < b1.0
    public boolean updateRenderers(EntityPlayer par1, boolean par2)
//#elif MC < 1.6
    public boolean updateRenderers(EntityLiving par1, boolean par2)
//#else
    public boolean updateRenderers(EntityLivingBase par1, boolean par2)
//#endif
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
//#if MC < b1.0
        return super.sortAndRender((EntityPlayer)viewer, pass, partialTicks);
//#elif MC < 1.6
        return super.sortAndRender((EntityLiving)viewer, pass, partialTicks);
//#else
        return super.sortAndRender((EntityLivingBase)viewer, pass, partialTicks);
//#endif
    }

//#if MC < b1.0
    public int sortAndRender(EntityPlayer par1, int par2, double par3)
//#elif MC < 1.6
    public int sortAndRender(EntityLiving par1, int par2, double par3)
//#else
    public int sortAndRender(EntityLivingBase par1, int par2, double par3)
//#endif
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
//#if MC < 1.7
        super.renderEntities((Vec3)viewer, camera, partialTicks);
//#else
        super.renderEntities((EntityLivingBase)viewer, camera, partialTicks);
//#endif
    }

//#if MC < 1.7
    public void renderEntities(Vec3 par1, ICamera par2, float par3)
//#else
    public void renderEntities(EntityLivingBase par1, ICamera par2, float par3)
//#endif
    {
        this.kirRenderEntities(par1, par2, par3);
    }
//#if MC < 1.2.4

    /** RenderGlobal.clipRenderersByFrustrum (clipRenderersByFrustum from 1.2.4), which the game calls: passed to the 1.2.4 name. */
    public void clipRenderersByFrustrum(ICamera par1ICamera, float par2)
    {
        this.clipRenderersByFrustum(par1ICamera, par2);
    }

    /** What a subclass overrides, under the 1.2.4 name; vanilla's frustum clipping. */
    public void clipRenderersByFrustum(ICamera par1ICamera, float par2)
    {
        super.clipRenderersByFrustrum(par1ICamera, par2);
    }
//#endif
}
//#endif
