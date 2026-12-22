package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * F3 + G (KirF3Keybinds.showChunkBorders): the chunk borders of modern Minecraft. Around the chunk the player is in:
 * yellow lines every 2 blocks on its walls, blue ones at its corners and at each 16-block section's bottom, and red
 * lines at the corners of the chunks around it. Drawn after the entities (KirRenderGlobal), hidden behind blocks.
 */
public class KirChunkBorderRenderer
{
//#if MC < 1.2
    private static final int HEIGHT = 128;
//#else
    private static final int HEIGHT = 256;
//#endif

    public static void render(Minecraft mc, float partialTicks)
    {
        if (!KirF3Keybinds.showChunkBorders() || mc.thePlayer == null || mc.theWorld == null)
        {
            return;
        }

        EntityPlayer var2 = mc.thePlayer;
        double var3 = var2.lastTickPosX + (var2.posX - var2.lastTickPosX) * (double)partialTicks;
        double var5 = var2.lastTickPosY + (var2.posY - var2.lastTickPosY) * (double)partialTicks;
        double var7 = var2.lastTickPosZ + (var2.posZ - var2.lastTickPosZ) * (double)partialTicks;
        // The chunk's north-west corner, relative to the camera.
        double var9 = (double)(MathHelper.floor_double(var2.posX) >> 4 << 4) - var3;
        double var11 = -var5;
        double var13 = (double)(MathHelper.floor_double(var2.posZ) >> 4 << 4) - var7;

        boolean var15 = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean var16 = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean var17 = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean var18 = GL11.glIsEnabled(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        // Full brightness from the lightmap, which may still be on.
        KirCompat.setLightmapCoords(240.0F, 240.0F);

        Tessellator var19 = Tessellator.instance;

        // The neighbouring chunks' corners.
        GL11.glLineWidth(1.0F);
        var19.startDrawing(GL11.GL_LINES);
        var19.setColorRGBA(255, 0, 0, 255);

        for (int var20 = -16; var20 <= 32; var20 += 16)
        {
            for (int var21 = -16; var21 <= 32; var21 += 16)
            {
                if (var20 == -16 || var20 == 32 || var21 == -16 || var21 == 32)
                {
                    vertical(var19, var9 + (double)var20, var11, var13 + (double)var21);
                }
            }
        }

        var19.draw();

        // The chunk's walls: a line every 2 blocks across and up.
        var19.startDrawing(GL11.GL_LINES);
        var19.setColorRGBA(255, 255, 0, 255);

        for (int var22 = 2; var22 < 16; var22 += 2)
        {
            vertical(var19, var9 + (double)var22, var11, var13);
            vertical(var19, var9 + (double)var22, var11, var13 + 16.0D);
            vertical(var19, var9, var11, var13 + (double)var22);
            vertical(var19, var9 + 16.0D, var11, var13 + (double)var22);
        }

        for (int var23 = 2; var23 < HEIGHT; var23 += 2)
        {
            if (var23 % 16 != 0)
            {
                ring(var19, var9, var11 + (double)var23, var13);
            }
        }

        var19.draw();

        // The chunk's corners and the 16-block sections.
        GL11.glLineWidth(2.0F);
        var19.startDrawing(GL11.GL_LINES);
        var19.setColorRGBA(63, 63, 255, 255);
        vertical(var19, var9, var11, var13);
        vertical(var19, var9 + 16.0D, var11, var13);
        vertical(var19, var9, var11, var13 + 16.0D);
        vertical(var19, var9 + 16.0D, var11, var13 + 16.0D);

        for (int var24 = 0; var24 <= HEIGHT; var24 += 16)
        {
            ring(var19, var9, var11 + (double)var24, var13);
        }

        var19.draw();

        GL11.glLineWidth(1.0F);
        GL11.glDepthMask(true);
        restore(GL11.GL_TEXTURE_2D, var15);
        restore(GL11.GL_LIGHTING, var16);
        restore(GL11.GL_BLEND, var17);
        restore(GL11.GL_FOG, var18);
    }

    private static void vertical(Tessellator tess, double x, double y, double z)
    {
        tess.addVertex(x, y, z);
        tess.addVertex(x, y + (double)HEIGHT, z);
    }

    /** The four sides of the chunk at one height. */
    private static void ring(Tessellator tess, double x, double y, double z)
    {
        tess.addVertex(x, y, z);
        tess.addVertex(x + 16.0D, y, z);
        tess.addVertex(x + 16.0D, y, z);
        tess.addVertex(x + 16.0D, y, z + 16.0D);
        tess.addVertex(x + 16.0D, y, z + 16.0D);
        tess.addVertex(x, y, z + 16.0D);
        tess.addVertex(x, y, z + 16.0D);
        tess.addVertex(x, y, z);
    }

    private static void restore(int cap, boolean on)
    {
        if (on)
        {
            GL11.glEnable(cap);
        }
        else
        {
            GL11.glDisable(cap);
        }
    }
}
