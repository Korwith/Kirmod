package net.minecraft.src;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Heart Color: draws the HUD's red hearts in another color. Only the look changes.
 *
 * The red pixels of the heart cells of the icons texture (as the texture pack has it) are given the color's hue,
 * keeping their shading; the outline, the highlight and the poison, wither and absorption hearts stay as they are.
 * KirHud draws the red hearts from a copy of the icons texture with those cells recolored, made again when the
 * color, the texture or the texture pack changes.
 *
 * The settings screen shows a dropdown under the row with a heart of each color, like Global Grass Color;
 * clicking one picks it.
 */
public class KirModuleHeartColor extends KirModule
{
    private static final String[] VALUES = new String[] {"Red", "Blue", "Green", "Pink", "Purple", "Orange", "Black", "White"};

    /**
     * Each value's color for a red pixel of hue 0: the hue it gets, what its saturation is multiplied by, and what its
     * brightness is multiplied by and then raised by. Red (0) is the texture as it is.
     */
    private static final float[][] COLORS = new float[][] {
        null,
        {0.61F, 1.0F, 1.0F, 0.0F},
        {0.33F, 1.0F, 0.85F, 0.0F},
        {0.92F, 0.5F, 1.0F, 0.1F},
        {0.78F, 0.9F, 0.95F, 0.0F},
        {0.08F, 1.0F, 1.0F, 0.05F},
        {0.0F, 0.0F, 0.3F, 0.0F},
        {0.0F, 0.0F, 0.3F, 0.7F}
    };

    /** The red heart cells, in 256ths of the texture: full and half, then the same flashing (after damage). */
    private static final int[] RED_HEARTS = new int[] {52, 61, 70, 79};

    /** The empty heart behind each heart, which the preview draws first. */
    private static final int HEART_CONTAINER = 16;

    private static final int CELL = 9;
    private static final int TILE = 18;
    private static final int TILE_GAP = 2;
    private static final int PREVIEW_PAD = 4;
    private static final int PREVIEW_LINE_H = 12;

    /** The HUD's recolored copy of the icons texture, and what it was made from. */
    private int recolored;
    private int recoloredSource = -1;
    private int recoloredValue = -1;
    private Object recoloredPack;

    /**
     * The preview's texture: a row per value, each the empty heart and the full one (as KirModuleHardcoreHearts
     * shows them), and what it was made from.
     */
    private int previewTexture;
    private int previewWidth;
    private int previewHeight;
    private int previewCell;
    private int previewSource = -1;
    private int previewRow = -1;
    private Object previewPack;

