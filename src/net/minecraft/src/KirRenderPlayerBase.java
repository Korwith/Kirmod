package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * RenderPlayer with its first-person arm under the same name in every version: a
 * subclass overrides renderArm and calls vanillaRenderArm for vanilla's arm.
 */
public class KirRenderPlayerBase extends RenderPlayer
{
    /** Draws the player's arm in first person. */
    protected void renderArm(EntityPlayer player)
    {
        this.vanillaRenderArm(player);
    }

    protected final void vanillaRenderArm(EntityPlayer player)
    {
//#if MC < 1.4
        super.drawFirstPersonHand();
//#elif MC < 1.5
        super.func_82441_a(player);
//#else
        super.renderFirstPersonArm(player);
//#endif
    }

//#if MC < 1.4
    public void drawFirstPersonHand()
//#elif MC < 1.5
    public void func_82441_a(EntityPlayer par1EntityPlayer)
//#else
    public void renderFirstPersonArm(EntityPlayer par1EntityPlayer)
//#endif
    {
//#if MC < 1.4
        Minecraft var1 = ModLoader.getMinecraftInstance();
        this.renderArm(var1 != null ? var1.thePlayer : null);
//#else
        this.renderArm(par1EntityPlayer);
//#endif
    }
}
