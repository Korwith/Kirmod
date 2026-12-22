package net.minecraft.src;

/**
 * Spawn Display (copy for Alpha): unavailable. Alpha has no beds and no settable respawn point.
 */
public class KirModuleSpawnDisplay extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleSpawnDisplay()
    {
        super("spawnDisplay", "Spawn Display", "Respawn Point", 0, "spawndisplay");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no beds (they came with Beta 1.3): there is no settable respawn point.");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows your bed respawn point on the HUD.",
            describeValue("Off", "no respawn point display."),
            describeValue("On", "shows the coordinates of your bed spawn point on the HUD.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public int[] getSpawnPos()
    {
        return null;
    }
}
