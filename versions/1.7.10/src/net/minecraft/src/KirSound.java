package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import paulscode.sound.SoundSystem;

/**
 * The game's sound system as Kirmod's music player (KirMusic) and the Music modules use it (Minecraft 1.7.10 copy).
 *
 * From 1.7 SoundHandler's SoundManager owns the paulscode SoundSystem, every sound is an event of the sound registry
 * (sounds.json: music.game, records.cat...) with files of the resource packs, and MusicTicker counts down to the next
 * song and plays it as an ISound of the MUSIC category. Kirmod holds that countdown (and stops a song it already
 * started), and plays its songs on a "BgMusic" source of its own on the same SoundSystem, at the music volume times
 * the master volume. A record plays as an ISound of the RECORDS category, kept by RenderGlobal by its jukebox.
 */
final class KirSound
{
    /** The sound system's source Kirmod's music plays on. */
    static final String MUSIC_SOURCE = "BgMusic";

    private static final Field SOUND_MANAGER = KirUtil.findField(SoundHandler.class, "field_147694_f");
    private static final Field SOUND_SYSTEM = KirUtil.findField(SoundManager.class, "field_148620_e");
    private static final Field LOADED = KirUtil.findField(SoundManager.class, "field_148617_f");
    private static final Field MUSIC_TICKER = KirUtil.findField(Minecraft.class, "mcMusicTicker");
    private static final Field TICKER_MUSIC = KirUtil.findField(MusicTicker.class, "field_147678_c");
    private static final Field TICKER_DELAY = KirUtil.findField(MusicTicker.class, "field_147676_d");
    private static final Field EVENT_SOUNDS = KirUtil.findField(SoundEventAccessorComposite.class, "field_148736_a");
    private static final Field RECORDS = KirUtil.findField(RenderGlobal.class, "mapSoundPositions");

    /** SoundManager.getURLForSoundResource: a URL the SoundSystem reads a resource pack's sound file from. */
    private static final Method SOUND_URL = KirUtil.findMethod(SoundManager.class, "func_148612_a", new Class[] {ResourceLocation.class});

    /** The volume Kirmod's source was last set to, to follow the sliders. */
    private static float sourceVolume = -1.0F;

    private KirSound()
    {
    }

    static boolean isAvailable()
    {
        return SOUND_MANAGER != null && SOUND_SYSTEM != null && LOADED != null && MUSIC_TICKER != null && TICKER_DELAY != null && SOUND_URL != null && EVENT_SOUNDS != null;
    }

    private static Object soundManager(Minecraft mc) throws IllegalAccessException
    {
        return mc.getSoundHandler() != null ? SOUND_MANAGER.get(mc.getSoundHandler()) : null;
    }

    static SoundSystem soundSystem(Minecraft mc)
    {
        try
        {
            Object var1 = soundManager(mc);
            return var1 != null && LOADED.getBoolean(var1) ? (SoundSystem)SOUND_SYSTEM.get(var1) : null;
        }
        catch (Exception var2)
        {
            return null;
        }
    }

    static boolean hasMusicDelay()
    {
        return MUSIC_TICKER != null && TICKER_DELAY != null;
    }

    private static Object ticker(Minecraft mc)
    {
        try
        {
            return MUSIC_TICKER.get(mc);
        }
        catch (Exception var2)
        {
            return null;
        }
    }

    /** Ticks until vanilla starts its next song (MusicTicker); -1 if unknown. */
    static int musicDelay(Minecraft mc)
    {
        Object var1 = ticker(mc);
        return var1 != null ? KirUtil.getInt(TICKER_DELAY, var1, -1) : -1;
    }

