package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Beta Lighting (Minecraft Beta 1.7.3 copy): redundant. Beta 1.7.3 is the lighting this setting brings back to later
 * versions: no lightmap, no torch flicker, stepped darkness and Beta's smooth lighting. Kept so its key stays in
 * Kirmod.cfg, and shows as unavailable with that reason.
 */
public class KirModuleBetaLighting extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    /** Lightmap coordinates that Beta's lightmap maps to full brightness (sky 15, block 15). */
    static final int FULL_BRIGHTNESS = 15 << 20 | 15 << 4;

    public KirModuleBetaLighting()
    {
        super("betaLighting", "Beta Lighting", "Beta Lighting", 0, "betalighting", "betalight");
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public String getCategory()
    {
        return CATEGORY_OVERWORLD;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Brings back Beta 1.7.3's lighting: no flickering torches, darker nights, and Beta's smooth lighting.",
            "§eThis is Minecraft " + KirEdition.MC_VERSION + ": its lighting is already Beta's, so this is off."
        };
    }

    public boolean isAvailable()
    {
        return false;
    }

    boolean wantsWorldRenderers()
    {
        return false;
    }

    boolean isActive()
    {
        return false;
    }

    boolean isSmoothActive()
    {
        return false;
    }

    float getBrightness(int packedLight, int minLevel)
    {
        return 1.0F;
    }

    void uploadLightmap(Minecraft mc)
    {
    }
}
