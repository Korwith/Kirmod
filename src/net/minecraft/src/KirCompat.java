package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.lwjgl.opengl.GL11;
//#if MC < 1.6
import java.lang.reflect.Method;
//#endif
//#if MC < 1.7
import java.util.logging.Logger;
import org.lwjgl.input.Keyboard;
//#endif
//#if MC < 1.6 || MC >= 1.7
import net.minecraft.client.Minecraft;
//#endif
//#if MC >= 1.3
import net.minecraft.server.MinecraftServer;
//#endif
//#if MC >= 1.6
import javax.imageio.ImageIO;
import java.util.WeakHashMap;
//#endif

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod supports, behind one API: shared code calls
 * these instead of the vanilla member, so it compiles for every version. Where the versions differ, each one's call is
 * here between //#if MC lines (see ci/layout.py), so every version's way of doing a thing is side by side.
 *
 * Before 1.3 there is no integrated server (the server-side calls are left out) and Vec3 is Vec3D (versions/<version>/
 * renames.txt); before 1.2 the GUI, chat and rendering calls are older too.
 *
 * 1.7 made blocks and items objects in registries (their ids remain, which Kirmod keeps using), made chat messages
 * components, moved networking to Netty and sound to SoundHandler; its MCP (9.08) also leaves many members with their
 * searge names (field_146128_h is GuiButton.xPosition), which are only used in the MC >= 1.7 lines here and in the other
 * Kir*Base classes.
 *
 * To add one: add the method here once; where versions call vanilla differently, give each its call under //#if MC.
 */
public final class KirCompat
{
    /** Inventory click modes, as PlayerControllerMP.windowClick takes them (1.3.2 has only the first two). */
    public static final int CLICK_PICKUP = 0;
    public static final int CLICK_SHIFT = 1;
//#if MC >= 1.7
    public static final int CLICK_HOTBAR = 2;
    public static final int CLICK_CLONE = 3;
    public static final int CLICK_THROW = 4;
//#endif

    /**
     * Whether vanilla drags stacks over slots itself (click modes 5 and 6, from 1.5): Kirmod's Drag Click is then
     * unavailable, so the two don't both act on a drag.
     */
//#if MC < 1.5
    public static final boolean VANILLA_INVENTORY_DRAG = false;
//#else
    public static final boolean VANILLA_INVENTORY_DRAG = true;
//#endif

    /** Whether vanilla's HUD shows the held item's name when you switch to it (from 1.4). */
//#if MC < 1.4
    public static final boolean VANILLA_HELD_ITEM_NAME = false;
//#else
    public static final boolean VANILLA_HELD_ITEM_NAME = true;
//#endif

//#if MC >= 1.4 && MC < 1.7
    public static final int CLICK_HOTBAR = 2;
    public static final int CLICK_CLONE = 3;
    public static final int CLICK_THROW = 4;
//#endif
//#if MC >= 1.5 && MC < 1.7

    /** See serverLogger. */
    private static final Logger SERVER_LOGGER = Logger.getLogger("Minecraft-Server");
//#endif

    private KirCompat()
    {
    }

    /** Item.shiftedIndex (itemID from 1.4, Item.getIdFromItem from 1.7). */
    public static int itemID(Item item)
    {
//#if MC < 1.4
        return item.shiftedIndex;
//#elif MC < 1.7
        return item.itemID;
//#else
        return Item.getIdFromItem(item);
//#endif
    }

//#if MC >= b1.0
    /** EntityPlayer.craftingInventory (openContainer from 1.4): the open container, or the inventory's. */
    public static Container openContainer(EntityPlayer player)
    {
//#if MC < 1.4
        return player.craftingInventory;
//#else
        return player.openContainer;
//#endif
    }

    public static void setOpenContainer(EntityPlayer player, Container container)
    {
//#if MC < 1.4
        player.craftingInventory = container;
//#else
        player.openContainer = container;
//#endif
    }
//#endif

//#if MC >= a1.2
    /** WorldProvider.worldType (dimensionId from 1.4): 0 overworld, -1 Nether, 1 End. */
    public static int dimension(WorldProvider provider)
    {
//#if MC < 1.4
        return provider.worldType;
//#elif MC < 1.8
        return provider.dimensionId;
//#else
        return provider.getDimensionId();
//#endif
    }

//#if MC >= 1.8
    private static final Field DIMENSION_ID = KirUtil.findField(WorldProvider.class, "dimensionId");

//#endif
    public static void setDimension(WorldProvider provider, int dimension)
    {
//#if MC < 1.4
        provider.worldType = dimension;
//#elif MC < 1.8
        provider.dimensionId = dimension;
//#else
        KirUtil.setInt(DIMENSION_ID, provider, dimension);
//#endif
    }
//#endif

//#if MC >= b1.0
//#if MC < 1.7
    /**
     * An inventory click: PlayerControllerMP.windowClick with a click mode (CLICK_PICKUP, CLICK_SHIFT...).
     */
//#endif
//#if MC < 1.3
    public static ItemStack windowClick(PlayerController controller, int windowId, int slot, int button, int mode, EntityPlayer player)
//#elif MC >= 1.7
    /** An inventory click: PlayerControllerMP.windowClick with a click mode (CLICK_PICKUP, CLICK_SHIFT...). */
//#endif
//#if MC >= 1.3
    public static ItemStack windowClick(PlayerControllerMP controller, int windowId, int slot, int button, int mode, EntityPlayer player)
//#endif
    {
//#if MC < 1.0
        return controller.func_27174_a(windowId, slot, button, mode == CLICK_SHIFT, player);
//#elif MC < 1.4
        return controller.windowClick(windowId, slot, button, mode == CLICK_SHIFT, player);
//#else
        return controller.windowClick(windowId, slot, button, mode, player);
//#endif
    }
//#endif

//#if MC < 1.0
    /** Item stacks carry no NBT data in Beta 1.7.3: always equal. */
//#elif MC < 1.3
    /** ItemStack.func_46154_a (areItemStackTagsEqual from 1.4). */
//#elif MC < 1.7
    /** ItemStack.func_77970_a (areItemStackTagsEqual from 1.4). */
//#endif
    public static boolean stackTagsEqual(ItemStack a, ItemStack b)
    {
//#if MC < 1.0
        return true;
//#elif MC < 1.1
        NBTTagCompound var2 = a.field_40715_d;
        NBTTagCompound var3 = b.field_40715_d;
        return var2 == null ? var3 == null : var2.equals(var3);
//#elif MC < 1.3
        return ItemStack.func_46154_a(a, b);
//#elif MC < 1.4
        return ItemStack.func_77970_a(a, b);
//#else
        return ItemStack.areItemStackTagsEqual(a, b);
//#endif
    }

//#if MC < 1.3
    /**
     * A Vec3 (Vec3D before 1.3) from the pool vanilla would use: before 1.3 there is one pool, static, which the main
     * thread empties every tick. Main thread only.
     */
//#elif MC < 1.4
    /** A Vec3 from the pool vanilla would use for world: 1.3.2 has one pool per thread. */
//#elif MC < 1.7
    /** A Vec3 from the pool vanilla would use for world: from 1.4 each world has one. */
//#else
    /** A Vec3 (1.7 has no pools; Vec3.createVectorHelper makes a new one). */
//#endif
    public static Vec3 vec3(World world, double x, double y, double z)
    {
//#if MC < 1.3
        return Vec3.createVector(x, y, z);
//#elif MC < 1.4
        return Vec3.getVec3Pool().getVecFromPool(x, y, z);
//#elif MC < 1.7
        return world.getWorldVec3Pool().getVecFromPool(x, y, z);
//#elif MC < 1.8
        return Vec3.createVectorHelper(x, y, z);
//#else
        return new Vec3(x, y, z);
//#endif
    }

//#if MC < 1.3
    /** Nothing: before 1.3 a chunk builder's Vec3D come from its own pool (KirChunkBuilder.Vec3Pool), not the game's. */
//#elif MC < 1.7
    /** Empties the calling chunk builder thread's Vec3 pool after a build (see KirChunkBuilder). */
//#else
    /** Empties the calling chunk builder thread's Vec3 pool after a build: 1.7 has none. */
//#endif
    public static void clearBuilderVec3Pool()
    {
//#if MC == 1.3.2
        Vec3.getVec3Pool().clear();
//#elif MC >= 1.4 && MC < 1.7
        KirChunkCache.clearThreadVec3Pool();
//#endif
    }
//#if MC < 1.3

    /**
     * Whether Vec3 has one pool for every thread (Vec3D before 1.3): then chunk building can't be moved to other
     * threads safely (water and lava take their flow vectors from the pool), so Multi-Core Chunks is unavailable.
     */
    public static final boolean SHARED_VEC3_POOL = true;
//#endif

//#if MC >= 1.2 && MC < 1.7
    /** new ExtendedBlockStorage: 1.4 adds whether the world has sky light. */
//#elif MC >= 1.7
    /** 1.7 has no AxisAlignedBB pool to clean. */
    public static void cleanAABBPool()
    {
    }

//#endif
//#if MC >= 1.2
    public static ExtendedBlockStorage newBlockStorage(int y, boolean hasSky)
    {
//#endif
//#if MC >= 1.2 && MC < 1.4
        return new ExtendedBlockStorage(y);
//#elif MC >= 1.4
        return new ExtendedBlockStorage(y, hasSky);
//#endif
//#if MC >= 1.2
    }

//#endif
    /** World.markBlockForUpdate (func_147471_g in 1.7's MCP): resend and redraw one block. */
    public static void markBlockForUpdate(World world, int x, int y, int z)
    {
//#if MC < 1.4
        world.markBlockNeedsUpdate(x, y, z);
//#elif MC < 1.7
        world.markBlockForUpdate(x, y, z);
//#elif MC < 1.8
        world.func_147471_g(x, y, z);
//#else
        world.markBlockForUpdate(new BlockPos(x, y, z));
//#endif
    }

    /** World.markBlocksDirty (markBlockRangeForRenderUpdate from 1.4). */
    public static void markBlocksForRenderUpdate(World world, int x1, int y1, int z1, int x2, int y2, int z2)
    {
//#if MC < 1.4
        world.markBlocksDirty(x1, y1, z1, x2, y2, z2);
//#else
        world.markBlockRangeForRenderUpdate(x1, y1, z1, x2, y2, z2);
//#endif
    }

    /** World.setEntityDead (removeEntity from 1.4): kills the entity and lets the world drop it. */
    public static void removeEntity(World world, Entity entity)
    {
//#if MC < 1.4
        world.setEntityDead(entity);
//#else
        world.removeEntity(entity);
//#endif
    }

//#if MC < 1.0
    /** The name an item stack shows (StringTranslate of ItemStack.getItemName; tooltips come with 1.0). */
//#elif MC >= 1.3 && MC < 1.7
    /** World.removeEntity (removePlayerEntityDangerously from 1.4): takes the entity out of the world at once. */
//#endif
//#if MC >= 1.3
    public static void removeEntityNow(World world, Entity entity)
    {
//#endif
//#if MC == 1.3.2
        world.removeEntity(entity);
//#elif MC >= 1.4
        world.removePlayerEntityDangerously(entity);
//#endif
//#if MC >= 1.3
    }

//#endif
//#if MC >= 1.3 && MC < 1.7
    /** EntityThrowable.thrower (private from 1.4, read with getThrower). */
//#elif MC >= 1.7
    /** EntityThrowable.getThrower: an EntityLivingBase from 1.6. */
//#endif
//#if MC >= 1.3
    public static Entity thrower(EntityThrowable entity)
    {
//#endif
//#if MC == 1.3.2
        return entity.thrower;
//#elif MC >= 1.4
        return entity.getThrower();
//#endif
//#if MC >= 1.3
    }

//#endif
    /** The name an item stack shows (the first line of its tooltip). */
    public static String itemName(ItemStack stack, EntityPlayer player)
    {
//#if MC < b1.0
        return "";
//#elif MC < 1.0
        return StringTranslate.getInstance().translateNamedKey(stack.getItemName()).trim();
//#elif MC < 1.1
        return (String)stack.func_40712_q().get(0);
//#elif MC < 1.4
        return (String)stack.getItemNameandInformation().get(0);
//#else
        return (String)stack.getTooltip(player, false).get(0);
//#endif
    }

//#if MC >= a1.2
//#if MC < 1.0
    /** ColorizerFoliage.func_28152_a: the foliage colormap. */
//#elif MC < 1.7
    /** ColorizerFoliage.getFoilageBiomeColorizer (setFoliageBiomeColorizer from 1.4). */
//#endif
    public static void setFoliageColors(int[] colors)
    {
//#if MC < b1.0
        setColormap(ColorizerFoliage.class, colors);
//#elif MC < 1.0
        ColorizerFoliage.func_28152_a(colors);
//#elif MC < 1.4
        ColorizerFoliage.getFoilageBiomeColorizer(colors);
//#else
        ColorizerFoliage.setFoliageBiomeColorizer(colors);
//#endif
    }
//#endif

//#if MC < 1.1
    /** Nothing: the chat of Minecraft 1.0 keeps no history of the lines sent (from 1.2). */
//#elif MC < 1.2.4
    /** Nothing: the chat of Minecraft 1.1 to 1.2.3 keeps no history of the lines sent (from 1.2.4). */
//#elif MC < 1.3
    /** GuiIngame.func_50013_c: adds a line to the chat input's history (GuiNewChat.addToSentMessages from 1.4). */
//#endif
//#if MC < 1.3
    public static void addSentMessage(Minecraft mc, String message)
//#elif MC < 1.7
    /** EntityPlayerMP.serverForThisPlayer (playerNetServerHandler from 1.4). */
    public static NetServerHandler netHandler(EntityPlayerMP player)
//#else
    /** EntityPlayerMP.playerNetServerHandler (a NetHandlerPlayServer from 1.7). */
    public static NetHandlerPlayServer netHandler(EntityPlayerMP player)
//#endif
    {
//#if MC == 1.2.5
        mc.ingameGUI.func_50013_c().add(message);
//#elif MC == 1.3.2
        return player.serverForThisPlayer;
//#elif MC >= 1.4
        return player.playerNetServerHandler;
//#endif
//#if MC >= 1.3
    }

//#endif
    /** Whether sender may run an operator command (permission level 2). */
//#if MC >= 1.3
    public static boolean canUseCommand(ICommandSender sender, String command)
    {
//#endif
//#if MC == 1.3.2
        return sender.canCommandSenderUseCommand(command);
//#elif MC >= 1.4
        return sender.canCommandSenderUseCommand(2, command);
//#endif
//#if MC >= 1.3
    }

//#endif
    /** MinecraftServer.theWorldServer (worldServers from 1.4): one per dimension, null entries until loaded. */
//#if MC >= 1.3
    public static WorldServer[] worldServers(MinecraftServer server)
    {
//#endif
//#if MC == 1.3.2
        return server.theWorldServer;
//#elif MC >= 1.4
        return server.worldServers;
//#endif
//#if MC >= 1.3
    }

//#endif
    /** GuiNewChat.addToSentMessages (func_146239_a in 1.7's MCP): adds a line to the chat input's history. */
//#if MC >= 1.3
    public static void addToSentMessages(GuiNewChat chat, String message)
    {
//#endif
//#if MC == 1.3.2
        chat.func_73767_b(message);
//#elif MC >= 1.4 && MC < 1.7
        chat.addToSentMessages(message);
//#elif MC >= 1.7
//#if MC < 1.8
        chat.func_146239_a(message);
//#else
        chat.addToSentMessages(message);
//#endif
//#endif
    }

    /** World.lightningFlash (lastLightningBolt from 1.4): ticks left of the sky's lightning flash. */
    public static void setLightningFlash(World world, int ticks)
    {
//#if MC < b1.0
        // No weather before Beta 1.5: no lightning.
//#elif MC < 1.0
        world.field_27172_i = ticks;
//#elif MC < 1.4
        world.lightningFlash = ticks;
//#elif MC < 1.8
        world.lastLightningBolt = ticks;
//#else
        world.setLastLightningBolt(ticks);
//#endif
    }

    /** EntityPlayer.inventorySlots (inventoryContainer from 1.4): the player's own inventory container. */
    public static Container inventoryContainer(EntityPlayer player)
    {
//#if MC < b1.0
        // Alpha's inventory screens hold their slots themselves: the player has no container.
        return null;
//#elif MC < 1.4
        return player.inventorySlots;
//#else
        return player.inventoryContainer;
//#endif
//#if MC >= 1.2
    }

//#endif
    /** Where from would respawn in world: its bed, if the bed is still there; else null. */
//#if MC >= 1.2 && MC < 1.8
    public static ChunkCoordinates verifyRespawn(World world, EntityPlayer from)
//#elif MC >= 1.8
    public static BlockPos verifyRespawn(World world, EntityPlayer from)
//#endif
//#if MC >= 1.2
    {
//#endif
//#if MC >= 1.2 && MC < 1.4
        return EntityPlayer.verifyRespawnCoordinates(world, from.getSpawnChunk());
//#elif MC >= 1.4 && MC < 1.8
        return EntityPlayer.verifyRespawnCoordinates(world, from.getBedLocation(), from.isSpawnForced());
//#elif MC >= 1.8
        return EntityPlayer.getBedSpawnLocation(world, from.getBedLocation(), from.isSpawnForced());
//#endif
//#if MC >= 1.2
    }

//#endif
    /** Gives to the bed spawn point of from (and from 1.4, whether it is forced). */
//#if MC >= 1.2
    public static void copyBedLocation(EntityPlayer to, EntityPlayer from)
    {
//#endif
//#if MC >= 1.2 && MC < 1.4
        to.setSpawnChunk(from.getSpawnChunk());
//#elif MC >= 1.4 && MC < 1.8
        to.setSpawnChunk(from.getBedLocation(), from.isSpawnForced());
//#elif MC >= 1.8
        to.setSpawnPoint(from.getBedLocation(), from.isSpawnForced());
//#endif
//#if MC >= 1.2
    }

//#endif
    /** EntityPlayer.getSpawnChunk (getBedLocation from 1.4): the bed spawn point, or null. */
//#if MC >= 1.2 && MC < 1.8
    public static ChunkCoordinates bedLocation(EntityPlayer player)
//#elif MC >= 1.8
    public static BlockPos bedLocation(EntityPlayer player)
//#endif
//#if MC >= 1.2
    {
//#endif
//#if MC >= 1.2 && MC < 1.4
        return player.getSpawnChunk();
//#elif MC >= 1.4
        return player.getBedLocation();
//#endif
    }

    /** Profiler.getNameOfLastSection: the name of the innermost section being profiled. */
//#if MC >= 1.3
    public static String lastSectionName(Profiler profiler)
    {
//#endif
//#if MC == 1.3.2
        return profiler.func_76322_c();
//#elif MC >= 1.4
        return profiler.getNameOfLastSection();
//#endif
//#if MC >= 1.3
    }

//#endif
    /** ModelBiped.setRotationAngles (1.4 adds the entity). */
    public static void setRotationAngles(ModelBiped model, float a, float b, float c, float d, float e, float scale, Entity entity)
    {
//#if MC < 1.4
        model.setRotationAngles(a, b, c, d, e, scale);
//#else
        model.setRotationAngles(a, b, c, d, e, scale, entity);
//#endif
    }

//#if MC < 1.3
    /** ItemStack.onDestroyBlock (onBlockDestroyed from 1.4): wears the tool that broke a block. */
//#elif MC < 1.7
    /** Whether thread is the integrated server's main thread (ThreadServerApplication; ThreadMinecraftServer from 1.4). */
//#else
    /** Whether thread is the integrated server's main thread (from 1.7 a plain Thread named "Server thread"). */
//#endif
//#if MC >= 1.3
    public static boolean isServerThread(Thread thread)
    {
//#endif
//#if MC == 1.3.2
        return thread instanceof ThreadServerApplication;
//#elif MC >= 1.4 && MC < 1.7
        return thread instanceof ThreadMinecraftServer;
//#elif MC >= 1.7
        return "Server thread".equals(thread.getName());
//#endif
//#if MC >= 1.3
    }

//#endif
    /** Puts entity, just moved into world, at or into a nether portal there (Teleporter; one per world from 1.4). */
//#if MC >= 1.3
    public static void placeInPortal(WorldServer world, Entity entity)
    {
//#endif
//#if MC == 1.3.2
        (new Teleporter()).placeInPortal(world, entity);
//#elif MC == 1.4.7
        world.func_85176_s().placeInPortal(entity, entity.posX, entity.posY, entity.posZ, entity.rotationYaw);
//#elif MC >= 1.5
//#if MC < 1.8
        world.getDefaultTeleporter().placeInPortal(entity, entity.posX, entity.posY, entity.posZ, entity.rotationYaw);
//#else
        world.getDefaultTeleporter().placeInPortal(entity, entity.rotationYaw);
//#endif
//#endif
//#if MC >= 1.3
    }

//#endif
    /** PlayerControllerMP.func_78748_a (setPlayerCapabilities from 1.4): flying and the like, from the game type. */
//#if MC >= 1.3
    public static void setPlayerCapabilities(PlayerControllerMP controller, EntityPlayer player)
    {
//#endif
//#if MC == 1.3.2
        controller.func_78748_a(player);
//#elif MC >= 1.4
        controller.setPlayerCapabilities(player);
//#endif
//#if MC >= 1.3
    }

//#endif
    /** ItemStack.onBlockDestroyed (func_150999_a, which takes the Block from 1.7): wears the tool that broke a block. */
    public static void onBlockDestroyed(ItemStack stack, World world, int blockId, int x, int y, int z, EntityPlayer player)
    {
//#if MC < b1.0
        stack.hitBlock(blockId, x, y, z);
//#elif MC < 1.3
        stack.onDestroyBlock(blockId, x, y, z, player);
//#elif MC < 1.4
        stack.func_77941_a(world, blockId, x, y, z, player);
//#elif MC < 1.7
        stack.onBlockDestroyed(world, blockId, x, y, z, player);
//#elif MC < 1.8
        stack.func_150999_a(world, Block.getBlockById(blockId), x, y, z, player);
//#else
        stack.onBlockDestroyed(world, Block.getBlockById(blockId), new BlockPos(x, y, z), player);
//#endif
    }

//#if MC >= b1.0
    /** Container.updateCraftingResults (detectAndSendChanges from 1.4): sends what changed to the watchers. */
    public static void detectAndSendChanges(Container container)
    {
//#if MC < 1.4
        container.updateCraftingResults();
//#else
        container.detectAndSendChanges();
//#endif
    }
//#endif

