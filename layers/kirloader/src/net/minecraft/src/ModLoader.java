package net.minecraft.src;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import net.minecraft.client.Minecraft;

/**
 * Kirmod's own mod loader, for the Minecraft versions Risugami's ModLoader never reached (1.6.4 and 1.7.10; this is
 * layers/kirloader). It is the part of ModLoader's API that Kirmod and its plugins use, under the same names, so
 * mod_Kirmod and mod_* plugins are written the same way for every version:
 *
 *   - Mods: every mod_*.class (a BaseMod) in the game jar Kirmod is installed into, and in the zips, jars and
 *     folders in .minecraft/mods/, in the order of their getPriorities() ("after:mod_X", "before:mod_Y", "*");
 *     load(), then modsLoaded(), then registerAnimation().
 *   - setInGameHook / setInGUIHook: onTickInGame (while there is a world) and onTickInGUI (while a screen is
 *     open, at the main menu too) every frame after it is drawn, or once a game tick with useClock.
 *   - registerKey: the key is in Options > Controls and options.txt; keyboardEvent when it is pressed in a world
 *     (checked once a game tick, as ModLoader did).
 *   - addRenderer (at startup), registerAnimation (at startup and after every resource reload), clientConnect and
 *     clientDisconnect (joining and leaving a world).
 *   - getMinecraftInstance, getLogger, isModLoaded, getLoadedMods.
 *
 * net.minecraft.client.main.Main calls bootstrap right before the game runs (versions/<version>/patches/client/
 * main-loader-hook.patch, the only vanilla change). bootstrap swaps mc.mcProfiler for ModLoaderHook, which knows
 * from the profiler sections where Minecraft.runGameLoop is: the first frame (init), right before each frame is
 * drawn (the frame listeners, KirFrameHook) and right after (the tick hooks), as ModLoader's own hooks were.
 */
public final class ModLoader
{
    public static final String VERSION = "Kirmod ModLoader";

    private static final Logger LOGGER = Logger.getLogger("ModLoader");

    private static Minecraft instance;
    private static boolean hasInit;
    private static boolean initFailed;

    private static final List modList = new ArrayList();
    private static final Map inGameHooks = new LinkedHashMap();
    private static final Map inGUIHooks = new LinkedHashMap();
    private static final Map keyList = new LinkedHashMap();
    private static final List frameListeners = new ArrayList();

    private static long clock = -1L;
    private static Object connectedHandler;
    private static boolean reloadPending;

    private static final Field TIMER = KirUtil.findField(Minecraft.class, "timer");
    private static final Field RENDER_MAP = KirUtil.findField(RenderManager.class, "entityRenderMap");

    private ModLoader()
    {
    }

    /** From Main, right before Minecraft.run: puts ModLoaderHook in place of the game's profiler. */
    public static void bootstrap(Minecraft mc)
    {
        instance = mc;

        try
        {
            Field var1 = profilerField();

            if (var1 == null)
            {
                throw new NoSuchFieldException("Minecraft has no profiler field");
            }

            Profiler var2 = (Profiler)var1.get(mc);
            ModLoaderHook var3 = new ModLoaderHook();

            if (var2 != null)
            {
                KirUtil.copyFields(var2, var3);
            }

            var1.set(mc, var3);
            LOGGER.info(VERSION + " is ready");
        }
        catch (Throwable var4)
        {
            // Without the hook no mod would ever run: say so loudly, the game itself still starts.
            System.err.println("[ModLoader] Could not hook into the game; no mods are loaded");
            var4.printStackTrace();
        }
    }

    private static Field profilerField()
    {
        Field[] var0 = Minecraft.class.getDeclaredFields();

        for (int var1 = 0; var1 < var0.length; ++var1)
        {
            if (var0[var1].getType() == Profiler.class && !Modifier.isStatic(var0[var1].getModifiers()))
            {
                var0[var1].setAccessible(true);
                return var0[var1];
            }
        }

        return null;
    }

    public static Minecraft getMinecraftInstance()
    {
        if (instance == null)
        {
            instance = Minecraft.getMinecraft();
        }

        return instance;
    }

