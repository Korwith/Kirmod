package net.minecraft.src;

import net.minecraft.client.Minecraft;

/** The calls of Kirmod's ModLoader (layers/kirloader) that differ between versions (Minecraft 1.7.10 copy). */
final class ModLoaderCompat
{
    private ModLoaderCompat()
    {
    }

    static int keyCode(KeyBinding key)
    {
        return key.getKeyCode();
    }

    static Object netHandler(Minecraft mc)
    {
        return mc.getNetHandler();
    }

    static void connect(BaseMod mod, Object handler)
    {
        mod.clientConnect((NetHandlerPlayClient)handler);
    }

    static void disconnect(BaseMod mod, Object handler)
    {
        mod.clientDisconnect((NetHandlerPlayClient)handler);
    }

    /** Runs listener after every resource reload (the game's own reload listeners come first). */
    static void addReloadListener(Minecraft mc, final Runnable listener)
    {
        IResourceManager var2 = mc.getResourceManager();

        if (var2 instanceof IReloadableResourceManager)
        {
            ((IReloadableResourceManager)var2).registerReloadListener(new IResourceManagerReloadListener()
            {
                public void onResourceManagerReload(IResourceManager par1ResourceManager)
                {
                    listener.run();
                }
            });
        }
    }
}
