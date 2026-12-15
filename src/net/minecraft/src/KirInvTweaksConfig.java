//#if MC >= b1.0
package net.minecraft.src;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;

/**
 * Inventory Tweaks' files in .minecraft/config, the same ones the original mod uses, so an existing setup
 * carries over:
 *
 * - InvTweaksRules.txt: the sorting rules, in rulesets ("Name:" lines start a new one);
 * - InvTweaksTree.txt: the item tree (KirInvTweaksTree);
 * - InvTweaks.cfg: the shortcut keys (shortcutKey...). Its on/off options and sort key are read once, the
 *   first time Kirmod 1.39 starts, as the starting values of Kirmod's own settings (KirModuleInvTweaks).
 *
 * Missing rules and tree files are written from Kirmod's copies of the defaults. The files are read again
 * whenever they change on disk, so edits made while the game runs apply at the next sort.
 */
public class KirInvTweaksConfig
{
    public static final String RULES_FILE = "InvTweaksRules.txt";
    public static final String TREE_FILE = "InvTweaksTree.txt";
    public static final String PROPS_FILE = "InvTweaks.cfg";

    private static final String DEFAULT_RULES = "/kirmod/invtweaks/DefaultConfig.dat";
    private static final String DEFAULT_TREE = "/kirmod/invtweaks/DefaultTree.dat";

    /** The shortcut keys and their defaults, as Inventory Tweaks 1.43b has them. */
    static final String[][] SHORTCUT_DEFAULTS = new String[][] {
        {"shortcutKeyAllItems", "LCONTROL+LSHIFT, RCONTROL+RSHIFT"},
        {"shortcutKeyEverything", "SPACE"},
        {"shortcutKeyOneItem", "LCONTROL, RCONTROL"},
        {"shortcutKeyToUpperSection", "UP"},
        {"shortcutKeyToLowerSection", "DOWN"},
        {"shortcutKeyDrop", "LALT, RALT"}
    };

    private KirInvTweaksTree tree;
    private final List rulesets = new ArrayList();
    private int current;

    /** Keywords in the rules file that are neither an item nor a category of the tree. */
    private final List invalidKeywords = new ArrayList();

    /** Why the files couldn't be read, or null. */
    private String error;

    private final Properties props = new Properties();
    private long loadedFilesStamp = -1L;
    private long loadedPropsStamp = -1L;

    public static File getConfigDir()
    {
        return new File(KirCompat.gameDir(), "config");
    }

    public static File getRulesFile()
    {
        return new File(getConfigDir(), RULES_FILE);
    }

    public static File getTreeFile()
    {
        return new File(getConfigDir(), TREE_FILE);
    }

    public static File getPropsFile()
    {
        return new File(getConfigDir(), PROPS_FILE);
    }

    /**
     * Makes sure the files are read and up to date: writes missing ones, reads changed ones. Returns whether
     * rules are loaded (they may be old ones if the new file has an error).
     */
    public boolean refresh()
    {
        File rules = getRulesFile();
        File tree = getTreeFile();
        long stamp = rules.lastModified() + tree.lastModified() * 31L;

        if (stamp != this.loadedFilesStamp || this.tree == null && this.error == null)
        {
            this.load();
        }

        File props = getPropsFile();

        if (props.lastModified() != this.loadedPropsStamp)
        {
            this.loadProps();
        }

        return this.tree != null && !this.rulesets.isEmpty();
    }

    /** Reads the rules and tree files again (the panel's Reload). */
    public void reload()
    {
        this.loadedFilesStamp = -1L;
        this.loadedPropsStamp = -1L;
        this.tree = null;
        this.error = null;
        this.refresh();
    }

