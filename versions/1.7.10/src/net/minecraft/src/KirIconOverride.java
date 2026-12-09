package net.minecraft.src;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Kirmod's images drawn into vanilla's own icons, in place (what KirTerrainOverlay does in terrain.png before 1.5):
 * the Textures group (KirModuleTexture: ore outlines, Beta grass and cobblestone...) and Rubies (Ruby Ore, the Ruby
 * Block, and the ruby item, which is vanilla's unused textures/items/ruby.png).
 *
 * Minecraft 1.7.10's copy (as 1.6.4's, with the atlas' mipmap levels drawn too). 1.5's KirIconOverride had ModLoader stitch it in place of vanilla's icon; there is no
 * ModLoader hook for that from 1.6, so the icons stay vanilla's own and the image is drawn into the atlas where the
 * icon was stitched: after every stitch (startup and every resource reload, from mod_Kirmod.registerAnimation), and
 * again whenever a module is switched (update), so a change shows straight away. Switched off, the pack's own image is
 * read again and put back. A pack's animation of the icon is held while Kirmod's image is in its place.
 */
public class KirIconOverride
{
    /** terrain.png tile (KirModuleTexture's numbering, from before 1.5) and the 1.6 block icon that is that tile. */
    private static final Object[] TILE_ICONS = new Object[] {
        Integer.valueOf(0), "grass_top", Integer.valueOf(7), "brick", Integer.valueOf(16), "cobblestone",
        Integer.valueOf(19), "gravel", Integer.valueOf(32), "gold_ore", Integer.valueOf(33), "iron_ore",
        Integer.valueOf(34), "coal_ore", Integer.valueOf(36), "cobblestone_mossy", Integer.valueOf(50), "diamond_ore",
        Integer.valueOf(51), "redstone_ore", Integer.valueOf(65), "mob_spawner", Integer.valueOf(105), "glowstone",
        Integer.valueOf(160), "lapis_ore", Integer.valueOf(175), "end_stone",
        Integer.valueOf(210), "wool_colored_orange", Integer.valueOf(194), "wool_colored_magenta",
        Integer.valueOf(178), "wool_colored_light_blue", Integer.valueOf(162), "wool_colored_yellow",
        Integer.valueOf(146), "wool_colored_lime", Integer.valueOf(130), "wool_colored_pink",
        Integer.valueOf(114), "wool_colored_gray", Integer.valueOf(225), "wool_colored_silver",
        Integer.valueOf(209), "wool_colored_cyan", Integer.valueOf(193), "wool_colored_purple",
        Integer.valueOf(177), "wool_colored_blue", Integer.valueOf(161), "wool_colored_brown",
        Integer.valueOf(145), "wool_colored_green", Integer.valueOf(129), "wool_colored_red",
        Integer.valueOf(113), "wool_colored_black"
    };

    /** Rubies' icons: emerald ore (Ruby Ore, or the emerald ore outline), the emerald block and the emerald item. */
    private static final String EMERALD_ORE = "emerald_ore";
    private static final String EMERALD_BLOCK = "emerald_block";
    private static final String EMERALD_ITEM = "emerald";

    private static final Field UPLOADED_SPRITES = KirUtil.findField(TextureMap.class, "mapUploadedSprites");
    private static final Field ANIMATED_SPRITES = KirUtil.findField(TextureMap.class, "listAnimatedSprites");

    /** TextureMap.mipmapLevels (field_147636_j in 1.7's MCP). */
    private static final Field MIPMAP_LEVELS = KirUtil.findField(TextureMap.class, "field_147636_j");

    private static final List all = new ArrayList();
    private static boolean installed;

    private final String name;

    /** The terrain.png tile this icon is (for KirModuleTexture.getImage), or -1. */
    private final int tile;
    private final boolean item;

    /** Where the last stitch put the icon; null before the atlas was stitched, or if the icon isn't in it. */
    private TextureMap map;
    private TextureAtlasSprite sprite;

    /** The image drawn there, or null for the pack's own. */
    private String drawn;
    private boolean failed;

    /** Whether the pack animates the icon (the atlas ticks it), so the animation is held while Kirmod's image is there. */
    private boolean animated;

    private KirIconOverride(String name, int tile, boolean item)
    {
        this.name = name;
        this.tile = tile;
        this.item = item;
    }

    /** From mod_Kirmod.load (KirTextures.install), if a Textures group module or Rubies may draw into the icons. */
    static void install()
    {
        if (installed)
        {
            return;
        }

        installed = true;

        for (int var0 = 0; var0 < TILE_ICONS.length; var0 += 2)
        {
            all.add(new KirIconOverride((String)TILE_ICONS[var0 + 1], ((Integer)TILE_ICONS[var0]).intValue(), false));
        }

        all.add(new KirIconOverride(EMERALD_ORE, -1, false));
        all.add(new KirIconOverride(EMERALD_BLOCK, -1, false));
        all.add(new KirIconOverride(EMERALD_ITEM, -1, true));
    }

    /** The atlases were stitched again (startup, a resource reload): every icon holds the pack's image; draws Kirmod's. */
    static void stitched(Minecraft mc)
    {
        if (!installed || mc.getTextureManager() == null)
        {
            return;
        }

        TextureMap var1 = atlas(mc, false);
        TextureMap var2 = atlas(mc, true);
        Iterator var3 = all.iterator();

        while (var3.hasNext())
        {
            KirIconOverride var4 = (KirIconOverride)var3.next();
            var4.map = var4.item ? var2 : var1;
            var4.sprite = sprite(var4.map, var4.name);
            var4.animated = var4.sprite != null && animatedSprites(var4.map).contains(var4.sprite);
            var4.drawn = null;
            var4.failed = false;
        }

        update(mc);
    }

    private static TextureMap atlas(Minecraft mc, boolean items)
    {
        Object var2 = mc.getTextureManager().getTexture(items ? TextureMap.locationItemsTexture : TextureMap.locationBlocksTexture);
        return var2 instanceof TextureMap ? (TextureMap)var2 : null;
    }

    /** The icon the map stitched under name, or null (the map's missing image is not one of them). */
    private static TextureAtlasSprite sprite(TextureMap map, String name)
    {
        if (map == null || UPLOADED_SPRITES == null)
        {
            return null;
        }

        try
        {
            return (TextureAtlasSprite)((Map)UPLOADED_SPRITES.get(map)).get(name);
        }
        catch (Exception var3)
        {
            return null;
        }
    }

    private static List animatedSprites(TextureMap map)
    {
        try
        {
            List var1 = ANIMATED_SPRITES != null && map != null ? (List)ANIMATED_SPRITES.get(map) : null;
            return var1 != null ? var1 : new ArrayList();
        }
        catch (Exception var2)
        {
            return new ArrayList();
        }
    }

    /** 20 times a second (KirTextures.tick): redraws the icons whose module was switched. */
    static void update(Minecraft mc)
    {
        if (!installed)
        {
            return;
        }

        int var1 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        try
        {
            Iterator var2 = all.iterator();

            while (var2.hasNext())
            {
                ((KirIconOverride)var2.next()).draw(mc);
            }
        }
        finally
        {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, var1);
        }
    }

    /** The image to draw into this icon right now, or null for the pack's own. */
    private String image()
    {
        if (this.name.equals(EMERALD_ORE))
        {
            // Rubies' Ruby Ore, with or without Ore Outlines.
            boolean var1 = mod_Kirmod.ORE_OUTLINES.isOn();

            if (mod_Kirmod.RUBIES.showRubies())
            {
                return KirModuleRubies.TEXTURE_DIR + (var1 ? "ruby_ore_outline.png" : "ruby_ore.png");
            }

            return var1 ? KirModuleTexture.ORES_DIR + "emerald_outline.png" : null;
        }

        if (this.name.equals(EMERALD_BLOCK))
        {
            return mod_Kirmod.RUBIES.showRubies() ? KirModuleRubies.TEXTURE_DIR + "ruby_block.png" : null;
        }

        if (this.name.equals(EMERALD_ITEM))
        {
            return mod_Kirmod.RUBIES.showRubies() ? "/textures/items/ruby.png" : null;
        }

        return KirModuleTexture.getImage(this.tile);
    }

    /** Draws the image this icon should show now into the atlas, if it isn't there yet. */
    private void draw(Minecraft mc)
    {
        if (this.sprite == null || this.failed)
        {
            return;
        }

        String var2 = this.image();

        if (var2 == null ? this.drawn == null : var2.equals(this.drawn))
        {
            return;
        }

        int var3 = this.sprite.getIconWidth();
        int var4 = this.sprite.getIconHeight();
        int[] var5;

        try
        {
            var5 = var2 != null ? pixels(KirUtil.loadImage(var2), var3, var4) : this.packPixels(mc, var3, var4);
        }
        catch (Throwable var7)
        {
            // Logged once: retrying would spam the log every tick.
            this.failed = true;
            KirUtil.log("Could not draw " + (var2 != null ? var2 : "the pack's image") + " into " + this.name, var7);
            return;
        }

        try
        {
            // One array per mipmap level; func_147949_a makes the smaller levels from the first.
            int var8 = KirUtil.getInt(MIPMAP_LEVELS, this.map, 0);
            int[][] var9 = new int[var8 + 1][];
            var9[0] = var5;
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.map.getGlTextureId());
            TextureUtil.func_147955_a(TextureUtil.func_147949_a(var8, var3, var9), var3, var4, this.sprite.getOriginX(), this.sprite.getOriginY(), false, false);
        }
        catch (RuntimeException var7)
        {
            this.failed = true;
            KirUtil.log("Could not draw " + (var2 != null ? var2 : "the pack's image") + " into " + this.name, var7);
            return;
        }

        this.drawn = var2;

        if (this.animated)
        {
            // The atlas ticks its animated icons; this one is left out while Kirmod's image is in its place.
            List var6 = animatedSprites(this.map);
            var6.remove(this.sprite);

            if (var2 == null)
            {
                var6.add(this.sprite);
            }
        }
    }

    /** The pack's own pixels for the icon: the frame the atlas kept (animated icons), or the image read again. */
    private int[] packPixels(Minecraft mc, int width, int height) throws Exception
    {
        if (this.animated && this.sprite.getFrameCount() > 0)
        {
            return this.sprite.func_147965_a(0)[0];
        }

        InputStream var4 = mc.getResourceManager().getResource(new ResourceLocation("textures/" + (this.item ? "items/" : "blocks/") + this.name + ".png")).getInputStream();
        BufferedImage var5;

        try
        {
            var5 = ImageIO.read(var4);
        }
        finally
        {
            var4.close();
        }

        // An animation strip's first frame is its top square.
        return pixels(var5.getSubimage(0, 0, var5.getWidth(), Math.min(var5.getHeight(), var5.getWidth())), width, height);
    }

    /** The image scaled to the icon's size (the pack's tile size), as the atlas takes it. */
    private static int[] pixels(BufferedImage image, int width, int height)
    {
        BufferedImage var3 = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D var4 = var3.createGraphics();
        var4.drawImage(image, 0, 0, width, height, 0, 0, image.getWidth(), image.getHeight(), (ImageObserver)null);
        var4.dispose();
        return var3.getRGB(0, 0, width, height, (int[])null, 0, width);
    }
}