    /** Tile entities Tile Suppressor must never freeze: machinery that redstone or the player relies on. */
    public static boolean mustKeepTicking(TileEntity tileEntity)
    {
//#if MC < 1.4
        return false;
//#elif MC < 1.5
        return tileEntity instanceof TileEntityCommandBlock || tileEntity instanceof TileEntityBeacon;
//#else
        return tileEntity instanceof TileEntityCommandBlock || tileEntity instanceof TileEntityBeacon || tileEntity instanceof TileEntityHopper || tileEntity instanceof TileEntityComparator || tileEntity instanceof TileEntityDaylightDetector;
//#endif
    }

    /** Tile entities with nothing to open, so Tile Suppressor lets blocks be placed against them when frozen. */
    public static boolean hasNothingToOpen(TileEntity tileEntity)
    {
//#if MC < 1.4
        return false;
//#else
        return tileEntity instanceof TileEntitySkull;
//#endif
    }

    /** Container screens Inventory Tweaks treats like the inventory screen (sort key, shortcuts, settings button). */
    public static boolean isPlainInventoryScreen(GuiScreen screen)
    {
//#if MC < 1.4
        return false;
//#elif MC < 1.5
        return screen != null && (screen.getClass() == GuiRepair.class || screen.getClass() == GuiBeacon.class);
//#else
        return screen != null && (screen.getClass() == GuiRepair.class || screen.getClass() == GuiBeacon.class || screen.getClass() == GuiHopper.class);
//#endif
    }

    /** How far away vanilla draws a tile entity, squared: 64 blocks (from 1.4 a beacon's beam goes 256). */
    public static double renderDistanceSq(TileEntity tileEntity)
    {
//#if MC < 1.4
        return 4096.0D;
//#elif MC < 1.5
        return tileEntity.func_82115_m();
//#else
        return tileEntity.getMaxRenderDistanceSquared();
//#endif
//#if MC >= 1.3
    }

//#endif
    /** IntegratedPlayerList.hostPlayerData: the host player's saved data, which the integrated server keeps. */
//#if MC >= 1.3
    public static Field hostPlayerDataField()
    {
//#endif
//#if MC >= 1.3 && MC < 1.5
        return KirUtil.findField(IntegratedPlayerList.class, "tagsForLastWrittenPlayer");
//#elif MC >= 1.5
        return KirUtil.findField(IntegratedPlayerList.class, "hostPlayerData");
//#endif
    }

    /** PlayerControllerMP.prevBlockDamageMP: removed in 1.5. */
    public static Field prevBlockDamageField()
    {
//#if MC < 1.5
        return KirUtil.findField(PlayerControllerMP.class, "prevBlockDamageMP");
//#else
        return null;
//#endif
    }

//#if MC < 1.5
    /** GuiScreen.controlList: the screen's buttons. */
//#elif MC < 1.7
    /** GuiScreen.buttonList: the screen's buttons. */
//#else
    private static final Field BUTTON_LIST = KirUtil.findField(GuiScreen.class, "buttonList");

    /** GuiScreen.buttonList: the screen's buttons (protected from 1.7). */
//#endif
    public static List buttons(GuiScreen screen)
    {
//#if MC < 1.5
        return screen.controlList;
//#elif MC < 1.7
        return screen.buttonList;
//#else
        try
        {
            return (List)BUTTON_LIST.get(screen);
        }
        catch (IllegalAccessException var2)
        {
            throw new RuntimeException(var2);
        }
//#endif
    }

//#if MC < 1.5
    /** Binds an OpenGL texture by id. */
//#elif MC < 1.6
    /** Binds an OpenGL texture by id: 1.5 made RenderEngine.bindTexture(int) private, so this binds it and makes the engine forget its last texture. */
//#elif MC < 1.7
    /** Binds an OpenGL texture by id (the TextureManager keeps no bound texture of its own from 1.6). */
//#else
    /** Binds an OpenGL texture by id (the TextureManager keeps no bound texture of its own). */
//#endif
    public static void bindTexture(Minecraft mc, int texture)
    {
//#if MC < 1.5
        mc.renderEngine.bindTexture(texture);
//#else
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
//#endif
//#if MC == 1.5.2
        mc.renderEngine.resetBoundTexture();
//#endif
    }

    /** Points the cape vanilla draws on player (its cloakUrl) at a texture from addPlayerTexture, at vanillaCape, or at none (null). */
//#if MC < 1.6
    public static void setShownCape(EntityPlayer player, Object cape)
    {
//#endif
//#if MC < b1.0
        // Alpha draws no capes: Kirmod's player renderer draws this one (KirAlphaCape).
        KirAlphaCape.setShown((String)cape);
//#elif MC < 1.5
        player.playerCloakUrl = (String)cape;
//#elif MC < 1.6
        player.cloakUrl = (String)cape;
//#endif
//#if MC < 1.6
    }

    /** The cape vanilla would draw on player (its URL), for setShownCape. */
    public static Object vanillaCape(EntityPlayer player)
    {
//#endif
//#if MC < b1.0
        // Alpha players have no cape.
        return null;
//#elif MC < 1.5
        return player.cloakUrl;
//#elif MC < 1.6
        return "http://skins.minecraft.net/MinecraftCloaks/" + StringUtils.stripControlCodes(player.username) + ".png";
//#endif
//#if MC < 1.6
    }
//#endif

//#if MC < 1.8
    /** The ChunkCache a chunk is built from: a KirLitChunkCache, which adds Dynamic Lights' light. */
    public static ChunkCache newChunkCache(World world, int x0, int y0, int z0, int x1, int y1, int z1)
    {
        return new KirLitChunkCache(world, x0, y0, z0, x1, y1, z1);
    }
//#endif

//#if MC < 1.3
    /** An AxisAlignedBB from the pool (one static pool before 1.3, emptied by the main thread every tick). */
//#elif MC < 1.7
    /** An AxisAlignedBB from the calling thread's pool. */
//#else
    /** An AxisAlignedBB (1.7 has no pool: AxisAlignedBB.getBoundingBox makes a new one). */
//#endif
    public static AxisAlignedBB aabb(double x0, double y0, double z0, double x1, double y1, double z1)
    {
//#if MC < 1.3
        return AxisAlignedBB.getBoundingBoxFromPool(x0, y0, z0, x1, y1, z1);
//#elif MC < 1.5
        return AxisAlignedBB.getAABBPool().addOrModifyAABBInPool(x0, y0, z0, x1, y1, z1);
//#elif MC < 1.7
        return AxisAlignedBB.getAABBPool().getAABB(x0, y0, z0, x1, y1, z1);
//#elif MC < 1.8
        return AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
//#else
        return new AxisAlignedBB(x0, y0, z0, x1, y1, z1);
//#endif
    }

    /*
     * OptiFine's video settings (KirOptifine): the game's options enum, and GameSettings' calls on one of its options,
     * typed Object so shared code never names the enum (EnumOptions; GameSettings.Options from 1.7). OptiFine keeps the game's names for these.
     */
    public static Class optionsClass()
    {
//#if MC < b1.0
        // Alpha's options are numbered, with no enum (and there is no OptiFine for Alpha).
        return null;
//#elif MC < 1.7
        return EnumOptions.class;
//#else
        return GameSettings.Options.class;
//#endif
    }

    public static boolean isFloatOption(Object option)
    {
//#if MC < b1.0
        return false;
//#elif MC < 1.7
        return ((EnumOptions)option).getEnumFloat();
//#else
        return ((GameSettings.Options)option).getEnumFloat();
//#endif
    }

    /** The option's text, as its button shows it ("Fog: Fancy"). */
    public static String optionText(GameSettings settings, Object option)
    {
//#if MC < b1.0
        return "";
//#elif MC < 1.7
        return settings.getKeyBinding((EnumOptions)option);
//#else
        return settings.getKeyBinding((GameSettings.Options)option);
//#endif
    }

    /** The option's next value, as a click on its button gives. */
    public static void cycleOption(GameSettings settings, Object option)
    {
//#if MC < b1.0
        // Never called: optionsClass is null.
//#elif MC < 1.7
        settings.setOptionValue((EnumOptions)option, 1);
//#else
        settings.setOptionValue((GameSettings.Options)option, 1);
//#endif
    }

//#if MC < 1.7
    /** A slider option's value, 0 to 1. */
//#else
    /** A slider option's value, 0 to 1 (1.7's sliders have ranges of their own: normalized as its slider does). */
//#endif
    public static float optionFloat(GameSettings settings, Object option)
    {
//#if MC < b1.0
        return 0.0F;
//#elif MC < 1.7
        return settings.getOptionFloatValue((EnumOptions)option);
//#else
        GameSettings.Options var2 = (GameSettings.Options)option;
        return var2.normalizeValue(settings.getOptionFloatValue(var2));
//#endif
    }

    /** Sets a slider option's value, 0 to 1, as its slider does (to the option's range, snapped to its steps). */
    public static void setOptionFloat(GameSettings settings, Object option, float value)
    {
//#if MC < b1.0
        // Never called: optionsClass is null.
//#elif MC < 1.7
        settings.setOptionFloatValue((EnumOptions)option, value);
//#else
        GameSettings.Options var3 = (GameSettings.Options)option;
        settings.setOptionFloatValue(var3, var3.denormalizeValue(value));
//#endif
    }

    /** Whether F1 hides the HUD (GameSettings.hideGUI; Alpha has no F1). */
    public static boolean hideGUI(Minecraft mc)
    {
//#if MC < b1.0
        return false;
//#else
        return mc.gameSettings.hideGUI;
//#endif
    }

    /** Whether smooth lighting is on (0 off, 1 minimum, 2 maximum). */
    public static boolean smoothLighting(GameSettings settings)
    {
//#if MC < b1.0
        return false;
//#elif MC < 1.5
        return settings.ambientOcclusion;
//#else
        return settings.ambientOcclusion != 0;
//#endif
    }

    /** Removes the block at x, y, z, notifying its neighbours and the renderer. */
    public static boolean setBlockToAir(World world, int x, int y, int z)
    {
//#if MC < 1.5
        return world.setBlockWithNotify(x, y, z, 0);
//#elif MC < 1.8
        return world.setBlockToAir(x, y, z);
//#else
        return world.setBlockToAir(new BlockPos(x, y, z));
//#endif
    }

//#if MC < 1.5
    /** Block.stoneOvenIdle and Block.stoneOvenActive: the furnace, unlit and lit. */
//#elif MC < 1.7
    /** Block.furnaceIdle and Block.furnaceBurning: the furnace, unlit and lit. */
//#else
    /** The furnace, unlit and lit (Blocks.furnace and lit_furnace from 1.7). */
//#endif
    public static Block furnaceIdle()
    {
//#if MC < 1.5
        return Block.stoneOvenIdle;
//#elif MC < 1.7
        return Block.furnaceIdle;
//#else
        return Blocks.furnace;
//#endif
    }

    public static Block furnaceBurning()
    {
//#if MC < 1.5
        return Block.stoneOvenActive;
//#elif MC < 1.7
        return Block.furnaceBurning;
//#else
        return Blocks.lit_furnace;
//#endif
    }

//#if MC >= 1.3 && MC < 1.7
    /**
     * The logger the integrated server logs its start to: KirLocalGame's filter parks vanilla's server thread at
     * that line. Until 1.5, MinecraftServer.logger. From 1.5 the integrated server logs through its own LogAgent,
     * which writes to the "Minecraft-Server" logger; that logger is held here, as java.util.logging would forget it
     * (and the filter) otherwise.
     */
    public static Logger serverLogger()
    {
//#endif
//#if MC >= 1.3 && MC < 1.5
        return MinecraftServer.logger;
//#elif MC >= 1.5 && MC < 1.7
        return SERVER_LOGGER;
//#endif
//#if MC >= 1.3 && MC < 1.7
    }

//#endif
    /** Whether an adventure mode player may break the block at x, y, z: never in 1.3.2, with the right tool from 1.4. */
    public static boolean adventureMayBreak(EntityPlayer player, int x, int y, int z)
    {
//#if MC < 1.4
        return false;
//#elif MC < 1.6
        return player.canCurrentToolHarvestBlock(x, y, z);
//#elif MC < 1.8
        return player.isCurrentToolAdventureModeExempt(x, y, z);
//#else
        ItemStack var4 = player.getCurrentEquippedItem();
        return player.isAllowEdit() || var4 != null && var4.canDestroy(player.worldObj.getBlockState(new BlockPos(x, y, z)).getBlock());
//#endif
    }

