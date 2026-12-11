package net.minecraft.src;

import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * The BaseMod Kirmod's mods (mod_Kirmod, mod_CommandLib) extend, and the ModLoader calls whose names changed between
 * versions (Minecraft 1.0 copy). ModLoader before 1.2 capitalizes every hook (OnTickInGame, KeyboardEvent,
 * ModLoader.RegisterKey...), while Kirmod's mods implement them as ModLoader 1.2.5 and later name them
 * (onTickInGame, keyboardEvent...). MCP's sources have no @Override, so a lowercase hook would silently never run:
 * this class implements the capitalized hooks and calls the lowercase ones, which it declares (as BaseMod 1.2.5 does)
 * for the mods to override. Plugins can extend it too, to run on every version Kirmod does.
 */
public abstract class KirBaseMod extends BaseMod
{
    /** ModLoader.RegisterKey (registerKey from 1.2). */
    public static void registerKey(BaseMod mod, KeyBinding key, boolean repeat)
    {
        ModLoader.RegisterKey(mod, key, repeat);
    }

    /** ModLoader.SetInGameHook (setInGameHook from 1.2). */
    public static void setInGameHook(BaseMod mod, boolean enable, boolean useClock)
    {
        ModLoader.SetInGameHook(mod, enable, useClock);
    }

    /** ModLoader.SetInGUIHook (setInGUIHook from 1.2). */
    public static void setInGUIHook(BaseMod mod, boolean enable, boolean useClock)
    {
        ModLoader.SetInGUIHook(mod, enable, useClock);
    }

    /* The hooks as Kirmod's mods implement them (ModLoader 1.2.5's names); each does what BaseMod's does. */

    public boolean onTickInGame(float partialTicks, Minecraft mc)
    {
        return false;
    }

    public boolean onTickInGUI(float partialTicks, Minecraft mc, GuiScreen screen)
    {
        return false;
    }

    public void keyboardEvent(KeyBinding key)
    {
    }

    public void addRenderer(Map renderers)
    {
    }

    public void registerAnimation(Minecraft mc)
    {
    }

    public void modsLoaded()
    {
    }

    /* ModLoader 1.0's hooks, passed on. */

    public final boolean OnTickInGame(float partialTicks, Minecraft mc)
    {
        return this.onTickInGame(partialTicks, mc);
    }

    public final boolean OnTickInGUI(float partialTicks, Minecraft mc, GuiScreen screen)
    {
        return this.onTickInGUI(partialTicks, mc, screen);
    }

    public final void KeyboardEvent(KeyBinding key)
    {
        this.keyboardEvent(key);
    }

    public final void AddRenderer(Map renderers)
    {
        this.addRenderer(renderers);
    }

    public final void RegisterAnimation(Minecraft mc)
    {
        this.registerAnimation(mc);
    }

    public final void ModsLoaded()
    {
        this.modsLoaded();
    }
}
