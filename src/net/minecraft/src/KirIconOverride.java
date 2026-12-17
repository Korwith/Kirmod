//#if MC >= 1.5
package net.minecraft.src;

//#if MC < 1.6
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Kirmod's images drawn into vanilla's own icons, in place, from Minecraft 1.5 (what KirTerrainOverlay does in
 * terrain.png before 1.5): the Textures group (KirModuleTexture: ore outlines, Beta grass and cobblestone...)
 * and Rubies (Ruby Ore, the Ruby Block, and the ruby item, which is vanilla's unused textures/items/ruby.png).
 *
 * Each icon Kirmod may draw into is one of these, handed to the texture maps through
 * ModLoader.addCustomAnimationLogic, so the map stitches it in place of vanilla's TextureStitched. When the map
 * is stitched (startup, a texture pack change) init() gets the icon's place in the atlas and draws the image
 * there, scaled to the pack's tile size; update() redraws it when a module is switched, so a change shows
 * straight away like before 1.5, and puts the pack's own image back when the module is switched off.
 *
 * Forge's ModLoader has no addCustomAnimationLogic: there the icons go to TextureMap.setTextureEntry (Forge's)
 * from a TextureStitchEvent.Pre listener, as the map forgets its icons at the start of every stitch. Forge's
 * classes are only reached by reflection, so the mod builds against ModLoader alone.
 */
public class KirIconOverride extends TextureStitched
{
    /** terrain.png tile (KirModuleTexture's numbering, from before 1.5) and the 1.5 icon that is that tile. */
    private static final Object[] TILE_ICONS = new Object[] {
        Integer.valueOf(0), "grass_top", Integer.valueOf(7), "brick", Integer.valueOf(16), "stonebrick",
        Integer.valueOf(19), "gravel", Integer.valueOf(32), "oreGold", Integer.valueOf(33), "oreIron",
        Integer.valueOf(34), "oreCoal", Integer.valueOf(36), "stoneMoss", Integer.valueOf(50), "oreDiamond",
        Integer.valueOf(51), "oreRedstone", Integer.valueOf(65), "mobSpawner", Integer.valueOf(105), "lightgem",
        Integer.valueOf(160), "oreLapis", Integer.valueOf(175), "whiteStone",
        Integer.valueOf(210), "cloth_1", Integer.valueOf(194), "cloth_2", Integer.valueOf(178), "cloth_3",
        Integer.valueOf(162), "cloth_4", Integer.valueOf(146), "cloth_5", Integer.valueOf(130), "cloth_6",
        Integer.valueOf(114), "cloth_7", Integer.valueOf(225), "cloth_8", Integer.valueOf(209), "cloth_9",
        Integer.valueOf(193), "cloth_10", Integer.valueOf(177), "cloth_11", Integer.valueOf(161), "cloth_12",
        Integer.valueOf(145), "cloth_13", Integer.valueOf(129), "cloth_14", Integer.valueOf(113), "cloth_15"
    };

    /** Rubies' icons: emerald ore (Ruby Ore, or the emerald ore outline), the emerald block and the emerald item. */
    private static final String EMERALD_ORE = "oreEmerald";
    private static final String EMERALD_BLOCK = "blockEmerald";
    private static final String EMERALD_ITEM = "emerald";

    private static final List all = new ArrayList();
    private static boolean installed;

    /** TextureMap.textureType: 0 for terrain.png's map, 1 for items.png's. */
    private static final Field TEXTURE_TYPE = KirUtil.findField(TextureMap.class, "textureType");

    /** Whether the icons go to Forge's texture maps (TextureStitchEvent.Pre) rather than ModLoader. */
    private static boolean forge;

    /** The terrain.png tile this icon is (for KirModuleTexture.getImage), or -1. */
    private final int tile;

    /** The atlas place from the last stitch; null before the icon was stitched. */
    private Texture sheet;
    private int x;
    private int y;
    private boolean turned;