    /**
     * Binds the block texture atlas and returns the texture coordinates (u0, v0, u1, v1) of block's texture for
     * a side and metadata: an icon of the stitched map from 1.5, from 1.8 the first face of that side in the block's
     * model (its particle texture if it has none).
     */
    public static float[] blockIconUV(Minecraft mc, Block block, int side, int meta)
    {
//#if MC < 1.6
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/terrain.png"));
//#endif
//#if MC < 1.5
        return tileUV(block.getBlockTextureFromSideAndMetadata(side, meta));
//#elif MC >= 1.6
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
//#endif
//#if MC >= 1.5 && MC < 1.8
        return iconUV(block.getIcon(side, meta));
//#elif MC >= 1.8
        IBlockState var4 = block.getStateFromMeta(meta);
        BlockModelShapes var5 = mc.getBlockRendererDispatcher().getBlockModelShapes();
        List var6 = var5.getModelForState(var4).getFaceQuads(EnumFacing.getFront(side));

        if (var6.isEmpty())
        {
            return iconUV(var5.getTexture(var4));
        }

        // The face's texture coordinates are in its vertex data: 7 ints a vertex (x, y, z, colour, u, v, light).
        int[] var7 = ((BakedQuad)var6.get(0)).getVertexData();
        float[] var8 = new float[] {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

        for (int var9 = 0; var9 + 6 < var7.length; var9 += 7)
        {
            float var10 = Float.intBitsToFloat(var7[var9 + 4]);
            float var11 = Float.intBitsToFloat(var7[var9 + 5]);
            var8[0] = Math.min(var8[0], var10);
            var8[1] = Math.min(var8[1], var11);
            var8[2] = Math.max(var8[2], var10);
            var8[3] = Math.max(var8[3], var11);
        }

        return var8;
//#endif
    }

    /** Like blockIconUV, for an item's icon. */
    public static float[] itemIconUV(Minecraft mc, Item item, int damage)
    {
//#if MC < 1.6
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/gui/items.png"));
//#endif
//#if MC < b1.0
        return tileUV(item.getIconIndex(new ItemStack(item.shiftedIndex, 1, damage)));
//#elif MC < 1.5
        return tileUV(item.getIconFromDamage(damage));
//#elif MC >= 1.6 && MC < 1.8
        mc.getTextureManager().bindTexture(TextureMap.locationItemsTexture);
//#elif MC >= 1.8
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
//#endif
//#if MC >= 1.5 && MC < 1.8
        return iconUV(item.getIconFromDamage(damage));
//#elif MC >= 1.8
        return iconUV(mc.getRenderItem().getItemModelMesher().getParticleIcon(item, damage));
//#endif
    }

//#if MC < 1.5
    private static float[] tileUV(int tile)
//#elif MC < 1.7
    private static float[] iconUV(Icon icon)
//#elif MC < 1.8
    private static float[] iconUV(IIcon icon)
//#else
    private static float[] iconUV(TextureAtlasSprite icon)
//#endif
    {
//#if MC < 1.5
        float var1 = (float)(tile % 16) / 16.0F;
        float var2 = (float)(tile / 16) / 16.0F;
        return new float[] {var1, var2, var1 + 0.0625F, var2 + 0.0625F};
//#else
        return icon == null ? new float[] {0.0F, 0.0F, 1.0F, 1.0F} : new float[] {icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV()};
//#endif
    }

    /** The game's folder, .minecraft (mc.mcDataDir from 1.6). */
    public static File gameDir()
    {
//#if MC < 1.6
        return Minecraft.getMinecraftDir();
//#else
        return Minecraft.getMinecraft().mcDataDir;
//#endif
    }

    /** Whether the game runs on macOS (Minecraft.getOs; Util.getOSType from 1.6). */
    public static boolean isMac()
    {
//#if MC < 1.3
        return System.getProperty("os.name").toLowerCase().contains("mac");
//#elif MC < 1.6
        return Minecraft.getOs() == EnumOS.MACOS;
//#elif MC < 1.7
        return Util.getOSType() == EnumOS.MACOS;
//#else
        return Util.getOSType() == Util.EnumOS.OSX;
//#endif
    }

    /** Whether the game runs on Windows. */
    public static boolean isWindows()
    {
//#if MC < 1.3
        return System.getProperty("os.name").toLowerCase().contains("win");
//#elif MC < 1.6
        return Minecraft.getOs() == EnumOS.WINDOWS;
//#elif MC < 1.7
        return Util.getOSType() == EnumOS.WINDOWS;
//#else
        return Util.getOSType() == Util.EnumOS.WINDOWS;
//#endif
    }
//#if MC >= 1.6

    private static final Field GAME_PAUSED = KirUtil.findField(Minecraft.class, "isGamePaused");
//#endif

    /** Whether singleplayer is paused by a menu (Minecraft.isGamePaused, a private field). */
    public static boolean isGamePaused(Minecraft mc)
    {
//#if MC < 1.6
        return mc.isGamePaused;
//#elif MC < 1.7
        try
        {
            return GAME_PAUSED != null && GAME_PAUSED.getBoolean(mc);
        }
        catch (IllegalAccessException var2)
        {
            return false;
        }
//#else
        return KirUtil.getBoolean(GAME_PAUSED, mc, false);
//#endif
    }

    /** The launcher's session (private from 1.6). */
    public static Session session(Minecraft mc)
    {
//#if MC < 1.6
        return mc.session;
//#else
        return mc.getSession();
//#endif
    }

    /** The session id the launcher gave the game ("token:ACCESS_TOKEN:UUID" when logged in), or null. */
    public static String sessionId(Minecraft mc)
    {
//#if MC < 1.6
        return mc.session != null ? mc.session.sessionId : null;
//#else
        return mc.getSession() != null ? mc.getSession().getSessionID() : null;
//#endif
    }

//#if MC < 1.3
    /** Says message to player in chat: before 1.3 only this client's own player has a chat to say it in. */
//#elif MC < 1.7
    /** Says message to player in chat (a ChatMessageComponent from 1.6, an IChatComponent from 1.7). */
//#else
    /** Says message to player in chat (an IChatComponent from 1.7). */
//#endif
    public static void sendChat(EntityPlayer player, String message)
    {
//#if MC < 1.3
        Minecraft var2 = ModLoader.getMinecraftInstance();

        if (var2 != null && player == var2.thePlayer && var2.ingameGUI != null)
        {
            printChat(var2, message);
        }
//#elif MC < 1.6
        player.sendChatToPlayer(message);
//#elif MC < 1.7
        player.sendChatToPlayer(ChatMessageComponent.createFromText(message));
//#else
        player.addChatMessage(new ChatComponentText(message));
//#endif
    }

    /** A translated message with its arguments filled in, as the game's commands say them. */
    public static String translate(String key, Object ... args)
    {
//#if MC < b1.0
        // Alpha has no translations: the key, then its arguments.
        StringBuilder var2 = new StringBuilder(key);

        for (int var3 = 0; var3 < args.length; ++var3)
        {
            var2.append(var3 == 0 ? ": " : ", ").append(args[var3]);
        }

        return var2.toString();
//#elif MC < 1.6
        return StringTranslate.getInstance().translateKeyFormat(key, args);
//#else
        return StatCollector.translateToLocalFormatted(key, args);
//#endif
    }

    /** The name an item stack is given in chat (Item.func_77653_i; getItemStackDisplayName from 1.7). */
    public static String itemDisplayName(ItemStack stack)
    {
//#if MC < 1.0
        return itemName(stack, (EntityPlayer)null);
//#elif MC < 1.1
        return Item.itemsList[stack.itemID].func_40397_d(stack);
//#elif MC < 1.3
        return Item.itemsList[stack.itemID].getItemDisplayName(stack);
//#elif MC < 1.6
        return Item.itemsList[stack.itemID].func_77653_i(stack);
//#elif MC < 1.7
        return Item.itemsList[stack.itemID].getItemStackDisplayName(stack);
//#else
        return stack.getItem().getItemStackDisplayName(stack);
//#endif
    }

    /** An entity's health: a whole number of half hearts until 1.6, a float on EntityLivingBase from 1.6. */
//#if MC < 1.6
    public static float health(EntityLiving entity)
//#else
    public static float health(EntityLivingBase entity)
//#endif
    {
//#if MC < 1.2.4
        return (float)entity.health;
//#elif MC < 1.6
        return (float)entity.getHealth();
//#else
        return entity.getHealth();
//#endif
    }

//#if MC < 1.6
    public static void setHealth(EntityLiving entity, float health)
//#else
    public static void setHealth(EntityLivingBase entity, float health)
//#endif
    {
//#if MC < 1.0
        entity.health = (int)health;
//#elif MC < 1.6
        entity.setEntityHealth((int)health);
//#else
        entity.setHealth(health);
//#endif
    }

    /** The entity the view is drawn from (Minecraft.renderViewEntity, private from 1.8; Alpha's is the player). */
    public static Entity viewEntity(Minecraft mc)
    {
//#if MC < b1.0
        return mc.thePlayer;
//#elif MC < 1.8
        return mc.renderViewEntity;
//#else
        return mc.getRenderViewEntity();
//#endif
    }

    /** An entity's bounding box (private from 1.8). */
    public static AxisAlignedBB boundingBox(Entity entity)
    {
//#if MC < 1.8
        return entity.boundingBox;
//#else
        return entity.getEntityBoundingBox();
//#endif
    }

    /** Points the view at entity (Minecraft.renderViewEntity: an EntityLiving, an EntityLivingBase from 1.6). */
    public static void setViewEntity(Minecraft mc, Entity entity)
    {
//#if MC < b1.0
        // Alpha always draws from the player: nothing to point.
//#elif MC < 1.6
        mc.renderViewEntity = (EntityLiving)entity;
//#else
//#if MC < 1.8
        mc.renderViewEntity = (EntityLivingBase)entity;
//#else
        mc.setRenderViewEntity(entity);
//#endif
    }

//#endif
    /** Whether the player looks at a block (MovingObjectPosition.MovingObjectType.BLOCK from 1.7). */
//#if MC >= 1.6
    public static boolean isBlockHit(MovingObjectPosition target)
    {
//#endif
//#if MC == 1.6.4
        return target != null && target.typeOfHit == EnumMovingObjectType.TILE;
//#elif MC >= 1.7
        return target != null && target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
//#endif
//#if MC >= 1.6
    }

//#endif
    /* Textures: resources of the resource packs, by ResourceLocation, held by the TextureManager (as from 1.6). */
//#if MC >= 1.6

    /** Texture paths from before 1.6 and where 1.6 put them. */
    private static final String[] TEXTURE_PATHS = new String[] {
        "/gui/gui.png", "textures/gui/widgets.png",
        "/gui/background.png", "textures/gui/options_background.png",
        "/title/mclogo.png", "textures/gui/title/minecraft.png",
        "/gui/container.png", "textures/gui/container/generic_54.png",
        "/gui/furnace.png", "textures/gui/container/furnace.png",
        "/gui/trap.png", "textures/gui/container/dispenser.png",
        "/gui/crafting.png", "textures/gui/container/crafting_table.png",
        "/gui/inventory.png", "textures/gui/container/inventory.png",
        "/gui/enchant.png", "textures/gui/container/enchanting_table.png",
        "/gui/alchemy.png", "textures/gui/container/brewing_stand.png",
        "/gui/trading.png", "textures/gui/container/villager.png",
        "/gui/allitems.png", "textures/gui/container/creative_inventory/tabs.png",
        "/gui/creative_inv/list_items.png", "textures/gui/container/creative_inventory/tab_items.png",
        "/gui/creative_inv/search.png", "textures/gui/container/creative_inventory/tab_item_search.png",
        "/gui/creative_inv/survival_inv.png", "textures/gui/container/creative_inventory/tab_inventory.png",
        "/gui/repair.png", "textures/gui/container/anvil.png",
        "/gui/beacon.png", "textures/gui/container/beacon.png",
        "/gui/hopper.png", "textures/gui/container/hopper.png",
        "/gui/horse.png", "textures/gui/container/horse.png",
        "/mob/char.png", "textures/entity/steve.png",
        "/terrain.png", "textures/atlas/blocks.png",
        "/gui/items.png", "textures/atlas/items.png",
        // Inventory Tweaks' own button, in the resource domain the original mod gave it from 1.6.
        "/gui/button10px.png", "inventorytweaks:textures/gui/button10px.png"
    };

    private static final Map TEXTURE_PATH_MAP = new HashMap();

    static
    {
        for (int var0 = 0; var0 < TEXTURE_PATHS.length; var0 += 2)
        {
            TEXTURE_PATH_MAP.put(TEXTURE_PATHS[var0], TEXTURE_PATHS[var0 + 1]);
        }
//#endif
    }

//#if MC < 1.7
    /**
     * A vanilla texture's path in this version, from its path before 1.6 ("/gui/gui.png"; Kirmod's own are
     * "/kirmod/..."): the same before 1.6. From 1.6 textures are resource pack resources ("textures/gui/widgets.png").
     */
//#else
    /** A vanilla texture's path in this version, from its path before 1.6 ("/gui/gui.png"; Kirmod's own are "/kirmod/..."). */
//#endif
    public static String texturePath(String path)
    {
//#if MC < 1.6
        return path;
//#else
        String var1 = (String)TEXTURE_PATH_MAP.get(path);
        return var1 != null ? var1 : (path.startsWith("/") ? path.substring(1) : path);
//#endif
    }

//#if MC < 1.6
    /** Whether the game's textures can be read and bound yet (the render engine and texture packs are made). */
//#else
    private static ResourceLocation location(String path)
    {
        return new ResourceLocation(texturePath(path));
    }

    /** Whether a path is one of Kirmod's own images, which the game jar has outside assets/ ("/kirmod/..."). */
    private static boolean isOwn(String path)
    {
        return path.startsWith("/kirmod/");
    }

//#endif
    /** Whether the game's textures can be read and bound yet. */
    public static boolean texturesReady(Minecraft mc)
    {
//#if MC < a1.2
        return mc.renderEngine != null;
//#elif MC < 1.6
        return mc.renderEngine != null && mc.texturePackList != null;
//#else
        return mc.getTextureManager() != null && mc.getResourceManager() != null;
//#endif
    }

    /** The GL texture of a texture of the selected packs (or the game) by its path before 1.6, loaded if needed. */
    public static int textureId(Minecraft mc, String path)
    {
//#if MC < 1.6
        return mc.renderEngine.getTexture(path);
//#else
        TextureManager var2 = mc.getTextureManager();
        ResourceLocation var3 = location(path);
//#endif
//#if MC == 1.6.4
        Object var4 = var2.getTexture(var3);
//#elif MC >= 1.7
        ITextureObject var4 = var2.getTexture(var3);
//#endif
//#if MC >= 1.6

        if (var4 == null)
        {
            if (isOwn(path))
            {
                var2.loadTexture(var3, new OwnTexture(path));
            }
            else
            {
                var2.bindTexture(var3);
            }

            var4 = var2.getTexture(var3);
        }

//#endif
//#if MC == 1.6.4
        return var4 != null ? ((TextureObject)var4).getGlTextureId() : TextureUtil.missingTexture.getGlTextureId();
//#elif MC >= 1.7
        return var4 != null ? var4.getGlTextureId() : TextureUtil.missingTexture.getGlTextureId();
//#endif
    }

    /** Binds a texture of the selected pack (or the game) by its path before 1.6. */
    public static void bindTexture(Minecraft mc, String path)
    {
//#if MC < 1.6
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture(path));
//#else
        if (isOwn(path))
        {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId(mc, path));
        }
        else
        {
            mc.getTextureManager().bindTexture(location(path));
        }
//#endif
    }

    /**
     * A file of the selected texture pack (resource packs from 1.6; the game's if the pack hasn't got it, as packs do)
     * by its path before 1.6; null if none has it. From 1.6 Kirmod's own files, which a pack may replace as
     * assets/minecraft/kirmod/..., come from the mod itself otherwise.
     */
    public static InputStream packResource(Minecraft mc, String path)
    {
        try
        {
//#if MC < a1.2
            return KirPackList.resource(path);
//#elif MC < b1.0
            return mc.texturePackList.selectedTexturePack.func_6481_a(path);
//#elif MC < 1.3
            return mc.texturePackList.selectedTexturePack.getResourceAsStream(path);
//#elif MC < 1.6
            return mc.texturePackList.getSelectedTexturePack().getResourceAsStream(path);
//#else
            return mc.getResourceManager().getResource(location(path)).getInputStream();
//#endif
        }
        catch (Exception var3)
        {
//#if MC < 1.6
            return null;
//#else
            return isOwn(path) ? KirCompat.class.getResourceAsStream(path) : null;
//#endif
        }
    }

    /** Whether the selected pack (or the game) has that file. */
    public static boolean hasPackResource(Minecraft mc, String path)
    {
        InputStream var2 = packResource(mc, path);

        if (var2 == null)
        {
            return false;
        }

        try
        {
            var2.close();
        }
        catch (IOException var4)
        {
            ;
        }

        return true;
    }

    /** The selected resource packs (their names, in order), to notice a change (compare with equals). */
    public static Object selectedPack(Minecraft mc)
    {
//#if MC < a1.2
        // Alpha 1.1.2 has no texture packs: Kirmod's (KirPackList).
        return KirPackList.selected();
//#elif MC < 1.3
        return mc.texturePackList.selectedTexturePack;
//#elif MC < 1.6
        return mc.texturePackList.getSelectedTexturePack();
//#elif MC < 1.7
        return String.valueOf(mc.gameSettings.skin);
//#else
        return String.valueOf(mc.gameSettings.resourcePacks);
//#endif
    }

    /** A new GL texture holding image. */
    public static int newTexture(Minecraft mc, BufferedImage image)
    {
//#if MC < 1.6
        return mc.renderEngine.allocateAndSetupTexture(image);
//#else
        return TextureUtil.uploadTextureImage(TextureUtil.glGenTextures(), image);
//#endif
    }

    public static void deleteTexture(Minecraft mc, int texture)
    {
//#if MC < 1.6
        mc.renderEngine.deleteTexture(texture);
//#elif MC < 1.7
        GL11.glDeleteTextures(texture);
//#else
        TextureUtil.deleteTexture(texture);
//#endif
    }

//#if MC < 1.0
    /** Nothing: Beta 1.7.3 has no lightmap (light is worked out per vertex). */
//#elif MC < 1.6
    /** Overwrites EntityRenderer's lightmap (its field lightmapTexture: the GL texture until 1.6) with 16 x 16 colors. */
//#elif MC < 1.7
    /** Overwrites EntityRenderer's lightmap (its field lightmapTexture: a DynamicTexture from 1.6) with 16 x 16 colors. */
//#else
    /** Overwrites EntityRenderer's lightmap (its field lightmapTexture, a DynamicTexture) with 16 x 16 colors. */
//#endif
    public static void uploadLightmap(Minecraft mc, Field lightmapTexture, int[] colors)
    {
//#if MC >= 1.0
        try
        {
//#endif
//#if MC >= 1.0 && MC < 1.6
            mc.renderEngine.createTextureFromBytes(colors, 16, 16, lightmapTexture.getInt(mc.entityRenderer));
//#elif MC >= 1.6 && MC < 1.8
            DynamicTexture var3 = (DynamicTexture)lightmapTexture.get(mc.entityRenderer);
            System.arraycopy(colors, 0, var3.getTextureData(), 0, 256);
            var3.updateDynamicTexture();
//#elif MC >= 1.8
            // 1.8 uploads it bound in place of the block atlas, which the world is drawn with next: put that back.
            int var5 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            DynamicTexture var3 = (DynamicTexture)lightmapTexture.get(mc.entityRenderer);
            System.arraycopy(colors, 0, var3.getTextureData(), 0, 256);
            var3.updateDynamicTexture();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, var5);
//#endif
//#if MC >= 1.0
        }
        catch (IllegalAccessException var4)
        {
            ;
        }
//#endif
    }

    /** RenderItem.renderItemIntoGUI (it takes the TextureManager from 1.6). */
    public static void renderItemIntoGUI(RenderItem renderer, Minecraft mc, ItemStack stack, int x, int y)
    {
//#if MC < 1.6
        renderer.renderItemIntoGUI(mc.fontRenderer, mc.renderEngine, stack, x, y);
//#elif MC < 1.8
        renderer.renderItemIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
//#else
        renderer.renderItemIntoGUI(stack, x, y);
//#endif
    }

    /** RenderItem.renderItemOverlayIntoGUI: the stack size and damage bar. */
    public static void renderItemOverlayIntoGUI(RenderItem renderer, Minecraft mc, ItemStack stack, int x, int y)
    {
//#if MC < 1.6
        renderer.renderItemOverlayIntoGUI(mc.fontRenderer, mc.renderEngine, stack, x, y);
//#elif MC < 1.8
        renderer.renderItemOverlayIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
//#else
        renderer.renderItemOverlays(mc.fontRenderer, stack, x, y);
//#endif
    }

    /** Prints message in the chat, for the player only (GuiNewChat.printChatMessage takes a chat component from 1.7). */
    public static void printChat(Minecraft mc, String message)
    {
//#if MC < 1.3
        mc.ingameGUI.addChatMessage(message);
//#elif MC < 1.7
        mc.ingameGUI.getChatGUI().printChatMessage(message);
//#elif MC < 1.8
        mc.ingameGUI.getChatGUI().func_146227_a(new ChatComponentText(message));
//#else
        mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(message));
//#endif
    }

//#if MC < 1.6
    /* Skins and capes (KirSkins, KirCapes): until 1.6 the game draws them from its downloaded images, by URL. */
//#else
    /** One of Kirmod's own images as a texture: read through the resource packs (see packResource) at every reload. */
    private static class OwnTexture extends AbstractTexture
    {
        private final String path;
//#endif

//#if MC < 1.6
    private static final Field DOWNLOADED_IMAGES = KirUtil.findField(RenderEngine.class, "urlToImageDataMap");
//#else
        OwnTexture(String path)
        {
            this.path = path;
        }
//#endif

//#if MC < 1.6
    /** Whether skins and capes can be swapped: the game's downloaded images can be reached. */
//#elif MC < 1.7
        public void loadTexture(ResourceManager par1ResourceManager) throws IOException
//#else
        public void loadTexture(IResourceManager par1ResourceManager) throws IOException
//#endif
//#if MC >= 1.6
        {
            InputStream var2 = packResource(Minecraft.getMinecraft(), this.path);

            if (var2 == null)
            {
                throw new IOException("Not found: " + this.path);
            }

            try
            {
                BufferedImage var3 = ImageIO.read(var2);

                if (var3 == null)
                {
                    throw new IOException("Not an image: " + this.path);
                }

                TextureUtil.uploadTextureImage(this.getGlTextureId(), var3);
            }
            finally
            {
                var2.close();
            }
        }
    }

    /*
     * Skins and capes (KirSkins, KirCapes): from 1.7 a player draws its skin from its locationSkin and its cape from its
     * locationCape (none while it is null), textures of the TextureManager the skin manager sets.
     */

//#if MC < 1.8
    private static final Field SKIN_LOCATION = KirUtil.findField(AbstractClientPlayer.class, "locationSkin");
    private static final Field CAPE_LOCATION = KirUtil.findField(AbstractClientPlayer.class, "locationCape");
//#else
    /*
     * From 1.8 they are the player's NetworkPlayerInfo's (the tab list entry), which loads them when first asked:
     * a skin put back to null loads the account's skin again (playerTexturesLoaded).
     */
    private static final Field SKIN_LOCATION = KirUtil.findField(NetworkPlayerInfo.class, "locationSkin");
    private static final Field CAPE_LOCATION = KirUtil.findField(NetworkPlayerInfo.class, "locationCape");
    private static final Field TEXTURES_LOADED = KirUtil.findField(NetworkPlayerInfo.class, "playerTexturesLoaded");
    private static final java.lang.reflect.Method PLAYER_INFO = KirUtil.findMethod(AbstractClientPlayer.class, "getPlayerInfo", new Class[0]);

    /** The NetworkPlayerInfo that holds player's skin and cape, or null (not a client player, or not in the list yet). */
    private static Object textureHolder(EntityPlayer player)
    {
        try
        {
            return player instanceof AbstractClientPlayer && PLAYER_INFO != null ? PLAYER_INFO.invoke(player, new Object[0]) : null;
        }
        catch (Exception var2)
        {
            return null;
        }
    }
//#endif
//#endif
//#if MC == 1.6.4
    private static final Field CAPE_IMAGE = KirUtil.findField(AbstractClientPlayer.class, "downloadImageCape");
    private static final Field TEXTURE_OBJECTS = KirUtil.findField(TextureManager.class, "mapTextureObjects");
//#endif

//#if MC == 1.6.4
    /** No cape: an image that is never uploaded, so the player draws none. */
    private static final PlayerTexture NO_CAPE = new PlayerTexture((ResourceLocation)null, new PlayerImage((BufferedImage)null));
//#elif MC >= 1.7
    /** Each player's own cape, from before Kirmod changed it; NO_CAPE for none. */
    private static final Map VANILLA_CAPES = new WeakHashMap();
    private static final Object NO_CAPE = new Object();
//#endif

//#if MC == 1.6.4
    /** Each player's own cape, from before Kirmod changed it. */
    private static final Map VANILLA_CAPES = new WeakHashMap();

    /** A skin or cape texture: where the TextureManager has it, and the image. */
    private static class PlayerTexture
//#elif MC >= 1.7
    public static boolean canSwapPlayerTextures(Minecraft mc)
//#endif
//#if MC >= 1.6
    {
//#endif
//#if MC == 1.6.4
        final ResourceLocation location;
        final ThreadDownloadImageData image;

        PlayerTexture(ResourceLocation location, ThreadDownloadImageData image)
        {
            this.location = location;
            this.image = image;
        }
//#elif MC >= 1.7 && MC < 1.8
        return SKIN_LOCATION != null && CAPE_LOCATION != null && mc.getTextureManager() != null;
//#elif MC >= 1.8
        return SKIN_LOCATION != null && CAPE_LOCATION != null && TEXTURES_LOADED != null && PLAYER_INFO != null && mc.getTextureManager() != null;
//#endif
//#if MC >= 1.6
    }

//#endif
//#if MC == 1.6.4
    /** A downloaded skin or cape image that is already there: uploaded when the TextureManager loads it, no download. */
    private static class PlayerImage extends ThreadDownloadImageData
    {
        PlayerImage(BufferedImage image)
        {
            super((String)null, (ResourceLocation)null, (IImageBuffer)null);

            if (image != null)
            {
                this.getBufferedImage(image);
            }
        }

        public void loadTexture(ResourceManager par1ResourceManager)
        {
            this.getGlTextureId();
        }
    }

    /** Whether skins and capes can be swapped. */
//#endif
//#if MC < 1.7
    public static boolean canSwapPlayerTextures(Minecraft mc)
    {
//#endif
//#if MC < 1.6
        return DOWNLOADED_IMAGES != null && mc.renderEngine != null;
//#elif MC < 1.7
        return SKIN_LOCATION != null && CAPE_LOCATION != null && CAPE_IMAGE != null && TEXTURE_OBJECTS != null && mc.getTextureManager() != null;
//#endif
//#if MC < 1.7
    }

//#endif
    /** Adds image to the game's textures under key; returns what setPlayerSkin and setShownCape take (its location). */
    public static Object addPlayerTexture(Minecraft mc, String key, BufferedImage image) throws Exception
    {
//#if MC < 1.6
        ((Map)DOWNLOADED_IMAGES.get(mc.renderEngine)).put(key, newImageData(image));
        return key;
//#elif MC < 1.7
        PlayerTexture var3 = new PlayerTexture(new ResourceLocation("kirmod/players/" + key.toLowerCase().replaceAll("[^a-z0-9._-]", "_")), new PlayerImage(image));
        mc.getTextureManager().loadTexture(var3.location, var3.image);
//#else
        ResourceLocation var3 = new ResourceLocation("kirmod/players/" + key.toLowerCase().replaceAll("[^a-z0-9._-]", "_"));
        mc.getTextureManager().loadTexture(var3, new DynamicTexture(image));
//#endif
//#if MC >= 1.6
        return var3;
//#endif
    }

//#if MC < 1.6
    /** Whether the game still has it: the world releases a player's images when it unloads them. */
//#elif MC < 1.7
    /** Whether the game still has it. */
