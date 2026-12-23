package net.minecraft.src;

import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Mob Nametags: gives every mob the game's own name tag, the one players have (and, from 1.5, mobs named with a name
 * tag). The label is drawn by the game's own renderLivingLabel, which only renderers can call, so this is one. It never
 * draws a mob. Alpha has no such method (RenderPlayer draws the name itself), so its code is repeated here.
 *
 * Mob Health is part of the tag: a row of hearts between the name and the mob's head, facing the camera the same way. It
 * is on every tag Mob Nametags draws; without Mob Nametags the mob looked at gets a tag.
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

    /** Mob Health's hearts, as the HUD has them: their size, and from one to the next, in the tag's pixels. */
    private static final int HEART = 9;
    private static final int HEART_STEP = 8;
    private static final int HEARTS_PER_ROW = 10;
    private static final int MAX_HEARTS = 150;

    /** The hearts in the icons texture. */
    private static final int EMPTY_HEART = 16;
    private static final int FULL_HEART = 52;
    private static final int HALF_HEART = 61;

    /** Mob Health's number, a line of the tag. */
    private static final int NUMBER_HEIGHT = 10;

    /** Where the name's background ends below the tag's height, and where the mob's head is, in the tag's pixels. */
    private static final int NAME_BOTTOM = 9;
    private static final int HEAD_TOP = 18;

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

            // Mobs only: a player's health isn't known. Less than 0 is a mob's that isn't either.
            float var23 = mod_Kirmod.MOB_HEALTH.isActive() && !(var12 instanceof EntityPlayer) ? KirCompat.mobHealth(mc, var13) : -1.0F;
            float var24 = var23 >= 0.0F ? KirCompat.entityMaxHealth(var13) : 0.0F;
            int var25 = var23 >= 0.0F ? healthHeight(var24) : 0;
            int var26 = NAME_BOTTOM;

            if (!this.gameDrawsTag(var13))
            {
                // Between the name and the head there is room for one row of hearts; the name moves up for more.
                // (Or, on Alpha, for a tag drawn larger.)
                if (var25 > 0)
                {
                    var17 += (double)Math.max(0.0F, (float)(NAME_BOTTOM + var25) * this.tagScale(var13) - (float)HEAD_TOP * TAG_SCALE);
                }

                String var14 = KirCompat.entityDisplayName(var13);

                if (var14 != null && var14.length() > 0)
                {
                    this.drawTag(var13, var14, var15, var17, var19);
                }
            }
            else if (NAME_BOTTOM + var25 > HEAD_TOP)
            {
                // The game's own tag stays where it is: more than one row goes above it.
                var26 = -2 - var25;
            }

            if (var23 >= 0.0F)
            {
                this.drawHealth(mc, var13, var23, var24, var26, var15, var17 + this.tagHeight(var13), var19);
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

    /** The size of a pixel of the mob's tag, in blocks. */
    private float tagScale(EntityLiving mob)
    {
//#if MC < b1.0
        // Alpha draws a name larger the further away it is, see drawAlphaLabel.
        return (float)((double)TAG_SCALE * (Math.sqrt((double)mob.getDistanceToEntity(this.renderManager.field_1226_h)) / 2.0D));
//#else
        return TAG_SCALE;
//#endif
    }

    /** How many hearts a mob with that much health has: 2 health each, up to MAX_HEARTS. */
    private static int heartCount(float maxHealth)
    {
        return Math.max(1, Math.min(MAX_HEARTS, (int)Math.ceil((double)(maxHealth / 2.0F))));
    }

    /** How far apart rows of hearts are: closer together the more there are, as the game stacks the player's. */
    private static int heartRowStep(int hearts)
    {
        return Math.max(10 - (heartRows(hearts) - 2), 3);
    }

    private static int heartRows(int hearts)
    {
        return (hearts + HEARTS_PER_ROW - 1) / HEARTS_PER_ROW;
    }

    /** The height of what Mob Health adds to a tag, in the tag's pixels. */
    private static int healthHeight(float maxHealth)
    {
        int var1 = heartCount(maxHealth);
        int var2 = mod_Kirmod.MOB_HEALTH.showsNumber() ? NUMBER_HEIGHT : 0;
        return mod_Kirmod.MOB_HEALTH.showsHearts() ? var2 + HEART + (heartRows(var1) - 1) * heartRowStep(var1) : var2;
    }

    /**
     * Draws Mob Health's number and hearts as part of the mob's tag, as the game draws a tag: facing the camera, and
     * faint where something is in front of it. top is where they start, in the tag's pixels down from y.
     */
    private void drawHealth(Minecraft mc, EntityLiving mob, float health, float maxHealth, int top, double x, double y, double z)
    {
        float var12 = this.tagScale(mob);
        GL11.glPushMatrix();
        GL11.glTranslatef((float)x, (float)y, (float)z);
        GL11.glRotatef(-this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-var12, -var12, var12);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        if (mod_Kirmod.MOB_HEALTH.showsNumber())
        {
            this.drawNumber((int)Math.ceil((double)health) + "/" + (int)Math.ceil((double)maxHealth), top);
            top += NUMBER_HEIGHT;
        }

        if (mod_Kirmod.MOB_HEALTH.showsHearts())
        {
            drawHearts(mc, health, maxHealth, top);
        }

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    private void drawNumber(String text, int top)
    {
        FontRenderer var3 = this.getFontRendererFromRenderManager();
        int var4 = -var3.getStringWidth(text) / 2;
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        Tessellator var5 = Tessellator.instance;
        var5.startDrawingQuads();
        var5.setColorRGBA_F(0.0F, 0.0F, 0.0F, 0.25F);
        var5.addVertex((double)(var4 - 1), (double)top, 0.0D);
        var5.addVertex((double)(var4 - 1), (double)(top + 9), 0.0D);
        var5.addVertex((double)(1 - var4), (double)(top + 9), 0.0D);
        var5.addVertex((double)(1 - var4), (double)top, 0.0D);
        var5.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        var3.drawString(text, var4, top + 1, 0x20FF4444);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        var3.drawString(text, var4, top + 1, 0xFFFF4444);
    }

    /** Draws the hearts, the texture pack's own: the first ten at the bottom, more in rows above and behind them. */
    private static void drawHearts(Minecraft mc, float health, float maxHealth, int top)
    {
        int var4 = heartCount(maxHealth);
        // In half hearts. A mob with more health than MAX_HEARTS has hearts worth more than 2.
        float var5 = maxHealth > (float)(2 * MAX_HEARTS) ? health * (float)(2 * MAX_HEARTS) / maxHealth : health;
        int var6 = (int)Math.ceil((double)var5);
        int var7 = -(Math.min(var4, HEARTS_PER_ROW) * HEART_STEP + HEART - HEART_STEP) / 2;
        int var8 = heartRows(var4);
        int var9 = heartRowStep(var4);
        int var10 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        KirCompat.bindTexture(mc, KirCompat.ICONS_TEXTURE);
        GL11.glDepthMask(false);

        // Faint through what is in front, then over it where nothing is, then (not seen) into the depth buffer, so that
        // water and clouds behind the hearts aren't drawn over them.
        for (int var11 = 0; var11 < 3; ++var11)
        {
            if (var11 == 0)
            {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            else
            {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            }

            if (var11 == 2)
            {
                GL11.glColorMask(false, false, false, false);
                GL11.glDepthMask(true);
            }

            Tessellator var12 = Tessellator.instance;
            var12.startDrawingQuads();
            var12.setColorRGBA_F(1.0F, 1.0F, 1.0F, var11 == 0 ? 0.125F : 1.0F);

            for (int var13 = var8 - 1; var13 >= 0; --var13)
            {
                int var14 = top + (var8 - 1 - var13) * var9;

                for (int var15 = var13 * HEARTS_PER_ROW; var15 < var4 && var15 < (var13 + 1) * HEARTS_PER_ROW; ++var15)
                {
                    int var16 = var7 + var15 % HEARTS_PER_ROW * HEART_STEP;
                    addIcon(var12, var16, var14, EMPTY_HEART);

                    if (var6 > 2 * var15)
                    {
                        addIcon(var12, var16, var14, var6 == 2 * var15 + 1 ? HALF_HEART : FULL_HEART);
                    }
                }
            }

            var12.draw();
        }

        GL11.glColorMask(true, true, true, true);
        KirCompat.bindTexture(mc, var10);
    }

    /** Adds a heart of the icons texture (its u there, in 256ths, in the top row). */
    private static void addIcon(Tessellator tessellator, int x, int y, int u)
    {
        double var4 = (double)u / 256.0D;
        double var6 = (double)(u + HEART) / 256.0D;
        double var8 = (double)HEART / 256.0D;
        tessellator.addVertexWithUV((double)x, (double)y, 0.0D, var4, 0.0D);
        tessellator.addVertexWithUV((double)x, (double)(y + HEART), 0.0D, var4, var8);
        tessellator.addVertexWithUV((double)(x + HEART), (double)(y + HEART), 0.0D, var6, var8);
        tessellator.addVertexWithUV((double)(x + HEART), (double)y, 0.0D, var6, 0.0D);
    }
//#if MC < b1.0

    /** The name part of Alpha's RenderPlayer, which draws a name larger the further away it is. */
    private void drawAlphaLabel(EntityLiving mob, String name, double x, double y, double z)
    {
        FontRenderer var9 = this.getFontRendererFromRenderManager();
        float var10 = this.tagScale(mob);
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
