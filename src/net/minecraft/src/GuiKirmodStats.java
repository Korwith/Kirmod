//#if MC >= b1.0
package net.minecraft.src;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Kirmod's statistics screen (1.40), opened by the game menu's Statistics button in place of vanilla's (Statistics
 * Screen: Modern, in the Interface tab), laid out like Kirmod's other screens: flat, semi-transparent panels, a
 * sidebar of tabs, an accent colour.
 *
 * - Overview: the headline figures as cards (time played, distance, blocks mined, items crafted, mobs killed,
 *   achievements), a pie chart of how the player travels and one of what they mine, craft, use or kill (click its
 *   title for the next).
 * - General: every general stat, grouped (sessions, movement, combat, other), distances with bars.
 * - Blocks, Items and (from 1.7) Mobs: a table with icons, sorted by any column (click its header, again to flip),
 *   searchable, or a pie chart of the column sorted by (the List / Chart button).
 * - Backups: the statistics backups (KirStats), with Backup Now, Restore, Delete, and the backup settings.
 *
 * "Classic View" opens vanilla's screen over this one. From 1.7 the server sends the stats when a stats screen asks
 * (IProgressMeter tells it they came), so the screen says it is loading until then.
 */
//#if MC < 1.7
public class GuiKirmodStats extends KirScreenBase
//#else
public class GuiKirmodStats extends KirScreenBase implements IProgressMeter
//#endif
{
    public static final int TAB_OVERVIEW = 0;
    public static final int TAB_GENERAL = 1;
    public static final int TAB_BLOCKS = 2;
    public static final int TAB_ITEMS = 3;
    public static final int TAB_MOBS = 4;
    public static final int TAB_BACKUPS = 5;

    private static final String[] TAB_NAMES = new String[] {"Overview", "General", "Blocks", "Items", "Mobs", "Backups"};
    /** Each tab's icon: book, paper, grass, iron pickaxe, bone, bookshelf. */
    private static final int[] TAB_ICONS = new int[] {340, 339, 2, 257, 352, 47};

    private static final String[][] COLUMNS = new String[][] {null, null, {"Mined", "Crafted", "Placed"}, {"Crafted", "Used", "Broken"}, {"Killed", "Killed by"}, null};
    private static final int[][] COLUMN_KINDS = new int[][] {null, null, {KirStats.MINE, KirStats.CRAFT, KirStats.USE}, {KirStats.CRAFT, KirStats.USE, KirStats.BREAK}, {KirStats.KILL, KirStats.KILLED_BY}, null};

    private static final String[] OVERVIEW_CHARTS = new String[] {"Most Mined", "Most Crafted", "Most Used", "Most Killed"};

    private static final int DONE_ID = 0;
    private static final int CLOSE_ID = 1;
    private static final int CLASSIC_ID = 2;
    private static final int VIEW_ID = 3;
    private static final int BACKUP_ID = 4;
    private static final int RESTORE_ID = 5;
    private static final int DELETE_ID = 6;
    private static final int FOLDER_ID = 7;

    private static final int MARGIN = 6;
    private static final int HEADER_H = 18;
    private static final int BUTTON_H = 18;
    private static final int TAB_H = 22;
    private static final int ROW_H = 18;
    private static final int BACKUP_ROW_H = 26;
    private static final int MAX_W = 560;
    private static final int COLUMN_W = 62;

    private static final int COLOR_PANEL = 0x90000000;
    private static final int COLOR_PANEL_HOVER = 0xE0000000;
    private static final int COLOR_SELECTED = 0xD0303030;
    private static final int COLOR_HEADER = 0xB0000000;
    private static final int COLOR_CARD = 0x70000000;
    private static final int COLOR_ACCENT = 0xFF94E4D3;
    private static final int COLOR_TEXT = 0xFFFFFF;
    private static final int COLOR_TEXT_DIM = 0xA0A0A0;
    private static final int COLOR_TAB_TEXT = 0xA8B4B1;
    private static final int COLOR_GOOD = 0x7EE08A;
    private static final int COLOR_BAD = 0xFF7070;
    private static final int COLOR_AUTO = 0xFF3D6F86;
    private static final int COLOR_MANUAL = 0xFF7A5A2A;
    private static final int COLOR_SAFETY = 0xFF6A3D86;

    /** The tab open when the screen was last closed, and each list tab's settings, for the session. */
    static int lastTab = TAB_OVERVIEW;
    private static int overviewChart;
    private static final boolean[] chartView = new boolean[6];
    private static final int[] sortColumn = new int[6];
    private static final boolean[] sortAscending = new boolean[6];

    /** Set while vanilla's screen is open on purpose (Classic View), so it isn't swapped for this one. */
    static boolean classicOpen;

    private static final NumberFormat NUMBERS = NumberFormat.getIntegerInstance(Locale.US);

    private final GuiScreen parentScreen;
    private int tab;
    private GuiTextField searchField;
    private String searchText = "";
    private final float[] scroll = new float[6];
    private int contentHeight;

    /** Layout, from initGui. */
    private int left;
    private int right;
    private int top;
    private int bottom;
    private int sideRight;
    private int cx;
    private int cr;
    private int ct;
    private int cb;
    private int footerY;
    private int searchX;
    private int searchW;

    private final long openedAt = System.currentTimeMillis();
    private boolean downloaded = !KirCompat.HAS_WORLD_STATS;
    private long refreshedAt;
    private GuiIngame hiddenHud;

    /** The stats, read by refresh(). */
    private final List general = new ArrayList();
    private final List[] rows = new List[6];
    private final List shown = new ArrayList();
    private final List distances = new ArrayList();
    private long totalDistance;
    private long totalMined;
    private long totalCrafted;
    private int achievements;
    private int achievementsTotal;
    private int playTime;
    private int mobKills;
    private int deaths;
    private boolean hasStats;

    /** The pie charts as last drawn, for the mouse. */
    private final Pie[] pies = new Pie[] {new Pie(), new Pie()};

    private List backups = new ArrayList();
    private KirStats.Record selectedBackup;
    private String status;
    private boolean statusBad;
    private long statusTime;
    private String tooltip;

    /** A row of the Blocks, Items or Mobs table. */
    private static class Row
    {
        String name;
        int itemId;
        int damage;
        int[] values;
        String[] texts;
    }

    /** A pie chart's slices, where it was drawn, and what each slice is. */
    private static class Pie
    {
        int x;
        int y;
        int r;
        float[] fractions = new float[0];
        int[] colors = new int[0];
        String[] names = new String[0];
        String[] values = new String[0];
        Row[] rows = new Row[0];
        int hot = -1;
    }

    public GuiKirmodStats(GuiScreen parent, int tab)
    {
        this.parentScreen = parent;
        this.tab = tab == TAB_MOBS && !KirCompat.HAS_WORLD_STATS ? TAB_OVERVIEW : tab;

        for (int var3 = 0; var3 < this.rows.length; ++var3)
        {
            this.rows[var3] = new ArrayList();
        }
    }

    /** Swaps an open vanilla stats screen for this one, unless Classic View opened it (mod_Kirmod, every frame). */
    static void swap(Minecraft mc)
    {
        if (mc.currentScreen != null && mc.currentScreen.getClass() == GuiStats.class)
        {
            if (!classicOpen && mod_Kirmod.STATS_SCREEN.isModern())
            {
                mc.displayGuiScreen(new GuiKirmodStats(KirCompat.statsParent((GuiStats)mc.currentScreen), lastTab));
            }
        }
        else
        {
            classicOpen = false;
        }
    }

    public void initGui()
    {
        Keyboard.enableRepeatEvents(true);

        if (this.mc.theWorld != null && this.mc.ingameGUI != null && !(this.mc.ingameGUI instanceof KirHudHider))
        {
            this.hiddenHud = this.mc.ingameGUI;
            this.mc.ingameGUI = new KirHudHider(this.mc, this.hiddenHud);
        }

//#if MC >= 1.7
        if (!this.downloaded && this.mc.thePlayer != null)
        {
            KirCompat.requestStats(this.mc);
        }
//#endif

        int var1 = Math.min(MAX_W, this.width - 2 * MARGIN);
        this.left = (this.width - var1) / 2;
        this.right = this.left + var1;
        this.top = MARGIN + HEADER_H + 4;
        this.footerY = this.height - MARGIN - BUTTON_H;
        this.bottom = this.footerY - 4;
        this.sideRight = this.left + Math.max(78, Math.min(104, var1 / 5));
        this.cx = this.sideRight + 4;
        this.cr = this.right;
        this.ct = this.top;
        this.cb = this.bottom;

        // The search box is in the footer, beside Show Chart.
        this.searchX = this.left + this.textWidth("Show Chart") + 14 + 4;
        this.searchW = Math.max(60, Math.min(160, this.right - 70 - 8 - this.searchX));
        this.searchField = KirCompat.newTextField(this.mc.fontRenderer, this.searchX + 5, this.footerY + 5, this.searchW - 10, 8);
        KirCompat.setDrawsBackground(this.searchField, false);
        KirCompat.setMaxLength(this.searchField, 32);
        this.searchField.setText(this.searchText);

        this.refresh();
        this.reloadBackups();
        this.layoutButtons();
    }

    /** The buttons of the header and the footer, which depend on the tab. */
    private void layoutButtons()
    {
        List var1 = KirCompat.buttons(this);
        var1.clear();
        int var2 = this.addButton(CLOSE_ID, this.right, MARGIN, "x", HEADER_H, HEADER_H);
        this.addButton(CLASSIC_ID, var2 - 2, MARGIN, "Classic View", 0, HEADER_H);
        int var3 = this.addButton(DONE_ID, this.right, this.footerY, "Done", 70, BUTTON_H);

        if (this.tab == TAB_BACKUPS)
        {
            var3 = this.addButton(DELETE_ID, var3 - 2, this.footerY, "Delete", 0, BUTTON_H);
            this.addButton(RESTORE_ID, var3 - 2, this.footerY, "Restore", 0, BUTTON_H);
            int var4 = this.textWidth("Backup Now") + 14;
            var1.add(new GuiKirmod.FlatButton(BACKUP_ID, this.left, this.footerY, var4, BUTTON_H, "Backup Now"));
            var1.add(new GuiKirmod.FlatButton(FOLDER_ID, this.left + var4 + 2, this.footerY, this.textWidth("Open Folder") + 14, BUTTON_H, "Open Folder"));
        }
        else if (this.isListTab())
        {
            String var5 = chartView[this.tab] ? "Show List" : "Show Chart";
            var1.add(new GuiKirmod.FlatButton(VIEW_ID, this.left, this.footerY, this.textWidth("Show Chart") + 14, BUTTON_H, var5));
        }

        this.updateButtons();
    }

    private int textWidth(String s)
    {
        return this.mc.fontRenderer.getStringWidth(s);
    }

    /** Adds a flat button whose right edge is at right; returns its left edge. Width 0 fits the text. */
    private int addButton(int id, int right, int y, String text, int width, int height)
    {
        int var7 = width > 0 ? width : this.textWidth(text) + 14;
        KirCompat.buttons(this).add(new GuiKirmod.FlatButton(id, right - var7, y, var7, height, text));
        return right - var7;
    }

    private void updateButtons()
    {
        List var1 = KirCompat.buttons(this);
        String var2 = KirStats.whyNot(this.mc);

        for (int var3 = 0; var3 < var1.size(); ++var3)
        {
            GuiButton var4 = (GuiButton)var1.get(var3);

            if (var4.id == RESTORE_ID || var4.id == DELETE_ID)
            {
                var4.enabled = this.selectedBackup != null && (var4.id == DELETE_ID || var2 == null);
            }
            else if (var4.id == BACKUP_ID)
            {
                var4.enabled = var2 == null;
            }
            else if (var4.id == CLASSIC_ID)
            {
                var4.enabled = KirCompat.clientStats(this.mc) != null;
            }
        }
    }

    private boolean isListTab()
    {
        return this.tab == TAB_BLOCKS || this.tab == TAB_ITEMS || this.tab == TAB_MOBS;
    }

    /* ------------------------------------------------------------------ Reading the stats */

    /** Reads the stats again (on opening, then every second, as they change while the game runs). */
    private void refresh()
    {
        this.refreshedAt = System.currentTimeMillis();
        this.general.clear();
        this.distances.clear();

        for (int var1 = 0; var1 < this.rows.length; ++var1)
        {
            this.rows[var1].clear();
        }

        this.totalDistance = 0L;
        this.totalMined = 0L;
        this.totalCrafted = 0L;
        this.achievements = 0;
        this.achievementsTotal = 0;
        StatFileWriter var2 = KirCompat.clientStats(this.mc);
        this.hasStats = var2 != null;

        if (var2 == null)
        {
            this.rebuildShown();
            return;
        }

        this.playTime = KirCompat.statValue(var2, StatList.minutesPlayedStat);
        this.mobKills = KirCompat.statValue(var2, StatList.mobKillsStat);
        this.deaths = KirCompat.statValue(var2, StatList.deathsStat);
        Map var3 = new HashMap();
        Map var4 = new HashMap();
        List var5 = KirCompat.allStats();

        for (int var6 = 0; var6 < var5.size(); ++var6)
        {
            StatBase var7 = (StatBase)var5.get(var6);
            int var8 = KirStats.kindOf(var7);
            int var9 = KirCompat.statValue(var2, var7);

            if (var8 == KirStats.ACHIEVEMENT)
            {
                ++this.achievementsTotal;

                if (var9 > 0)
                {
                    ++this.achievements;
                }
            }
            else if (var8 == KirStats.GENERAL)
            {
                this.general.add(new Object[] {var7, Integer.valueOf(var9)});

                if (KirStats.isDistance(var7))
                {
                    this.distances.add(new Object[] {var7, Integer.valueOf(var9)});
                    this.totalDistance += (long)var9;
                }
            }
            else if (var8 != KirStats.KILL && var8 != KirStats.KILLED_BY && var9 != 0)
            {
                int var10 = KirCompat.statItemId(var7);
                Item var11 = var10 < 0 ? null : KirCompat.item(var10);

                if (var11 == null)
                {
                    continue;
                }

                if (var8 == KirStats.MINE)
                {
                    this.totalMined += (long)var9;
                }
                else if (var8 == KirStats.CRAFT)
                {
                    this.totalCrafted += (long)var9;
                }

                boolean var12 = var11 instanceof ItemBlock;
                int var13 = var12 ? TAB_BLOCKS : TAB_ITEMS;
                int var14 = indexOf(COLUMN_KINDS[var13], var8);

                // Blocks have no Broken column; items no Mined one.
                if (var14 < 0)
                {
                    continue;
                }

                Map var15 = var12 ? var3 : var4;
                Row var16 = (Row)var15.get(Integer.valueOf(var10));

                if (var16 == null)
                {
                    var16 = this.newRow(var13, this.itemName(var10), var10, 0);
                    var15.put(Integer.valueOf(var10), var16);
                    this.rows[var13].add(var16);
                }

                var16.values[var14] += var9;
            }
        }

        List var17 = KirCompat.mobStats();

        for (int var18 = 0; var18 < var17.size(); ++var18)
        {
            Object[] var19 = (Object[])var17.get(var18);
            int var20 = KirCompat.statValue(var2, (StatBase)var19[2]);
            int var21 = KirCompat.statValue(var2, (StatBase)var19[3]);

            if (var20 != 0 || var21 != 0)
            {
                Row var22 = this.newRow(TAB_MOBS, (String)var19[1], 383, ((Integer)var19[0]).intValue());
                var22.values[0] = var20;
                var22.values[1] = var21;
                this.rows[TAB_MOBS].add(var22);
            }
        }

        for (int var23 = TAB_BLOCKS; var23 <= TAB_MOBS; ++var23)
        {
            for (int var24 = 0; var24 < this.rows[var23].size(); ++var24)
            {
                Row var25 = (Row)this.rows[var23].get(var24);

                for (int var26 = 0; var26 < var25.values.length; ++var26)
                {
                    var25.texts[var26] = var25.values[var26] == 0 ? "-" : NUMBERS.format((long)var25.values[var26]);
                }
            }
        }

        this.rebuildShown();
    }

    private Row newRow(int tab, String name, int itemId, int damage)
    {
        Row var5 = new Row();
        var5.name = name;
        var5.itemId = itemId;
        var5.damage = damage;
        var5.values = new int[COLUMNS[tab].length];
        var5.texts = new String[COLUMNS[tab].length];
        return var5;
    }

    private static int indexOf(int[] array, int value)
    {
        for (int var2 = 0; var2 < array.length; ++var2)
        {
            if (array[var2] == value)
            {
                return var2;
            }
        }

        return -1;
    }

    private String itemName(int id)
    {
        try
        {
            String var2 = KirCompat.itemDisplayName(KirCompat.stack(id, 1, 0));
            return var2 == null || var2.length() == 0 ? "#" + id : var2;
        }
        catch (Throwable var3)
        {
            return "#" + id;
        }
    }

    /** The list tab's rows, filtered by the search and sorted. */
    private void rebuildShown()
    {
        this.shown.clear();

        if (!this.isListTab())
        {
            return;
        }

        String var1 = this.searchText.toLowerCase();
        List var2 = this.rows[this.tab];

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            Row var4 = (Row)var2.get(var3);

            if (var1.length() == 0 || var4.name.toLowerCase().indexOf(var1) >= 0)
            {
                this.shown.add(var4);
            }
        }

        final int var5 = sortColumn[this.tab];
        final boolean var6 = sortAscending[this.tab];
        Collections.sort(this.shown, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                Row var3 = (Row)a;
                Row var4 = (Row)b;
                int var5x = var5 < 0 ? var3.name.compareToIgnoreCase(var4.name) : (var3.values[var5] < var4.values[var5] ? -1 : (var3.values[var5] > var4.values[var5] ? 1 : var4.name.compareToIgnoreCase(var3.name)));
                return var6 ? var5x : -var5x;
            }
        });
    }

    /** Reads the backups again, keeping the selection. */
    private void reloadBackups()
    {
        java.io.File var1 = this.selectedBackup == null ? null : this.selectedBackup.file;
        this.backups = KirStats.getBackups();
        this.selectedBackup = null;

        for (int var2 = 0; var2 < this.backups.size(); ++var2)
        {
            KirStats.Record var3 = (KirStats.Record)this.backups.get(var2);

            if (var3.file.equals(var1))
            {
                this.selectedBackup = var3;
            }
        }

        this.updateButtons();
    }

    /** From 1.7 singleplayer runs on until the stats come, as with vanilla's screen: a paused server can't send them. */
    public boolean doesGuiPauseGame()
    {
        return this.downloaded;
    }

