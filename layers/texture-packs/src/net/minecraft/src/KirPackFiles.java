package net.minecraft.src;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.Minecraft;

/**
 * What the Texture Packs screen and command do the same way from Minecraft 1.5 on (layers/texture-packs): copying an
 * imported pack into the game's pack folder, reading an image's size, and the /texturepack command. The packs
 * themselves are each version's own (a texture pack in 1.5, a resource pack from 1.6): KirTexturePacks hands them
 * out as Objects with what is needed about them (getName, getResolution, select...).
 */
public final class KirPackFiles
{
    private KirPackFiles()
    {
    }

    /**
     * Copies a pack (a zip or a folder) into dir, as "NAME 2" and so on if the name is taken; a pack already in dir
     * stays as it is. Returns where it is in dir.
     */
    public static File copyInto(File file, File dir) throws IOException
    {
        if (file.getAbsoluteFile().getParentFile().equals(dir.getAbsoluteFile()))
        {
            return file;
        }

        boolean var2 = file.isDirectory();
        String var3 = file.getName();
        String var4 = var2 || !var3.toLowerCase().endsWith(".zip") ? "" : var3.substring(var3.length() - 4);
        String var5 = var3.substring(0, var3.length() - var4.length());
        File var6 = new File(dir, var3);

        for (int var7 = 2; var6.exists(); ++var7)
        {
            var6 = new File(dir, var5 + " " + var7 + var4);
        }

        copy(file, var6);
        return var6;
    }

    private static void copy(File from, File to) throws IOException
    {
        if (from.isDirectory())
        {
            to.mkdirs();
            File[] var2 = from.listFiles();

            for (int var3 = 0; var2 != null && var3 < var2.length; ++var3)
            {
                copy(var2[var3], new File(to, var2[var3].getName()));
            }

            return;
        }

        InputStream var4 = new FileInputStream(from);

        try
        {
            OutputStream var5 = new FileOutputStream(to);

            try
            {
                byte[] var6 = new byte[65536];
                int var7;

                while ((var7 = var4.read(var6)) > 0)
                {
                    var5.write(var6, 0, var7);
                }
            }
            finally
            {
                var5.close();
            }
        }
        finally
        {
            var4.close();
        }
    }

    public static void writeText(File file, String text) throws IOException
    {
        OutputStream var2 = new FileOutputStream(file);

        try
        {
            var2.write(text.getBytes("UTF-8"));
        }
        finally
        {
            var2.close();
        }
    }

    /** The width of an image, read from its header only (and the stream closed); 0 if it can't be read. */
    public static int readImageWidth(InputStream in)
    {
        if (in == null)
        {
            return 0;
        }

        try
        {
            ImageInputStream var1 = ImageIO.createImageInputStream(in);

            try
            {
                Iterator var2 = ImageIO.getImageReaders(var1);

                if (!var2.hasNext())
                {
                    return 0;
                }

                ImageReader var3 = (ImageReader)var2.next();

                try
                {
                    var3.setInput(var1);
                    return var3.getWidth(0);
                }
                finally
                {
                    var3.dispose();
                }
            }
            finally
            {
                var1.close();
            }
        }
        catch (Exception var13)
        {
            return 0;
        }
        finally
        {
            try
            {
                in.close();
            }
            catch (IOException var12)
            {
                ;
            }
        }
    }

    /** Every pack the screen lists: Default, the bundled ones, then the custom ones. */
    public static List allPacks(Minecraft mc)
    {
        ArrayList var1 = new ArrayList();
        var1.add(KirTexturePacks.getDefault(mc));
        var1.addAll(KirTexturePacks.getBuiltins(KirLegacyPack.CATEGORY_BUILTIN));
        var1.addAll(KirTexturePacks.getBuiltins(KirLegacyPack.CATEGORY_OTHER));
        var1.addAll(KirTexturePacks.getCustom(mc));
        return var1;
    }

    /** Finds a built-in or custom pack by name, ignoring case and punctuation; null if there is none. */
    public static Object findByName(Minecraft mc, String name)
    {
        String var2 = KirUtil.normalize(name);
        List var3 = allPacks(mc);

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            Object var5 = var3.get(var4);
            String var6 = KirUtil.normalize(KirTexturePacks.getName(var5));

            if (var6.equals(var2) || var6.replace("texturepack", "").equals(var2) || var6.replace("mashup", "").equals(var2))
            {
                return var5;
            }
        }

        return null;
    }

    /** /texturepack: picks the pack in use from the chat line, or opens the screen. */
    static void registerCommand()
    {
        mod_CommandLib.registerCommand(new ClientCommand("texturepack", "[gui | default | list | <name>]", "Picks the texture pack", "tpack")
        {
            public void execute(String[] args)
            {
                String var2 = KirCapes.joinArgs(args);
                Minecraft var3 = ModLoader.getMinecraftInstance();

                if (var2.length() == 0 || var2.equalsIgnoreCase("gui"))
                {
                    mod_Kirmod.openScreenNextTick(GuiKirmodTexturePacks.create((GuiScreen)null));
                }
                else if (var2.equalsIgnoreCase("list"))
                {
                    KirTexturePacks.refreshCustom(var3);
                    this.reply("§eBuilt-in: §f" + joinNames(KirTexturePacks.getBuiltins(KirLegacyPack.CATEGORY_BUILTIN)));
                    this.reply("§eOther: §f" + joinNames(KirTexturePacks.getBuiltins(KirLegacyPack.CATEGORY_OTHER)));
                    this.reply("§eCustom: §f" + joinNames(KirTexturePacks.getCustom(var3)));
                    this.reply("§7Selected: " + KirTexturePacks.getName(KirTexturePacks.getSelected(var3)));
                }
                else
                {
                    KirTexturePacks.refreshCustom(var3);
                    Object var4 = var2.equalsIgnoreCase("default") ? KirTexturePacks.getDefault(var3) : findByName(var3, var2);

                    if (var4 == null)
                    {
                        throw new ClientCommandException("No texture pack called '" + var2 + "'. Try /texturepack list");
                    }

                    KirTexturePacks.select(var3, var4);
                    this.reply("Texture pack: " + KirTexturePacks.getName(var4));
                }
            }
        });
    }

    private static String joinNames(List packs)
    {
        if (packs.isEmpty())
        {
            return "(none)";
        }

        StringBuilder var1 = new StringBuilder();

        for (int var2 = 0; var2 < packs.size(); ++var2)
        {
            Object var3 = packs.get(var2);
            int var4 = KirTexturePacks.getResolution(var3);
            var1.append(var2 > 0 ? ", " : "").append(KirTexturePacks.getName(var3)).append(var4 > 16 ? " (" + var4 + "x)" : "");
        }

        return var1.toString();
    }
}
