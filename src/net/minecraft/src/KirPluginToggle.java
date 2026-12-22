package net.minecraft.src;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A plugin's checkbox row in Kirmod's Plugins tab (1.41): On while the plugin runs, Off while the player has
 * switched it off (mod_Kirmod.setPluginActive). Like KirOptifine's options it only looks like a module to the
 * settings screen: it is never registered, has no command and keeps its state in plugin.NAME.enabled, not under a
 * module key. Reset to Defaults leaves it alone.
 */
final class KirPluginToggle extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    private final KirPlugin plugin;

    KirPluginToggle(KirPlugin plugin)
    {
        super(plugin.getConfigKey(), plugin.getName(), plugin.getName(), 1, (String)null);
        this.plugin = plugin;
    }

    KirPlugin getTogglePlugin()
    {
        return this.plugin;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_PLUGINS;
    }

    public int getValue()
    {
        return this.plugin.isActive() ? 1 : 0;
    }

    public String getValueName()
    {
        return VALUES[this.getValue()];
    }

    /** Switches the plugin, which saves the choice itself. */
    boolean applyValue(int value)
    {
        if (value < 0 || value > 1 || value == this.getValue())
        {
            return false;
        }

        mod_Kirmod.setPluginActive(this.plugin, value == 1);
        return true;
    }

    public void setValue(int value)
    {
        this.applyValue(value);
    }

    void setValue(int value, boolean warn)
    {
        this.applyValue(value);
    }

    public void cycleValue(int direction)
    {
        this.applyValue(1 - this.getValue());
    }

    public void resetValue()
    {
        this.applyValue(1);
    }

    public String getDisplayString()
    {
        return this.plugin.getName() + ": " + (this.plugin.isActive() ? "On" : "Off");
    }

    public String[] getTooltip()
    {
        List var1 = new ArrayList();
        var1.add("\u00a77Version " + this.plugin.getVersion());

        if (this.plugin.getDescription() != null)
        {
            var1.add(this.plugin.getDescription());
        }

        int var2 = 0;
        Iterator var3 = mod_Kirmod.getModules().iterator();

        while (var3.hasNext())
        {
            if (((KirModule)var3.next()).plugin == this.plugin)
            {
                ++var2;
            }
        }

        var1.add(describeValue("On", "the plugin runs: its " + (var2 == 1 ? "setting is" : var2 + " settings are") + " in its own section of the sidebar."));
        var1.add(describeValue("Off", "its settings stop working and its section, commands and keys go away, until you switch it back on. Kept across restarts."));
        var1.add(note("Blocks or items it added stay until the game restarts. Your settings for it are kept."));
        return (String[])var1.toArray(new String[var1.size()]);
    }
}
