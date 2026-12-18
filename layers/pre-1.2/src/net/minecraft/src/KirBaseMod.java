package net.minecraft.src;

import java.util.Map;
import net.minecraft.client.Minecraft;
//#if MC < 1.0
import java.lang.reflect.Field;
//#endif

/**
 * The BaseMod Kirmod's mods (mod_Kirmod, mod_CommandLib) extend, and the ModLoader calls whose names changed between
 * versions. ModLoader before 1.2 capitalizes every hook (OnTickInGame, KeyboardEvent, ModLoader.RegisterKey...), while
 * Kirmod's mods implement them as ModLoader 1.2.5 and later name them (onTickInGame, keyboardEvent...). MCP's sources
 * have no @Override, so a lowercase hook would silently never run: this class implements the capitalized hooks and
 * calls the lowercase ones, which it declares (as BaseMod 1.2.5 does) for the mods to override. Plugins can extend it
 * too, to run on every version Kirmod does.
 *
 * ModLoader Beta 1.7.3 also names the version Version(), has no load() (a mod sets itself up when it is made), and
 * gives the tick hooks no partial ticks: there load() runs once, at ModLoader's first call (ModsLoaded, once every mod
 * is made, or an earlier hook), and the ticks get the game timer's partial ticks.
 */
public abstract class KirBaseMod extends BaseMod
{
//#if MC < 1.0
    /** Minecraft.timer (private), for the partial ticks the tick hooks get from 1.0. */
    private static final Field fieldTimer = KirUtil.findField(Minecraft.class, "timer");

    private boolean loaded;

//#endif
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
//#if MC < 1.0
    }

    /** The mod's version, as ModLoader from 1.0 asks it (Version() in Beta 1.7.3). */
    public abstract String getVersion();

    /** Sets the mod up, as ModLoader from 1.0 calls it (here: once, at ModLoader's first hook). */
    public abstract void load();

    public String getPriorities()
    {
        return "";
//#endif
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

//#if MC < 1.0
    private void loadOnce()
//#elif MC < 1.1
    /* ModLoader 1.0's hooks, passed on. */
//#else
    /* ModLoader 1.1's hooks, passed on. */
//#endif
//#if MC >= 1.0

    public final boolean OnTickInGame(float partialTicks, Minecraft mc)
//#endif
    {
//#if MC < 1.0
        if (!this.loaded)
        {
            this.loaded = true;
            this.load();
        }
//#else
        return this.onTickInGame(partialTicks, mc);
//#endif
    }

//#if MC < 1.0
    private static float partialTicks(Minecraft mc)
//#else
    public final boolean OnTickInGUI(float partialTicks, Minecraft mc, GuiScreen screen)
//#endif
    {
//#if MC < 1.0
        try
        {
            return ((Timer)fieldTimer.get(mc)).renderPartialTicks;
        }
        catch (Exception var2)
        {
            return 1.0F;
        }
    }

    /* ModLoader Beta 1.6.6's and 1.7.3's hooks, passed on. */

    public final String Version()
    {
        return this.getVersion();
    }

//#if MC < b1.7
    // ModLoader Beta 1.6.6's tick hooks return nothing: a hook stays on until SetInGameHook/SetInGUIHook turns it off.
    public final void OnTickInGame(Minecraft mc)
    {
        this.loadOnce();
        this.onTickInGame(partialTicks(mc), mc);
    }

    public final void OnTickInGUI(Minecraft mc, GuiScreen screen)
    {
        this.loadOnce();
        this.onTickInGUI(partialTicks(mc), mc, screen);
//#else
    public final boolean OnTickInGame(Minecraft mc)
    {
        this.loadOnce();
        return this.onTickInGame(partialTicks(mc), mc);
    }

    public final boolean OnTickInGUI(Minecraft mc, GuiScreen screen)
    {
        this.loadOnce();
        return this.onTickInGUI(partialTicks(mc), mc, screen);
//#endif
//#else
        return this.onTickInGUI(partialTicks, mc, screen);
//#endif
    }

    public final void KeyboardEvent(KeyBinding key)
    {
        this.keyboardEvent(key);
    }

    public final void AddRenderer(Map renderers)
    {
//#if MC < 1.0
        this.loadOnce();
//#endif
        this.addRenderer(renderers);
    }

    public final void RegisterAnimation(Minecraft mc)
    {
//#if MC < 1.0
        this.loadOnce();
//#endif
        this.registerAnimation(mc);
    }

    public final void ModsLoaded()
    {
//#if MC < 1.0
        this.loadOnce();
//#endif
        this.modsLoaded();
    }
}
