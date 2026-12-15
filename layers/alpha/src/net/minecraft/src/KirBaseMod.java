package net.minecraft.src;

import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * The BaseMod Kirmod's mods extend, for Alpha (layers/alpha). Risugami's ModLoader for Alpha makes the mods and calls
 * a few capitalized startup hooks; everything else ModLoader 1.2.5 offers (load, the tick hooks, keys) comes from
 * KirModLoader, which this class hands each mod to when ModLoader makes it. The mods implement the hooks under
 * ModLoader 1.2.5's names, as on every other version; MCP's sources have no @Override, so the capitalized hooks below
 * are final and pass on to them.
 */
public abstract class KirBaseMod extends BaseMod
{
    private boolean loaded;

    protected KirBaseMod()
    {
        KirModLoader.addMod(this);
    }

    /** ModLoader.registerKey. */
    public static void registerKey(BaseMod mod, KeyBinding key, boolean repeat)
    {
        KirModLoader.registerKey(mod, key, repeat);
    }

    /** ModLoader.setInGameHook. */
    public static void setInGameHook(BaseMod mod, boolean enable, boolean useClock)
    {
        KirModLoader.setInGameHook(mod, enable, useClock);
    }

    /** ModLoader.setInGUIHook. */
    public static void setInGUIHook(BaseMod mod, boolean enable, boolean useClock)
    {
        KirModLoader.setInGUIHook(mod, enable, useClock);
    }

    /** The mod's version, as ModLoader from 1.0 asks it. */
    public abstract String getVersion();

    /** Sets the mod up, as ModLoader from 1.0 calls it (here: at the game's first frame, see KirModLoader). */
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

    final void loadOnce()
    {
        if (!this.loaded)
        {
            this.loaded = true;
            this.load();
        }
    }

    /* Risugami's Alpha hooks. */

    /** From RenderManager's constructor, during Minecraft.startGame: the earliest point the frame hook can go in. */
    public final void AddRenderer(Map renderers)
    {
        KirModLoader.hook(KirModLoader.getMinecraftInstance());
        this.addRenderer(renderers);
    }

    /** When a world first draws its entities: the frame hook, if it isn't in place yet. */
    public final void RegisterAnimation(Minecraft mc)
    {
        KirModLoader.hook(mc);
    }

    /** Every frame in a world, from the HUD: drives the hooks only if the frame hook couldn't be put in place. */
    public final void OSDHook(Minecraft mc)
    {
        if (!KirFrameHook.isActive(mc) && KirModLoader.isFirstMod(this))
        {
            KirModLoader.afterFrame(mc, 1.0F);
        }
    }
}
