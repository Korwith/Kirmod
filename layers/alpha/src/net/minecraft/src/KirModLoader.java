package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.lwjgl.input.Keyboard;
import net.minecraft.client.Minecraft;

/**
 * The part of ModLoader's API that Kirmod uses, for Alpha (layers/alpha). Risugami's ModLoader for Alpha only makes the
 * mods (mod_*.class in the game jar) and calls a few startup hooks (AddRenderer, RegisterAnimation, OSDHook): it has no
 * tick hooks, keys or getMinecraftInstance. Alpha's versions/<version>/renames.txt renames "ModLoader" in Kirmod's
 * sources to this class, so the shared code calls ModLoader as everywhere else; BaseMod stays Risugami's.
 *
 *   - Each KirBaseMod adds itself when ModLoader makes it. AddRenderer (from RenderManager's constructor, on the game
 *     thread while Minecraft.startGame runs, before the main menu) finds the game and puts KirFrameHook in place of
 *     mc.entityRenderer, which exists from Minecraft's constructor. RegisterAnimation (when a world first draws
 *     entities) does the same if that failed.
 *   - The first frame loads the mods (load, modsLoaded, registerAnimation): before it the game's options don't exist.
 *   - setInGameHook / setInGUIHook: onTickInGame (in a world) and onTickInGUI (while a screen is open, at the main menu
 *     too) after every frame. useClock is ignored: Kirmod's mods don't ask for it.
 *   - registerKey: the key is added to Options > Controls and options.txt, and keyboardEvent is called when it is
 *     pressed in a world with no screen open (again every frame while held, with allowRepeat).
 *   - addAnimation registers the TextureFX with the game's RenderEngine; getUniqueSpriteIndex and isModLoaded ask
 *     Risugami's ModLoader (by reflection: this class takes its name in the sources). Its Alpha 1.1.2 build has
 *     neither: then terrain sprites come from the free tiles its Alpha 1.2.6 build knows (Alpha only added tiles, so
 *     those are free in every Alpha), and no other mod counts as loaded.
 *
 * If KirFrameHook can't be put in place (another mod replaced the entity renderer), OSDHook drives the hooks while in a
 * world instead, and the main menu runs without Kirmod's per-frame work.
 */
public final class KirModLoader
{
    private static final Logger LOGGER = Logger.getLogger("Kirmod");

    private static Minecraft instance;
    private static boolean loaded;

    private static final List mods = new ArrayList();
    private static final List inGameHooks = new ArrayList();
    private static final List inGUIHooks = new ArrayList();
    private static final Map keys = new LinkedHashMap();
    private static final List pendingAnimations = new ArrayList();

    private KirModLoader()
    {
    }

    /** A KirBaseMod that ModLoader made (KirBaseMod's constructor). */
    static void addMod(BaseMod mod)
    {
        if (!mods.contains(mod))
        {
            mods.add(mod);
        }
    }

    static boolean isFirstMod(BaseMod mod)
    {
        return !mods.isEmpty() && mods.get(0) == mod;
    }

    public static Minecraft getMinecraftInstance()
    {
        if (instance == null)
        {
            instance = findGame();
        }

        return instance;
    }

    /** The game: the Runnable of the "Minecraft main thread" (the current thread, when called from a game hook). */
    private static Minecraft findGame()
    {
        Minecraft var0 = threadTarget(Thread.currentThread());

        if (var0 != null)
        {
            return var0;
        }

        Thread[] var1 = new Thread[Thread.activeCount() + 8];
        int var2 = Thread.enumerate(var1);

        for (int var3 = 0; var3 < var2; ++var3)
        {
            var0 = threadTarget(var1[var3]);

            if (var0 != null)
            {
                return var0;
            }
        }

        return null;
    }

    /**
     * The thread's Runnable: Thread.target up to Java 20, Thread.holder.task from Java 21. Java 17+ refuses
     * setAccessible on java.lang's private fields, so those are read through sun.misc.Unsafe.
     */
    private static Minecraft threadTarget(Thread thread)
    {
        Object var1 = readPrivate(thread, Thread.class, "target");

        if (var1 == null)
        {
            Object var2 = readPrivate(thread, Thread.class, "holder");

            if (var2 != null)
            {
                var1 = readPrivate(var2, var2.getClass(), "task");
            }
        }

        return var1 instanceof Minecraft ? (Minecraft)var1 : null;
    }

