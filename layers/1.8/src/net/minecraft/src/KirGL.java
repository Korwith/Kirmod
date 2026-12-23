package net.minecraft.src;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * GL11 for Kirmod's code on 1.8 (renames.txt: "GL11 KirGL"). 1.8 keeps the state it last set in GlStateManager and
 * skips a call that would set it again; a raw GL11 call behind its back leaves that cache stale, so vanilla then draws
 * with Kirmod's texture bound, a leftover colour or blending off. Here the calls GlStateManager caches go through it,
 * and the rest straight to GL11, so Kirmod's sources keep calling GL11 as on every other version. After glPopAttrib,
 * which restores state behind the cache, the cached capabilities are set to what GL really has. Only what Kirmod's
 * sources use is here: a call it lacks fails the build, and is added.
 */
public final class KirGL
{
    public static final int GL_ALPHA_TEST = GL11.GL_ALPHA_TEST;
    public static final int GL_BLEND = GL11.GL_BLEND;
    public static final int GL_COLOR_ARRAY = GL11.GL_COLOR_ARRAY;
    public static final int GL_COLOR_BUFFER_BIT = GL11.GL_COLOR_BUFFER_BIT;
    public static final int GL_COLOR_MATERIAL = GL11.GL_COLOR_MATERIAL;
    public static final int GL_COMPILE = GL11.GL_COMPILE;
    public static final int GL_CULL_FACE = GL11.GL_CULL_FACE;
    public static final int GL_CURRENT_BIT = GL11.GL_CURRENT_BIT;
    public static final int GL_DEPTH_TEST = GL11.GL_DEPTH_TEST;
    public static final int GL_ENABLE_BIT = GL11.GL_ENABLE_BIT;
    public static final int GL_EQUAL = GL11.GL_EQUAL;
    public static final int GL_FOG = GL11.GL_FOG;
    public static final int GL_LEQUAL = GL11.GL_LEQUAL;
    public static final int GL_LIGHTING = GL11.GL_LIGHTING;
    public static final int GL_LINEAR = GL11.GL_LINEAR;
    public static final int GL_LINES = GL11.GL_LINES;
    public static final int GL_MODELVIEW = GL11.GL_MODELVIEW;
    public static final int GL_MODELVIEW_STACK_DEPTH = GL11.GL_MODELVIEW_STACK_DEPTH;
    public static final int GL_NORMAL_ARRAY = GL11.GL_NORMAL_ARRAY;
    public static final int GL_ONE = GL11.GL_ONE;
    public static final int GL_ONE_MINUS_SRC_ALPHA = GL11.GL_ONE_MINUS_SRC_ALPHA;
    public static final int GL_PACK_ALIGNMENT = GL11.GL_PACK_ALIGNMENT;
    public static final int GL_POLYGON_OFFSET_FILL = GL11.GL_POLYGON_OFFSET_FILL;
    public static final int GL_RGB = GL11.GL_RGB;
    public static final int GL_RGBA = GL11.GL_RGBA;
    public static final int GL_SCISSOR_TEST = GL11.GL_SCISSOR_TEST;
    public static final int GL_SRC_ALPHA = GL11.GL_SRC_ALPHA;
    public static final int GL_SRC_COLOR = GL11.GL_SRC_COLOR;
    public static final int GL_TEXTURE = GL11.GL_TEXTURE;
    public static final int GL_TEXTURE_2D = GL11.GL_TEXTURE_2D;
    public static final int GL_TEXTURE_BINDING_2D = GL11.GL_TEXTURE_BINDING_2D;
    public static final int GL_TEXTURE_BIT = GL11.GL_TEXTURE_BIT;
    public static final int GL_TEXTURE_COORD_ARRAY = GL11.GL_TEXTURE_COORD_ARRAY;
    public static final int GL_TEXTURE_HEIGHT = GL11.GL_TEXTURE_HEIGHT;
    public static final int GL_TEXTURE_MAG_FILTER = GL11.GL_TEXTURE_MAG_FILTER;
    public static final int GL_TEXTURE_MIN_FILTER = GL11.GL_TEXTURE_MIN_FILTER;
    public static final int GL_TEXTURE_WIDTH = GL11.GL_TEXTURE_WIDTH;
    public static final int GL_TEXTURE_WRAP_S = GL11.GL_TEXTURE_WRAP_S;
    public static final int GL_TEXTURE_WRAP_T = GL11.GL_TEXTURE_WRAP_T;
    public static final int GL_TRIANGLE_FAN = GL11.GL_TRIANGLE_FAN;
    public static final int GL_UNSIGNED_BYTE = GL11.GL_UNSIGNED_BYTE;
    public static final int GL_VERTEX_ARRAY = GL11.GL_VERTEX_ARRAY;

