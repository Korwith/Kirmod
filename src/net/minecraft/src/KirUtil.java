package net.minecraft.src;

import org.lwjgl.input.Keyboard;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Helpers shared by Kirmod modules: reflection that works both in MCP (deobfuscated names) and in a
 * release (obfuscated names, also with Forge), and swapping a vanilla block for a subclass at runtime.
 */
public class KirUtil
{
    /**
     * Finds a declared field by its MCP name: the name itself in MCP, the obfuscated name from KirNames
     * (generated per Minecraft version by ci/layout.py) in a release. Returns null (and logs) if neither
     * exists, so the caller can turn its feature off instead of crashing. Pass the name as a string literal:
     * ci/layout.py checks every one against the version's mappings and fails the build if it is unknown.
     */
    public static Field findField(Class owner, String name)
    {
        String[] var2 = fieldNames(owner, name);

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            try
            {
                Field var4 = owner.getDeclaredField(var2[var3]);
                var4.setAccessible(true);
                return var4;
            }
            catch (NoSuchFieldException var5)
            {
                ;
            }
        }

        log("Field " + owner.getName() + "." + name + " not found", (Throwable)null);
        return null;
    }

    /** Like findField, for a method with the given parameter types (none by default). */
    public static Method findMethod(Class owner, String name, Class ... params)
    {
        String[] var3 = methodNames(owner, name);

        for (int var4 = 0; var4 < var3.length; ++var4)
        {
            try
            {
                Method var5 = owner.getDeclaredMethod(var3[var4], params);
                var5.setAccessible(true);
                return var5;
            }
            catch (NoSuchMethodException var6)
            {
                ;
            }
        }

        log("Method " + owner.getName() + "." + name + " not found", (Throwable)null);
        return null;
    }

    /**
     * The names a field may have at runtime: the name asked for, then what KirNames lists for it (the
     * obfuscated name, and the member's other MCP name in this version, for a deobfuscated MCP run).
     */
    public static String[] fieldNames(Class owner, String name)
    {
        return names(fieldTable(), owner, name);
    }

    /** Like fieldNames, for a method; overloads may add more than one obfuscated name. */
    public static String[] methodNames(Class owner, String name)
    {
        return names(methodTable(), owner, name);
    }

    private static Map classTable;
    private static Map fieldTable;
    private static Map methodTable;

    private static String[] names(Map table, Class owner, String name)
    {
        String var3 = mcpClassName(owner);
        String var4 = var3 != null ? (String)table.get(var3 + "." + name) : null;

        if (var4 == null)
        {
            return new String[] {name};
        }

        String[] var5 = var4.split(" ");
        String[] var6 = new String[var5.length + 1];
        var6[0] = name;
        System.arraycopy(var5, 0, var6, 1, var5.length);
        return var6;
    }

    /** The MCP name of a vanilla class (without package), in MCP and in a release; null for other classes. */
    public static String mcpClassName(Class owner)
    {
        String var1 = owner.getName();

        if (var1.startsWith("net.minecraft."))
        {
            return var1.substring(var1.lastIndexOf('.') + 1);
        }

        if (classTable == null)
        {
            classTable = table(KirNames.CLASSES);
        }

        return (String)classTable.get(var1);
    }

    private static Map fieldTable()
    {
        if (fieldTable == null)
        {
            fieldTable = table(KirNames.FIELDS);
        }

        return fieldTable;
    }

    private static Map methodTable()
    {
        if (methodTable == null)
        {
            methodTable = table(KirNames.METHODS);
        }

        return methodTable;
    }

    private static Map table(String[] pairs)
    {
        HashMap var1 = new HashMap();

        for (int var2 = 0; var2 + 1 < pairs.length; var2 += 2)
        {
            var1.put(pairs[var2], pairs[var2 + 1]);
        }

        return var1;
    }

    /**
     * Copies every instance field declared by from's class and its superclasses into to, which must be
     * an instance of the same class or a subclass. Used to swap a vanilla object for a Kirmod subclass
     * without losing its state (or fields Forge and other mods added).
     */
    public static void copyFields(Object from, Object to) throws IllegalAccessException
    {
        for (Class var2 = from.getClass(); var2 != Object.class; var2 = var2.getSuperclass())
        {
            Field[] var3 = var2.getDeclaredFields();

            for (int var4 = 0; var4 < var3.length; ++var4)
            {
                if (!Modifier.isStatic(var3[var4].getModifiers()))
                {
                    var3[var4].setAccessible(true);
                    var3[var4].set(to, var3[var4].get(from));
                }
            }
        }
    }

    /** Whether a shift key is held (GuiScreen.isShiftKeyDown, which Minecraft has from 1.2). */
    public static boolean shiftDown()
    {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    /** Whether a control key (command on macOS) is held, as GuiScreen.isCtrlKeyDown says from 1.2. */
    public static boolean ctrlDown()
    {
        boolean var0 = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
        return KirCompat.isMac() ? var0 || Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA) : var0;
    }

    public static void log(String message, Throwable error)
    {
        System.out.println("[Kirmod] " + message + (error != null ? ": " + error : ""));
    }

    /**
     * An image from the selected texture pack (falling back to the default pack, as packs do), like
     * ModLoader.loadImage. Use this instead of ModLoader's: under Forge 1.5.2, FML's ModLoader.loadImage goes to
     * TextureFXManager.loadImageFromTexturePack, whose Minecraft is never set, so it always throws a
     * NullPointerException. path is a texture's path from before 1.6 ("/gui/gui.png"); KirCompat.texturePath gives the
     * version's own.
     */
    public static BufferedImage loadImage(String path) throws Exception
    {
        InputStream var2 = KirCompat.packResource(ModLoader.getMinecraftInstance(), path);

        if (var2 == null)
        {
            throw new Exception("Image not found: " + path);
        }

        try
        {
            BufferedImage var3 = javax.imageio.ImageIO.read(var2);

            if (var3 == null)
            {
                throw new Exception("Image not readable: " + path);
            }

            return var3;
        }
        finally
        {
            var2.close();
        }
    }

    /** Lowercase with everything but letters and digits removed, for forgiving name matching. */
    public static String normalize(String s)
    {
        return s.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    /** Rebuilds the world's chunk meshes, e.g. after a change to how blocks look. */
    public static void reloadRenderers()
    {
        Minecraft var0 = ModLoader.getMinecraftInstance();

        if (var0 != null && var0.theWorld != null && var0.renderGlobal != null)
        {
            var0.renderGlobal.loadRenderers();
        }
    }

    /**
     * Frees a block ID so a replacement block can be constructed in its slot. Use it as the argument of
     * the replacement's super constructor, which would otherwise refuse an occupied slot:
     * super(KirUtil.constructSlot(id), ...).
     */
    public static int constructSlot(int id)
    {
        return KirCompat.freeBlockSlot(id);
    }

    /**
     * Frees an item ID so a replacement item can be constructed in its slot without vanilla's
     * "CONFLICT @" warning: super(KirUtil.constructItemSlot(KirCompat.itemID(original) - 256), ...).
     */
    public static int constructItemSlot(int id)
    {
        return KirCompat.freeItemSlot(id);
    }

    /**
     * Finishes swapping in a replacement item, like replaceBlock: copies every field of the original
     * (icon, name, durability, and anything Forge or other mods added) and points the static Item field
     * at the replacement. If the original was already replaced by another mod it is put back untouched
     * and false is returned.
     */
    public static boolean replaceItem(Item original, Item replacement) throws IllegalAccessException
    {
        int var4 = KirCompat.itemID(original);

        if (!original.getClass().isAssignableFrom(replacement.getClass()))
        {
            KirCompat.putItem(original, original);
            log("Item " + var4 + " is already changed by another mod (" + original.getClass().getName() + "), leaving it alone", (Throwable)null);
            return false;
        }

        copyFields(original, replacement);
        KirCompat.putItem(original, replacement);
        setStaticFieldHolding(KirCompat.itemFieldsClass(), original, replacement);
        return true;
    }

    /** Sets a static (even final) field, found by its MCP name like findField; logs and returns false if it can't. */
    public static boolean setStaticField(Class owner, Object value, String name)
    {
        try
        {
            Field var3 = findField(owner, name);

            if (var3 == null)
            {
                return false;
            }

            setStatic(var3, value);
            return true;
        }
        catch (Exception var4)
        {
            log("Could not update " + owner.getName() + "." + name, var4);
            return false;
        }
    }

    /**
     * Points the static field of owner that holds original (Block.chest, Item.bowlEmpty...) at
     * replacement. Finds the field by its value, so it needs no name and works in every version.
     */
    public static boolean setStaticFieldHolding(Class owner, Object original, Object replacement)
    {
        try
        {
            Field[] var3 = owner.getDeclaredFields();

            for (int var4 = 0; var4 < var3.length; ++var4)
            {
                if (Modifier.isStatic(var3[var4].getModifiers()) && !var3[var4].getType().isPrimitive())
                {
                    var3[var4].setAccessible(true);

                    if (var3[var4].get((Object)null) == original)
                    {
                        setStatic(var3[var4], replacement);
                        return true;
                    }
                }
            }

            log("No static field of " + owner.getName() + " holds " + original, (Throwable)null);
        }
        catch (Exception var5)
        {
            // Not fatal: the game uses the item and block tables, the static field is a shortcut.
            log("Could not update the static field of " + owner.getName() + " holding " + original, var5);
        }

        return false;
    }

    private static void setStatic(Field field, Object value) throws Exception
    {
        field.setAccessible(true);

        if (!Modifier.isFinal(field.getModifiers()) || field.getType().isPrimitive())
        {
            if (Modifier.isFinal(field.getModifiers()))
            {
                Field var2 = Field.class.getDeclaredField("modifiers");
                var2.setAccessible(true);
                var2.setInt(field, field.getModifiers() & ~Modifier.FINAL);
            }

            field.set((Object)null, value);
            return;
        }

        // A static final field: Field.set refuses it once the field has been read through reflection (as
        // setStaticFieldHolding does to find it), because the read caches a read-only accessor that clearing FINAL
        // afterwards doesn't replace. Unsafe writes the field itself. Looked up by reflection, so nothing links
        // against sun.misc at compile time.
        Class var3 = Class.forName("sun.misc.Unsafe");
        Field var4 = var3.getDeclaredField("theUnsafe");
        var4.setAccessible(true);
        Object var5 = var4.get((Object)null);
        Object var6 = var3.getMethod("staticFieldBase", new Class[] {Field.class}).invoke(var5, new Object[] {field});
        Object var7 = var3.getMethod("staticFieldOffset", new Class[] {Field.class}).invoke(var5, new Object[] {field});
        var3.getMethod("putObjectVolatile", new Class[] {Object.class, Long.TYPE, Object.class}).invoke(var5, new Object[] {var6, var7, value});
    }

    /** Reads an int field found with findField, or returns fallback. */
    public static int getInt(Field field, Object owner, int fallback)
    {
        try
        {
            return field != null ? field.getInt(owner) : fallback;
        }
        catch (IllegalAccessException var4)
        {
            return fallback;
        }
    }

    /** Reads a boolean field found with findField, or returns fallback. */
    public static boolean getBoolean(Field field, Object owner, boolean fallback)
    {
        try
        {
            return field != null ? field.getBoolean(owner) : fallback;
        }
        catch (IllegalAccessException var4)
        {
            return fallback;
        }
    }

    /** Writes an instance field found with findField, final or not (a final instance field can be set once it is accessible). */
    public static void setFinalField(Field field, Object owner, Object value) throws IllegalAccessException
    {
        field.setAccessible(true);
        field.set(owner, value);
    }

    /** Reads a float field found with findField, or returns fallback. */
    public static float getFloat(Field field, Object owner, float fallback)
    {
        try
        {
            return field != null ? field.getFloat(owner) : fallback;
        }
        catch (IllegalAccessException var4)
        {
            return fallback;
        }
    }

    /** Writes a float field found with findField; does nothing if it is missing. */
    public static void setFloat(Field field, Object owner, float value)
    {
        try
        {
            if (field != null)
            {
                field.setFloat(owner, value);
            }
        }
        catch (IllegalAccessException var4)
        {
            ;
        }
    }

    /** Writes an int field found with findField; does nothing if it is missing. */
    public static void setInt(Field field, Object owner, int value)
    {
        try
        {
            if (field != null)
            {
                field.setInt(owner, value);
            }
        }
        catch (IllegalAccessException var4)
        {
            ;
        }
    }

    /**
     * Finishes swapping in a replacement block: copies every field of the original block (hardness,
     * sound, name, light, and anything Forge or other mods added) and points the static Block field at
     * the replacement. If the original was already replaced by another mod it is put back untouched and
     * false is returned. From 1.8 the replacement keeps its own block states (their block is the replacement),
     * which KirCompat.putBlock gives the original's ids.
     *
     */
    public static boolean replaceBlock(Block original, Block replacement) throws IllegalAccessException
    {
        int var4 = KirCompat.blockId(original);

        if (!original.getClass().isAssignableFrom(replacement.getClass()))
        {
            KirCompat.putBlock(original, original);
            log("Block " + var4 + " is already changed by another mod (" + original.getClass().getName() + "), leaving it alone", (Throwable)null);
            return false;
        }

//#if MC < 1.8
        copyFields(original, replacement);
//#else
        BlockState var5 = replacement.getBlockState();
        IBlockState var6 = replacement.getDefaultState();
        copyFields(original, replacement);
        setFinalField(findField(Block.class, "blockState"), replacement, var5);
        setFinalField(findField(Block.class, "defaultBlockState"), replacement, var6);
//#endif
        KirCompat.putBlock(original, replacement);

        // Not fatal if it fails: the world uses the block table, the static field is only a shortcut.
        setStaticFieldHolding(KirCompat.blockFieldsClass(), original, replacement);

        return true;
    }

    /* ---------------------------------------------------------------- Plugins built for Kirmod before 1.40 */

    /*
     * The reflection helpers as plugins compiled against Kirmod up to 1.39 (main) call them: a list of candidate
     * names (the MCP name, then the obfuscated one) instead of one MCP name looked up in KirNames. Kirmod Extras 1.4
     * and Kirmod SEUS 1.2 still call these, and the JVM finds a method by its exact signature, so without them those
     * plugins stop the game at startup (NoSuchMethodError). Declared with String[] rather than String...: the same
     * signature for the JVM, but Kirmod's own calls with one name can't be mistaken for them. New code: findField,
     * findMethod, replaceBlock and replaceItem above.
     */

    /** Up to 1.39: the first of names that owner declares, or null (logged). */
    public static Field findField(Class owner, String[] names)
    {
        for (int var2 = 0; var2 < names.length; ++var2)
        {
            try
            {
                Field var3 = owner.getDeclaredField(names[var2]);
                var3.setAccessible(true);
                return var3;
            }
            catch (NoSuchFieldException var4)
            {
                ;
            }
        }

        log("Field " + owner.getName() + "." + (names.length > 0 ? names[0] : "?") + " not found", (Throwable)null);
        return null;
    }

    /** Up to 1.39: the first of names that owner declares as a method without parameters, or null (logged). */
    public static Method findMethod(Class owner, String[] names)
    {
        for (int var2 = 0; var2 < names.length; ++var2)
        {
            try
            {
                Method var3 = owner.getDeclaredMethod(names[var2], new Class[0]);
                var3.setAccessible(true);
                return var3;
            }
            catch (NoSuchMethodException var4)
            {
                ;
            }
        }

        log("Method " + owner.getName() + "." + (names.length > 0 ? names[0] : "?") + " not found", (Throwable)null);
        return null;
    }

    /** Up to 1.39, with the Block field's names: replaceBlock(original, replacement), which finds the field itself. */
    public static boolean replaceBlock(Block original, Block replacement, String mcpName, String obfName) throws IllegalAccessException
    {
        return replaceBlock(original, replacement);
    }

    /** Up to 1.39, with the Item field's names: replaceItem(original, replacement), which finds the field itself. */
    public static boolean replaceItem(Item original, Item replacement, String mcpName, String obfName) throws IllegalAccessException
    {
        return replaceItem(original, replacement);
    }

    /**
     * Opens a web page in the system's browser (1.41, the Plugins tab's GitHub and Modrinth buttons): the platform's own
     * opener first (open, rundll32's URL handler, xdg-open), then java.awt.Desktop, then LWJGL's Sys.openURL. Only
     * http and https links.
     */
    public static void openUrl(String url)
    {
        if (url == null || !(url.startsWith("https://") || url.startsWith("http://")))
        {
            return;
        }

        try
        {
            if (KirCompat.isMac())
            {
                Runtime.getRuntime().exec(new String[] {"/usr/bin/open", url});
            }
            else if (KirCompat.isWindows())
            {
                Runtime.getRuntime().exec(new String[] {"rundll32", "url.dll,FileProtocolHandler", url});
            }
            else
            {
                Runtime.getRuntime().exec(new String[] {"xdg-open", url});
            }

            return;
        }
        catch (Throwable var4)
        {
            log("Could not open " + url + " with the system's opener", var4);
        }

        try
        {
            Class var1 = Class.forName("java.awt.Desktop");
            Object var2 = var1.getMethod("getDesktop", new Class[0]).invoke((Object)null, new Object[0]);
            var1.getMethod("browse", new Class[] {java.net.URI.class}).invoke(var2, new Object[] {new java.net.URI(url)});
            return;
        }
        catch (Throwable var3)
        {
            ;
        }

        try
        {
            org.lwjgl.Sys.openURL(url);
        }
        catch (Throwable var5)
        {
            log("Could not open " + url, var5);
        }
    }
}
