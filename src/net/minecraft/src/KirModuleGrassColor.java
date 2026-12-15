//#if MC >= a1.2
package net.minecraft.src;

/**
 * Global Grass Color: makes all grass (blocks, tall grass, ferns) the color of one biome. See
 * KirModuleBiomeColor.
 */
public class KirModuleGrassColor extends KirModuleBiomeColor
{
    public KirModuleGrassColor()
    {
        super(KirUtil.findField(ColorizerGrass.class, "grassBuffer"), "grassColors", "grassColor", "Global Grass Color", "Grass", "grasscolor", "grass");
    }

    public String getCategory()
    {
        return CATEGORY_OVERWORLD;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Makes grass, tall grass and ferns the same color everywhere: the color they have in one biome.",
            describeValue("Default", "each biome has its own grass color, as in your texture pack."),
            describeValue("A biome name", "all grass has that biome's color. Click through the biomes to pick one."),
            note("Click the arrow at the left of the row for a tile of each biome's color; click a tile to pick it.")
        };
    }

    protected int getBiomeColor(BiomeGenBase biome)
    {
        return KirCompat.biomeGrassColor(biome);
    }

    protected void setColorBuffer(int[] buffer)
    {
        KirCompat.setGrassColors(buffer);
    }

    /** The grass block top. */
    protected Block getPreviewBlock()
    {
        return KirCompat.block(2);
    }
}
//#endif
