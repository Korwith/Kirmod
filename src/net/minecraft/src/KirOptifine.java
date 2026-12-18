package net.minecraft.src;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * OptiFine's video settings in Kirmod's OptiFine tab (Kirmod 1.40). OptiFine is an optional dependency, never in
 * Kirmod's zip (DOWNLOADS.md links the build for each version, pinned by ci/optifine.py); when the player installed it,
 * this lists what it adds to Video Settings: the options it puts on Video Settings itself, then
 * one group per page it adds there (Details, World, Quality, Animations, Performance, Other: each version has some of
 * them), each row OptiFine's own option, read and set through GameSettings as OptiFine's screens do and saved by the
 * game (to optionsof.txt from OptiFine 1.2.5; before, into options.txt with vanilla's).
 *
 * Nothing here names OptiFine's code: each page is its screen class (GuiDetailSettingsOF..., in the default package
 * like the game's), and the options on it are the static array of options it lays out (OptiFine's Video Settings
 * keeps one too). OptiFine's options are the ones after vanilla's in the options enum (EnumOptions, GameSettings.Options
 * from 1.7): it appends them, starting with FOG_FANCY in every version, so a vanilla option OptiFine moved to its
 * Video Settings (Graphics, Render Distance...) stays in vanilla's place and isn't listed twice. Its sub-pages are
 * all OptiFine's, so they are listed whole (1.7's Quality page has vanilla's Mipmap Levels, say).
 *
 * The enum is only OptiFine's when OptiFine is in the game jar: from mods/ (ModLoader versions) the game's own
 * classes win, and isInstalled() is false. Without OptiFine the tab is grayed out and can't be opened; its tooltip
 * (getMissingLines) says how to install it.
 */
public final class KirOptifine
{
    /** OptiFine's first option in every version; the ones before it are vanilla's. */
    private static final String FIRST_OPTION = "FOG_FANCY";

    /**
     * OptiFine's pages: the screen with the options (null: Video Settings itself), the group's title, and whether only
     * some versions have it (World: Beta 1.7.3 to 1.1; Quality and Performance: from 1.1), so its absence isn't logged.
     */
    private static final String[][] PAGES =
    {
        {null, "Video Settings"},
        {"GuiDetailSettingsOF", "Details"},
        {"GuiWorldSettingsOF", "World", "optional"},
        {"GuiQualitySettingsOF", "Quality", "optional"},
        {"GuiAnimationSettingsOF", "Animations"},
        {"GuiPerformanceSettingsOF", "Performance", "optional"},
        {"GuiOtherSettingsOF", "Other"}
    };

    /** The pages, once read (see getPages); null before. */
    private static List pages;
    private static Boolean installed;

    /** Whether a slider was moved since the options were last saved. */
    private static boolean dirty;

    private KirOptifine() {}

    /** One of OptiFine's pages: its title, the category its rows are in, and a row per option. */
    public static final class Page
    {
        public final String title;
        public final String category;
        public final List options = new ArrayList();

        Page(String title)
        {
            this.title = title;
            this.category = "OptiFine " + title;
        }
    }

    /**
     * Whether OptiFine was ever made for this Minecraft version (from Beta 1.7.3; versions/<minecraft>/optifine.json). Beta
     * 1.6.6 only had its forerunners, OptiFog and Optimine, whose settings aren't OptiFine's.
     */
//#if MC < b1.7
    public static final boolean EXISTS_FOR_VERSION = false;
//#else
    public static final boolean EXISTS_FOR_VERSION = true;
//#endif

    /** Whether OptiFine is running: the game's options enum has OptiFine's options. */
    public static boolean isInstalled()
    {
        if (installed == null)
        {
            installed = Boolean.valueOf(firstOptionOrdinal() >= 0);
        }

        return installed.booleanValue();
    }