    private static Object readPrivate(Object obj, Class owner, String name)
    {
        Field var3;

        try
        {
            var3 = owner.getDeclaredField(name);
        }
        catch (Throwable var8)
        {
            return null;
        }

        try
        {
            var3.setAccessible(true);
            return var3.get(obj);
        }
        catch (Throwable var7)
        {
            try
            {
                Class var4 = Class.forName("sun.misc.Unsafe");
                Field var5 = var4.getDeclaredField("theUnsafe");
                var5.setAccessible(true);
                Object var6 = var5.get((Object)null);
                Object var9 = var4.getMethod("objectFieldOffset", new Class[] {Field.class}).invoke(var6, new Object[] {var3});
                return var4.getMethod("getObject", new Class[] {Object.class, Long.TYPE}).invoke(var6, new Object[] {obj, var9});
            }
            catch (Throwable var10)
            {
                return null;
            }
        }
    }

    public static Logger getLogger()
    {
        return LOGGER;
    }

    /** Risugami's list holds only mod_KirAlpha, which makes Kirmod's own mods: those are looked up here. */
    public static boolean isModLoaded(String name)
    {
        for (int var1 = 0; var1 < mods.size(); ++var1)
        {
            if (mods.get(var1).getClass().getName().equals(name))
            {
                return true;
            }
        }

        Object var2 = callRisugami("isModLoaded", name);
        return var2 instanceof Boolean && ((Boolean)var2).booleanValue();
    }

    /** The KirBaseMod of this class, if one was made (mod_KirAlpha makes each only once). */
    static BaseMod findMod(Class modClass)
    {
        for (int var1 = 0; var1 < mods.size(); ++var1)
        {
            if (mods.get(var1).getClass() == modClass)
            {
                return (BaseMod)mods.get(var1);
            }
        }

        return null;
    }

    /**
     * Kirmod's mods, for mod_KirAlpha to pass Risugami's hooks on to. Typed KirBaseMod (only its constructor adds to
     * the list): Alpha 1.1.2_01's BaseMod has no RegisterAnimation or OSDHook, KirBaseMod has them on every Alpha.
     */
    static KirBaseMod[] modArray()
    {
        return (KirBaseMod[])mods.toArray(new KirBaseMod[mods.size()]);
    }

    public static int getUniqueSpriteIndex(String path)
    {
        Object var1 = callRisugami("getUniqueSpriteIndex", path);

        if (var1 instanceof Integer)
        {
            return ((Integer)var1).intValue();
        }

        if ("/terrain.png".equals(path))
        {
            for (int var2 = usedTerrain.length() - 1; var2 >= 0; --var2)
            {
                if (usedTerrain.charAt(var2) == '0')
                {
                    usedTerrain.setCharAt(var2, '1');
                    return var2;
                }
            }
        }

        throw new RuntimeException("No free sprite in " + path);
    }

    /** The terrain.png tiles Alpha uses ('1'), as Risugami's ModLoader for Alpha 1.2.6 lists them, and the ones handed out. */
    private static final StringBuilder usedTerrain = new StringBuilder(
        "1111111111111111111111111111110111111111111111011111111111111100111111111111000011111111111111111111111111000000"
        + "100100111000000010000000000000000000000000000000000000000000000000000000000000000000000000000111000000000000001100000000000001111111111111000011");

    /** Calls a static method of Risugami's ModLoader that takes one String. */
    private static Object callRisugami(String method, String arg)
    {
        // Its name is spelled in two parts: renames.txt turns the whole word into this class's.
        String var2 = "Mod" + "Loader";

        try
        {
            Class var3;

            try
            {
                var3 = Class.forName(var2);
            }
            catch (ClassNotFoundException var5)
            {
                var3 = Class.forName("net.minecraft.src." + var2);
            }

            Method var4 = var3.getMethod(method, new Class[] {String.class});
            return var4.invoke((Object)null, new Object[] {arg});
        }
        catch (NoSuchMethodException var7)
        {
            // Risugami's ModLoader for Alpha 1.1.2 has neither of the methods asked for.
            return null;
        }
        catch (Throwable var6)
        {
            LOGGER.warning("ModLoader." + method + " failed: " + var6);
            return null;
        }
    }

    public static void setInGameHook(BaseMod mod, boolean enable, boolean useClock)
    {
        setHook(inGameHooks, mod, enable);
    }

    public static void setInGUIHook(BaseMod mod, boolean enable, boolean useClock)
    {
        setHook(inGUIHooks, mod, enable);
    }

    private static void setHook(List hooks, BaseMod mod, boolean enable)
    {
        if (enable && !hooks.contains(mod))
        {
            hooks.add(mod);
        }
        else if (!enable)
        {
            hooks.remove(mod);
        }
    }

    public static void registerKey(BaseMod mod, KeyBinding key, boolean allowRepeat)
    {
        keys.put(key, new Object[] {mod, Boolean.valueOf(allowRepeat), Boolean.FALSE});

        if (loaded)
        {
            addKeysToOptions();
        }
    }

    public static void addAnimation(TextureFX fx)
    {
        Minecraft var1 = getMinecraftInstance();

        if (var1 != null && var1.renderEngine != null)
        {
            var1.renderEngine.registerTextureFX(fx);
        }
        else
        {
            pendingAnimations.add(fx);
        }
    }

