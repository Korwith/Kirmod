package net.minecraft.src;

import java.awt.Color;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * XP Bar Color: draws the HUD's green experience bar, and the level number above it, in another color, or in a
 * rainbow along it, scrolling or still. Only the look changes.
 *
 * Every version from 1.0 to 1.8.9 draws the bar as two strips of the icons texture with GuiIngame's own
 * drawTexturedModalRect: the empty bar (u = 0, v = 64, 182 x 5) and over it the filled part (u = 0, v = 69, as wide as
 * the experience, 5 high). KirHud draws that filled strip from a copy of the icons texture with the strip made
 * grey (each pixel's brightness, so the texture pack's shading stays), tinted with the color; a rainbow is the strip
 * drawn a pixel column at a time, each column its own hue. The copy is made again when the texture or the texture pack
 * changes. The level number is drawn again in the color over vanilla's green one, at the same place.
 *
 * The settings screen shows a dropdown under the row with a piece of bar in each color, like Heart Color; clicking one
 * picks it.
 */
public class KirModuleXpBarColor extends KirModule
{
    private static final String[] VALUES = new String[] {"Green", "Red", "Orange", "Yellow", "Aqua", "Blue", "Purple", "Pink", "White", "Rainbow", "Still Rainbow"};

    /** Each value's tint (RGB), multiplied into the grey strip. Green (0) is the texture as it is; the rainbows have none. */
    private static final int[] TINTS = new int[] {-1, 0xFF3B3B, 0xFF8C1A, 0xFFE81F, 0x2EE6FF, 0x3F6FFF, 0xA64DFF, 0xFF70C8, 0xFFFFFF, -1, -1};

    /** The level number's color for each value (vanilla's is 0x80FF20). */
    private static final int[] TEXT_COLORS = new int[] {0x80FF20, 0xFF5050, 0xFF9A30, 0xFFF040, 0x50EEFF, 0x6A8CFF, 0xB870FF, 0xFF88D2, 0xFFFFFF, -1, -1};

    public static final int RAINBOW = 9;
    public static final int STILL_RAINBOW = 10;

    /** Where the strips are in the icons texture (in 256ths of it). */
    public static final int EMPTY_V = 64;
    public static final int FILL_V = 69;
    public static final int BAR_WIDTH = 182;
    public static final int BAR_HEIGHT = 5;

    /** How long the rainbow takes to scroll by its whole length, and how many bar lengths one cycle of hues spans. */
    private static final long RAINBOW_PERIOD_MS = 3000L;

    /** The preview: a piece of bar this many texels long, drawn at twice the size, this much of it full. */
    private static final int PREVIEW_TEXELS = 22;
    private static final int PREVIEW_FILLED = 16;
    private static final int TILE_W = PREVIEW_TEXELS * 2 + 4;
    private static final int TILE_H = BAR_HEIGHT * 2 + 4;
    private static final int TILE_GAP = 2;
    private static final int PREVIEW_PAD = 4;
    private static final int PREVIEW_LINE_H = 12;

    /** The grey copy of the icons texture, and what it was made from. */
    private int grey;
    private int greySource = -1;
    private Object greyPack;

