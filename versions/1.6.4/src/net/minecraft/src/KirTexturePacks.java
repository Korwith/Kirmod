package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Minecraft 1.6.4: no Texture Packs screen of Kirmod's (KirEdition.TEXTURE_PACKS is false). 1.6 has resource packs
 * of single images instead of texture packs, which the bundled packs (made as terrain.png atlases) are not, so
 * vanilla's resource pack screen is used as it is.
 */
public class KirTexturePacks
{
    private KirTexturePacks()
    {
    }

    /** Vanilla's resource pack screen. */
    static void openScreen(Minecraft mc, GuiScreen parent)
    {
        mc.displayGuiScreen(new GuiScreenTemporaryResourcePackSelect(parent, mc.gameSettings));
    }

    static void update(Minecraft mc)
    {
    }

    static void registerCommand()
    {
    }
}
