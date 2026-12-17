//#if MC >= b1.0
package net.minecraft.src;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import net.minecraft.client.Minecraft;

/**
 * Statistics backups and the edit check (1.40), behind the modern stats screen (GuiKirmodStats) and the Backups tab's
 * Stats Backup settings.
 *
 * Whose stats: before 1.7 the game keeps one set of stats per launcher user, in .minecraft/stats; from 1.7 the
 * integrated server keeps the player's stats in each singleplayer world (in multiplayer the server has them, and
 * Kirmod leaves them alone). That set is the "profile", and its files are in .minecraft/kirmod/stats/PROFILE/.
 *
 * Every file Kirmod writes there is sealed: an HMAC over its contents, checked when it is read. A file that fails
 * the check (edited, or damaged) is never used: a backup that fails is deleted. Besides the backups (automatic,
 * "Backup Now", and the one made before each restore), Kirmod keeps the journal: the stats as it last saw them in
 * game, written every couple of seconds while they change and when the game or the world closes.
 *
 * When the stats are first read (at startup before 1.7, when a world opens from 1.7), they are checked against the
 * journal (or the newest backup if the journal is missing or fails its seal). Higher than the journal by more than a
 * few seconds of play could add means the stats were changed outside the game: they are reset to the journal. Lower
 * means they were lost (Minecraft is known to lose them in a crash): they are restored. Either way the stats screen
 * says what happened. This keeps honest players' stats; it can't stop someone who reads Kirmod's source and seals a
 * file themselves, and stats earned while playing without Kirmod count as changed outside the game.
 */
public class KirStats
{
    public static final int GENERAL = 0;
    public static final int MINE = 1;
    public static final int CRAFT = 2;
    public static final int USE = 3;
    public static final int BREAK = 4;
    public static final int KILL = 5;
    public static final int KILLED_BY = 6;
    public static final int ACHIEVEMENT = 7;

    /** Before 1.7 a block or item stat's id is one of these plus the item id. */
    public static final int MINE_BASE = 0x1000000;
    public static final int CRAFT_BASE = 0x1010000;
    public static final int USE_BASE = 0x1020000;
    public static final int BREAK_BASE = 0x1030000;

    public static final String KIND_AUTO = "auto";
    public static final String KIND_MANUAL = "manual";
    public static final String KIND_SAFETY = "safety";
    private static final String KIND_JOURNAL = "journal";

    private static final String HEADER = "KirmodStats 1";
    private static final String SECRET = "Kirmod statistics seal 1 :: keep your stats safe :: ";
    private static final String JOURNAL_NAME = "journal.kst";
    private static final String DIR_NAME = "kirmod/stats";

    /** How long after the stats can be read the check waits (before 1.7 the game reads a second stats file on a thread). */
    private static final long CHECK_DELAY_MS = 3000L;
    private static final long JOURNAL_EVERY_MS = 2000L;
    /** How long a notice of a reset or restore is shown in the Backups tab. The stats screen shows it until dismissed. */
    private static final long NOTICE_MS = 600000L;

