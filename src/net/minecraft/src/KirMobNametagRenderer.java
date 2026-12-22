package net.minecraft.src;

import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Mob Nametags: gives every mob the game's own name tag, the one players have (and, from 1.5, mobs named with a name
 * tag). The label is drawn by the game's own renderLivingLabel, which only renderers can call, so this is one. It never
 * draws a mob. Alpha has no such method (RenderPlayer draws the name itself), so its code is repeated here.
 *
 * Mob Health uses it too: the mob it shows gets the tag, with its health above it, facing the camera the same way.
 *
 * The mobs themselves are not changed: naming them would end up in the save, and stop them from despawning.
 *
 * Called from KirRenderGlobal after entities are rendered, when the game has its item lighting on and the lightmap off,
 * as renderLivingLabel leaves them.
 */
public class KirMobNametagRenderer extends RenderLiving
{
    /** How far away a tag is drawn, in blocks: as far as vanilla's. */
    private static final int MAX_DISTANCE = 64;

    /** The size of a pixel of the game's name tags, in blocks. */
    private static final float TAG_SCALE = 0.016666668F * 1.6F;

    /** Mob Health's bar, in the tag's pixels. */
    private static final int BAR_WIDTH = 60;
    private static final int BAR_HEIGHT = 5;

    private static KirMobNametagRenderer instance;

    private KirMobNametagRenderer()
    {
//#if MC < 1.8
        super((ModelBase)null, 0.0F);
        this.setRenderManager(RenderManager.instance);
//#else
        super(KirCompat.renderManager(), (ModelBase)null, 0.0F);
//#endif
    }

//#if MC >= 1.6
    protected ResourceLocation getEntityTexture(Entity par1Entity)
    {
        return null;
    }

//#endif
    public static void render(Minecraft mc, float partialTicks)
    {
        if (!mod_Kirmod.MOB_NAMETAGS.isActive() && mod_Kirmod.MOB_HEALTH.getTarget() == null)
        {
            return;
        }

        if (mc.thePlayer == null || mc.theWorld == null || KirCompat.hideGUI(mc))
        {
            return;
        }

        if (instance == null)
        {
            instance = new KirMobNametagRenderer();
        }

        // Not set until the game has drawn entities once.
//#if MC < b1.0
        if (instance.renderManager.field_1226_h != null)
//#else
        if (instance.renderManager.livingPlayer != null)
//#endif
        {
            instance.renderTags(mc, partialTicks);
        }
    }

    private void renderTags(Minecraft mc, float partialTicks)
    {
        Entity var3 = KirCompat.viewEntity(mc);
        double var4 = var3.lastTickPosX + (var3.posX - var3.lastTickPosX) * (double)partialTicks;
        double var6 = var3.lastTickPosY + (var3.posY - var3.lastTickPosY) * (double)partialTicks;
        double var8 = var3.lastTickPosZ + (var3.posZ - var3.lastTickPosZ) * (double)partialTicks;
        List var10 = mc.theWorld.loadedEntityList;
        boolean var21 = mod_Kirmod.MOB_NAMETAGS.isActive();
        EntityLiving var22 = mod_Kirmod.MOB_HEALTH.getTarget();

        for (int var11 = 0; var11 < var10.size(); ++var11)
        {
            Entity var12 = (Entity)var10.get(var11);

            if (!(var12 instanceof EntityLiving) || var12 == var3 || !var21 && var12 != var22)
            {
                continue;
            }

            EntityLiving var13 = (EntityLiving)var12;

            // The game stops drawing small mobs closer than that: no tag without its mob.
            if (var13.getDistanceToEntity(var3) > (float)MAX_DISTANCE || !var13.isInRangeToRenderDist(var13.getDistanceSqToEntity(var3)) || !this.canHaveTag(mc, var13))
            {
                continue;
            }

            double var15 = var13.lastTickPosX + (var13.posX - var13.lastTickPosX) * (double)partialTicks - var4;
            double var17 = var13.lastTickPosY + (var13.posY - var13.lastTickPosY) * (double)partialTicks - var6;
            double var19 = var13.lastTickPosZ + (var13.posZ - var13.lastTickPosZ) * (double)partialTicks - var8;

            if (!this.gameDrawsTag(var13))
            {
                String var14 = KirCompat.entityDisplayName(var13);

                if (var14 != null && var14.length() > 0)
                {
                    this.drawTag(var13, var14, var15, var17, var19);
                }
            }

            if (var13 == var22)
            {
                this.drawHealth(var13, var15, var17, var19);
            }
        }
    }

