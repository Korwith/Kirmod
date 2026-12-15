//#if MC < 1.2.4
package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;

/**
 * FontRenderer.trimStringToWidth and listFormattedStringToWidth for the versions before 1.2.4, whose FontRenderer has
 * neither (KirCompat.trimToWidth and wrapToWidth call these). Works on getStringWidth, so colour codes take no room;
 * a wrapped line starts with the colour and format codes in effect where the last one ended, as from 1.2.
 */
public final class KirFont
{
    private KirFont()
    {
    }

    /** The longest start of text that is at most width pixels wide. */
    public static String trim(FontRenderer font, String text, int width)
    {
        if (font.getStringWidth(text) <= width)
        {
            return text;
        }

        int var3 = 0;
        int var4 = text.length();

        // The widest prefix that fits, by halving (getStringWidth grows with the length).
        while (var3 < var4)
        {
            int var5 = (var3 + var4 + 1) / 2;

            if (font.getStringWidth(text.substring(0, var5)) <= width)
            {
                var3 = var5;
            }
            else
            {
                var4 = var5 - 1;
            }
        }

        // Don't end on a lone colour code character.
        if (var3 > 0 && text.charAt(var3 - 1) == '§')
        {
            --var3;
        }

        return text.substring(0, var3);
    }

    /** text broken at spaces (or anywhere in a word too long) into lines at most width pixels wide. */
    public static List wrap(FontRenderer font, String text, int width)
    {
        ArrayList var3 = new ArrayList();
        String[] var4 = text.split("\n", -1);

        for (int var5 = 0; var5 < var4.length; ++var5)
        {
            String var6 = var4[var5];
            String var7 = var5 == 0 ? "" : formatCodes((String)var3.get(var3.size() - 1));

            while (true)
            {
                String var8 = var7 + var6;

                if (font.getStringWidth(var8) <= width || var6.length() == 0)
                {
                    var3.add(var8);
                    break;
                }

                String var9 = trim(font, var8, width);
                int var10 = var9.lastIndexOf(' ');
                int var11 = var7.length();

                // Break at the last space that keeps something on the line, else mid-word.
                int var12 = var10 > var11 ? var10 : Math.max(var9.length(), var11 + 1);
                String var13 = var8.substring(0, var12);
                var3.add(var13);
                var6 = var8.substring(var10 > var11 ? var12 + 1 : var12);
                var7 = formatCodes(var13);
            }
        }

        return var3;
    }

    /** The colour and format codes in effect at the end of line, to start the next one with. */
    private static String formatCodes(String line)
    {
        String var1 = "";

        for (int var2 = 0; var2 < line.length() - 1; ++var2)
        {
            if (line.charAt(var2) == '§')
            {
                char var3 = Character.toLowerCase(line.charAt(var2 + 1));

                if (var3 >= '0' && var3 <= '9' || var3 >= 'a' && var3 <= 'f' || var3 == 'r')
                {
                    var1 = var3 == 'r' ? "" : "§" + var3;
                }
                else if (var3 >= 'k' && var3 <= 'o')
                {
                    var1 = var1 + "§" + var3;
                }

                ++var2;
            }
        }

        return var1;
    }
}
//#endif