//#endif
    public static boolean hasPlayerTexture(Minecraft mc, Object texture)
    {
//#if MC < 1.6
        try
        {
            return ((Map)DOWNLOADED_IMAGES.get(mc.renderEngine)).containsKey(texture);
        }
        catch (Exception var3)
        {
            return true;
        }
//#elif MC < 1.7
        return !(texture instanceof PlayerTexture) || mc.getTextureManager().getTexture(((PlayerTexture)texture).location) != null;
//#else
        return !(texture instanceof ResourceLocation) || mc.getTextureManager().getTexture((ResourceLocation)texture) != null;
//#endif
    }

    public static void removePlayerTexture(Minecraft mc, Object texture) throws Exception
    {
//#if MC < 1.6
        ThreadDownloadImageData var2 = (ThreadDownloadImageData)((Map)DOWNLOADED_IMAGES.get(mc.renderEngine)).remove(texture);
//#elif MC < 1.7
        if (texture instanceof PlayerTexture)
//#else
        if (texture instanceof ResourceLocation)
//#endif
//#if MC >= 1.6
        {
//#endif
//#if MC == 1.6.4
            TextureObject var2 = (TextureObject)((Map)TEXTURE_OBJECTS.get(mc.getTextureManager())).remove(((PlayerTexture)texture).location);
//#endif

//#if MC < 1.6
        if (var2 != null && var2.textureName >= 0)
        {
            mc.renderEngine.deleteTexture(var2.textureName);
//#elif MC < 1.7
            if (var2 != null)
            {
                GL11.glDeleteTextures(var2.getGlTextureId());
            }
//#elif MC < 1.8
            mc.getTextureManager().func_147645_c((ResourceLocation)texture);
//#else
            mc.getTextureManager().deleteTexture((ResourceLocation)texture);
//#endif
        }
    }

//#if MC < 1.6
    /**
     * An image-map entry that is already loaded. ThreadDownloadImageData's constructor starts a download thread,
     * so the object is allocated without running it and its fields are set by hand.
     */
    private static ThreadDownloadImageData newImageData(BufferedImage image) throws Exception
    {
        Class var1 = Class.forName("sun.misc.Unsafe");
        Field var2 = var1.getDeclaredField("theUnsafe");
        var2.setAccessible(true);
        Method var3 = var1.getMethod("allocateInstance", new Class[] {Class.class});
        ThreadDownloadImageData var4 = (ThreadDownloadImageData)var3.invoke(var2.get((Object)null), new Object[] {ThreadDownloadImageData.class});
        var4.image = image;
        var4.referenceCount = 1;
        var4.textureName = -1;
        var4.textureSetupComplete = false;
        return var4;
    }

    /** The skin the game draws player with (its skinUrl), to hand back to setPlayerSkin. */
//#elif MC < 1.7
    /** The skin the game draws player with (its locationSkin), to hand back to setPlayerSkin. */
//#endif
    public static Object playerSkin(EntityPlayer player)
    {
//#if MC < 1.6
        return player.skinUrl;
//#else
        try
        {
//#if MC < 1.8
            return player instanceof AbstractClientPlayer ? SKIN_LOCATION.get(player) : null;
//#else
            Object var1 = textureHolder(player);
            return var1 != null ? SKIN_LOCATION.get(var1) : null;
//#endif
        }
        catch (Exception var2)
        {
            return null;
        }
//#endif
    }

    /** Points player's skin at a texture from addPlayerTexture, or back at what playerSkin gave. */
    public static void setPlayerSkin(EntityPlayer player, Object skin)
    {
//#if MC < 1.6
        player.skinUrl = (String)skin;
//#else
        try
        {
//#endif
//#if MC == 1.6.4
            if (player instanceof AbstractClientPlayer)
//#elif MC >= 1.7 && MC < 1.8
            if (player instanceof AbstractClientPlayer && SKIN_LOCATION.get(player) != skin)
//#elif MC >= 1.8
            Object var4 = textureHolder(player);

            if (var4 != null && SKIN_LOCATION.get(var4) != skin)
//#endif
//#if MC >= 1.6
            {
//#endif
//#if MC == 1.6.4
                SKIN_LOCATION.set(player, skin instanceof PlayerTexture ? ((PlayerTexture)skin).location : skin);
//#elif MC >= 1.7 && MC < 1.8
                SKIN_LOCATION.set(player, skin);
//#elif MC >= 1.8
                SKIN_LOCATION.set(var4, skin);

                if (skin == null)
                {
                    TEXTURES_LOADED.setBoolean(var4, false);
                }
//#endif
//#if MC >= 1.6
            }
        }
        catch (Exception var3)
        {
            ;
        }
//#endif
    }

//#if MC < 1.6
    /** Whether the player looks at a block (MovingObjectPosition.typeOfHit: EnumMovingObjectType.TILE; MovingObjectType.BLOCK from 1.7). */
    public static boolean isBlockHit(MovingObjectPosition target)
//#elif MC < 1.7
    /**
     * Points the cape vanilla draws on player at a texture from addPlayerTexture, at vanillaCape, or at none (null).
     */
//#else
    /** Points the cape vanilla draws on player at a texture from addPlayerTexture, at vanillaCape, or at none (null). */
//#endif
//#if MC >= 1.6
    public static void setShownCape(EntityPlayer player, Object cape)
//#endif
    {
//#if MC < b1.0
        return target != null && target.typeOfHit == 0;
//#elif MC < 1.6
        return target != null && target.typeOfHit == EnumMovingObjectType.TILE;
//#else
        if (!(player instanceof AbstractClientPlayer))
        {
            return;
        }

        vanillaCape(player);
//#endif
//#if MC == 1.6.4
        PlayerTexture var2 = cape instanceof PlayerTexture ? (PlayerTexture)cape : NO_CAPE;
//#endif
//#if MC >= 1.6

        try
        {
//#endif
//#if MC == 1.6.4
            CAPE_LOCATION.set(player, var2.location);
            CAPE_IMAGE.set(player, var2.image);
//#elif MC >= 1.7 && MC < 1.8
            CAPE_LOCATION.set(player, cape instanceof ResourceLocation ? cape : null);
//#elif MC >= 1.8
            Object var4 = textureHolder(player);

            if (var4 != null)
            {
                CAPE_LOCATION.set(var4, cape instanceof ResourceLocation ? cape : null);
            }
//#endif
//#if MC >= 1.6
        }
//#endif
//#if MC == 1.6.4
        catch (Exception var4)
//#elif MC >= 1.7
        catch (Exception var3)
//#endif
//#if MC >= 1.6
        {
            ;
        }
    }

    /** The cape vanilla would draw on player (its own, from before Kirmod changed it), for setShownCape. */
    public static Object vanillaCape(EntityPlayer player)
    {
//#endif
//#if MC == 1.6.4
        PlayerTexture var1 = (PlayerTexture)VANILLA_CAPES.get(player);
//#elif MC >= 1.7
        Object var1 = VANILLA_CAPES.get(player);
//#endif
//#if MC >= 1.6

        if (var1 == null && player instanceof AbstractClientPlayer)
        {
//#endif
//#if MC == 1.6.4
            AbstractClientPlayer var2 = (AbstractClientPlayer)player;
            var1 = new PlayerTexture(var2.getLocationCape(), var2.getTextureCape());
//#elif MC >= 1.7
            try
            {
//#if MC < 1.8
                var1 = CAPE_LOCATION.get(player);
//#else
                Object var4 = textureHolder(player);
                var1 = var4 != null ? CAPE_LOCATION.get(var4) : null;
//#endif
            }
            catch (Exception var3)
            {
                var1 = null;
            }

            var1 = var1 != null ? var1 : NO_CAPE;
//#endif
//#if MC >= 1.6
            VANILLA_CAPES.put(player, var1);
        }

//#endif
//#if MC == 1.6.4
        return var1;
//#elif MC >= 1.7
        return var1 == NO_CAPE ? null : var1;
//#endif
    }

    /** Plays a sound for the player only, not placed in the world (a click, InvTweaks' sounds): SoundHandler from 1.7. */
    public static void playUiSound(Minecraft mc, String name, float volume, float pitch)
    {
//#if MC < 1.7
        if (mc.sndManager != null)
//#else
        if (mc.getSoundHandler() != null)
//#endif
        {
//#if MC < 1.7
            mc.sndManager.playSoundFX(name, volume, pitch);
//#else
            mc.getSoundHandler().playSound(new UiSound(new ResourceLocation(name), volume * 0.25F, pitch));
//#endif
        }
    }

    /** Plays a sound at a place in the world for the player only. */
    public static void playSoundAt(Minecraft mc, String name, float x, float y, float z, float volume, float pitch)
    {
//#if MC < 1.7
        if (mc.sndManager != null)
//#else
        if (mc.getSoundHandler() != null)
//#endif
        {
//#if MC < b1.0
            mc.sndManager.func_336_b(name, x, y, z, volume, pitch);
//#elif MC < 1.7
            mc.sndManager.playSound(name, x, y, z, volume, pitch);
//#else
            mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(name), volume, pitch, x, y, z));
//#endif
        }
    }

//#if MC >= 1.7
    /** A sound that isn't placed anywhere, at any volume (PositionedSoundRecord's GUI sounds are always 0.25). */
    private static class UiSound extends PositionedSound
    {
        UiSound(ResourceLocation sound, float volume, float pitch)
        {
            super(sound);
//#if MC < 1.8
            this.field_147662_b = volume;
            this.field_147663_c = pitch;
            this.field_147666_i = ISound.AttenuationType.NONE;
//#else
            this.volume = volume;
            this.pitch = pitch;
            this.attenuationType = ISound.AttenuationType.NONE;
//#endif
        }
    }

//#endif
    /**
     * Where Options gets its Kirmod... button (150 x 20): a free place of the version's Options screen. Before 1.3 the
     * options screen has no free slot (its buttons are one centred column), so it shares the Language row:
     * GuiKirmodOptions narrows Language to the left half, the two lined up with the options' columns above. In 1.5 and
     * 1.6 it is the free place beside Touchscreen Mode (1.5 put the Texture Packs button where it was before, with the
     * same id, 105, so it opened Kirmod's screen; 1.6 put Resource Packs there), in 1.7 beside Super Secret Settings.
     */
    public static int[] optionsButtonPosition(int width, int height)
    {
//#if MC < 1.1
        return new int[] {width / 2 + 5, height / 6 + 132};
//#elif MC < 1.3
        return new int[] {width / 2 + 5, height / 6 + 144 - 6};
//#elif MC < 1.5
        return new int[] {width / 2 - 152, height / 6 + 144 - 6};
//#elif MC < 1.7
        return new int[] {width / 2 + 5, height / 6 - 12 + 72};
//#else
        return new int[] {width / 2 - 155, height / 6 + 48 - 6};
//#endif
    }

    /* GUI widgets: GuiButton's fields have searge names in 1.7's MCP. */

    public static int buttonX(GuiButton button)
    {
//#if MC < 1.7
        return button.xPosition;
//#elif MC < 1.8
        return button.field_146128_h;
//#else
        return button.xPosition;
//#endif
    }

    public static int buttonY(GuiButton button)
    {
//#if MC < 1.7
        return button.yPosition;
//#elif MC < 1.8
        return button.field_146129_i;
//#else
        return button.yPosition;
//#endif
    }
//#if MC >= 1.7

    private static final Field BUTTON_WIDTH = KirUtil.findField(GuiButton.class, "field_146120_f");
    private static final Field BUTTON_HEIGHT = KirUtil.findField(GuiButton.class, "field_146121_g");
//#endif

    public static int buttonWidth(GuiButton button)
    {
//#if MC < 1.2.4
        return button.width;
//#elif MC < 1.3
        return button.field_52008_a;
//#elif MC < 1.7
        return button.width;
//#else
        return KirUtil.getInt(BUTTON_WIDTH, button, 200);
//#endif
    }

    public static int buttonHeight(GuiButton button)
    {
//#if MC < 1.2.4
        return button.height;
//#elif MC < 1.3
        return button.field_52007_b;
//#elif MC < 1.7
        return button.height;
//#else
        return KirUtil.getInt(BUTTON_HEIGHT, button, 20);
//#endif
    }

    /** Whether the button is drawn (GuiButton.visible, field_146125_m in 1.7's MCP). */
    public static boolean buttonVisible(GuiButton button)
    {
//#if MC < 1.0
        return button.enabled2;
//#elif MC < 1.7
        return button.drawButton;
//#elif MC < 1.8
        return button.field_146125_m;
//#else
        return button.visible;
//#endif
    }

    /* Keys: KeyBinding's fields are private from 1.7. */

    public static int keyCode(KeyBinding key)
    {
//#if MC < 1.7
        return key.keyCode;
//#else
        return key.getKeyCode();
//#endif
    }

    public static void setKeyCode(KeyBinding key, int code)
    {
//#if MC < 1.7
        key.keyCode = code;
//#else
        key.setKeyCode(code);
//#endif
    }

    /** Whether the key is held down now (KeyBinding.pressed). */
    public static boolean keyHeld(KeyBinding key)
    {
//#if MC < 1.0
        return key.keyCode > 0 ? Keyboard.isKeyDown(key.keyCode) : key.keyCode < 0 && org.lwjgl.input.Mouse.isButtonDown(key.keyCode + 100);
//#elif MC < 1.7
        return key.pressed;
//#elif MC < 1.8
        return key.getIsKeyPressed();
//#else
        return key.isKeyDown();
//#endif
    }

    /** The key's name as Options > Controls and options.txt have it (KeyBinding.keyDescription). */
    public static String keyName(KeyBinding key)
    {
//#if MC < 1.7
        return key.keyDescription;
//#else
        return key.getKeyDescription();
//#endif
    }

    /** A new key binding, in the "Kirmod" category of Options > Controls (from 1.7 every key has a category). */
    public static KeyBinding newKeyBinding(String name, int code)
    {
//#if MC < 1.7
        return new KeyBinding(name, code);
//#else
        return new KeyBinding(name, code, "Kirmod");
//#endif
    }

    /* Items and blocks by id: from 1.7 they are objects in registries, still with ids. */

    /** The item id of a stack (ItemStack.itemID). */
    public static int itemId(ItemStack stack)
    {
//#if MC < 1.7
        return stack.itemID;
//#else
        return stack.getItem() != null ? Item.getIdFromItem(stack.getItem()) : 0;
//#endif
    }

//#if MC < 1.7
    /** How many item ids there are (Item.itemsList's length; blocks are the first 4096 from 1.7 too). */
    public static final int ITEM_IDS = Item.itemsList.length;
//#else
    /** How many item ids there are (Item.itemsList's length before 1.7). */
    public static final int ITEM_IDS = 32000;
//#endif

    /** The item with that id, or null (Item.itemsList; Item.getItemById from 1.7). */
    public static Item item(int id)
    {
//#if MC < 1.7
        return id >= 0 && id < Item.itemsList.length ? Item.itemsList[id] : null;
//#else
        return id > 0 && id < ITEM_IDS ? Item.getItemById(id) : null;
//#endif
    }

    /** The block with that id, or null for air and unused ids (the registry gives air for those from 1.7). */
    public static Block block(int id)
    {
//#if MC < 1.7
        return id >= 0 && id < Block.blocksList.length ? Block.blocksList[id] : null;
//#else
        Block var1 = id > 0 && id < 4096 ? Block.getBlockById(id) : null;
        return var1 == Blocks.air ? null : var1;
//#endif
    }

    /** Block.blockID (Block.getIdFromBlock from 1.7). */
    public static int blockId(Block block)
    {
//#if MC < 1.7
        return block.blockID;
//#else
        return Block.getIdFromBlock(block);
//#endif
    }

    /** The id of the block at x, y, z, 0 for air (IBlockAccess.getBlockId; getBlock from 1.7). */
    public static int blockIdAt(IBlockAccess world, int x, int y, int z)
    {
//#if MC < 1.7
        return world.getBlockId(x, y, z);
//#elif MC < 1.8
        return Block.getIdFromBlock(world.getBlock(x, y, z));
//#else
        return Block.getIdFromBlock(world.getBlockState(new BlockPos(x, y, z)).getBlock());
//#endif
    }

    /** The tile entity at x, y, z, or null (getBlockTileEntity; getTileEntity from 1.7). */
    public static TileEntity tileEntityAt(IBlockAccess world, int x, int y, int z)
    {
//#if MC < 1.7
        return world.getBlockTileEntity(x, y, z);
//#elif MC < 1.8
        return world.getTileEntity(x, y, z);
//#else
        return world.getTileEntity(new BlockPos(x, y, z));
//#endif
    }

    /* Entities and worlds. */

    /** The player's name (EntityPlayer.username; getCommandSenderName from 1.7). */
    public static String username(EntityPlayer player)
    {
//#if MC < b1.0
        return player.field_771_i;
//#elif MC < 1.7
        return player.username;
//#elif MC < 1.8
        return player.getCommandSenderName();
//#else
        return player.getName();
//#endif
    }

    public static int entityId(Entity entity)
    {
//#if MC < b1.0
        return entity.field_620_ab;
//#elif MC < 1.7
        return entity.entityId;
//#else
        return entity.getEntityId();
//#endif
    }

    public static void setEntityId(Entity entity, int id)
    {
//#if MC < b1.0
        entity.field_620_ab = id;
//#elif MC < 1.7
        entity.entityId = id;
//#else
        entity.setEntityId(id);
//#endif
    }

    /** Whether the world is the client's copy (World.isRemote; isClient in 1.7's MCP). */
    public static boolean isRemote(World world)
    {
//#if MC < 1.2
        return world.multiplayerWorld;
//#elif MC < 1.7
        return world.isRemote;
//#elif MC < 1.8
        return world.isClient;
//#else
        return world.isRemote;
//#endif
    }

    /** The world's ticking tile entities (World.loadedTileEntityList; field_147482_g in 1.7's MCP). */
    public static List loadedTileEntities(World world)
    {
//#if MC < 1.7
        return world.loadedTileEntityList;
//#elif MC < 1.8
        return world.field_147482_g;
//#else
        // From 1.8 the world ticks only the tile entities that tick (ITickable), from a list of their own.
        return world.tickableTileEntities;
//#endif
    }

    /** The GUI scale of the window as it is (from 1.7 ScaledResolution takes the Minecraft). */
    public static ScaledResolution scaledResolution(Minecraft mc)
    {
//#if MC < b1.0
        return new ScaledResolution(mc.displayWidth, mc.displayHeight);
//#elif MC < 1.7
        return new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);
//#elif MC < 1.8
        return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
//#else
        return new ScaledResolution(mc);
//#endif
    }

    /** The GUI scale for a window of width x height. */
    public static ScaledResolution scaledResolution(Minecraft mc, int width, int height)
    {
//#if MC < b1.0
        return new ScaledResolution(width, height);
//#elif MC < 1.7
        return new ScaledResolution(mc.gameSettings, width, height);
//#elif MC < 1.8
        return new ScaledResolution(mc, width, height);
//#else
        // 1.8's ScaledResolution reads the window size from mc: lend it this size for the moment.
        int var3 = mc.displayWidth;
        int var4 = mc.displayHeight;
        mc.displayWidth = width;
        mc.displayHeight = height;

        try
        {
            return new ScaledResolution(mc);
        }
        finally
        {
            mc.displayWidth = var3;
            mc.displayHeight = var4;
        }
//#endif
    }
//#if MC >= 1.7

    private static final Field CHAT_INPUT = KirUtil.findField(GuiChat.class, "field_146415_a");
//#endif

//#if MC < b1.0
    /** GuiChat.message, private in Alpha. */
    private static final Field CHAT_MESSAGE = KirUtil.findField(GuiChat.class, "message");

//#endif
    /** The text typed in the chat screen (its text field). */
    public static String chatText(GuiChat chat)
    {
//#if MC < b1.0
        try
        {
            return CHAT_MESSAGE == null ? "" : (String)CHAT_MESSAGE.get(chat);
        }
        catch (Exception var2)
        {
            return "";
        }
//#elif MC < 1.2.4
        return chat.message;
//#elif MC < 1.3
        return chat.field_50064_a.getText();
//#else
        return chatInput(chat).getText();
    }

    /** Adds a line to the chat input's history (GuiNewChat's sent messages). */
    public static void addSentMessage(Minecraft mc, String message)
    {
        addToSentMessages(mc.ingameGUI.getChatGUI(), message);
    }

//#endif
    /** The chat screen's text field (GuiChat.inputField, protected and field_146415_a in 1.7's MCP). */
//#if MC >= 1.3
    public static GuiTextField chatInput(GuiChat chat)
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        return chat.inputField;
//#elif MC >= 1.7
        try
        {
            return (GuiTextField)CHAT_INPUT.get(chat);
        }
        catch (IllegalAccessException var2)
        {
            throw new RuntimeException(var2);
        }
//#endif
    }

    /** A text field (from 1.8 a text field has an id first, unused by Kirmod's screens). */
    public static GuiTextField newTextField(FontRenderer font, int x, int y, int width, int height)
    {
//#if MC < 1.8
        return new GuiTextField(font, x, y, width, height);
//#else
        return new GuiTextField(0, font, x, y, width, height);
//#endif
    }

    /** An item renderer for screens (a RenderItem of one's own; from 1.8 the game's, which needs its models). */
    public static RenderItem itemRenderer()
    {
//#if MC < 1.8
        return new RenderItem();
//#else
        return Minecraft.getMinecraft().getRenderItem();
//#endif
    }

    public static void setMaxLength(GuiTextField field, int length)
    {
//#if MC < 1.7
        field.setMaxStringLength(length);
//#elif MC < 1.8
        field.func_146203_f(length);
//#else
        field.setMaxStringLength(length);
//#endif
    }

    public static void setDrawsBackground(GuiTextField field, boolean draws)
    {
//#if MC < 1.7
        field.setEnableBackgroundDrawing(draws);
//#elif MC < 1.8
        field.func_146185_a(draws);
//#else
        field.setEnableBackgroundDrawing(draws);
//#endif
    }

    /** GuiScreen.drawBackground (func_146278_c in 1.7's MCP): the dirt background of menus, tinted. */
    public static void drawDirtBackground(GuiScreen screen, int tint)
    {
//#if MC < 1.7
        screen.drawBackground(tint);
//#elif MC < 1.8
        screen.func_146278_c(tint);
//#else
        screen.drawBackground(tint);
//#endif
    }

//#if MC >= b1.0
    /** A container screen's container (GuiContainer.inventorySlots; field_147002_h in 1.7's MCP). */
    public static Container containerOf(GuiContainer gui)
    {
//#if MC < 1.7
        return gui.inventorySlots;
//#elif MC < 1.8
        return gui.field_147002_h;
//#else
        return gui.inventorySlots;
//#endif
    }
//#endif

//#if MC < 1.0
    /** Where a container screen's panel is: Beta 1.7.3 works it out from xSize when it draws. */
//#elif MC < 1.7
    /** Where a container screen's panel is (GuiContainer.guiLeft, guiTop, xSize). */
//#else
    private static final Field GUI_LEFT = KirUtil.findField(GuiContainer.class, "field_147003_i");
    private static final Field GUI_TOP = KirUtil.findField(GuiContainer.class, "field_147009_r");
    private static final Field GUI_WIDTH = KirUtil.findField(GuiContainer.class, "field_146999_f");

