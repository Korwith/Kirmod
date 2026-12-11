package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Rubies (copy for the versions before 1.3): unavailable. Emeralds, emerald ore and the block of emerald came with
 * Minecraft 1.3, and so did the unused ruby icon in gui/items.png, so there is nothing to turn into rubies. Kept so its
 * key stays in Kirmod.cfg and the textures that ask about it get "no".
 */
public class KirModuleRubies extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final String TEXTURE_DIR = KirModuleChests.TEXTURE_DIR + "ruby/";

    public KirModuleRubies()
    {
        super("rubies", "Rubies", "Rubies", 0, "rubies", "ruby");
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Turns emeralds into rubies: the ruby icon hidden in vanilla's items.png, a red Ruby Block and Ruby Ore.",
            "§eMinecraft " + KirEdition.MC_VERSION + " has no emeralds (they came with 1.3), so this is off."
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return false;
    }

    public boolean showRubies()
    {
        return false;
    }

    static TextureFX getTilesFX(Minecraft mc)
    {
        return null;
    }

    static boolean hasTiles()
    {
        return false;
    }
}
