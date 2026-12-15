package net.minecraft.src;

/**
 * Which Kirmod build this is. ci/layout.py lays out one build per Minecraft version (versions/<version>/)
 * and edition. The regular build has LITE = false; for Kirmod Lite, ci/layout.py --lite sets LITE = true
 * here and leaves out the bundled texture packs, skin packs and capes.
 *
 * Kirmod Lite has every feature of Kirmod except the Texture Packs, Skin Packs and Capes screens (and the
 * header buttons and commands that open them). The Legacy block textures (chests, storage blocks, rubies,
 * sticky pistons) and HD texture pack support stay. Vanilla's texture pack screen is left in place, so the
 * player can still use their own packs from .minecraft/texturepacks/ (resourcepacks/ from 1.6).
 *
 * LITE is a compile-time constant, so javac drops the code it guards.
 */
public final class KirEdition
{
    public static final boolean LITE = false;

    /** The Minecraft version this build is for, as MCP names it ("b1.7.3", "1.2.5", "1.3.2"), from the generated KirNames. */
    public static final String MC_ID = KirNames.MC_VERSION;

    /** The Minecraft version as players know it, for text: "Beta 1.7.3", "1.2.5", "1.3.2". */
    public static final String MC_VERSION = MC_ID.startsWith("b") ? "Beta " + MC_ID.substring(1) : (MC_ID.startsWith("a") ? "Alpha " + MC_ID.substring(1) : MC_ID);

    /**
     * Whether this build has Kirmod's Texture Packs screen and bundled packs: every version but Lite. The bundled
     * packs are 1.4 packs (terrain.png atlases); from Minecraft 1.5, whose packs are single images (and resource
     * packs from 1.6), KirLegacyPack serves them in the version's own layout.
     */
//#if MC < a1.2
    // Texture packs came with Alpha 1.2.2.
    public static final boolean TEXTURE_PACKS = false;
//#else
    public static final boolean TEXTURE_PACKS = !LITE;
//#endif

    private KirEdition()
    {
    }
}