    public static Logger getLogger()
    {
        return LOGGER;
    }

    /** The loaded mods, in load order. */
    public static List getLoadedMods()
    {
        return Collections.unmodifiableList(modList);
    }

    /** Whether a mod of that class name (mod_Kirmod, or with its package) is loaded. */
    public static boolean isModLoaded(String name)
    {
        Iterator var1 = modList.iterator();

        while (var1.hasNext())
        {
            BaseMod var2 = (BaseMod)var1.next();

            if (name.equals(var2.getClass().getName()) || name.equals(var2.getName()))
            {
                return true;
            }
        }

        return false;
    }

    /** Calls mod.onTickInGame every frame (useClock: once a game tick) while there is a world; off with enable false. */
    public static void setInGameHook(BaseMod mod, boolean enable, boolean useClock)
    {
        if (enable)
        {
            inGameHooks.put(mod, Boolean.valueOf(useClock));
        }
        else
        {
            inGameHooks.remove(mod);
        }
    }

    /** Calls mod.onTickInGUI every frame (useClock: once a game tick in a world) while a screen is open. */
    public static void setInGUIHook(BaseMod mod, boolean enable, boolean useClock)
    {
        if (enable)
        {
            inGUIHooks.put(mod, Boolean.valueOf(useClock));
        }
        else
        {
            inGUIHooks.remove(mod);
        }
    }

    /**
     * Adds key to Options > Controls (and options.txt), and calls mod.keyboardEvent(key) when it is pressed in a world
     * (again every game tick while it is held, with allowRepeat).
     */
    public static void registerKey(BaseMod mod, KeyBinding key, boolean allowRepeat)
    {
        Map var3 = (Map)keyList.get(mod);

        if (var3 == null)
        {
            var3 = new LinkedHashMap();
            keyList.put(mod, var3);
        }

        var3.put(key, new boolean[] {allowRepeat, false});

        if (hasInit)
        {
            addKeysToOptions();
        }
    }

    /** A runnable to run every frame right before the frame is drawn, after the game ticked (KirFrameHook). */
    public static void addFrameListener(Runnable listener)
    {
        if (!frameListeners.contains(listener))
        {
            frameListeners.add(listener);
        }
    }

    /** Whether the hook is in place, so frame listeners run. */
    public static boolean isHooked()
    {
        Minecraft var0 = getMinecraftInstance();
        return var0 != null && var0.mcProfiler instanceof ModLoaderHook;
    }

    // ModLoaderHook's calls

    /** The first frame: finds, sorts and loads the mods. */
    static void init()
    {
        if (hasInit || initFailed)
        {
            return;
        }

        hasInit = true;
        Minecraft var0 = getMinecraftInstance();

        try
        {
            List var1 = findMods(var0);
            sortMods(var1);
            Iterator var2 = var1.iterator();

            while (var2.hasNext())
            {
                BaseMod var3 = (BaseMod)var2.next();

                try
                {
                    var3.load();
                    modList.add(var3);
                    LOGGER.info("Loaded " + var3.getName() + " " + var3.getVersion());
                }
                catch (Throwable var7)
                {
                    LOGGER.severe("Could not load " + var3.getClass().getName() + ": " + var7);
                    var7.printStackTrace();
                }
            }

            var2 = modList.iterator();

            while (var2.hasNext())
            {
                BaseMod var4 = (BaseMod)var2.next();

                try
                {
                    var4.modsLoaded();
                }
                catch (Throwable var6)
                {
                    LOGGER.severe(var4.getName() + ".modsLoaded failed: " + var6);
                    var6.printStackTrace();
                }
            }

            addAllRenderers();
            addKeysToOptions();

            // The game reloads its resources (a resource pack change, F3 + T): registerAnimation again before the next frame.
            ModLoaderCompat.addReloadListener(var0, new Runnable()
            {
                public void run()
                {
                    ModLoader.reloadPending = true;
                }
            });
            reloadPending = false;
            registerAllAnimations(var0);
        }
        catch (Throwable var8)
        {
            initFailed = true;
            LOGGER.severe("Mod loading failed: " + var8);
            var8.printStackTrace();
        }
    }

