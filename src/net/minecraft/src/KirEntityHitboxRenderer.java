package net.minecraft.src;

import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Draws entity bounding boxes and eye-level lines when F3+B is active (KirF3Keybinds.showEntityHitboxes).
 * Each entity gets a white wireframe box around its bounding box and a red line showing its look direction.
 *
 * Called from KirRenderGlobal after entities are rendered.
 */
public class KirEntityHitboxRenderer
{
    public static void render(Minecraft mc, float partialTicks)
    {
        if (!KirF3Keybinds.showEntityHitboxes() || mc.thePlayer == null || mc.theWorld == null)
        {
            return;
        }

        double var2 = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * (double)partialTicks;
        double var4 = mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * (double)partialTicks;
        double var6 = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * (double)partialTicks;

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glLineWidth(1.0F);

//#if MC < b1.0
        List var8 = mc.theWorld.field_1012_M;
//#else
        List var8 = mc.theWorld.loadedEntityList;
//#endif

        for (int var9 = 0; var9 < var8.size(); ++var9)
        {
            Entity var10 = (Entity)var8.get(var9);
            double var11 = var10.lastTickPosX + (var10.posX - var10.lastTickPosX) * (double)partialTicks - var2;
            double var13 = var10.lastTickPosY + (var10.posY - var10.lastTickPosY) * (double)partialTicks - var4;
            double var15 = var10.lastTickPosZ + (var10.posZ - var10.lastTickPosZ) * (double)partialTicks - var6;

            AxisAlignedBB var17 = var10.boundingBox;

            if (var17 == null)
            {
                continue;
            }

            double var18 = var17.minX - var10.posX + var11;
            double var20 = var17.minY - var10.posY + var13;
            double var22 = var17.minZ - var10.posZ + var15;
            double var24 = var17.maxX - var10.posX + var11;
            double var26 = var17.maxY - var10.posY + var13;
            double var28 = var17.maxZ - var10.posZ + var15;

            drawWireBox(var18, var20, var22, var24, var26, var28, 1.0F, 1.0F, 1.0F, 1.0F);

            // Eye level line (red).
            float var30 = var10.height * 0.85F;
            Tessellator var31 = Tessellator.instance;
            var31.startDrawing(GL11.GL_LINES);
            var31.setColorRGBA_F(1.0F, 0.0F, 0.0F, 1.0F);
            var31.addVertex(var18, var13 + (double)var30, var22);
            var31.addVertex(var24, var13 + (double)var30, var22);
            var31.addVertex(var24, var13 + (double)var30, var22);
            var31.addVertex(var24, var13 + (double)var30, var28);
            var31.addVertex(var24, var13 + (double)var30, var28);
            var31.addVertex(var18, var13 + (double)var30, var28);
            var31.addVertex(var18, var13 + (double)var30, var28);
            var31.addVertex(var18, var13 + (double)var30, var22);
            var31.draw();

            // Look direction line (blue).
            float var32 = var10.rotationYaw * 0.017453292F;
            float var33 = var10.rotationPitch * 0.017453292F;
            double var34 = (double)(-MathHelper.sin(var32) * MathHelper.cos(var33)) * 2.0D;
            double var36 = (double)(-MathHelper.sin(var33)) * 2.0D;
            double var38 = (double)(MathHelper.cos(var32) * MathHelper.cos(var33)) * 2.0D;
            var31.startDrawing(GL11.GL_LINES);
            var31.setColorRGBA(0, 0, 255, 255);
            var31.addVertex(var11, var13 + (double)var30, var15);
            var31.addVertex(var11 + var34, var13 + (double)var30 + var36, var15 + var38);
            var31.draw();
        }

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LIGHTING);
    }

    private static void drawWireBox(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a)
    {
        Tessellator var14 = Tessellator.instance;
        var14.startDrawing(GL11.GL_LINES);
        var14.setColorRGBA_F(r, g, b, a);

        // Bottom face.
        var14.addVertex(x1, y1, z1);
        var14.addVertex(x2, y1, z1);
        var14.addVertex(x2, y1, z1);
        var14.addVertex(x2, y1, z2);
        var14.addVertex(x2, y1, z2);
        var14.addVertex(x1, y1, z2);
        var14.addVertex(x1, y1, z2);
        var14.addVertex(x1, y1, z1);

        // Top face.
        var14.addVertex(x1, y2, z1);
        var14.addVertex(x2, y2, z1);
        var14.addVertex(x2, y2, z1);
        var14.addVertex(x2, y2, z2);
        var14.addVertex(x2, y2, z2);
        var14.addVertex(x1, y2, z2);
        var14.addVertex(x1, y2, z2);
        var14.addVertex(x1, y2, z1);

        // Verticals.
        var14.addVertex(x1, y1, z1);
        var14.addVertex(x1, y2, z1);
        var14.addVertex(x2, y1, z1);
        var14.addVertex(x2, y2, z1);
        var14.addVertex(x2, y1, z2);
        var14.addVertex(x2, y2, z2);
        var14.addVertex(x1, y1, z2);
        var14.addVertex(x1, y2, z2);

        var14.draw();
    }
}
