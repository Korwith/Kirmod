package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Kirmod's player controllers before 1.3 (see KirInteraction), Minecraft Beta 1.7.3 copy: one subclass of each vanilla
 * controller, since the game swaps between them (singleplayer, multiplayer) and vanilla casts to PlayerControllerMP.
 * Each passes block right-clicks (sendPlaceBlock here) and inventory clicks (func_27174_a, windowClick from 1.0)
 * through the modules first. Beta 1.7.3 has no creative mode.
 */
final class KirControllers
{
    private KirControllers()
    {
    }

    /** A Kirmod controller to stand in for controller (its fields still to be copied over), or null for a modded one. */
    static PlayerController wrap(Minecraft mc, PlayerController controller)
    {
        Class var2 = controller.getClass();

        if (var2 == PlayerControllerSP.class)
        {
            return new SP(mc);
        }

        if (var2 == PlayerControllerMP.class)
        {
            return new MP(mc);
        }

        return null;
    }

    static class SP extends PlayerControllerSP implements KirInteraction.Controller
    {
        private final Minecraft game;

        SP(Minecraft mc)
        {
            super(mc);
            this.game = mc;
        }

        public boolean sendPlaceBlock(EntityPlayer par1EntityPlayer, World par2World, ItemStack par3ItemStack, int par4, int par5, int par6, int par7)
        {
            Boolean var8 = KirInteraction.rightClick(this.game, this, par1EntityPlayer, par2World, par3ItemStack, par4, par5, par6, par7);
            return var8 != null ? var8.booleanValue() : super.sendPlaceBlock(par1EntityPlayer, par2World, par3ItemStack, par4, par5, par6, par7);
        }

        public ItemStack func_27174_a(int par1, int par2, int par3, boolean par4, EntityPlayer par5EntityPlayer)
        {
            return KirInteraction.windowClick(this.game, par1, par2, par3, par4 ? KirCompat.CLICK_SHIFT : KirCompat.CLICK_PICKUP, par5EntityPlayer) ? null : super.func_27174_a(par1, par2, par3, par4, par5EntityPlayer);
        }
    }

    static class MP extends PlayerControllerMP implements KirInteraction.Controller
    {
        private final Minecraft game;

        MP(Minecraft mc)
        {
            super(mc, (NetClientHandler)null);
            this.game = mc;
        }

        public boolean sendPlaceBlock(EntityPlayer par1EntityPlayer, World par2World, ItemStack par3ItemStack, int par4, int par5, int par6, int par7)
        {
            Boolean var8 = KirInteraction.rightClick(this.game, this, par1EntityPlayer, par2World, par3ItemStack, par4, par5, par6, par7);
            return var8 != null ? var8.booleanValue() : super.sendPlaceBlock(par1EntityPlayer, par2World, par3ItemStack, par4, par5, par6, par7);
        }

        public ItemStack func_27174_a(int par1, int par2, int par3, boolean par4, EntityPlayer par5EntityPlayer)
        {
            return KirInteraction.windowClick(this.game, par1, par2, par3, par4 ? KirCompat.CLICK_SHIFT : KirCompat.CLICK_PICKUP, par5EntityPlayer) ? null : super.func_27174_a(par1, par2, par3, par4, par5EntityPlayer);
        }
    }
}