    public KirModuleHeartColor()
    {
        super("heartColor", "Heart Color", "Hearts", 0, "heartcolor", "hearts");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Draws the red hearts of your health bar in another color. Only the look changes.",
            describeValue("Red", "vanilla hearts, as your texture pack has them."),
            describeValue("A color", "the hearts take that color, keeping their shading. Poison, wither and absorption hearts keep theirs."),
            note("Click the arrow at the left of the row for a heart of each color; click one to pick it.")
        };
    }

    /** Whether a heart cell (its u in the icons texture) is one of the red hearts. */
    static boolean isRedHeart(int u)
    {
        for (int var1 = 0; var1 < RED_HEARTS.length; ++var1)
        {
            if (RED_HEARTS[var1] == u)
            {
                return true;
            }
        }

        return false;
    }

    /**
     * The GL texture of a copy of the icons texture source, which is bound, with the red hearts in this module's
     * color; 0 if it can't be made.
     */
    int recoloredIcons(int source)
    {
        Minecraft var2 = ModLoader.getMinecraftInstance();
        Object var3 = KirCompat.selectedPack(var2);
        int var4 = this.getValue();

        // Also when making it failed: it is only tried again once something changes.
        if (source == this.recoloredSource && var4 == this.recoloredValue && equal(var3, this.recoloredPack))
        {
            return this.recolored;
        }

        this.recoloredSource = source;
        this.recoloredValue = var4;
        this.recoloredPack = var3;

        if (this.recolored > 0)
        {
            KirCompat.deleteTexture(var2, this.recolored);
            this.recolored = 0;
        }

        BufferedImage var5 = readBoundTexture();

        if (var5 == null)
        {
            return 0;
        }

        int var6 = var5.getWidth() / 256;
        int var7 = Math.max(1, var6);
//#if MC < b1.0
        int[] var8 = new int[] {0};
//#else
        int[] var8 = new int[] {0, KirModuleHardcoreHearts.HARDCORE_ROW};
//#endif

        for (int var9 = 0; var9 < var8.length; ++var9)
        {
            for (int var10 = 0; var10 < RED_HEARTS.length; ++var10)
            {
                recolorArea(var5, RED_HEARTS[var10] * var5.getWidth() / 256, var8[var9] * var5.getHeight() / 256, CELL * var7, CELL * var7, var4);
            }
        }

        this.recolored = newTexture(var2, var5, source);
        return this.recolored;
    }

    /**
     * A new GL texture of image, binding back the texture that was bound (the GL one, and the engine's idea of it).
     * XP Bar Color uses it too.
     */
    static int newTexture(Minecraft mc, BufferedImage image, int bound)
    {
        try
        {
            return KirCompat.newTexture(mc, image);
        }
        catch (Throwable var4)
        {
            KirUtil.log("Could not make a recolored copy of the icons texture", var4);
            return 0;
        }
        finally
        {
            KirCompat.bindTexture(mc, bound);
        }
    }

    static boolean equal(Object a, Object b)
    {
        return a == null ? b == null : a.equals(b);
    }

    /** The bound GL texture's pixels, or null if they can't be read. XP Bar Color uses it too. */
    static BufferedImage readBoundTexture()
    {
        try
        {
            IntBuffer var0 = BufferUtils.createIntBuffer(16);
            GL11.glGetTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH, var0);
            int var1 = var0.get(0);
            var0.clear();
            GL11.glGetTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT, var0);
            int var2 = var0.get(0);

            if (var1 < 16 || var2 < 16 || var1 > 8192 || var2 > 8192)
            {
                return null;
            }

            ByteBuffer var3 = BufferUtils.createByteBuffer(var1 * var2 * 4);
            // Fully qualified: on 1.8 GL11 is Kirmod's KirGL, which has no glGetTexImage (it reads, so no cached state goes stale).
            org.lwjgl.opengl.GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, var3);
            BufferedImage var4 = new BufferedImage(var1, var2, BufferedImage.TYPE_INT_ARGB);
            int[] var5 = new int[var1 * var2];

            for (int var6 = 0; var6 < var5.length; ++var6)
            {
                int var7 = var3.get() & 255;
                int var8 = var3.get() & 255;
                int var9 = var3.get() & 255;
                int var10 = var3.get() & 255;
                var5[var6] = var10 << 24 | var7 << 16 | var8 << 8 | var9;
            }

            var4.setRGB(0, 0, var1, var2, var5, 0, var1);
            return var4;
        }
        catch (Throwable var11)
        {
            KirUtil.log("Could not read the icons texture", var11);
            return null;
        }
    }

    /** Gives the red pixels of an area of image the color of value. */
    private static void recolorArea(BufferedImage image, int x, int y, int width, int height, int value)
    {
        width = Math.min(width, image.getWidth() - x);
        height = Math.min(height, image.getHeight() - y);

        for (int var5 = 0; var5 < height; ++var5)
        {
            for (int var6 = 0; var6 < width; ++var6)
            {
                image.setRGB(x + var6, y + var5, recolor(image.getRGB(x + var6, y + var5), value));
            }
        }
    }

    /** A pixel (ARGB) in the color of value if it is red, otherwise as it is. */
    static int recolor(int argb, int value)
    {
        float[] var2 = value > 0 && value < COLORS.length ? COLORS[value] : null;

        if (var2 == null || (argb >>> 24) == 0)
        {
            return argb;
        }

        float[] var3 = Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, (float[])null);

        // Red, of any shade: the heart itself, not its outline, highlight or the white of a flashing heart.
        if (var3[1] < 0.25F || var3[0] > 0.1F && var3[0] < 0.9F)
        {
            return argb;
        }

        float var4 = Math.min(1.0F, var3[1] * var2[1]);
        float var5 = Math.min(1.0F, var3[2] * var2[2] + var2[3]);
        return argb & 0xFF000000 | Color.HSBtoRGB(var2[0], var4, var5) & 0xFFFFFF;
    }

    public int getPreviewHeight(int width)
    {
        int var2 = this.getTilesPerRow(width);
        int var3 = (VALUES.length + var2 - 1) / var2;
        return PREVIEW_PAD + PREVIEW_LINE_H + var3 * (TILE + TILE_GAP) - TILE_GAP + PREVIEW_PAD;
    }

    private int getTilesPerRow(int width)
    {
        return Math.max(1, (width - 2 * PREVIEW_PAD + TILE_GAP) / (TILE + TILE_GAP));
    }

    /** The value whose tile is at mouseX, mouseY, or -1. */
    private int getTileAt(int left, int y, int right, int mouseX, int mouseY)
    {
        int var6 = this.getTilesPerRow(right - left);
        int var7 = mouseX - left - PREVIEW_PAD;
        int var8 = mouseY - y - PREVIEW_PAD - PREVIEW_LINE_H;

        if (var7 < 0 || var8 < 0 || var7 % (TILE + TILE_GAP) >= TILE || var8 % (TILE + TILE_GAP) >= TILE)
        {
            return -1;
        }

        int var9 = var7 / (TILE + TILE_GAP);
        int var10 = var8 / (TILE + TILE_GAP) * var6 + var9;
        return var9 < var6 && var10 < VALUES.length ? var10 : -1;
    }

    /**
     * Makes the preview's texture again if the icons texture, the pack or the heart row (hardcore or not) changed:
     * for each value, the empty heart and the full heart side by side. Returns whether there is one.
     */
    private boolean updatePreviewTexture(Minecraft mc)
    {
        if (!KirCompat.texturesReady(mc))
        {
            return false;
        }

        int var2 = KirCompat.textureId(mc, KirCompat.ICONS_TEXTURE);
//#if MC < b1.0
        int var3 = 0;
//#else
        int var3 = mod_Kirmod.HARDCORE_HEARTS.isEnabled() && mod_Kirmod.HARDCORE_HEARTS.isAvailable() && mod_Kirmod.HARDCORE_HEARTS.getValue() != 0 ? KirModuleHardcoreHearts.HARDCORE_ROW : 0;
//#endif
        Object var4 = KirCompat.selectedPack(mc);

        if (var2 == this.previewSource && var3 == this.previewRow && equal(var4, this.previewPack))
        {
            return this.previewTexture > 0;
        }

        this.previewSource = var2;
        this.previewRow = var3;
        this.previewPack = var4;

        if (this.previewTexture > 0)
        {
            KirCompat.deleteTexture(mc, this.previewTexture);
            this.previewTexture = 0;
        }

        int var5 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var2);
        BufferedImage var6 = readBoundTexture();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var5);

        if (var6 == null)
        {
            return false;
        }

        int var7 = CELL * Math.max(1, var6.getWidth() / 256);
        int var8 = var3 * var6.getHeight() / 256;
        int var9 = powerOfTwo(2 * var7);
        int var10 = powerOfTwo(VALUES.length * var7);
        BufferedImage var11 = new BufferedImage(var9, var10, BufferedImage.TYPE_INT_ARGB);
        int var12 = HEART_CONTAINER * var6.getWidth() / 256;
        int var13 = RED_HEARTS[0] * var6.getWidth() / 256;

        for (int var14 = 0; var14 < VALUES.length; ++var14)
        {
            for (int var15 = 0; var15 < var7; ++var15)
            {
                for (int var16 = 0; var16 < var7; ++var16)
                {
                    if (var12 + var16 < var6.getWidth() && var13 + var16 < var6.getWidth() && var8 + var15 < var6.getHeight())
                    {
                        var11.setRGB(var16, var14 * var7 + var15, var6.getRGB(var12 + var16, var8 + var15));
                        var11.setRGB(var7 + var16, var14 * var7 + var15, recolor(var6.getRGB(var13 + var16, var8 + var15), var14));
                    }
                }
            }
        }

        this.previewTexture = newTexture(mc, var11, var5);
        this.previewWidth = var9;
        this.previewHeight = var10;
        this.previewCell = var7;
        return this.previewTexture > 0;
    }

    static int powerOfTwo(int n)
    {
        int var1;

        for (var1 = 1; var1 < n; var1 <<= 1)
        {
            ;
        }

        return var1;
    }

    public void drawPreview(Minecraft mc, int left, int y, int right, int mouseX, int mouseY)
    {
        int var7 = this.getTileAt(left, y, right, mouseX, mouseY);
        int var8 = var7 >= 0 ? var7 : this.getValue();
        String var9 = var8 == 0 ? "Red §7(vanilla)" : VALUES[var8];
        mc.fontRenderer.drawString(KirCompat.trimToWidth(mc.fontRenderer, (var7 >= 0 ? "§e" : "§f") + var9, right - left - 2 * PREVIEW_PAD), left + PREVIEW_PAD, y + PREVIEW_PAD + 1, 0xFFFFFF);

        if (!this.updatePreviewTexture(mc))
        {
            return;
        }

        int var10 = this.getTilesPerRow(right - left);

        for (int var11 = 0; var11 < VALUES.length; ++var11)
        {
            int var12 = left + PREVIEW_PAD + var11 % var10 * (TILE + TILE_GAP);
            int var13 = y + PREVIEW_PAD + PREVIEW_LINE_H + var11 / var10 * (TILE + TILE_GAP);

            if (var11 == this.getValue())
            {
                KirCompat.drawRect(var12 - 1, var13 - 1, var12 + TILE + 1, var13 + TILE + 1, 0xFF94E4D3);
            }
            else if (var11 == var7)
            {
                KirCompat.drawRect(var12 - 1, var13 - 1, var12 + TILE + 1, var13 + TILE + 1, 0xFFFFFFFF);
            }

            KirCompat.drawRect(var12, var13, var12 + TILE, var13 + TILE, 0xFF000000);
            int var14 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.previewTexture);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            this.drawCell(var12, var13, 0, var11);
            this.drawCell(var12, var13, 1, var11);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, var14);
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Draws a cell of the preview texture (column 0: empty heart, 1: the value's heart) over a whole tile. */
    private void drawCell(int x, int y, int column, int row)
    {
        float var5 = (float)(column * this.previewCell) / (float)this.previewWidth;
        float var6 = (float)(row * this.previewCell) / (float)this.previewHeight;
        float var7 = var5 + (float)this.previewCell / (float)this.previewWidth;
        float var8 = var6 + (float)this.previewCell / (float)this.previewHeight;
        Tessellator var9 = Tessellator.instance;
        var9.startDrawingQuads();
        var9.addVertexWithUV((double)x, (double)(y + TILE), 0.0D, (double)var5, (double)var8);
        var9.addVertexWithUV((double)(x + TILE), (double)(y + TILE), 0.0D, (double)var7, (double)var8);
        var9.addVertexWithUV((double)(x + TILE), (double)y, 0.0D, (double)var7, (double)var6);
        var9.addVertexWithUV((double)x, (double)y, 0.0D, (double)var5, (double)var6);
        var9.draw();
    }

    public boolean previewClicked(int left, int y, int right, int mouseX, int mouseY, int button)
    {
        int var7 = this.getTileAt(left, y, right, mouseX, mouseY);

        if (var7 < 0 || button != 0 || var7 == this.getValue())
        {
            return false;
        }

        this.setValue(var7);
        return true;
    }
}
