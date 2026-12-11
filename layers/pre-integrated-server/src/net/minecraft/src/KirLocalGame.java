package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Integrated Server Off (copy for the versions before 1.3): there is nothing to turn off. The integrated server came
 * with Minecraft 1.3; before it, a singleplayer world already runs on the client's own thread, in one world, which is
 * what Integrated Server Off imitates. The setting keeps its place in Kirmod.cfg, so the file can move between
 * versions, and shows as unavailable with that reason. The rest of Kirmod asks only these.
 */
public class KirLocalGame
{
    public static boolean isAvailable()
    {
        return false;
    }

    /**
     * Whether the world being played is the client's own (no server between them). Before 1.3 that is every
     * singleplayer world, but the callers ask it to route work around the integrated server, which isn't here:
     * KirInteraction (copy for these versions) does its work on the client's world itself.
     */
    public static boolean isLocal(Minecraft mc)
    {
        return false;
    }

    public static void install(Minecraft mc)
    {
    }
}
