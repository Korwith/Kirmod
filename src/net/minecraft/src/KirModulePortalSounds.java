//#if MC >= a1.2
package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
//#if MC >= 1.7
import java.util.WeakHashMap;
//#endif

/**
 * Portal Sounds: mutes nether portals' sounds. "Travel Only" mutes the hum portals make nearby (portal.portal) and keeps
 * the sounds of going through one (portal.trigger as you stand in it, portal.travel as you arrive); "Off" mutes all
 * three. Alpha 1.1.2 has no portals, so this module is left out there.
 *
 * Up to 1.6 every sound is looked up by name in SoundManager's sound pool as it is played: the muted names are taken out
 * of the pool's map (and put back when they are wanted again), so playing one finds nothing. From 1.7 sounds are events
 * of SoundHandler's registry (sounds.json): a muted event's volume is set to 0, which the game skips. Both are checked
 * every frame, since the pool fills as sounds load and from 1.6 is made again with each resource reload.
 */
public class KirModulePortalSounds extends KirModule
{
    private static final String[] VALUES = new String[] {"On", "Travel Only", "Off"};

    /** The portal's hum, then the sounds of going through one. */
    private static final String HUM = "portal.portal";
    private static final String[] SOUNDS = new String[] {HUM, "portal.trigger", "portal.travel"};

//#if MC < 1.7
    private static final Field SOUND_POOL = KirUtil.findField(SoundManager.class, "soundPoolSounds");
    private static final Field POOL_MAP = KirUtil.findField(SoundPool.class, "nameToSoundPoolEntriesMapping");

    /** The pool entries taken out, by sound name, to put back. */
    private final Map removed = new HashMap();
//#else
    private static final Field EVENT_VOLUME = KirUtil.findField(SoundEventAccessorComposite.class, "field_148731_f");
    private static final ResourceLocation[] EVENTS = new ResourceLocation[SOUNDS.length];

    /** The volume of each muted event, to put back; events of an earlier resource load are let go. */
    private final Map volumes = new WeakHashMap();

    static
    {
        for (int var0 = 0; var0 < SOUNDS.length; ++var0)
        {
            EVENTS[var0] = new ResourceLocation(SOUNDS[var0]);
        }
    }
//#endif

    private boolean failed = false;

    public KirModulePortalSounds()
    {
        super("portalSounds", "Portal Sounds", "Portal Sounds", 0, "portalsounds", "portalsound");
    }

    public String getCategory()
    {
        return CATEGORY_NETHER;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Mutes the sounds of nether portals.",
            describeValue("On", "vanilla, portals hum and whoosh."),
            describeValue("Travel Only", "no hum from portals nearby; going through one still makes its sounds."),
            describeValue("Off", "portals make no sound at all.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
//#if MC < 1.7
        return SOUND_POOL != null && POOL_MAP != null && !this.failed;
//#else
        return EVENT_VOLUME != null && !this.failed;
//#endif
    }

    private boolean muted(String sound)
    {
        return this.getValue() == 2 || this.getValue() == 1 && HUM.equals(sound);
    }

    public void update(Minecraft mc)
    {
        if (!this.isAvailable())
        {
            return;
        }

        try
        {
//#if MC < 1.7
            Object var2 = mc.sndManager != null ? SOUND_POOL.get(mc.sndManager) : null;
            Map var3 = var2 != null ? (Map)POOL_MAP.get(var2) : null;

            if (var3 == null)
            {
                return;
            }

            for (int var4 = 0; var4 < SOUNDS.length; ++var4)
            {
                String var5 = SOUNDS[var4];

                if (this.muted(var5))
                {
                    if (var3.containsKey(var5))
                    {
                        this.removed.put(var5, var3.remove(var5));
                    }
                }
                else if (this.removed.containsKey(var5))
                {
                    Object var6 = this.removed.remove(var5);

                    if (!var3.containsKey(var5))
                    {
                        var3.put(var5, var6);
                    }
                }
            }
//#else
            if (mc.getSoundHandler() == null)
            {
                return;
            }

            for (int var4 = 0; var4 < EVENTS.length; ++var4)
            {
//#if MC < 1.8
                SoundEventAccessorComposite var5 = mc.getSoundHandler().func_147680_a(EVENTS[var4]);
//#else
                SoundEventAccessorComposite var5 = mc.getSoundHandler().getSound(EVENTS[var4]);
//#endif

                if (var5 == null)
                {
                    continue;
                }

                if (this.muted(SOUNDS[var4]))
                {
                    if (!this.volumes.containsKey(var5))
                    {
                        this.volumes.put(var5, Double.valueOf(EVENT_VOLUME.getDouble(var5)));
                        EVENT_VOLUME.setDouble(var5, 0.0D);
                    }
                }
                else if (this.volumes.containsKey(var5))
                {
                    EVENT_VOLUME.setDouble(var5, ((Double)this.volumes.remove(var5)).doubleValue());
                }
            }
//#endif
        }
        catch (Exception var7)
        {
            this.failed = true;
            KirUtil.log("Could not change the portal sounds; Portal Sounds is unavailable", var7);
        }
    }
}
//#endif
