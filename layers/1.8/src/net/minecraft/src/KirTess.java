package net.minecraft.src;

import java.util.Arrays;

/**
 * The Tessellator of 1.7 for Kirmod's code on 1.8 (renames.txt: "Tessellator KirTess"). 1.8 moved the vertex calls to
 * WorldRenderer, which wants the vertex format before the first vertex (pos().tex().color().endVertex()), while 1.7's
 * Tessellator learns it from the calls made (a colour set means vertices with colour). This keeps 1.7's calls, which
 * Kirmod's screens and renderers make on every version: each vertex is kept with the texture coordinates, colour,
 * brightness and normal set at the time, and draw() picks the format from what was set, as 1.7 did, and draws them
 * through 1.8's Tessellator.
 */
public class KirTess
{
    public static final KirTess instance = new KirTess();

    private static final int STRIDE = 10;

    /** x, y, z, u, v, colour (ARGB as a float's bits), brightness, normal (as a float's bits), unused: per vertex. */
    private double[] vertices = new double[STRIDE * 1024];
    private int vertexCount;
    private int drawMode;
    private boolean isDrawing;
    private boolean hasTexture;
    private boolean hasColor;
    private boolean hasBrightness;
    private boolean hasNormals;
    private boolean colorDisabled;
    private double u;
    private double v;
    private int color = -1;
    private int brightness;
    private int normal;
    private double xOffset;
    private double yOffset;
    private double zOffset;

    public void startDrawingQuads()
    {
        this.startDrawing(7); // GL_QUADS
    }

    public void startDrawing(int mode)
    {
        if (this.isDrawing)
        {
            throw new IllegalStateException("Already tesselating!");
        }

        this.isDrawing = true;
        this.drawMode = mode;
        this.vertexCount = 0;
        this.hasTexture = false;
        this.hasColor = false;
        this.hasBrightness = false;
        this.hasNormals = false;
        this.colorDisabled = false;
    }

    public int draw()
    {
        if (!this.isDrawing)
        {
            throw new IllegalStateException("Not tesselating!");
        }

        this.isDrawing = false;
        int var1 = this.vertexCount;

        if (var1 > 0)
        {
            WorldRenderer var2 = Tessellator.getInstance().getWorldRenderer();
            var2.begin(this.drawMode, this.format());

            for (int var3 = 0; var3 < var1; ++var3)
            {
                int var4 = var3 * STRIDE;
                var2.pos(this.vertices[var4], this.vertices[var4 + 1], this.vertices[var4 + 2]);

                if (this.hasTexture)
                {
                    var2.tex(this.vertices[var4 + 3], this.vertices[var4 + 4]);
                }

                if (this.hasColor)
                {
                    int var5 = (int)this.vertices[var4 + 5];
                    var2.color(var5 >> 16 & 255, var5 >> 8 & 255, var5 & 255, var5 >>> 24);
                }

                if (this.hasBrightness)
                {
                    int var6 = (int)this.vertices[var4 + 6];
                    var2.lightmap(var6 >> 16 & 65535, var6 & 65535);
                }

                if (this.hasNormals)
                {
                    int var7 = (int)this.vertices[var4 + 7];
                    var2.normal((float)(byte)var7 / 127.0F, (float)(byte)(var7 >> 8) / 127.0F, (float)(byte)(var7 >> 16) / 127.0F);
                }

                var2.endVertex();
            }

            Tessellator.getInstance().draw();
        }

        this.vertexCount = 0;
        return var1 * 32;
    }

    private static final VertexFormat[] FORMATS = new VertexFormat[16];

    /** The vertex format of what was set: position, then texture, colour, lightmap and normal, each if set. */
    private VertexFormat format()
    {
        int var1 = (this.hasTexture ? 1 : 0) | (this.hasColor ? 2 : 0) | (this.hasBrightness ? 4 : 0) | (this.hasNormals ? 8 : 0);
        VertexFormat var2 = FORMATS[var1];

        if (var2 == null)
        {
            var2 = new VertexFormat();
            var2.func_181721_a(DefaultVertexFormats.POSITION_3F);

            if (this.hasTexture)
            {
                var2.func_181721_a(DefaultVertexFormats.TEX_2F);
            }

            if (this.hasColor)
            {
                var2.func_181721_a(DefaultVertexFormats.COLOR_4UB);
            }

            if (this.hasBrightness)
            {
                var2.func_181721_a(DefaultVertexFormats.TEX_2S);
            }

            if (this.hasNormals)
            {
                var2.func_181721_a(DefaultVertexFormats.NORMAL_3B);
                var2.func_181721_a(DefaultVertexFormats.PADDING_1B);
            }

            FORMATS[var1] = var2;
        }

        return var2;
    }