    /** Whether OptiFine is running and has the option of that name (its options enum constant, DYNAMIC_LIGHTS say). */
    public static boolean hasOption(String name)
    {
        if (!isInstalled())
        {
            return false;
        }

        try
        {
            Object[] var1 = KirCompat.optionsClass().getEnumConstants();

            for (int var2 = 0; var2 < var1.length; ++var2)
            {
                if (name.equals(((Enum)var1[var2]).name()))
                {
                    return true;
                }
            }
        }
        catch (Throwable var3)
        {
            KirUtil.log("Could not read the game's options", var3);
        }

        return false;
    }

    /** The ordinal of OptiFine's first option, or -1 without OptiFine. */
    private static int firstOptionOrdinal()
    {
        try
        {
            Object[] var0 = KirCompat.optionsClass().getEnumConstants();

            for (int var1 = 0; var1 < var0.length; ++var1)
            {
                if (FIRST_OPTION.equals(((Enum)var0[var1]).name()))
                {
                    return var1;
                }
            }
        }
        catch (Throwable var2)
        {
            KirUtil.log("Could not read the game's options", var2);
        }

        return -1;
    }

    /** OptiFine's pages with at least one option, in its order; empty without OptiFine. Read once, when first asked. */
    public static List getPages()
    {
        if (pages != null)
        {
            return pages;
        }

        ArrayList var0 = new ArrayList();
        pages = Collections.unmodifiableList(var0);

        if (!isInstalled())
        {
            return pages;
        }

        int var1 = firstOptionOrdinal();
        Set var2 = new HashSet();

        for (int var3 = 0; var3 < PAGES.length; ++var3)
        {
            Class var4 = findScreen(PAGES[var3][0]);
            Object[] var5 = var4 == null ? null : readOptions(var4);

            if (var5 == null)
            {
                if (PAGES[var3].length > 2)
                {
                    continue;
                }

                KirUtil.log("OptiFine's " + PAGES[var3][1] + " page not found; its options are left out of the OptiFine tab", (Throwable)null);
                continue;
            }

            Page var6 = new Page(PAGES[var3][1]);

            for (int var7 = 0; var7 < var5.length; ++var7)
            {
                Object var8 = var5[var7];

                // Video Settings itself also lays out vanilla's options: only OptiFine's are new there.
                if (var8 != null && (PAGES[var3][0] != null || ((Enum)var8).ordinal() >= var1) && var2.add(var8))
                {
                    var6.options.add(new Option(var8, var6, var4));
                }
            }

            if (!var6.options.isEmpty())
            {
                var0.add(var6);
            }
        }

        return pages;
    }

    /** A page's screen class: OptiFine's own (default package, like the game's classes), or Video Settings. */
    private static Class findScreen(String name)
    {
        if (name == null)
        {
//#if MC < b1.0
            return null;
//#else
            return GuiVideoSettings.class;
//#endif
        }

        try
        {
            return Class.forName(name, true, GameSettings.class.getClassLoader());
        }
        catch (Throwable var2)
        {
            return null;
        }
    }

    /** The options a screen lays out: its static array of options (OptiFine's screens keep one each). */
    private static Object[] readOptions(Class screen)
    {
        Class var1 = KirCompat.optionsClass();
        Field[] var2 = screen.getDeclaredFields();

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            Field var4 = var2[var3];

            if (Modifier.isStatic(var4.getModifiers()) && var4.getType().isArray() && var4.getType().getComponentType() == var1)
            {
                try
                {
                    var4.setAccessible(true);
                    return (Object[])var4.get((Object)null);
                }
                catch (Throwable var6)
                {
                    KirUtil.log("Could not read the options of " + screen.getName(), var6);
                }
            }
        }

