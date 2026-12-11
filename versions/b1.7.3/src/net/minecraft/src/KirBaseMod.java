package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * The BaseMod Kirmod's mods (mod_Kirmod, mod_CommandLib) extend, and the ModLoader calls whose names changed between
 * versions (Minecraft Beta 1.7.3 copy). ModLoader Beta 1.7.3 capitalizes every hook (OnTickInGame, KeyboardEvent,
 * ModLoader.RegisterKey...), names the version Version(), has no load() (a mod sets itself up when it is made), and
 * gives the tick hooks no partial ticks. Kirmod's mods implement the hooks as ModLoader 1.2.5 and later name them; MCP's
 * sources have no @Override, so a lowercase hook would silently never run. This class implements Beta's hooks and calls
 * the later ones: load() once, at ModLoader's first call (ModsLoaded, once every mod is made, or an earlier hook), and
 * the ticks with the game timer's partial ticks. Plugins can extend it too.
 */
public abstract class KirBaseMod extends BaseMod
{
    /** Minecraft.timer (private), for the partial ticks the tick hooks get from 1.0. */
    private static final Field fieldTimer = KirUtil.findField(Minecraft.class, "timer");

    private boolean loaded;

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

    /** The mod's version, as ModLoader from 1.0 asks it (Version() in Beta 1.7.3). */
    public abstract String getVersion();

    /** Sets the mod up, as ModLoader from 1.0 calls it (here: once, at ModLoader's first hook). */
    public abstract void load();

    public String getPriorities()
    {
        return "";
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

    private void loadOnce()
    {
        if (!this.loaded)
        {
            this.loaded = true;
            this.load();
        }
    }

    private static float partialTicks(Minecraft mc)
    {
        try
        {
            return ((Timer)fieldTimer.get(mc)).renderPartialTicks;
        }
        catch (Exception var2)
        {
            return 1.0F;
        }
    }

    /* ModLoader Beta 1.7.3's hooks, passed on. */

    public final String Version()
    {
        return this.getVersion();
    }

    public final boolean OnTickInGame(Minecraft mc)
    {
        this.loadOnce();
        return this.onTickInGame(partialTicks(mc), mc);
    }

    public final boolean OnTickInGUI(Minecraft mc, GuiScreen screen)
    {
        this.loadOnce();
        return this.onTickInGUI(partialTicks(mc), mc, screen);
    }

    public final void KeyboardEvent(KeyBinding key)
    {
        this.keyboardEvent(key);
    }

    public final void AddRenderer(Map renderers)
    {
        this.loadOnce();
        this.addRenderer(renderers);
    }

    public final void RegisterAnimation(Minecraft mc)
    {
        this.loadOnce();
        this.registerAnimation(mc);
    }

    public final void ModsLoaded()
    {
        this.loadOnce();
        this.modsLoaded();
    }
}
