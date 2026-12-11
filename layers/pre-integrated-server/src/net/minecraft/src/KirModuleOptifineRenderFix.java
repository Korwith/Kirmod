package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * OptiFine Render Fix (copy for the versions before 1.3): unavailable. From 1.3 it makes the integrated server send
 * chunks out to OptiFine's render distance. Before 1.3 there is no integrated server: the singleplayer chunk provider
 * loads whatever chunks the renderers ask for, and OptiFine's own Load Far and Preloaded Chunks cover the rest. In
 * multiplayer the server's view distance applies, as from 1.3. Kept so its key stays in Kirmod.cfg.
 */
public class KirModuleOptifineRenderFix extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleOptifineRenderFix()
    {
        super("optifineRenderFix", "OptiFine Render Fix", "OptiFine Fix", 0, "optifinerenderfix", "renderfix");
    }

    public String getCategory()
    {
        return CATEGORY_OPTIFINE;
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return false;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "From Minecraft 1.3, makes the integrated server send chunks out to your render distance.",
            "§eMinecraft " + KirEdition.MC_VERSION + " has no integrated server: singleplayer loads every chunk the renderers ask for, so this is off."
        };
    }

    /** Never called: there is no server world to tick. */
    void tickServerWorld(World world)
    {
    }
}