//#endif
    public static int guiLeft(GuiContainer gui)
    {
//#if MC < a1.2
        return (gui.width - gui.xSize_ee) / 2;
//#elif MC < 1.0
        return (gui.width - gui.xSize) / 2;
//#elif MC < 1.1
        return gui.field_40216_e;
//#elif MC < 1.7
        return gui.guiLeft;
//#else
        return KirUtil.getInt(GUI_LEFT, gui, 0);
//#endif
    }

    public static int guiTop(GuiContainer gui)
    {
//#if MC < a1.2
        return (gui.height - gui.ySize_ee) / 2;
//#elif MC < 1.0
        return (gui.height - gui.ySize) / 2;
//#elif MC < 1.1
        return gui.field_40215_f;
//#elif MC < 1.7
        return gui.guiTop;
//#else
        return KirUtil.getInt(GUI_TOP, gui, 0);
//#endif
    }

    public static int guiWidth(GuiContainer gui)
    {
//#if MC < a1.2
        return gui.xSize_ee;
//#elif MC < 1.7
        return gui.xSize;
//#else
        return KirUtil.getInt(GUI_WIDTH, gui, 176);
//#endif
    }

//#if MC < 1.0
    /** Beta 1.7.3 has no creative mode. */
//#elif MC < 1.7
    /** Whether the container is the creative inventory's (ContainerCreative; nested in GuiContainerCreative from 1.7). */
//#else
    /**
     * Whether the container is the creative inventory's. From 1.7 its class is package-private and nested in
     * GuiContainerCreative, so it is told by the screen showing it.
     */
//#endif
//#if MC >= b1.0
    public static boolean isCreativeContainer(Container container)
    {
//#if MC < 1.0
        return false;
//#elif MC < 1.7
        return container instanceof ContainerCreative;
//#else
        GuiScreen var1 = Minecraft.getMinecraft().currentScreen;
        return var1 instanceof GuiContainerCreative && containerOf((GuiContainer)var1) == container;
//#endif
    }
//#endif

//#if MC < 1.3
    /** Whether the slot is one of the creative inventory's, which wraps the real slot (from 1.3): never before. */
//#elif MC < 1.7
    /** Whether the slot is one of the creative inventory's, which wraps the real slot (SlotCreativeInventory). */
//#else
    private static final Map WRAPPING_SLOTS = new HashMap();

    /**
     * Whether the slot is one of the creative inventory's, which wraps the real slot: from 1.7 a package-private class
     * nested in GuiContainerCreative, told by the Slot it holds.
     */
//#endif
    public static boolean isCreativeSlot(Slot slot)
    {
//#if MC < 1.3
        return false;
//#elif MC < 1.7
        return slot instanceof SlotCreativeInventory;
//#else
        Class var1 = slot.getClass();

        if (var1 == Slot.class)
        {
            return false;
        }

        Boolean var2 = (Boolean)WRAPPING_SLOTS.get(var1);

        if (var2 == null)
        {
            var2 = Boolean.FALSE;
            Field[] var3 = var1.getDeclaredFields();

            for (int var4 = 0; var4 < var3.length; ++var4)
            {
                if (var3[var4].getType() == Slot.class && var1.getName().startsWith(GuiContainerCreative.class.getName() + "$"))
                {
                    var2 = Boolean.TRUE;
                }
            }

            WRAPPING_SLOTS.put(var1, var2);
        }

        return var2.booleanValue();
//#endif
    }

    /** Drops the stack from the player as if thrown (EntityPlayer.dropPlayerItemWithRandomChoice from 1.7). */
    public static void dropItem(EntityPlayer player, ItemStack stack)
    {
//#if MC == 1.2.3
        player.func_48153_a(stack);
//#elif MC < 1.7
        player.dropPlayerItem(stack);
//#else
        player.dropPlayerItemWithRandomChoice(stack, false);
//#endif
    }

    /* Rendering, screenshots, the server. */

    /** Saves a screenshot of the frame under dir/screenshots/name; returns the game's message about it. */
    public static String saveScreenshot(Minecraft mc, File dir, String name)
    {
//#if MC < a1.2
        return "Alpha 1.1.2 can't save screenshots";
//#elif MC < 1.0
        return ScreenShotHelper.saveScreenshot(dir, mc.displayWidth, mc.displayHeight);
//#elif MC < 1.3
        return ScreenShotHelper.func_35879_a(dir, name, mc.displayWidth, mc.displayHeight);
//#elif MC < 1.7
        return ScreenShotHelper.func_74292_a(dir, name, mc.displayWidth, mc.displayHeight);
//#else
        IChatComponent var3 = ScreenShotHelper.saveScreenshot(dir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        return var3 != null ? var3.getUnformattedText() : null;
//#endif
    }

//#if MC < b1.0
    private static final Field ITEM_RENDERER = KirUtil.findField(EntityRenderer.class, "field_1395_a");
//#else
    private static final Field ITEM_RENDERER = KirUtil.findField(EntityRenderer.class, "itemRenderer");
//#endif

    /** Swaps the renderer of the held item (EntityRenderer.itemRenderer; final from 1.7). */
    public static void setItemRenderer(Minecraft mc, ItemRenderer renderer)
    {
        try
        {
//#if MC < 1.7
            ITEM_RENDERER.set(mc.entityRenderer, renderer);
//#else
            KirUtil.setFinalField(ITEM_RENDERER, mc.entityRenderer, renderer);
//#endif
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not swap the item renderer", var3);
        }
    }

    /** Draws an entity at x, y, z with the given yaw (RenderManager.renderEntityWithPosYaw; func_147940_a in 1.7's MCP). */
    /** The entity render manager (RenderManager.instance; the Minecraft's own from 1.8). */
    public static RenderManager renderManager()
    {
//#if MC < 1.8
        return RenderManager.instance;
//#else
        return Minecraft.getMinecraft().getRenderManager();
//#endif
    }

    public static void renderEntity(Entity entity, double x, double y, double z, float yaw, float partialTicks)
    {
//#if MC < 1.7
        RenderManager.instance.renderEntityWithPosYaw(entity, x, y, z, yaw, partialTicks);
//#elif MC < 1.8
        RenderManager.instance.func_147940_a(entity, x, y, z, yaw, partialTicks);
//#else
        Minecraft.getMinecraft().getRenderManager().renderEntityWithPosYaw(entity, x, y, z, yaw, partialTicks);
//#endif
    }

    /** Whether a world of the server must not save now (WorldServer.canNotSave; levelSaving in 1.7's MCP). */
//#if MC >= 1.3
    public static boolean canNotSave(WorldServer world)
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        return world.canNotSave;
//#elif MC >= 1.7
//#if MC < 1.8
        return world.levelSaving;
//#else
        return world.disableLevelSaving;
//#endif
//#endif
//#if MC >= 1.3
    }
//#endif

//#if MC < 1.3
    /**
     * Whether the held block could be placed against side of x, y, z (ItemBlock.canPlaceItemBlockOnSide from 1.3, for
     * the client to ask before telling the server). Before 1.3 the placement itself checks (useItemOnBlock), so: yes.
     */
//#else
    public static void setCanNotSave(WorldServer world, boolean value)
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        world.canNotSave = value;
//#elif MC >= 1.7
//#if MC < 1.8
        world.levelSaving = value;
//#else
        world.disableLevelSaving = value;
//#endif
//#endif
//#if MC >= 1.3
    }
//#endif
//#if MC >= 1.7

    private static final Field SERVER_STOPPED = KirUtil.findField(MinecraftServer.class, "serverStopped");
//#endif
//#if MC >= 1.3

    public static boolean isServerStopped(MinecraftServer server)
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        return server.isServerStopped();
//#elif MC >= 1.7
        return KirUtil.getBoolean(SERVER_STOPPED, server, true);
//#endif
//#if MC >= 1.3
    }

//#endif
    /** The player of that name on the server, or null (getPlayerForUsername; func_152612_a in 1.7's MCP). */
//#if MC >= 1.3
    public static EntityPlayerMP playerByName(MinecraftServer server, String name)
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        return server.getConfigurationManager().getPlayerForUsername(name);
//#elif MC >= 1.7
//#if MC < 1.8
        return server.getConfigurationManager().func_152612_a(name);
//#else
        return server.getConfigurationManager().getPlayerByUsername(name);
//#endif
//#endif
//#if MC >= 1.3
    }

    private static final Field ITEM_IN_WORLD_MANAGER = KirUtil.findField(EntityPlayerMP.class, "theItemInWorldManager");

    /** Swaps the server player's block clicking (EntityPlayerMP.theItemInWorldManager; final from 1.7). */
    public static void setItemInWorldManager(EntityPlayerMP player, ItemInWorldManager manager) throws IllegalAccessException
    {
//#endif
//#if MC >= 1.3 && MC < 1.7
        ITEM_IN_WORLD_MANAGER.set(player, manager);
//#elif MC >= 1.7
        try
        {
            KirUtil.setFinalField(ITEM_IN_WORLD_MANAGER, player, manager);
        }
        catch (IllegalAccessException var3)
        {
            throw var3;
        }
        catch (Exception var4)
        {
            throw new IllegalAccessException(var4.toString());
        }
//#endif
//#if MC >= 1.3
    }

//#endif
//#if MC >= 1.3 && MC < 1.7
    /** ItemBlock.canPlaceItemBlockOnSide: whether the held block could be placed against side of x, y, z. */
//#elif MC >= 1.7
    /** ItemBlock.canPlaceItemBlockOnSide (func_150936_a in 1.7's MCP). */
//#endif
    public static boolean canPlaceItemBlockOnSide(ItemBlock item, World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack)
    {
//#if MC < 1.3
        return true;
//#elif MC < 1.7
        return item.canPlaceItemBlockOnSide(world, x, y, z, side, player, stack);
//#elif MC < 1.8
        return item.func_150936_a(world, x, y, z, side, player, stack);
//#else
        return item.canPlaceBlockOnSide(world, new BlockPos(x, y, z), EnumFacing.getFront(side), player, stack);
//#endif
    }

//#if MC < 1.3
    /**
     * Uses an item on a block without activating the block: the end of a vanilla right-click (ItemStack.useItem). In
     * creative the stack keeps its size and damage, as PlayerControllerCreative does.
     */
    public static boolean useItemOnBlock(EntityPlayer player, World world, ItemStack stack, int x, int y, int z, int side, boolean creative)
//#elif MC < 1.7
    /** Sends the server a block placement (Packet15Place; C08PacketPlayerBlockPlacement from 1.7). */
//#else
    /** Sends the server a block placement (C08PacketPlayerBlockPlacement from 1.7). */
//#endif
//#if MC >= 1.3
    public static void sendPlaceBlock(EntityClientPlayerMP player, int x, int y, int z, int side, ItemStack stack, float hitX, float hitY, float hitZ)
//#endif
    {
//#if MC < 1.3
//#if MC < a1.2
        int var8 = stack.itemDmg;
//#elif MC < b1.0
        int var8 = stack.itemDamage;
//#else
        int var8 = stack.getItemDamage();
//#endif
        int var9 = stack.stackSize;
        boolean var10 = stack.useItem(player, world, x, y, z, side);

        if (creative)
        {
//#if MC < a1.2
            stack.itemDmg = var8;
//#elif MC < b1.0
            stack.itemDamage = var8;
//#else
            stack.setItemDamage(var8);
//#endif
            stack.stackSize = var9;
        }

        return var10;
//#elif MC < 1.7
        player.sendQueue.addToSendQueue(new Packet15Place(x, y, z, side, stack, hitX, hitY, hitZ));
//#elif MC < 1.8
        player.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(x, y, z, side, stack, hitX, hitY, hitZ));
//#else
        player.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(new BlockPos(x, y, z), side, stack, hitX, hitY, hitZ));
//#endif
    }

//#if MC < 1.3
    /** The world's time in ticks (World.getWorldTime). */
    public static long worldTime(World world)
//#elif MC < 1.7
    /** Sends a server player the contents of one slot of a window (Packet103SetSlot; S2FPacketSetSlot from 1.7). */
//#else
    /** Sends a server player the contents of one slot of a window (S2FPacketSetSlot from 1.7). */
//#endif
//#if MC >= 1.3
    public static void sendSlot(EntityPlayerMP player, int window, int slot, ItemStack stack)
//#endif
    {
//#if MC < b1.0
        return world.worldTime;
//#elif MC < 1.3
        return world.getWorldTime();
//#elif MC < 1.7
        netHandler(player).sendPacketToPlayer(new Packet103SetSlot(window, slot, stack));
//#else
        player.playerNetServerHandler.sendPacket(new S2FPacketSetSlot(window, slot, stack));
//#endif
    }

    /** A new stack of the item with that id (ItemStack takes the Item from 1.7). */
    public static ItemStack stack(int id, int count, int damage)
    {
//#if MC < 1.7
        return new ItemStack(id, count, damage);
//#else
        return new ItemStack(Item.getItemById(id), count, damage);
//#endif
    }

//#if MC >= a1.2
    /* Biomes. */

//#if MC < 1.0
    /** Every biome (Beta 1.7.3 has no list by id: BiomeGenBase's static fields). */
//#elif MC < 1.7
    /** Every biome by id (BiomeGenBase.biomeList; getBiomeGenArray from 1.7). */
//#endif
    public static BiomeGenBase[] biomes()
    {
//#if MC < 1.0
        if (biomeList == null)
        {
            java.util.ArrayList var0 = new java.util.ArrayList();
            java.lang.reflect.Field[] var1 = BiomeGenBase.class.getDeclaredFields();

            for (int var2 = 0; var2 < var1.length; ++var2)
            {
                if (java.lang.reflect.Modifier.isStatic(var1[var2].getModifiers()) && var1[var2].getType() == BiomeGenBase.class)
                {
                    try
                    {
                        var1[var2].setAccessible(true);
                        Object var3 = var1[var2].get((Object)null);

//#if MC < b1.0
                        if (var3 != null && var3 != BiomeGenBase.hell && !var0.contains(var3))
//#else
                        if (var3 != null && var3 != BiomeGenBase.hell && var3 != BiomeGenBase.sky && !var0.contains(var3))
//#endif
                        {
                            var0.add(var3);
                        }
                    }
                    catch (Exception var4)
                    {
                        ;
                    }
                }
            }

            biomeList = (BiomeGenBase[])var0.toArray(new BiomeGenBase[var0.size()]);
        }

        return biomeList;
//#elif MC < 1.7
        return BiomeGenBase.biomeList;
//#else
        return BiomeGenBase.getBiomeGenArray();
//#endif
    }

//#if MC < 1.0
    private static BiomeGenBase[] biomeList;

    /**
     * A temperature and rainfall where the world makes biome (Beta 1.7.3 picks biomes, and colors grass, by both): the
     * middle of where BiomeGenBase.getBiome gives it.
     */
    private static double[] climateOf(BiomeGenBase biome)
    {
        double var1 = 0.0D;
        double var3 = 0.0D;
        int var5 = 0;

        for (int var6 = 0; var6 < 32; ++var6)
        {
            for (int var7 = 0; var7 < 32; ++var7)
            {
                float var8 = ((float)var6 + 0.5F) / 32.0F;
                float var9 = ((float)var7 + 0.5F) / 32.0F;

                if (BiomeGenBase.getBiome(var8, var9) == biome)
                {
                    var1 += (double)var8;
                    var3 += (double)var9;
                    ++var5;
                }
            }
        }

        return var5 == 0 ? new double[] {0.5D, 1.0D} : new double[] {var1 / (double)var5, var3 / (double)var5};
    }

    /** A biome's own grass color: ColorizerGrass at a climate the biome has (its rainfall times its temperature, as the game). */
//#elif MC < 1.2
    /** A biome's own grass color, before Kirmod's Global Grass Color: from its temperature and rainfall, as 1.2 works it out. */
//#elif MC < 1.7
    /** A biome's own grass color, before Kirmod's Global Grass Color (from 1.7 it takes a place). */
//#else
    /** A biome's own grass color (from 1.7 it takes a place; the color doesn't change with it for vanilla's biomes). */
//#endif
    public static int biomeGrassColor(BiomeGenBase biome)
    {
//#if MC < 1.0
        double[] var1 = climateOf(biome);
        return ColorizerGrass.getGrassColor(var1[0], var1[1] * var1[0]);
//#elif MC < 1.2
        return biome == BiomeGenBase.swampland ? 0x8EB971 : ColorizerGrass.getGrassColor((double)clamp01(biome.temperature), (double)clamp01(biome.rainfall));
//#elif MC < 1.2.4
        return biome.func_48415_j();
//#elif MC < 1.7
        return biome.getBiomeGrassColor();
//#elif MC < 1.8
        return biome.getBiomeGrassColor(0, 64, 0);
//#else
        return biome.getGrassColorAtPos(new BlockPos(0, 64, 0));
//#endif
    }

    public static int biomeFoliageColor(BiomeGenBase biome)
    {
//#if MC < 1.0
        double[] var1 = climateOf(biome);
        return ColorizerFoliage.getFoliageColor(var1[0], var1[1] * var1[0]);
//#elif MC < 1.2
        return biome == BiomeGenBase.swampland ? 0x6A7039 : ColorizerFoliage.getFoliageColor((double)clamp01(biome.temperature), (double)clamp01(biome.rainfall));
//#endif
//#if MC < 1.2
    }

    private static float clamp01(float value)
    {
        return value < 0.0F ? 0.0F : (value > 1.0F ? 1.0F : value);
//#elif MC < 1.2.4
        return biome.func_48412_k();
//#elif MC < 1.7
        return biome.getBiomeFoliageColor();
//#elif MC < 1.8
        return biome.getBiomeFoliageColor(0, 64, 0);
//#else
        return biome.getFoliageColorAtPos(new BlockPos(0, 64, 0));
//#endif
//#if MC >= 1.0
    }

//#endif
    /** A chunk manager with the one biome everywhere (WorldChunkManagerHell, which takes only the rain from 1.7). */
//#if MC >= 1.0
    public static WorldChunkManager singleBiome(BiomeGenBase biome)
    {
//#endif
//#if MC >= 1.0 && MC < 1.7
        return new WorldChunkManagerHell(biome, biome.temperature, biome.rainfall);
//#elif MC >= 1.7
        return new WorldChunkManagerHell(biome, biome.rainfall);
//#endif
//#if MC >= 1.0
    }

//#endif
    /** Lights a chunk's sky light again (Chunk.updateSkylight; func_150804_b in 1.7's MCP). */
//#if MC >= 1.0
    public static void updateSkylight(Chunk chunk)
    {
//#endif
//#if MC == 1.0
        chunk.func_35841_j();
//#elif MC >= 1.1 && MC < 1.7
        chunk.updateSkylight();
//#elif MC >= 1.7
        chunk.func_150804_b(false);
//#endif
//#endif
//#if MC >= a1.2
    }
//#endif

    /** The render distance in blocks (GameSettings.renderDistanceChunks from 1.7). */
    public static int renderDistanceBlocks(GameSettings settings)
    {
//#if MC < 1.7
        return 256 >> (settings.renderDistance & 3);
//#else
        return settings.renderDistanceChunks * 16;
//#endif
    }

    /** A tile entity's place (TileEntity.xCoord, yCoord, zCoord; field_145851_c, _d, _e in 1.7's MCP). */
    public static int tileX(TileEntity tileEntity)
    {
//#if MC < a1.2
        return tileEntity.x;
//#elif MC < 1.7
        return tileEntity.xCoord;
//#elif MC < 1.8
        return tileEntity.field_145851_c;
//#else
        return tileEntity.getPos().getX();
//#endif
    }

    public static int tileY(TileEntity tileEntity)
    {
//#if MC < a1.2
        return tileEntity.y;
//#elif MC < 1.7
        return tileEntity.yCoord;
//#elif MC < 1.8
        return tileEntity.field_145848_d;
//#else
        return tileEntity.getPos().getY();
//#endif
    }

    public static int tileZ(TileEntity tileEntity)
    {
//#if MC < a1.2
        return tileEntity.z;
//#elif MC < 1.7
        return tileEntity.zCoord;
//#elif MC < 1.8
        return tileEntity.field_145849_e;
//#else
        return tileEntity.getPos().getZ();
//#endif
    }

    /** Empties the AxisAlignedBB pool of the calling thread (1.7 has none). */
//#if MC < 1.7
    public static void cleanAABBPool()
    {
//#endif
//#if MC < 1.3
        AxisAlignedBB.clearBoundingBoxPool();
//#elif MC < 1.7
        AxisAlignedBB.getAABBPool().cleanPool();
//#endif
//#if MC < 1.7
    }
//#else
    /*
     * Swapping a block or item for a subclass (KirUtil.replaceBlock, replaceItem): from 1.7 they are in registries by
     * name and id, and a block's item holds the block itself.
     */
//#endif

//#if MC < 1.7
    /* Swapping a block or item for a subclass (KirUtil.replaceBlock, replaceItem): Block.blocksList and Item.itemsList until 1.7. */

    private static int savedSlot = -1;
    private static boolean savedOpaque;
    private static int savedOpacity;
    private static boolean savedCanBlockGrass;

    /** Frees a block id for a replacement to be constructed in (its constructor refuses an occupied slot); returns id. */
//#else
    /** 1.7's blocks are constructed without an id: nothing to free. */
//#endif
    public static int freeBlockSlot(int id)
    {
//#if MC < 1.7
        // Block's constructor overwrites these tables for its id; putBlock puts them back.
        savedSlot = id;
        savedOpaque = Block.opaqueCubeLookup[id];
        savedOpacity = Block.lightOpacity[id];
        savedCanBlockGrass = Block.canBlockGrass[id];
        Block.blocksList[id] = null;
//#endif
        return id;
    }

//#if MC < 1.7
    /** Makes replacement the block of original's id (or puts original back). */
//#elif MC < 1.8
    private static final Field ITEM_BLOCK = KirUtil.findField(ItemBlock.class, "field_150939_a");

    /** Makes replacement the block of original's id and name (or puts original back), and its item's block. */
