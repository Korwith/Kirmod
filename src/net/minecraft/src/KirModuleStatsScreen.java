//#if MC >= b1.0
package net.minecraft.src;

/**
 * Statistics Screen (1.40), in the Interface tab: whether the game's Statistics button opens Kirmod's screen
 * (GuiKirmodStats: an overview with charts, sortable and searchable lists, and stats backups) or vanilla's own.
 */
public class KirModuleStatsScreen extends KirModule
{
    private static final String[] VALUES = new String[] {"Modern", "Classic"};

    public KirModuleStatsScreen()
    {
        super("statsScreen", "Statistics Screen", "Stats Screen", 0, "statsscreen", "stats");
    }

    public String getCategory()
    {
        return CATEGORY_INTERFACE;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "The screen the Statistics button in the game menu opens.",
            describeValue("Modern", "Kirmod's: an overview with pie charts, lists you can sort and search, and your statistics backups."),
            describeValue("Classic", "Minecraft's own screen, as it always was."),
            note("The modern screen has a Classic View button too. Stats backups keep running with either.")
        };
    }

    /** Whether the Statistics button opens Kirmod's screen. */
    public boolean isModern()
    {
        return this.isEnabled() && this.getValue() == 0;
    }
}
//#endif