    /** The game's own rules for a name tag, except that the mob needs no name. */
    private boolean canHaveTag(Minecraft mc, EntityLiving mob)
    {
        if (mob.riddenByEntity != null)
        {
            return false;
        }

//#if MC >= 1.4 && MC < 1.5
        // MCP's name for Entity.isInvisible in 1.4.
        return !mob.getHasActivePotion();
//#elif MC >= 1.5 && MC < 1.6
        return !mob.func_98034_c(mc.thePlayer);
//#elif MC >= 1.6
        return !mob.isInvisibleToPlayer(mc.thePlayer);
//#else
        return true;
//#endif
    }

    /** Whether the game draws a name tag over it already: a player (EntityLiving too before 1.6) or a named mob. */
    private boolean gameDrawsTag(EntityLiving mob)
    {
//#if MC < 1.5
        return (Entity)mob instanceof EntityPlayer;
//#elif MC < 1.6
        return (Entity)mob instanceof EntityPlayer || mob.func_94059_bO() || mob.func_94056_bM() && mob == this.renderManager.field_96451_i;
//#elif MC < 1.7
        return mob.getAlwaysRenderNameTagForRender() || mob.hasCustomNameTag() && mob == this.renderManager.field_96451_i;
//#elif MC < 1.8
        return mob.getAlwaysRenderNameTagForRender() || mob.hasCustomNameTag() && mob == this.renderManager.field_147941_i;
//#else
        return mob.getAlwaysRenderNameTagForRender() || mob.hasCustomName() && mob == this.renderManager.pointedEntity;
//#endif
    }

    /** How far above its feet a mob's tag is: half a block over its head. */
    private double tagHeight(EntityLiving mob)
    {
        double var2 = (double)mob.height + 0.5D;
//#if MC >= b1.0 && MC < 1.0

        // F3 has the game label mobs with their entity ids, 2.3 blocks up: keep off one at the same height.
        if (Minecraft.isDebugInfoEnabled() && !((Entity)mob instanceof EntityPlayer) && mob.height > 1.5F && mob.height < 2.1F)
        {
            var2 += 0.3D;
        }
//#endif
//#if MC >= 1.8

        if (mob.isChild())
        {
            var2 -= (double)(mob.height / 2.0F);
        }
//#endif

        return var2;
    }

    /** Draws the tag at tagHeight; x, y and z are the mob's feet, relative to the camera. */
    private void drawTag(EntityLiving mob, String name, double x, double y, double z)
    {
//#if MC < 1.5
        // Before 1.5 the label is always 2.3 blocks up, which is right for a player.
        y += this.tagHeight(mob) - 2.3D;
//#else
        // From 1.5 it is half a block over the mob's head by itself.
        y += this.tagHeight(mob) - ((double)mob.height + 0.5D);
//#endif
//#if MC < b1.0
        this.drawAlphaLabel(mob, name, x, y, z);
//#elif MC >= 1.7 && MC < 1.8
        this.func_147906_a(mob, name, x, y, z, MAX_DISTANCE);
//#else
        this.renderLivingLabel(mob, name, x, y, z, MAX_DISTANCE);
//#endif
    }

