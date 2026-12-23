package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * The game's HUD (mc.ingameGUI) with the status icons changed, for HUD Bars, Heart Color, Hardcore Hearts and (from
 * 1.0) XP Bar Color, and what Spawn Display, Saturation Display, Nametags Through Walls and
 * other modules (KirModule.drawHud) draw over it. In Kirmod Extras until 1.41.
 *
 * Every version from Beta 1.7.3 to 1.7.10 draws the hearts, armor, food and air bubbles as 9 x 9 cells of the icons
 * texture with GuiIngame's own drawTexturedModalRect, at the same places in it: hearts on row v = 0 (v = 45 in a
 * hardcore world, from 1.0), armor u = 16, 25, 34 on row 9 (1.6's mount hearts are on row 9 from u = 52), air bubbles
 * on row 18 and food on row 27. The red hearts are u = 52 and 61 (full and half) and 70 and 79 (the same, flashing).
 * So this subclass changes only that method: it leaves out food or armor cells, moves the armor cells to where the
 * food was, draws hearts from the hardcore row, and draws red hearts from a recolored copy of the icons texture.
 * The rest of the HUD is vanilla's own code. From 1.0 the experience bar's filled strip (u = 0, v = 69, 5 high) is drawn
 * from XP Bar Color's grey copy of the icons texture, tinted, and the level number is drawn again in that color after
 * vanilla's HUD, over its green one.
 *
 * It takes the place of the game's GuiIngame with that one's fields copied over (its chat, its tick counter, the
 * record message), so nothing is lost. Only a GuiIngame of exactly the vanilla class is replaced: another mod's HUD
 * (Forge's GuiIngameForge from 1.6) is left alone, and then these modules do nothing. KirHudHider, which
 * stands in while its settings screen is open, is waited out: it puts back the HUD it hid.
 */
public class KirHud extends GuiIngame
{
    /** Where the food bar starts, from the left end of the armor bar (91 + 91 - 9 - 9 * 8), and how far up it is (from the bottom). */
    private static final int FOOD_SHIFT_X = 101;
    private static final int FOOD_ROW_UP = 39;

//#if MC >= 1.0
    /** The food cells' row in the icons texture, the empty cell and the full one in it, and how many the bar has. */
    private static final int FOOD_V = 27;
    private static final int FOOD_EMPTY_U = 16;
    private static final int FOOD_FULL_U = 52;
    private static final int FOOD_CELLS = 10;

    /** How far above the hunger bar Saturation Display's bar is; the air bubbles, there in vanilla, move up as much. */
    private static final int SATURATION_BAR_UP = 10;
    private static final float SATURATION_BAR_ALPHA = 0.75F;

//#endif
    private static boolean failed;

    private final Minecraft game;

    /** Where this frame drew the experience bar (its y), or -1 if it didn't: the level number goes 6 above it. */
    private int xpBarY = -1;

//#if MC >= 1.0
    /** The food cells this frame drew, from the right: where, and the food in each (its u; -1 for an empty one). */
    private final int[] foodX = new int[FOOD_CELLS];
    private final int[] foodY = new int[FOOD_CELLS];
    private final int[] foodU = new int[FOOD_CELLS];
    private int foodCells;

//#endif
    private KirHud(Minecraft mc)
    {
        super(mc);
        this.game = mc;
    }

    /** Puts a KirHud in place of the game's own HUD if a module changes something and it isn't yet; every frame, from mod_Kirmod. */
    static void install(Minecraft mc)
    {
        if (failed || mc.ingameGUI == null || mc.ingameGUI.getClass() != GuiIngame.class || !isNeeded())
        {
            return;
        }

        try
        {
            KirHud var1 = new KirHud(mc);
            copyFields(GuiIngame.class, mc.ingameGUI, var1);
            copyFields(Gui.class, mc.ingameGUI, var1);
            mc.ingameGUI = var1;
        }
        catch (Throwable var2)
        {
            failed = true;
            KirUtil.log("Could not take over the HUD: the HUD settings of the Interface tab won't change it", var2);
        }
    }

    private static boolean isNeeded()
    {
        return usable(mod_Kirmod.HUD_BARS) || usable(mod_Kirmod.HEART_COLOR) || usable(mod_Kirmod.HARDCORE_HEARTS)
            || usable(mod_Kirmod.XP_BAR_COLOR) || usable(mod_Kirmod.SPAWN_DISPLAY)
            || usable(mod_Kirmod.SATURATION_DISPLAY) || usable(mod_Kirmod.NAMETAG_WALLS)
            || mod_Kirmod.drawsHud();
    }

    private static void copyFields(Class owner, Object from, Object to) throws IllegalAccessException
    {
        Field[] var3 = owner.getDeclaredFields();

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            if (!Modifier.isStatic(var3[var4].getModifiers()))
            {
                var3[var4].setAccessible(true);
                var3[var4].set(to, var3[var4].get(from));
            }
        }
    }

    private static boolean usable(KirModule module)
    {
        return module.isEnabled() && module.isAvailable() && module.getValue() != 0;
    }

    public void drawTexturedModalRect(int x, int y, int u, int v, int width, int height)
    {
//#if MC >= 1.0
        if (u == 0 && height == KirModuleXpBarColor.BAR_HEIGHT && (v == KirModuleXpBarColor.EMPTY_V || v == KirModuleXpBarColor.FILL_V) && width <= KirModuleXpBarColor.BAR_WIDTH)
        {
            this.drawXpBar(x, y, v, width);
            return;
        }

//#endif
        if (width != 9 || height != 9 || u < 16)
        {
            super.drawTexturedModalRect(x, y, u, v, width, height);
            return;
        }

        int var7 = usable(mod_Kirmod.HUD_BARS) ? mod_Kirmod.HUD_BARS.getValue() : 0;
        boolean var8 = var7 == KirModuleHudBars.HIDE_HUNGER || var7 == KirModuleHudBars.HIDE_BOTH;
        boolean var9 = var7 == KirModuleHudBars.HIDE_ARMOR || var7 == KirModuleHudBars.HIDE_BOTH;

        if (v == 27 && var8)
        {
            return;
        }

//#if MC >= 1.0
        if (v == FOOD_V)
        {
            this.recordFood(x, y, u);
        }
        else if (v == 18 && u <= 25 && this.foodCells > 0 && usable(mod_Kirmod.SATURATION_DISPLAY)
            && mod_Kirmod.SATURATION_DISPLAY.getValue() == KirModuleSaturationDisplay.BAR_ABOVE)
        {
            y -= SATURATION_BAR_UP;
        }

//#endif
        if (v == 9 && u <= 34)
        {
            if (var9)
            {
                return;
            }

            if (var8 && KirCompat.ARMOR_ABOVE_HEARTS && !KirCompat.mountHealthShown(this.game.thePlayer))
            {
                // Into the food bar's place: right of the hearts, on their row.
                x += FOOD_SHIFT_X;
                y = KirCompat.scaledResolution(this.game).getScaledHeight() - FOOD_ROW_UP;
            }
        }

//#if MC < b1.0
        if (v == 0 && KirModuleHeartColor.isRedHeart(u) && usable(mod_Kirmod.HEART_COLOR))
//#else
        if (v == 0 && usable(mod_Kirmod.HARDCORE_HEARTS))
        {
            v = KirModuleHardcoreHearts.HARDCORE_ROW;
        }

        if ((v == 0 || v == KirModuleHardcoreHearts.HARDCORE_ROW) && KirModuleHeartColor.isRedHeart(u) && usable(mod_Kirmod.HEART_COLOR))
//#endif
        {
            int var10 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            int var11 = mod_Kirmod.HEART_COLOR.recoloredIcons(var10);

            if (var11 > 0)
            {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, var11);
                super.drawTexturedModalRect(x, y, u, v, width, height);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, var10);
                return;
            }
        }

        super.drawTexturedModalRect(x, y, u, v, width, height);
    }

