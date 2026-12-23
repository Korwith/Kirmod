package net.minecraft.src;

/**
 * XP Bar Color (copy for Beta 1.7.3 and earlier): unavailable. Experience and its bar came with Beta 1.8, so there is
 * no bar to color. Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleXpBarColor extends KirModule
{
    private static final String[] VALUES = new String[] {"Green", "Red", "Orange", "Yellow", "Aqua", "Blue", "Purple", "Pink", "White", "Rainbow", "Still Rainbow"};

    public KirModuleXpBarColor()
    {
        super("xpBarColor", "XP Bar Color", "XP Bar", 0, "xpbarcolor", "xpbar");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no experience bar to color (experience came with Beta 1.8).");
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
            "Draws your experience bar and level number in another color. Only the look changes.",
            describeValue("Green", "the vanilla bar."),
            describeValue("A color", "the bar and the level number take that color."),
            describeValue("Rainbow", "every hue along the bar, scrolling."),
            describeValue("Still Rainbow", "the same rainbow without the scrolling.")
        };
    }
}
