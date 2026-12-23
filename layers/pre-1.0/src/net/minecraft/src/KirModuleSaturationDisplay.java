package net.minecraft.src;

/**
 * Saturation Display (copy for Beta 1.7.3 and earlier): unavailable. The hunger system was added in Beta 1.8.
 */
public class KirModuleSaturationDisplay extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "Bar Above", "Overlay", "Text"};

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
            describeValue("Bar Above", "a second, golden food bar above the hunger bar."),
            describeValue("Overlay", "the hunger bar itself turns golden as far as your saturation reaches."),
            describeValue("Text", "your saturation level as a number next to the hunger bar.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    /** "On" is what Kirmod.cfg has from when the number was the only style: it is the first style now. */
    public int findValue(String name)
    {
        return "on".equals(KirUtil.normalize(name)) ? 1 : super.findValue(name);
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
