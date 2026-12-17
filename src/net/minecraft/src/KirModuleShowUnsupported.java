package net.minecraft.src;

/**
 * Show Unsupported Features (Interface): whether the settings screen lists the modules that can't work in this game,
 * grayed out. Off (the default) hides them, and a tab or group with nothing else in it goes with them
 * (mod_Kirmod.isShown, getEnabledModules, getCategories). A module is unsupported when the Minecraft version lacks what it
 * changes (KirModule.unavailableBecause: the End before 1.0, textures a version already has...) or it couldn't hook into
 * the game (isAvailable); see KirModule.isSupported.
 *
 * Only the settings and Music screens heed it: the modules keep their values in Kirmod.cfg and their chat commands
 * either way. GuiKirmod lays itself out again when the value changes (updateScreen).
 */
public class KirModuleShowUnsupported extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleShowUnsupported()
    {
        super("showUnsupported", "Show Unsupported Features", "Show Unsupported", 0, "showunsupported");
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
            "Lists every Kirmod feature, including those that can't work in Minecraft " + KirEdition.MC_VERSION + ".",
            describeValue("Off", "features this version doesn't support are hidden, and so are tabs and groups left empty."),
            describeValue("On", "they are listed, grayed out; each one's tooltip says why it can't be used.")
        };
    }

    /** True while unsupported modules are listed. */
    public boolean showsUnsupported()
    {
        return this.enabled && this.getValue() == 1;
    }
}