    private KirGL()
    {
    }

    public static void glEnable(int cap)
    {
        set(cap, true);
    }

    public static void glDisable(int cap)
    {
        set(cap, false);
    }

    /** Whether cap is on in GL (GlStateManager's cache matches it when everything goes through here). */
    public static boolean glIsEnabled(int cap)
    {
        return GL11.glIsEnabled(cap);
    }

    private static void set(int cap, boolean on)
    {
        switch (cap)
        {
            case GL11.GL_TEXTURE_2D:
                if (on) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
                break;

            case GL11.GL_BLEND:
                if (on) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
                break;

            case GL11.GL_LIGHTING:
                if (on) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
                break;

            case GL11.GL_DEPTH_TEST:
                if (on) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
                break;

            case GL11.GL_ALPHA_TEST:
                if (on) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
                break;

            case GL11.GL_CULL_FACE:
                if (on) GlStateManager.enableCull(); else GlStateManager.disableCull();
                break;

            case GL11.GL_FOG:
                if (on) GlStateManager.enableFog(); else GlStateManager.disableFog();
                break;

            case GL11.GL_COLOR_MATERIAL:
                if (on) GlStateManager.enableColorMaterial(); else GlStateManager.disableColorMaterial();
                break;

            case GL11.GL_POLYGON_OFFSET_FILL:
                if (on) GlStateManager.enablePolygonOffset(); else GlStateManager.disablePolygonOffset();
                break;

            case GL11.GL_NORMALIZE:
                if (on) GlStateManager.enableNormalize(); else GlStateManager.disableNormalize();
                break;

            case GL12.GL_RESCALE_NORMAL:
                if (on) GlStateManager.enableRescaleNormal(); else GlStateManager.disableRescaleNormal();
                break;

            default:
                if (on) GL11.glEnable(cap); else GL11.glDisable(cap);
        }
    }

    /** Sets GlStateManager's cache of cap to what GL has: on then off, or off then on, leaves it at the real value. */
    private static void sync(int cap)
    {
        boolean var1 = GL11.glIsEnabled(cap);
        set(cap, !var1);
        set(cap, var1);
    }

    public static void glPushAttrib(int mask)
    {
        GL11.glPushAttrib(mask);
    }

    public static void glPopAttrib()
    {
        GL11.glPopAttrib();
        sync(GL11.GL_TEXTURE_2D);
        sync(GL11.GL_BLEND);
        sync(GL11.GL_LIGHTING);
        sync(GL11.GL_DEPTH_TEST);
        sync(GL11.GL_ALPHA_TEST);
        sync(GL11.GL_CULL_FACE);
        sync(GL11.GL_FOG);
        sync(GL11.GL_COLOR_MATERIAL);
        sync(GL11.GL_POLYGON_OFFSET_FILL);
        sync(GL12.GL_RESCALE_NORMAL);
        GlStateManager.resetColor();
        // The blend function and the bound texture may have been restored too: set them to what GL has.
        GlStateManager.blendFunc(GL11.glGetInteger(GL11.GL_BLEND_SRC), GL11.glGetInteger(GL11.GL_BLEND_DST));
        int var0 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager.bindTexture(var0 == 0 ? -1 : 0);
        GlStateManager.bindTexture(var0);
    }

    public static void glColor4f(float r, float g, float b, float a)
    {
        GlStateManager.color(r, g, b, a);
    }

    public static void glColor3f(float r, float g, float b)
    {
        GlStateManager.color(r, g, b);
    }

    public static void glBindTexture(int target, int texture)
    {
        if (target == GL11.GL_TEXTURE_2D)
        {
            GlStateManager.bindTexture(texture);
        }
        else
        {
            GL11.glBindTexture(target, texture);
        }
    }

    public static int glGenTextures()
    {
        return GlStateManager.generateTexture();
    }

    public static void glDeleteTextures(int texture)
    {
        GlStateManager.deleteTexture(texture);
    }

    public static void glBlendFunc(int src, int dst)
    {
        GlStateManager.blendFunc(src, dst);
    }

