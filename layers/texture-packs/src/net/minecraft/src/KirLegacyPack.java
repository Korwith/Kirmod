package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * One of Kirmod's bundled texture packs, from Minecraft 1.5 on (layers/texture-packs, shared by 1.5.2, 1.6.4 and
 * 1.7.10). The bundled packs are 1.3/1.4 texture packs, in kirmod/texturepacks/PACK/ and listed in
 * kirmod/texturepacks/index.txt: every block is a tile of the pack's terrain.png and every item a tile of its
 * gui/items.png. From 1.5 the game asks its pack for one image per block and item (/textures/blocks/stone.png), and
 * from 1.6 for resource pack images under new names (textures/blocks/planks_oak.png, textures/entity/steve.png). This
 * answers those requests from the old pack: the version's kirmod/texturepacks/legacy.txt (made by
 * ci/make_legacy_pack_map.py from the vanilla jars) says, for each image of the new version, which tile of terrain.png
 * or items.png, or which old image, it is. A tile is cut out at the pack's resolution and handed over as a PNG.
 *
 * Images the table hasn't got, or that the pack hasn't got, are the game's own: the version's texture pack or
 * resource pack code falls back to its default for them (as it does for any pack). That covers what the old packs
 * never had (blocks and items added since, and the animated water, lava, fire, portal, compass and clock, which the
 * new versions draw as strips of frames). GUI sheets the new version added to ("merge" lines) are the pack's image
 * drawn over the game's, so the new parts (where the old pack is transparent) are there too.
 *
 * Each version's KirTexturePacks wraps these in the version's own pack class (a TexturePackImplementation in 1.5, a
 * resource pack from 1.6).
 */
public final class KirLegacyPack
{
    public static final String PACK_DIR = "/kirmod/texturepacks/";
    public static final String PACK_INDEX = PACK_DIR + "index.txt";
    public static final String TABLE = PACK_DIR + "legacy.txt";
    public static final String CATEGORY_BUILTIN = "Built-in";
    public static final String CATEGORY_OTHER = "Other";

    private static final String TERRAIN = "/terrain.png";
    private static final String ITEMS = "/gui/items.png";

    /** New path -> {kind, argument} from legacy.txt. */
    private static Map table;

    private static List all;

    public final String name;
    public final int resolution;
    public final String category;
    private final String dir;
    private String description;

    /** The pack's terrain.png and items.png while it is in use (see release()). */
    private BufferedImage terrain;
    private BufferedImage items;

    /** Old path -> Boolean: whether the pack has that file. */
    private final Map has = Collections.synchronizedMap(new HashMap());

    private KirLegacyPack(String name, int resolution, String category)
    {
        this.name = name;
        this.resolution = resolution;
        this.category = category;
        this.dir = PACK_DIR + name;
    }

    /**
     * The bundled packs of every category, in the order of index.txt. A "FOLDER=RESOLUTION" line adds the pack in
     * kirmod/texturepacks/FOLDER/, whose terrain is RESOLUTION pixels per tile. A "[CATEGORY]" line puts the packs
     * below it in that category; the ones above the first are CATEGORY_BUILTIN.
     */
    public static synchronized List all()
    {
        if (all != null)
        {
            return all;
        }

        all = new ArrayList();
        InputStream var0 = KirLegacyPack.class.getResourceAsStream(PACK_INDEX);

        if (var0 == null)
        {
            KirUtil.log("No built-in texture packs found at " + PACK_INDEX, (Throwable)null);
            return all;
        }

        try
        {
            BufferedReader var1 = new BufferedReader(new InputStreamReader(var0, "UTF-8"));
            String var2;
            String var3 = CATEGORY_BUILTIN;

            while ((var2 = var1.readLine()) != null)
            {
                var2 = var2.trim();
                int var4 = var2.lastIndexOf('=');

                if (var2.startsWith("[") && var2.endsWith("]"))
                {
                    var3 = var2.substring(1, var2.length() - 1).trim();
                }
                else if (var2.length() > 0 && !var2.startsWith("#") && var4 > 0)
                {
                    int var5 = 16;

                    try
                    {
                        var5 = Integer.parseInt(var2.substring(var4 + 1).trim());
                    }
                    catch (NumberFormatException var7)
                    {
                        ;
                    }

                    all.add(new KirLegacyPack(var2.substring(0, var4).trim(), var5, var3));
                }
            }

            var1.close();
        }
        catch (IOException var8)
        {
            KirUtil.log("Could not read " + PACK_INDEX, var8);
        }

        return all;
    }

