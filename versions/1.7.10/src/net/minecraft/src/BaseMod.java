package net.minecraft.src;

import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * A mod for Kirmod's ModLoader (layers/kirloader; Minecraft 1.7.10 copy): Risugami's BaseMod, with the methods
 * ModLoader calls on the client. A mod is a class named mod_* extending this, in the game jar or in .minecraft/mods/.
 */
public abstract class BaseMod
{
    /** The mod's class name without package: what getPriorities and isModLoaded refer to. */
    public String getName()
    {
        String var1 = this.getClass().getName();
        return var1.substring(var1.lastIndexOf('.') + 1);
    }

    /** Load order: "after:mod_X", "before:mod_Y", "after:*", separated by ";". */
    public String getPriorities()
    {
        return "";
    }

    public abstract String getVersion();

    /** Once, at the first frame, in load order. */
    public abstract void load();

    /** Once every mod's load() has run. */
    public void modsLoaded()
    {
    }

    /** Entity class -> Render, added to RenderManager's. */
    public void addRenderer(Map renderers)
    {
    }

    /** At startup and after every resource reload (a resource pack change, F3 + T). */
    public void registerAnimation(Minecraft mc)
    {
    }

    /** A key the mod registered (ModLoader.registerKey) was pressed in game. */
    public void keyboardEvent(KeyBinding key)
    {
    }

    /** Every frame (or game tick) while there is a world; false to stop being called (ModLoader.setInGameHook). */
    public boolean onTickInGame(float partialTicks, Minecraft mc)
    {
        return false;
    }

    /** Every frame (or game tick) while a screen is open; false to stop being called (ModLoader.setInGUIHook). */
    public boolean onTickInGUI(float partialTicks, Minecraft mc, GuiScreen screen)
    {
        return false;
    }

    /** The player joined a world (singleplayer or a server). */
    public void clientConnect(NetHandlerPlayClient handler)
    {
    }

    /** The player left it. */
    public void clientDisconnect(NetHandlerPlayClient handler)
    {
    }

    public String toString()
    {
        return this.getName() + " " + this.getVersion();
    }
}
