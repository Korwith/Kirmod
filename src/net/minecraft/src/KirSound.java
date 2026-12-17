package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import paulscode.sound.SoundSystem;
//#if MC == 1.6.4
import java.util.Iterator;
import java.util.Map;
//#endif
//#if MC >= 1.7
import java.lang.reflect.Method;
import java.net.URL;
//#endif

/**
 * The game's sound system as Kirmod's music player (KirMusic) and the Music modules use it.
 *
 * Up to 1.6 SoundManager keeps one paulscode SoundSystem (a static field until 1.6, its own field in 1.6) that plays the
 * music on its "BgMusic" source and records on "streaming", and counts down to the next song in ticksBeforeMusic; from
 * 1.6 its pools map each sound's name to its files.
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

//#if MC < 1.7
    private static final Field SOUND_SYSTEM = KirUtil.findField(SoundManager.class, "sndSystem");
    private static final Field LOADED = KirUtil.findField(SoundManager.class, "loaded");
    private static final Field TICKS_BEFORE_MUSIC = KirUtil.findField(SoundManager.class, "ticksBeforeMusic");
    private static final Field MUSIC_POOL = KirUtil.findField(SoundManager.class, "soundPoolMusic");
    private static final Field RECORD_POOL = KirUtil.findField(SoundManager.class, "soundPoolStreaming");
//#endif
//#if MC < 1.6
    private static final Field POOL_ENTRIES = KirUtil.findField(SoundPool.class, "allSoundPoolEntries");
//#elif MC < 1.7
    private static final Field POOL_ENTRIES = KirUtil.findField(SoundPool.class, "nameToSoundPoolEntriesMapping");
//#else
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
//#endif

    private KirSound()
    {
    }

    /** Whether Kirmod can play music on the game's sound system. */
    static boolean isAvailable()
    {
//#if MC < 1.7
        return SOUND_SYSTEM != null && LOADED != null && TICKS_BEFORE_MUSIC != null;
//#else
        return SOUND_MANAGER != null && SOUND_SYSTEM != null && LOADED != null && MUSIC_TICKER != null && TICKER_DELAY != null && SOUND_URL != null && EVENT_SOUNDS != null;
//#endif
    }

//#if MC < 1.7
    /** The game's sound system, or null while it isn't loaded (sound off, or still starting). */
//#else
    private static Object soundManager(Minecraft mc) throws IllegalAccessException
    {
        return mc.getSoundHandler() != null ? SOUND_MANAGER.get(mc.getSoundHandler()) : null;
    }

//#endif
    static SoundSystem soundSystem(Minecraft mc)
    {
        try
        {
//#if MC < 1.6
            return mc.sndManager != null && LOADED.getBoolean((Object)null) ? (SoundSystem)SOUND_SYSTEM.get((Object)null) : null;
//#elif MC < 1.7
            return mc.sndManager != null && LOADED.getBoolean(mc.sndManager) ? (SoundSystem)SOUND_SYSTEM.get(mc.sndManager) : null;
//#else
            Object var1 = soundManager(mc);
            return var1 != null && LOADED.getBoolean(var1) ? (SoundSystem)SOUND_SYSTEM.get(var1) : null;
//#endif
        }
        catch (Exception var2)
        {
            return null;
        }
    }

    /** Whether vanilla's music countdown can be read and set (Music Frequency without Kirmod's player). */
    static boolean hasMusicDelay()
    {
//#if MC < 1.7
        return TICKS_BEFORE_MUSIC != null;
//#else
        return MUSIC_TICKER != null && TICKER_DELAY != null;
//#endif
    }

//#if MC < 1.7
    /** Ticks until vanilla starts its next song; -1 if unknown. */
//#else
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
//#endif
    static int musicDelay(Minecraft mc)
    {
//#if MC < 1.7
        return mc.sndManager != null ? KirUtil.getInt(TICKS_BEFORE_MUSIC, mc.sndManager, -1) : -1;
//#else
        Object var1 = ticker(mc);
        return var1 != null ? KirUtil.getInt(TICKER_DELAY, var1, -1) : -1;
//#endif
    }

//#if MC >= 1.7
    /**
     * Sets vanilla's countdown. Kirmod's player sets it far off every frame: then a song vanilla already started is
     * stopped too, and Kirmod's own source follows the volume sliders.
     */