    /**
     * Draws Mob Health's bar and number above the mob's tag, as the game draws a tag: facing the camera, and faint where
     * something is in front of it.
     */
    private void drawHealth(EntityLiving mob, double x, double y, double z)
    {
        int var8 = mod_Kirmod.MOB_HEALTH.getValue();
        boolean var9 = var8 == KirModuleMobHealth.BAR || var8 == KirModuleMobHealth.BOTH;
        boolean var10 = var8 == KirModuleMobHealth.NUMBER || var8 == KirModuleMobHealth.BOTH;
        float var11 = Math.max(0.0F, KirCompat.entityHealth(mob));
        float var12 = KirCompat.entityMaxHealth(mob);
        float var13 = var12 > 0.0F ? Math.min(1.0F, var11 / var12) : 0.0F;
        String var14 = (int)var11 + "/" + (int)var12;
        FontRenderer var15 = this.getFontRendererFromRenderManager();
        float var16 = TAG_SCALE;
//#if MC < b1.0
        // As large as the name under it, see drawAlphaLabel.
        var16 = (float)((double)var16 * (Math.sqrt((double)mob.getDistanceToEntity(this.renderManager.field_1226_h)) / 2.0D));
//#endif
        GL11.glPushMatrix();
        GL11.glTranslatef((float)x, (float)(y + this.tagHeight(mob)), (float)z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-var16, -var16, var16);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // Up is negative. The name's background ends at -1; the number goes above it, the bar above that.
        int var17 = -var15.getStringWidth(var14) / 2;
        int var18 = var10 ? -14 : -3;
        int var19 = -BAR_WIDTH / 2;
        int var20 = var19 + 1 + (int)(var13 * (float)(BAR_WIDTH - 2));
        float var21 = var13 > 0.5F ? 0.0F : 1.0F;
        float var22 = var13 > 0.25F ? 1.0F : 0.0F;

        // Through what is in front, then over it where nothing is.
        for (int var23 = 0; var23 < 2; ++var23)
        {
            boolean var24 = var23 == 1;

            if (var24)
            {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            }
            else
            {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }

            GL11.glDepthMask(false);

            if (var10 && !var24)
            {
                drawQuad(var17 - 1, -12, -var17 + 1, -3, 0.0F, 0.0F, 0.0F, 0.25F);
            }

            if (var9)
            {
                drawQuad(var19, var18 - BAR_HEIGHT, var19 + BAR_WIDTH, var18, 0.0F, 0.0F, 0.0F, 0.25F);
            }

            GL11.glDepthMask(var24);

            if (var9 && var20 > var19 + 1)
            {
                drawQuad(var19 + 1, var18 - BAR_HEIGHT + 1, var20, var18 - 1, var21, var22, 0.0F, var24 ? 1.0F : 0.125F);
            }

            if (var10)
            {
                var15.drawString(var14, var17, -11, var24 ? 0xFFFF4444 : 0x20FF4444);
            }
        }

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    private static void drawQuad(int left, int top, int right, int bottom, float red, float green, float blue, float alpha)
    {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        Tessellator var8 = Tessellator.instance;
        var8.startDrawingQuads();
        var8.setColorRGBA_F(red, green, blue, alpha);
        var8.addVertex((double)left, (double)top, 0.0D);
        var8.addVertex((double)left, (double)bottom, 0.0D);
        var8.addVertex((double)right, (double)bottom, 0.0D);
        var8.addVertex((double)right, (double)top, 0.0D);
        var8.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
//#if MC < b1.0

    /** The name part of Alpha's RenderPlayer, which draws a name larger the further away it is. */
    private void drawAlphaLabel(EntityLiving mob, String name, double x, double y, double z)
    {
        FontRenderer var9 = this.getFontRendererFromRenderManager();
        float var10 = TAG_SCALE;
        var10 = (float)((double)var10 * (Math.sqrt((double)mob.getDistanceToEntity(this.renderManager.field_1226_h)) / 2.0D));
        GL11.glPushMatrix();
        GL11.glTranslatef((float)x, (float)y + 2.3F, (float)z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-var10, -var10, var10);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        int var11 = var9.getStringWidth(name) / 2;
        Tessellator var12 = Tessellator.instance;
        var12.startDrawingQuads();
        var12.setColorRGBA_F(0.0F, 0.0F, 0.0F, 0.25F);
        var12.addVertex((double)(-var11 - 1), -1.0D, 0.0D);
        var12.addVertex((double)(-var11 - 1), 8.0D, 0.0D);
        var12.addVertex((double)(var11 + 1), 8.0D, 0.0D);
        var12.addVertex((double)(var11 + 1), -1.0D, 0.0D);
        var12.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        var9.drawString(name, -var11, 0, 0x20FFFFFF);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        var9.drawString(name, -var11, 0, -1);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
//#endif
}
