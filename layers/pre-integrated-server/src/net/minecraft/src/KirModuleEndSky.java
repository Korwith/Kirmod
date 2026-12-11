package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * End Overworld Sky (copy for the versions before 1.3): unavailable. From 1.3 it changes the client's copy of the End
 * (its provider and chunks), which nothing saves. Before 1.3 a singleplayer world has no such copy: the client's End
 * is the saved world itself, so the same swap would change its saved sky light, mob spawning and weather. Until it is
 * reworked to draw only the sky, it is off (b1.7.3 has no End at all). Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleEndSky extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleEndSky()
    {
        super("endSky", "End Overworld Sky", "Overworld Sky", 0, "endsky");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_END;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Lights the End like the overworld.",
            "§eFrom 1.3 this changes only the client's copy of the End. In Minecraft " + KirEdition.MC_VERSION + " singleplayer's End is the saved world itself, so this is off."
        };
    }

    public boolean isAvailable()
    {
        return false;
    }

    public void update(Minecraft mc)
    {
    }
}
