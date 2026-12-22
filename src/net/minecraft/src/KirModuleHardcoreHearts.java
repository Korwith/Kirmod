package net.minecraft.src;

/**
 * Hardcore Hearts: "On" draws the health bar with the hearts a hardcore world has (from 1.0), in any world. Only the
 * look changes. Drawn by KirHud; Heart Color recolors these too.
 */
public class KirModuleHardcoreHearts extends KirModule
{
    /** The row of the icons texture with the hardcore hearts (9 * 5), under the normal ones (row 0). */
    public static final int HARDCORE_ROW = 45;

    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleHardcoreHearts()
    {
        super("hardcoreHearts", "Hardcore Hearts", "Hardcore Hearts", 0, "hardcorehearts");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Draws your health bar with the hearts of a hardcore world, in any world. Only the look changes.",
            describeValue("Off", "the hearts of the world's mode."),
            describeValue("On", "always the hardcore hearts. Heart Color recolors them too.")
        };
    }
}
