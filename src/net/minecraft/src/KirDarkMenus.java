package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Dark Theme for vanilla's own screens (1.37): the main menu (buttons and logo), the pause menu, Options,
 * Video Settings, Controls, the world and server lists and every other vanilla screen get the look of
 * Kirpack Dark.
 *
 * Those screens are vanilla classes, so nothing is drawn differently: while Dark Theme is on, the textures
 * they draw with are changed instead. In gui.png the normal button rows (v 66 to 85) and the language
 * button (v 106 to 125) are darkened by a share of the Dark Theme Tint (5/8 of it, so the default 80% gives
 * Kirpack Dark's half brightness), leaving hovered and disabled buttons as they are; the logo
 * (title/mclogo.png) is darkened the same way; background.png (the dirt behind menus) becomes Kirpack
 * Dark's grey stone (kirmod/dark/background.png). The HUD never draws from those parts of gui.png.
 *
 * The textures stay changed for as long as the theme is on, whichever screen is open. (Before, they were
 * changed only while a settings screen was open; ModLoader runs its hooks after the frame is drawn, so a
 * screen's first frame was always drawn with the previous screen's textures.) They are written again when
 * the theme, the tint or the pack changes, right after Kirmod reloads the textures (reapply), before every
 * frame while a screen is open (KirFrameHook; the logo when the main menu opens) and 20 times a second from
 * KirTexturePacks' tick: that covers textures reloaded behind Kirmod's back (F3+T, OptiFine's video settings).
 *
 * Since 1.37 the container screens are darkened too: chests (container.png), the furnace, dispenser,
 * crafting table, inventory, enchanting table, brewing stand, villager trading, the creative inventory and,
 * where the version has them, the anvil, beacon, hopper and horse. Their panels are darkened by the whole
 * Dark Theme Tint (not 5/8 of it like the buttons), so every container looks the same as the plugins'
 * screens, which KirTheme coats by the whole tint; a plugin that coats a vanilla panel over that adds
 * nothing (boundTextureKeep). The sprites drawn over the panels (the furnace's flame and arrow, the
 * brewing stand's arrow and bubbles, the trading screen's page buttons and its crossed-out arrow) keep
 * their colors, like items do, but the panel grey they sit on in the texture is darkened like the panel
 * (Kirpack Dark does the same): otherwise each one is drawn in a light grey box. Those
 * textures are written when a container screen opens (before its first frame) and once a second while one
 * is open, not every frame, as there are many of them and they are large in HD packs. A texture the version
 * doesn't have (the hopper before 1.5, say) is skipped.
 */
public class KirDarkMenus
{
    private static final String GUI = "/gui/gui.png";

    /** gui.png's normal button rows and language button, the menu background and the logo. */
    private static final Patch BUTTONS = new Patch(GUI, 0, 66, 200, 20, null);
    private static final Patch LANGUAGE = new Patch(GUI, 0, 106, 20, 20, null);
    private static final Patch BACKGROUND = new Patch("/gui/background.png", 0, 0, 0, 0, KirModuleChests.TEXTURE_DIR + "dark/background.png");
    private static final Patch LOGO = new Patch("/title/mclogo.png", 0, 0, 0, 0, null);

    /** How a part is darkened: all of it; only its grey pixels (not white); only the pixels in its corner's color. */
    private static final int ALL = 0;
    private static final int GREYS = 1;
    private static final int BACKING = 2;

    /** The container screens' panels (1.37), in 256ths like gui.png. */
    private static final Patch[] CONTAINERS = new Patch[] {
        new Patch("/gui/container.png", 0, 0, 176, 222, null),
        new Patch("/gui/furnace.png", 0, 0, 176, 166, null),
        // The flame and the progress arrow: their greys (the backing, the flame's outline, the arrow's
        // shadow) are darkened, the flame's colors and the white arrow kept.
        new Patch("/gui/furnace.png", 176, 0, 24, 31, null, GREYS),
        new Patch("/gui/trap.png", 0, 0, 176, 166, null),
        new Patch("/gui/crafting.png", 0, 0, 176, 166, null),
        new Patch("/gui/inventory.png", 0, 0, 176, 166, null),
        // The potion effects' backgrounds beside the inventory; their icons below are left alone.
        new Patch("/gui/inventory.png", 0, 166, 140, 32, null),
        // The panel and the three enchantment buttons below it.
        new Patch("/gui/enchant.png", 0, 0, 176, 223, null),
        new Patch("/gui/alchemy.png", 0, 0, 176, 166, null),
        // The brewing arrow and the bubbles: white on panel grey.
        new Patch("/gui/alchemy.png", 176, 0, 21, 29, null, GREYS),
        new Patch("/gui/trading.png", 0, 0, 176, 166, null),
        // The page buttons (normal, hovered, disabled; next above previous): only the panel grey around
        // them, the buttons themselves stay as they are, like Kirpack Dark's.
        new Patch("/gui/trading.png", 176, 0, 36, 38, null, BACKING),
        // The crossed-out arrow over a trade the villager no longer offers (1.4 on): the grey arrow and the
        // backing are darkened, the red cross kept.
        new Patch("/gui/trading.png", 212, 0, 28, 21, null, GREYS),
        // The creative inventory: its tabs and scroll knob, and each tab's panel.
        new Patch("/gui/allitems.png", 0, 0, 0, 0, null),
        new Patch("/gui/creative_inv/list_items.png", 0, 0, 0, 0, null),
        new Patch("/gui/creative_inv/search.png", 0, 0, 0, 0, null),
        new Patch("/gui/creative_inv/survival_inv.png", 0, 0, 0, 0, null),
        // Containers of later versions (skipped where the version has no such texture).
        new Patch("/gui/repair.png", 0, 0, 176, 166, null),
        new Patch("/gui/beacon.png", 0, 0, 229, 219, null),
        new Patch("/gui/hopper.png", 0, 0, 176, 133, null),
        new Patch("/gui/horse.png", 0, 0, 176, 166, null)
    };

    private static final Patch[] PATCHES;

    static
    {
        PATCHES = new Patch[4 + CONTAINERS.length];
        PATCHES[0] = BUTTONS;
        PATCHES[1] = LANGUAGE;
        PATCHES[2] = BACKGROUND;
        PATCHES[3] = LOGO;
        System.arraycopy(CONTAINERS, 0, PATCHES, 4, CONTAINERS.length);
    }

    /** The texture pack the images were read from. */
    private static Object pack;

    /** What the textures hold now: "dark/<tint alpha>", or null for the pack's own pixels. */
    private static String applied;

    /** The GL textures darkened now (gui.png's button rows, the container panels), and how much each keeps. */
    private static int[] darkTextures = new int[0];
    private static float[] darkKeeps = new float[0];

    private static boolean failed;

    /** The screen open at the last update, to notice a new one. */
    private static GuiScreen lastScreen;

    /** Ticks since the container textures were last written while a container screen was open. */
    private static int containerTicks;

    /**
     * Every frame, right before it is drawn (mod_Kirmod.beforeFrame; without the frame hook, after it from
     * KirModuleDarkTheme.update). Rewritten while a screen is open; the logo when the main menu opens, the
     * container panels when a container screen opens.
     */
    static void update(Minecraft mc)
    {
        GuiScreen var1 = mc.currentScreen;
        boolean var2 = var1 != lastScreen;
        lastScreen = var1;
        apply(mc, var1 != null, var2 && var1 instanceof GuiMainMenu, var2 && var1 instanceof GuiContainer);
    }

    /** 20 times a second, also at the main menu (KirTexturePacks' tick hook). */
    static void tick(Minecraft mc)
    {
        if (mod_Kirmod.DARK_THEME.enabled)
        {
            boolean var1 = false;

            if (mc.currentScreen instanceof GuiContainer)
            {
                if (++containerTicks >= 20)
                {
                    containerTicks = 0;
                    var1 = true;
                }
            }
            else
            {
                containerTicks = 0;
            }

            apply(mc, true, mc.currentScreen instanceof GuiMainMenu, var1);
        }
    }

    /** Right after the textures were reloaded (a pack change, F3 + T), before anything is drawn. */
    static void reapply(Minecraft mc)
    {
        applied = null;

        if (mod_Kirmod.DARK_THEME.enabled)
        {
            apply(mc, true, true, true);
        }
    }

    /**
     * Puts the textures in the state the theme wants. refresh writes them even if they should be in it
     * already (the pack may have uploaded its own again); the logo is only refreshed with refreshLogo, as
     * it is only seen at the main menu and is the largest, and the container panels with refreshContainers.
     */
    private static void apply(Minecraft mc, boolean refresh, boolean refreshLogo, boolean refreshContainers)
    {
        if (failed || !KirCompat.texturesReady(mc))
        {
            return;
        }

        try
        {
            Object var4 = KirCompat.selectedPack(mc);

            if (!var4.equals(pack))
            {
                // A new pack has uploaded its own textures, undarkened.
                pack = var4;
                applied = null;

                for (int var5 = 0; var5 < PATCHES.length; ++var5)
                {
                    PATCHES[var5].forget();
                }
            }

            boolean var6 = KirTheme.isDark();
            String var7 = var6 ? "dark/" + KirTheme.coatAlpha() : null;
            boolean var8 = var7 == null ? applied != null : !var7.equals(applied);

            if (!var8 && (!refresh || !var6))
            {
                return;
            }

            // Buttons, background and logo: 5/8 of the tint (Kirpack Dark's half brightness at the default 80%).
            // Container panels: the whole tint, like the plugins' coated panels.
            float var9 = var6 ? 1.0F - 0.625F * KirTheme.coatAlpha() / 255.0F : 1.0F;
            float var13 = var6 ? KirTheme.keep() : 1.0F;
            int var10 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

            try
            {
                BUTTONS.write(mc, var6, var9);
                LANGUAGE.write(mc, var6, var9);
                BACKGROUND.write(mc, var6, var9);

                if (var8 || refreshLogo)
                {
                    LOGO.write(mc, var6, var9);
                }

                if (var8 || refreshContainers)
                {
                    for (int var11 = 0; var11 < CONTAINERS.length; ++var11)
                    {
                        CONTAINERS[var11].writeSafely(mc, var6, var13);
                    }
                }
            }
            finally
            {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, var10);
            }

            applied = var7;
            setDarkTextures(mc, var6, var9, var13);
        }
        catch (Throwable var12)
        {
            failed = true;
            darkTextures = new int[0];
            darkKeeps = new float[0];
            KirUtil.log("Could not apply the Dark Theme to the menus", var12);
        }
    }

    /**
     * Notes the GL textures holding darkened pixels and how much each keeps: gui.png (buttonKeep) and every
     * container texture that could be written (containerKeep). None while the theme is off.
     */
    private static void setDarkTextures(Minecraft mc, boolean dark, float buttonKeep, float containerKeep)
    {
        if (!dark)
        {
            darkTextures = new int[0];
            darkKeeps = new float[0];
            return;
        }

        int[] var4 = new int[1 + CONTAINERS.length];
        float[] var5 = new float[var4.length];
        int var6 = 0;
        var4[var6] = KirCompat.textureId(mc, GUI);
        var5[var6++] = buttonKeep;

        for (int var7 = 0; var7 < CONTAINERS.length; ++var7)
        {
            if (CONTAINERS[var7].written && !CONTAINERS[var7].broken)
            {
                var4[var6] = KirCompat.textureId(mc, CONTAINERS[var7].texture);
                var5[var6++] = containerKeep;
            }
        }

        int[] var8 = new int[var6];
        float[] var9 = new float[var6];
        System.arraycopy(var4, 0, var8, 0, var6);
        System.arraycopy(var5, 0, var9, 0, var6);
        // Keeps first: boundTextureKeep reads the ids and indexes the keeps.
        darkKeeps = var9;
        darkTextures = var8;
    }

    /**
     * How much of its brightness the bound texture already keeps: below 1 while gui.png (its button rows)
     * or a container texture (its panel) is bound and darkened. KirTheme.textureColor and coatPanel divide
     * by it, so plugin surfaces drawn from those textures aren't darkened twice.
     */
    static float boundTextureKeep()
    {
        int[] var0 = darkTextures;
        float[] var3 = darkKeeps;

        if (var0.length == 0 || var3.length < var0.length)
        {
            return 1.0F;
        }

        int var1 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        for (int var2 = 0; var2 < var0.length; ++var2)
        {
            if (var0[var2] == var1)
            {
                return var3[var2];
            }
        }

        return 1.0F;
    }

    /** One part of a texture: darkened (or replaced by darkImage) with the theme on, the pack's own with it off. */
    private static class Patch
    {
        final String texture;

        /** The part, in 256ths of the texture's width (gui.png's layout); w 0 is the whole texture. */
        private final int u;
        private final int v;
        private final int w;
        private final int h;

        /** Shown instead of the pack's pixels when dark, or null to darken the pack's. */
        private final String darkImage;

        /** Which of its pixels are darkened: ALL, GREYS or BACKING. */
        private final int mode;

        /** The texture couldn't be read or written (a pack without it, say): left as it is from then on. */
        boolean broken;

        /** Whether the texture has been written since the pack was read (so its GL texture holds our pixels). */
        boolean written;

        private BufferedImage packImage;
        private BufferedImage darkSource;

        /** The last pixels written, and what they were made for, so nothing is made again every frame. */
        private ByteBuffer buffer;
        private String bufferKey;

        Patch(String texture, int u, int v, int w, int h, String darkImage)
        {
            this(texture, u, v, w, h, darkImage, ALL);
        }

        Patch(String texture, int u, int v, int w, int h, String darkImage, int mode)
        {
            this.texture = texture;
            this.u = u;
            this.v = v;
            this.w = w;
            this.h = h;
            this.darkImage = darkImage;
            this.mode = mode;
        }

        void forget()
        {
            this.broken = false;
            this.written = false;
            this.packImage = null;
            this.bufferKey = null;
        }

        /** write, for a texture a pack may not have: a failure leaves this one patch out instead of the theme. */
        void writeSafely(Minecraft mc, boolean dark, float keep)
        {
            if (this.broken)
            {
                return;
            }

            try
            {
                this.write(mc, dark, keep);
            }
            catch (Throwable var5)
            {
                this.broken = true;

                // A texture this version (or pack) doesn't have at all is just left out, without a log entry.
                if (this.packImage != null || var5.getMessage() == null || !var5.getMessage().startsWith("Image not found"))
                {
                    KirUtil.log("Could not apply the Dark Theme to " + this.texture, var5);
                }
            }
        }

        void write(Minecraft mc, boolean dark, float keep) throws Exception
        {
            if (this.packImage == null)
            {
                this.packImage = KirUtil.loadImage(this.texture);
                this.bufferKey = null;
            }

            GL11.glBindTexture(GL11.GL_TEXTURE_2D, KirCompat.textureId(mc, this.texture));
            int var4 = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int var5 = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            float var6 = var4 / 256.0F;
            int var7 = this.w == 0 ? var4 : Math.round(this.w * var6);
            int var8 = this.w == 0 ? var5 : Math.round(this.h * var6);
            String var9 = dark + "/" + keep + "/" + var4 + "x" + var5;

            if (!var9.equals(this.bufferKey))
            {
                BufferedImage var10;
                float var11 = 1.0F;

                if (dark && this.darkImage != null)
                {
                    if (this.darkSource == null)
                    {
                        this.darkSource = KirUtil.loadImage(this.darkImage);
                    }

                    var10 = this.darkSource;
                }
                else
                {
                    float var12 = this.packImage.getWidth() / 256.0F;
                    var10 = this.w == 0 ? this.packImage : this.packImage.getSubimage(Math.round(this.u * var12), Math.round(this.v * var12), Math.round(this.w * var12), Math.round(this.h * var12));

                    if (dark)
                    {
                        var11 = keep;
                    }
                }

                this.buffer = toBuffer(scaled(var10, var7, var8), var11, var11 == 1.0F ? ALL : this.mode);
                this.bufferKey = var9;
            }

            this.buffer.rewind();
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, Math.round(this.u * var6), Math.round(this.v * var6), var7, var8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, this.buffer);
            this.written = true;
        }
    }

    private static BufferedImage scaled(BufferedImage image, int width, int height)
    {
        if (image.getWidth() == width && image.getHeight() == height)
        {
            return image;
        }

        BufferedImage var3 = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D var4 = var3.createGraphics();
        var4.drawImage(image, 0, 0, width, height, (java.awt.image.ImageObserver)null);
        var4.dispose();
        return var3;
    }

    /**
     * RGBA bytes, each color channel times keep: of every pixel (ALL), of the grey ones short of white (GREYS:
     * a sprite's panel-grey backing and shading, not its colors or white), or of the ones in the image's
     * top left pixel's color (BACKING: the panel grey around a sprite that is grey itself).
     */
    private static ByteBuffer toBuffer(BufferedImage image, float keep, int mode)
    {
        int var2 = image.getWidth();
        int var3 = image.getHeight();
        int[] var4 = image.getRGB(0, 0, var2, var3, (int[])null, 0, var2);
        ByteBuffer var5 = ByteBuffer.allocateDirect(var4.length * 4);
        int var8 = var4.length == 0 ? 0 : var4[0];

        for (int var6 = 0; var6 < var4.length; ++var6)
        {
            int var7 = var4[var6];
            float var9 = keep;

            if (mode == GREYS && !isGrey(var7) || mode == BACKING && !isNear(var7, var8))
            {
                var9 = 1.0F;
            }

            var5.put((byte)Math.round((var7 >> 16 & 255) * var9)).put((byte)Math.round((var7 >> 8 & 255) * var9)).put((byte)Math.round((var7 & 255) * var9)).put((byte)(var7 >>> 24));
        }

        var5.flip();
        return var5;
    }

    /** An opaque grey (its channels within 12 of each other) darker than near-white. */
    private static boolean isGrey(int argb)
    {
        int var1 = argb >> 16 & 255;
        int var2 = argb >> 8 & 255;
        int var3 = argb & 255;
        int var4 = Math.max(var1, Math.max(var2, var3));
        return (argb >>> 24) != 0 && var4 - Math.min(var1, Math.min(var2, var3)) <= 12 && var4 < 240;
    }

    /** Both opaque and each channel within 6 of the other's. */
    private static boolean isNear(int argb, int other)
    {
        return (argb >>> 24) != 0 && (other >>> 24) != 0 && Math.abs((argb >> 16 & 255) - (other >> 16 & 255)) <= 6 && Math.abs((argb >> 8 & 255) - (other >> 8 & 255)) <= 6 && Math.abs((argb & 255) - (other & 255)) <= 6;
    }
}