    /** Right before a frame is drawn. */
    static void beforeFrame()
    {
        if (reloadPending)
        {
            reloadPending = false;
            registerAllAnimations(getMinecraftInstance());
        }

        for (int var0 = 0; var0 < frameListeners.size(); ++var0)
        {
            ((Runnable)frameListeners.get(var0)).run();
        }
    }

    /** Right after a frame is drawn (ModLoader.onTick): the tick hooks and the keys. */
    static void afterFrame()
    {
        Minecraft var0 = getMinecraftInstance();

        if (!hasInit || var0 == null)
        {
            return;
        }

        float var1 = partialTicks(var0);
        boolean var2 = var0.thePlayer != null && var0.thePlayer.worldObj != null;

        // ModLoader's clock is the world's time, which stands still at the menus; the total time also runs while
        // doDaylightCycle is off (1.6), so useClock hooks and keys still tick there.
        long var3 = var2 ? var0.thePlayer.worldObj.getTotalWorldTime() : 0L;
        boolean var5 = var3 != clock;
        updateConnection(var0);

        if (var2)
        {
            Iterator var6 = new ArrayList(inGameHooks.entrySet()).iterator();

            while (var6.hasNext())
            {
                Map.Entry var7 = (Map.Entry)var6.next();

                if ((var5 || !((Boolean)var7.getValue()).booleanValue()) && !((BaseMod)var7.getKey()).onTickInGame(var1, var0))
                {
                    inGameHooks.remove(var7.getKey());
                }
            }
        }

        if (var0.currentScreen != null)
        {
            Iterator var8 = new ArrayList(inGUIHooks.entrySet()).iterator();

            while (var8.hasNext())
            {
                Map.Entry var9 = (Map.Entry)var8.next();

                if ((var5 || !var2 || !((Boolean)var9.getValue()).booleanValue()) && !((BaseMod)var9.getKey()).onTickInGUI(var1, var0, var0.currentScreen))
                {
                    inGUIHooks.remove(var9.getKey());
                }
            }
        }

        // As in ModLoader: once a game tick in a world, a screen open or not.
        if (var5)
        {
            pollKeys();
        }

        clock = var3;
    }

    // Loading

    private static List findMods(Minecraft mc)
    {
        LinkedHashMap var1 = new LinkedHashMap();
        ClassLoader var2 = ModLoader.class.getClassLoader();
        File var3 = codeSource();

        if (var3 != null)
        {
            scan(var3, var1, var2);
        }

        File var4 = new File(mc.mcDataDir, "mods");
        File[] var5 = var4.listFiles();

        if (var5 != null)
        {
            ArrayList var6 = new ArrayList();
            java.util.Arrays.sort(var5);

            for (int var7 = 0; var7 < var5.length; ++var7)
            {
                String var8 = var5[var7].getName().toLowerCase();

                if (var5[var7].isDirectory() || var8.endsWith(".zip") || var8.endsWith(".jar"))
                {
                    var6.add(var5[var7]);
                }
            }

            if (!var6.isEmpty())
            {
                try
                {
                    URL[] var9 = new URL[var6.size()];

                    for (int var10 = 0; var10 < var9.length; ++var10)
                    {
                        var9[var10] = ((File)var6.get(var10)).toURI().toURL();
                    }

                    ClassLoader var11 = addToClassLoader(var2, var9);

                    for (int var12 = 0; var12 < var6.size(); ++var12)
                    {
                        scan((File)var6.get(var12), var1, var11);
                    }
                }
                catch (Exception var13)
                {
                    LOGGER.warning("Could not read " + var4 + ": " + var13);
                }
            }
        }

        return new ArrayList(var1.values());
    }