        return null;
    }

    /** Saves the game's options (OptiFine's go into optionsof.txt, or options.txt before 1.2.5) if a slider moved since the last save. */
    public static void saveIfChanged(Minecraft mc)
    {
        if (dirty)
        {
            save(mc);
        }
    }

    static void save(Minecraft mc)
    {
        dirty = false;

        try
        {
            mc.gameSettings.saveOptions();
        }
        catch (Throwable var2)
        {
            KirUtil.log("Could not save the options", var2);
        }
    }

    /** Every OptiFine option whose title or page matches a search (normalized, as KirUtil.normalize). */
    public static List search(Page page, String query)
    {
        ArrayList var2 = new ArrayList();
        boolean var3 = KirUtil.normalize("OptiFine " + page.title).indexOf(query) >= 0;

        for (int var4 = 0; var4 < page.options.size(); ++var4)
        {
            Option var5 = (Option)page.options.get(var4);

            if (var3 || var5.matchesSearch(query))
            {
                var2.add(var5);
            }
        }

        return var2;
    }

    /** Why the OptiFine tab is grayed out, and how to turn it on: the tab's tooltip without OptiFine. */
    public static String[] getMissingLines()
    {
        return new String[] {"\u00a7cOptiFine isn't installed.", "OptiFine isn't part of Kirmod: it's an optional extra. Install OptiFine " + KirEdition.MC_VERSION + " (the standard HD build, not Ultra; Kirmod's download page links the one for this version) into the game jar to list its video settings here.", KirModule.note("Kirmod's OptiFine Patches are under General until then; most help without OptiFine.")};
    }

    /**
     * Shown in the OptiFine tab if OptiFine runs but none of its pages could be read (an OptiFine build unlike the
     * ones Kirmod knows). Its one value can't change.
     */
    public static final KirModule NOT_INSTALLED = new KirModule("optifine.notInstalled", "OptiFine", "OptiFine", 0, (String)null)
    {
        public String[] getValueNames()
        {
            return new String[] {"Not found"};
        }

        public String getCategory()
        {
            return "OptiFine Video Settings";
        }

        public boolean isAvailable()
        {
            return false;
        }

        public String[] getTooltip()
        {
            return new String[] {"OptiFine is running, but Kirmod couldn't find its video settings pages: use Options > Video Settings instead.", note("For this version, Kirmod is made for the standard HD build its download page links.")};
        }
    };

    /** One of OptiFine's options as a row of the settings screen: OptiFine's text, value and tooltip, set as OptiFine does. */
    static final class Option extends KirModule
    {
        /** A slider's 101 steps (0 to 100%); the value shown is OptiFine's. */
        private static final String[] SLIDER_STEPS = new String[101];

        static
        {
            for (int var0 = 0; var0 < SLIDER_STEPS.length; ++var0)
            {
                SLIDER_STEPS[var0] = "";
            }
        }

        final Object option;
        private final Page page;
        private final Class screen;
        private final boolean slider;
        private String[] tooltip;
        private boolean tooltipRead;

        Option(Object option, Page page, Class screen)
        {
            super("optifine." + ((Enum)option).name(), titleOf(option), titleOf(option), 0, (String)null);
            this.option = option;
            this.page = page;
            this.screen = screen;
            this.slider = KirCompat.isFloatOption(option);
        }

        private static Minecraft mc()
        {
            return ModLoader.getMinecraftInstance();
        }

        /** OptiFine's text for an option, "Fog: Fancy" (translated where the game translates it). */
        private static String textOf(Object option)
        {
            try
            {
                String var1 = KirCompat.optionText(mc().gameSettings, option);
                return var1 != null ? var1 : ((Enum)option).name();
            }
            catch (Throwable var2)
            {
                return ((Enum)option).name();
            }
        }

        private static String titleOf(Object option)
        {
            String var1 = textOf(option);
            int var2 = var1.indexOf(": ");
            return var2 > 0 ? var1.substring(0, var2) : var1;
        }

        boolean matchesSearch(String query)
        {
            return KirUtil.normalize(this.getTitle()).indexOf(query) >= 0 || KirUtil.normalize(((Enum)this.option).name()).indexOf(query) >= 0;
        }

        public String getCategory()
        {
            return this.page.category;
        }

        public String[] getValueNames()
        {
            return this.slider ? SLIDER_STEPS : new String[] {this.getValueName()};
        }

        public boolean isSlider()
        {
            return this.slider;
        }

        public int getValue()
        {
            if (!this.slider)
            {
                return 0;
            }

            float var1 = KirCompat.optionFloat(mc().gameSettings, this.option);
            return Math.max(0, Math.min(100, Math.round(var1 * 100.0F)));
        }

        public int getDefaultValue()
        {
            return this.getValue();
        }

        public String getValueName()
        {
            String var1 = textOf(this.option);
            int var2 = var1.indexOf(": ");
            return var2 >= 0 ? var1.substring(var2 + 2) : "";
        }

        public String getDisplayString()
        {
            return "OptiFine " + textOf(this.option);
        }

        public String getButtonString()
        {
            return textOf(this.option);
        }

        /** A slider step, applied without saving (the screen saves when the slider is let go); a cycling option can't be set to a value. */
        boolean applyValue(int value)
        {
            if (!this.slider || value < 0 || value > 100 || value == this.getValue())
            {
                return false;
            }

            KirCompat.setOptionFloat(mc().gameSettings, this.option, (float)value / 100.0F);
            dirty = true;
            return true;
        }

        public void setValue(int value)
        {
            if (this.applyValue(value))
            {
                save(mc());
            }
        }

        /**
         * A click: the next value, as OptiFine's own button does (OptiFine only goes forwards, so a right-click does too).
         * Off a slider's track, 10% up or down.
         */
        public void cycleValue(int direction)
        {
            if (this.slider)
            {
                this.setValue(Math.max(0, Math.min(100, this.getValue() + direction * 10)));
                return;
            }

            KirCompat.cycleOption(mc().gameSettings, this.option);
            save(mc());
        }

        /** OptiFine's options have no default of their own to go back to: Reset to Defaults leaves them. */
        public void resetValue() {}

        public String[] getTooltip()
        {
            if (!this.tooltipRead)
            {
                this.tooltipRead = true;
                this.tooltip = this.readTooltip();
            }

            return this.tooltip;
        }

        /** OptiFine's own tooltip for the option (its screens have getTooltipLines(button name)), then where it is. */
        private String[] readTooltip()
        {
            ArrayList var1 = new ArrayList();

            try
            {
                Method var2 = this.screen.getDeclaredMethod("getTooltipLines", new Class[] {String.class});
                var2.setAccessible(true);
                Constructor var3 = this.screen.getDeclaredConstructor(new Class[] {GuiScreen.class, GameSettings.class});
                var3.setAccessible(true);
                String[] var4 = (String[])var2.invoke(var3.newInstance(new Object[] {null, mc().gameSettings}), new Object[] {this.getTitle()});

                if (var4 != null)
                {
                    // OptiFine's lines: the option's name (the screen shows the title already), then its text cut to
                    // OptiFine's tooltip width, and its values as "Fast - what it does". The text is joined again so
                    // the screen can wrap it to its own width; values get Kirmod's look.
                    boolean var7 = false;

                    for (int var5 = 0; var5 < var4.length; ++var5)
                    {
                        String var8 = var4[var5] == null ? "" : var4[var5].trim();

                        if (var8.length() == 0 || var5 == 0 && var8.equalsIgnoreCase(this.getTitle()))
                        {
                            var7 = false;
                            continue;
                        }

                        int var9 = var8.indexOf(" - ");

                        if (var9 > 0 && var9 <= 24)
                        {
                            var1.add(describeValue(var8.substring(0, var9), var8.substring(var9 + 3)));
                            var7 = false;
                        }
                        else if (var7 && !var1.isEmpty())
                        {
                            var1.set(var1.size() - 1, (String)var1.get(var1.size() - 1) + " " + var8);
                        }
                        else
                        {
                            var1.add(var8);
                            var7 = true;
                        }

                        if (var8.endsWith(".") || var8.endsWith(":") || var8.endsWith("!"))
                        {
                            var7 = false;
                        }
                    }
                }
            }
            catch (Throwable var6)
            {
                // Animations has no tooltips, and other versions may name it otherwise: the location line is enough.
            }

            var1.add(note("Also in Options > Video Settings" + ("Video Settings".equals(this.page.title) ? "" : " > " + this.page.title + "...") + " (OptiFine's own screen); a change in either shows in both."));
            return (String[])var1.toArray(new String[var1.size()]);
        }
    }
}
