package net.minecraft.src;

import net.minecraft.client.Minecraft;

/** The server of a local game (Integrated Server Off; 1.7.10 and 1.8): none is made from 1.7 (see KirLocalGame). */
public abstract class KirLocalServer extends IntegratedServer
{
    private KirLocalServer(Minecraft mc, String folder, String name, WorldSettings settings)
    {
        super(mc, folder, name, settings);
    }

    abstract void saveForPause();

    abstract long getStartTime();
}