    public void setTextureUV(double u, double v)
    {
        this.hasTexture = true;
        this.u = u;
        this.v = v;
    }

    public void setBrightness(int brightness)
    {
        this.hasBrightness = true;
        this.brightness = brightness;
    }

    public void setColorOpaque_F(float r, float g, float b)
    {
        this.setColorOpaque((int)(r * 255.0F), (int)(g * 255.0F), (int)(b * 255.0F));
    }

    public void setColorRGBA_F(float r, float g, float b, float a)
    {
        this.setColorRGBA((int)(r * 255.0F), (int)(g * 255.0F), (int)(b * 255.0F), (int)(a * 255.0F));
    }

    public void setColorOpaque(int r, int g, int b)
    {
        this.setColorRGBA(r, g, b, 255);
    }

    public void setColorRGBA(int r, int g, int b, int a)
    {
        if (!this.colorDisabled)
        {
            r = Math.max(0, Math.min(255, r));
            g = Math.max(0, Math.min(255, g));
            b = Math.max(0, Math.min(255, b));
            a = Math.max(0, Math.min(255, a));
            this.hasColor = true;
            this.color = a << 24 | r << 16 | g << 8 | b;
        }
    }

    public void setColorOpaque_I(int rgb)
    {
        this.setColorOpaque(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255);
    }

    public void setColorRGBA_I(int rgb, int alpha)
    {
        this.setColorRGBA(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha);
    }

    public void disableColor()
    {
        this.colorDisabled = true;
    }

    public void setNormal(float x, float y, float z)
    {
        this.hasNormals = true;
        this.normal = ((byte)(int)(x * 127.0F) & 255) | ((byte)(int)(y * 127.0F) & 255) << 8 | ((byte)(int)(z * 127.0F) & 255) << 16;
    }

    public void addVertexWithUV(double x, double y, double z, double u, double v)
    {
        this.setTextureUV(u, v);
        this.addVertex(x, y, z);
    }

    public void addVertex(double x, double y, double z)
    {
        if (this.vertexCount * STRIDE + STRIDE > this.vertices.length)
        {
            this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
        }

        int var7 = this.vertexCount * STRIDE;
        this.vertices[var7] = x + this.xOffset;
        this.vertices[var7 + 1] = y + this.yOffset;
        this.vertices[var7 + 2] = z + this.zOffset;
        this.vertices[var7 + 3] = this.u;
        this.vertices[var7 + 4] = this.v;
        this.vertices[var7 + 5] = (double)this.color;
        this.vertices[var7 + 6] = (double)this.brightness;
        this.vertices[var7 + 7] = (double)this.normal;
        ++this.vertexCount;
    }

    public void setTranslation(double x, double y, double z)
    {
        this.xOffset = x;
        this.yOffset = y;
        this.zOffset = z;
    }

    public void addTranslation(float x, float y, float z)
    {
        this.xOffset += (double)x;
        this.yOffset += (double)y;
        this.zOffset += (double)z;
    }

    public boolean isDrawing()
    {
        return this.isDrawing;
    }

    private static final java.lang.reflect.Field WORLD_RENDERER_DRAWING = KirUtil.findField(WorldRenderer.class, "isDrawing");

    /**
     * Drops whatever shape is half built, in Kirmod's tessellator and in 1.8's (Render Crash Guard, after a renderer
     * threw): drawing it would put it on screen, and starting the next one would fail.
     */
    public static void abandonDrawing()
    {
        instance.isDrawing = false;
        instance.vertexCount = 0;

        if (KirUtil.getBoolean(WORLD_RENDERER_DRAWING, Tessellator.getInstance().getWorldRenderer(), false))
        {
            Tessellator.getInstance().getWorldRenderer().finishDrawing();
        }
    }
}