//#else
    private static final Field ITEM_BLOCK = KirUtil.findField(ItemBlock.class, "block");
    private static final Field BLOCK_TO_ITEM = KirUtil.findField(Item.class, "BLOCK_TO_ITEM");

    /**
     * Makes replacement the block of original's id and name (or puts original back), and its item's block. From 1.8
     * every block state has an id of its own: each of replacement's states takes the id of original's state with the
     * same metadata, and the item map (Item.getItemFromBlock) knows replacement. Its models come from its name and
     * properties, as original's did, once the block models are made again (KirUtil.replaceBlock's callers install
     * before the game loads its resources).
     */
//#endif
    public static void putBlock(Block original, Block replacement)
    {
//#if MC < 1.7
        int var2 = original.blockID;
        Block.blocksList[var2] = replacement;
//#elif MC < 1.8
        int var2 = Block.getIdFromBlock(original);
        String var3 = Block.blockRegistry.getNameForObject(original);
//#else
        int var2 = Block.getIdFromBlock(original);
        ResourceLocation var3 = (ResourceLocation)Block.blockRegistry.getNameForObject(original);
//#endif

//#if MC < 1.7
        if (savedSlot == var2)
//#else
        if (var3 == null || original == replacement)
//#endif
        {
//#if MC < 1.7
            Block.opaqueCubeLookup[var2] = savedOpaque;
            Block.lightOpacity[var2] = savedOpacity;
            Block.canBlockGrass[var2] = savedCanBlockGrass;
            savedSlot = -1;
//#else
            return;
        }

//#if MC < 1.8
        Block.blockRegistry.addObject(var2, var3, replacement);
//#else
        Block.blockRegistry.register(var2, var3, replacement);
        Iterator var7 = replacement.getBlockState().getValidStates().iterator();

        while (var7.hasNext())
        {
            IBlockState var8 = (IBlockState)var7.next();
            Block.BLOCK_STATE_IDS.put(var8, var2 << 4 | replacement.getMetaFromState(var8));
        }
//#endif
        Item var4 = Item.getItemById(var2);

        if (var4 instanceof ItemBlock && ITEM_BLOCK != null)
        {
            try
            {
                KirUtil.setFinalField(ITEM_BLOCK, var4, replacement);
            }
            catch (Exception var6)
            {
                KirUtil.log("Could not point the item of " + var3 + " at Kirmod's block", var6);
            }
//#if MC >= 1.8

            try
            {
                ((Map)BLOCK_TO_ITEM.get((Object)null)).put(replacement, var4);
            }
            catch (Exception var9)
            {
                KirUtil.log("Could not give Kirmod's block " + var3 + " its item", var9);
            }
//#endif
//#endif
        }
    }

    /** The class whose static fields name the blocks (Block.stone...; Blocks from 1.7). */
    public static Class blockFieldsClass()
    {
//#if MC < 1.7
        return Block.class;
//#else
        return Blocks.class;
//#endif
    }

    /** Frees an item id (less 256) for a replacement, without vanilla's "CONFLICT @" warning; returns id. */
    public static int freeItemSlot(int id)
    {
//#if MC < 1.7
        Item.itemsList[256 + id] = null;
//#endif
        return id;
    }

    public static void putItem(Item original, Item replacement)
    {
//#if MC < 1.7
        Item.itemsList[itemID(original)] = replacement;
//#elif MC < 1.8
        String var2 = Item.itemRegistry.getNameForObject(original);

        if (var2 != null && original != replacement)
        {
            Item.itemRegistry.addObject(Item.getIdFromItem(original), var2, replacement);
        }
//#else
        ResourceLocation var2 = (ResourceLocation)Item.itemRegistry.getNameForObject(original);

        if (var2 != null && original != replacement)
        {
            Item.itemRegistry.register(Item.getIdFromItem(original), var2, replacement);
        }
//#endif
    }

    public static Class itemFieldsClass()
    {
//#if MC < 1.7
        return Item.class;
//#else
        return Items.class;
//#endif
    }

//#if MC < 1.7
    /** Block.lightValue: the light the block gives off, 0 to 15. */
//#else
    /** The light the block gives off, 0 to 15 (a field of each block from 1.7). */
//#endif
    public static int lightValue(Block block)
    {
//#if MC < 1.7
        return Block.lightValue[block.blockID];
//#else
        return block.getLightValue();
//#endif
    }

//#if MC < 1.7
    /** Block.canBlockGrass: whether grass under the block stays grass. */
//#elif MC < 1.8
    private static final Field CAN_BLOCK_GRASS = KirUtil.findField(Block.class, "canBlockGrass");

//#endif
//#if MC < 1.8
    public static boolean canBlockGrass(Block block)
    {
//#endif
//#if MC < 1.7
        return Block.canBlockGrass[block.blockID];
//#elif MC < 1.8
        return KirUtil.getBoolean(CAN_BLOCK_GRASS, block, false);
//#endif
//#if MC < 1.8
    }
//#endif

    /** Whether a tile entity is drawn by a renderer of its own (TileEntityRenderer; TileEntityRendererDispatcher from 1.7). */
    public static boolean hasSpecialRenderer(TileEntity tileEntity)
    {
//#if MC < 1.7
        return TileEntityRenderer.instance.hasSpecialRenderer(tileEntity);
//#elif MC < 1.8
        return TileEntityRendererDispatcher.instance.hasSpecialRenderer(tileEntity);
//#else
        return TileEntityRendererDispatcher.instance.getSpecialRenderer(tileEntity) != null;
//#endif
    }

    /** The world the tile entity renderers draw this frame (TileEntityRendererDispatcher.field_147550_f), or null. */
    public static World tileRenderWorld()
    {
//#if MC < 1.7
        return TileEntityRenderer.instance.worldObj;
//#elif MC < 1.8
        return TileEntityRendererDispatcher.instance.field_147550_f;
//#else
        return TileEntityRendererDispatcher.instance.worldObj;
//#endif
    }

    /** How far a tile entity is from the camera of the tile entity renderers, squared. */
    public static double tileRenderDistanceSq(TileEntity tileEntity)
    {
//#if MC < 1.7
        return tileEntity.getDistanceFrom(TileEntityRenderer.instance.playerX, TileEntityRenderer.instance.playerY, TileEntityRenderer.instance.playerZ);
//#elif MC < 1.8
        TileEntityRendererDispatcher var1 = TileEntityRendererDispatcher.instance;
        return tileEntity.getDistanceFrom(var1.field_147560_j, var1.field_147561_k, var1.field_147558_l);
//#else
        TileEntityRendererDispatcher var1 = TileEntityRendererDispatcher.instance;
        return tileEntity.getDistanceSq(var1.entityX, var1.entityY, var1.entityZ);
//#endif
    }

    /** Draws a tile entity with its renderer, where it is (the lightmap is set by the caller). */
    public static void renderTileEntityAt(TileEntity tileEntity, float partialTicks)
    {
//#if MC < 1.7
        TileEntityRenderer.instance.renderTileEntityAt(tileEntity, (double)tileX(tileEntity) - TileEntityRenderer.staticPlayerX, (double)tileY(tileEntity) - TileEntityRenderer.staticPlayerY, (double)tileZ(tileEntity) - TileEntityRenderer.staticPlayerZ, partialTicks);
//#elif MC < 1.8
        TileEntityRendererDispatcher.instance.func_147549_a(tileEntity, (double)tileX(tileEntity) - TileEntityRendererDispatcher.staticPlayerX, (double)tileY(tileEntity) - TileEntityRendererDispatcher.staticPlayerY, (double)tileZ(tileEntity) - TileEntityRendererDispatcher.staticPlayerZ, partialTicks);
//#else
        TileEntityRendererDispatcher.instance.renderTileEntityAt(tileEntity, (double)tileX(tileEntity) - TileEntityRendererDispatcher.staticPlayerX, (double)tileY(tileEntity) - TileEntityRendererDispatcher.staticPlayerY, (double)tileZ(tileEntity) - TileEntityRendererDispatcher.staticPlayerZ, partialTicks);
//#endif
    }

//#if MC < 1.8
    /** WorldRenderer.updateRenderer, which takes the viewer from 1.7 (it sorts the water's faces for them). */
    public static void updateRenderer(WorldRenderer renderer, Entity viewer)
    {
//#if MC < b1.0
        renderer.func_1198_a();
//#elif MC < 1.7
        renderer.updateRenderer();
//#else
        renderer.updateRenderer((EntityLivingBase)viewer);
//#endif
    }
//#endif

//#if MC < 1.7
    private static final Field TAKING_SCREENSHOT = KirUtil.findField(Minecraft.class, "isTakingScreenshot");
//#else
    /** Until when vanilla's screenshot key is held off (nanoTime); each frame a camera key is on extends it. */
    private static long screenshotHeldUntil;
//#endif

    /**
     * Keeps vanilla from taking its own F2 screenshot while on (Kirmod's isometric or panorama key is F2). Until 1.7
     * Minecraft.isTakingScreenshot, set while F2 is down, makes vanilla think it is still held from its last one. From 1.7
     * vanilla takes it on the key's press, so the screenshot key it checks is swapped (once) for one that matches no key
     * while held; Options > Controls keeps the real one.
     */
    public static void holdVanillaScreenshot(Minecraft mc, boolean on)
    {
//#if MC < 1.7
        if (on && TAKING_SCREENSHOT != null && Keyboard.isKeyDown(Keyboard.KEY_F2))
//#else
        if (on)
//#endif
        {
//#if MC < 1.7
            try
            {
                TAKING_SCREENSHOT.setBoolean(mc, true);
            }
            catch (IllegalAccessException var3)
            {
                ;
            }
//#else
            screenshotHeldUntil = System.nanoTime() + 250000000L;
        }

        if (on && mc.gameSettings != null && !(mc.gameSettings.keyBindScreenshot instanceof HeldScreenshotKey))
        {
            mc.gameSettings.keyBindScreenshot = new HeldScreenshotKey(mc.gameSettings.keyBindScreenshot);
//#endif
        }
    }

//#if MC < 1.0
    /** Beta 1.7.3's World has no list of tile entities to remove at the end of the tick. */
//#elif MC < 1.7
    /** World's list of tile entities it removes at the end of the tick (World.entityRemoval). */
//#else
    private static class HeldScreenshotKey extends KeyBinding
    {
        private final KeyBinding real;

        HeldScreenshotKey(KeyBinding real)
        {
            super(real.getKeyDescription() + ".kirmod", 0, real.getKeyCategory());
            this.real = real;
        }

        public int getKeyCode()
        {
            return System.nanoTime() - KirCompat.screenshotHeldUntil < 0L ? -1000 : this.real.getKeyCode();
        }
    }

    /** World's list of tile entities it removes at the end of the tick (field_147483_b in 1.7's MCP). */
//#endif
    public static Field tileEntitiesToRemoveField()
    {
//#if MC < 1.0
        return null;
//#elif MC < 1.7
        return KirUtil.findField(World.class, "entityRemoval");
//#else
        return KirUtil.findField(World.class, "field_147483_b");
//#endif
    }

    /** The screen Options returns to (GuiOptions.parentScreen; field_146441_g in 1.7's MCP). */
    public static Field optionsParentField()
    {
//#if MC < 1.7
        return KirUtil.findField(GuiOptions.class, "parentScreen");
//#else
        return KirUtil.findField(GuiOptions.class, "field_146441_g");
//#endif
    }

    /* Added for the versions before 1.3, which name these otherwise or lack them. */

    /** The longest start of text that fits in width pixels (FontRenderer.trimStringToWidth). */
    public static String trimToWidth(FontRenderer font, String text, int width)
    {
//#if MC < 1.2.4
        return KirFont.trim(font, text, width);
//#elif MC < 1.3
        return font.func_50107_a(text, width);
//#else
        return font.trimStringToWidth(text, width);
//#endif
    }

    /** text broken into lines of at most width pixels, colour codes carried over (FontRenderer.listFormattedStringToWidth). */
    public static java.util.List wrapToWidth(FontRenderer font, String text, int width)
    {
//#if MC < 1.2.4
        return KirFont.wrap(font, text, width);
//#elif MC < 1.3
        return font.func_50108_c(text, width);
//#else
        return font.listFormattedStringToWidth(text, width);
//#endif
    }

    /** The GUI scale (ScaledResolution.getScaleFactor). */
    public static int scaleFactor(ScaledResolution resolution)
    {
//#if MC < 1.3
        return resolution.scaleFactor;
//#else
        return resolution.getScaleFactor();
//#endif
    }

//#if MC >= a1.2
    /** The world's provider (World.provider; worldProvider before 1.3). Alpha 1.1.2 has one world: no providers. */
    public static WorldProvider provider(World world)
    {
//#if MC < 1.3
        return world.worldProvider;
//#else
        return world.provider;
//#endif
    }
//#endif

    /** The class of this client's own player entity, which only it uses (EntityClientPlayerMP from 1.3). */
    public static Class localPlayerClass()
    {
//#if MC < 1.3
        return EntityPlayerSP.class;
//#else
        return EntityClientPlayerMP.class;
//#endif
    }

//#if MC < 1.0
    /** Beta 1.7.3 has no brewing stands or enchanting tables. */
//#else
    /** Whether the screen is one of the version's own container screens Inventory Tweaks treats like the inventory. */
//#endif
    public static boolean isVanillaContainerScreen(GuiScreen screen)
    {
//#if MC < 1.0
        return false;
//#else
        Class var1 = screen.getClass();
//#endif
//#if MC >= 1.0 && MC < 1.3
        return var1 == GuiBrewingStand.class || var1 == GuiEnchantment.class;
//#elif MC >= 1.3
        return var1 == GuiBrewingStand.class || var1 == GuiEnchantment.class || var1 == GuiMerchant.class || var1 == GuiContainerCreative.class && containerOf((GuiContainer)screen).inventorySlots.size() == 46;
//#endif
    }

//#if MC < 1.3
    private static final Field SLOT_INDEX = KirUtil.findField(Slot.class, "slotIndex");

//#endif
    /** Slot.isSlotInInventory: whether the slot shows that index of inventory. */
    public static boolean isSlotInInventory(Slot slot, IInventory inventory, int index)
    {
//#if MC < 1.3
        try
        {
//#endif
//#if MC < 1.0
            return slotInventory(slot) == inventory && SLOT_INDEX.getInt(slot) == index;
//#elif MC < 1.3
            return slot.inventory == inventory && SLOT_INDEX.getInt(slot) == index;
//#endif
//#if MC < 1.3
        }
        catch (Exception var4)
        {
            return false;
//#endif
//#if MC < 1.0
        }
    }

    private static final Field SLOT_INVENTORY = KirUtil.findField(Slot.class, "inventory");

    /** The inventory a slot shows (Slot.inventory, private in Beta 1.7.3). */
    public static IInventory slotInventory(Slot slot)
    {
        try
        {
            return (IInventory)SLOT_INVENTORY.get(slot);
        }
        catch (Exception var2)
        {
            return null;
//#endif
//#if MC < 1.3
        }
//#elif MC < 1.8
        return slot.isSlotInInventory(inventory, index);
//#else
        return slot.isHere(inventory, index);
//#endif
    }

//#if MC < 1.2
    /** Whether the cached area is nothing but air: ChunkCache can't tell before 1.2, so never. */
//#elif MC < 1.3
    /** ChunkCache.func_48452_a (extendedLevelsInChunkCache from 1.3): whether the cached area is nothing but air. */
//#else
    /** ChunkCache.extendedLevelsInChunkCache: whether the cached area is nothing but air. */
//#endif
    public static boolean isEmptyCache(ChunkCache cache)
    {
//#if MC < 1.2
        return false;
//#elif MC < 1.3
        return cache.func_48452_a();
//#else
        return cache.extendedLevelsInChunkCache();
//#endif
    }

//#if MC < 1.0
    /** Nothing: Beta 1.7.3 has no profiler. */
//#elif MC < 1.3
    /** Opens a section of the profiler: one static Profiler before 1.3. */
//#else
    /** Opens a section of the world's profiler (World.theProfiler). */
//#endif
    public static void profilerStart(World world, String name)
    {
//#if MC >= 1.0 && MC < 1.3
        Profiler.startSection(name);
//#elif MC >= 1.3
        world.theProfiler.startSection(name);
//#endif
    }

    public static void profilerEnd(World world)
    {
//#if MC >= 1.0 && MC < 1.3
        Profiler.endSection();
//#elif MC >= 1.3
        world.theProfiler.endSection();
//#endif
    }

//#if MC < 1.3
    /** Nothing to send before 1.3: the client's own player holds the item itself. */
//#else
    /** Sends a server player their held item's slot again (after /rename changed it); the client's own player needs nothing. */
//#endif
    public static void sendHeldSlot(EntityPlayer player, ItemStack stack)
    {
//#if MC < 1.3
    }

    /** The block of emerald, or null before 1.3 (Legacy Storage Blocks): null. */
    public static Block emeraldBlock()
    {
        return null;
//#else
        if (player instanceof EntityPlayerMP)
        {
            sendSlot((EntityPlayerMP)player, 0, 36 + player.inventory.currentItem, stack);
        }
//#endif
    }

//#if MC < 1.3
    /**
     * Queues a task on the game's File IO thread, which writes the chunks: it runs once the thread has written what
     * was queued before it, and the thread waits for it (Kirmod's backups copy the world meanwhile). Returns false if
     * the version has no such thread: Beta 1.7.3 writes chunks at once, on the thread that saves them.
     */
    public static boolean queueFileIO(final Runnable task)
//#else
    /**
     * Whether Vec3 has one pool for every thread (Vec3D before 1.3): then chunk building can't be moved to other
     * threads safely, so Multi-Core Chunks is unavailable.
     */
    public static final boolean SHARED_VEC3_POOL = false;

//#endif
//#if MC >= 1.3 && MC < 1.5
    /** The block of emerald, or null before 1.3 (Legacy Storage Blocks). */
    public static Block emeraldBlock()
//#endif
//#if MC < 1.5
    {
//#endif
//#if MC < 1.0
        return false;
//#elif MC < 1.1
        ThreadedFileIOBase.field_40573_a.func_40567_a(new IThreadedFileIO()
//#elif MC < 1.3
        ThreadedFileIOBase.threadedIOInstance.queueIO(new IThreadedFileIO()
//#endif
//#if MC >= 1.0 && MC < 1.3
        {
//#endif
//#if MC == 1.0
            public boolean func_40550_A_()
//#elif MC >= 1.1 && MC < 1.3
            public boolean writeNextIO()
//#endif
//#if MC >= 1.0 && MC < 1.3
            {
                task.run();
                return false;
            }
        });
        return true;
//#elif MC >= 1.3 && MC < 1.5
        return Block.blockEmerald;
//#endif
//#if MC < 1.5
    }

//#endif
    /** RenderGlobal's world (RenderGlobal.theWorld). */
    public static Field renderGlobalWorldField()
    {
//#if MC < 1.3
        return KirUtil.findField(RenderGlobal.class, "worldObj");
//#else
        return KirUtil.findField(RenderGlobal.class, "theWorld");
//#endif
    }

    /* Added for the versions before 1.2 (which have them otherwise or not at all). */

    /** Gui.drawRect: fills a rectangle with an ARGB color (an instance method before 1.2.4). */
    public static void drawRect(int x1, int y1, int x2, int y2, int color)
    {
//#if MC < 1.2.4
        if (x1 < x2)
        {
            int var5 = x1;
            x1 = x2;
            x2 = var5;
        }

        if (y1 < y2)
        {
            int var6 = y1;
            y1 = y2;
            y2 = var6;
        }

        Tessellator var7 = Tessellator.instance;
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f((float)(color >> 16 & 255) / 255.0F, (float)(color >> 8 & 255) / 255.0F, (float)(color & 255) / 255.0F, (float)(color >> 24 & 255) / 255.0F);
        var7.startDrawingQuads();
        var7.addVertex((double)x1, (double)y2, 0.0D);
        var7.addVertex((double)x2, (double)y2, 0.0D);
        var7.addVertex((double)x2, (double)y1, 0.0D);
        var7.addVertex((double)x1, (double)y1, 0.0D);
        var7.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
//#else
        Gui.drawRect(x1, y1, x2, y2, color);
//#endif
    }

//#if MC < 1.5
    /** The game's "Done" button text (Alpha has no translations). */
    public static String doneText()
    {
//#if MC < b1.0
        return "Done";
//#else
        return StringTranslate.getInstance().translateKey("gui.done");
//#endif
    }

//#endif
//#if MC < b1.0
    /** RenderBlocks.blockAccess, private in Alpha. */
    private static final Field RENDER_BLOCKS_WORLD = KirUtil.findField(RenderBlocks.class, "blockAccess");

    /** The world a RenderBlocks draws from. */
    public static IBlockAccess renderBlocksWorld(RenderBlocks renderer)
    {
        try
        {
            return (IBlockAccess)RENDER_BLOCKS_WORLD.get(renderer);
        }
        catch (Exception var2)
        {
            return null;
        }
    }

//#endif

    /** A yes/no question screen that answers parent.confirmClicked(yes, id). */
    public static GuiScreen yesNo(GuiScreen parent, String question, String detail, int id)
    {
//#if MC < b1.0
        return new GuiYesNo(parent, question, detail, id);
//#elif MC < 1.2.4
        StringTranslate var4 = StringTranslate.getInstance();
        return new GuiYesNo(parent, question, detail, var4.translateKey("gui.yes"), var4.translateKey("gui.no"), id);
//#elif MC < 1.7
        return new GuiYesNo(parent, question, detail, id);
//#else
        return new GuiYesNo((GuiYesNoCallback)parent, question, detail, id);
//#endif
    }

//#if MC < 1.2
    /** The lighting items are drawn with in screens, as GuiContainer sets it up before 1.2. */
//#else
    /** RenderHelper.enableGUIStandardItemLighting: the lighting items are drawn with in screens. */
//#endif
    public static void enableGuiItemLighting()
    {
//#if MC < 1.2
        GL11.glPushMatrix();
        GL11.glRotatef(120.0F, 1.0F, 0.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GL11.glPopMatrix();
//#else
        RenderHelper.enableGUIStandardItemLighting();
//#endif
    }

//#if MC < 1.0
    /** Nothing: Beta 1.7.3 has no lightmap. */
//#elif MC < 1.2
    /** Sets the lightmap coordinates the next vertices are drawn with (OpenGlHelper.lightmapEnabled is the unit). */
//#else
    /** Sets the lightmap coordinates the next vertices are drawn with (OpenGlHelper.setLightmapTextureCoords). */
//#endif
    public static void setLightmapCoords(float u, float v)
    {
//#if MC >= 1.0 && MC < 1.2.4
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapEnabled, u, v);
//#elif MC >= 1.2.4
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, u, v);
//#endif
    }

    /** Switches the client texture unit to the lightmap's (true) or the default one (false). */
    public static void clientTextureLightmap(boolean lightmap)
    {
//#if MC >= 1.0 && MC < 1.2.4
        OpenGlHelper.setClientActiveTexture(lightmap ? OpenGlHelper.lightmapEnabled : OpenGlHelper.lightmapDisabled);
//#elif MC >= 1.2.4
        OpenGlHelper.setClientActiveTexture(lightmap ? OpenGlHelper.lightmapTexUnit : OpenGlHelper.defaultTexUnit);
//#endif
    }

    /** Whether the block has a tile entity (Block.hasTileEntity). */
    public static boolean hasTileEntity(Block block)
    {
//#if MC < 1.2
        return Block.isBlockContainer[block.blockID];
//#elif MC < 1.2.4
        return block.func_48205_p();
//#else
        return block.hasTileEntity();
//#endif
    }

    /** Tessellator.setTranslation: the offset added to every vertex. */
    public static void setTranslation(Tessellator tessellator, double x, double y, double z)
    {
//#if MC < 1.2.4
        tessellator.setTranslationD(x, y, z);
//#else
        tessellator.setTranslation(x, y, z);
//#endif
    }

