package net.minecraft.src;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Texture packs for Alpha 1.1.2, which has none (they came with Alpha 1.2.2): Alpha 1.2.2's TexturePackList brought back
 * as Kirmod's, so Kirmod's Texture Packs screen, its bundled packs and /texturepack work as they do in Alpha 1.2.6. The
 * shared sources name it TexturePackList (versions/a1.1.2_01/renames.txt) and reach it through KirTexturePacks.packs().
 *
 * Alpha 1.1.2's RenderEngine reads every texture from the game jar. Rather than change it, this uploads the selected
 * pack's images into the textures the engine has already made (its textureMap, path to GL texture): all of them when the
 * pack changes (reloadTextures), and every texture the engine loads later, the frame after it does (syncTextures, from
 * KirTexturePacks.update). The font, like Alpha 1.2.6's, is read once at startup and stays the game's.
 *
 * The choice is saved in Kirmod.cfg as "texturepack" (the game's options have no "skin" line before Alpha 1.2.2).
 */
public class KirPackList
{
    public static final String CONFIG_KEY = "texturepack";

    private static final Field TEXTURE_MAP = KirUtil.findField(RenderEngine.class, "textureMap");
    private static final Field CLAMP_TEXTURE = KirUtil.findField(RenderEngine.class, "clampTexture");

    private static KirPackList instance;
    private static BufferedImage unknownThumbnail;
    private static int unknownThumbnailTexture = -1;

    private final Minecraft mc;
    private final File texturePackDir;
    private final KirPackBase defaultTexturePack = new KirPackDefault();
    private final Map packsById = new HashMap();
    private List availableTexturePacks = new ArrayList();
    public KirPackBase selectedTexturePack;
    private String savedName;

    /** The engine textures already uploaded from the selected pack, by path. */
    private final Set uploaded = new HashSet();
    private int lastTextureCount = -1;

    private KirPackList(Minecraft mc)
    {
        this.mc = mc;
        this.texturePackDir = new File(Minecraft.getMinecraftDir(), "texturepacks");
        this.texturePackDir.mkdirs();
        this.savedName = mod_Kirmod.getSetting(CONFIG_KEY, "Default");
        this.updateAvaliableTexturePacks();
        this.selectedTexturePack.func_6482_a();
    }

    /** The list, made the first time; its saved pack is put in the game then. Game thread, once textures can load. */
    public static KirPackList get(Minecraft mc)
    {
        if (instance == null)
        {
            instance = new KirPackList(mc);

            if (instance.selectedTexturePack != instance.defaultTexturePack)
            {
                instance.reloadTextures(mc);
            }
        }

        return instance;
    }

    /** The selected pack (an Object, to compare); "" before the list is made. */
    public static Object selected()
    {
        return instance != null ? (Object)instance.selectedTexturePack : "";
    }

    /** A file of the selected pack (the game's if it hasn't got it, or before the list is made). */
    public static InputStream resource(String path)
    {
        return instance != null ? instance.selectedTexturePack.func_6481_a(path) : KirPackList.class.getResourceAsStream(path);
    }

    /** The saved choice, a pack's name ("kirmod/PACK" for a bundled pack); what vanilla keeps as its "skin" option. */
    public String savedName()
    {
        return this.savedName;
    }

    /** Selects pack and saves the choice; false if it already is selected. Reload the textures after. */
    public boolean setTexturePack(KirPackBase pack)
    {
        if (pack == this.selectedTexturePack)
        {
            return false;
        }

        this.selectedTexturePack.closeTexturePackFile();
        this.savedName = pack.texturePackFileName;
        this.selectedTexturePack = pack;
        mod_Kirmod.setSetting(CONFIG_KEY, this.savedName);
        this.selectedTexturePack.func_6482_a();
        return true;
    }

    /** Rescans .minecraft/texturepacks/ (zips, and folders with a pack.txt), selecting the saved pack if it is there. */
    public void updateAvaliableTexturePacks()
    {
        ArrayList var1 = new ArrayList();
        KirPackBase var2 = this.selectedTexturePack;
        this.selectedTexturePack = null;
        var1.add(this.defaultTexturePack);
        File[] var3 = this.texturePackDir.listFiles();

        for (int var4 = 0; var3 != null && var4 < var3.length; ++var4)
        {
            File var5 = var3[var4];
            boolean var6 = var5.isFile() && var5.getName().toLowerCase().endsWith(".zip");

            if (!var6 && !(var5.isDirectory() && new File(var5, "pack.txt").isFile()))
            {
                continue;
            }

            String var7 = var5.getName() + ":" + var5.length() + ":" + var5.lastModified();
            KirPackBase var8 = (KirPackBase)this.packsById.get(var7);

            if (var8 == null)
            {
                var8 = new KirPackCustom(var5);
                var8.field_6488_d = var7;
                this.packsById.put(var7, var8);
                var8.func_6485_a(this.mc);
            }

            if (var8.texturePackFileName.equals(this.savedName))
            {
                this.selectedTexturePack = var8;
            }

            var1.add(var8);
        }

        if (this.selectedTexturePack == null)
        {
            this.selectedTexturePack = this.defaultTexturePack;
        }

        if (var2 != null && var2 != this.selectedTexturePack)
        {
            var2.closeTexturePackFile();
            this.selectedTexturePack.func_6482_a();
        }

        this.availableTexturePacks.removeAll(var1);
        Iterator var9 = this.availableTexturePacks.iterator();

        while (var9.hasNext())
        {
            KirPackBase var10 = (KirPackBase)var9.next();
            var10.func_6484_b(this.mc);
            this.packsById.remove(var10.field_6488_d);
        }

        this.availableTexturePacks = var1;
    }

    /** The default pack, then the packs in .minecraft/texturepacks/. */
    public List availableTexturePacks()
    {
        return new ArrayList(this.availableTexturePacks);
    }

    /* ------------------------------------------------------------------ The pack's textures in the game */

    /** Puts every texture the game has loaded back from the selected pack (RenderEngine.refreshTextures in Alpha 1.2.2). */
    public void reloadTextures(Minecraft mc)
    {
        // Vanilla's refresh puts the game's images back (and the downloaded skins, and anaglyph changes); the pack's go
        // over them.
        mc.renderEngine.refreshTextures();
        this.uploaded.clear();
        this.lastTextureCount = -1;
        this.syncTextures(mc);
    }

    /** Called every frame: uploads the selected pack's image for each texture the game loaded since (from its jar). */
    public void syncTextures(Minecraft mc)
    {
        Map var2 = this.textureMap(mc);

        if (var2 == null || var2.size() == this.lastTextureCount)
        {
            return;
        }

        this.lastTextureCount = var2.size();

        if (this.selectedTexturePack == this.defaultTexturePack)
        {
            return;
        }

        Iterator var3 = new ArrayList(var2.entrySet()).iterator();

        while (var3.hasNext())
        {
            Map.Entry var4 = (Map.Entry)var3.next();
            String var5 = (String)var4.getKey();

            if (this.uploaded.add(var5))
            {
                this.upload(mc, var5, ((Integer)var4.getValue()).intValue());
            }
        }
    }

    private Map textureMap(Minecraft mc)
    {
        try
        {
            return TEXTURE_MAP == null || mc.renderEngine == null ? null : (Map)TEXTURE_MAP.get(mc.renderEngine);
        }
        catch (Exception var3)
        {
            return null;
        }
    }

    /**
     * Uploads the selected pack's image for an engine texture: "##path" images are cut into 16 pixel columns (the water
     * and lava strips), "%%path" ones clamped, as RenderEngine.getTexture does.
     */
    private void upload(Minecraft mc, String name, int texture)
    {
        boolean var4 = name.startsWith("##");
        boolean var5 = name.startsWith("%%");
        String var6 = var4 || var5 ? name.substring(2) : name;

        try
        {
            InputStream var7 = this.selectedTexturePack.func_6481_a(var6);

            if (var7 == null)
            {
                return;
            }

            BufferedImage var8 = ImageIO.read(var7);
            var7.close();

            if (var8 == null)
            {
                return;
            }

            if (var4)
            {
                var8 = unwrapImageByColumns(var8);
            }

            if (var5 && CLAMP_TEXTURE != null)
            {
                CLAMP_TEXTURE.setBoolean(mc.renderEngine, true);
            }

            try
            {
                mc.renderEngine.setupTexture(var8, texture);
            }
            finally
            {
                if (var5 && CLAMP_TEXTURE != null)
                {
                    CLAMP_TEXTURE.setBoolean(mc.renderEngine, false);
                }
            }
        }
        catch (Exception var12)
        {
            KirUtil.log("Could not load " + var6 + " from the texture pack", var12);
        }
    }

    /** RenderEngine.unwrapImageByColumns: a strip of 16 pixel wide columns, one under the other. */
    private static BufferedImage unwrapImageByColumns(BufferedImage image)
    {
        int var1 = image.getWidth() / 16;
        BufferedImage var2 = new BufferedImage(16, image.getHeight() * var1, BufferedImage.TYPE_INT_ARGB);
        Graphics var3 = var2.getGraphics();

        for (int var4 = 0; var4 < var1; ++var4)
        {
            var3.drawImage(image, -var4 * 16, var4 * image.getHeight(), null);
        }

        var3.dispose();
        return var2;
    }

    /** Binds the thumbnail of a pack without a pack.png or terrain.png: a plain gray tile (Alpha 1.1.2 has no unknown_pack.png). */
    public static void bindUnknownThumbnail(Minecraft mc)
    {
        if (unknownThumbnailTexture < 0)
        {
            if (unknownThumbnail == null)
            {
                unknownThumbnail = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);

                for (int var1 = 0; var1 < 16; ++var1)
                {
                    for (int var2 = 0; var2 < 16; ++var2)
                    {
                        boolean var3 = var1 == 0 || var2 == 0 || var1 == 15 || var2 == 15;
                        unknownThumbnail.setRGB(var1, var2, var3 ? 0xFF8B8B8B : 0xFF5A5A5A);
                    }
                }
            }

            unknownThumbnailTexture = mc.renderEngine.allocateAndSetupTexture(unknownThumbnail);
        }

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, unknownThumbnailTexture);
    }
}