    private void load()
    {
        File dir = getConfigDir();
        dir.mkdirs();
        File rulesFile = getRulesFile();
        File treeFile = getTreeFile();

        try
        {
            if (treeFile.exists() && !KirInvTweaksTree.TREE_VERSION.equals(KirInvTweaksTree.readVersion(treeFile)))
            {
                // Like Inventory Tweaks: an outdated tree is kept as .bak and replaced by the default.
                File backup = new File(dir, TREE_FILE + ".bak");
                backup.delete();
                treeFile.renameTo(backup);
            }
        }
        catch (Exception e)
        {
            KirUtil.log("Inventory Tweaks: could not check the item tree's version", e);
        }

        if (!rulesFile.exists())
        {
            extract(DEFAULT_RULES, rulesFile);
        }

        if (!treeFile.exists())
        {
            extract(DEFAULT_TREE, treeFile);
        }

        this.loadedFilesStamp = rulesFile.lastModified() + treeFile.lastModified() * 31L;

        try
        {
            KirInvTweaksTree newTree = KirInvTweaksTree.load(treeFile);
            List newRulesets = new ArrayList();
            List newInvalid = new ArrayList();
            String text = readText(rulesFile);
            String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n");
            Ruleset ruleset = new Ruleset(newTree, "Default");
            boolean implicitDefault = true;
            boolean hasLines = false;

            for (int i = 0; i < lines.length; ++i)
            {
                String line = lines[i].trim();

                if (line.length() == 0)
                {
                    continue;
                }

                if (line.matches("^[\\w]*[\\s]*\\:$"))
                {
                    // A rules file that starts with a named ruleset has no "Default" one.
                    if (!implicitDefault || hasLines)
                    {
                        ruleset.finish();
                        newRulesets.add(ruleset);
                    }

                    ruleset = new Ruleset(newTree, line.substring(0, line.length() - 1));
                    implicitDefault = false;
                    hasLines = false;
                    continue;
                }

                String invalid = ruleset.addLine(line);
                hasLines = true;

                if (invalid != null && !newInvalid.contains(invalid))
                {
                    newInvalid.add(invalid);
                }
            }

            ruleset.finish();
            newRulesets.add(ruleset);

            String currentName = this.getRulesetName();
            this.tree = newTree;
            this.rulesets.clear();
            this.rulesets.addAll(newRulesets);
            this.invalidKeywords.clear();
            this.invalidKeywords.addAll(newInvalid);
            this.current = 0;
            this.error = null;

            for (int i = 0; currentName != null && i < this.rulesets.size(); ++i)
            {
                if (((Ruleset)this.rulesets.get(i)).name.equals(currentName))
                {
                    this.current = i;
                }
            }

            KirInvTweaks.message("Configuration loaded." + (this.invalidKeywords.isEmpty() ? "" : " \u00a7eUnknown keywords: " + join(this.invalidKeywords)));
        }
        catch (Exception e)
        {
            this.error = e.getMessage() != null ? e.getMessage() : e.toString();
            KirUtil.log("Inventory Tweaks: could not read " + rulesFile + " or " + treeFile, e);
            KirInvTweaks.message("\u00a7cCould not read the rules or tree file: " + this.error);
        }
    }

    private void loadProps()
    {
        File file = getPropsFile();
        this.loadedPropsStamp = file.lastModified();
        this.props.clear();

        if (!file.exists())
        {
            return;
        }

        try
        {
            FileInputStream in = new FileInputStream(file);

            try
            {
                this.props.load(in);
            }
            finally
            {
                in.close();
            }
        }
        catch (IOException e)
        {
            KirUtil.log("Inventory Tweaks: could not read " + file, e);
        }
    }

    /** A property of InvTweaks.cfg, or null. */
    public String getProperty(String key)
    {
        this.refreshProps();
        String value = this.props.getProperty(key);
        return value != null ? value.trim() : null;
    }

    /** A shortcut key setting: InvTweaks.cfg's, or the default. */
    public String getShortcut(String key)
    {
        String value = this.getProperty(key);

        for (int i = 0; value == null && i < SHORTCUT_DEFAULTS.length; ++i)
        {
            if (SHORTCUT_DEFAULTS[i][0].equals(key))
            {
                value = SHORTCUT_DEFAULTS[i][1];
            }
        }

        return value;
    }

    private void refreshProps()
    {
        if (getPropsFile().lastModified() != this.loadedPropsStamp)
        {
            this.loadProps();
        }
    }

