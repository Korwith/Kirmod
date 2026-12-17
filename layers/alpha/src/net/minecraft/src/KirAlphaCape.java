package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Capes for Alpha (layers/alpha). Alpha draws no capes: players have no cloak URL, ModelBiped has no cape box and
 * RenderPlayer no cape code (all three came with Beta 1.0). Kirmod's own player renderer (KirSkins.PlayerRenderer)
 * draws the chosen cape here instead, the way Beta 1.7.3's RenderPlayer.renderSpecials does: KirCompat.setShownCape
 * stores the cape's texture key, and the cape is a 10x16x1 box from the cape image (64x32, or HD multiples).
 *
 * Beta swings the cape from positions EntityPlayer chases every tick (a quarter of the way to the player each tick).
 * Alpha's player has no such fields, so the chase runs here at render time: the same quarter per tick, by elapsed time,
 * which looks the same at any frame rate. Only the local player wears Kirmod's cape, as in the other versions.
 */
public class KirAlphaCape
{
    /** The texture key (RenderEngine's downloaded-image map) of the cape to draw; null draws none. */
    static String shown;

    private static ModelRenderer cape;

    private static EntityPlayer chased;
    private static double chaseX;
    private static double chaseY;
    private static double chaseZ;
    private static long lastChaseNanos;

    private KirAlphaCape()
    {
    }

    /** Points the cape at a texture from KirCompat.addPlayerTexture, or at none (null). */
    static void setShown(String texture)
    {
        shown = texture;
    }

    /** Draws the cape box at the model's current origin: Beta's ModelBiped.renderCloak. */
    public static void renderCloak(float scale)
    {
        if (cape == null)
        {
            cape = new ModelRenderer(0, 0);
            cape.addBox(-5.0F, 0.0F, -1.0F, 10, 16, 1, 0.0F);
        }

        cape.render(scale);
    }

    /**
     * Draws player's cape, from inside RenderPlayer's specials (the model's transform is current), as Beta 1.7.3's
     * renderSpecials does.
     */
    static void draw(EntityPlayer player, float partialTicks)
    {
        Minecraft var2 = ModLoader.getMinecraftInstance();

        if (shown == null || var2 == null || player != var2.thePlayer || !KirCompat.hasPlayerTexture(var2, shown))
        {
            return;
        }

        double var3 = player.lastTickPosX + (player.posX - player.lastTickPosX) * (double)partialTicks;
        double var5 = player.lastTickPosY + (player.posY - player.lastTickPosY) * (double)partialTicks;
        double var7 = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * (double)partialTicks;
        chase(player, var3, var5, var7);

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var2.renderEngine.getTextureForDownloadableImage(shown, "/char.png"));
        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, 0.0F, 0.125F);
        double var9 = chaseX - var3;
        double var11 = chaseY - var5;
        double var13 = chaseZ - var7;
        float var15 = player.prevRenderYawOffset + (player.renderYawOffset - player.prevRenderYawOffset) * partialTicks;
        double var16 = (double)MathHelper.sin(var15 * (float)Math.PI / 180.0F);
        double var18 = (double)(-MathHelper.cos(var15 * (float)Math.PI / 180.0F));
        float var20 = (float)var11 * 10.0F;

        if (var20 < -6.0F)
        {
            var20 = -6.0F;
        }

        if (var20 > 32.0F)
        {
            var20 = 32.0F;
        }

        float var21 = (float)(var9 * var16 + var13 * var18) * 100.0F;
        float var22 = (float)(var9 * var18 - var13 * var16) * 100.0F;

        if (var21 < 0.0F)
        {
            var21 = 0.0F;
        }

        float var23 = player.field_775_e + (player.field_774_f - player.field_775_e) * partialTicks;
//#if MC < a1.2
        // Entity.prevDistanceWalkedModified and distanceWalkedModified, which RevEng's names miss.
        var20 += MathHelper.sin((player.field_642_aE + (player.field_641_aF - player.field_642_aE) * partialTicks) * 6.0F) * 32.0F * var23;
//#else
        var20 += MathHelper.sin((player.prevDistanceWalkedModified + (player.distanceWalkedModified - player.prevDistanceWalkedModified) * partialTicks) * 6.0F) * 32.0F * var23;
//#endif

        if (player.isSneaking())
        {
            var20 += 25.0F;
        }

        GL11.glRotatef(6.0F + var21 / 2.0F + var20, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(var22 / 2.0F, 0.0F, 0.0F, 1.0F);
        GL11.glRotatef(-var22 / 2.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
        renderCloak(0.0625F);
        GL11.glPopMatrix();
    }

    /**
     * Moves the chased position toward (x, y, z): Beta's EntityPlayer moves it a quarter of the way every tick (20 a
     * second) and jumps to the player when more than 10 blocks away on an axis.
     */
    private static void chase(EntityPlayer player, double x, double y, double z)
    {
        long var7 = System.nanoTime();
        boolean var9 = player != chased || Math.abs(x - chaseX) > 10.0D || Math.abs(y - chaseY) > 10.0D || Math.abs(z - chaseZ) > 10.0D;

        if (var9)
        {
            chased = player;
            chaseX = x;
            chaseY = y;
            chaseZ = z;
        }
        else
        {
            double var10 = Math.min(1.0D, (double)(var7 - lastChaseNanos) / 1.0E9D);
            double var12 = 1.0D - Math.pow(0.75D, var10 * 20.0D);
            chaseX += (x - chaseX) * var12;
            chaseY += (y - chaseY) * var12;
            chaseZ += (z - chaseZ) * var12;
        }

        lastChaseNanos = var7;
    }
}
