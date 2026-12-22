package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Mob Nametags: the game's own name tag, the one over other players, above every mob, with the mob's name ("Pig",
 * "Zombie", or the one it was given with a name tag). KirMobNametagRenderer draws them, called from KirRenderGlobal.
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
            "Shows the game's own name tag above every mob, with the mob's name.",
            describeValue("Off", "no mob name tags (vanilla)."),
            describeValue("On", "a name tag above every mob within 64 blocks. F1 hides them.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirRenderGlobal.isAvailable();
    }

    public boolean isActive()
    {
        return this.isEnabled() && this.isAvailable() && this.getValue() != 0;
    }

    public void update(Minecraft mc)
    {
        if (this.isActive())
        {
            KirRenderGlobal.install(mc);
        }
    }
}
