package net.minecraft.src;

/**
 * Which Kirmod build this is. ci/layout.py lays out one build per Minecraft version (versions/<version>/)
 * and edition. The regular build has LITE = false; for Kirmod Lite, ci/layout.py --lite sets LITE = true
 * here and leaves out the bundled texture packs, skin packs and capes.
 *
 * Kirmod Lite has every feature of Kirmod except the Texture Packs, Skin Packs and Capes screens (and the
 * header buttons and commands that open them). The Legacy block textures (chests, storage blocks, rubies,
 * sticky pistons) and HD texture pack support stay. Vanilla's texture pack screen is left in place, so the
 * player can still use their own packs from .minecraft/texturepacks/.
 *
 * LITE is a compile-time constant, so javac drops the code it guards.
 */
public final class KirEdition
{
    public static final boolean LITE = false;

    /** The Minecraft version this build is for ("1.3.2", "1.4.7", "1.5.2"), from the generated KirNames. */
    public static final String MC_VERSION = KirNames.MC_VERSION;

    /**
     * Whether this build has Kirmod's Texture Packs screen and bundled packs: not Lite, and not from Minecraft
     * 1.5, whose texture packs are folders of single images the bundled packs (made as terrain.png) aren't.
     */
    public static final boolean TEXTURE_PACKS = !LITE && KirCompat.TEXTURE_PACK_SCREEN;

    private KirEdition()
    {
    }
}
