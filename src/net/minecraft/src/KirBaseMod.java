package net.minecraft.src;

/**
 * The BaseMod Kirmod's mods (mod_Kirmod, mod_CommandLib) extend, and the ModLoader calls whose names changed between
 * versions. This copy is for ModLoader from Minecraft 1.2.5 on (Risugami's, and Kirmod's own from 1.6), whose hooks
 * are the ones Kirmod's mods implement: onTickInGame, keyboardEvent, ModLoader.registerKey and so on.
 *
 * Before 1.2 ModLoader capitalized every hook (OnTickInGame, KeyboardEvent, ModLoader.RegisterKey...), and MCP's
 * sources have no @Override to catch a lowercase method that overrides nothing: those versions have their own
 * KirBaseMod that implements the capitalized hooks and calls the lowercase ones. Plugins (Kirmod Extras and the
 * like) can extend it too, to run on every version Kirmod does.
 */
public abstract class KirBaseMod extends BaseMod
{
    /** ModLoader.registerKey. */
    public static void registerKey(BaseMod mod, KeyBinding key, boolean repeat)
    {
        ModLoader.registerKey(mod, key, repeat);
    }

    /** ModLoader.setInGameHook. */
    public static void setInGameHook(BaseMod mod, boolean enable, boolean useClock)
    {
        ModLoader.setInGameHook(mod, enable, useClock);
    }

    /** ModLoader.setInGUIHook. */
    public static void setInGUIHook(BaseMod mod, boolean enable, boolean useClock)
    {
        ModLoader.setInGUIHook(mod, enable, useClock);
    }
}
