package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Bed Respawn Point Display: shows where the player's spawn point is set on the HUD, since old versions
 * give no visual feedback for this. Draws the coordinates when the player has a bed spawn set.
 *
 * Not available on Alpha (no beds).
 */
public class KirModuleSpawnDisplay extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    private int[] spawnPos;

    public KirModuleSpawnDisplay()
    {
        super("spawnDisplay", "Spawn Display", "Respawn Point", 0, "spawndisplay");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows your bed respawn point on the HUD, since old versions give no visual feedback for it.",
            describeValue("Off", "no respawn point display."),
            describeValue("On", "shows the coordinates of your bed spawn point on the HUD.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == 0 || mc.thePlayer == null)
        {
            this.spawnPos = null;
            return;
        }

//#if MC >= 1.0
        this.spawnPos = KirCompat.bedSpawnLocation(mc.thePlayer);
//#endif
    }

    /** The bed spawn position, or null. */
    public int[] getSpawnPos()
    {
        return this.spawnPos;
    }
}