    private static final SimpleDateFormat FILE_DATE = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ENGLISH);
    private static final SimpleDateFormat SHOWN_DATE = new SimpleDateFormat("EEE d MMM yyyy, HH:mm", Locale.ENGLISH);

    /** A sealed stats file that passed its check. */
    public static class Record
    {
        public final File file;
        public final String kind;
        public final long created;
        public final String minecraft;
        /** Stat key (KirCompat.statKey) to value, without zeros. */
        public final Map values;

        Record(File file, String kind, long created, String minecraft, Map values)
        {
            this.file = file;
            this.kind = kind;
            this.created = created;
            this.minecraft = minecraft;
            this.values = values;
        }

        public int get(String key)
        {
            Integer var2 = (Integer)this.values.get(key);
            return var2 == null ? 0 : var2.intValue();
        }
    }

    private static String profile;
    private static String profileTitle;
    private static long availableSince;
    private static boolean checked;
    private static Map lastSnapshot;
    private static long lastJournal;
    private static long playedSinceBackup;
    private static long lastFrame;
    private static boolean shutdownHookAdded;

    /** Stats waiting for the server thread (from 1.7 they are set there), and when they were queued. */
    private static Map pendingServer;
    private static long pendingSince;

    private static String notice;
    private static boolean noticeBad;
    private static long noticeTime;
    private static int rejected;

    /** Stat key to StatBase, made once. */
    private static Map byKey;

    /* ------------------------------------------------------------------ Stats of this version */

    /** Every stat and achievement this version has, by key. */
    public static Map statsByKey()
    {
        if (byKey == null || byKey.size() < KirCompat.allStats().size())
        {
            Map var0 = new HashMap();
            List var1 = KirCompat.allStats();

            for (int var2 = 0; var2 < var1.size(); ++var2)
            {
                StatBase var3 = (StatBase)var1.get(var2);
                var0.put(KirCompat.statKey(var3), var3);
            }

            byKey = var0;
        }

        return byKey;
    }

    public static StatBase stat(String key)
    {
        return (StatBase)statsByKey().get(key);
    }

    /** What a stat counts: GENERAL, MINE, CRAFT, USE, BREAK, KILL, KILLED_BY or ACHIEVEMENT. */
    public static int kindOf(StatBase stat)
    {
        if (stat instanceof Achievement)
        {
            return ACHIEVEMENT;
        }

//#if MC < 1.7
        int var1 = stat.statId;

        if (var1 >= MINE_BASE && var1 < BREAK_BASE + 0x10000)
        {
            return var1 >= BREAK_BASE ? BREAK : (var1 >= USE_BASE ? USE : (var1 >= CRAFT_BASE ? CRAFT : MINE));
        }

        return GENERAL;
//#else
        String var1 = stat.statId;
        return var1.startsWith("stat.mineBlock.") ? MINE : (var1.startsWith("stat.craftItem.") ? CRAFT : (var1.startsWith("stat.useItem.") ? USE : (var1.startsWith("stat.breakItem.") ? BREAK : (var1.startsWith("stat.killEntity.") ? KILL : (var1.startsWith("stat.entityKilledBy.") ? KILLED_BY : GENERAL)))));
//#endif
    }

    /** Whether a stat is one of the distances (in centimetres). */
    public static boolean isDistance(StatBase stat)
    {
        return stat == StatList.distanceWalkedStat || stat == StatList.distanceSwumStat || stat == StatList.distanceFallenStat || stat == StatList.distanceClimbedStat || stat == StatList.distanceFlownStat || stat == StatList.distanceDoveStat || stat == StatList.distanceByMinecartStat || stat == StatList.distanceByBoatStat || stat == StatList.distanceByPigStat
//#if MC >= 1.7 && MC < 1.8
            || stat == StatList.field_151185_q
//#elif MC >= 1.8
            || stat == StatList.distanceByHorseStat
//#endif
            ;
    }

    /**
     * How much a stat can have grown in the few seconds between the journal's last write and a crash: anything within it
     * is taken as play, not an edit. Achievements get none.
     */
    private static int slack(StatBase stat)
    {
        int var1 = kindOf(stat);

        if (var1 == ACHIEVEMENT)
        {
            return 0;
        }

        if (stat == StatList.minutesPlayedStat)
        {
            return 400;
        }

        if (isDistance(stat))
        {
            return 40000;
        }

        if (stat == StatList.damageDealtStat || stat == StatList.damageTakenStat)
        {
            return 400;
        }

        return var1 == KILL || var1 == KILLED_BY ? 3 : 20;
    }

    /* ------------------------------------------------------------------ Whose stats */

    /** Why stats can't be backed up right now, or null if they can. */
    public static String whyNot(Minecraft mc)
    {
//#if MC < 1.7
        return KirCompat.clientStats(mc) == null ? "Statistics are not loaded yet." : null;
//#else
        if (KirCompat.serverStats(mc) != null)
        {
            return null;
        }

        return mc.theWorld != null ? "In multiplayer the server keeps your statistics." : "Open a singleplayer world: from 1.7 each world keeps its own statistics.";
//#endif
    }

    /** The profile the game's stats belong to right now, or null if there are none Kirmod can read. */
    private static String currentProfile(Minecraft mc)
    {
        if (whyNot(mc) != null)
        {
            return null;
        }

//#if MC < 1.7
        String var1 = KirCompat.sessionUsername(mc);
        return "user-" + safeName(var1 == null ? "player" : var1.toLowerCase());
//#else
        String var1 = KirBackups.getPlayedFolder(mc);
        return var1 == null ? null : "world-" + safeName(var1) + "-" + Long.toHexString(KirCompat.serverSeed(mc));
//#endif
    }

    /** What the profile is, for people: the user name, or the world. */
    private static String currentTitle(Minecraft mc)
    {
//#if MC < 1.7
        String var1 = KirCompat.sessionUsername(mc);
        return var1 == null ? "Player" : var1;
//#else
        String var1 = KirBackups.getPlayedWorldName(mc);
        return var1 == null ? "This world" : var1;
//#endif
    }

    private static String safeName(String s)
    {
        StringBuilder var1 = new StringBuilder();

        for (int var2 = 0; var2 < s.length() && var2 < 64; ++var2)
        {
            char var3 = s.charAt(var2);
            var1.append(var3 >= 'a' && var3 <= 'z' || var3 >= 'A' && var3 <= 'Z' || var3 >= '0' && var3 <= '9' || var3 == '-' || var3 == '.' ? var3 : '_');
        }

        return var1.length() == 0 ? "_" : var1.toString();
    }

    public static String getProfileTitle()
    {
        return profileTitle;
    }

    public static boolean hasProfile()
    {
        return profile != null;
    }

    public static File getStatsDir()
    {
        return new File(KirCompat.gameDir(), DIR_NAME);
    }

    public static File getProfileDir()
    {
        return profile == null ? getStatsDir() : new File(getStatsDir(), profile);
    }

    /* ------------------------------------------------------------------ Reading and setting the stats */

    /** The game's stats right now: key to value, without zeros. Empty if there are none. */
    public static Map snapshot(Minecraft mc)
    {
        Map var1 = new HashMap();
//#if MC < 1.7
        StatFileWriter var2 = KirCompat.clientStats(mc);
//#else
        StatFileWriter var2 = KirCompat.serverStats(mc);
//#endif

        if (var2 == null)
        {
            return var1;
        }

        List var3 = KirCompat.allStats();

        for (int var4 = 0; var4 < var3.size(); ++var4)
        {
            StatBase var5 = (StatBase)var3.get(var4);
            int var6 = KirCompat.statValue(var2, var5);

            if (var6 != 0)
            {
                var1.put(KirCompat.statKey(var5), Integer.valueOf(var6));
            }
        }

        return var1;
    }

    /**
     * Sets the game's stats to values (key to value; a stat of this version left out becomes 0). Before 1.7 on the
     * client at once; from 1.7 on the server thread (see serverTick), or from the client while the game is paused or if that doesn't come.
     */
    private static boolean apply(Minecraft mc, Map values)
    {
        Map var2 = new HashMap();
        Iterator var3 = values.keySet().iterator();

        while (var3.hasNext())
        {
            String var4 = (String)var3.next();
            StatBase var5 = stat(var4);

            if (var5 != null)
            {
                var2.put(var5, values.get(var4));
            }
        }

//#if MC < 1.7
        return KirCompat.setClientStats(mc, var2);
//#else
        pendingServer = var2;
        pendingSince = System.currentTimeMillis();
        return true;
//#endif
    }

    /** Whether stats are waiting for the server thread. */
    public static boolean hasPendingServerWork()
    {
        return pendingServer != null;
    }

    /** On the integrated server's thread (a world tick): sets the stats apply() queued. */
    public static void serverTick()
    {
//#if MC >= 1.7
        Map var0 = pendingServer;
        Minecraft var1 = ModLoader.getMinecraftInstance();
        EntityPlayerMP var2 = var0 == null ? null : KirCompat.hostPlayer(var1);

        if (var2 != null)
        {
            pendingServer = null;
            KirCompat.setServerStats(var1, var2, var0);
        }
//#endif
    }

    /* ------------------------------------------------------------------ Every frame */

    /** Every frame (KirModuleStatsBackups.update, and the stats screen): the check, the journal and the auto backup timer. */
    public static void tick(Minecraft mc, long autoInterval, int keep)
    {
        long var4 = System.currentTimeMillis();
        long var6 = lastFrame == 0L ? 0L : Math.min(1000L, Math.max(0L, var4 - lastFrame));
        lastFrame = var4;
        addShutdownHook();

//#if MC >= 1.7
        // The server is paused (a screen that pauses the game, like the stats screen), or its thread didn't take the
        // stats (no player tick hook): set them from here. While paused the server doesn't touch them.
        if (pendingServer != null && (KirCompat.isGamePaused(mc) || var4 - pendingSince > 2000L))
        {
            Map var8 = pendingServer;
            pendingServer = null;
            EntityPlayerMP var9 = KirCompat.hostPlayer(mc);

            if (var9 != null)
            {
                KirCompat.setServerStats(mc, var9, var8);
            }
        }
//#endif

        String var10 = currentProfile(mc);

        if (var10 == null ? profile != null : !var10.equals(profile))
        {
            // The stats closed (a world from 1.7) or changed hands: what was last seen is the journal.
            if (profile != null && checked && lastSnapshot != null)
            {
                writeJournal(lastSnapshot);
            }

            profile = var10;
            profileTitle = var10 == null ? null : currentTitle(mc);
            checked = false;
            lastSnapshot = null;
            availableSince = var4;
            playedSinceBackup = 0L;
            rejected = 0;
        }

        if (profile == null)
        {
            return;
        }

        if (!checked)
        {
            if (var4 - availableSince >= CHECK_DELAY_MS)
            {
                checked = true;
                check(mc);
                lastJournal = var4;
            }

            return;
        }

        if (var4 - lastJournal >= JOURNAL_EVERY_MS && pendingServer == null)
        {
            lastJournal = var4;
            Map var11 = snapshot(mc);

            if (!var11.equals(lastSnapshot))
            {
                lastSnapshot = var11;
                writeJournal(var11);
            }
        }

        // Automatic backups count time played in a world.
        if (autoInterval > 0L && mc.theWorld != null)
        {
            playedSinceBackup += var6;

            if (playedSinceBackup >= autoInterval)
            {
                playedSinceBackup = 0L;
                Record var12 = newestBackup();
                Map var13 = withUnknown(snapshot(mc));

                if (var12 == null || !var12.values.equals(var13))
                {
                    writeBackup(var13, KIND_AUTO);
                    prune(keep);
                }
            }
        }
    }

    /** At exit the journal gets the stats as they are (the game saves its own at exit too). */
    private static void addShutdownHook()
    {
        if (shutdownHookAdded)
        {
            return;
        }

        shutdownHookAdded = true;

        try
        {
            Runtime.getRuntime().addShutdownHook(new Thread("Kirmod stats journal")
            {
                public void run()
                {
                    try
                    {
                        if (profile != null && checked)
                        {
                            Map var1 = lastSnapshot;
//#if MC < 1.7
                            Map var2 = snapshot(ModLoader.getMinecraftInstance());
                            var1 = var2.isEmpty() ? var1 : var2;
//#endif

                            if (var1 != null)
                            {
                                writeJournal(var1);
                            }
                        }
                    }
                    catch (Throwable var3)
                    {
                        ;
                    }
                }
            });
        }
        catch (Throwable var1)
        {
            KirUtil.log("Could not add the stats journal's exit hook", var1);
        }
    }

    /* ------------------------------------------------------------------ The check */

    /** Checks the stats just read against the journal; resets or restores them if they don't match. */
    private static void check(Minecraft mc)
    {
        File var1 = new File(getProfileDir(), JOURNAL_NAME);
        Record var2 = var1.exists() ? read(var1) : null;
        boolean var3 = var1.exists() && var2 == null;
        Record var4 = var2;

        if (var3)
        {
            KirUtil.log("The stats journal " + var1 + " failed its check (edited or damaged)", (Throwable)null);
            var1.delete();
        }

        if (var4 == null)
        {
            // No journal (or a bad one): the newest backup is the last word, if there is one.
            var4 = newestBackup();

            if (var4 == null)
            {
                Map var5 = snapshot(mc);
                lastSnapshot = var5;
                writeJournal(var5);

                if (var3)
                {
                    setNotice("Kirmod's record of your statistics had been changed outside the game. With no backup to check against, your statistics were kept as they are.", true);
                }

                return;
            }
        }

        Map var6 = snapshot(mc);
        Map var7 = new HashMap(var4.values);
        Set var8 = new HashSet(var6.keySet());
        var8.addAll(var4.values.keySet());
        boolean var9 = false;
        boolean var10 = false;
        boolean var11 = false;
        Iterator var12 = var8.iterator();

        while (var12.hasNext())
        {
            String var13 = (String)var12.next();
            StatBase var14 = stat(var13);

            if (var14 == null)
            {
                // Another version's stat: kept in the journal as it was.
                continue;
            }

            int var15 = var4.get(var13);
            Integer var16 = (Integer)var6.get(var13);
            int var17 = var16 == null ? 0 : var16.intValue();

            if (var17 == var15)
            {
                continue;
            }

            if (var17 < var15)
            {
                var10 = true;
            }
            else if (var2 != null && var17 - var15 <= slack(var14))
            {
                // A few seconds' play after the journal's last write (a crash): kept.
                var7.put(var13, Integer.valueOf(var17));
                var11 = true;
                continue;
            }
            else
            {
                var9 = true;
            }

            if (var15 == 0)
            {
                var7.remove(var13);
            }
        }

        if (!var9 && !var10)
        {
            lastSnapshot = var11 ? var6 : null;
            writeJournal(var11 ? var6 : var7);
            return;
        }

        String var18 = var2 != null ? "the last values Kirmod recorded (" + formatDate(var2.created) + ")" : "your newest stats backup (" + formatDate(var4.created) + ")";

        if (!apply(mc, var7))
        {
            setNotice("Your statistics don't match " + var18 + ", but Kirmod could not set them.", true);
            return;
        }

        writeJournal(var7);
        lastSnapshot = null;

        if (var9 || var3)
        {
            setNotice("Your statistics were changed outside the game, so they were reset to " + var18 + ".", true);
            KirUtil.log("Statistics were changed outside the game; reset to " + var18, (Throwable)null);
        }
        else
        {
            setNotice("Your statistics had been lost (Minecraft can lose them in a crash). Kirmod restored them from " + var18 + ".", false);
            KirUtil.log("Statistics had been lost; restored from " + var18, (Throwable)null);
        }
    }

    /* ------------------------------------------------------------------ Backups */

    /** Backs up the stats now; returns what happened, for the screen. */
    public static String backupNow(Minecraft mc)
    {
        String var1 = whyNot(mc);

        if (var1 != null || profile == null)
        {
            return var1 != null ? var1 : "Statistics are not loaded yet.";
        }

        if (!checked)
        {
            return "Kirmod is still checking your statistics.";
        }

        Map var2 = withUnknown(snapshot(mc));
        return writeBackup(var2, KIND_MANUAL) != null ? "Statistics backed up" : "Could not write the backup";
    }

    /** Puts a backup's stats in place of the game's, after backing up the current ones (kind "safety"). */
    public static String restore(Minecraft mc, Record backup)
    {
        String var2 = whyNot(mc);

        if (var2 != null || profile == null)
        {
            return var2 != null ? var2 : "Statistics are not loaded yet.";
        }

        // The file may have been changed since the list was read.
        Record var3 = read(backup.file);

        if (var3 == null)
        {
            backup.file.delete();
            ++rejected;
            return "That backup failed its check (edited or damaged) and was removed.";
        }

        Map var4 = withUnknown(snapshot(mc));

        if (!var4.equals(var3.values))
        {
            writeBackup(var4, KIND_SAFETY);
        }

        if (!apply(mc, var3.values))
        {
            return "Could not set the statistics.";
        }

        writeJournal(var3.values);
        lastSnapshot = null;
        setNotice("Restored the statistics backup from " + formatDate(var3.created) + ". The ones you had are in a \"Pre-restore\" backup.", false);
        return "Restored the backup from " + formatDate(var3.created);
    }

    public static boolean delete(Record backup)
    {
        return backup.file.delete();
    }

    /** The profile's backups that pass their check, newest first. Ones that fail are deleted (see getRejected). */
    public static List getBackups()
    {
        List var0 = new ArrayList();
        File[] var1 = getProfileDir().listFiles();

        if (profile == null || var1 == null)
        {
            return var0;
        }

        for (int var2 = 0; var2 < var1.length; ++var2)
        {
            File var3 = var1[var2];

            if (!var3.getName().startsWith("backup-") || !var3.getName().endsWith(".kst"))
            {
                continue;
            }

            Record var4 = read(var3);

            if (var4 == null)
            {
                KirUtil.log("The stats backup " + var3 + " failed its check (edited or damaged) and was removed", (Throwable)null);
                var3.delete();
                ++rejected;
            }
            else
            {
                var0.add(var4);
            }
        }

        Collections.sort(var0, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                long var3 = ((Record)b).created - ((Record)a).created;
                return var3 < 0L ? -1 : (var3 > 0L ? 1 : 0);
            }
        });
        return var0;
    }

    /** How many backups failed their check and were removed since the stats were read. */
    public static int getRejected()
    {
        return rejected;
    }

    private static Record newestBackup()
    {
        List var0 = getBackups();
        return var0.isEmpty() ? null : (Record)var0.get(0);
    }

    /** Deletes the oldest automatic backups past keep (0 keeps all), and "Pre-restore" ones past 5. */
    private static void prune(int keep)
    {
        List var1 = getBackups();
        int var2 = 0;
        int var3 = 0;

        for (int var4 = 0; var4 < var1.size(); ++var4)
        {
            Record var5 = (Record)var1.get(var4);

            if (KIND_AUTO.equals(var5.kind) && keep > 0 && ++var2 > keep || KIND_SAFETY.equals(var5.kind) && ++var3 > 5)
            {
                var5.file.delete();
            }
        }
    }

    /** The journal's stats of other versions (another Minecraft sharing .minecraft), added to a snapshot so they aren't lost. */
    private static Map withUnknown(Map snapshot)
    {
        Record var1 = read(new File(getProfileDir(), JOURNAL_NAME));

        if (var1 == null)
        {
            return snapshot;
        }

        Map var2 = new HashMap(snapshot);
        Iterator var3 = var1.values.keySet().iterator();

        while (var3.hasNext())
        {
            String var4 = (String)var3.next();

            if (stat(var4) == null)
            {
                var2.put(var4, var1.values.get(var4));
            }
        }

        return var2;
    }

    private static void writeJournal(Map values)
    {
        if (profile != null)
        {
            write(new File(getProfileDir(), JOURNAL_NAME), KIND_JOURNAL, System.currentTimeMillis(), withUnknown(values));
        }
    }

    private static File writeBackup(Map values, String kind)
    {
        long var2 = System.currentTimeMillis();
        File var4;

        synchronized (FILE_DATE)
        {
            var4 = new File(getProfileDir(), "backup-" + FILE_DATE.format(new Date(var2)) + "-" + kind + ".kst");
        }

        for (int var5 = 2; var4.exists(); ++var5)
        {
            var4 = new File(var4.getParentFile(), var4.getName().replace(".kst", "") + "_" + var5 + ".kst");
        }

        return write(var4, kind, var2, values) ? var4 : null;
    }

    /* ------------------------------------------------------------------ Sealed files */

    /** Writes a sealed stats file (through a temporary file, so a crash never leaves half of one). */
    private static synchronized boolean write(File file, String kind, long created, Map values)
    {
        StringBuilder var5 = new StringBuilder();
        var5.append(HEADER).append('\n');
        var5.append("profile=").append(file.getParentFile().getName()).append('\n');
        var5.append("kind=").append(kind).append('\n');
        var5.append("created=").append(created).append('\n');
        var5.append("minecraft=").append(KirEdition.MC_ID).append('\n');
        Iterator var6 = new TreeMap(values).entrySet().iterator();

        while (var6.hasNext())
        {
            Map.Entry var7 = (Map.Entry)var6.next();
            var5.append("s:").append(var7.getKey()).append('=').append(var7.getValue()).append('\n');
        }

        String var8 = var5.toString();
        String var9 = var8 + "seal=" + seal(file.getParentFile().getName(), var8) + "\n";
        File var10 = new File(file.getParentFile(), file.getName() + ".tmp");
        Writer var11 = null;

        try
        {
            file.getParentFile().mkdirs();
            var11 = new OutputStreamWriter(new FileOutputStream(var10), "UTF-8");
            var11.write(var9);
            var11.close();
            var11 = null;

            if (file.exists() && !file.delete())
            {
                return false;
            }

            return var10.renameTo(file);
        }
        catch (Exception var20)
        {
            KirUtil.log("Could not write " + file, var20);
            return false;
        }
        finally
        {
            if (var11 != null)
            {
                try
                {
                    var11.close();
                }
                catch (Exception var19)
                {
                    ;
                }
            }
        }
    }

    /** Reads a sealed stats file, or null if it can't be read or fails its check. */
    public static Record read(File file)
    {
        BufferedReader var1 = null;

        try
        {
            var1 = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            StringBuilder var2 = new StringBuilder();
            String var3 = null;
            String var4;

            while ((var4 = var1.readLine()) != null)
            {
                if (var4.startsWith("seal="))
                {
                    var3 = var4.substring(5).trim();
                    break;
                }

                var2.append(var4).append('\n');
            }

            String var5 = var2.toString();

            // Sealed with the folder's name: a file moved to another profile fails too.
            if (var3 == null || !var5.startsWith(HEADER + "\n") || !constantEquals(var3, seal(file.getParentFile().getName(), var5)))
            {
                return null;
            }

            String var6 = "";
            long var7 = 0L;
            String var9 = "";
            Map var10 = new HashMap();
            String[] var11 = var5.split("\n");

            for (int var12 = 1; var12 < var11.length; ++var12)
            {
                String var13 = var11[var12];
                int var14 = var13.lastIndexOf('=');

                if (var14 < 0)
                {
                    continue;
                }

                String var15 = var13.substring(0, var14);
                String var16 = var13.substring(var14 + 1);

                if (var15.startsWith("s:"))
                {
                    int var17 = Integer.parseInt(var16);

                    if (var17 != 0)
                    {
                        var10.put(var15.substring(2), Integer.valueOf(var17));
                    }
                }
                else if (var15.equals("kind"))
                {
                    var6 = var16;
                }
                else if (var15.equals("created"))
                {
                    var7 = Long.parseLong(var16);
                }
                else if (var15.equals("minecraft"))
                {
                    var9 = var16;
                }
            }

            return new Record(file, var6, var7, var9, var10);
        }
        catch (Exception var26)
        {
            return null;
        }
        finally
        {
            if (var1 != null)
            {
                try
                {
                    var1.close();
                }
                catch (Exception var25)
                {
                    ;
                }
            }
        }
    }

    private static String seal(String profileName, String body)
    {
        try
        {
            Mac var2 = Mac.getInstance("HmacSHA256");
            var2.init(new SecretKeySpec((SECRET + profileName).getBytes("UTF-8"), "HmacSHA256"));
            byte[] var3 = var2.doFinal(body.getBytes("UTF-8"));
            StringBuilder var4 = new StringBuilder();

            for (int var5 = 0; var5 < var3.length; ++var5)
            {
                var4.append(Character.forDigit(var3[var5] >> 4 & 15, 16)).append(Character.forDigit(var3[var5] & 15, 16));
            }

            return var4.toString();
        }
        catch (Exception var6)
        {
            throw new RuntimeException(var6);
        }
    }

    private static boolean constantEquals(String a, String b)
    {
        if (a.length() != b.length())
        {
            return false;
        }

        int var2 = 0;

        for (int var3 = 0; var3 < a.length(); ++var3)
        {
            var2 |= a.charAt(var3) ^ b.charAt(var3);
        }

        return var2 == 0;
    }

    /* ------------------------------------------------------------------ Notices and text */

    private static void setNotice(String text, boolean bad)
    {
        notice = text;
        noticeBad = bad;
        noticeTime = System.currentTimeMillis();
    }

    /** What the last check or restore did, or null. */
    public static String getNotice()
    {
        return notice;
    }

    public static boolean isNoticeBad()
    {
        return noticeBad;
    }

    public static long getNoticeTime()
    {
        return noticeTime;
    }

    /** Whether the notice is recent enough for the Backups tab. */
    public static boolean isNoticeRecent()
    {
        return notice != null && System.currentTimeMillis() - noticeTime < NOTICE_MS;
    }

    public static void dismissNotice()
    {
        notice = null;
    }

    /** When the journal was last written, or 0. */
    public static long getLastRecorded()
    {
        File var0 = new File(getProfileDir(), JOURNAL_NAME);
        return profile != null && var0.exists() ? var0.lastModified() : 0L;
    }

    public static String formatDate(long time)
    {
        synchronized (SHOWN_DATE)
        {
            return SHOWN_DATE.format(new Date(time));
        }
    }

    /** A backup kind's badge: Auto, Manual (Backup Now) or Pre-restore (made before a restore). */
    public static String kindLabel(String kind)
    {
        return KIND_AUTO.equals(kind) ? "Auto" : (KIND_SAFETY.equals(kind) ? "Pre-restore" : "Manual");
    }
}
//#endif
