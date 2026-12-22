package net.minecraft.src;

import java.util.List;
import net.minecraft.client.Minecraft;
//#if MC < b1.0
import org.lwjgl.opengl.GL11;
//#endif

/**
 * Mob Nametags: gives every mob the game's own name tag, the one players have (and, from 1.5, mobs named with a name
 * tag). The label is drawn by the game's own renderLivingLabel, which only renderers can call, so this is one. It never
 * draws a mob. Alpha has no such method (RenderPlayer draws the name itself), so its code is repeated here.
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
        if (!mod_Kirmod.MOB_NAMETAGS.isActive() || mc.thePlayer == null || mc.theWorld == null || KirCompat.hideGUI(mc))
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

        for (int var11 = 0; var11 < var10.size(); ++var11)
        {
            Entity var12 = (Entity)var10.get(var11);

            // Before 1.6 players are EntityLiving too; the game draws their names itself.
            if (!(var12 instanceof EntityLiving) || var12 instanceof EntityPlayer || var12 == var3)
            {
                continue;
            }

            EntityLiving var13 = (EntityLiving)var12;

            if (var13.getDistanceToEntity(var3) > (float)MAX_DISTANCE || !this.needsTag(mc, var13))
            {
                continue;
            }

            String var14 = KirCompat.entityDisplayName(var13);

            if (var14 != null && var14.length() > 0)
            {
                double var15 = var13.lastTickPosX + (var13.posX - var13.lastTickPosX) * (double)partialTicks - var4;
                double var17 = var13.lastTickPosY + (var13.posY - var13.lastTickPosY) * (double)partialTicks - var6;
                double var19 = var13.lastTickPosZ + (var13.posZ - var13.lastTickPosZ) * (double)partialTicks - var8;
                this.drawTag(var13, var14, var15, var17, var19);
            }
        }
    }

    /** The game's own rules for a name tag, except that the mob needs no name; false too if the game draws one already. */
    private boolean needsTag(Minecraft mc, EntityLiving mob)
    {
        if (mob.riddenByEntity != null)
        {
            return false;
        }

//#if MC >= 1.4 && MC < 1.5
        // MCP's name for Entity.isInvisible in 1.4.
        return !mob.getHasActivePotion();
//#elif MC >= 1.5 && MC < 1.6
        return !mob.func_98034_c(mc.thePlayer) && !mob.func_94059_bO() && !(mob.func_94056_bM() && mob == this.renderManager.field_96451_i);
//#elif MC >= 1.6 && MC < 1.7
        return !mob.isInvisibleToPlayer(mc.thePlayer) && !mob.getAlwaysRenderNameTagForRender() && !(mob.hasCustomNameTag() && mob == this.renderManager.field_96451_i);
//#elif MC >= 1.7 && MC < 1.8
        return !mob.isInvisibleToPlayer(mc.thePlayer) && !mob.getAlwaysRenderNameTagForRender() && !(mob.hasCustomNameTag() && mob == this.renderManager.field_147941_i);
//#elif MC >= 1.8
        return !mob.isInvisibleToPlayer(mc.thePlayer) && !mob.getAlwaysRenderNameTagForRender() && !(mob.hasCustomName() && mob == this.renderManager.pointedEntity);
//#else
        return true;
//#endif
    }

    /** Draws the tag half a block over the mob's head; x, y and z are its feet, relative to the camera. */
    private void drawTag(EntityLiving mob, String name, double x, double y, double z)
    {
//#if MC < 1.5
        // Before 1.5 the label is always 2.3 blocks up, which is right for a player.
        y += (double)mob.height + 0.5D - 2.3D;
//#endif
//#if MC >= b1.0 && MC < 1.0
        if (Minecraft.isDebugInfoEnabled())
        {
            // F3 has the game label mobs with their entity ids, 2.3 blocks up: keep off one at the same height.
            if (mob.height > 1.5F && mob.height < 2.1F)
            {
                y += 0.3D;
            }
        }

//#endif
//#if MC >= 1.8
        if (mob.isChild())
        {
            y -= (double)(mob.height / 2.0F);
        }

//#endif
//#if MC < b1.0
        this.drawAlphaLabel(mob, name, x, y, z);
//#elif MC >= 1.7 && MC < 1.8
        this.func_147906_a(mob, name, x, y, z, MAX_DISTANCE);
//#else
        this.renderLivingLabel(mob, name, x, y, z, MAX_DISTANCE);
//#endif
    }
//#if MC < b1.0

    /** The name part of Alpha's RenderPlayer, which draws a name larger the further away it is. */
    private void drawAlphaLabel(EntityLiving mob, String name, double x, double y, double z)
    {
        FontRenderer var9 = this.getFontRendererFromRenderManager();
        float var10 = 0.016666668F * 1.6F;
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