    public KirModuleXpBarColor()
    {
        super("xpBarColor", "XP Bar Color", "XP Bar", 0, "xpbarcolor", "xpbar");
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
            "Draws your experience bar and level number in another color. Only the look changes.",
            describeValue("Green", "the vanilla bar, as your texture pack has it."),
            describeValue("A color", "the bar takes that color, keeping its shading, and so does the level number."),
            describeValue("Rainbow", "every hue along the bar, scrolling; the level number cycles through them."),
            describeValue("Still Rainbow", "the same rainbow without the scrolling; the level number takes the color of the bar's middle."),
            note("Click the arrow at the left of the row for a piece of bar in each color; click one to pick it.")
        };
    }

    /** Whether a value colors each column of the bar its own hue. */
    static boolean isRainbow(int value)
    {
        return value == RAINBOW || value == STILL_RAINBOW;
    }

    /** The tint (RGB) of the filled strip at column x of the bar (0 at its left end), for the current value. */
    int tintAt(int x)
    {
        int var2 = this.getValue();

        if (isRainbow(var2))
        {
            return rainbow((float)x / (float)BAR_WIDTH, var2 == RAINBOW);
        }

        return var2 > 0 && var2 < TINTS.length ? TINTS[var2] : 0xFFFFFF;
    }

    /** The level number's color (RGB) for the current value. */
    int textColor()
    {
        int var1 = this.getValue();

        if (isRainbow(var1))
        {
            return rainbow(0.5F, var1 == RAINBOW);
        }

        return var1 >= 0 && var1 < TEXT_COLORS.length ? TEXT_COLORS[var1] : TEXT_COLORS[0];
    }

    /** The rainbow's color at a point along the bar (0 to 1), scrolling with the time or still. */
    private static int rainbow(float along, boolean scrolling)
    {
        float var2 = scrolling ? (float)(System.currentTimeMillis() % RAINBOW_PERIOD_MS) / (float)RAINBOW_PERIOD_MS : 0.0F;
        float var3 = along - var2;
        return Color.HSBtoRGB(var3 - (float)Math.floor((double)var3), 0.8F, 1.0F) & 0xFFFFFF;
    }

    /** Sets the GL color to a tint (RGB). */
    static void glTint(int rgb)
    {
        GL11.glColor4f((float)(rgb >> 16 & 255) / 255.0F, (float)(rgb >> 8 & 255) / 255.0F, (float)(rgb & 255) / 255.0F, 1.0F);
    }

    /**
     * The GL texture of a copy of the icons texture source, which is bound, with the filled XP strip made grey; 0 if
     * it can't be made.
     */
    int greyIcons(int source)
    {
        Minecraft var2 = ModLoader.getMinecraftInstance();
        Object var3 = KirCompat.selectedPack(var2);

        // Also when making it failed: it is only tried again once something changes.
        if (source == this.greySource && KirModuleHeartColor.equal(var3, this.greyPack))
        {
            return this.grey;
        }

        this.greySource = source;
        this.greyPack = var3;

        if (this.grey > 0)
        {
            KirCompat.deleteTexture(var2, this.grey);
            this.grey = 0;
        }

        BufferedImage var4 = KirModuleHeartColor.readBoundTexture();

        if (var4 == null)
        {
            return 0;
        }

        int var5 = FILL_V * var4.getHeight() / 256;
        int var6 = Math.min(var4.getWidth(), BAR_WIDTH * var4.getWidth() / 256);
        int var7 = Math.min(var4.getHeight() - var5, Math.max(1, BAR_HEIGHT * var4.getHeight() / 256));

        for (int var8 = 0; var8 < var7; ++var8)
        {
            for (int var9 = 0; var9 < var6; ++var9)
            {
                var4.setRGB(var9, var5 + var8, toGrey(var4.getRGB(var9, var5 + var8)));
            }
        }

        this.grey = KirModuleHeartColor.newTexture(var2, var4, source);
        return this.grey;
    }

    /** A pixel (ARGB) as grey of its brightness (its brightest channel), its alpha kept. */
    static int toGrey(int argb)
    {
        int var1 = Math.max(argb >> 16 & 255, Math.max(argb >> 8 & 255, argb & 255));
        return argb & 0xFF000000 | var1 << 16 | var1 << 8 | var1;
    }

    public int getPreviewHeight(int width)
    {
        int var2 = this.getTilesPerRow(width);
        int var3 = (VALUES.length + var2 - 1) / var2;
        return PREVIEW_PAD + PREVIEW_LINE_H + var3 * (TILE_H + TILE_GAP) - TILE_GAP + PREVIEW_PAD;
    }

    private int getTilesPerRow(int width)
    {
        return Math.max(1, (width - 2 * PREVIEW_PAD + TILE_GAP) / (TILE_W + TILE_GAP));
    }

    /** The value whose tile is at mouseX, mouseY, or -1. */
    private int getTileAt(int left, int y, int right, int mouseX, int mouseY)
    {
        int var6 = this.getTilesPerRow(right - left);
        int var7 = mouseX - left - PREVIEW_PAD;
        int var8 = mouseY - y - PREVIEW_PAD - PREVIEW_LINE_H;

        if (var7 < 0 || var8 < 0 || var7 % (TILE_W + TILE_GAP) >= TILE_W || var8 % (TILE_H + TILE_GAP) >= TILE_H)
        {
            return -1;
        }

        int var9 = var7 / (TILE_W + TILE_GAP);
        int var10 = var8 / (TILE_H + TILE_GAP) * var6 + var9;
        return var9 < var6 && var10 < VALUES.length ? var10 : -1;
    }

    public void drawPreview(Minecraft mc, int left, int y, int right, int mouseX, int mouseY)
    {
        int var7 = this.getTileAt(left, y, right, mouseX, mouseY);
        int var8 = var7 >= 0 ? var7 : this.getValue();
        String var9 = var8 == 0 ? "Green §7(vanilla)" : VALUES[var8];
        mc.fontRenderer.drawString(KirCompat.trimToWidth(mc.fontRenderer, (var7 >= 0 ? "§e" : "§f") + var9, right - left - 2 * PREVIEW_PAD), left + PREVIEW_PAD, y + PREVIEW_PAD + 1, 0xFFFFFF);

        if (!KirCompat.texturesReady(mc))
        {
            return;
        }

        int var10 = KirCompat.textureId(mc, KirCompat.ICONS_TEXTURE);
        int var11 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var10);
        int var12 = this.greyIcons(var10);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var11);
        int var13 = this.getTilesPerRow(right - left);
        int var14 = this.getValue();

        for (int var15 = 0; var15 < VALUES.length; ++var15)
        {
            int var16 = left + PREVIEW_PAD + var15 % var13 * (TILE_W + TILE_GAP);
            int var17 = y + PREVIEW_PAD + PREVIEW_LINE_H + var15 / var13 * (TILE_H + TILE_GAP);

            if (var15 == var14)
            {
                KirCompat.drawRect(var16 - 1, var17 - 1, var16 + TILE_W + 1, var17 + TILE_H + 1, 0xFF94E4D3);
            }
            else if (var15 == var7)
            {
                KirCompat.drawRect(var16 - 1, var17 - 1, var16 + TILE_W + 1, var17 + TILE_H + 1, 0xFFFFFFFF);
            }

            KirCompat.drawRect(var16, var17, var16 + TILE_W, var17 + TILE_H, 0xFF000000);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            int var18 = var16 + 2;
            int var19 = var17 + 2;

            // The empty bar, then the filled part over it.
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, var10);
            drawStrip(var18, var19, 0, EMPTY_V, PREVIEW_TEXELS);

            if (var15 == 0 || var12 <= 0)
            {
                drawStrip(var18, var19, 0, FILL_V, PREVIEW_FILLED);
            }
            else
            {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, var12);

                if (isRainbow(var15))
                {
                    for (int var20 = 0; var20 < PREVIEW_FILLED; ++var20)
                    {
                        glTint(rainbow((float)var20 / (float)PREVIEW_FILLED, var15 == RAINBOW));
                        drawStrip(var18 + var20 * 2, var19, var20, FILL_V, 1);
                    }
                }
                else
                {
                    glTint(TINTS[var15]);
                    drawStrip(var18, var19, 0, FILL_V, PREVIEW_FILLED);
                }
            }

            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, var11);
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Draws a strip of the bound icons texture (u, v and width in its 256ths, BAR_HEIGHT high) at twice the size. */
    private static void drawStrip(int x, int y, int u, int v, int width)
    {
        float var5 = (float)u / 256.0F;
        float var6 = (float)v / 256.0F;
        float var7 = (float)(u + width) / 256.0F;
        float var8 = (float)(v + BAR_HEIGHT) / 256.0F;
        int var9 = x + width * 2;
        int var10 = y + BAR_HEIGHT * 2;
        Tessellator var11 = Tessellator.instance;
        var11.startDrawingQuads();
        var11.addVertexWithUV((double)x, (double)var10, 0.0D, (double)var5, (double)var8);
        var11.addVertexWithUV((double)var9, (double)var10, 0.0D, (double)var7, (double)var8);
        var11.addVertexWithUV((double)var9, (double)y, 0.0D, (double)var7, (double)var6);
        var11.addVertexWithUV((double)x, (double)y, 0.0D, (double)var5, (double)var6);
        var11.draw();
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
