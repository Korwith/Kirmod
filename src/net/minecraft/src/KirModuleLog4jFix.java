//#if MC >= 1.7
package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Log4j Exploit Fix (Security Fixes): closes Log4Shell (CVE-2021-44228) in the Minecraft versions that log through
 * Log4j 2, 1.7 and later. Their Log4j (2.0-beta9) looks up every "${...}" in a logged message, chat lines included, and
 * its "jndi" lookup loads and runs code from any server named in it: one chat message, sign or item name could take
 * over the computer of everyone whose game logged it.
 *
 * The fix takes the "jndi" lookup out of the lookup table (Interpolator.lookups) of every Log4j context, at startup
 * (before any server is joined) and again every few seconds, in case Log4j is configured again. Everything goes through
 * reflection, so a launcher's own patched Log4j (MultiMC, Prism...) is fine too: there the lookup is already gone or
 * harmless, and nothing changes. Turning it off puts the lookups back; the settings screen asks first
 * (getChangeWarning).
 */
public class KirModuleLog4jFix extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    /** The lookup name Log4Shell goes through. */
    private static final String JNDI = "jndi";

    /** Frames between checks for a Log4j context configured again (Minecraft never does; another mod might). */
    private static final int CHECK_FRAMES = 200;

    /** Each lookup table patched (by identity) and the lookup taken out of it, to put back when the fix is turned off. */
    private final Map removed = new IdentityHashMap();

    private int frames;

    /** What the last check found, for the tooltip. */
    private String status = "not checked yet";

    /** Whether a failure was logged already (the check repeats). */
    private boolean failureLogged;

    public KirModuleLog4jFix()
    {
        super("log4jFix", "Log4j Exploit Fix", "Log4j Exploit Fix", 1, "log4jfix", "log4shell");
    }

    public String getCategory()
    {
        return CATEGORY_SECURITY;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Closes Log4Shell (CVE-2021-44228) in Minecraft " + KirEdition.MC_VERSION + ": its logger runs \"${jndi:...}\" in chat messages, signs and item names, which lets anyone on a server run code on your computer.",
            describeValue("On", "the logger's JNDI lookup is removed, so such text is logged as it is. Recommended."),
            describeValue("Off", "the game is left as Mojang shipped it, open to the exploit."),
            note("Status: " + this.status + ".")
        };
    }

    public String[] getChangeWarning(int value)
    {
        return value == 0 ? new String[] {"Turn off the Log4j Exploit Fix?", "Anyone on a server could then run code on your computer (Log4Shell)."} : null;
    }

    public void install()
    {
        this.apply();
    }

    public void update(Minecraft mc)
    {
        if (++this.frames >= CHECK_FRAMES)
        {
            this.frames = 0;
            this.apply();
        }
    }

    protected void onValueChanged()
    {
        this.apply();
    }

    /** Takes the JNDI lookup out of every Log4j context while the fix is on; puts back what it took while it's off. */
    private synchronized void apply()
    {
        if (this.getValue() == 0)
        {
            Iterator var1 = this.removed.entrySet().iterator();

            while (var1.hasNext())
            {
                Map.Entry var2 = (Map.Entry)var1.next();
                Map var3 = (Map)var2.getKey();

                try
                {
                    if (!var3.containsKey(JNDI))
                    {
                        var3.put(JNDI, var2.getValue());
                    }
                }
                catch (RuntimeException var5)
                {
                    // An unmodifiable table: the lookup stays out.
                }
            }

            this.removed.clear();
            this.status = "off, the game is open to Log4Shell";
            return;
        }

        try
        {
            int var6 = 0;
            Iterator var7 = findLookupTables().iterator();

            while (var7.hasNext())
            {
                Map var8 = (Map)var7.next();

                if (var8.containsKey(JNDI))
                {
                    Object var9 = var8.remove(JNDI);

                    if (!this.removed.containsKey(var8))
                    {
                        this.removed.put(var8, var9);
                    }
                }

                if (var8.containsKey(JNDI))
                {
                    throw new IllegalStateException("the JNDI lookup could not be removed");
                }

                ++var6;
            }

            this.status = var6 > 0 ? "protected (" + var6 + (var6 == 1 ? " lookup table" : " lookup tables") + " checked)" : "protected (no JNDI lookups found)";
        }
        catch (Throwable var10)
        {
            this.status = "could not be applied: " + var10;

            if (!this.failureLogged)
            {
                this.failureLogged = true;
                KirUtil.log("Log4j Exploit Fix could not be applied", var10);
            }
        }
    }

    /** The lookup table (Interpolator.lookups) of every Log4j context, without duplicates. */
    private static List findLookupTables() throws Exception
    {
        Class var0 = Class.forName("org.apache.logging.log4j.LogManager");
        ClassLoader var1 = var0.getClassLoader();
        List var2 = new ArrayList();

        try
        {
            Object var3 = var0.getMethod("getFactory").invoke((Object)null);
            Class var4 = Class.forName("org.apache.logging.log4j.core.impl.Log4jContextFactory", false, var1);

            if (var4.isInstance(var3))
            {
                Object var5 = var4.getMethod("getSelector").invoke(var3);
                Class var6 = Class.forName("org.apache.logging.log4j.core.selector.ContextSelector", false, var1);
                var2.addAll((List)var6.getMethod("getLoggerContexts").invoke(var5));
            }
        }
        catch (Exception var14)
        {
            // Only the caller's context below.
        }

        var2.add(var0.getMethod("getContext", new Class[] {Boolean.TYPE}).invoke((Object)null, new Object[] {Boolean.FALSE}));
        Class var7 = Class.forName("org.apache.logging.log4j.core.LoggerContext", false, var1);
        Class var8 = Class.forName("org.apache.logging.log4j.core.config.Configuration", false, var1);
        Class var9 = Class.forName("org.apache.logging.log4j.core.lookup.StrSubstitutor", false, var1);
        List var10 = new ArrayList();

        for (int var11 = 0; var11 < var2.size(); ++var11)
        {
            Object var12 = var2.get(var11);

            if (!var7.isInstance(var12))
            {
                continue;
            }

            Object var13 = var7.getMethod("getConfiguration").invoke(var12);
            Object var15 = var13 != null ? var8.getMethod("getStrSubstitutor").invoke(var13) : null;
            Object var16 = var15 != null ? var9.getMethod("getVariableResolver").invoke(var15) : null;
            Map var17 = var16 != null ? lookupTable(var16) : null;

            if (var17 != null && !containsSame(var10, var17))
            {
                var10.add(var17);
            }
        }

        return var10;
    }

    /** The names of Interpolator's lookup table across Log4j versions. */
    private static final String[] LOOKUP_FIELDS = new String[] {"lookups", "strLookupMap"};

    /** The resolver's lookup table (Log4j's Interpolator), or null if it has none. */
    private static Map lookupTable(Object resolver) throws Exception
    {
        for (Class var1 = resolver.getClass(); var1 != null && var1 != Object.class; var1 = var1.getSuperclass())
        {
            // "lookups" in 2.0-beta9 (vanilla 1.7.10 to 1.11.2), "strLookupMap" in later Log4j (2.4 on).
            for (int var5 = 0; var5 < LOOKUP_FIELDS.length; ++var5)
            {
                try
                {
                    Field var2 = var1.getDeclaredField(LOOKUP_FIELDS[var5]);
                    var2.setAccessible(true);
                    Object var3 = var2.get(resolver);
                    return var3 instanceof Map ? (Map)var3 : null;
                }
                catch (NoSuchFieldException var4)
                {
                    // Try the other name, then the superclass.
                }
            }
        }

        return null;
    }

    private static boolean containsSame(List list, Object object)
    {
        for (int var2 = 0; var2 < list.size(); ++var2)
        {
            if (list.get(var2) == object)
            {
                return true;
            }
        }

        return false;
    }
}
//#endif
