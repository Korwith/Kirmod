package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.List;
import net.minecraft.client.Minecraft;
import paulscode.sound.SoundSystem;

/**
 * The game's sound system as Kirmod's music player (KirMusic) and the Music modules use it (Minecraft 1.6.4 copy):
 * SoundManager keeps one paulscode SoundSystem (its own field from 1.6) that plays the music on its "BgMusic" source
 * and records on "streaming", and counts down to the next song in ticksBeforeMusic. Its pools map each sound's name
 * to its files from 1.6.
 */
final class KirSound
{
    /** The sound system's source the background music plays on. */
    static final String MUSIC_SOURCE = "BgMusic";

    private static final Field SOUND_SYSTEM = KirUtil.findField(SoundManager.class, "sndSystem");
    private static final Field LOADED = KirUtil.findField(SoundManager.class, "loaded");
    private static final Field TICKS_BEFORE_MUSIC = KirUtil.findField(SoundManager.class, "ticksBeforeMusic");
    private static final Field MUSIC_POOL = KirUtil.findField(SoundManager.class, "soundPoolMusic");
    private static final Field RECORD_POOL = KirUtil.findField(SoundManager.class, "soundPoolStreaming");
    private static final Field POOL_ENTRIES = KirUtil.findField(SoundPool.class, "nameToSoundPoolEntriesMapping");

    private KirSound()
    {
    }

    /** Whether Kirmod can play music on the game's sound system. */
    static boolean isAvailable()
    {
        return SOUND_SYSTEM != null && LOADED != null && TICKS_BEFORE_MUSIC != null;
    }

    /** The game's sound system, or null while it isn't loaded (sound off, or still starting). */
    static SoundSystem soundSystem(Minecraft mc)
    {
        try
        {
            return mc.sndManager != null && LOADED.getBoolean(mc.sndManager) ? (SoundSystem)SOUND_SYSTEM.get(mc.sndManager) : null;
        }
        catch (Exception var2)
        {
            return null;
        }
    }

    /** Whether vanilla's music countdown can be read and set (Music Frequency without Kirmod's player). */
    static boolean hasMusicDelay()
    {
        return TICKS_BEFORE_MUSIC != null;
    }

    /** Ticks until vanilla starts its next song; -1 if unknown. */
    static int musicDelay(Minecraft mc)
    {
        return mc.sndManager != null ? KirUtil.getInt(TICKS_BEFORE_MUSIC, mc.sndManager, -1) : -1;
    }

    static void setMusicDelay(Minecraft mc, int ticks)
    {
        if (mc.sndManager != null)
        {
            KirUtil.setInt(TICKS_BEFORE_MUSIC, mc.sndManager, ticks);
        }
    }

    /** Whether a record plays (a jukebox), which keeps the music from starting. */
    static boolean recordPlaying(Minecraft mc, SoundSystem system)
    {
        return system.playing("streaming");
    }

    /** The music volume, 0 to 1. */
    static float musicVolume(Minecraft mc)
    {
        return mc.gameSettings.musicVolume;
    }

    /** The game's music: {file name ("newmusic/hal1.ogg"), URL} pairs. */
    static List music(Minecraft mc)
    {
        return entries(mc, MUSIC_POOL);
    }

    /** The game's records, the same way. */
    static List records(Minecraft mc)
    {
        return entries(mc, RECORD_POOL);
    }

    private static List entries(Minecraft mc, Field pool)
    {
        if (mc == null || mc.sndManager == null || pool == null || POOL_ENTRIES == null)
        {
            return Collections.EMPTY_LIST;
        }

        try
        {
            Object var2 = pool.get(mc.sndManager);
            Map var3 = var2 == null ? null : (Map)POOL_ENTRIES.get(var2);
            ArrayList var4 = new ArrayList();
            Iterator var5 = var3 != null ? var3.values().iterator() : Collections.EMPTY_LIST.iterator();

            while (var5.hasNext())
            {
                List var6 = (List)var5.next();

                for (int var7 = 0; var7 < var6.size(); ++var7)
                {
                    SoundPoolEntry var8 = (SoundPoolEntry)var6.get(var7);
                    var4.add(new Object[] {var8.getSoundName(), var8.getSoundUrl()});
                }
            }

            return var4;
        }
        catch (Exception var7)
        {
            return Collections.EMPTY_LIST;
        }
    }

    /** The Nether's music of the game's own: none before 1.7. */
    static List nether(Minecraft mc)
    {
        return Collections.EMPTY_LIST;
    }

    /** The End's music of the game's own: none before 1.7. */
    static List end(Minecraft mc)
    {
        return Collections.EMPTY_LIST;
    }
}
