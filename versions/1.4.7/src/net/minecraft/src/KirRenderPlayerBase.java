package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * RenderPlayer with its first-person arm under the same name in every version (Minecraft 1.4.7 copy): a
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
        super.func_82441_a(player);
    }

    public void func_82441_a(EntityPlayer par1EntityPlayer)
    {
        this.renderArm(par1EntityPlayer);
    }
}
