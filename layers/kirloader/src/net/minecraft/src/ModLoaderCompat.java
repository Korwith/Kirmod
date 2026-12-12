package net.minecraft.src;

import net.minecraft.client.Minecraft;

/** The calls of Kirmod's ModLoader (layers/kirloader) that differ between versions. */
final class ModLoaderCompat
{
    private ModLoaderCompat()
    {
    }

    static int keyCode(KeyBinding key)
    {
//#if MC < 1.7
        return key.keyCode;
//#else
        return key.getKeyCode();
//#endif
    }

    static Object netHandler(Minecraft mc)
    {
        return mc.getNetHandler();
    }

    static void connect(BaseMod mod, Object handler)
    {
//#if MC < 1.7
        mod.clientConnect((NetClientHandler)handler);
//#else
        mod.clientConnect((NetHandlerPlayClient)handler);
//#endif
    }

    static void disconnect(BaseMod mod, Object handler)
    {
//#if MC < 1.7
        mod.clientDisconnect((NetClientHandler)handler);
//#else
        mod.clientDisconnect((NetHandlerPlayClient)handler);
//#endif
    }

    /** Runs listener after every resource reload (the game's own reload listeners come first). */
    static void addReloadListener(Minecraft mc, final Runnable listener)
    {
//#if MC < 1.7
        ResourceManager var2 = mc.getResourceManager();
//#else
        IResourceManager var2 = mc.getResourceManager();
//#endif

//#if MC < 1.7
        if (var2 instanceof ReloadableResourceManager)
//#else
        if (var2 instanceof IReloadableResourceManager)
//#endif
        {
//#if MC < 1.7
            ((ReloadableResourceManager)var2).registerReloadListener(new ResourceManagerReloadListener()
//#else
            ((IReloadableResourceManager)var2).registerReloadListener(new IResourceManagerReloadListener()
//#endif
            {
//#if MC < 1.7
                public void onResourceManagerReload(ResourceManager par1ResourceManager)
//#else
                public void onResourceManagerReload(IResourceManager par1ResourceManager)
//#endif
                {
                    listener.run();
                }
            });
        }
    }
}
