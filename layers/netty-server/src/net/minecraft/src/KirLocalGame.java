package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Integrated Server Off (1.7.10 and 1.8): not available from 1.7 yet. Running a singleplayer world without the
 * integrated server swaps the server's start, its worlds, the client's world and player and their connection, which
 * from 1.7 are Netty channels and log4j loggers; until that is ported, worlds always run on the integrated server and
 * Kirmod's Integrated Server setting shows as unavailable. The rest of Kirmod asks only these.
 */
public class KirLocalGame
{
    private static boolean warned;

    public static boolean isAvailable()
    {
        return false;
    }

    /** Whether the world being played is a local one: never from 1.7. */
    public static boolean isLocal(Minecraft mc)
    {
        return false;
    }

    public static KirLocalServer getServer(Minecraft mc)
    {
        return null;
    }

    public static void install(Minecraft mc)
    {
        if (!warned && mod_Kirmod.INTEGRATED_SERVER.isEnabled() && mod_Kirmod.INTEGRATED_SERVER.getValue() == 0)
        {
            warned = true;
            KirUtil.log("Integrated Server Off is not available for Minecraft " + KirEdition.MC_VERSION + "; worlds run on the integrated server", (Throwable)null);
        }
    }
}