//#endif
    static void setMusicDelay(Minecraft mc, int ticks)
    {
//#if MC < 1.7
        if (mc.sndManager != null)
//#else
        Object var2 = ticker(mc);

        if (var2 == null)
//#endif
        {
//#if MC < 1.7
            KirUtil.setInt(TICKS_BEFORE_MUSIC, mc.sndManager, ticks);
//#else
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
//#if MC < 1.8
                mc.getSoundHandler().func_147683_b(var3);
//#else
                mc.getSoundHandler().stopSound(var3);
//#endif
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
//#endif
        }
    }

    /** Whether a record plays (a jukebox), which keeps the music from starting. */
    static boolean recordPlaying(Minecraft mc, SoundSystem system)
    {
//#if MC < 1.7
        return system.playing("streaming");
//#else
        try
        {
            if (RECORDS == null || mc.renderGlobal == null)
            {
                return false;
            }

            Object[] var2 = ((java.util.Map)RECORDS.get(mc.renderGlobal)).values().toArray();

            for (int var3 = 0; var3 < var2.length; ++var3)
            {
//#if MC < 1.8
                if (var2[var3] != null && mc.getSoundHandler().func_147692_c((ISound)var2[var3]))
//#else
                if (var2[var3] != null && mc.getSoundHandler().isSoundPlaying((ISound)var2[var3]))
//#endif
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
//#endif
    }

//#if MC < 1.7
    /** The music volume, 0 to 1. */
//#else
    /** The music volume, 0 to 1: the Music slider times the Master one from 1.7. */
//#endif
    static float musicVolume(Minecraft mc)
    {
//#if MC < 1.7
        return mc.gameSettings.musicVolume;
//#else
        return mc.gameSettings.getSoundLevel(SoundCategory.MUSIC) * mc.gameSettings.getSoundLevel(SoundCategory.MASTER);
//#endif
    }

    /** The game's music: {file name ("sounds/music/game/calm1.ogg"), URL} pairs (the game's, creative mode's and the menu's). */
    static List music(Minecraft mc)
    {
//#if MC < 1.7
        return entries(mc, MUSIC_POOL);
//#else
        return entries(mc, new String[] {"music.game", "music.game.creative", "music.menu"});
//#endif
    }

    /** The game's records. */
    static List records(Minecraft mc)
    {
//#if MC < 1.7
        return entries(mc, RECORD_POOL);
//#else
        return entries(mc, new String[] {"records.13", "records.cat", "records.blocks", "records.chirp", "records.far", "records.mall", "records.mellohi", "records.stal", "records.strad", "records.ward", "records.11", "records.wait"});
//#endif
    }

//#if MC < 1.7
    private static List entries(Minecraft mc, Field pool)
//#else
    /** The Nether's music, from 1.7 the game's own. */
    static List nether(Minecraft mc)
//#endif
    {
//#if MC < 1.7
        if (mc == null || mc.sndManager == null || pool == null || POOL_ENTRIES == null)
//#else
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
//#endif
        {
            return Collections.EMPTY_LIST;
        }

//#if MC >= 1.7
        ArrayList var2 = new ArrayList();
        ArrayList var3 = new ArrayList();

        for (int var4 = 0; var4 < events.length; ++var4)
        {
//#if MC < 1.8
            SoundEventAccessorComposite var5 = mc.getSoundHandler().func_147680_a(new ResourceLocation(events[var4]));
//#else
            SoundEventAccessorComposite var5 = mc.getSoundHandler().getSound(new ResourceLocation(events[var4]));
//#endif

            if (var5 != null)
            {
                collect(var5, var2, var3);
            }
        }

        return var2;
    }

    private static void collect(SoundEventAccessorComposite event, List out, List seen)
    {
//#endif
        try
        {
//#if MC < 1.7
            Object var2 = pool.get(mc.sndManager);
//#endif
//#if MC < 1.6
            List var3 = var2 == null ? null : (List)POOL_ENTRIES.get(var2);
//#elif MC < 1.7
            Map var3 = var2 == null ? null : (Map)POOL_ENTRIES.get(var2);
//#endif
//#if MC < 1.7
            ArrayList var4 = new ArrayList();
//#endif
//#if MC == 1.6.4
            Iterator var5 = var3 != null ? var3.values().iterator() : Collections.EMPTY_LIST.iterator();
//#elif MC >= 1.7
            List var3 = (List)EVENT_SOUNDS.get(event);
//#endif

//#if MC < 1.6
            for (int var5 = 0; var3 != null && var5 < var3.size(); ++var5)
//#elif MC < 1.7
            while (var5.hasNext())
//#else
            for (int var4 = 0; var4 < var3.size(); ++var4)
//#endif
            {
//#if MC < 1.6
                SoundPoolEntry var6 = (SoundPoolEntry)var3.get(var5);
                var4.add(new Object[] {var6.soundName, var6.soundUrl});
//#elif MC < 1.7
                List var6 = (List)var5.next();
//#else
                Object var5 = var3.get(var4);
//#endif

//#if MC == 1.6.4
                for (int var7 = 0; var7 < var6.size(); ++var7)
//#elif MC >= 1.7
                if (var5 instanceof SoundEventAccessorComposite)
//#endif
//#if MC >= 1.6
                {
//#endif
//#if MC == 1.6.4
                    SoundPoolEntry var8 = (SoundPoolEntry)var6.get(var7);
                    var4.add(new Object[] {var8.getSoundName(), var8.getSoundUrl()});
//#elif MC >= 1.7
                    collect((SoundEventAccessorComposite)var5, out, seen);
                }
                else if (var5 instanceof SoundEventAccessor)
                {
//#if MC < 1.8
                    ResourceLocation var6 = ((SoundEventAccessor)var5).func_148720_g().func_148652_a();
//#else
                    ResourceLocation var6 = ((SoundEventAccessor)var5).cloneEntry().getSoundPoolEntryLocation();
//#endif

                    if (!seen.contains(var6.toString()))
                    {
                        seen.add(var6.toString());
                        out.add(new Object[] {var6.getResourcePath(), (URL)SOUND_URL.invoke((Object)null, new Object[] {var6})});
                    }
//#endif
//#if MC >= 1.6
                }
//#endif
            }
//#if MC < 1.7

            return var4;
//#endif
        }
        catch (Exception var7)
        {
//#if MC < 1.7
            return Collections.EMPTY_LIST;
//#else
            KirUtil.log("Could not read the game's music", var7);
//#endif
        }
    }
//#if MC < 1.7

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
//#endif
}
