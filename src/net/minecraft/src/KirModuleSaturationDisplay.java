package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Hunger/Saturation Display: shows the actual saturation value behind the hunger bar on the HUD. These
 * old versions hide it completely. Draws the saturation level as a number next to the hunger bar.
 *
 * Not available before 1.0 (hunger was added in Beta 1.8, but FoodStats is accessible from 1.0).
 */
public class KirModuleSaturationDisplay extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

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
            describeValue("On", "shows your saturation level as a number on the HUD.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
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