//#if MC < 1.2
    /** The head turns with the body before 1.2: nothing to keep. */
//#else
    /** An entity's head yaw and the last tick's (from 1.2 the head turns apart from the body), to put back with setHeadYaw. */
//#endif
    public static float[] headYaw(Entity entity)
    {
//#if MC < 1.2
        return new float[0];
//#elif MC < 1.2.4
        return new float[] {((EntityLiving)entity).prevRotationYaw2, ((EntityLiving)entity).prevRotationYaw3};
//#elif MC < 1.6
        return new float[] {((EntityLiving)entity).rotationYawHead, ((EntityLiving)entity).prevRotationYawHead};
//#else
        return new float[] {((EntityLivingBase)entity).rotationYawHead, ((EntityLivingBase)entity).prevRotationYawHead};
//#endif
    }

    public static void setHeadYaw(Entity entity, float[] yaw)
    {
//#if MC >= 1.2 && MC < 1.2.4
        ((EntityLiving)entity).prevRotationYaw2 = yaw[0];
        ((EntityLiving)entity).prevRotationYaw3 = yaw[1];
//#elif MC >= 1.2.4 && MC < 1.6
        ((EntityLiving)entity).rotationYawHead = yaw[0];
        ((EntityLiving)entity).prevRotationYawHead = yaw[1];
//#elif MC >= 1.6
        ((EntityLivingBase)entity).rotationYawHead = yaw[0];
        ((EntityLivingBase)entity).prevRotationYawHead = yaw[1];
//#endif
    }

//#if MC >= a1.2
//#if MC < 1.2
    /** A biome like jungle for previews: swampland (jungles come with 1.2). */
//#else
    /** The jungle biome (from 1.2), for previews. */
//#endif
    public static BiomeGenBase jungleBiome()
    {
//#if MC < 1.2
        return BiomeGenBase.swampland;
//#elif MC < 1.2.4
        return BiomeGenBase.field_48416_w;
//#else
        return BiomeGenBase.jungle;
//#endif
    }
//#endif

    /** Reads a gzipped NBT file (CompressedStreamTools.readCompressed). */
//#if MC < 1.3
    public static NBTTagCompound readCompressed(InputStream in) throws IOException
    {
//#endif
//#if MC < 1.0
        return CompressedStreamTools.func_1138_a(in);
//#elif MC < 1.2
        return CompressedStreamTools.loadGzippedCompoundFromOutputStream(in);
//#elif MC < 1.3
        return CompressedStreamTools.readCompressed(in);
//#endif
//#if MC < 1.3
    }

    public static void writeCompressed(NBTTagCompound tag, java.io.OutputStream out) throws IOException
    {
//#endif
//#if MC < 1.2
        CompressedStreamTools.writeGzippedCompoundToOutputStream(tag, out);
//#elif MC < 1.3
        CompressedStreamTools.writeCompressed(tag, out);
//#endif
//#if MC < 1.3
    }

//#endif
//#if MC < 1.0
    /** Beta 1.7.3 has no lightmap. */
//#elif MC < 1.2
    /** EntityRenderer's lightmap texture field (EntityRenderer.emptyTexture; lightmapTexture from 1.2). */
//#else
    /** EntityRenderer's lightmap texture field (EntityRenderer.lightmapTexture). */
//#endif
    public static Field lightmapTextureField()
    {
//#if MC < 1.0
        return null;
//#elif MC < 1.2
        return KirUtil.findField(EntityRenderer.class, "emptyTexture");
//#else
        return KirUtil.findField(EntityRenderer.class, "lightmapTexture");
//#endif
    }

//#if MC < 1.0
    /** Item stacks carry no NBT data before 1.0. */
//#else
    /** Whether the stack carries NBT data (ItemStack.hasTagCompound). */
//#endif
    public static boolean hasTag(ItemStack stack)
    {
//#if MC < 1.0
        return false;
//#elif MC < 1.1
        return stack.func_40710_n();
//#else
        return stack.hasTagCompound();
//#endif
    }

    /** The stack's NBT data (ItemStack.stackTagCompound), or null. */
    public static NBTTagCompound stackTag(ItemStack stack)
    {
//#if MC < 1.0
        return null;
//#elif MC < 1.1
        return stack.field_40715_d;
//#elif MC < 1.8
        return stack.stackTagCompound;
//#else
        return stack.getTagCompound();
//#endif
    }

    public static void setStackTag(ItemStack stack, NBTTagCompound tag)
    {
//#if MC == 1.0
        stack.func_40706_d(tag);
//#elif MC >= 1.1
        stack.setTagCompound(tag);
//#endif
    }

//#if MC < 1.0
    /** Nothing: RenderItem has no zLevel before 1.0 (items are drawn at one depth). */
//#else
    /** RenderItem.zLevel: how far in front items are drawn. */
//#endif
    public static void setZLevel(RenderItem renderer, float z)
    {
//#if MC == 1.0
        renderer.field_40268_b = z;
//#elif MC >= 1.1
        renderer.zLevel = z;
//#endif
    }

    /** Whether the HUD draws a row of armor or air bubbles above the hotbar (the held item's name then goes higher). */
    public static boolean hasArmorOrAirRow(EntityPlayer player)
    {
//#if MC < 1.0
        return player instanceof EntityPlayerSP && ((EntityPlayerSP)player).getPlayerArmorValue() > 0 || player.isInsideOfMaterial(Material.water) || player.air < 300;
//#elif MC < 1.1
        return player instanceof EntityPlayerSP && ((EntityPlayerSP)player).getPlayerArmorValue() > 0 || player.isInsideOfMaterial(Material.water) || player.func_41001_Z() < 300;
//#else
        return player.getTotalArmorValue() > 0 || player.isInsideOfMaterial(Material.water) || player.getAir() < 300;
//#endif
    }

    /**
     * Copies where a player model's limbs are (ModelBiped's head, body, arm and leg angles and rotation points) from
     * one model to another, so items attached to the other model's parts follow the limbs drawn by the first.
     */
    public static void copyBipedAngles(ModelBiped from, ModelBiped to)
    {
        copyPartAngles(from.bipedHead, to.bipedHead);
        copyPartAngles(from.bipedHeadwear, to.bipedHeadwear);
        copyPartAngles(from.bipedBody, to.bipedBody);
        copyPartAngles(from.bipedRightArm, to.bipedRightArm);
        copyPartAngles(from.bipedLeftArm, to.bipedLeftArm);
        copyPartAngles(from.bipedRightLeg, to.bipedRightLeg);
        copyPartAngles(from.bipedLeftLeg, to.bipedLeftLeg);
    }

    /** Copies a model part's rotation angles and rotation point to another part. */
    private static void copyPartAngles(ModelRenderer from, ModelRenderer to)
    {
        to.rotateAngleX = from.rotateAngleX;
        to.rotateAngleY = from.rotateAngleY;
        to.rotateAngleZ = from.rotateAngleZ;
        to.rotationPointX = from.rotationPointX;
        to.rotationPointY = from.rotationPointY;
        to.rotationPointZ = from.rotationPointZ;
    }

    /** Copies how a player model holds its items and stands (ModelBiped's pose fields) from one model to another. */
    public static void copyBipedPose(ModelBiped from, ModelBiped to)
    {
//#if MC < 1.1
        to.field_1279_h = from.field_1279_h;
        to.field_1278_i = from.field_1278_i;
//#else
        to.heldItemLeft = from.heldItemLeft;
        to.heldItemRight = from.heldItemRight;
//#endif
        to.isSneak = from.isSneak;
//#if MC == 1.0
        to.field_40333_u = from.field_40333_u;
//#elif MC >= 1.1
        to.aimedBow = from.aimedBow;
//#endif
//#if MC < 1.3
    }

//#endif
    /** Whether the player controller is the creative one (PlayerController.isInCreativeMode). */
//#if MC < 1.3
    public static boolean isCreative(PlayerController controller)
    {
//#endif
//#if MC < 1.0
        return false;
//#elif MC < 1.3
        return controller.isInCreativeMode();
//#endif
    }

    /* Added for Beta 1.7.3, which has these otherwise or not at all. */

//#if MC >= b1.0
    /** A container's slots (Container.inventorySlots). */
    public static java.util.List slots(Container container)
    {
//#if MC < 1.0
        return container.slots;
//#else
        return container.inventorySlots;
//#endif
    }
//#endif

    /** Whether the screen is the creative inventory (GuiContainerCreative). */
    public static boolean isCreativeScreen(GuiScreen screen)
    {
//#if MC < 1.0
        return false;
//#else
        return screen instanceof GuiContainerCreative;
//#endif
    }

    public static boolean isEnchantingScreen(GuiScreen screen)
    {
//#if MC < 1.0
        return false;
//#else
        return screen instanceof GuiEnchantment;
//#endif
    }

//#if MC >= b1.0
    public static boolean isEnchantingContainer(Container container)
    {
//#if MC < 1.0
        return false;
//#else
        return container instanceof ContainerEnchantment;
//#endif
    }

    public static boolean isBrewingContainer(Container container)
    {
//#if MC < 1.0
        return false;
//#else
        return container instanceof ContainerBrewingStand;
//#endif
    }
//#endif

//#if MC < 1.0
    /** Item.isDamagable (isDamageable from 1.0). */
//#else
    /** Item.isDamageable: whether the item wears out. */
//#endif
    public static boolean isDamageable(Item item)
    {
//#if MC < b1.0
        return item.getMaxDamage() > 0;
//#elif MC < 1.0
        return item.isDamagable();
//#else
        return item.isDamageable();
//#endif
    }

//#if MC < b1.0 && MC >= a1.2
    /**
     * Alpha's colorizers read grass.png and foliage.png once into a private static array, with no setter: the new
     * colormap is copied into that array.
     */
    private static void setColormap(Class colorizer, int[] colors)
    {
        java.lang.reflect.Field[] var2 = colorizer.getDeclaredFields();

        for (int var3 = 0; var3 < var2.length; ++var3)
        {
            if (var2[var3].getType() == int[].class && java.lang.reflect.Modifier.isStatic(var2[var3].getModifiers()))
            {
                try
                {
                    var2[var3].setAccessible(true);
                    int[] var4 = (int[])var2[var3].get((Object)null);
                    System.arraycopy(colors, 0, var4, 0, Math.min(colors.length, var4.length));
                }
                catch (Exception var5)
                {
                    KirUtil.log("Could not set the colormap of " + colorizer.getName(), var5);
                }

                return;
            }
        }
    }

//#endif
//#if MC >= a1.2
    /** ColorizerGrass.setGrassBiomeColorizer: the grass colormap. */
    public static void setGrassColors(int[] colors)
    {
//#if MC < b1.0
        setColormap(ColorizerGrass.class, colors);
//#elif MC < 1.0
        ColorizerGrass.func_28181_a(colors);
//#else
        ColorizerGrass.setGrassBiomeColorizer(colors);
//#endif
    }
//#endif

//#if MC < 1.0
    /** EntityRenderer.func_905_b (setupOverlayRendering from 1.0). */
//#else
    /** EntityRenderer.setupOverlayRendering: the 2D projection the HUD and screens are drawn with. */
//#endif
    public static void setupOverlay(Minecraft mc)
    {
//#if MC < 1.0
        mc.entityRenderer.func_905_b();
//#else
        mc.entityRenderer.setupOverlayRendering();
//#endif
    }

//#if MC < 1.0
    /** Nothing: Beta 1.7.3's KeyBinding looks keys up by going through them all. */
//#else
    /** KeyBinding.resetKeyBindingArrayAndHash: after key codes change. */
//#endif
    public static void resetKeyBindings()
    {
//#if MC >= 1.0
        KeyBinding.resetKeyBindingArrayAndHash();
//#endif
    }

    /**
     * Lets go of every key binding (as the game does when a screen opens), so one unbound while held doesn't stay down.
     * Before 1.0 bindings have no state of their own.
     */
    public static void releaseKeyBindings()
    {
//#if MC >= 1.0
        KeyBinding.unPressAllKeys();
//#endif
    }

    /** GameSettings.thirdPersonView: 0 first person, 1 behind, 2 in front. */
    public static int thirdPersonView(GameSettings settings)
    {
//#if MC < 1.0
        return settings.thirdPersonView ? 1 : 0;
//#else
        return settings.thirdPersonView;
//#endif
    }

    public static void setThirdPersonView(GameSettings settings, int view)
    {
//#if MC < 1.0
        settings.thirdPersonView = view != 0;
//#else
        settings.thirdPersonView = view;
//#endif
    }

//#if MC < 1.0
    /** Beta 1.7.3 has no field of view setting (always 70 degrees, 0 on 1.0's scale). */
//#else
    /** GameSettings.fovSetting: 0 is 70 degrees, 1 is 110. */
//#endif
    public static float fovSetting(GameSettings settings)
    {
//#if MC < 1.0
        return 0.0F;
//#elif MC < 1.8
        return settings.fovSetting;
//#else
        // The slider's 0 to 1 as before 1.8, which keeps the field of view in degrees (70 to 110).
        return (settings.fovSetting - 70.0F) / 40.0F;
//#endif
    }

    public static void setFovSetting(GameSettings settings, float fov)
    {
//#if MC >= 1.0 && MC < 1.8
        settings.fovSetting = fov;
//#elif MC >= 1.8
        settings.fovSetting = 70.0F + fov * 40.0F;
//#endif
    }

//#if MC < 1.0
    /** Nothing: no lightmap. */
//#else
    /** EntityRenderer.enableLightmap and disableLightmap, around drawing tile entities. */
//#endif
    public static void enableLightmap(Minecraft mc, float partialTicks)
    {
//#if MC >= 1.0
//#if MC < 1.8
        mc.entityRenderer.enableLightmap((double)partialTicks);
//#else
        mc.entityRenderer.enableLightmap();
//#endif
//#endif
    }

    public static void disableLightmap(Minecraft mc, float partialTicks)
    {
//#if MC >= 1.0
//#if MC < 1.8
        mc.entityRenderer.disableLightmap((double)partialTicks);
//#else
        mc.entityRenderer.disableLightmap();
//#endif
//#endif
    }

    /** Lights a tile entity about to be drawn, as TileEntityRenderer does: the lightmap at its block. */
    public static void lightTileEntity(World world, TileEntity tileEntity)
    {
//#if MC < 1.0
        float var2 = world.getLightBrightness(tileX(tileEntity), tileY(tileEntity), tileZ(tileEntity));
        GL11.glColor3f(var2, var2, var2);
//#else
//#if MC < 1.8
        int var2 = world.getLightBrightnessForSkyBlocks(tileX(tileEntity), tileY(tileEntity), tileZ(tileEntity), 0);
//#else
        int var2 = world.getCombinedLight(tileEntity.getPos(), 0);
//#endif
        setLightmapCoords((float)(var2 % 65536), (float)(var2 / 65536));
//#endif
    }

    /** TileEntity.isInvalid: removed from the world. */
    public static boolean isInvalid(TileEntity tileEntity)
    {
//#if MC < a1.2
        // Alpha's tile entities have no removed flag: one is gone when the world has another (or none) there.
        return tileEntity.world == null || tileEntity.world.getBlockTileEntity(tileEntity.x, tileEntity.y, tileEntity.z) != tileEntity;
//#elif MC < b1.7
        // Before Beta 1.7 (pistons) tile entities have no removed flag: one is gone when the world has another (or none) there.
        return tileEntity.worldObj == null || tileEntity.worldObj.getBlockTileEntity(tileEntity.xCoord, tileEntity.yCoord, tileEntity.zCoord) != tileEntity;
//#elif MC < 1.0
        return tileEntity.func_31006_g();
//#else
        return tileEntity.isInvalid();
//#endif
    }

//#if MC < 1.0
    /** No End before 1.0. */
//#else
    /** Whether the tile entity is an end portal's (from 1.0). */
//#endif
    public static boolean isEndPortal(TileEntity tileEntity)
    {
//#if MC < 1.0
        return false;
//#else
        return tileEntity instanceof TileEntityEndPortal;
    }

    /** The inventory a slot shows (Slot.inventory). */
    public static IInventory slotInventory(Slot slot)
    {
        return slot.inventory;
//#endif
    }

    /** Whether the version has the End (from 1.0). */
//#if MC < 1.0
    public static final boolean HAS_END = false;
//#else
    public static final boolean HAS_END = true;
//#endif

    /** Whether the version lights the world through a lightmap (from 1.0; Beta 1.7.3 colors by brightness). */
//#if MC < 1.0
    public static final boolean HAS_LIGHTMAP = false;
//#else
    public static final boolean HAS_LIGHTMAP = true;
//#endif

    /** Whether the title screen has a panorama (from 1.0), which Panorama Screenshots take pictures for. */
//#if MC < 1.0
    public static final boolean HAS_TITLE_PANORAMA = false;
//#else
    public static final boolean HAS_TITLE_PANORAMA = true;
//#endif

    /** Whether item stacks carry NBT data (from 1.0), which /rename writes the name into. */
//#if MC < 1.0
    public static final boolean HAS_ITEM_NBT = false;
//#else
    public static final boolean HAS_ITEM_NBT = true;
//#endif

    /* ------------------------------------------------------------------ 3D Dropped Items (1.40, KirModuleItems3D) */

    /**
     * Whether RenderItem can draw dropped items as thick 3D sprites itself (from 1.4, with Fancy graphics). Before 1.4
     * KirModuleItems3D draws them; from 1.4 it only tells vanilla's renderer which way to draw them.
     */
//#if MC < 1.4
    public static final boolean VANILLA_3D_DROPPED_ITEMS = false;
//#else
    public static final boolean VANILLA_3D_DROPPED_ITEMS = true;
//#endif

//#if MC < 1.4
    /** EntityItem's stack (a field before 1.4). */
    public static ItemStack entityItemStack(EntityItem entity)
    {
        return entity.item;
    }

    /** The random start of an EntityItem's bobbing and spinning (MCP names it from 1.3). */
    public static float entityItemHoverStart(EntityItem entity)
    {
//#if MC < 1.3
        return entity.field_804_d;
//#else
        return entity.hoverStart;
//#endif
    }

    /**
     * What a dropped item's color is multiplied by for the light it is in: Beta 1.7.3 has no lightmap, so the
     * entity's brightness; from 1.0 the lightmap lights it and this is 1.
     */
    public static float entityItemBrightness(EntityItem entity, float partialTicks)
    {
//#if MC < 1.0
        return entity.getEntityBrightness(partialTicks);
//#else
        return 1.0F;
//#endif
    }

    /**
     * How many layers an item is drawn in: 2 for potions (bottle and liquid; 1.0 drew them specially, 1.1 made it
     * Item.requiresMultipleRenderPasses), 1 for everything else.
     */
    public static int itemRenderPasses(ItemStack stack)
    {
//#if MC < 1.0
        return 1;
//#elif MC < 1.1
        return stack.itemID == itemID(Item.potion) ? 2 : 1;
//#elif MC < 1.3
        return stack.getItem().func_46058_c() ? 2 : 1;
//#else
        return stack.getItem().requiresMultipleRenderPasses() ? 2 : 1;
//#endif
    }

    /** The items.png (or terrain.png) index of one layer of an item (see itemRenderPasses), as RenderItem draws it. */
    public static int itemIconForPass(ItemStack stack, int pass)
    {
//#if MC < 1.0
        return stack.getIconIndex();
//#elif MC < 1.1
        return itemRenderPasses(stack) == 2 && pass == 0 ? 141 : stack.getIconIndex();
//#elif MC < 1.3
        return itemRenderPasses(stack) == 2 ? stack.getItem().func_46057_a(stack.getItemDamage(), pass) : stack.getIconIndex();
//#else
        return itemRenderPasses(stack) == 2 ? stack.getItem().getIconFromDamageForRenderPass(stack.getItemDamage(), pass) : stack.getIconIndex();
//#endif
    }

    /** The color (0xRRGGBB) one layer of an item is tinted with: dyed leather, potion liquid, spawn egg spots... */
    public static int itemColorForPass(ItemStack stack, int pass)
    {
//#if MC < b1.0
        return 0xFFFFFF;
//#elif MC < 1.1
        return pass == 0 ? stack.getItem().getColorFromDamage(stack.getItemDamage()) : 0xFFFFFF;
//#else
        return stack.getItem().getColorFromDamage(stack.getItemDamage(), pass);
//#endif
    }

    /** Whether an item shimmers with the enchantment glint (from 1.0). */
    public static boolean itemHasGlint(ItemStack stack)
    {
//#if MC < 1.0
        return false;
//#elif MC < 1.2
        return stack.func_40713_r();
//#else
        return stack.hasEffect();
//#endif
    }
