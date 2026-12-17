package net.minecraft.src;

import java.lang.reflect.Field;
import java.nio.IntBuffer;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * 3D Dropped Items (1.40): items lying on the ground (and, from 1.4, in item frames) drawn as their sprite with a
 * pixel of thickness, turning slowly, the way 1.4 draws them with Fancy graphics, instead of a flat picture that
 * always faces the camera. Blocks drawn as cubes are unchanged.
 *
 * "Off" always draws the flat picture, "Fancy Only" draws 3D items only while Graphics is Fancy (1.4's own rule),
 * "On" always draws them in 3D. The default is the version's own look: "Off" before 1.4, "Fancy Only" from 1.4.
 *
 * Kirmod's Renderer takes the place of vanilla's RenderItem for EntityItem in RenderManager (once the setting differs
 * from the version's own look). Before 1.4 it draws the 3D sprites itself, copying 1.5's RenderItem.renderDroppedItem
 * and ItemRenderer.renderItemIn2D; from 1.4 vanilla draws them, and the Renderer only sets GameSettings.fancyGraphics
 * for as long as vanilla's RenderItem draws the item. OptiFine's own Dropped Items setting (from 1.4), when not
 * Default, decides instead of this one. From 1.8 items are models drawn in 3D whatever the graphics, so the setting is
 * unavailable there (mod_Kirmod.markUnsupported) and nothing is replaced.
 */
public class KirModuleItems3D extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "Fancy Only", "On"};

    private static final Field fieldRenderMap = KirUtil.findField(RenderManager.class, "entityRenderMap");

    /** Whether Kirmod's Renderer is in RenderManager, or another mod's renderer was found there (then never retried). */
    private boolean installTried = false;

    public KirModuleItems3D()
    {
        super("items3D", "3D Dropped Items", "3D Items", KirCompat.VANILLA_3D_DROPPED_ITEMS ? 1 : 0, "items3d", "3ditems");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Draws items lying on the ground as a sprite one pixel thick that turns slowly, like Minecraft 1.4 and later, instead of a flat picture that always faces you. Blocks are unchanged.",
            describeValue("Off", KirCompat.VANILLA_3D_DROPPED_ITEMS ? "flat pictures, as with Fast graphics." : "vanilla, flat pictures."),
            describeValue("Fancy Only", KirCompat.VANILLA_3D_DROPPED_ITEMS ? "vanilla, 3D while Graphics is Fancy." : "3D while Graphics is Fancy, as from 1.4."),
            describeValue("On", "always 3D, with Fast graphics too."),
            KirCompat.VANILLA_3D_DROPPED_ITEMS ? note("OptiFine's Dropped Items setting decides instead when it isn't Default.") : note("Enchanted items shimmer on the ground in 3D, as from 1.4.")
        };
    }

    public boolean isAvailable()
    {
        return fieldRenderMap != null && super.isAvailable();
    }

    /** Whether the version draws dropped items this way by itself, so nothing needs replacing. */
    private boolean isVanillaLook()
    {
        return this.getValue() == (KirCompat.VANILLA_3D_DROPPED_ITEMS ? 1 : 0);
    }

    /** Whether dropped items are drawn in 3D now. */
    boolean draws3D(GameSettings options)
    {
        int var2 = this.getValue();
        return var2 == 2 || var2 == 1 && options != null && options.fancyGraphics;
    }

    public void update(Minecraft mc)
    {
//#if MC < 1.8
        if (!this.installTried && !this.isVanillaLook())
        {
            this.installTried = true;
            install(mc);
        }
//#endif
    }
