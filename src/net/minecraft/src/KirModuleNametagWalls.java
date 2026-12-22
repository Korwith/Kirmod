package net.minecraft.src;

/**
 * Nametag Visibility Through Walls: draws player nametags through blocks at a configurable distance.
 * Useful in LAN games with friends on old versions where nametags disappear behind walls.
 *
 * During the HUD render pass, finds all players within range, projects their world position to screen
 * coordinates, and draws their name there, ignoring line of sight.
 */
public class KirModuleNametagWalls extends KirModule
{
    public static final int OFF = 0;
    public static final int NEAR = 1;
    public static final int MEDIUM = 2;
    public static final int FAR = 3;
    public static final int ALWAYS = 4;

    private static final String[] VALUES = new String[] {"Off", "16 Blocks", "32 Blocks", "64 Blocks", "Always"};
    private static final double[] DISTANCES = new double[] {0.0D, 16.0D, 32.0D, 64.0D, Double.MAX_VALUE};

    public KirModuleNametagWalls()
    {
        super("nametagWalls", "Nametag Walls", "Nametags Through Walls", 0, "nametagwalls", "nametag");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows player nametags through blocks, so you can find friends in LAN games.",
            describeValue("Off", "vanilla nametag visibility (hidden behind blocks)."),
            describeValue("16 Blocks", "see nametags through walls within 16 blocks."),
            describeValue("32 Blocks", "see nametags through walls within 32 blocks."),
            describeValue("64 Blocks", "see nametags through walls within 64 blocks."),
            describeValue("Always", "see nametags through walls at any distance.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    /** The maximum distance for nametag display, or 0 if off. */
    public double getMaxDistance()
    {
        int var1 = this.getValue();
        return var1 >= 0 && var1 < DISTANCES.length ? DISTANCES[var1] : 0.0D;
    }
}
