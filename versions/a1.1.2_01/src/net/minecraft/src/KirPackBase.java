package net.minecraft.src;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;

/**
 * A texture pack, for Alpha 1.1.2, which has none (texture packs came with Alpha 1.2.2): Alpha 1.2.2's TexturePackBase
 * brought back, with Beta 1.7.3's member names like the rest of Kirmod's Alpha code. The shared sources name it
 * TexturePackBase (versions/a1.1.2_01/renames.txt). KirPackList lists the packs and puts the selected one's textures
 * in the game.
 */
public abstract class KirPackBase
{
    /** The pack's name in the list: its file name, or Kirmod's id for a bundled pack. */
    public String texturePackFileName;
    public String firstDescriptionLine;
    public String secondDescriptionLine;
    /** The pack's id: its file name, size and date (KirPackList keeps one object per id). */
    public String field_6488_d;

    /** Opens the pack's file once it is selected. */
    public void func_6482_a()
    {
    }

    /** Closes the pack's file when another pack is selected. */
    public void closeTexturePackFile()
    {
    }

    /** Reads the pack's pack.txt and pack.png when the list first finds it. */
    public void func_6485_a(Minecraft par1Minecraft)
    {
    }

    /** Frees the pack's thumbnail when it leaves the list. */
    public void func_6484_b(Minecraft par1Minecraft)
    {
    }

    /** Binds the pack's thumbnail (pack.png). */
    public void bindThumbnailTexture(Minecraft par1Minecraft)
    {
        KirPackList.bindUnknownThumbnail(par1Minecraft);
    }

    /** A file of the pack, by its path in the game ("/terrain.png"); the game's own if the pack hasn't got it. */
    public InputStream func_6481_a(String par1Str)
    {
        return KirPackBase.class.getResourceAsStream(par1Str);
    }

    /**
     * A 64x64 thumbnail from a terrain.png: its grass side tile, for packs without a pack.png (the game has no
     * unknown_pack.png or pack.png before Alpha 1.2.2). Null if the image can't be read.
     */
    static BufferedImage thumbnailFromTerrain(InputStream terrain)
    {
        if (terrain == null)
        {
            return null;
        }

        try
        {
            BufferedImage var1 = ImageIO.read(terrain);
            terrain.close();

            if (var1 == null || var1.getWidth() < 16)
            {
                return null;
            }

            int var2 = var1.getWidth() / 16;
            BufferedImage var3 = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics var4 = var3.getGraphics();
            var4.drawImage(var1, 0, 0, 64, 64, 3 * var2, 0, 4 * var2, var2, null);
            var4.dispose();
            return var3;
        }
        catch (Exception var5)
        {
            return null;
        }
    }
}