    /** The image drawn there, or null for the pack's own. */
    private String drawn;
    private boolean failed;

    private KirIconOverride(String name, int tile)
    {
        super(name);
        this.tile = tile;
    }

    /** Hands the icons to ModLoader; before the texture maps are first stitched (mod_Kirmod.load). */
    static void install()
    {
        if (installed)
        {
            return;
        }

        installed = true;
        forge = listenToForge();

        for (int var0 = 0; var0 < TILE_ICONS.length; var0 += 2)
        {
            add(new KirIconOverride((String)TILE_ICONS[var0 + 1], ((Integer)TILE_ICONS[var0]).intValue()));
        }

        add(new KirIconOverride(EMERALD_ORE, -1));
        add(new KirIconOverride(EMERALD_BLOCK, -1));
        add(new KirIconOverride(EMERALD_ITEM, -1));
    }

    private static void add(KirIconOverride icon)
    {
        all.add(icon);

        if (!forge)
        {
            ModLoader.addCustomAnimationLogic(icon.getIconName(), icon);
        }
    }

    /**
     * Under Forge, listens for TextureStitchEvent.Pre to hand the icons to each map as it stitches; true if it
     * does. False without Forge (ModLoader's addCustomAnimationLogic is there instead).
     */
    private static boolean listenToForge()
    {
        final Class var0;

        try
        {
            var0 = Class.forName("net.minecraftforge.client.event.TextureStitchEvent$Pre");
        }
        catch (ClassNotFoundException var9)
        {
            return false;
        }

        try
        {
            Class var1 = Class.forName("net.minecraftforge.event.EventBus");
            Class var2 = Class.forName("net.minecraftforge.event.IEventListener");
            Class var3 = Class.forName("net.minecraftforge.event.EventPriority");
            Object var4 = Class.forName("net.minecraftforge.common.MinecraftForge").getField("EVENT_BUS").get((Object)null);
            Field var5 = var1.getDeclaredField("busID");
            var5.setAccessible(true);
            final Field var6 = var0.getField("map");
            final Method var7 = TextureMap.class.getMethod("setTextureEntry", new Class[] {String.class, TextureStitched.class});

            // The Pre event's listener list, from an event made only to reach it (EventBus.register would need
            // a method annotated with Forge's ForgeSubscribe).
            Object var8 = var0.getConstructor(new Class[] {TextureMap.class}).newInstance(new Object[] {null});
            Object var10 = var0.getMethod("getListenerList", new Class[0]).invoke(var8, new Object[0]);
            Object var11 = Proxy.newProxyInstance(var2.getClassLoader(), new Class[] {var2}, new InvocationHandler()
            {
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
                {
                    if (method.getDeclaringClass() == Object.class)
                    {
                        String name = method.getName();
                        return name.equals("equals") ? Boolean.valueOf(proxy == args[0])
                            : name.equals("hashCode") ? Integer.valueOf(System.identityHashCode(proxy))
                            : "KirIconOverride's TextureStitchEvent.Pre listener";
                    }

                    if (var0.isInstance(args[0]))
                    {
                        stitching((TextureMap)var6.get(args[0]), var7);
                    }

                    return null;
                }
            });
            var10.getClass().getMethod("register", new Class[] {Integer.TYPE, var3, var2})
                .invoke(var10, new Object[] {Integer.valueOf(var5.getInt(var4)), Enum.valueOf(var3, "NORMAL"), var11});
            return true;
        }
        catch (Throwable var12)
        {
            // Kirmod's images just aren't drawn into the icons; everything else works.
            KirUtil.log("Could not listen for Forge's texture stitching", var12);
            return true;
        }
    }

