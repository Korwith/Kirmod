package net.minecraft.src;

import net.minecraft.client.Minecraft;

/** The server of a local game (Integrated Server Off; Minecraft 1.7.10 copy): none is made in 1.7.10 (see KirLocalGame). */
public abstract class KirLocalServer extends IntegratedServer
{
    private KirLocalServer(Minecraft mc, String folder, String name, WorldSettings settings)
    {
        super(mc, folder, name, settings);
    }

    abstract void saveForPause();

    abstract long getStartTime();
}
