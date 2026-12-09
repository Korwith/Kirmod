package net.minecraft.src;

import net.minecraft.client.Minecraft;

/** The calls of Kirmod's ModLoader (layers/kirloader) that differ between versions (Minecraft 1.6.4 copy). */
final class ModLoaderCompat
{
    private ModLoaderCompat()
    {
    }

    static int keyCode(KeyBinding key)
    {
        return key.keyCode;
    }

    static Object netHandler(Minecraft mc)
    {
        return mc.getNetHandler();
    }

    static void connect(BaseMod mod, Object handler)
    {
        mod.clientConnect((NetClientHandler)handler);
    }

    static void disconnect(BaseMod mod, Object handler)
    {
        mod.clientDisconnect((NetClientHandler)handler);
    }

    /** Runs listener after every resource reload (the game's own reload listeners come first). */
    static void addReloadListener(Minecraft mc, final Runnable listener)
    {
        ResourceManager var2 = mc.getResourceManager();

        if (var2 instanceof ReloadableResourceManager)
        {
            ((ReloadableResourceManager)var2).registerReloadListener(new ResourceManagerReloadListener()
            {
                public void onResourceManagerReload(ResourceManager par1ResourceManager)
                {
                    listener.run();
                }
            });
        }
    }
}
