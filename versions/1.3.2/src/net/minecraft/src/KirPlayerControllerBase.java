package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * PlayerControllerMP with its inventory click in the same form in every version (Minecraft 1.3.2 copy): a
 * subclass overrides kirWindowClick, whose mode is a KirCompat.CLICK_* mode, and calls vanillaWindowClick
 * to let the click through.
 */
public class KirPlayerControllerBase extends PlayerControllerMP
{
    /** handler is the connection's NetClientHandler (NetHandlerPlayClient from 1.7), or null. */
    public KirPlayerControllerBase(Minecraft par1Minecraft, Object par2NetClientHandler)
    {
        super(par1Minecraft, (NetClientHandler)par2NetClientHandler);
    }

    /** Every inventory click. */
    protected ItemStack kirWindowClick(int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return this.vanillaWindowClick(windowId, slot, button, mode, player);
    }

    /** The click as vanilla does it. */
    protected final ItemStack vanillaWindowClick(int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return super.windowClick(windowId, slot, button, mode == KirCompat.CLICK_SHIFT, player);
    }

    public ItemStack windowClick(int par1, int par2, int par3, boolean par4, EntityPlayer par5EntityPlayer)
    {
        return this.kirWindowClick(par1, par2, par3, par4 ? KirCompat.CLICK_SHIFT : KirCompat.CLICK_PICKUP, par5EntityPlayer);
    }
}
