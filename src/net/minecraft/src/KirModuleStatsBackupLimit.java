//#if MC >= b1.0
package net.minecraft.src;

/**
 * Keep Stats Backups (1.40), in the Backups tab: how many automatic statistics backups are kept (KirStats). Ones made
 * with "Backup Now" are kept; the backups made before a restore are kept up to 5.
 */
public class KirModuleStatsBackupLimit extends KirModule
{
    private static final String[] VALUES = new String[] {"5", "10", "20", "50", "All"};
    private static final int[] LIMITS = new int[] {5, 10, 20, 50, 0};

    public KirModuleStatsBackupLimit()
    {
        super("statsBackupLimit", "Keep Stats Backups", "Keep Stats Backups", 1, "statsbackuplimit", "keepstatsbackups");
    }

    public String getCategory()
    {
        return CATEGORY_BACKUPS;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "How many automatic statistics backups are kept. After each one, the oldest automatic ones past this are deleted.",
            describeValue("All", "never deletes any (each is only a few kilobytes)."),
            note("Backups made with \"Backup Now\" are never deleted by this.")
        };
    }

    /** How many automatic stats backups to keep, or 0 for all. */
    public int getLimit()
    {
        return LIMITS[this.getValue()];
    }
}
//#endif