    /** Forge: a texture map is about to stitch; hands it the icons that are its own (the emerald item's map is items.png). */
    private static void stitching(TextureMap map, Method setTextureEntry)
    {
        if (map == null)
        {
            return;
        }

        boolean var2 = KirUtil.getInt(TEXTURE_TYPE, map, 0) == 1;
        Iterator var3 = all.iterator();

        while (var3.hasNext())
        {
            KirIconOverride var4 = (KirIconOverride)var3.next();

            if (var4.getIconName().equals(EMERALD_ITEM) == var2)
            {
                try
                {
                    setTextureEntry.invoke(map, new Object[] {var4.getIconName(), var4});
                }
                catch (Throwable var6)
                {
                    KirUtil.log("Could not hand " + var4.getIconName() + " to Forge's texture map", var6);
                }
            }
        }
    }

    /** The image to draw into this icon right now, or null for the pack's own. */
    private String image()
    {
        String var1 = this.getIconName();

        if (var1.equals(EMERALD_ORE))
        {
            // Rubies' Ruby Ore, with or without Ore Outlines.
            boolean var2 = mod_Kirmod.ORE_OUTLINES.isOn();

            if (mod_Kirmod.RUBIES.showRubies())
            {
                return KirModuleRubies.TEXTURE_DIR + (var2 ? "ruby_ore_outline.png" : "ruby_ore.png");
            }

            return var2 ? KirModuleTexture.ORES_DIR + "emerald_outline.png" : null;
        }

        if (var1.equals(EMERALD_BLOCK))
        {
            return mod_Kirmod.RUBIES.showRubies() ? KirModuleRubies.TEXTURE_DIR + "ruby_block.png" : null;
        }

        if (var1.equals(EMERALD_ITEM))
        {
            return mod_Kirmod.RUBIES.showRubies() ? "/textures/items/ruby.png" : null;
        }

        return KirModuleTexture.getImage(this.tile);
    }

    /** The map has stitched this icon: remembers where it went and draws the image (uploaded with the map). */
    public void init(Texture par1Texture, List par2List, int par3, int par4, int par5, int par6, boolean par7)
    {
        super.init(par1Texture, par2List, par3, par4, par5, par6, par7);
        this.sheet = par1Texture;
        this.x = par3;
        this.y = par4;
        this.turned = par7;
        this.drawn = null;
        this.failed = false;
        this.draw();
    }

    /**
     * Draws the image this icon should show now into the atlas if it isn't there yet; true if it drew. The pack's
     * own image is put back from the frame the map loaded.
     */
    private boolean draw()
    {
        if (this.sheet == null || this.textureList == null || this.textureList.isEmpty() || this.failed)
        {
            return false;
        }

        String var1 = this.image();

        if (var1 == null ? this.drawn == null : var1.equals(this.drawn))
        {
            return false;
        }

        Texture var2 = (Texture)this.textureList.get(0);

        try
        {
            if (var1 != null)
            {
                var2 = scaled(var1, var2.getWidth(), var2.getHeight());
            }
        }
        catch (Throwable var4)
        {
            // Logged once: retrying would spam the log every tick.
            this.failed = true;
            KirUtil.log("Could not draw " + var1 + " into " + this.getIconName(), var4);
            return false;
        }

        this.sheet.copyFrom(this.x, this.y, var2, this.turned);
        this.drawn = var1;
        return true;
    }

    /** The image, scaled to the icon's size (the pack's tile size), as a texture the atlas can copy from. */
    private static Texture scaled(String path, int width, int height) throws Exception
    {
        BufferedImage var3 = KirUtil.loadImage(path);
        BufferedImage var4 = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D var5 = var4.createGraphics();
        var5.drawImage(var3, 0, 0, width, height, 0, 0, var3.getWidth(), var3.getHeight(), (ImageObserver)null);
        var5.dispose();
        // Type 2 is a texture of the CPU only (no OpenGL texture), as the maps load their frames.
        return new Texture(path, 2, width, height, 10496, 6408, 9728, 9728, var4);
    }

