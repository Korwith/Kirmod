//#if MC < 1.8
package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Draws chunk borders when F3+G is active (KirF3Keybinds.showChunkBorders). The borders are vertical
 * lines at the edges of the 16x16 chunk the player stands in, from y=0 to y=256, in the colors modern
 * Minecraft uses: yellow for the chunk edges, blue for the 16-block lines along y, and red/green markers
 * at the chunk's south-west corner to show orientation.
 *
 * Called from mod_Kirmod's per-frame rendering, after the world is drawn and before the HUD.
 */
public class KirChunkBorderRenderer
{
    /** Draws the chunk borders around the player's current chunk. */
    public static void render(Minecraft mc, float partialTicks)
    {
        if (!KirF3Keybinds.showChunkBorders() || mc.thePlayer == null || mc.theWorld == null)
        {
            return;
        }

        double var2 = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * (double)partialTicks;
        double var4 = mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * (double)partialTicks;
        double var6 = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * (double)partialTicks;

        int var8 = ((int)Math.floor(mc.thePlayer.posX)) >> 4;
        int var9 = ((int)Math.floor(mc.thePlayer.posZ)) >> 4;

        double var10 = (double)(var8 << 4) - var2;
        double var12 = -var4;
        double var14 = (double)(var9 << 4) - var6;

        GL11.glPushMatrix();
        GL11.glTranslated(var10, var12, var14);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glLineWidth(1.5F);

        Tessellator var16 = Tessellator.instance;

        int var17 = 256;

        // Yellow vertical lines at the four chunk edges.
        var16.startDrawing(GL11.GL_LINES);
        var16.setColorRGBA(255, 255, 0, 160);

        for (int var18 = 0; var18 <= 16; ++var18)
        {
            // Lines along x edges (z = 0 and z = 16).
            var16.addVertex((double)var18, 0.0D, 0.0D);
            var16.addVertex((double)var18, (double)var17, 0.0D);
            var16.addVertex((double)var18, 0.0D, 16.0D);
            var16.addVertex((double)var18, (double)var17, 16.0D);

            // Lines along z edges (x = 0 and x = 16).
            var16.addVertex(0.0D, 0.0D, (double)var18);
            var16.addVertex(0.0D, (double)var17, (double)var18);
            var16.addVertex(16.0D, 0.0D, (double)var18);
            var16.addVertex(16.0D, (double)var17, (double)var18);
        }

        var16.draw();

        // Blue horizontal lines every 16 blocks along y.
        var16.startDrawing(GL11.GL_LINES);
        var16.setColorRGBA(0, 150, 255, 120);

        for (int var19 = 0; var19 <= var17; var19 += 16)
        {
            // Rectangle at this y level around the chunk.
            var16.addVertex(0.0D, (double)var19, 0.0D);
            var16.addVertex(16.0D, (double)var19, 0.0D);
            var16.addVertex(16.0D, (double)var19, 0.0D);
            var16.addVertex(16.0D, (double)var19, 16.0D);
            var16.addVertex(16.0D, (double)var19, 16.0D);
            var16.addVertex(0.0D, (double)var19, 16.0D);
            var16.addVertex(0.0D, (double)var19, 16.0D);
            var16.addVertex(0.0D, (double)var19, 0.0D);
        }

        var16.draw();

        // Corner markers: a thicker red line at x=0, green at z=0, to show orientation.
        GL11.glLineWidth(3.0F);

        // Red marker along the south edge (x axis) at z=0.
        var16.startDrawing(GL11.GL_LINES);
        var16.setColorRGBA(255, 0, 0, 200);
        var16.addVertex(0.0D, 0.0D, 0.0D);
        var16.addVertex(0.0D, (double)var17, 0.0D);
        var16.draw();

        // Green marker along the east edge (z axis) at x=0.
        var16.startDrawing(GL11.GL_LINES);
        var16.setColorRGBA(0, 255, 0, 200);
        var16.addVertex(0.0D, 0.0D, 0.0D);
        var16.addVertex(0.0D, 0.0D, 16.0D);
        var16.draw();

        GL11.glLineWidth(1.0F);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LIGHTING);

        GL11.glPopMatrix();
    }
}
//#endif