    /** Writes InvTweaks.cfg with the default shortcut keys if there is none, so it can be edited. */
    public static void writeDefaultProps()
    {
        File file = getPropsFile();

        if (file.exists())
        {
            return;
        }

        getConfigDir().mkdirs();
        Properties defaults = new Properties();

        for (int i = 0; i < SHORTCUT_DEFAULTS.length; ++i)
        {
            defaults.setProperty(SHORTCUT_DEFAULTS[i][0], SHORTCUT_DEFAULTS[i][1]);
        }

        try
        {
            FileOutputStream out = new FileOutputStream(file);

            try
            {
                defaults.store(out, "Inventory Tweaks shortcut keys (Kirmod). Key names: LWJGL's, such as LCONTROL, LSHIFT, LMENU (Alt), SPACE, UP.\nSeveral keys for one shortcut: separated by commas; keys held together: joined with +.\nKirmod keeps its other Inventory Tweaks settings in Kirmod.cfg.");
            }
            finally
            {
                out.close();
            }
        }
        catch (IOException e)
        {
            KirUtil.log("Inventory Tweaks: could not write " + file, e);
        }
    }

    private static boolean extract(String resource, File target)
    {
        InputStream in = KirInvTweaksConfig.class.getResourceAsStream(resource);

        if (in == null)
        {
            KirUtil.log("Inventory Tweaks: " + resource + " is missing from Kirmod's zip", (Throwable)null);
            return false;
        }

        try
        {
            OutputStream out = new FileOutputStream(target);

            try
            {
                byte[] buffer = new byte[8192];
                int n;

                while ((n = in.read(buffer)) > 0)
                {
                    out.write(buffer, 0, n);
                }
            }
            finally
            {
                out.close();
            }

            KirInvTweaks.message(target.getName() + " was missing; the default one was created.");
            return true;
        }
        catch (IOException e)
        {
            KirUtil.log("Inventory Tweaks: could not write " + target, e);
            return false;
        }
        finally
        {
            try
            {
                in.close();
            }
            catch (IOException e)
            {
                ;
            }
        }
    }

    private static String readText(File file) throws IOException
    {
        FileInputStream in = new FileInputStream(file);

        try
        {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;

            while ((n = in.read(buffer)) > 0)
            {
                bytes.write(buffer, 0, n);
            }

            return new String(bytes.toByteArray(), "UTF-8");
        }
        finally
        {
            in.close();
        }
    }

    private static String join(List list)
    {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < list.size(); ++i)
        {
            result.append(i > 0 ? ", " : "").append(list.get(i));
        }

