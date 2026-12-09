package net.minecraft.src;

/**
 * The terrain.png sprites ModLoader has left for mods (Minecraft 1.3.2 and 1.4.7). ModLoader stops the game when
 * a mod asks for one more than it has, and 1.4.7 has only 19 free (1.3.2: 32), fewer than all of Kirmod's Legacy
 * tiles. So each module asks whether all the sprites it needs are left before it takes any, and is unavailable
 * if they aren't.
 */
public class KirTerrainSprites
{
    private static java.lang.reflect.Field fieldLeft;
    private static boolean looked;

    /** Whether ModLoader still has count terrain sprites (true if it can't tell: it then decides itself). */
    public static boolean has(int count, String what)
    {
        int var2 = left();

        if (var2 >= count)
        {
            return true;
        }

        KirUtil.log(what + " needs " + count + " terrain.png sprites and ModLoader has " + var2 + " left, so it is unavailable", (Throwable)null);
        return false;
    }

    private static int left()
    {
        if (!looked)
        {
            looked = true;

            try
            {
                // ModLoader isn't obfuscated, so its own name is the one in the game.
                fieldLeft = ModLoader.class.getDeclaredField("terrainSpritesLeft");
                fieldLeft.setAccessible(true);
            }
            catch (Exception var2)
            {
                fieldLeft = null;
            }
        }

        try
        {
            return fieldLeft != null ? fieldLeft.getInt((Object)null) : Integer.MAX_VALUE;
        }
        catch (Exception var1)
        {
            return Integer.MAX_VALUE;
        }
    }
}
