package net.minecraft.src;

/**
 * HUD Bars: hides the hunger bar, the armor bar or both. With only the hunger bar hidden, the armor bar moves into its
 * place, right of the hearts. The hearts always stay. Drawn by KirHud.
 */
public class KirModuleHudBars extends KirModule
{
    public static final int HIDE_HUNGER = 1;
    public static final int HIDE_ARMOR = 2;
    public static final int HIDE_BOTH = 3;

    private static final String[] VALUES = new String[] {"Default", "Hide Hunger", "Hide Armor", "Hide Both"};

    public KirModuleHudBars()
    {
        super("hudBars", "HUD Bars", "HUD Bars", 0, "hudbars");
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
        String[] var1 = new String[] {
            "Hides the hunger bar or the armor bar above the hotbar. The hearts always stay.",
            describeValue("Default", "vanilla, both bars show."),
            describeValue("Hide Hunger", "no hunger bar; the armor bar moves into its place, right of the hearts."),
            describeValue("Hide Armor", "no armor bar."),
            describeValue("Hide Both", "neither bar, only the hearts (and air bubbles under water)."),
            note("Only the HUD changes: you still get hungry, and armor still protects you.")
        };

        if (KirCompat.ARMOR_ABOVE_HEARTS)
        {
            return var1;
        }

        String[] var2 = new String[var1.length + 1];
        System.arraycopy(var1, 0, var2, 0, var1.length);
        var2[var1.length] = "\u00a7eMinecraft " + KirEdition.MC_VERSION + " has no hunger bar, and its armor bar is right of the hearts already: Hide Hunger changes nothing.";
        return var2;
    }
}
