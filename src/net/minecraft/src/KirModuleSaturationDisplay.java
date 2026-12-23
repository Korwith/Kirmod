package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Hunger/Saturation Display: shows the actual saturation value behind the hunger bar on the HUD. These
 * old versions hide it completely. Drawn by KirHud as a second bar of golden food above the hunger bar, as a golden
 * tint over the part of the hunger bar it covers, or as a number next to it.
 *
 * Not available before 1.0 (hunger was added in Beta 1.8, but FoodStats is accessible from 1.0).
 */
public class KirModuleSaturationDisplay extends KirModule
{
    public static final int BAR_ABOVE = 1;
    public static final int OVERLAY = 2;
    public static final int TEXT = 3;

    private static final String[] VALUES = new String[] {"Off", "Bar Above", "Overlay", "Text"};

    private float saturation;
    private int food;

    public KirModuleSaturationDisplay()
    {
        super("saturationDisplay", "Saturation Display", "Saturation", 0, "saturation", "hunger");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows the saturation value behind the hunger bar, which is completely hidden in vanilla.",
            describeValue("Off", "no saturation display."),
            describeValue("Bar Above", "a second, golden food bar above the hunger bar. Air bubbles move up to make room."),
            describeValue("Overlay", "the hunger bar itself turns golden as far as your saturation reaches."),
            describeValue("Text", "your saturation level as a number next to the hunger bar."),
            note("Bar Above and Overlay need the hunger bar: they don't show while HUD Bars hides it.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    /** "On" is what Kirmod.cfg has from when the number was the only style: it is the first style now. */
    public int findValue(String name)
    {
        return "on".equals(KirUtil.normalize(name)) ? BAR_ABOVE : super.findValue(name);
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 0 || mc.thePlayer == null)
        {
            return;
        }

//#if MC >= 1.0
        this.saturation = KirCompat.saturationLevel(mc.thePlayer);
        this.food = KirCompat.foodLevel(mc.thePlayer);
//#endif
    }

    public float getSaturation()
    {
        return this.saturation;
    }

    public int getFood()
    {
        return this.food;
    }
}
