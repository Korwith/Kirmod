package net.minecraft.src;

/**
 * Hardcore Hearts (copy for Beta 1.7.3 and Alpha): unavailable. Hardcore mode and its hearts came with 1.0, so Beta 1.7.3's
 * icons texture has none to draw. Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleHardcoreHearts extends KirModule
{
    public static final int HARDCORE_ROW = 45;

    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleHardcoreHearts()
    {
        super("hardcoreHearts", "Hardcore Hearts", "Hardcore Hearts", 0, "hardcorehearts");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no hardcore mode, so no hardcore hearts to draw (they came with 1.0).");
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
            describeValue("On", "always the hardcore hearts.")
        };
    }
}