        return result.toString();
    }

    /* ------------------------------------------------------------------ The loaded rules */

    public KirInvTweaksTree getTree()
    {
        return this.tree;
    }

    public String getError()
    {
        return this.error;
    }

    public List getInvalidKeywords()
    {
        return this.invalidKeywords;
    }

    public int getRulesetCount()
    {
        return this.rulesets.size();
    }

    public int getRulesetIndex()
    {
        return this.current;
    }

    public String getRulesetName()
    {
        return this.rulesets.isEmpty() ? null : ((Ruleset)this.rulesets.get(this.current)).name;
    }

    private Ruleset ruleset()
    {
        return (Ruleset)this.rulesets.get(this.current);
    }

    /** Selects ruleset i; returns its name, or null if there is no such ruleset or it already is the one. */
    public String switchRuleset(int i)
    {
        if (i < 0 || i >= this.rulesets.size() || i == this.current)
        {
            return null;
        }

        this.current = i;
        return this.getRulesetName();
    }

    /** Selects the next ruleset (round); returns its name, or null if there is only one. */
    public String nextRuleset()
    {
        return this.rulesets.isEmpty() ? null : this.switchRuleset((this.current + 1) % this.rulesets.size());
    }

    public List getRules()
    {
        return this.ruleset().rules;
    }

    public int[] getLockPriorities()
    {
        return this.ruleset().lockPriorities;
    }

    public boolean[] getFrozenSlots()
    {
        return this.ruleset().frozenSlots;
    }

    public int getLockedCount()
    {
        int count = 0;
        int[] locks = this.getLockPriorities();
        boolean[] frozen = this.getFrozenSlots();

        for (int i = 0; i < locks.length; ++i)
        {
            if (locks[i] > 0 || frozen[i])
            {
                ++count;
            }
        }

        return count;
    }

    /** Whether auto-refill may replace an item (the ruleset's "autorefill" lines; all items if it has none). */
    public boolean isAutoRefillAllowed(int id, int damage)
    {
        List items = this.tree.getItems(id, damage);
        List keywords = this.ruleset().autoRefill;
        boolean found = false;

        for (int i = 0; i < keywords.size(); ++i)
        {
            String keyword = (String)keywords.get(i);

            if (keyword.equals("nothing"))
            {
                return false;
            }

            if (this.tree.matches(items, keyword))
            {
                found = true;
            }
        }

        return found || keywords.isEmpty();
    }

    /** One ruleset of the rules file: its rules, locked and frozen slots and auto-refill keywords. */
    private static class Ruleset
    {
        final String name;
        final KirInvTweaksTree tree;
        final int[] lockPriorities = new int[36];
        final boolean[] frozenSlots = new boolean[36];
        final List rules = new ArrayList();
        final List autoRefill = new ArrayList();

        Ruleset(KirInvTweaksTree tree, String name)
        {
            this.tree = tree;
            this.name = name.trim();
        }

        /** Reads one line; returns an unknown keyword on it, or null. Lines it doesn't understand are skipped. */
        String addLine(String rawLine)
        {
            String line = rawLine.replaceAll("[\\s]+", " ").toLowerCase();
            String[] words = line.split(" ");

            if (words.length != 2)
            {
                return null;
            }

            if (line.matches("^([a-d]|[1-9]|[r]){1,2} [\\w]*$") || line.matches("^[a-d][1-9]-[a-d][1-9][rv]?[rv]? [\\w]*$"))
            {
                String constraint = words[0];
                String keyword = words[1];

                if (keyword.equals("locked"))
                {
                    int[] slots = KirInvTweaksRule.getPreferredSlots(constraint, 36, 9);
                    int priority = KirInvTweaksRule.getLowestPriority(KirInvTweaksRule.getRuleType(constraint, 9)) - 1;

                    for (int i = 0; i < slots.length; ++i)
                    {
                        this.lockPriorities[slots[i]] = priority;
                    }

                    return null;
                }

                if (keyword.equals("frozen"))
                {
                    int[] slots = KirInvTweaksRule.getPreferredSlots(constraint, 36, 9);

                    for (int i = 0; i < slots.length; ++i)
                    {
                        this.frozenSlots[slots[i]] = true;
                    }

                    return null;
                }

                boolean valid = this.tree.isKeywordValid(keyword) || keyword.matches("^[0-9-]*$");

                if (!valid)
                {
                    List variants = getKeywordVariants(keyword);

                    for (int i = 0; i < variants.size(); ++i)
                    {
                        String variant = ((String)variants.get(i)).toLowerCase();

                        if (this.tree.isKeywordValid(variant))
                        {
                            valid = true;
                            keyword = variant;
                            break;
                        }
                    }
                }

                if (!valid)
                {
                    return keyword;
                }

                this.rules.add(new KirInvTweaksRule(this.tree, constraint, keyword, 36, 9));
                return null;
            }

            if (words[0].equals("autorefill") || words[0].equals("autoreplace"))
            {
                if (this.tree.isKeywordValid(words[1]) || words[1].equals("nothing"))
                {
                    this.autoRefill.add(words[1]);
                }
            }

            return null;
        }

        void finish()
        {
            if (this.autoRefill.isEmpty() && this.tree.getRootCategory() != null)
            {
                this.autoRefill.add(this.tree.getRootCategory().name);
            }

            Collections.sort(this.rules, Collections.reverseOrder());
        }

        /** Spellings a keyword may have been meant as: plurals, "wooden"/"wood", "golden"/"gold". */
        private static List getKeywordVariants(String keyword)
        {
            List variants = new ArrayList();

            if (keyword.endsWith("es"))
            {
                variants.add(keyword.substring(0, keyword.length() - 2));
            }

            if (keyword.endsWith("s"))
            {
                variants.add(keyword.substring(0, keyword.length() - 1));
            }

            if (keyword.indexOf("en") >= 0)
            {
                variants.add(keyword.replaceAll("en", ""));
            }
            else
            {
                if (keyword.indexOf("wood") >= 0)
                {
                    variants.add(keyword.replaceAll("wood", "wooden"));
                }

                if (keyword.indexOf("gold") >= 0)
                {
                    variants.add(keyword.replaceAll("gold", "golden"));
                }
            }

            return variants;
        }
    }
}
//#endif