    /**
     * The class loader for the mods' files: the game's own with them added, as ModLoader did (URLClassLoader.addURL;
     * LaunchClassLoader.addURL under Forge), so a mod reaches the package-private members of the classes in
     * net.minecraft.src like any jar mod. If it can't be added to, a loader of their own on top of the game's.
     */
    private static ClassLoader addToClassLoader(ClassLoader loader, URL[] urls)
    {
        try
        {
            java.lang.reflect.Method var2 = null;

            for (Class var3 = loader.getClass(); var3 != null && var2 == null; var3 = var3.getSuperclass())
            {
                try
                {
                    var2 = var3.getDeclaredMethod("addURL", new Class[] {URL.class});
                }
                catch (NoSuchMethodException var6)
                {
                    ;
                }
            }

            if (var2 != null)
            {
                var2.setAccessible(true);

                for (int var4 = 0; var4 < urls.length; ++var4)
                {
                    var2.invoke(loader, new Object[] {urls[var4]});
                }

                return loader;
            }
        }
        catch (Throwable var7)
        {
            LOGGER.warning("Could not add the mods to the game's class loader (" + var7 + "); package-private access between them and the game fails");
        }

        return new URLClassLoader(urls, loader);
    }

    /** The jar or folder ModLoader was loaded from: the game jar Kirmod is installed into, or MCP's bin folder. */
    private static File codeSource()
    {
        try
        {
            URL var0 = ModLoader.class.getProtectionDomain().getCodeSource().getLocation();
            return new File(var0.toURI());
        }
        catch (Throwable var1)
        {
            return null;
        }
    }

    /** Adds every BaseMod named mod_* in file (a jar, zip or folder) to mods, by class name. */
    private static void scan(File file, Map mods, ClassLoader loader)
    {
        ArrayList var3 = new ArrayList();

        try
        {
            if (file.isDirectory())
            {
                scanFolder(file, "", var3);
            }
            else
            {
                ZipFile var4 = new ZipFile(file);

                try
                {
                    Enumeration var5 = var4.entries();

                    while (var5.hasMoreElements())
                    {
                        String var6 = ((ZipEntry)var5.nextElement()).getName();
                        String var7 = modClassName(var6);

                        if (var7 != null)
                        {
                            var3.add(var7);
                        }
                    }
                }
                finally
                {
                    var4.close();
                }
            }
        }
        catch (Exception var11)
        {
            LOGGER.warning("Could not read " + file + ": " + var11);
            return;
        }

        Collections.sort(var3);

        for (int var12 = 0; var12 < var3.size(); ++var12)
        {
            String var13 = (String)var3.get(var12);
            String var14 = var13.substring(var13.lastIndexOf('.') + 1);

            if (mods.containsKey(var14))
            {
                continue;
            }

            try
            {
                Class var15 = Class.forName(var13, true, loader);

                if (BaseMod.class.isAssignableFrom(var15) && !Modifier.isAbstract(var15.getModifiers()))
                {
                    mods.put(var14, var15.newInstance());
                }
            }
            catch (Throwable var16)
            {
                LOGGER.severe("Could not create " + var13 + " (" + file.getName() + "): " + var16);
                var16.printStackTrace();
            }
        }
    }

