package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * The animations Kirmod adds through ModLoader.addAnimation() on the versions before 1.5 (terrain.png tiles drawn by
 * TextureFX animations), and RenderEngine's list of them. Apart from KirTexturePacks, which Alpha 1.1.2 (no texture
 * packs) leaves out.
 */
final class KirAnimations
{
    static final Field fieldTextureList = KirUtil.findField(RenderEngine.class, "textureList");

    /** The tick hook; see TickFX. */
    private static final TickFX tickFX = new TickFX();

    private KirAnimations()
    {
    }

    /** The tick hook, added through ModLoader.addAnimation(); see mod_Kirmod.registerAnimation(). */
    static TextureFX getTickFX(Minecraft mc)
    {
        return readdAnimation(mc, tickFX);
    }

    /**
     * Takes an animation that is added through ModLoader.addAnimation() out of RenderEngine's list and
     * returns it. ModLoader adds its animations again on every texture pack change, so the old copy goes
     * first.
     */
    static TextureFX readdAnimation(Minecraft mc, TextureFX fx)
    {
        List var2 = getTextureList(mc.renderEngine);

        if (var2 != null)
        {
            ArrayList var3 = new ArrayList(var2);
            var3.removeAll(Collections.singleton(fx));
            setTextureList(mc.renderEngine, var3);
        }

        return fx;
    }

    /**
     * An animation that animates nothing: tileSize 0 makes RenderEngine (and Forge's) write no tile. It
     * binds terrain.png like a block animation would, since Forge looks up the bound texture's size.
     */
    static class TickFX extends TextureFX
    {
        TickFX()
        {
            super(0);
            this.tileSize = 0;
            this.tileImage = 0;
        }

        public void onTick()
        {
            mod_Kirmod.menuTick(ModLoader.getMinecraftInstance());
        }
    }

    static List getTextureList(RenderEngine renderEngine)
    {
        try
        {
            return fieldTextureList == null ? null : (List)fieldTextureList.get(renderEngine);
        }
        catch (IllegalAccessException var2)
        {
            return null;
        }
    }

    static void setTextureList(RenderEngine renderEngine, List list)
    {
        try
        {
            fieldTextureList.set(renderEngine, list);
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not update the texture animations", var3);
        }
    }
}
