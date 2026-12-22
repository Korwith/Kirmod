package net.minecraft.src;

/**
 * A Kirmod plugin: a group of modules shipped by another mod, with its own section in the sidebar of
 * the settings screen (like Sodium Extra under Sodium). Kirmod's own modules belong to KIRMOD.
 *
 * A plugin mod (Kirmod Extras, say) makes one KirPlugin, then from its load():
 *
 *   mod_Kirmod.registerPlugin(PLUGIN);
 *   mod_Kirmod.registerModule(PLUGIN, new MyModule());
 *   mod_Kirmod.registerModuleKey(new KeyBinding("My Key", Keyboard.KEY_J), myModule);
 *   mod_Kirmod.registerPluginKey(PLUGIN, null, MY_OWN_KEY, "What it does."); // a key the mod handles itself
 *
 * Both kinds of keys are listed in the settings screen's Hotkeys panel (Kirmod 1.28), where they can be
 * rebound. Module keys are watched by Kirmod itself, so they work under Forge as well as ModLoader.
 *
 * Its modules' getCategory() names the plugin's own tabs: two plugins can both have a "Gameplay" tab.
 * Values still live in config/Kirmod.cfg under each module's key, so a module can move between Kirmod
 * and a plugin without losing its setting. The plugin mod's getPriorities() should say
 * "after:mod_Kirmod".
 *
 * Since 1.41 the player can switch a plugin off (and on again) while the game runs, in Kirmod's Plugins tab, which
 * the settings screen shows once any plugin is registered. While a plugin is off its section leaves the sidebar, its
 * modules' hooks stop (KirModule.isEnabled() is false for them), and every key it registered with Kirmod (module
 * keys and registerPluginKey keys alike) is unbound, so neither Kirmod, ModLoader, Forge nor the plugin's own code
 * sees it pressed, and a key of another plugin on the same key is the only one that answers (KirHotkey). What a module already put into the game in install() (blocks, items) stays until a restart. Work a
 * plugin mod does in its own hooks it should skip while isActive() is false; onActiveChanged says when that changes.
 * The choice is kept in Kirmod.cfg as plugin.NAME.enabled.
 */
public class KirPlugin
{
    /** Kirmod itself; the first section of the sidebar. */
    public static final KirPlugin KIRMOD = new KirPlugin("Kirmod", "1.39", "Kirmod's own settings.", 331);

    private final String name;
    private final String version;
    private final String description;
    private final int iconItemId;
    private ItemStack icon;

    /** False while the player has switched the plugin off (Kirmod's Plugins tab); see mod_Kirmod.setPluginActive. */
    boolean active = true;

    /** Its row in the Plugins tab, made when first needed. */
    private KirPluginToggle toggle;

    /**
     * @param name        shown as the sidebar section's heading
     * @param version     shown in its tooltip
     * @param description the heading's tooltip
     * @param iconItemId  item (or block) id drawn left of the heading, or -1 for none
     */
    public KirPlugin(String name, String version, String description, int iconItemId)
    {
        this.name = name;
        this.version = version;
        this.description = description;
        this.iconItemId = iconItemId;
    }

    public String getName()
    {
        return this.name;
    }

    public String getVersion()
    {
        return this.version;
    }

    public String getDescription()
    {
        return this.description;
    }

    /** The heading's icon, or null. */
    public ItemStack getIcon()
    {
        if (this.icon == null && this.iconItemId >= 0 && this.iconItemId < KirCompat.ITEM_IDS && KirCompat.item(this.iconItemId) != null)
        {
            this.icon = KirCompat.stack(this.iconItemId, 1, 0);
        }

        return this.icon;
    }

    /**
     * The category whose tab holds category as a labelled group, or null if category is a tab of its
     * own. Plugins override this for subcategories of their own tabs (new in Kirmod 1.27); by default
     * it is Kirmod's (KirModule.getParentCategory), so a plugin's "World" group sits under "Gameplay".
     */
    public String getParentCategory(String category)
    {
        return KirModule.getParentCategory(category);
    }

    /** What one of this plugin's tabs is for (its tooltip), or null. */
    public String getCategoryDescription(String category)
    {
        return null;
    }

    /** Whether the plugin is switched on (the default). Kirmod itself always is. New in Kirmod 1.41. */
    public boolean isActive()
    {
        return this.active;
    }

    /** Whether the player can switch the plugin off: every plugin but Kirmod itself. */
    public boolean canBeDisabled()
    {
        return this != KIRMOD;
    }

    /**
     * Called when the player switches the plugin off or on, on the game's thread. Override it to stop or restart
     * what the plugin mod does outside its modules (tick handlers, say). New in Kirmod 1.41.
     *
     * When switched off this runs before Kirmod unbinds the plugin's keys, and when switched on after it binds them
     * again: a plugin that saves its keys itself (combo keys) should save them here, and not while it is off, when
     * they read as unbound.
     */
    protected void onActiveChanged(boolean active) {}

    /** The Kirmod.cfg key of whether the plugin is on: plugin.NAME.enabled, spaces as underscores. */
    String getConfigKey()
    {
        return "plugin." + this.getConfigId() + ".enabled";
    }

    /** The name as it goes in Kirmod.cfg keys: spaces and the characters Properties treats specially as underscores. */
    String getConfigId()
    {
        return this.name.replace(' ', '_').replace('=', '_').replace(':', '_');
    }

    /** Its checkbox row in the Plugins tab. */
    KirPluginToggle getToggle()
    {
        if (this.toggle == null)
        {
            this.toggle = new KirPluginToggle(this);
        }

        return this.toggle;
    }

    public String toString()
    {
        return this.name;
    }
}