    /** 20 times a second (KirTextures.tick): redraws the icons whose module was switched. */
    static void update(Minecraft mc)
    {
        Set var1 = null;
        Iterator var2 = all.iterator();

        while (var2.hasNext())
        {
            KirIconOverride var3 = (KirIconOverride)var2.next();

            if (var3.draw())
            {
                if (var1 == null)
                {
                    var1 = new HashSet();
                }

                var1.add(var3.sheet);
            }
        }

        if (var1 != null)
        {
            Iterator var4 = var1.iterator();

            while (var4.hasNext())
            {
                ((Texture)var4.next()).uploadTexture();
            }
        }
    }

    /** Animations: none (Kirmod's images are still), unless the pack animates the icon and nothing is drawn. */
    public void updateAnimation()
    {
        if (this.drawn == null)
        {
            super.updateAnimation();
        }
    }
}
//#else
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
 * From 1.6. 1.5's KirIconOverride had ModLoader stitch it in place of vanilla's icon; there is no ModLoader hook for
 * that from 1.6, so the icons stay vanilla's own and the image is drawn into the atlas where the icon was stitched
 * (1.7 also draws the atlas' mipmap levels): after every stitch (startup and every resource reload, from
 * mod_Kirmod.registerAnimation), and again whenever a module is switched (update), so a change shows straight away.
 * From 1.8 blocks and items share one atlas, whose icons are named "minecraft:blocks/NAME" and "minecraft:items/NAME".
 * Switched off, the pack's own image is read again and put back. A pack's animation of the icon is held while
 * Kirmod's image is in its place.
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
//#if MC >= 1.7 && MC < 1.8

    /** TextureMap.mipmapLevels (field_147636_j in 1.7's MCP). */
    private static final Field MIPMAP_LEVELS = KirUtil.findField(TextureMap.class, "field_147636_j");
//#elif MC >= 1.8

    private static final Field MIPMAP_LEVELS = KirUtil.findField(TextureMap.class, "mipmapLevels");
//#endif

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
//#if MC < 1.8
            var4.sprite = sprite(var4.map, var4.name);
//#else
            var4.sprite = sprite(var4.map, "minecraft:" + (var4.item ? "items/" : "blocks/") + var4.name);
//#endif
            var4.animated = var4.sprite != null && animatedSprites(var4.map).contains(var4.sprite);
            var4.drawn = null;
            var4.failed = false;
        }

        update(mc);
    }

    private static TextureMap atlas(Minecraft mc, boolean items)
    {
//#if MC < 1.8
        Object var2 = mc.getTextureManager().getTexture(items ? TextureMap.locationItemsTexture : TextureMap.locationBlocksTexture);
//#else
        Object var2 = mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture);
//#endif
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

//#if MC < 1.7
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.map.getGlTextureId());
        TextureUtil.uploadTextureSub(var5, var3, var4, this.sprite.getOriginX(), this.sprite.getOriginY(), false, false);
//#else
        try
        {
            // One array per mipmap level; func_147949_a makes the smaller levels from the first.
            int var8 = KirUtil.getInt(MIPMAP_LEVELS, this.map, 0);
            int[][] var9 = new int[var8 + 1][];
            var9[0] = var5;
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.map.getGlTextureId());
//#if MC < 1.8
            TextureUtil.func_147955_a(TextureUtil.func_147949_a(var8, var3, var9), var3, var4, this.sprite.getOriginX(), this.sprite.getOriginY(), false, false);
//#else
            TextureUtil.uploadTextureMipmap(TextureUtil.generateMipmapData(var8, var3, var9), var3, var4, this.sprite.getOriginX(), this.sprite.getOriginY(), false, false);
//#endif
        }
        catch (RuntimeException var7)
        {
            this.failed = true;
            KirUtil.log("Could not draw " + (var2 != null ? var2 : "the pack's image") + " into " + this.name, var7);
            return;
        }

//#endif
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
//#if MC < 1.7
            return this.sprite.getFrameTextureData(0);
//#elif MC < 1.8
            return this.sprite.func_147965_a(0)[0];
//#else
            return this.sprite.getFrameTextureData(0)[0];
//#endif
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
//#endif
//#endif
