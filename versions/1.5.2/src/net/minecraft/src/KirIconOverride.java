package net.minecraft.src;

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
        BufferedImage var3 = ModLoader.loadImage(Minecraft.getMinecraft().renderEngine, path);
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
