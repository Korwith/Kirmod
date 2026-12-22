package net.minecraft.src;

/**
 * Saturation Display (copy for Beta 1.7.3 and earlier): unavailable. The hunger system was added in Beta 1.8.
 */
public class KirModuleSaturationDisplay extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleSaturationDisplay()
    {
        super("saturationDisplay", "Saturation Display", "Saturation", 0, "saturation", "hunger");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no hunger system (it came with Beta 1.8).");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows the saturation value behind the hunger bar.",
            describeValue("Off", "no saturation display."),
            describeValue("On", "shows your saturation level as a number on the HUD.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public float getSaturation()
    {
        return 0.0F;
    }

    public int getFood()
    {
        return 0;
    }
}
