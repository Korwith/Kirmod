package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Minecraft 1.5.2: no Texture Packs screen of Kirmod's (KirEdition.TEXTURE_PACKS is false). 1.5 texture packs
 * are folders of single images, which the bundled packs (made as terrain.png atlases) are not, and 1.5 draws
 * HD packs itself, so vanilla's texture pack screen is used as it is.
 */
public class KirTexturePacks
{
    private KirTexturePacks()
    {
    }

    /** Vanilla's texture pack screen. */
    static void openScreen(Minecraft mc, GuiScreen parent)
    {
        mc.displayGuiScreen(new GuiTexturePacks(parent, mc.gameSettings));
    }

    static void update(Minecraft mc)
    {
    }

    static void registerCommand()
    {
    }
}