//#if MC >= 1.0
    /** Draws a strip of the experience bar: the empty bar as it is, the filled part in XP Bar Color's color. */
    private void drawXpBar(int x, int y, int v, int width)
    {
        KirModuleXpBarColor var5 = mod_Kirmod.XP_BAR_COLOR;

        if (v == KirModuleXpBarColor.EMPTY_V)
        {
            this.xpBarY = y;
        }

        if (v != KirModuleXpBarColor.FILL_V || !usable(var5))
        {
            super.drawTexturedModalRect(x, y, 0, v, width, KirModuleXpBarColor.BAR_HEIGHT);
            return;
        }

        int var6 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int var7 = var5.greyIcons(var6);

        if (var7 <= 0)
        {
            super.drawTexturedModalRect(x, y, 0, v, width, KirModuleXpBarColor.BAR_HEIGHT);
            return;
        }

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var7);

        if (KirModuleXpBarColor.isRainbow(var5.getValue()))
        {
            // A column at a time, each its own hue.
            for (int var8 = 0; var8 < width; ++var8)
            {
                KirModuleXpBarColor.glTint(var5.tintAt(var8));
                super.drawTexturedModalRect(x + var8, y, var8, v, 1, KirModuleXpBarColor.BAR_HEIGHT);
            }
        }
        else
        {
            KirModuleXpBarColor.glTint(var5.tintAt(0));
            super.drawTexturedModalRect(x, y, 0, v, width, KirModuleXpBarColor.BAR_HEIGHT);
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, var6);
    }

    /**
     * Draws the level number again in XP Bar Color's color, over vanilla's green one: the same text at the same place
     * (centered, 6 above the bar), so it covers it. Only when this frame drew the bar, as vanilla draws the number with it.
     */
    private void renderXpLevel()
    {
        KirModuleXpBarColor var1 = mod_Kirmod.XP_BAR_COLOR;

        if (this.xpBarY < 0 || !usable(var1) || KirCompat.experienceLevel(this.game.thePlayer) <= 0)
        {
            return;
        }

        FontRenderer var2 = this.game.fontRenderer;
        String var3 = "" + KirCompat.experienceLevel(this.game.thePlayer);
        int var4 = (KirCompat.scaledResolution(this.game).getScaledWidth() - var2.getStringWidth(var3)) / 2;
        var2.drawString(var3, var4, this.xpBarY - 6, var1.textColor());
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

//#endif
//#if MC < 1.8
    public void renderGameOverlay(float var1, boolean var2, int var3, int var4)
    {
        this.xpBarY = -1;
//#if MC >= 1.0
        this.foodCells = 0;
//#endif
        super.renderGameOverlay(var1, var2, var3, var4);
//#else
    public void renderGameOverlay(float var1)
    {
        this.xpBarY = -1;
        this.foodCells = 0;
        super.renderGameOverlay(var1);
//#endif
//#if MC >= 1.0
        if (this.game.thePlayer != null)
        {
            renderXpLevel();
        }

//#endif
        renderOverlays(var1);
    }

    private void renderOverlays(float partialTicks)
    {
        if (this.game.thePlayer == null || this.game.theWorld == null)
        {
            return;
        }

        ScaledResolution var2 = KirCompat.scaledResolution(this.game);
        int var3 = var2.getScaledWidth();
        int var4 = var2.getScaledHeight();
        FontRenderer var5 = this.game.fontRenderer;

        GL11.glEnable(GL11.GL_BLEND);

//#if MC >= 1.0
        renderSpawnDisplay(var5, var3, var4);
        renderSaturationDisplay(var5, var3, var4);
//#endif
        renderNametagWalls(var5, var3, var4, partialTicks);
        mod_Kirmod.drawHud(this.game, var3, var4, partialTicks);
    }

//#if MC >= 1.0
    private void renderSpawnDisplay(FontRenderer font, int width, int height)
    {
        KirModuleSpawnDisplay var4 = mod_Kirmod.SPAWN_DISPLAY;

        if (!usable(var4))
        {
            return;
        }

        int[] var5 = var4.getSpawnPos();

        if (var5 == null)
        {
            return;
        }

        String var6 = "Spawn: " + var5[0] + ", " + var5[1] + ", " + var5[2];
        font.drawStringWithShadow(var6, 2, height - 20, 0xAAAAFF);
    }

    private void renderSaturationDisplay(FontRenderer font, int width, int height)
    {
        KirModuleSaturationDisplay var4 = mod_Kirmod.SATURATION_DISPLAY;

        if (!usable(var4))
        {
            return;
        }

        float var5 = var4.getSaturation();

        if (var4.getValue() != KirModuleSaturationDisplay.TEXT)
        {
            this.renderSaturationIcons(var5, height, var4.getValue() == KirModuleSaturationDisplay.BAR_ABOVE);
            return;
        }

        String var7 = "Sat: " + String.format("%.1f", Float.valueOf(var5));
        int var8 = width / 2 + 91 + 4;
        int var9 = height - 39;
        font.drawStringWithShadow(var7, var8, var9, 0xFFAA00);
    }

    /** Notes a food cell vanilla draws: each is its empty cell (16; 25 flashing, 133 with the hunger effect), then its food. */
    private void recordFood(int x, int y, int u)
    {
        if (u == FOOD_EMPTY_U || u == 25 || u == 133)
        {
            if (this.foodCells < FOOD_CELLS)
            {
                this.foodX[this.foodCells] = x;
                this.foodY[this.foodCells] = y;
                this.foodU[this.foodCells++] = -1;
            }
        }
        else if (this.foodCells > 0)
        {
            this.foodU[this.foodCells - 1] = u;
        }
    }

    /**
     * Saturation Display's bar above the hunger bar (above), or its tint over the hunger bar's own food. Two points of
     * saturation are one piece of food, as for hunger, filled from the right. Only over food cells this frame drew, so
     * not in Creative, on a mount, or with the hunger bar hidden.
     */
    private void renderSaturationIcons(float saturation, int height, boolean above)
    {
        if (this.foodCells == 0)
        {
            return;
        }

        int var4 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        KirCompat.bindTexture(this.game, KirCompat.ICONS_TEXTURE);
        GL11.glEnable(GL11.GL_BLEND);

        for (int var5 = 0; var5 < this.foodCells; ++var5)
        {
            int var6 = this.foodX[var5];
            int var7 = above ? height - FOOD_ROW_UP - SATURATION_BAR_UP : this.foodY[var5];
            int var8 = above ? FOOD_FULL_U : this.foodU[var5];
            float var9 = Math.max(0.0F, Math.min(1.0F, saturation / 2.0F - (float)var5));
            int var10 = var9 > 0.0F ? Math.max(1, Math.round(var9 * 9.0F)) : 0;

            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, SATURATION_BAR_ALPHA);

            if (above)
            {
                super.drawTexturedModalRect(var6, var7, FOOD_EMPTY_U, FOOD_V, 9, 9);
            }

            if (var10 == 0 || var8 < 0)
            {
                continue;
            }

            if (above)
            {
                super.drawTexturedModalRect(var6 + 9 - var10, var7, var8 + 9 - var10, FOOD_V, var10, 9);
            }

            // The food again, added to itself in gold: it brightens and keeps its shading and dark outline.
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glColor4f(1.0F, 0.85F, 0.1F, SATURATION_BAR_ALPHA);
            super.drawTexturedModalRect(var6 + 9 - var10, var7, var8 + 9 - var10, FOOD_V, var10, 9);
        }

        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        KirCompat.bindTexture(this.game, var4);
    }
//#endif

    private void renderNametagWalls(FontRenderer font, int width, int height, float partialTicks)
    {
        KirModuleNametagWalls var5 = mod_Kirmod.NAMETAG_WALLS;

        if (!usable(var5))
        {
            return;
        }

        double var6 = var5.getMaxDistance();

        if (var6 <= 0.0D)
        {
            return;
        }

        EntityPlayer var8 = this.game.thePlayer;
        List var9 = this.game.theWorld.playerEntities;

        for (int var10 = 0; var10 < var9.size(); ++var10)
        {
            EntityPlayer var11 = (EntityPlayer)var9.get(var10);

            if (var11 == var8)
            {
                continue;
            }

            double var12 = var11.getDistanceToEntity(var8);

            if (var12 > var6)
            {
                continue;
            }

            float[] var14 = projectToScreen(var8, var11, partialTicks, width, height);

            if (var14 != null)
            {
                String var15 = KirCompat.username(var11);
                int var16 = (int)var14[0] - font.getStringWidth(var15) / 2;
                int var17 = (int)var14[1];
                font.drawStringWithShadow(var15, var16, var17, 0xFFFFFF);
            }
        }
    }

    private static float[] projectToScreen(EntityPlayer camera, Entity target, float partialTicks, int screenWidth, int screenHeight)
    {
        double var6 = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * (double)partialTicks;
        double var8 = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * (double)partialTicks + (double)camera.getEyeHeight();
        double var10 = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * (double)partialTicks;

        double var12 = target.lastTickPosX + (target.posX - target.lastTickPosX) * (double)partialTicks;
//#if MC < 1.8
        double var14 = target.lastTickPosY + (target.posY - target.lastTickPosY) * (double)partialTicks + (double)target.height + 0.3D;
//#else
        double var14 = target.lastTickPosY + (target.posY - target.lastTickPosY) * (double)partialTicks + (double)target.height + 0.3D;
//#endif
        double var16 = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * (double)partialTicks;

        double var18 = var12 - var6;
        double var20 = var14 - var8;
        double var22 = var16 - var10;

        float var24 = camera.prevRotationYaw + (camera.rotationYaw - camera.prevRotationYaw) * partialTicks;
        float var25 = camera.prevRotationPitch + (camera.rotationPitch - camera.prevRotationPitch) * partialTicks;

        double var26 = Math.toRadians((double)(var24 + 180.0F));
        double var28 = Math.toRadians((double)(-var25));

        double var30 = Math.cos(var26);
        double var32 = Math.sin(var26);
        double var34 = Math.cos(var28);
        double var36 = Math.sin(var28);

        double var38 = var18 * var30 + var22 * var32;
        double var40 = -var18 * var32 + var22 * var30;

        double var42 = var20 * var34 - var40 * var36;
        double var44 = var20 * var36 + var40 * var34;

        if (var44 <= 0.1D)
        {
            return null;
        }

        double var46 = Math.toRadians(70.0D / 2.0D);
        double var48 = Math.tan(var46);
        double var50 = (double)screenWidth / (double)screenHeight;

        double var52 = (var38 / var44) / (var48 * var50);
        double var54 = -(var42 / var44) / var48;

        float var56 = (float)((var52 + 1.0D) * (double)screenWidth / 2.0D);
        float var58 = (float)((var54 + 1.0D) * (double)screenHeight / 2.0D);

        if (var56 < -50.0F || var56 > (float)(screenWidth + 50) || var58 < -50.0F || var58 > (float)(screenHeight + 50))
        {
            return null;
        }

        return new float[] {var56, var58};
    }
}
