package net.minecraft.src;

import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * What Risugami's ModLoader for Alpha actually loads. It makes a mod only when the class's direct superclass is
 * BaseMod (ModLoader.addMod: getSuperclass() == BaseMod), and silently skips every other mod_ class, so Kirmod's mods,
 * which extend KirBaseMod, are never made. This one extends BaseMod itself: it makes Kirmod's mods (KirBaseMod's
 * constructor hands each to KirModLoader) and passes Risugami's three hooks on to them (Alpha 1.1.2_01's ModLoader
 * calls only AddRenderer; RegisterAnimation and OSDHook come from Alpha 1.2's).
 */
public class mod_KirAlpha extends BaseMod
{
    /** Kirmod's mods, in load order; a class missing from this build is skipped. */
    private static final String[] MODS = new String[] {"mod_Kirmod", "mod_CommandLib"};

    public mod_KirAlpha()
    {
        for (int var1 = 0; var1 < MODS.length; ++var1)
        {
            try
            {
                Class var2 = Class.forName(MODS[var1]);

                if (KirModLoader.findMod(var2) == null)
                {
                    var2.newInstance();
                }
            }
            catch (ClassNotFoundException var3)
            {
                ;
            }
            catch (Throwable var4)
            {
                KirModLoader.getLogger().severe("Could not make " + MODS[var1] + ": " + var4);
                var4.printStackTrace();
            }
        }
    }

    public void AddRenderer(Map renderers)
    {
        KirBaseMod[] var2 = KirModLoader.modArray();

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            var2[var3].AddRenderer(renderers);
        }
    }

    public void RegisterAnimation(Minecraft mc)
    {
        KirBaseMod[] var2 = KirModLoader.modArray();

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            var2[var3].RegisterAnimation(mc);
        }
    }

    public void OSDHook(Minecraft mc)
    {
        KirBaseMod[] var2 = KirModLoader.modArray();

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            var2[var3].OSDHook(mc);
        }
    }
}