//#if MC >= 1.7
    /** The server sent the stats (vanilla's stats screen's callback). */
//#if MC < 1.8
    public void func_146509_g()
//#else
    public void doneLoading()
//#endif
    {
        this.downloaded = true;
        this.refresh();
    }
//#endif

    /* ------------------------------------------------------------------ Input */

    protected void actionPerformed(GuiButton par1GuiButton)
    {
        if (!par1GuiButton.enabled)
        {
            return;
        }

        switch (par1GuiButton.id)
        {
            case DONE_ID:
            case CLOSE_ID:
                this.mc.displayGuiScreen(this.parentScreen);
                break;

            case CLASSIC_ID:
                classicOpen = true;
                this.mc.displayGuiScreen(KirCompat.newVanillaStats(this.mc, this));
                break;

            case VIEW_ID:
                chartView[this.tab] = !chartView[this.tab];
                this.scroll[this.tab] = 0.0F;
                this.layoutButtons();
                break;

            case BACKUP_ID:
                this.setStatus(KirStats.backupNow(this.mc));
                this.reloadBackups();
                break;

            case RESTORE_ID:
                if (this.selectedBackup != null)
                {
                    this.mc.displayGuiScreen(KirCompat.yesNo(this, "Restore these statistics?", "From " + KirStats.formatDate(this.selectedBackup.created) + ". The statistics you have now are backed up first.", RESTORE_ID));
                }

                break;

            case DELETE_ID:
                if (this.selectedBackup != null)
                {
                    this.mc.displayGuiScreen(KirCompat.yesNo(this, "Delete this statistics backup?", KirStats.formatDate(this.selectedBackup.created) + ". This can't be undone.", DELETE_ID));
                }

                break;

            case FOLDER_ID:
                java.io.File var2 = KirStats.getProfileDir();
                var2.mkdirs();
                KirCapes.openDir(var2);
        }
    }

    public void confirmClicked(boolean par1, int par2)
    {
        if (par1 && this.selectedBackup != null)
        {
            if (par2 == DELETE_ID)
            {
                this.setStatus(KirStats.delete(this.selectedBackup) ? "Backup deleted" : "Could not delete the backup");
                this.selectedBackup = null;
            }
            else if (par2 == RESTORE_ID)
            {
                this.setStatus(KirStats.restore(this.mc, this.selectedBackup));
            }
        }

        // Showing this screen again runs initGui, which reads everything again.
        this.mc.displayGuiScreen(this);
        this.reloadBackups();
    }

    private void setStatus(String text)
    {
        this.status = text;
        this.statusBad = text.startsWith("Could not") || text.indexOf("failed") >= 0 || text.startsWith("Open") || text.startsWith("In multiplayer") || text.startsWith("Kirmod is");
        this.statusTime = System.currentTimeMillis();
    }

    private void selectTab(int tab)
    {
        if (tab != this.tab)
        {
            this.tab = tab;
            lastTab = tab;
            this.searchField.setFocused(false);
            this.rebuildShown();

            if (tab == TAB_BACKUPS)
            {
                this.reloadBackups();
            }

            this.layoutButtons();
        }
    }

    /** The sidebar's tabs: 1.7 adds Mobs. */
    private int[] tabs()
    {
        return KirCompat.HAS_WORLD_STATS ? new int[] {TAB_OVERVIEW, TAB_GENERAL, TAB_BLOCKS, TAB_ITEMS, TAB_MOBS, TAB_BACKUPS} : new int[] {TAB_OVERVIEW, TAB_GENERAL, TAB_BLOCKS, TAB_ITEMS, TAB_BACKUPS};
    }

    protected void mouseClicked(int par1, int par2, int par3)
    {
        super.mouseClicked(par1, par2, par3);

        if (this.isListTab() && !chartView[this.tab])
        {
            this.searchField.mouseClicked(par1, par2, par3);
        }

        if (par3 != 0)
        {
            return;
        }

        // The notice's dismiss cross.
        if (KirStats.getNotice() != null && par1 >= this.cr - 14 && par1 < this.cr && par2 >= this.ct && par2 < this.ct + 12)
        {
            KirStats.dismissNotice();
            this.playClick();
            return;
        }

        if (par1 >= this.left && par1 < this.sideRight && par2 >= this.top)
        {
            int[] var4 = this.tabs();
            int var5 = (par2 - this.top - 4) / TAB_H;

            if (var5 >= 0 && var5 < var4.length)
            {
                this.playClick();
                this.selectTab(var4[var5]);
            }

            return;
        }

        if (par1 < this.cx || par1 >= this.cr || par2 < this.ct || par2 >= this.cb)
        {
            return;
        }

        int var6 = this.ct + this.noticeHeight();

        if (this.tab == TAB_OVERVIEW)
        {
            // The second chart's title cycles what it shows.
            Pie var7 = this.pies[1];

            if (var7.r > 0 && par2 >= var7.y - var7.r - 16 && par2 < var7.y - var7.r - 4 && par1 >= var7.x - var7.r - 4 && par1 < this.cr - 4)
            {
                overviewChart = (overviewChart + 1) % (KirCompat.HAS_WORLD_STATS ? 4 : 3);
                this.playClick();
            }
        }
        else if (this.isListTab() && chartView[this.tab])
        {
            // The chart's title shows the next column (and sorts the list by it).
            Pie var13 = this.pies[0];

            if (var13.r > 0 && par2 >= var13.y - var13.r - 16 && par2 < var13.y - var13.r - 4)
            {
                sortColumn[this.tab] = (Math.max(0, sortColumn[this.tab]) + 1) % COLUMNS[this.tab].length;
                sortAscending[this.tab] = false;
                this.rebuildShown();
                this.playClick();
            }
        }
        else if (this.isListTab())
        {
            // A column header sorts by it.
            int var8 = var6;

            if (par2 >= var8 && par2 < var8 + 12)
            {
                int var9 = this.columnAt(par1);
                this.playClick();

                if (var9 == sortColumn[this.tab])
                {
                    sortAscending[this.tab] = !sortAscending[this.tab];
                }
                else
                {
                    sortColumn[this.tab] = var9;
                    sortAscending[this.tab] = var9 < 0;
                }

                this.rebuildShown();
            }
        }
        else if (this.tab == TAB_BACKUPS)
        {
            int var10 = this.backupListTop();
            int var11 = (par2 - var10 + (int)this.scroll[TAB_BACKUPS]) / BACKUP_ROW_H;

            if (par2 >= var10 && var11 >= 0 && var11 < this.backups.size())
            {
                this.playClick();
                this.selectedBackup = (KirStats.Record)this.backups.get(var11);
                this.updateButtons();
            }
            else if (par2 >= var6 + 30 && par2 < var6 + 46)
            {
                // The settings buttons.
                int var12 = (this.cr - this.cx - 16) / 2;

                if (par1 >= this.cx + 6 && par1 < this.cx + 6 + var12)
                {
                    mod_Kirmod.STATS_BACKUP.cycleValue(1);
                    this.playClick();
                }
                else if (par1 >= this.cr - 6 - var12 && par1 < this.cr - 6)
                {
                    mod_Kirmod.STATS_BACKUP_LIMIT.cycleValue(1);
                    this.playClick();
                }
            }
        }
    }

    /** The column (or -1 for the name) at x in a list tab's table. */
    private int columnAt(int x)
    {
        int var2 = COLUMNS[this.tab].length;
        int var3 = this.cr - 8 - var2 * COLUMN_W;

        if (x < var3)
        {
            return -1;
        }

        return Math.min(var2 - 1, (x - var3) / COLUMN_W);
    }

    public void handleMouseInput()
    {
        super.handleMouseInput();
        int var1 = Mouse.getEventDWheel();

        if (var1 != 0)
        {
            this.scroll[this.tab] += var1 > 0 ? -(float)ROW_H * 2.0F : (float)ROW_H * 2.0F;
            this.clampScroll();
        }
    }

    private void clampScroll()
    {
        int var1 = Math.max(0, this.contentHeight - this.viewHeight());
        this.scroll[this.tab] = Math.max(0.0F, Math.min((float)var1, this.scroll[this.tab]));
    }

    /** The height of the scrolled part of the tab. */
    private int viewHeight()
    {
        int var1 = this.ct + this.noticeHeight();

        if (this.isListTab() && !chartView[this.tab])
        {
            var1 += 14;
        }
        else if (this.tab == TAB_BACKUPS)
        {
            var1 = this.backupListTop();
        }

        return this.cb - var1;
    }

    protected void keyTyped(char par1, int par2)
    {
        if (par2 == Keyboard.KEY_ESCAPE)
        {
            this.mc.displayGuiScreen(this.parentScreen);
            return;
        }

        if (this.isListTab() && !chartView[this.tab])
        {
            if (!this.searchField.isFocused() && par1 >= ' ' && par1 != 127 && !KirUtil.ctrlDown())
            {
                this.searchField.setFocused(true);
            }

            if (this.searchField.textboxKeyTyped(par1, par2) && !this.searchField.getText().equals(this.searchText))
            {
                this.searchText = this.searchField.getText();
                this.scroll[this.tab] = 0.0F;
                this.rebuildShown();
            }
        }

        // Tab moves to the next tab.
        if (par2 == Keyboard.KEY_TAB)
        {
            int[] var3 = this.tabs();
            int var4 = 0;

            while (var4 < var3.length && var3[var4] != this.tab)
            {
                ++var4;
            }

            this.selectTab(var3[(var4 + 1) % var3.length]);
        }
    }

    public void updateScreen()
    {
        this.searchField.updateCursorCounter();

        // The journal and the check, also where Kirmod's own tick doesn't run (the main menu of the oldest versions).
        if (mod_Kirmod.STATS_BACKUP.isEnabled())
        {
            mod_Kirmod.STATS_BACKUP.update(this.mc);
        }

        if (System.currentTimeMillis() - this.refreshedAt > 1000L)
        {
            this.refresh();
        }

        // From 1.7 the stats might never come (a server that doesn't answer): show what the client has.
        if (!this.downloaded && System.currentTimeMillis() - this.openedAt > 5000L)
        {
            this.downloaded = true;
        }

        this.updateButtons();
    }

    public void onGuiClosed()
    {
        Keyboard.enableRepeatEvents(false);
        lastTab = this.tab;

        if (this.hiddenHud != null)
        {
            if (this.mc.ingameGUI instanceof KirHudHider)
            {
                this.mc.ingameGUI = this.hiddenHud;
            }

            this.hiddenHud = null;
        }
    }

    private void playClick()
    {
        KirCompat.playUiSound(this.mc, "random.click", 1.0F, 1.0F);
    }

    /* ------------------------------------------------------------------ Drawing */

    public void drawScreen(int par1, int par2, float par3)
    {
        this.tooltip = null;

        if (this.mc.theWorld == null)
        {
            KirCompat.drawDirtBackground(this, 0);
        }
        else
        {
            if (mod_Kirmod.MENU_BLUR.isEnabled())
            {
                mod_Kirmod.MENU_BLUR.blurScreen(this.mc, this.width, this.height);
            }

            if (mod_Kirmod.MENU_DARKNESS.isEnabled() && mod_Kirmod.MENU_DARKNESS.getValue() > 0)
            {
                drawRect(0, 0, this.width, this.height, (int)(mod_Kirmod.MENU_DARKNESS.getAlpha() * 255.0F) << 24);
            }
        }

        FontRenderer var4 = this.mc.fontRenderer;
        int var5 = this.headerRight();
        drawRect(this.left, MARGIN, var5, MARGIN + HEADER_H, COLOR_HEADER);
        KirPieChart.item(this.mc, KirCompat.stack(340, 1, 0), this.left + 2, MARGIN + 1);
        var4.drawString("§lStatistics", this.left + 22, MARGIN + (HEADER_H - 8) / 2, COLOR_TEXT);
        String var6 = KirStats.hasProfile() ? KirStats.getProfileTitle() + "  ·  " + KirEdition.MC_VERSION : KirEdition.MC_VERSION;
        int var7 = this.left + 22 + var4.getStringWidth("§lStatistics") + 8;
        var4.drawString(KirCompat.trimToWidth(var4, var6, var5 - var7 - 6), var7, MARGIN + (HEADER_H - 8) / 2, COLOR_TEXT_DIM);

        this.drawSidebar(par1, par2);
        drawRect(this.cx, this.ct, this.cr, this.cb, COLOR_PANEL);
        int var8 = this.ct + this.drawNotice(par1, par2);

        if (!this.hasStats)
        {
            this.drawEmpty(var8, "No statistics yet", this.mc.theWorld == null ? "Open a world to see your statistics" : "They show up once the game has read them");
        }
        else if (!this.downloaded && this.tab != TAB_BACKUPS)
        {
            this.drawEmpty(var8, "Loading statistics...", "Waiting for the server to send them");
        }
        else
        {
            switch (this.tab)
            {
                case TAB_OVERVIEW:
                    this.drawOverview(var8, par1, par2);
                    break;

                case TAB_GENERAL:
                    this.drawGeneral(var8, par1, par2);
                    break;

                case TAB_BACKUPS:
                    this.drawBackups(var8, par1, par2);
                    break;

                default:
                    if (chartView[this.tab])
                    {
                        this.drawListChart(var8, par1, par2);
                    }
                    else
                    {
                        this.drawList(var8, par1, par2);
                    }
            }
        }

        if (this.isListTab() && !chartView[this.tab] && this.hasStats)
        {
            this.drawSearch();
        }

        this.clampScroll();
        super.drawScreen(par1, par2, par3);

        if (this.tooltip != null)
        {
            this.drawTooltip(this.tooltip, par1, par2);
        }
    }

    /** The search box in the footer, underlined in the accent colour while typing. */
    private void drawSearch()
    {
        boolean var1 = this.searchField.isFocused();
        drawRect(this.searchX, this.footerY, this.searchX + this.searchW, this.footerY + BUTTON_H, var1 ? COLOR_PANEL_HOVER : COLOR_PANEL);

        if (var1)
        {
            drawRect(this.searchX, this.footerY + BUTTON_H - 1, this.searchX + this.searchW, this.footerY + BUTTON_H, COLOR_ACCENT);
        }

        this.searchField.drawTextBox();

        if (this.searchField.getText().length() == 0 && !var1)
        {
            this.mc.fontRenderer.drawString("Search " + TAB_NAMES[this.tab].toLowerCase() + "...", this.searchX + 5, this.footerY + 5, COLOR_TEXT_DIM);
        }
    }

    private int headerRight()
    {
        int var1 = this.right;
        List var2 = KirCompat.buttons(this);

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            GuiButton var4 = (GuiButton)var2.get(var3);

            if (KirCompat.buttonY(var4) == MARGIN)
            {
                var1 = Math.min(var1, KirCompat.buttonX(var4) - 2);
            }
        }

        return var1;
    }

    private void drawSidebar(int mouseX, int mouseY)
    {
        drawRect(this.left, this.top, this.sideRight, this.bottom, COLOR_PANEL);
        int[] var3 = this.tabs();
        FontRenderer var4 = this.mc.fontRenderer;

        for (int var5 = 0; var5 < var3.length; ++var5)
        {
            int var6 = var3[var5];
            int var7 = this.top + 4 + var5 * TAB_H;
            boolean var8 = var6 == this.tab;
            boolean var9 = mouseX >= this.left && mouseX < this.sideRight && mouseY >= var7 && mouseY < var7 + TAB_H;

            if (var8 || var9)
            {
                drawRect(this.left, var7, this.sideRight, var7 + TAB_H, var8 ? COLOR_SELECTED : 0x60000000);
            }

            if (var8)
            {
                drawRect(this.left, var7, this.left + 2, var7 + TAB_H, COLOR_ACCENT);
            }

            KirPieChart.item(this.mc, KirCompat.stack(TAB_ICONS[var6], 1, 0), this.left + 5, var7 + 3);
            var4.drawString(KirCompat.trimToWidth(var4, TAB_NAMES[var6], this.sideRight - this.left - 28), this.left + 25, var7 + 7, var8 || var9 ? COLOR_TEXT : COLOR_TAB_TEXT);
        }

        // Under the tabs: how many achievements, as a small ring.
        int var10 = this.top + 4 + var3.length * TAB_H + 10;

        if (this.hasStats && this.achievementsTotal > 0 && var10 + 60 < this.bottom)
        {
            int var11 = (this.left + this.sideRight) / 2;
            int var12 = var10 + 22;
            float var13 = (float)this.achievements / (float)this.achievementsTotal;
            KirPieChart.draw(var11, var12, 20, new float[] {var13, 1.0F - var13}, new int[] {COLOR_ACCENT & 0xFFFFFF, 0x303030}, -1);
            KirPieChart.disc(var11, var12, 13, 0xFF202020);
            String var14 = (int)(var13 * 100.0F) + "%";
            var4.drawString(var14, var11 - var4.getStringWidth(var14) / 2, var12 - 4, COLOR_TEXT);
            String var15 = this.achievements + " / " + this.achievementsTotal;
            var4.drawString(var15, var11 - var4.getStringWidth(var15) / 2, var12 + 26, COLOR_TEXT_DIM);
            String var16 = "achievements";
            var4.drawString(var16, var11 - var4.getStringWidth(var16) / 2, var12 + 36, COLOR_TEXT_DIM);
        }
    }

    /** The notice of the last check or restore, at the top of the content, with a cross; returns its height. */
    private int drawNotice(int mouseX, int mouseY)
    {
        String var3 = KirStats.getNotice();

        if (var3 == null)
        {
            return 0;
        }

        FontRenderer var4 = this.mc.fontRenderer;
        List var5 = KirCompat.wrapToWidth(var4, var3, this.cr - this.cx - 24);
        int var6 = this.noticeHeight();
        int var7 = KirStats.isNoticeBad() ? 0xC0602020 : 0xC0205A30;
        drawRect(this.cx, this.ct, this.cr, this.ct + var6 - 2, var7);
        drawRect(this.cx, this.ct, this.cx + 2, this.ct + var6 - 2, KirStats.isNoticeBad() ? 0xFFFF7070 : 0xFF7EE08A);

        for (int var8 = 0; var8 < var5.size() && var8 < 3; ++var8)
        {
            var4.drawString((String)var5.get(var8), this.cx + 8, this.ct + 4 + var8 * 10, COLOR_TEXT);
        }

        boolean var9 = mouseX >= this.cr - 14 && mouseX < this.cr && mouseY >= this.ct && mouseY < this.ct + 12;
        var4.drawString("x", this.cr - 10, this.ct + 3, var9 ? COLOR_TEXT : COLOR_TEXT_DIM);
        return var6;
    }

    private int noticeHeight()
    {
        String var1 = KirStats.getNotice();

        if (var1 == null)
        {
            return 0;
        }

        int var2 = Math.min(3, KirCompat.wrapToWidth(this.mc.fontRenderer, var1, this.cr - this.cx - 24).size());
        return 8 + var2 * 10;
    }

    private void drawEmpty(int y, String title, String detail)
    {
        int var4 = (this.cx + this.cr) / 2;
        int var5 = (y + this.cb) / 2 - 10;
        this.drawCenteredString(this.mc.fontRenderer, title, var4, var5, COLOR_TEXT);
        this.drawCenteredString(this.mc.fontRenderer, detail, var4, var5 + 12, COLOR_TEXT_DIM);
    }

    /** Starts clipping to the content area below y, scrolled; returns the scrolled top. */
    private int beginContent(int y)
    {
        this.beginScissor(this.cx, y, this.cr - this.cx, this.cb - y);
        return y - (int)this.scroll[this.tab];
    }

    private void endContent(int y, int height)
    {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        this.contentHeight = height;
        int var3 = this.cb - y;

        // A thin scroll indicator.
        if (height > var3 && var3 > 0)
        {
            int var4 = Math.max(12, var3 * var3 / height);
            int var5 = y + (int)(this.scroll[this.tab] * (float)(var3 - var4) / (float)(height - var3));
            drawRect(this.cr - 3, var5, this.cr - 1, var5 + var4, 0xA0FFFFFF);
        }
    }

    /* ------------------------------------------------------------------ Overview */

    private void drawOverview(int y, int mouseX, int mouseY)
    {
        FontRenderer var4 = this.mc.fontRenderer;
        int var5 = this.beginContent(y);
        int var6 = this.cr - this.cx - 12;
        int var7 = var6 >= 640 ? 6 : 3;
        int var8 = (var6 - (var7 - 1) * 4) / var7;
        String[][] var9 = new String[][] {
            {"Time Played", KirCompat.formatStat(StatList.minutesPlayedStat, this.playTime), "in game"},
            {"Distance", KirCompat.formatStat(StatList.distanceWalkedStat, (int)Math.min(2147483647L, this.totalDistance)), "all travel"},
            {"Blocks Mined", NUMBERS.format(this.totalMined), this.rows[TAB_BLOCKS].size() + " kinds of block"},
            {"Items Crafted", NUMBERS.format(this.totalCrafted), "blocks and items"},
            {"Mobs Killed", NUMBERS.format((long)this.mobKills), this.deaths + (this.deaths == 1 ? " death" : " deaths")},
            {"Achievements", this.achievements + " / " + this.achievementsTotal, this.achievementsTotal > 0 ? (int)((float)this.achievements * 100.0F / (float)this.achievementsTotal) + "% earned" : ""}};
        int var10 = var5 + 6;

        for (int var11 = 0; var11 < var9.length; ++var11)
        {
            int var12 = this.cx + 6 + var11 % var7 * (var8 + 4);
            int var13 = var10 + var11 / var7 * 46;
            drawRect(var12, var13, var12 + var8, var13 + 42, COLOR_CARD);
            drawRect(var12, var13, var12 + var8, var13 + 1, 0x18FFFFFF);
            drawRect(var12, var13 + 41, var12 + var8, var13 + 42, KirPieChart.COLORS[var11] | 0xFF000000);
            var4.drawString(KirCompat.trimToWidth(var4, var9[var11][0], var8 - 10), var12 + 5, var13 + 4, COLOR_TEXT_DIM);
            KirPieChart.big(var4, var9[var11][1], var12 + 5, var13 + 14, var8 - 10, COLOR_TEXT);
            var4.drawString(KirCompat.trimToWidth(var4, var9[var11][2], var8 - 10), var12 + 5, var13 + 31, 0x808080);
        }

        int var14 = var10 + (var9.length + var7 - 1) / var7 * 46 + 6;
        int var15 = (this.cr - this.cx - 16) / 2;
        int var16 = Math.max(18, Math.min(90, Math.min((var15 - 122) / 2, (this.cb - var14 - 30) / 2)));
        int var17 = var14 + 16 + var16;

        // How the player travels.
        Pie var18 = this.pies[0];
        this.fillPie(var18, this.distances, true);
        this.drawPieBlock(var18, "How You Travel", false, this.cx + 6, var17, var16, var15, mouseX, mouseY, y);

        // What they mine, craft, use or kill.
        Pie var19 = this.pies[1];
        this.fillTopPie(var19, overviewChart);
        this.drawPieBlock(var19, OVERVIEW_CHARTS[overviewChart], true, this.cx + 10 + var15, var17, var16, var15, mouseX, mouseY, y);
        this.endContent(y, var17 + var16 + 12 - var5);
    }

    /** A pie of general stats (stat, value pairs). */
    private void fillPie(Pie pie, List stats, boolean distance)
    {
        List var4 = new ArrayList(stats);
        Collections.sort(var4, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                return ((Integer)((Object[])b)[1]).compareTo((Integer)((Object[])a)[1]);
            }
        });
        long var5 = 0L;
        int var7 = 0;

        for (int var8 = 0; var8 < var4.size(); ++var8)
        {
            int var9 = ((Integer)((Object[])var4.get(var8))[1]).intValue();

            if (var9 > 0)
            {
                var5 += (long)var9;
                ++var7;
            }
        }

        this.setPieSize(pie, var7);

        for (int var10 = 0; var10 < var7; ++var10)
        {
            Object[] var11 = (Object[])var4.get(var10);
            StatBase var12 = (StatBase)var11[0];
            int var13 = ((Integer)var11[1]).intValue();
            pie.fractions[var10] = (float)var13 / (float)var5;
            pie.colors[var10] = KirPieChart.COLORS[var10 % KirPieChart.COLORS.length];
            pie.names[var10] = shortStatName(var12);
            pie.values[var10] = KirCompat.formatStat(var12, var13);
        }
    }

    /** "Distance Walked" and the like, without the words every distance shares. */
    private static String shortStatName(StatBase stat)
    {
        String var1 = KirCompat.statName(stat);
        return var1.startsWith("Distance by ") ? "By " + var1.substring(12) : (var1.startsWith("Distance ") ? var1.substring(9) : var1);
    }

    /** A pie of the top rows of a table: which is 0 mined, 1 crafted, 2 used, 3 mobs killed. */
    private void fillTopPie(Pie pie, int which)
    {
        List var3 = new ArrayList();
        final int var4;

        if (which == 3)
        {
            var3.addAll(this.rows[TAB_MOBS]);
            var4 = 0;
        }
        else if (which == 0)
        {
            var3.addAll(this.rows[TAB_BLOCKS]);
            var4 = 0;
        }
        else
        {
            // Crafted and used count blocks and items alike.
            var3.addAll(this.rows[TAB_BLOCKS]);
            var3.addAll(this.rows[TAB_ITEMS]);
            var4 = which == 1 ? -1 : -2;
        }

        this.fillRowsPie(pie, var3, var4);
    }

    /** The value a row has for a column; -1 is crafted and -2 used, whichever table the row is in. */
    private static int rowValue(Row row, int column)
    {
        if (column >= 0)
        {
            return row.values[column];
        }

        // Blocks are Mined, Crafted, Placed; items Crafted, Used, Broken.
        boolean var2 = row.values.length == 3 && row.texts.length == 3 && row.itemId >= 0 && KirCompat.item(row.itemId) instanceof ItemBlock;
        return column == -1 ? row.values[var2 ? 1 : 0] : row.values[var2 ? 2 : 1];
    }

    /** A pie of the nine biggest rows by a column, and the rest as Other. */
    private void fillRowsPie(Pie pie, List rows, final int column)
    {
        List var4 = new ArrayList();

        for (int var5 = 0; var5 < rows.size(); ++var5)
        {
            if (rowValue((Row)rows.get(var5), column) > 0)
            {
                var4.add(rows.get(var5));
            }
        }

        Collections.sort(var4, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                int var3 = rowValue((Row)a, column);
                int var4x = rowValue((Row)b, column);
                return var3 > var4x ? -1 : (var3 < var4x ? 1 : 0);
            }
        });
        long var6 = 0L;

        for (int var8 = 0; var8 < var4.size(); ++var8)
        {
            var6 += (long)rowValue((Row)var4.get(var8), column);
        }

        int var9 = Math.min(var4.size(), 9);
        long var10 = 0L;

        for (int var12 = var9; var12 < var4.size(); ++var12)
        {
            var10 += (long)rowValue((Row)var4.get(var12), column);
        }

        this.setPieSize(pie, var9 + (var10 > 0L ? 1 : 0));

        for (int var13 = 0; var13 < var9; ++var13)
        {
            Row var14 = (Row)var4.get(var13);
            int var15 = rowValue(var14, column);
            pie.fractions[var13] = (float)var15 / (float)var6;
            pie.colors[var13] = KirPieChart.COLORS[var13 % KirPieChart.COLORS.length];
            pie.names[var13] = var14.name;
            pie.values[var13] = NUMBERS.format((long)var15);
            pie.rows[var13] = var14;
        }

        if (var10 > 0L)
        {
            pie.fractions[var9] = (float)var10 / (float)var6;
            pie.colors[var9] = KirPieChart.OTHER;
            pie.names[var9] = "Other (" + (var4.size() - var9) + ")";
            pie.values[var9] = NUMBERS.format(var10);
        }
    }

    /** Folds the slices past max - 1 into one "Other" slice, so every slice has a line in the legend. */
    private static void collapse(Pie pie, int max)
    {
        int var2 = pie.fractions.length;

        if (var2 <= max)
        {
            return;
        }

        float var3 = 0.0F;
        int var4 = 0;
        long var5 = 0L;
        boolean var7 = true;

        for (int var8 = max - 1; var8 < var2; ++var8)
        {
            var3 += pie.fractions[var8];
            String var9 = pie.names[var8];

            // An "Other (n)" slice already counts n rows.
            if (var9.startsWith("Other (") && var9.endsWith(")"))
            {
                var4 += Integer.parseInt(var9.substring(7, var9.length() - 1));
            }
            else
            {
                ++var4;
            }

            try
            {
                var5 += NUMBERS.parse(pie.values[var8]).longValue();
            }
            catch (Exception var10)
            {
                // A time or distance: the sum can't be shown as a count.
                var7 = false;
            }
        }

        float[] var11 = new float[max];
        int[] var12 = new int[max];
        String[] var13 = new String[max];
        String[] var14 = new String[max];
        Row[] var15 = new Row[max];
        System.arraycopy(pie.fractions, 0, var11, 0, max - 1);
        System.arraycopy(pie.colors, 0, var12, 0, max - 1);
        System.arraycopy(pie.names, 0, var13, 0, max - 1);
        System.arraycopy(pie.values, 0, var14, 0, max - 1);
        System.arraycopy(pie.rows, 0, var15, 0, max - 1);
        var11[max - 1] = var3;
        var12[max - 1] = KirPieChart.OTHER;
        var13[max - 1] = "Other (" + var4 + ")";
        var14[max - 1] = var7 ? NUMBERS.format(var5) : String.format(Locale.US, "%.1f", new Object[] {Float.valueOf(var3 * 100.0F)}) + "% of the total";
        pie.fractions = var11;
        pie.colors = var12;
        pie.names = var13;
        pie.values = var14;
        pie.rows = var15;
    }

    private void setPieSize(Pie pie, int n)
    {
        if (pie.fractions.length != n)
        {
            pie.fractions = new float[n];
            pie.colors = new int[n];
            pie.names = new String[n];
            pie.values = new String[n];
            pie.rows = new Row[n];
        }

        for (int var3 = 0; var3 < n; ++var3)
        {
            pie.rows[var3] = null;
        }
    }

    /**
     * A titled pie chart with its legend beside it, in a box width wide whose pie centre is at cy. clipTop is where the
     * visible content starts, so the mouse only lights what can be seen.
     */
    private void drawPieBlock(Pie pie, String title, boolean cycles, int x, int cy, int radius, int width, int mouseX, int mouseY, int clipTop)
    {
        FontRenderer var11 = this.mc.fontRenderer;
        int var12 = cy - radius - 16;
        boolean var13 = cycles && mouseX >= x && mouseX < x + width && mouseY >= var12 && mouseY < var12 + 12 && mouseY >= clipTop;
        String var14 = cycles ? title + "  >" : title;
        var11.drawString(var14, x, var12 + 2, var13 ? COLOR_TEXT : COLOR_ACCENT & 0xFFFFFF);

        if (var13)
        {
            this.tooltip = "Click for the next chart";
        }

        pie.x = x + radius + 2;
        pie.y = cy;
        pie.r = radius;
        boolean var15 = mouseY >= clipTop && mouseY < this.cb;
        pie.hot = var15 ? KirPieChart.sliceAt(mouseX, mouseY, pie.x, pie.y, pie.r, pie.fractions) : -1;
        int var16 = x + radius * 2 + 12;
        int var17 = x + width - var16;
        collapse(pie, Math.max(2, (radius * 2 + 8) / 11));
        int var18 = Math.min(pie.names.length, Math.max(1, (radius * 2 + 8) / 11));
        int var19 = cy - var18 * 11 / 2;

        // The legend lights the slice under the mouse, and the mouse on the legend lights its slice.
        for (int var20 = 0; var20 < var18; ++var20)
        {
            int var21 = var19 + var20 * 11;

            if (var15 && mouseX >= var16 && mouseX < var16 + var17 && mouseY >= var21 && mouseY < var21 + 11)
            {
                pie.hot = var20;
            }
        }

        if (pie.fractions.length == 0)
        {
            KirPieChart.disc(pie.x, pie.y, radius, 0x40FFFFFF);
            var11.drawString("Nothing yet", var16, cy - 4, COLOR_TEXT_DIM);
            return;
        }

        KirPieChart.draw(pie.x, pie.y, pie.r, pie.fractions, pie.colors, pie.hot);

        for (int var22 = 0; var22 < var18; ++var22)
        {
            int var23 = var19 + var22 * 11;
            boolean var24 = var22 == pie.hot;

            if (var24)
            {
                drawRect(var16 - 2, var23 - 1, var16 + var17, var23 + 10, 0x40FFFFFF);
            }

            drawRect(var16, var23 + 1, var16 + 7, var23 + 8, 0xFF000000 | pie.colors[var22]);
            String var25 = (int)(pie.fractions[var22] * 100.0F + 0.5F) + "%";
            int var26 = var11.getStringWidth("100%");
            var11.drawString(var25, var16 + 10 + var26 - var11.getStringWidth(var25), var23, var24 ? COLOR_TEXT : COLOR_TEXT_DIM);
            var11.drawString(KirCompat.trimToWidth(var11, pie.names[var22], var17 - var26 - 16), var16 + 14 + var26, var23, var24 ? COLOR_TEXT : 0xE0E0E0);
        }

        if (pie.hot >= 0 && pie.hot < pie.names.length)
        {
            this.tooltip = pie.names[pie.hot] + "\n" + pie.values[pie.hot] + "  ·  " + String.format(Locale.US, "%.1f", new Object[] {Float.valueOf(pie.fractions[pie.hot] * 100.0F)}) + "%";
        }
    }

    /* ------------------------------------------------------------------ General */

    private void drawGeneral(int y, int mouseX, int mouseY)
    {
        FontRenderer var4 = this.mc.fontRenderer;
        int var5 = this.beginContent(y);
        String[] var6 = new String[] {"Time & Sessions", "Movement", "Combat", "Other"};
        int var7 = var5 + 4;
        int var8 = 1;

        for (int var9 = 0; var9 < this.distances.size(); ++var9)
        {
            var8 = Math.max(var8, ((Integer)((Object[])this.distances.get(var9))[1]).intValue());
        }

        for (int var10 = 0; var10 < var6.length; ++var10)
        {
            boolean var11 = false;

            for (int var12 = 0; var12 < this.general.size(); ++var12)
            {
                Object[] var13 = (Object[])this.general.get(var12);
                StatBase var14 = (StatBase)var13[0];

                if (groupOf(var14) != var10)
                {
                    continue;
                }

                if (!var11)
                {
                    var11 = true;
                    drawRect(this.cx + 4, var7, this.cr - 4, var7 + 12, COLOR_HEADER);
                    var4.drawString(var6[var10], this.cx + 9, var7 + 2, COLOR_ACCENT & 0xFFFFFF);
                    var7 += 14;
                }

                int var15 = ((Integer)var13[1]).intValue();
                boolean var16 = mouseX >= this.cx && mouseX < this.cr && mouseY >= Math.max(var7, y) && mouseY < var7 + 13 && mouseY < this.cb;

                if (var16)
                {
                    drawRect(this.cx + 4, var7, this.cr - 4, var7 + 13, 0x40FFFFFF);
                }

                String var17 = KirCompat.formatStat(var14, var15);
                int var18 = var4.getStringWidth(var17);
                var4.drawString(KirCompat.trimToWidth(var4, KirCompat.statName(var14), this.cr - this.cx - var18 - 30), this.cx + 10, var7 + 3, var15 == 0 ? COLOR_TEXT_DIM : COLOR_TEXT);
                var4.drawString(var17, this.cr - 10 - var18, var7 + 3, var15 == 0 ? 0x707070 : COLOR_TEXT);

                if (var10 == 1 && var15 > 0)
                {
                    // Distances get a bar against the longest.
                    int var19 = this.cx + 10 + Math.min(150, (this.cr - this.cx) / 3);
                    int var20 = this.cr - 20 - var18 - var19 - 60;

                    if (var20 > 20)
                    {
                        var19 += 60;
                        drawRect(var19, var7 + 5, var19 + var20, var7 + 8, 0x30FFFFFF);
                        drawRect(var19, var7 + 5, var19 + Math.max(1, (int)((long)var20 * (long)var15 / (long)var8)), var7 + 8, COLOR_ACCENT);
                    }
                }

                var7 += 13;
            }

            if (var11)
            {
                var7 += 6;
            }
        }

        this.endContent(y, var7 - var5);
    }

    /** Which General group a stat goes in: 0 time and sessions, 1 movement, 2 combat, 3 other. */
    private static int groupOf(StatBase stat)
    {
        if (KirStats.isDistance(stat))
        {
            return 1;
        }

        if (stat == StatList.damageDealtStat || stat == StatList.damageTakenStat || stat == StatList.deathsStat || stat == StatList.mobKillsStat || stat == StatList.playerKillsStat)
        {
            return 2;
        }

        String var1 = KirCompat.statKey(stat);

        if (stat == StatList.minutesPlayedStat || stat == StatList.leaveGameStat || var1.equals("1000") || var1.equals("1001") || var1.equals("1002") || var1.equals("1003"))
        {
            return 0;
        }

        return 3;
    }

    /* ------------------------------------------------------------------ Blocks, Items, Mobs */

    private void drawList(int y, int mouseX, int mouseY)
    {
        FontRenderer var4 = this.mc.fontRenderer;

        // The column headers.
        String[] var8 = COLUMNS[this.tab];
        int var9 = y;
        int var10 = this.cr - 8 - var8.length * COLUMN_W;
        drawRect(this.cx, var9, this.cr, var9 + 12, COLOR_HEADER);
        this.drawHeader("Name", this.cx + 26, var9, -1, false, mouseX, mouseY);
        String var7 = "(" + this.shown.size() + ")";
        int var5 = this.cx + 26 + var4.getStringWidth("Name") + (sortColumn[this.tab] < 0 ? 12 : 4);
        var4.drawString(var7, var5, var9 + 2, 0x707070);

        for (int var11 = 0; var11 < var8.length; ++var11)
        {
            this.drawHeader(var8[var11], var10 + (var11 + 1) * COLUMN_W - 4, var9, var11, true, mouseX, mouseY);
        }

        int var12 = var9 + 14;
        int var13 = this.beginContent(var12);

        for (int var14 = 0; var14 < this.shown.size(); ++var14)
        {
            int var15 = var13 + var14 * ROW_H;

            if (var15 + ROW_H <= var12 || var15 >= this.cb)
            {
                continue;
            }

            Row var16 = (Row)this.shown.get(var14);
            boolean var17 = mouseX >= this.cx && mouseX < this.cr && mouseY >= Math.max(var15, var12) && mouseY < Math.min(var15 + ROW_H, this.cb);
            drawRect(this.cx, var15, this.cr, var15 + ROW_H, var17 ? 0x50FFFFFF : (var14 % 2 == 0 ? 0x20000000 : 0x40000000));
            KirPieChart.item(this.mc, KirCompat.stack(var16.itemId, 1, var16.damage), this.cx + 5, var15 + 1);
            var4.drawString(KirCompat.trimToWidth(var4, var16.name, var10 - this.cx - 30), this.cx + 26, var15 + 5, COLOR_TEXT);

            for (int var18 = 0; var18 < var16.values.length; ++var18)
            {
                String var19 = var16.texts[var18];
                boolean var20 = var18 == sortColumn[this.tab];
                var4.drawString(var19, var10 + (var18 + 1) * COLUMN_W - 4 - var4.getStringWidth(var19), var15 + 5, var16.values[var18] == 0 ? 0x606060 : (var20 ? COLOR_ACCENT & 0xFFFFFF : 0xE0E0E0));
            }
        }

        this.endContent(var12, this.shown.size() * ROW_H);

        if (this.shown.isEmpty())
        {
            this.drawEmpty(var12, this.searchText.length() > 0 ? "Nothing matches \"" + this.searchText + "\"" : "Nothing here yet", this.tab == TAB_MOBS ? "Mobs you kill, and that kill you, show up here" : "Play a while and it fills up");
        }
    }

    /** A column header: its name (right-aligned at x for numbers), lit when sorted by, with an arrow. */
    private void drawHeader(String name, int x, int y, int column, boolean alignRight, int mouseX, int mouseY)
    {
        FontRenderer var8 = this.mc.fontRenderer;
        boolean var9 = sortColumn[this.tab] == column;
        boolean var10 = mouseY >= y && mouseY < y + 12 && this.columnAt(mouseX) == column && mouseX >= this.cx;
        int var11 = var8.getStringWidth(name);
        int var12 = alignRight ? x - var11 : x;
        var8.drawString(name, var12, y + 2, var9 ? COLOR_ACCENT & 0xFFFFFF : (var10 ? COLOR_TEXT : COLOR_TEXT_DIM));

        if (var9)
        {
            // A small arrow left of a number column's name, right of the name column's.
            int var13 = alignRight ? var12 - 7 : var12 + var11 + 3;
            boolean var14 = sortAscending[this.tab];

            for (int var15 = 0; var15 < 3; ++var15)
            {
                int var16 = var14 ? y + 4 + var15 : y + 8 - var15;
                drawRect(var13 + 2 - var15, var16, var13 + 3 + var15, var16 + 1, COLOR_ACCENT);
            }
        }

        if (var10)
        {
            this.tooltip = "Sort by " + name.toLowerCase() + (var9 ? " (click again to flip)" : "");
        }
    }

    /** A list tab as a pie chart of the column sorted by (the first if sorted by name). */
    private void drawListChart(int y, int mouseX, int mouseY)
    {
        int var4 = Math.max(0, sortColumn[this.tab]);
        Pie var5 = this.pies[0];
        this.fillRowsPie(var5, this.rows[this.tab], var4);
        int var6 = this.beginContent(y);
        int var7 = Math.max(24, Math.min(80, Math.min((this.cb - y - 36) / 2, (this.cr - this.cx) / 4)));
        int var8 = var6 + 26 + var7;
        this.drawPieBlock(var5, TAB_NAMES[this.tab] + ": " + COLUMNS[this.tab][var4], true, this.cx + 10, var8, var7, this.cr - this.cx - 20, mouseX, mouseY, y);

        // The pie's rows with their icons, beside the legend.
        int var9 = this.cx + 10 + var7 * 2 + 12;
        int var10 = Math.min(var5.names.length, Math.max(1, (var7 * 2 + 8) / 11));
        int var11 = var8 - var10 * 11 / 2;

        for (int var12 = 0; var12 < var10; ++var12)
        {
            if (var5.rows[var12] != null && var7 >= 40)
            {
                GL11.glPushMatrix();
                GL11.glTranslatef((float)(var9 - 12), (float)(var11 + var12 * 11), 0.0F);
                GL11.glScalef(0.5F, 0.5F, 1.0F);
                KirPieChart.item(this.mc, KirCompat.stack(var5.rows[var12].itemId, 1, var5.rows[var12].damage), 0, 0);
                GL11.glPopMatrix();
            }
        }

        this.endContent(y, var8 + var7 + 8 - var6);
    }

    /* ------------------------------------------------------------------ Backups */

    private int backupListTop()
    {
        return this.ct + this.noticeHeight() + 66;
    }

    private void drawBackups(int y, int mouseX, int mouseY)
    {
        FontRenderer var4 = this.mc.fontRenderer;
        String var5 = KirStats.whyNot(this.mc);
        int var6 = this.cx + 6;
        int var7 = this.cr - this.cx - 12;

        // What Kirmod knows: the seal, the journal, the last result.
        String var8;
        int var9;

        if (this.status != null && System.currentTimeMillis() - this.statusTime < 8000L)
        {
            var8 = this.status;
            var9 = this.statusBad ? COLOR_BAD : COLOR_GOOD;
        }
        else if (var5 != null)
        {
            var8 = var5;
            var9 = COLOR_TEXT_DIM;
        }
        else
        {
            long var10 = KirStats.getLastRecorded();
            var8 = "Sealed and checked  ·  " + (var10 > 0L ? "last recorded " + KirBackups.formatAgo(var10) : "not recorded yet");
            var9 = COLOR_GOOD;
        }

        var4.drawString(KirCompat.trimToWidth(var4, var8, var7), var6, y + 6, var9);
        String var11 = KirStats.getRejected() > 0 ? KirStats.getRejected() + (KirStats.getRejected() == 1 ? " backup failed its check (edited or damaged) and was removed." : " backups failed their check (edited or damaged) and were removed.") : "Sealed: a backup that is edited fails its check and is removed.";
        var4.drawString(KirCompat.trimToWidth(var4, var11, var7), var6, y + 17, KirStats.getRejected() > 0 ? COLOR_BAD : COLOR_TEXT_DIM);

        // The settings, as buttons that cycle.
        int var12 = (var7 - 4) / 2;
        int var13 = y + 30;
        boolean var14 = mouseX >= var6 && mouseX < var6 + var12 && mouseY >= var13 && mouseY < var13 + 16;
        boolean var15 = mouseX >= this.cr - 6 - var12 && mouseX < this.cr - 6 && mouseY >= var13 && mouseY < var13 + 16;
        KirModuleBackups.drawButton(var4, var6, var13, var6 + var12, "Auto Backup: " + mod_Kirmod.STATS_BACKUP.getValueName(), mod_Kirmod.STATS_BACKUP.isEnabled(), var14);
        KirModuleBackups.drawButton(var4, this.cr - 6 - var12, var13, this.cr - 6, "Keep: " + mod_Kirmod.STATS_BACKUP_LIMIT.getValueName(), mod_Kirmod.STATS_BACKUP_LIMIT.isEnabled(), var15);

        if (var14)
        {
            this.tooltip = "How often your statistics are backed up\n(time played in a world; click to change)";
        }
        else if (var15)
        {
            this.tooltip = "How many automatic backups are kept\n(click to change)";
        }

        // The list.
        int var16 = this.backupListTop();
        drawRect(this.cx, var16 - 14, this.cr, var16 - 2, COLOR_HEADER);
        var4.drawString("Backups", this.cx + 6, var16 - 12, COLOR_ACCENT & 0xFFFFFF);
        String var17 = this.backups.size() + (this.backups.size() == 1 ? " backup" : " backups");
        var4.drawString(var17, this.cr - 6 - var4.getStringWidth(var17), var16 - 12, COLOR_TEXT_DIM);
        int var18 = this.beginContent(var16);

        for (int var20 = 0; var20 < this.backups.size(); ++var20)
        {
            int var21 = var18 + var20 * BACKUP_ROW_H;

            if (var21 + BACKUP_ROW_H <= var16 || var21 >= this.cb)
            {
                continue;
            }

            KirStats.Record var22 = (KirStats.Record)this.backups.get(var20);
            boolean var23 = var22 == this.selectedBackup;
            boolean var24 = mouseX >= this.cx && mouseX < this.cr && mouseY >= Math.max(var21, var16) && mouseY < Math.min(var21 + BACKUP_ROW_H, this.cb);
            drawRect(this.cx, var21, this.cr, var21 + BACKUP_ROW_H - 1, var23 ? COLOR_SELECTED : (var24 ? COLOR_PANEL_HOVER : 0x30000000));

            if (var23)
            {
                drawRect(this.cx, var21, this.cx + 2, var21 + BACKUP_ROW_H - 1, COLOR_ACCENT);
            }

            String var25 = KirStats.kindLabel(var22.kind).toUpperCase();
            int var26 = var4.getStringWidth(var25) + 8;
            int var27 = this.cr - 8 - var26;
            int var28 = var21 + (BACKUP_ROW_H - 12) / 2;
            drawRect(var27, var28, var27 + var26, var28 + 11, KirStats.KIND_AUTO.equals(var22.kind) ? COLOR_AUTO : (KirStats.KIND_SAFETY.equals(var22.kind) ? COLOR_SAFETY : COLOR_MANUAL));
            drawRect(var27, var28, var27 + var26, var28 + 1, 0x40FFFFFF);
            var4.drawString(var25, var27 + 4, var28 + 2, COLOR_TEXT);
            int var29 = var27 - 6 - var6;
            var4.drawString(KirCompat.trimToWidth(var4, KirStats.formatDate(var22.created) + "  ·  " + KirBackups.formatAgo(var22.created), var29), var6 + 2, var21 + 4, var23 || var24 ? COLOR_TEXT : 0xE0E0E0);
            var4.drawString(KirCompat.trimToWidth(var4, this.describe(var22), var29), var6 + 2, var21 + 14, COLOR_TEXT_DIM);
        }

        this.endContent(var16, this.backups.size() * BACKUP_ROW_H);

        if (this.backups.isEmpty())
        {
            this.drawEmpty(var16, var5 != null ? "No statistics to back up here" : "No backups yet", var5 != null ? var5 : "Use Backup Now, or turn on Auto Backup");
        }
    }

    /** A backup's summary: time played, achievements, and the Minecraft it came from if not this one. */
    private String describe(KirStats.Record record)
    {
        int var2 = record.get(KirCompat.statKey(StatList.minutesPlayedStat));
        int var3 = 0;
        List var4 = KirCompat.allStats();

        for (int var5 = 0; var5 < var4.size(); ++var5)
        {
            StatBase var6 = (StatBase)var4.get(var5);

            if (var6 instanceof Achievement && record.get(KirCompat.statKey(var6)) > 0)
            {
                ++var3;
            }
        }

        String var7 = "Played " + KirCompat.formatStat(StatList.minutesPlayedStat, var2) + "  ·  " + var3 + (var3 == 1 ? " achievement" : " achievements");
        return record.minecraft.length() > 0 && !record.minecraft.equals(KirEdition.MC_ID) ? var7 + "  ·  from " + record.minecraft : var7;
    }

    /* ------------------------------------------------------------------ Helpers */

    private void drawTooltip(String text, int x, int y)
    {
        FontRenderer var4 = this.mc.fontRenderer;
        String[] var5 = text.split("\n");
        int var6 = 0;

        for (int var7 = 0; var7 < var5.length; ++var7)
        {
            var6 = Math.max(var6, var4.getStringWidth(var5[var7]));
        }

        int var8 = Math.min(x + 10, this.width - var6 - 8);
        int var9 = Math.max(4, Math.min(y - 12, this.height - var5.length * 10 - 8));
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        drawRect(var8 - 4, var9 - 4, var8 + var6 + 4, var9 + var5.length * 10 + 2, 0xF0101010);
        drawRect(var8 - 4, var9 - 4, var8 + var6 + 4, var9 - 3, COLOR_ACCENT);

        for (int var10 = 0; var10 < var5.length; ++var10)
        {
            var4.drawString(var5[var10], var8, var9 + var10 * 10, var10 == 0 ? COLOR_TEXT : COLOR_TEXT_DIM);
        }

        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    /** Clips drawing to a rectangle in GUI coordinates. */
    private void beginScissor(int x, int y, int width, int height)
    {
        ScaledResolution var5 = KirCompat.scaledResolution(this.mc);
        int var6 = KirCompat.scaleFactor(var5);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * var6, this.mc.displayHeight - (y + height) * var6, Math.max(0, width) * var6, Math.max(0, height) * var6);
    }
}
//#endif