    /** The bundled packs in one category, in the order of index.txt. */
    public static List all(String category)
    {
        ArrayList var1 = new ArrayList();
        List var2 = all();

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            KirLegacyPack var4 = (KirLegacyPack)var2.get(var3);

            if (var4.category.equals(category))
            {
                var1.add(var4);
            }
        }

        return var1;
    }

    private static synchronized Map table()
    {
        if (table != null)
        {
            return table;
        }

        table = new HashMap();
        InputStream var0 = KirLegacyPack.class.getResourceAsStream(TABLE);

        if (var0 == null)
        {
            KirUtil.log("No " + TABLE + ": the built-in texture packs show the default textures", (Throwable)null);
            return table;
        }

        try
        {
            BufferedReader var1 = new BufferedReader(new InputStreamReader(var0, "UTF-8"));
            String var2;

            while ((var2 = var1.readLine()) != null)
            {
                String[] var3 = var2.trim().split(" +");

                if (var3.length == 3 && !var3[0].startsWith("#"))
                {
                    table.put(var3[0], new String[] {var3[1], var3[2]});
                }
            }

            var1.close();
        }
        catch (IOException var4)
        {
            KirUtil.log("Could not read " + TABLE, var4);
        }

        return table;
    }

    /* ------------------------------------------------------------------ The pack's own files */

    /** A file of the pack at its old path ("/pack.png", "/terrain.png"), or null. */
    public InputStream openOld(String path)
    {
        return KirLegacyPack.class.getResourceAsStream(this.dir + (path.startsWith("/") ? path : "/" + path));
    }

    /** Whether the pack has a file at its old path. */
    public boolean hasOld(String path)
    {
        Boolean var2 = (Boolean)this.has.get(path);

        if (var2 == null)
        {
            InputStream var3 = this.openOld(path);
            var2 = Boolean.valueOf(var3 != null);
            close(var3);
            this.has.put(path, var2);
        }

        return var2.booleanValue();
    }

    /** The whole second line of pack.txt (vanilla cut both lines to 34 characters). */
    public String getDescription()
    {
        if (this.description == null)
        {
            this.description = "";
            InputStream var1 = this.openOld("/pack.txt");

            if (var1 != null)
            {
                try
                {
                    BufferedReader var2 = new BufferedReader(new InputStreamReader(var1, "UTF-8"));
                    var2.readLine();
                    String var3 = var2.readLine();
                    this.description = var3 == null ? "" : var3.trim();
                }
                catch (IOException var7)
                {
                    ;
                }
                finally
                {
                    close(var1);
                }
            }
        }

        return this.description;
    }

    /** The pack's pack.png, or null. */
    public BufferedImage getIcon()
    {
        return readImage(this.openOld("/pack.png"));
    }

    /* ------------------------------------------------------------------ Images in the new layout */

    /**
     * Whether the pack has an image at a path of the new version ("/textures/blocks/stone.png" in 1.5,
     * "textures/blocks/stone.png" from 1.6). passThrough: paths the table hasn't got are the pack's own file at that
     * path, outside textures/ (1.5 kept every other image where 1.4 had it).
     */
    public boolean has(String path, boolean passThrough)
    {
        String[] var3 = (String[])table().get(path);

        if (var3 == null)
        {
            return passThrough && passesThrough(path) && this.hasOld(path);
        }

        return this.hasOld(source(var3));
    }

    /**
     * An image at a path of the new version, or null if the pack hasn't got it. defaultPrefix: where the game's own
     * images are on the class path ("" for 1.5's "/gui/gui.png"; "/assets/minecraft/" from 1.6), for the merged sheets.
     */
    public InputStream open(String path, boolean passThrough, String defaultPrefix) throws IOException
    {
        String[] var4 = (String[])table().get(path);

        if (var4 == null)
        {
            return passThrough && passesThrough(path) ? this.openOld(path) : null;
        }

        if (!this.hasOld(source(var4)))
        {
            return null;
        }

        String var5 = var4[0];

        if (var5.equals("file"))
        {
            return this.openOld(var4[1]);
        }

        BufferedImage var6;

        if (var5.equals("terrain") || var5.equals("items"))
        {
            var6 = this.tile(var5.equals("terrain"), Integer.parseInt(var4[1]));
        }
        else if (var5.equals("merge"))
        {
            var6 = merge(readImage(this.openOld(var4[1])), readImage(KirLegacyPack.class.getResourceAsStream(defaultPrefix + path)));
        }
        else
        {
            return null;
        }

        if (var6 == null)
        {
            return null;
        }

        ByteArrayOutputStream var7 = new ByteArrayOutputStream();
        ImageIO.write(var6, "png", var7);
        return new ByteArrayInputStream(var7.toByteArray());
    }

    /** Forgets the pack's atlases, read again when it is next asked for an image. */
    public synchronized void release()
    {
        this.terrain = null;
        this.items = null;
    }

    private static boolean passesThrough(String path)
    {
        return !path.startsWith("/textures/") && !path.equals(TERRAIN) && !path.equals(ITEMS);
    }

    private static String source(String[] entry)
    {
        return entry[0].equals("terrain") ? TERRAIN : (entry[0].equals("items") ? ITEMS : entry[1]);
    }

    /** One of the 16 x 16 tiles of terrain.png or items.png, at the atlas' resolution. */
    private synchronized BufferedImage tile(boolean isTerrain, int index)
    {
        BufferedImage var3 = isTerrain ? this.terrain : this.items;

        if (var3 == null)
        {
            var3 = readImage(this.openOld(isTerrain ? TERRAIN : ITEMS));

            if (var3 == null)
            {
                return null;
            }

            if (isTerrain)
            {
                this.terrain = var3;
            }
            else
            {
                this.items = var3;
            }
        }

        int var4 = var3.getWidth() / 16;
        BufferedImage var5 = new BufferedImage(var4, var4, BufferedImage.TYPE_INT_ARGB);
        int[] var6 = var3.getRGB(index % 16 * var4, index / 16 * var4, var4, var4, (int[])null, 0, var4);
        var5.setRGB(0, 0, var4, var4, var6, 0, var4);
        return var5;
    }

    /**
     * The pack's image drawn over the game's: the game's pixels where the pack's are transparent (what the new version
     * added to the sheet). The smaller of the two is scaled up to the other's size; images of other proportions are the
     * pack's as they are.
     */
    static BufferedImage merge(BufferedImage pack, BufferedImage game)
    {
        if (pack == null || game == null || pack.getWidth() * game.getHeight() != game.getWidth() * pack.getHeight())
        {
            return pack;
        }

        int var2 = Math.max(pack.getWidth(), game.getWidth());
        int var3 = Math.max(pack.getHeight(), game.getHeight());
        int[] var4 = scaledPixels(pack, var2, var3);
        int[] var5 = scaledPixels(game, var2, var3);

        for (int var6 = 0; var6 < var4.length; ++var6)
        {
            if ((var4[var6] >>> 24) == 0)
            {
                var4[var6] = var5[var6];
            }
        }

        BufferedImage var7 = new BufferedImage(var2, var3, BufferedImage.TYPE_INT_ARGB);
        var7.setRGB(0, 0, var2, var3, var4, 0, var2);
        return var7;
    }

    /** An image's pixels at w x h, scaled up by whole pixels. */
    private static int[] scaledPixels(BufferedImage image, int w, int h)
    {
        int var3 = image.getWidth();
        int var4 = image.getHeight();
        int[] var5 = image.getRGB(0, 0, var3, var4, (int[])null, 0, var3);

        if (var3 == w && var4 == h)
        {
            return var5;
        }

        int[] var6 = new int[w * h];

        for (int var7 = 0; var7 < h; ++var7)
        {
            for (int var8 = 0; var8 < w; ++var8)
            {
                var6[var7 * w + var8] = var5[var7 * var4 / h * var3 + var8 * var3 / w];
            }
        }

        return var6;
    }

    static BufferedImage readImage(InputStream in)
    {
        if (in == null)
        {
            return null;
        }

        try
        {
            return ImageIO.read(in);
        }
        catch (IOException var5)
        {
            return null;
        }
        finally
        {
            close(in);
        }
    }

    private static void close(InputStream in)
    {
        if (in != null)
        {
            try
            {
                in.close();
            }
            catch (IOException var2)
            {
                ;
            }
        }
    }

    public String toString()
    {
        return "KirLegacyPack[" + this.name + "]";
    }
}