    private static void scanFolder(File folder, String prefix, List out)
    {
        File[] var3 = folder.listFiles();

        if (var3 == null)
        {
            return;
        }

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            if (var3[var4].isDirectory())
            {
                if (prefix.length() == 0 && var3[var4].getName().equals("net") || prefix.startsWith("net/"))
                {
                    scanFolder(var3[var4], prefix + var3[var4].getName() + "/", out);
                }
            }
            else
            {
                String var5 = modClassName(prefix + var3[var4].getName());

                if (var5 != null)
                {
                    out.add(var5);
                }
            }
        }
    }

    /** The class name of a mod_*.class entry at the root (reobfuscated) or in net/minecraft/src/ (MCP); else null. */
    private static String modClassName(String entry)
    {
        String var1 = entry.startsWith("net/minecraft/src/") ? entry.substring("net/minecraft/src/".length()) : entry;

        if (var1.startsWith("mod_") && var1.endsWith(".class") && var1.indexOf('/') < 0 && var1.indexOf('$') < 0)
        {
            return entry.substring(0, entry.length() - 6).replace('/', '.');
        }

        return null;
    }

    /** Orders mods by getPriorities(): "before:X" and "after:X" (also "required-"), X a mod's class name or "*". */
    private static void sortMods(List mods)
    {
        ArrayList var1 = new ArrayList(mods);
        mods.clear();
        HashMap var2 = new HashMap();

        for (int var3 = 0; var3 < var1.size(); ++var3)
        {
            var2.put(simpleName((BaseMod)var1.get(var3)), var1.get(var3));
        }

        // A mod goes in once every mod it must follow is in; "after:*" waits for the rest, "before:*" goes first.
        for (int var4 = 0; !var1.isEmpty() && var4 < 1000; ++var4)
        {
            boolean var5 = false;

            for (int var6 = 0; var6 < var1.size(); ++var6)
            {
                BaseMod var7 = (BaseMod)var1.get(var6);

                if (ready(var7, var1, var2))
                {
                    mods.add(var7);
                    var1.remove(var6);
                    var5 = true;
                    break;
                }
            }

            if (!var5)
            {
                // A cycle or a mod that is missing: load the rest as they are.
                mods.addAll(var1);
                var1.clear();
            }
        }

        mods.addAll(var1);
    }

    private static boolean ready(BaseMod mod, List waiting, Map byName)
    {
        String[] var3 = priorities(mod);

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            String var5 = var3[var4];
            int var6 = var5.indexOf(':');

            if (var6 < 0)
            {
                continue;
            }

            String var7 = var5.substring(0, var6).trim();
            String var8 = var5.substring(var6 + 1).trim();

            if (var7.endsWith("after"))
            {
                if (var8.equals("*"))
                {
                    for (int var9 = 0; var9 < waiting.size(); ++var9)
                    {
                        if (waiting.get(var9) != mod && !wantsAfterAll((BaseMod)waiting.get(var9)))
                        {
                            return false;
                        }
                    }
                }
                else if (waiting.contains(byName.get(var8)))
                {
                    return false;
                }
            }
        }

        // Anyone waiting that must come before this one?
        for (int var10 = 0; var10 < waiting.size(); ++var10)
        {
            BaseMod var11 = (BaseMod)waiting.get(var10);

            if (var11 != mod)
            {
                String[] var12 = priorities(var11);

                for (int var13 = 0; var13 < var12.length; ++var13)
                {
                    String var14 = var12[var13].trim();

                    if (var14.endsWith("before:" + simpleName(mod)) || var14.endsWith("before:*") && !wantsBeforeAll(mod))
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static boolean wantsAfterAll(BaseMod mod)
    {
        String[] var1 = priorities(mod);

        for (int var2 = 0; var2 < var1.length; ++var2)
        {
            if (var1[var2].trim().endsWith("after:*"))
            {
                return true;
            }
        }

        return false;
    }

    private static boolean wantsBeforeAll(BaseMod mod)
    {
        String[] var1 = priorities(mod);

        for (int var2 = 0; var2 < var1.length; ++var2)
        {
            if (var1[var2].trim().endsWith("before:*"))
            {
                return true;
            }
        }

        return false;
    }

    private static String[] priorities(BaseMod mod)
    {
        String var1;

        try
        {
            var1 = mod.getPriorities();
        }
        catch (Throwable var3)
        {
            var1 = null;
        }

        return var1 == null || var1.length() == 0 ? new String[0] : var1.split(";");
    }

    private static String simpleName(BaseMod mod)
    {
        String var1 = mod.getClass().getName();
        return var1.substring(var1.lastIndexOf('.') + 1);
    }

    // Renderers, keys, animations

    private static void addAllRenderers()
    {
        if (KirCompat.renderManager() == null || RENDER_MAP == null)
        {
            return;
        }

        try
        {
            Map var0 = (Map)RENDER_MAP.get(KirCompat.renderManager());
            Iterator var1 = modList.iterator();

            while (var1.hasNext())
            {
                BaseMod var2 = (BaseMod)var1.next();
                HashMap var3 = new HashMap();
                var2.addRenderer(var3);
                Iterator var4 = var3.entrySet().iterator();

                while (var4.hasNext())
                {
                    Map.Entry var5 = (Map.Entry)var4.next();
                    Render var6 = (Render)var5.getValue();
//#if MC < 1.8
                    var6.setRenderManager(RenderManager.instance);
//#endif
                    var0.put(var5.getKey(), var6);
                }
            }
        }
        catch (Throwable var7)
        {
            LOGGER.severe("Could not add the mods' renderers: " + var7);
            var7.printStackTrace();
        }
    }

    /** Puts every registered key that isn't there yet in the options, and reads their saved keys from options.txt. */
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
        Iterator var5 = keyList.values().iterator();

        while (var5.hasNext())
        {
            Iterator var6 = ((Map)var5.next()).keySet().iterator();

            while (var6.hasNext())
            {
                KeyBinding var7 = (KeyBinding)var6.next();

                if (!var1.contains(var7))
                {
                    var1.add(var7);
                    var4 = true;
                }
            }
        }

        if (var4)
        {
            var0.gameSettings.keyBindings = (KeyBinding[])var1.toArray(new KeyBinding[var1.size()]);
            var0.gameSettings.loadOptions();
        }
    }

    private static void pollKeys()
    {
        Iterator var1 = keyList.entrySet().iterator();

        while (var1.hasNext())
        {
            Map.Entry var2 = (Map.Entry)var1.next();
            Iterator var3 = ((Map)var2.getValue()).entrySet().iterator();

            while (var3.hasNext())
            {
                Map.Entry var4 = (Map.Entry)var3.next();
                KeyBinding var5 = (KeyBinding)var4.getKey();
                boolean[] var6 = (boolean[])var4.getValue();
                int var7 = ModLoaderCompat.keyCode(var5);
                boolean var8;

                try
                {
                    var8 = var7 < 0 ? Mouse.isButtonDown(var7 + 100) : var7 > 0 && Keyboard.isKeyDown(var7);
                }
                catch (Throwable var10)
                {
                    var8 = false;
                }

                boolean var9 = var6[1];
                var6[1] = var8;

                if (var8 && (!var9 || var6[0]))
                {
                    try
                    {
                        ((BaseMod)var2.getKey()).keyboardEvent(var5);
                    }
                    catch (Throwable var11)
                    {
                        LOGGER.severe(((BaseMod)var2.getKey()).getName() + ".keyboardEvent failed: " + var11);
                    }
                }
            }
        }
    }

    private static void registerAllAnimations(Minecraft mc)
    {
        Iterator var1 = modList.iterator();

        while (var1.hasNext())
        {
            BaseMod var2 = (BaseMod)var1.next();

            try
            {
                var2.registerAnimation(mc);
            }
            catch (Throwable var4)
            {
                LOGGER.severe(var2.getName() + ".registerAnimation failed: " + var4);
                var4.printStackTrace();
            }
        }
    }

    /** clientConnect when the player joins a world, clientDisconnect when they leave it. */
    private static void updateConnection(Minecraft mc)
    {
        Object var1 = mc.theWorld != null ? ModLoaderCompat.netHandler(mc) : null;

        if (var1 == connectedHandler)
        {
            return;
        }

        Iterator var2 = modList.iterator();

        while (var2.hasNext())
        {
            BaseMod var3 = (BaseMod)var2.next();

            try
            {
                if (connectedHandler != null)
                {
                    ModLoaderCompat.disconnect(var3, connectedHandler);
                }

                if (var1 != null)
                {
                    ModLoaderCompat.connect(var3, var1);
                }
            }
            catch (Throwable var5)
            {
                LOGGER.severe(var3.getName() + ": joining or leaving a world failed: " + var5);
            }
        }

        connectedHandler = var1;
    }

    private static float partialTicks(Minecraft mc)
    {
        try
        {
            return TIMER != null ? ((Timer)TIMER.get(mc)).renderPartialTicks : 1.0F;
        }
        catch (Throwable var2)
        {
            return 1.0F;
        }
    }
}