    /**
     * Sets vanilla's countdown. Kirmod's player sets it far off every frame: then a song vanilla already started is
     * stopped too, and Kirmod's own source follows the volume sliders.
     */
    static void setMusicDelay(Minecraft mc, int ticks)
    {
        Object var2 = ticker(mc);

        if (var2 == null)
        {
            return;
        }

        KirUtil.setInt(TICKER_DELAY, var2, ticks);

        if (ticks < 1000000)
        {
            return;
        }

        try
        {
            ISound var3 = TICKER_MUSIC != null ? (ISound)TICKER_MUSIC.get(var2) : null;

            if (var3 != null)
            {
                mc.getSoundHandler().func_147683_b(var3);
                TICKER_MUSIC.set(var2, (Object)null);
            }
        }
        catch (Exception var5)
        {
            ;
        }

        SoundSystem var6 = soundSystem(mc);
        float var4 = musicVolume(mc);

        if (var6 != null && var4 != sourceVolume && var6.playing(MUSIC_SOURCE))
        {
            sourceVolume = var4;
            var6.setVolume(MUSIC_SOURCE, var4);
        }
    }

    /** Whether a record plays (a jukebox), which keeps the music from starting. */
    static boolean recordPlaying(Minecraft mc, SoundSystem system)
    {
        try
        {
            if (RECORDS == null || mc.renderGlobal == null)
            {
                return false;
            }

            Object[] var2 = ((java.util.Map)RECORDS.get(mc.renderGlobal)).values().toArray();

            for (int var3 = 0; var3 < var2.length; ++var3)
            {
                if (var2[var3] != null && mc.getSoundHandler().func_147692_c((ISound)var2[var3]))
                {
                    return true;
                }
            }
        }
        catch (Exception var4)
        {
            ;
        }

        return false;
    }

    /** The music volume, 0 to 1: the Music slider times the Master one from 1.7. */
    static float musicVolume(Minecraft mc)
    {
        return mc.gameSettings.getSoundLevel(SoundCategory.MUSIC) * mc.gameSettings.getSoundLevel(SoundCategory.MASTER);
    }

    /** The game's music: {file name ("sounds/music/game/calm1.ogg"), URL} pairs (the game's, creative mode's and the menu's). */
    static List music(Minecraft mc)
    {
        return entries(mc, new String[] {"music.game", "music.game.creative", "music.menu"});
    }

    /** The game's records. */
    static List records(Minecraft mc)
    {
        return entries(mc, new String[] {"records.13", "records.cat", "records.blocks", "records.chirp", "records.far", "records.mall", "records.mellohi", "records.stal", "records.strad", "records.ward", "records.11", "records.wait"});
    }

    /** The Nether's music, from 1.7 the game's own. */
    static List nether(Minecraft mc)
    {
        return entries(mc, new String[] {"music.game.nether"});
    }

    /** The End's music (the dragon fight's and the end's, and the credits'). */
    static List end(Minecraft mc)
    {
        return entries(mc, new String[] {"music.game.end", "music.game.end.dragon", "music.game.end.credits"});
    }

    private static List entries(Minecraft mc, String[] events)
    {
        if (mc == null || mc.getSoundHandler() == null || !isAvailable())
        {
            return Collections.EMPTY_LIST;
        }

        ArrayList var2 = new ArrayList();
        ArrayList var3 = new ArrayList();

        for (int var4 = 0; var4 < events.length; ++var4)
        {
            SoundEventAccessorComposite var5 = mc.getSoundHandler().func_147680_a(new ResourceLocation(events[var4]));

            if (var5 != null)
            {
                collect(var5, var2, var3);
            }
        }

        return var2;
    }

    private static void collect(SoundEventAccessorComposite event, List out, List seen)
    {
        try
        {
            List var3 = (List)EVENT_SOUNDS.get(event);

            for (int var4 = 0; var4 < var3.size(); ++var4)
            {
                Object var5 = var3.get(var4);

                if (var5 instanceof SoundEventAccessorComposite)
                {
                    collect((SoundEventAccessorComposite)var5, out, seen);
                }
                else if (var5 instanceof SoundEventAccessor)
                {
                    ResourceLocation var6 = ((SoundEventAccessor)var5).func_148720_g().func_148652_a();

                    if (!seen.contains(var6.toString()))
                    {
                        seen.add(var6.toString());
                        out.add(new Object[] {var6.getResourcePath(), (URL)SOUND_URL.invoke((Object)null, new Object[] {var6})});
                    }
                }
            }
        }
        catch (Exception var7)
        {
            KirUtil.log("Could not read the game's music", var7);
        }
    }
}
