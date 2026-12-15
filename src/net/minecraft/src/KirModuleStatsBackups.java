//#if MC >= b1.0
package net.minecraft.src;

import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Stats Backup (1.40), in the Backups tab under the world backup settings: how often the statistics are backed up
 * (KirStats). Its panel shows whose stats they are and how the last check or backup went, with "Backup Now" and
 * "Statistics..." (the modern stats screen's Backups tab). This module also runs KirStats every frame, so the edit
 * check and the journal work whichever stats screen is chosen; switching it off in Kirmod.cfg turns all of it off.
 */
public class KirModuleStatsBackups extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "5 min", "10 min", "15 min", "30 min", "1 hour", "2 hours"};
    private static final long[] MINUTES = new long[] {0L, 5L, 10L, 15L, 30L, 60L, 120L};

    private static final int PANEL_H = 52;
    private static final int BUTTON_H = 16;
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_TEXT_DIM = 0xA0A0A0;
    private static final int COLOR_GOOD = 0x7EE08A;
    private static final int COLOR_BAD = 0xFF7070;

    /** What "Backup Now" last said, and when. */
    private String result;
    private long resultTime;

    /** The newest backup's date, read when the panel is drawn (at most once a second). */
    private long newest;
    private int count;
    private long countedAt;

    public KirModuleStatsBackups()
    {
        super("statsBackup", "Stats Backup", "Stats Backup", 3, "statsbackup", "statsbackups");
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
            "Backs up your statistics and achievements every so often, in .minecraft/kirmod/stats. Minecraft is known to lose them in a crash; restore a backup from the Statistics screen.",
            describeValue("Off", "only \"Backup Now\" makes backups."),
            describeValue("5 min to 2 hours", "time played in a world between backups (made only if the stats changed)."),
            note("Backups are sealed: one that is edited fails its check and is removed. Kirmod also checks the stats when they load, and resets ones changed outside the game."),
            KirCompat.HAS_WORLD_STATS ? note("From 1.7 each singleplayer world keeps its own statistics, so each world has its own backups. Multiplayer stats are the server's.") : note("Before 1.7 the stats are your own, shared by every world and server.")
        };
    }

    /** The time between automatic backups in milliseconds, or 0 when Off. */
    public long getInterval()
    {
        return MINUTES[this.getValue()] * 60000L;
    }

    public void update(Minecraft mc)
    {
        KirStats.tick(mc, this.getInterval(), mod_Kirmod.STATS_BACKUP_LIMIT.isEnabled() ? mod_Kirmod.STATS_BACKUP_LIMIT.getLimit() : 10);

        // From 1.7 stats are set on the server thread: its world tick hook is needed while some are waiting.
        if (KirStats.hasPendingServerWork())
        {
            KirWorldHook.installAll(mc);
        }
    }

    public void onServerWorldTick(World world)
    {
        if (KirStats.hasPendingServerWork())
        {
            KirStats.serverTick();
        }
    }

    /* ------------------------------------------------------------------ The panel under the row */

    public boolean isPreviewAlwaysOpen()
    {
        return true;
    }

    public int getPreviewHeight(int width)
    {
        return PANEL_H;
    }

    public void drawPreview(Minecraft mc, int left, int y, int right, int mouseX, int mouseY)
    {
        FontRenderer var7 = mc.fontRenderer;
        long var8 = System.currentTimeMillis();

        // Kirmod's tick doesn't run at the main menu of the oldest versions: the panel keeps the stats checked there.
        this.update(mc);

        if (var8 - this.countedAt > 1000L)
        {
            this.countedAt = var8;
            List var10 = KirStats.getBackups();
            this.count = var10.size();
            this.newest = var10.isEmpty() ? 0L : ((KirStats.Record)var10.get(0)).created;
        }

        int var11 = left + 6;
        int var12 = right - left - 12;
        String var13 = KirStats.whyNot(mc);
        String var14 = KirStats.hasProfile() ? "§lStatistics§r  ·  " + KirStats.getProfileTitle() : "§lStatistics";
        var7.drawString(KirCompat.trimToWidth(var7, var14, var12), var11, y + 6, COLOR_TEXT);

        String var15;
        int var16 = COLOR_TEXT_DIM;

        if (this.result != null && var8 - this.resultTime < 8000L)
        {
            var15 = this.result;
            var16 = this.result.startsWith("Statistics backed up") ? COLOR_GOOD : COLOR_BAD;
        }
        else if (KirStats.isNoticeRecent())
        {
            var15 = KirStats.getNotice();
            var16 = KirStats.isNoticeBad() ? COLOR_BAD : COLOR_GOOD;
        }
        else if (var13 != null)
        {
            var15 = var13;
        }
        else
        {
            var15 = (this.count == 0 ? "No backups yet" : this.count + (this.count == 1 ? " backup, newest " : " backups, newest ") + KirBackups.formatAgo(this.newest)) + (this.getInterval() > 0L ? "" : "  ·  Stats Backup is off");
        }

        var7.drawString(KirCompat.trimToWidth(var7, var15, var12), var11, y + 17, var16);

        int var17 = (right - left - 12 - 4) / 2;
        int var18 = y + PANEL_H - 6 - BUTTON_H;
        boolean var19 = mouseX >= var11 && mouseX < var11 + var17 && mouseY >= var18 && mouseY < var18 + BUTTON_H;
        boolean var20 = mouseX >= right - 6 - var17 && mouseX < right - 6 && mouseY >= var18 && mouseY < var18 + BUTTON_H;
        KirModuleBackups.drawButton(var7, var11, var18, var11 + var17, "Backup Now", var13 == null, var19);
        KirModuleBackups.drawButton(var7, right - 6 - var17, var18, right - 6, "Statistics...", true, var20);
    }

    public boolean previewClicked(int left, int y, int right, int mouseX, int mouseY, int button)
    {
        if (button != 0)
        {
            return false;
        }

        Minecraft var7 = ModLoader.getMinecraftInstance();
        int var8 = (right - left - 12 - 4) / 2;
        int var9 = y + PANEL_H - 6 - BUTTON_H;

        if (mouseY < var9 || mouseY >= var9 + BUTTON_H)
        {
            return false;
        }

        if (mouseX >= left + 6 && mouseX < left + 6 + var8)
        {
            if (KirStats.whyNot(var7) != null)
            {
                return false;
            }

            this.result = KirStats.backupNow(var7);
            this.resultTime = System.currentTimeMillis();
            this.countedAt = 0L;
            return true;
        }

        if (mouseX >= right - 6 - var8 && mouseX < right - 6)
        {
            var7.displayGuiScreen(new GuiKirmodStats(var7.currentScreen, GuiKirmodStats.TAB_BACKUPS));
            return true;
        }

        return false;
    }
}
//#endif