//#endif

//#if MC >= b1.0
    /* ------------------------------------------------------------------ Statistics (1.40, KirStats; none in Alpha) */

    /** Whether each singleplayer world keeps its own stats on the server, with kill stats per mob (from 1.7). */
//#if MC < 1.7
    public static final boolean HAS_WORLD_STATS = false;
//#else
    public static final boolean HAS_WORLD_STATS = true;
//#endif

    /** Every registered stat and achievement (StatList.allStats). */
    public static List allStats()
    {
//#if MC < 1.2
        return StatList.field_25188_a;
//#else
        return StatList.allStats;
//#endif
    }

    /** A stat's id as text: a number before 1.7 (2000), a name from 1.7 ("stat.walkOneCm"). */
    public static String statKey(StatBase stat)
    {
        return String.valueOf(stat.statId);
    }

    /** A stat's name in the game's language. */
    public static String statName(StatBase stat)
    {
//#if MC < 1.7
        return stat.toString();
//#elif MC < 1.8
        return stat.func_150951_e().getUnformattedText();
//#else
        return stat.getStatName().getUnformattedText();
//#endif
    }

    /** A value of a stat as the stats screen writes it (time, distance or a plain count). */
    public static String formatStat(StatBase stat, int value)
    {
//#if MC < 1.3
        return stat.func_27084_a(value);
//#elif MC < 1.8
        return stat.func_75968_a(value);
//#else
        return stat.format(value);
//#endif
    }

    /**
     * The block or item a stat counts (mined, crafted, used or broken), or -1. Before 1.7 these are numbered by kind
     * (KirStats.MINE_BASE...) plus the item id; from 1.7 the stat holds its item.
     */
    public static int statItemId(StatBase stat)
    {
//#if MC < 1.7
        int var1 = stat.statId;
        return var1 >= 0x1000000 && var1 < 0x1040000 ? var1 & 0xFFFF : -1;
//#else
        if (stat instanceof StatCrafting && ((StatCrafting)stat).func_150959_a() != null)
        {
            return Item.getIdFromItem(((StatCrafting)stat).func_150959_a());
        }

        return -1;
//#endif
    }

    /**
     * The mobs with kill stats (from 1.7; none before): for each, {spawn egg damage (Integer), entity name,
     * "killed" stat, "killed by" stat}.
     */
    public static List mobStats()
    {
        List var0 = new ArrayList();
//#if MC >= 1.7
        Iterator var1 = EntityList.entityEggs.values().iterator();

        while (var1.hasNext())
        {
            EntityList.EntityEggInfo var2 = (EntityList.EntityEggInfo)var1.next();
            String var3 = EntityList.getStringFromID(var2.spawnedID);

            if (var3 != null && var2.field_151512_d != null && var2.field_151513_e != null)
            {
                var0.add(new Object[] {Integer.valueOf(var2.spawnedID), StatCollector.translateToLocal("entity." + var3 + ".name"), var2.field_151512_d, var2.field_151513_e});
            }
        }
//#endif
        return var0;
    }

    /** The stats the client keeps: the game's own before 1.7, the player's (sent by the server) from 1.7. */
    public static StatFileWriter clientStats(Minecraft mc)
    {
//#if MC < 1.7
        return mc.statFileWriter;
//#elif MC < 1.8
        return mc.thePlayer == null ? null : mc.thePlayer.func_146107_m();
//#else
        return mc.thePlayer == null ? null : mc.thePlayer.getStatFileWriter();
//#endif
    }

    /** A stat's value in a StatFileWriter. */
    public static int statValue(StatFileWriter writer, StatBase stat)
    {
//#if MC < 1.8
        return writer.writeStat(stat);
//#else
        return writer.readStat(stat);
//#endif
    }

    /** The launcher's user name, which names the stats files before 1.7. */
    public static String sessionUsername(Minecraft mc)
    {
//#if MC < 1.6
        return mc.session != null ? mc.session.username : null;
//#else
        return mc.getSession() != null ? mc.getSession().getUsername() : null;
//#endif
    }

//#if MC < 1.7
//#if MC < 1.3
    private static final Field STATS_TOTAL = KirUtil.findField(StatFileWriter.class, "field_25102_a");
    private static final Field STATS_UNSENT = KirUtil.findField(StatFileWriter.class, "field_25101_b");
    private static final Field STATS_CHANGED = KirUtil.findField(StatFileWriter.class, "field_27189_c");
//#else
    private static final Field STATS_TOTAL = KirUtil.findField(StatFileWriter.class, "field_77457_a");
    private static final Field STATS_UNSENT = KirUtil.findField(StatFileWriter.class, "field_77455_b");
    private static final Field STATS_CHANGED = KirUtil.findField(StatFileWriter.class, "field_77456_c");
//#endif

    /**
     * Sets the client's stats to values (StatBase to Integer; a stat left out becomes 0, so an achievement left out is
     * locked again) and writes the stats file at once. Before 1.7 the client keeps the stats: a total, and the part
     * not yet sent to Mojang's long-gone stats server, which is what the game saves (stats_USER_unsent.dat). The
     * part the server once confirmed (stats_USER.dat, usually absent) is kept, so the totals come out as asked.
     * Main thread. Returns false if the game's fields could not be reached.
     */
    public static boolean setClientStats(Minecraft mc, Map values)
    {
        StatFileWriter var2 = mc.statFileWriter;

        if (var2 == null || STATS_TOTAL == null || STATS_UNSENT == null)
        {
            return false;
        }

        try
        {
            Map var3 = (Map)STATS_TOTAL.get(var2);
            Map var4 = (Map)STATS_UNSENT.get(var2);
            Map var5 = new HashMap();
            Iterator var6 = var3.keySet().iterator();

            // What the stats server confirmed: the total less the unsent part.
            while (var6.hasNext())
            {
                Object var7 = var6.next();
                Integer var8 = (Integer)var3.get(var7);
                Integer var9 = (Integer)var4.get(var7);
                int var10 = (var8 == null ? 0 : var8.intValue()) - (var9 == null ? 0 : var9.intValue());

                if (var10 != 0)
                {
                    var5.put(var7, Integer.valueOf(var10));
                }
            }

            var3.clear();
            var4.clear();
            Iterator var11 = values.keySet().iterator();

            while (var11.hasNext())
            {
                Object var12 = var11.next();
                int var13 = ((Integer)values.get(var12)).intValue();

                if (var13 == 0)
                {
                    continue;
                }

                Integer var14 = (Integer)var5.get(var12);
                var3.put(var12, Integer.valueOf(var13));
                var4.put(var12, Integer.valueOf(var13 - (var14 == null ? 0 : var14.intValue())));
            }

            if (STATS_CHANGED != null)
            {
                STATS_CHANGED.setBoolean(var2, true);
            }

            var2.syncStats();
            return true;
        }
        catch (Exception var15)
        {
            KirUtil.log("Could not set the statistics", var15);
            return false;
        }
    }
//#else
    private static final Field STATS_MAP = KirUtil.findField(StatFileWriter.class, "field_150875_a");

    /** The integrated server's stats of the host player (from 1.7 the server keeps each player's stats in the world), or null. */
    public static StatisticsFile serverStats(Minecraft mc)
    {
        EntityPlayerMP var1 = hostPlayer(mc);
//#if MC < 1.8
        return var1 == null ? null : MinecraftServer.getServer().getConfigurationManager().func_152602_a(var1);
//#else
        return var1 == null ? null : MinecraftServer.getServer().getConfigurationManager().getPlayerStatsFile(var1);
//#endif
    }

    /** The host player on the integrated server, or null outside singleplayer. */
    public static EntityPlayerMP hostPlayer(Minecraft mc)
    {
        IntegratedServer var1 = mc.getIntegratedServer();

        if (var1 == null || mc.thePlayer == null || MinecraftServer.getServer() != var1 || var1.getConfigurationManager() == null)
        {
            return null;
        }

        return playerByName(var1, username(mc.thePlayer));
    }

    /** The seed of the singleplayer world, which tells two worlds of the same folder name apart. */
    public static long serverSeed(Minecraft mc)
    {
        IntegratedServer var1 = mc.getIntegratedServer();
        return var1 != null && var1.worldServers != null && var1.worldServers.length > 0 && var1.worldServers[0] != null ? var1.worldServers[0].getSeed() : 0L;
    }

    /**
     * Sets the host player's stats on the integrated server to values (StatBase to Integer; a stat left out becomes 0)
     * and saves them to the world, then sends them to the client. The map is written directly, so restoring an
     * achievement doesn't announce it in chat as earning it does. Server thread.
     */
    public static boolean setServerStats(Minecraft mc, EntityPlayerMP player, Map values)
    {
//#if MC < 1.8
        StatisticsFile var3 = MinecraftServer.getServer().getConfigurationManager().func_152602_a(player);
//#else
        StatisticsFile var3 = MinecraftServer.getServer().getConfigurationManager().getPlayerStatsFile(player);
//#endif

        if (var3 == null || STATS_MAP == null)
        {
            return false;
        }

        try
        {
            Map var4 = (Map)STATS_MAP.get(var3);
            Map var5 = new HashMap();
            Iterator var6 = var4.keySet().iterator();

            // Everything the player had is sent, so stats that go to 0 go to 0 on the client too.
            while (var6.hasNext())
            {
                var5.put(var6.next(), Integer.valueOf(0));
            }

            var4.clear();
            Iterator var7 = values.keySet().iterator();

            while (var7.hasNext())
            {
                StatBase var8 = (StatBase)var7.next();
                int var9 = ((Integer)values.get(var8)).intValue();

                if (var9 != 0)
                {
                    TupleIntJsonSerializable var10 = new TupleIntJsonSerializable();
                    var10.setIntegerValue(var9);
                    var4.put(var8, var10);
                }

                var5.put(var8, Integer.valueOf(var9));
            }

            var3.func_150877_d();
//#if MC < 1.8
            var3.func_150883_b();
//#else
            var3.saveStatFile();
//#endif

            // The client's copy first, so achievements coming back don't pop up as newly earned.
            StatFileWriter var11 = clientStats(mc);

            if (var11 != null)
            {
                Iterator var12 = var5.keySet().iterator();

                while (var12.hasNext())
                {
                    StatBase var13 = (StatBase)var12.next();
//#if MC < 1.8
                    var11.func_150873_a(mc.thePlayer, var13, ((Integer)var5.get(var13)).intValue());
//#else
                    var11.unlockAchievement(mc.thePlayer, var13, ((Integer)var5.get(var13)).intValue());
//#endif
                }
            }

            player.playerNetServerHandler.sendPacket(new S37PacketStatistics(var5));
            return true;
        }
        catch (Exception var14)
        {
            KirUtil.log("Could not set the statistics", var14);
            return false;
        }
    }

    /** Asks the server for the player's stats, as vanilla's stats screen does when it opens. */
    public static void requestStats(Minecraft mc)
    {
        if (mc.getNetHandler() != null)
        {
            mc.getNetHandler().addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.REQUEST_STATS));
        }
    }
//#endif

    /** The screen vanilla's stats screen goes back to. */
    private static final Field STATS_PARENT = KirUtil.findField(GuiStats.class,
//#if MC < 1.0
        "field_27152_a");
//#elif MC < 1.7
        "parentGui");
//#else
        "field_146549_a");
//#endif

    /** The screen an open vanilla stats screen returns to, or null. */
    public static GuiScreen statsParent(GuiStats screen)
    {
        try
        {
            return STATS_PARENT == null ? null : (GuiScreen)STATS_PARENT.get(screen);
        }
        catch (Exception var2)
        {
            return null;
        }
    }

    /** Vanilla's stats screen over parent. */
    public static GuiStats newVanillaStats(Minecraft mc, GuiScreen parent)
    {
        return new GuiStats(parent, clientStats(mc));
    }
//#endif

    /** Whether the F3 debug screen is on (GameSettings.showDebugInfo; Alpha has no F3 debug screen). */
    public static boolean showDebugInfo(Minecraft mc)
    {
//#if MC < b1.0
        return false;
//#else
        return mc.gameSettings.showDebugInfo;
//#endif
    }

    /** Sets the F3 debug screen state. */
    public static void setShowDebugInfo(Minecraft mc, boolean show)
    {
//#if MC >= b1.0
        mc.gameSettings.showDebugInfo = show;
//#endif
    }

    /** Clears the chat (GuiIngame.clearChatMessages before 1.3, GuiNewChat's from 1.3; Beta 1.6.6 has none). */
    public static void clearChat(Minecraft mc)
    {
        if (mc.ingameGUI == null)
        {
            return;
        }

//#if MC >= b1.7 && MC < 1.3
        mc.ingameGUI.clearChatMessages();
//#elif MC >= 1.3 && MC < 1.5
        mc.ingameGUI.getChatGUI().func_73761_a();
//#elif MC >= 1.5 && MC < 1.7
        mc.ingameGUI.getChatGUI().clearChatMessages();
//#elif MC == 1.7.10
        mc.ingameGUI.getChatGUI().func_146231_a();
//#elif MC >= 1.8
        mc.ingameGUI.getChatGUI().clearChatMessages();
//#endif
    }

    /** Reloads textures and resources. */
    public static void refreshTextures(Minecraft mc)
    {
//#if MC < 1.6
        mc.renderEngine.refreshTextures();
//#else
        mc.refreshResources();
//#endif
    }

    /** Reloads sounds. */
    public static void reloadSounds(Minecraft mc)
    {
//#if MC < 1.6
        mc.sndManager.closeMinecraft();
        mc.sndManager.loadSoundSettings(mc.gameSettings);
//#elif MC < 1.7
        mc.sndManager.onResourceManagerReload(null);
//#else
        mc.getSoundHandler().onResourceManagerReload(null);
//#endif
    }

    /*
     * The HUD (KirHud and the Interface tab's HUD modules; Kirmod Extras' until 1.41).
     */

    /** The HUD's icons texture (hearts, armor, food), for KirCompat.textureId. */
//#if MC < 1.6
    public static final String ICONS_TEXTURE = "/gui/icons.png";
//#else
    public static final String ICONS_TEXTURE = "textures/gui/icons.png";
//#endif

//#if MC < 1.0
    /** Whether the HUD draws the armor bar above the hearts, on the left: from Beta 1.8. Beta 1.7.3 draws it right of the hearts, where the food bar went later. */
    public static final boolean ARMOR_ABOVE_HEARTS = false;
//#else
    /** Whether the HUD draws the armor bar above the hearts, on the left (from Beta 1.8; Beta 1.7.3 draws it right of them). */
    public static final boolean ARMOR_ABOVE_HEARTS = true;
//#endif

    /** Whether the HUD shows the health of the player's mount where the food bar is (from 1.6, riding a living entity). */
    public static boolean mountHealthShown(EntityPlayer player)
    {
//#if MC < 1.6
        return false;
//#else
        return player != null && player.ridingEntity instanceof EntityLivingBase;
//#endif
    }

//#if MC >= 1.0
    /** The player's experience level (EntityPlayer.experienceLevel; playerLevel on the client before 1.2's MCP). */
    public static int experienceLevel(EntityPlayer player)
    {
//#if MC < 1.2
        return player.playerLevel;
//#else
        return player.experienceLevel;
//#endif
    }

//#endif
    /** The health of an entity, as a float (EntityLivingBase.getHealth; before 1.6 it returns int). */
    public static float entityHealth(EntityLiving entity)
    {
//#if MC < 1.6
        return (float)entity.health;
//#elif MC < 1.7
        return ((EntityLivingBase)entity).getHealth();
//#else
        return ((EntityLivingBase)(Entity)entity).getHealth();
//#endif
    }

    /**
     * The health of a mob in the client's world, or -1 if it isn't known: before 1.6 servers don't send it, so the
     * client's copy of a mob always looks unhurt. In singleplayer it is read from the integrated server's own mob.
     */
    public static float mobHealth(Minecraft mc, EntityLiving mob)
    {
//#if MC < 1.3
        if (isRemote(mc.theWorld))
        {
            return -1.0F;
        }

//#elif MC < 1.6
        // The client is told when a mob dies.
        if (isRemote(mc.theWorld) && !KirLocalGame.isLocal(mc) && mob.health > 0)
        {
            MinecraftServer var2 = mc.getIntegratedServer();
            WorldServer var3 = var2 == null ? null : var2.worldServerForDimension(mc.thePlayer.dimension);
            Entity var4 = var3 == null ? null : var3.getEntityByID(mob.entityId);
            return var4 instanceof EntityLiving ? Math.max(0.0F, entityHealth((EntityLiving)var4)) : -1.0F;
        }

//#endif
        return Math.max(0.0F, entityHealth(mob));
    }

    /** The maximum health of an entity. */
    public static float entityMaxHealth(EntityLiving entity)
    {
//#if MC < 1.0
        // Alpha and Beta have no maximum, only what each mob starts with: 10 unless its class says otherwise.
        int var1 = 10;

//#if MC < b1.0
        if (entity instanceof EntityZombieSimple)
//#else
        if (entity instanceof EntityGiantZombie)
//#endif
        {
            var1 = 200;
        }
//#if MC < b1.0
        else if (entity instanceof EntityMobs || (Entity)entity instanceof EntityPlayer)
//#else
        else if (entity instanceof EntityMob || (Entity)entity instanceof EntityPlayer)
//#endif
        {
            var1 = 20;
        }
        else if (entity instanceof EntityChicken)
        {
            var1 = 4;
        }
        else if (entity instanceof EntitySlime)
        {
//#if MC < b1.0
            int var2 = ((EntitySlime)entity).field_770_c;
//#else
            int var2 = ((EntitySlime)entity).getSlimeSize();
//#endif
            var1 = var2 * var2;
        }
//#if MC >= b1.0
        else if (entity instanceof EntityWolf)
        {
            var1 = ((EntityWolf)entity).isWolfTamed() ? 20 : 8;
        }
//#endif

        return (float)Math.max(var1, entity.health);
//#elif MC < 1.6
        return (float)entity.getMaxHealth();
//#elif MC < 1.7
        return ((EntityLivingBase)entity).getMaxHealth();
//#else
        return ((EntityLivingBase)(Entity)entity).getMaxHealth();
//#endif
    }

    /** The entity at the player's crosshair, or null. */
    public static Entity pointedEntity(Minecraft mc)
    {
        if (mc.objectMouseOver == null)
        {
            return null;
        }

//#if MC < 1.0
        return mc.objectMouseOver.entityHit;
//#elif MC < 1.8
        return mc.objectMouseOver.entityHit;
//#else
        return mc.objectMouseOver.entityHit;
//#endif
    }

//#if MC >= 1.0
    /** The player's food saturation level (FoodStats.getSaturationLevel; getFoodSaturationLevel before 1.2's MCP). */
    public static float saturationLevel(EntityPlayer player)
    {
//#if MC < 1.2
        return player.getFoodStats().getFoodSaturationLevel();
//#else
        return player.getFoodStats().getSaturationLevel();
//#endif
    }

    /** The player's food level (FoodStats.getFoodLevel). */
    public static int foodLevel(EntityPlayer player)
    {
        return player.getFoodStats().getFoodLevel();
    }
//#endif

//#if MC >= 1.0
    /** The player's bed spawn location, or null if no bed spawn is set. Returns x, y, z. */
    public static int[] bedSpawnLocation(EntityPlayer player)
    {
//#if MC < 1.2
        ChunkCoordinates var1 = player.getPlayerSpawnCoordinate();
//#elif MC < 1.8
        ChunkCoordinates var1 = bedLocation(player);
//#endif
//#if MC < 1.8

        if (var1 == null)
        {
            return null;
        }

        return new int[] {var1.posX, var1.posY, var1.posZ};
//#else
        BlockPos var1 = bedLocation(player);

        if (var1 == null)
        {
            return null;
        }

        return new int[] {var1.getX(), var1.getY(), var1.getZ()};
//#endif
    }
//#endif

    /**
     * The name the game shows for an entity: from 1.5 the one it was given with a name tag, else its kind's, translated.
     * Null if there is none (before 1.3, for an entity the game doesn't list).
     */
    public static String entityDisplayName(Entity entity)
    {
//#if MC < 1.3
        String var1 = EntityList.getEntityString(entity);

        if (var1 == null)
        {
            return null;
        }

//#if MC >= b1.0
        String var2 = "entity." + var1 + ".name";
        String var3 = translate(var2);

        if (!var3.equals(var2))
        {
            return var3;
        }

//#endif
        // Alpha and Beta have no names for entities, and 1.0 not for all: the game's id, "PigZombie" as "Pig Zombie".
        return var1.replaceAll("([a-z])([A-Z])", "$1 $2");
//#elif MC < 1.5
        return entity.getEntityName();
//#elif MC < 1.7
        return entity.getTranslatedEntityName();
//#elif MC < 1.8
        return entity.func_145748_c_().getFormattedText();
//#else
        return entity.getDisplayName().getFormattedText();
//#endif
    }
}
