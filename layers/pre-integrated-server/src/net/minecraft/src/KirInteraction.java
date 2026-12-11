package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Right-click, inventory click and pickup handling for Tile Suppressor and the modules' hooks (Kirmod Extras: Sneak
 * Place, Painting Picker, Item Magnet, XP Pickup), and work that must run with the world's own player (runOnServer:
 * /rename, Painting Picker). Copy for the versions before 1.3.
 *
 * Before 1.3 there is no integrated server: in singleplayer the client's world is the saved world and the client's
 * player controller acts on it directly, on the client's thread. So everything the 1.3 copy does on the server's
 * thread (Sneak Place's placement, Item Magnet, XP Pickup, the queued tasks) happens here on the client, from the
 * world's tick (KirWorldHook). In multiplayer the server decides, as from 1.3: Sneak Place, Item Magnet and XP Pickup
 * stay vanilla there.
 *
 * mc.playerController is swapped for Kirmod's subclass of whichever controller the game uses: PlayerControllerSP
 * (survival), PlayerControllerCreative (from 1.0) or PlayerControllerMP (multiplayer, which vanilla casts to). Each
 * passes block right-clicks and inventory clicks through the modules first (see Controllers).
 */
public class KirInteraction
{
    /** Tile Suppressor's message is shown at most this often while right-click is held. */
    private static final long MESSAGE_INTERVAL_MS = 1000L;

    private static boolean warnedController = false;
    private static long lastMessageTime = 0L;

    /** Chat lines from tasks, shown on the client thread. */
    private static final List clientMessages = new ArrayList();

    /** Something to do to the world's own player (the "host" from 1.3). */
    public interface ServerTask
    {
        /** Runs on the world's thread (the client's, before 1.3); returns a chat line, or null. */
        String run(EntityPlayer host);
    }

    /**
     * Runs a task with the player of a singleplayer world, now: before 1.3 that world runs on this thread. A
     * multiplayer world's player is the server's, so there the task is refused with a message.
     */
    public static void runOnServer(ServerTask task)
    {
        Minecraft var1 = ModLoader.getMinecraftInstance();

        if (var1.thePlayer == null || var1.theWorld == null || KirCompat.isRemote(var1.theWorld))
        {
            KirCompat.printChat(var1, "§cKirmod: this only works in a singleplayer world.");
            return;
        }

        String var2;

        try
        {
            var2 = task.run(var1.thePlayer);
        }
        catch (RuntimeException var4)
        {
            KirUtil.log("A Kirmod task failed", var4);
            var2 = "§cKirmod: " + var4;
        }

        if (var2 != null)
        {
            KirCompat.printChat(var1, var2);
        }
    }

    /** Nothing is ever queued before 1.3 (runOnServer runs straight away). */
    static void runServerTasks(World world)
    {
    }

    /** Queues a chat line for the client, printed once the in-game HUD exists (any thread). */
    public static void queueClientMessage(String message)
    {
        synchronized (clientMessages)
        {
            clientMessages.add(message);
        }
    }

    /** Prints the queued chat lines. Client thread, every frame. */
    static void showClientMessages(Minecraft mc)
    {
        synchronized (clientMessages)
        {
            if (clientMessages.isEmpty() || mc.ingameGUI == null)
            {
                return;
            }

            for (int var1 = 0; var1 < clientMessages.size(); ++var1)
            {
                KirCompat.printChat(mc, (String)clientMessages.get(var1));
            }

            clientMessages.clear();
        }
    }

    /** Swaps mc.playerController for Kirmod's subclass of it. Called every frame; cheap once done. */
    public static void installClient(Minecraft mc)
    {
        PlayerController var1 = mc.playerController;

        if (var1 == null || var1 instanceof Controller)
        {
            return;
        }

        PlayerController var2 = KirControllers.wrap(mc, var1);

        if (var2 == null)
        {
            if (!warnedController)
            {
                warnedController = true;
                KirUtil.log("The player controller is already changed by another mod (" + var1.getClass().getName() + "), Sneak Place and the tile suppressor message are unavailable", (Throwable)null);
            }

            return;
        }

        try
        {
            KirUtil.copyFields(var1, var2);
            mc.playerController = var2;
        }
        catch (Exception var4)
        {
            warnedController = true;
            KirUtil.log("Could not hook into block clicks", var4);
        }
    }

    public static boolean isClientAvailable()
    {
        return !warnedController;
    }

    /**
     * The world's tick (KirWorldHook): the modules' per-tick work on the player (Item Magnet, XP Pickup), which runs
     * on the integrated server from 1.3. Only for a singleplayer world, whose player this client is.
     */
    static void updateServerWorld(World world)
    {
        Minecraft var1 = ModLoader.getMinecraftInstance();

        if (var1.thePlayer != null && var1.thePlayer.worldObj == world && mod_Kirmod.hasServerPlayerTicks())
        {
            mod_Kirmod.tickServerPlayer(var1.thePlayer);
        }
    }

    /** Whether player is the one playing a singleplayer world on this client. */
    public static boolean isHost(EntityPlayer player)
    {
        Minecraft var1 = ModLoader.getMinecraftInstance();
        return player != null && player == var1.thePlayer && player.worldObj != null && !KirCompat.isRemote(player.worldObj);
    }

    /**
     * Whether this client runs the world it plays, so Kirmod's world-side work applies: from 1.3 the integrated
     * server; before 1.3 any singleplayer world.
     */
    public static boolean isOnIntegratedServer(Minecraft mc)
    {
        return mc.theWorld != null && !KirCompat.isRemote(mc.theWorld);
    }

    /** Whether a sneak-place is done as a placement: in singleplayer, where this client is the world. */
    public static boolean serverHandlesSneakPlace(Minecraft mc)
    {
        return isOnIntegratedServer(mc);
    }

    private static void showMessage(Minecraft mc, String message)
    {
        long var2 = System.currentTimeMillis();

        if (var2 - lastMessageTime >= MESSAGE_INTERVAL_MS && mc.ingameGUI != null)
        {
            lastMessageTime = var2;
            KirCompat.printChat(mc, "§c" + message);
        }
    }

    /** Marks Kirmod's player controllers (KirControllers). */
    public interface Controller
    {
    }

    /**
     * A block right-click through the modules first: returns TRUE or FALSE if they handled it (Sneak Place, a
     * module's onRightClickBlock, a frozen tile entity), or null to let the vanilla controller do it.
     */
    static Boolean rightClick(Minecraft mc, PlayerController controller, EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side)
    {
        if (stack != null && mod_Kirmod.usesItemInsteadOfActivating(player, stack) && serverHandlesSneakPlace(mc))
        {
            if (stack.getItem() instanceof ItemBlock && !KirCompat.canPlaceItemBlockOnSide((ItemBlock)stack.getItem(), world, x, y, z, side, player, stack))
            {
                return Boolean.FALSE;
            }

            return Boolean.valueOf(KirCompat.useItemOnBlock(player, world, stack, x, y, z, side, KirCompat.isCreative(controller)));
        }

        if (mod_Kirmod.handleRightClickBlock(mc, player, world, stack, x, y, z, side))
        {
            return Boolean.TRUE;
        }

        String var9 = mod_Kirmod.TILE_SUPPRESSOR.enabled ? mod_Kirmod.TILE_SUPPRESSOR.getBlockedMessage(world, x, y, z) : null;

        if (var9 != null)
        {
            showMessage(mc, var9);
            // Handled: the block isn't opened and the held item isn't used (no eating, no bow) either.
            return Boolean.TRUE;
        }

        return null;
    }

    /** Whether the modules did an inventory click (KirModule.onWindowClick); mode is a KirCompat.CLICK_* mode. */
    static boolean windowClick(Minecraft mc, int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return mod_Kirmod.handleWindowClick(mc, windowId, slot, button, mode, player);
    }
}