    /** From AddRenderer and RegisterAnimation: puts the frame hook in place. */
    static void hook(Minecraft mc)
    {
        if (mc != null)
        {
            instance = mc;
            KirFrameHook.install(mc);
        }
    }

    /** Right before each frame (KirFrameHook): the first one loads the mods. */
    static void beforeFrame(Minecraft mc)
    {
        if (loaded)
        {
            return;
        }

        loaded = true;
        instance = mc;
        Iterator var1 = new ArrayList(mods).iterator();

        while (var1.hasNext())
        {
            KirBaseMod var2 = (KirBaseMod)var1.next();

            try
            {
                var2.loadOnce();
                LOGGER.info("Loaded " + var2.getClass().getName() + " " + var2.getVersion());
            }
            catch (Throwable var6)
            {
                LOGGER.severe("Could not load " + var2.getClass().getName() + ": " + var6);
                var6.printStackTrace();
                mods.remove(var2);
            }
        }

        for (int var3 = 0; var3 < mods.size(); ++var3)
        {
            ((KirBaseMod)mods.get(var3)).modsLoaded();
        }

        for (int var4 = 0; var4 < pendingAnimations.size(); ++var4)
        {
            mc.renderEngine.registerTextureFX((TextureFX)pendingAnimations.get(var4));
        }

        pendingAnimations.clear();

        for (int var5 = 0; var5 < mods.size(); ++var5)
        {
            ((KirBaseMod)mods.get(var5)).registerAnimation(mc);
        }

        addKeysToOptions();
    }

    /** Right after each frame (KirFrameHook, or OSDHook without it): the tick hooks and the keys. */
    static void afterFrame(Minecraft mc, float partialTicks)
    {
        if (!loaded)
        {
            beforeFrame(mc);
        }

        if (mc.theWorld != null)
        {
            run(inGameHooks, mc, partialTicks, (GuiScreen)null);
        }

        if (mc.currentScreen != null)
        {
            run(inGUIHooks, mc, partialTicks, mc.currentScreen);
        }

        pollKeys(mc);
    }

    private static void run(List hooks, Minecraft mc, float partialTicks, GuiScreen screen)
    {
        Iterator var4 = new ArrayList(hooks).iterator();

        while (var4.hasNext())
        {
            KirBaseMod var5 = (KirBaseMod)var4.next();
            boolean var6;

            try
            {
                var6 = screen == null ? var5.onTickInGame(partialTicks, mc) : var5.onTickInGUI(partialTicks, mc, screen);
            }
            catch (Throwable var8)
            {
                LOGGER.severe(var5.getClass().getName() + " failed in a tick hook: " + var8);
                var8.printStackTrace();
                var6 = false;
            }

            if (!var6)
            {
                hooks.remove(var5);
            }
        }
    }

    private static void pollKeys(Minecraft mc)
    {
        boolean var1 = mc.theWorld != null && mc.currentScreen == null;
        Iterator var2 = keys.entrySet().iterator();

        while (var2.hasNext())
        {
            Map.Entry var3 = (Map.Entry)var2.next();
            KeyBinding var4 = (KeyBinding)var3.getKey();
            Object[] var5 = (Object[])var3.getValue();
            boolean var6;

            try
            {
                var6 = var4.keyCode > 0 && Keyboard.isKeyDown(var4.keyCode);
            }
            catch (Throwable var8)
            {
                var6 = false;
            }

            boolean var7 = ((Boolean)var5[2]).booleanValue();
            var5[2] = Boolean.valueOf(var6);

            if (var1 && var6 && (!var7 || ((Boolean)var5[1]).booleanValue()))
            {
                ((KirBaseMod)var5[0]).keyboardEvent(var4);
            }
        }
    }

    /** Puts the registered keys in the options (Controls screen and options.txt) and reads their saved keys. */
    private static void addKeysToOptions()
    {
        Minecraft var0 = getMinecraftInstance();

        if (var0 == null || var0.gameSettings == null)
        {
            return;
        }

        ArrayList var1 = new ArrayList();
        KeyBinding[] var2 = var0.gameSettings.keyBindings;

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            var1.add(var2[var3]);
        }

        boolean var4 = false;
        Iterator var5 = keys.keySet().iterator();

        while (var5.hasNext())
        {
            KeyBinding var6 = (KeyBinding)var5.next();

            if (!var1.contains(var6))
            {
                var1.add(var6);
                var4 = true;
            }
        }

        if (var4)
        {
            var0.gameSettings.keyBindings = (KeyBinding[])var1.toArray(new KeyBinding[var1.size()]);
            var0.gameSettings.loadOptions();
        }
    }
}