    public static void glDepthMask(boolean flag)
    {
        GlStateManager.depthMask(flag);
    }

    public static void glColorMask(boolean red, boolean green, boolean blue, boolean alpha)
    {
        GlStateManager.colorMask(red, green, blue, alpha);
    }

    public static void glDepthFunc(int func)
    {
        GlStateManager.depthFunc(func);
    }

    public static void glPolygonOffset(float factor, float units)
    {
        GlStateManager.doPolygonOffset(factor, units);
    }

    public static void glPushMatrix()
    {
        GlStateManager.pushMatrix();
    }

    public static void glPopMatrix()
    {
        GlStateManager.popMatrix();
    }

    public static void glMatrixMode(int mode)
    {
        GlStateManager.matrixMode(mode);
    }

    public static void glTranslatef(float x, float y, float z)
    {
        GlStateManager.translate(x, y, z);
    }

    public static void glRotatef(float angle, float x, float y, float z)
    {
        GlStateManager.rotate(angle, x, y, z);
    }

    public static void glScalef(float x, float y, float z)
    {
        GlStateManager.scale(x, y, z);
    }

    public static void glScissor(int x, int y, int width, int height)
    {
        GL11.glScissor(x, y, width, height);
    }

    public static int glGetInteger(int pname)
    {
        return GL11.glGetInteger(pname);
    }

    public static void glTexParameteri(int target, int pname, int param)
    {
        GL11.glTexParameteri(target, pname, param);
    }

    public static int glGetTexLevelParameteri(int target, int level, int pname)
    {
        return GL11.glGetTexLevelParameteri(target, level, pname);
    }

    public static void glGetTexLevelParameter(int target, int level, int pname, IntBuffer params)
    {
        GL11.glGetTexLevelParameter(target, level, pname, params);
    }

    public static void glGetTexImage(int target, int level, int format, int type, ByteBuffer pixels)
    {
        GL11.glGetTexImage(target, level, format, type, pixels);
    }

    public static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, ByteBuffer pixels)
    {
        GL11.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
    }

    public static void glTexSubImage2D(int target, int level, int x, int y, int width, int height, int format, int type, ByteBuffer pixels)
    {
        GL11.glTexSubImage2D(target, level, x, y, width, height, format, type, pixels);
    }

    public static void glTexSubImage2D(int target, int level, int x, int y, int width, int height, int format, int type, IntBuffer pixels)
    {
        GL11.glTexSubImage2D(target, level, x, y, width, height, format, type, pixels);
    }

    public static void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset, int x, int y, int width, int height)
    {
        GL11.glCopyTexSubImage2D(target, level, xoffset, yoffset, x, y, width, height);
    }

    public static void glReadPixels(int x, int y, int width, int height, int format, int type, ByteBuffer pixels)
    {
        GL11.glReadPixels(x, y, width, height, format, type, pixels);
    }

    public static void glPixelStorei(int pname, int param)
    {
        GL11.glPixelStorei(pname, param);
    }

    public static void glLineWidth(float width)
    {
        GL11.glLineWidth(width);
    }

    public static void glFinish()
    {
        GL11.glFinish();
    }

    public static void glNewList(int list, int mode)
    {
        GL11.glNewList(list, mode);
    }

    public static void glEndList()
    {
        GL11.glEndList();
    }

    public static void glEnableClientState(int cap)
    {
        GL11.glEnableClientState(cap);
    }

    public static void glDisableClientState(int cap)
    {
        GL11.glDisableClientState(cap);
    }

    public static void glVertexPointer(int size, int stride, FloatBuffer pointer)
    {
        GL11.glVertexPointer(size, stride, pointer);
    }

    public static void glTexCoordPointer(int size, int stride, FloatBuffer pointer)
    {
        GL11.glTexCoordPointer(size, stride, pointer);
    }

    public static void glTexCoordPointer(int size, int stride, ShortBuffer pointer)
    {
        GL11.glTexCoordPointer(size, stride, pointer);
    }

    public static void glColorPointer(int size, boolean unsigned, int stride, ByteBuffer pointer)
    {
        GL11.glColorPointer(size, unsigned, stride, pointer);
    }

    public static void glNormalPointer(int stride, ByteBuffer pointer)
    {
        GL11.glNormalPointer(stride, pointer);
    }

    public static void glDrawArrays(int mode, int first, int count)
    {
        GL11.glDrawArrays(mode, first, count);
    }
}
