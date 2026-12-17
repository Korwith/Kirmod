package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;

/**
 * A texture pack in .minecraft/texturepacks/ (Alpha 1.2.2's TexturePackCustom, for Alpha 1.1.2): a zip, as in Alpha
 * 1.2.2, or a folder with a pack.txt, as from 1.2.2 (Kirmod's import copies both). Files it hasn't got are the game's.
 */
public class KirPackCustom extends KirPackBase
{
    private final File file;
    private ZipFile zip;
    private BufferedImage thumbnail;
    private int thumbnailTexture = -1;

    public KirPackCustom(File file)
    {
        this.file = file;
        this.texturePackFileName = file.getName();
    }

    private static String truncate(String line)
    {
        return line != null && line.length() > 34 ? line.substring(0, 34) : line;
    }

    public void func_6485_a(Minecraft par1Minecraft)
    {
        boolean var2 = this.zip == null;

        if (var2)
        {
            this.func_6482_a();
        }

        try
        {
            InputStream var3 = this.packFile("pack.txt");

            if (var3 != null)
            {
                BufferedReader var4 = new BufferedReader(new InputStreamReader(var3, "UTF-8"));
                this.firstDescriptionLine = truncate(var4.readLine());
                this.secondDescriptionLine = truncate(var4.readLine());
                var4.close();
            }

            InputStream var5 = this.packFile("pack.png");

            if (var5 != null)
            {
                this.thumbnail = ImageIO.read(var5);
                var5.close();
            }

            if (this.thumbnail == null)
            {
                this.thumbnail = thumbnailFromTerrain(this.packFile("terrain.png"));
            }
        }
        catch (Exception var6)
        {
            KirUtil.log("Could not read texture pack " + this.file.getName(), var6);
        }
        finally
        {
            if (var2)
            {
                this.closeTexturePackFile();
            }
        }
    }

    public void func_6484_b(Minecraft par1Minecraft)
    {
        if (this.thumbnailTexture >= 0)
        {
            par1Minecraft.renderEngine.deleteTexture(this.thumbnailTexture);
            this.thumbnailTexture = -1;
        }

        this.closeTexturePackFile();
    }

    public void bindThumbnailTexture(Minecraft par1Minecraft)
    {
        if (this.thumbnail != null && this.thumbnailTexture < 0)
        {
            this.thumbnailTexture = par1Minecraft.renderEngine.allocateAndSetupTexture(this.thumbnail);
        }

        if (this.thumbnailTexture >= 0)
        {
            par1Minecraft.renderEngine.bindTexture(this.thumbnailTexture);
        }
        else
        {
            KirPackList.bindUnknownThumbnail(par1Minecraft);
        }
    }

    public void func_6482_a()
    {
        if (this.zip == null && this.file.isFile())
        {
            try
            {
                this.zip = new ZipFile(this.file);
            }
            catch (Exception var2)
            {
                KirUtil.log("Could not open texture pack " + this.file.getName(), var2);
            }
        }
    }

    public void closeTexturePackFile()
    {
        try
        {
            if (this.zip != null)
            {
                this.zip.close();
            }
        }
        catch (Exception var2)
        {
            ;
        }

        this.zip = null;
    }

    public InputStream func_6481_a(String par1Str)
    {
        InputStream var2 = this.packFile(par1Str.startsWith("/") ? par1Str.substring(1) : par1Str);
        return var2 != null ? var2 : super.func_6481_a(par1Str);
    }

    /** A file of the pack itself (path without the leading slash); null if it hasn't got it. */
    private InputStream packFile(String path)
    {
        try
        {
            if (this.file.isDirectory())
            {
                File var2 = new File(this.file, path);
                return var2.isFile() ? new FileInputStream(var2) : null;
            }

            if (this.zip != null)
            {
                ZipEntry var3 = this.zip.getEntry(path);

                if (var3 != null)
                {
                    return this.zip.getInputStream(var3);
                }
            }
        }
        catch (Exception var4)
        {
            ;
        }

        return null;
    }
}
