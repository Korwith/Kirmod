package net.minecraft.src;

import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;

/**
 * The game's own textures as a pack, first in KirPackList (Alpha 1.2.2's TexturePackDefault, for Alpha 1.1.2). Its
 * thumbnail is the game's grass block, since Alpha 1.1.2 has no pack.png.
 */
public class KirPackDefault extends KirPackBase
{
    private BufferedImage thumbnail;
    private boolean thumbnailRead;
    private int thumbnailTexture = -1;

    public KirPackDefault()
    {
        this.texturePackFileName = "Default";
        this.firstDescriptionLine = "The default look of Minecraft";
    }

    public void func_6484_b(Minecraft par1Minecraft)
    {
        if (this.thumbnailTexture >= 0)
        {
            par1Minecraft.renderEngine.deleteTexture(this.thumbnailTexture);
            this.thumbnailTexture = -1;
        }
    }

    public void bindThumbnailTexture(Minecraft par1Minecraft)
    {
        if (!this.thumbnailRead)
        {
            this.thumbnailRead = true;
            this.thumbnail = thumbnailFromTerrain(KirPackDefault.class.getResourceAsStream("/terrain.png"));
        }

        if (this.thumbnail != null && this.thumbnailTexture < 0)
        {
            this.thumbnailTexture = par1Minecraft.renderEngine.allocateAndSetupTexture(this.thumbnail);
        }

        if (this.thumbnailTexture >= 0)
        {
            par1Minecraft.renderEngine.bindTexture(this.thumbnailTexture);
        }
        else
        {
            KirPackList.bindUnknownThumbnail(par1Minecraft);
        }
    }
}
