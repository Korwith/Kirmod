package net.minecraft.src;

/**
 * Show Name Tags Above Mobs: displays name tags above all mobs in the world, like later Minecraft
 * versions do with name tags applied to mobs. Shows the mob's type name (e.g. "Pig", "Zombie")
 * above each mob within a configurable range.
 *
 * Rendered during the HUD overlay pass by KirHud, projecting each mob's world position to
 * screen coordinates.
 */
public class KirModuleMobNametags extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleMobNametags()
    {
        super("mobNametags", "Mob Nametags", "Mob Nametags", 0, "mobnametags");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows name tags above all mobs, displaying their type name.",
            describeValue("Off", "no mob name tags (vanilla)."),
            describeValue("On", "shows a name tag above every mob within view.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }
}