//#if MC < 1.8

    /**
     * Puts Kirmod's Renderer in RenderManager for EntityItem, if vanilla's RenderItem is there (Render Crash Guard's
     * wrapper around it included). Another mod's renderer is left alone.
     */
    private static void install(Minecraft mc)
    {
        try
        {
            Map var1 = (Map)fieldRenderMap.get(KirCompat.renderManager());
            Object var2 = var1.get(EntityItem.class);
            boolean var3 = var2 instanceof KirModuleRenderCrashGuard.SafeRender;
            Object var4 = var3 ? ((KirModuleRenderCrashGuard.SafeRender)var2).inner : var2;

            if (var4 instanceof Renderer)
            {
                return;
            }

            if (var4 == null || var4.getClass() != RenderItem.class)
            {
                KirUtil.log("Dropped items are drawn by " + (var4 == null ? "nothing" : var4.getClass().getName()) + ", not vanilla's RenderItem; 3D Dropped Items leaves them to it", (Throwable)null);
                return;
            }

            Renderer var5 = new Renderer();
            var5.setRenderManager(KirCompat.renderManager());
            var1.put(EntityItem.class, var3 ? (Object)new KirModuleRenderCrashGuard.SafeRender(var5) : (Object)var5);
        }
        catch (Exception var6)
        {
            KirUtil.log("Could not replace the dropped item renderer", var6);
        }
    }

    /** Vanilla's RenderItem, drawing dropped items in 3D or flat as the setting says. */
    public static class Renderer extends RenderItem
    {
//#if MC < 1.4
        private static final IntBuffer textureSizeBuffer = BufferUtils.createIntBuffer(16);

//#endif
        public void doRender(Entity par1Entity, double par2, double par4, double par6, float par8, float par9)
        {
            KirModuleItems3D var10 = mod_Kirmod.ITEMS_3D;
            GameSettings var11 = this.renderManager.options;
            boolean var12 = var10.enabled && var10.draws3D(var11);

//#if MC < 1.4
            if (var12 && par1Entity instanceof EntityItem && this.drawFlatItem3D((EntityItem)par1Entity, par2, par4, par6, par9))
            {
                return;
            }

            super.doRender(par1Entity, par2, par4, par6, par8, par9);
//#else
            if (var11 == null || !var10.enabled)
            {
                super.doRender(par1Entity, par2, par4, par6, par8, par9);
                return;
            }

            boolean var13 = var11.fancyGraphics;
            var11.fancyGraphics = var12;

            try
            {
                super.doRender(par1Entity, par2, par4, par6, par8, par9);
            }
            finally
            {
                var11.fancyGraphics = var13;
            }
//#endif
        }

//#if MC < 1.4
        /**
         * Draws an item that vanilla draws as a flat picture (not a block drawn as a cube) as 1.5's RenderItem does
         * with Fancy graphics. Returns false, drawing nothing, for an item vanilla draws as a cube.
         */
        private boolean drawFlatItem3D(EntityItem entity, double x, double y, double z, float partialTicks)
        {
            ItemStack var9 = KirCompat.entityItemStack(entity);

            if (var9 == null || var9.getItem() == null)
            {
                return false;
            }

            int var10 = KirCompat.itemId(var9);
            Block var11 = var10 < 256 ? KirCompat.block(var10) : null;

            if (var11 != null && RenderBlocks.renderItemIn3d(var11.getRenderType()))
            {
                return false;
            }

            float var12 = KirCompat.entityItemHoverStart(entity);
            float var13 = ((float)entity.age + partialTicks) / 20.0F + var12;
            float var14 = MathHelper.sin(((float)entity.age + partialTicks) / 10.0F + var12) * 0.1F + 0.1F;
            float var15 = KirCompat.entityItemBrightness(entity, partialTicks);
            int var16 = KirCompat.itemRenderPasses(var9);
            String var17 = var11 != null && var16 == 1 ? "/terrain.png" : "/gui/items.png";
            boolean var18 = KirCompat.itemHasGlint(var9);

            GL11.glPushMatrix();
            GL11.glTranslatef((float)x, (float)y + var14, (float)z);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glScalef(0.5F, 0.5F, 0.5F);

            for (int var19 = 0; var19 < var16; ++var19)
            {
                int var20 = KirCompat.itemColorForPass(var9, var19);
                float var21 = (float)(var20 >> 16 & 255) / 255.0F * var15;
                float var22 = (float)(var20 >> 8 & 255) / 255.0F * var15;
                float var23 = (float)(var20 & 255) / 255.0F * var15;
                this.drawLayer(KirCompat.itemIconForPass(var9, var19), var17, var9.stackSize, var13 * (180F / (float)Math.PI), var21, var22, var23, var18 && var19 == 0);
            }

            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
            return true;
        }

        /** One layer of a dropped item: a copy per few items in the stack, one behind the other (1.5's renderDroppedItem). */
        private void drawLayer(int icon, String texture, int stackSize, float spin, float red, float green, float blue, boolean glint)
        {
            Tessellator var9 = Tessellator.instance;
            float var10 = (float)(icon % 16 * 16) / 256.0F;
            float var11 = (float)(icon % 16 * 16 + 16) / 256.0F;
            float var12 = (float)(icon / 16 * 16) / 256.0F;
            float var13 = (float)(icon / 16 * 16 + 16) / 256.0F;
            float var14 = 0.0625F;
            float var15 = 0.021875F;
            int var16 = stackSize < 2 ? 1 : stackSize < 16 ? 2 : stackSize < 32 ? 3 : 4;

            // terrain.png and items.png are 16 tiles across, so an HD pack's tiles get a side strip per pixel too.
            this.loadTexture(texture);
            int var18 = textureSize(GL11.GL_TEXTURE_WIDTH);
            int var19 = textureSize(GL11.GL_TEXTURE_HEIGHT);

            GL11.glPushMatrix();
            GL11.glRotatef(spin, 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(-0.5F, -0.25F, -((var14 + var15) * (float)var16 / 2.0F));

            for (int var17 = 0; var17 < var16; ++var17)
            {
                GL11.glTranslatef(0.0F, 0.0F, var14 + var15);
                this.loadTexture(texture);
                GL11.glColor4f(red, green, blue, 1.0F);
                renderItemIn2D(var9, var11, var12, var10, var13, var18, var19, var14);

                if (glint)
                {
                    this.drawGlint(var9, var14);
                }
            }

            GL11.glPopMatrix();
        }

        /** The width or height of the bound texture in pixels (at least 256, the size of a 16-pixel sheet). */
        private static int textureSize(int which)
        {
            textureSizeBuffer.clear();
            GL11.glGetTexLevelParameter(GL11.GL_TEXTURE_2D, 0, which, textureSizeBuffer);
            return Math.max(256, textureSizeBuffer.get(0));
        }

        /** The enchantment glint over the sprite just drawn, as 1.5's renderDroppedItem draws it. */
        private void drawGlint(Tessellator tessellator, float thickness)
        {
            GL11.glDepthFunc(GL11.GL_EQUAL);
            GL11.glDisable(GL11.GL_LIGHTING);
            this.loadTexture("%blur%/misc/glint.png");
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
            float var3 = 0.76F;
            GL11.glColor4f(0.5F * var3, 0.25F * var3, 0.8F * var3, 1.0F);
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPushMatrix();
            float var4 = 0.125F;
            GL11.glScalef(var4, var4, var4);
            float var5 = (float)(System.currentTimeMillis() % 3000L) / 3000.0F * 8.0F;
            GL11.glTranslatef(var5, 0.0F, 0.0F);
            GL11.glRotatef(-50.0F, 0.0F, 0.0F, 1.0F);
            renderItemIn2D(tessellator, 0.0F, 0.0F, 1.0F, 1.0F, 255, 255, thickness);
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            GL11.glScalef(var4, var4, var4);
            var5 = (float)(System.currentTimeMillis() % 4873L) / 4873.0F * 8.0F;
            GL11.glTranslatef(-var5, 0.0F, 0.0F);
            GL11.glRotatef(10.0F, 0.0F, 0.0F, 1.0F);
            renderItemIn2D(tessellator, 0.0F, 0.0F, 1.0F, 1.0F, 255, 255, thickness);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
        }

        /**
         * A sprite with thickness: front and back faces, and a strip of side faces for each column and row of pixels,
         * so the sprite's outline is solid. 1.5's ItemRenderer.renderItemIn2D (private, with a 16-pixel tile, before
         * 1.4). u1, v1, u2, v2: the sprite's corners in the texture; width, height: the texture's size in pixels.
         */
        private static void renderItemIn2D(Tessellator tessellator, float u1, float v1, float u2, float v2, int width, int height, float thickness)
        {
            tessellator.startDrawingQuads();
            tessellator.setNormal(0.0F, 0.0F, 1.0F);
            tessellator.addVertexWithUV(0.0D, 0.0D, 0.0D, (double)u1, (double)v2);
            tessellator.addVertexWithUV(1.0D, 0.0D, 0.0D, (double)u2, (double)v2);
            tessellator.addVertexWithUV(1.0D, 1.0D, 0.0D, (double)u2, (double)v1);
            tessellator.addVertexWithUV(0.0D, 1.0D, 0.0D, (double)u1, (double)v1);
            tessellator.draw();
            tessellator.startDrawingQuads();
            tessellator.setNormal(0.0F, 0.0F, -1.0F);
            tessellator.addVertexWithUV(0.0D, 1.0D, (double)(0.0F - thickness), (double)u1, (double)v1);
            tessellator.addVertexWithUV(1.0D, 1.0D, (double)(0.0F - thickness), (double)u2, (double)v1);
            tessellator.addVertexWithUV(1.0D, 0.0D, (double)(0.0F - thickness), (double)u2, (double)v2);
            tessellator.addVertexWithUV(0.0D, 0.0D, (double)(0.0F - thickness), (double)u1, (double)v2);
            tessellator.draw();
            float var8 = (float)width * (u1 - u2);
            float var9 = (float)height * (v2 - v1);
            tessellator.startDrawingQuads();
            tessellator.setNormal(-1.0F, 0.0F, 0.0F);
            int var10;
            float var11;
            float var12;
            float var13;

            for (var10 = 0; (float)var10 < var8; ++var10)
            {
                var11 = (float)var10 / var8;
                var12 = u1 + (u2 - u1) * var11 - 0.5F / (float)width;
                tessellator.addVertexWithUV((double)var11, 0.0D, (double)(0.0F - thickness), (double)var12, (double)v2);
                tessellator.addVertexWithUV((double)var11, 0.0D, 0.0D, (double)var12, (double)v2);
                tessellator.addVertexWithUV((double)var11, 1.0D, 0.0D, (double)var12, (double)v1);
                tessellator.addVertexWithUV((double)var11, 1.0D, (double)(0.0F - thickness), (double)var12, (double)v1);
            }

            tessellator.draw();
            tessellator.startDrawingQuads();
            tessellator.setNormal(1.0F, 0.0F, 0.0F);

            for (var10 = 0; (float)var10 < var8; ++var10)
            {
                var11 = (float)var10 / var8;
                var12 = u1 + (u2 - u1) * var11 - 0.5F / (float)width;
                var13 = var11 + 1.0F / var8;
                tessellator.addVertexWithUV((double)var13, 1.0D, (double)(0.0F - thickness), (double)var12, (double)v1);
                tessellator.addVertexWithUV((double)var13, 1.0D, 0.0D, (double)var12, (double)v1);
                tessellator.addVertexWithUV((double)var13, 0.0D, 0.0D, (double)var12, (double)v2);
                tessellator.addVertexWithUV((double)var13, 0.0D, (double)(0.0F - thickness), (double)var12, (double)v2);
            }

            tessellator.draw();
            tessellator.startDrawingQuads();
            tessellator.setNormal(0.0F, 1.0F, 0.0F);

            for (var10 = 0; (float)var10 < var9; ++var10)
            {
                var11 = (float)var10 / var9;
                var12 = v2 + (v1 - v2) * var11 - 0.5F / (float)height;
                var13 = var11 + 1.0F / var9;
                tessellator.addVertexWithUV(0.0D, (double)var13, 0.0D, (double)u1, (double)var12);
                tessellator.addVertexWithUV(1.0D, (double)var13, 0.0D, (double)u2, (double)var12);
                tessellator.addVertexWithUV(1.0D, (double)var13, (double)(0.0F - thickness), (double)u2, (double)var12);
                tessellator.addVertexWithUV(0.0D, (double)var13, (double)(0.0F - thickness), (double)u1, (double)var12);
            }

            tessellator.draw();
            tessellator.startDrawingQuads();
            tessellator.setNormal(0.0F, -1.0F, 0.0F);

            for (var10 = 0; (float)var10 < var9; ++var10)
            {
                var11 = (float)var10 / var9;
                var12 = v2 + (v1 - v2) * var11 - 0.5F / (float)height;
                tessellator.addVertexWithUV(1.0D, (double)var11, 0.0D, (double)u2, (double)var12);
                tessellator.addVertexWithUV(0.0D, (double)var11, 0.0D, (double)u1, (double)var12);
                tessellator.addVertexWithUV(0.0D, (double)var11, (double)(0.0F - thickness), (double)u1, (double)var12);
                tessellator.addVertexWithUV(1.0D, (double)var11, (double)(0.0F - thickness), (double)u2, (double)var12);
            }

            tessellator.draw();
        }
//#endif
    }
//#endif
}
