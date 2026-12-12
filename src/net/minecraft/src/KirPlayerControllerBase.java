//#if MC >= 1.3
package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * PlayerControllerMP with its inventory click in the same form in every version: a
 * subclass overrides kirWindowClick, whose mode is a KirCompat.CLICK_* mode, and calls vanillaWindowClick
 * to let the click through.
 */
public class KirPlayerControllerBase extends PlayerControllerMP
{
    /** handler is the connection's NetClientHandler (NetHandlerPlayClient from 1.7), or null. */
    public KirPlayerControllerBase(Minecraft par1Minecraft, Object par2NetClientHandler)
    {
//#if MC < 1.7
        super(par1Minecraft, (NetClientHandler)par2NetClientHandler);
//#else
        super(par1Minecraft, (NetHandlerPlayClient)par2NetClientHandler);
//#endif
    }

    /** Every inventory click. */
    protected ItemStack kirWindowClick(int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return this.vanillaWindowClick(windowId, slot, button, mode, player);
    }

    /** The click as vanilla does it. */
    protected final ItemStack vanillaWindowClick(int windowId, int slot, int button, int mode, EntityPlayer player)
    {
//#if MC < 1.4
        return super.windowClick(windowId, slot, button, mode == KirCompat.CLICK_SHIFT, player);
//#else
        return super.windowClick(windowId, slot, button, mode, player);
//#endif
    }

//#if MC < 1.4
    public ItemStack windowClick(int par1, int par2, int par3, boolean par4, EntityPlayer par5EntityPlayer)
//#else
    public ItemStack windowClick(int par1, int par2, int par3, int par4, EntityPlayer par5EntityPlayer)
//#endif
    {
//#if MC < 1.4
        return this.kirWindowClick(par1, par2, par3, par4 ? KirCompat.CLICK_SHIFT : KirCompat.CLICK_PICKUP, par5EntityPlayer);
//#else
        return this.kirWindowClick(par1, par2, par3, par4, par5EntityPlayer);
//#endif
    }
}
//#endif
