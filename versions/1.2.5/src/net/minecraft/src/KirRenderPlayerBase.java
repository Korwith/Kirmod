package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * RenderPlayer with its first-person arm under the same name in every version (Minecraft 1.3.2 copy): a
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
        super.drawFirstPersonHand();
    }

    public void drawFirstPersonHand()
    {
        Minecraft var1 = ModLoader.getMinecraftInstance();
        this.renderArm(var1 != null ? var1.thePlayer : null);
    }
}
