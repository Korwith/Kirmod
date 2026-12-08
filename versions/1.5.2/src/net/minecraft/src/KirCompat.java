package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.List;
import java.util.logging.Logger;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod supports, behind one API. Each
 * version has its own copy in versions/<version>/src/; shared code calls these instead of the vanilla
 * member, so it compiles for every version. This is the copy for Minecraft 1.5.2.
 *
 * To add one: add the method to every version's KirCompat, each with that version's vanilla call.
 */
public final class KirCompat
{
    /** Inventory click modes, as PlayerControllerMP.windowClick takes them (1.3.2 has only the first two). */
    public static final int CLICK_PICKUP = 0;
    public static final int CLICK_SHIFT = 1;

    /**
     * Whether Kirmod's Texture Packs screen and bundled packs exist for this version (KirEdition.TEXTURE_PACKS):
     * not from 1.5, whose packs are folders of single textures. 1.5 draws HD packs itself.
     */
    /**
     * Whether vanilla drags stacks over slots itself (click modes 5 and 6, from 1.5): Kirmod's Drag Click is then
     * unavailable, so the two don't both act on a drag.
     */
    public static final boolean VANILLA_INVENTORY_DRAG = true;

    public static final boolean TEXTURE_PACK_SCREEN = false;
    public static final int CLICK_HOTBAR = 2;
    public static final int CLICK_CLONE = 3;
    public static final int CLICK_THROW = 4;

    /** See serverLogger. */
    private static final Logger SERVER_LOGGER = Logger.getLogger("Minecraft-Server");

    private KirCompat()
    {
    }

    /** Item.shiftedIndex (itemID from 1.4). */
    public static int itemID(Item item)
    {
        return item.itemID;
    }

    /** EntityPlayer.craftingInventory (openContainer from 1.4): the open container, or the inventory's. */
    public static Container openContainer(EntityPlayer player)
    {
        return player.openContainer;
    }

    public static void setOpenContainer(EntityPlayer player, Container container)
    {
        player.openContainer = container;
    }

    /** WorldProvider.worldType (dimensionId from 1.4): 0 overworld, -1 Nether, 1 End. */
    public static int dimension(WorldProvider provider)
    {
        return provider.dimensionId;
    }

    public static void setDimension(WorldProvider provider, int dimension)
    {
        provider.dimensionId = dimension;
    }

    /**
     * An inventory click: PlayerControllerMP.windowClick with a click mode (CLICK_PICKUP, CLICK_SHIFT...).
     */
    public static ItemStack windowClick(PlayerControllerMP controller, int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return controller.windowClick(windowId, slot, button, mode, player);
    }

    /** ItemStack.func_77970_a (areItemStackTagsEqual from 1.4). */
    public static boolean stackTagsEqual(ItemStack a, ItemStack b)
    {
        return ItemStack.areItemStackTagsEqual(a, b);
    }

    /** A Vec3 from the pool vanilla would use for world: from 1.4 each world has one. */
    public static Vec3 vec3(World world, double x, double y, double z)
    {
        return world.getWorldVec3Pool().getVecFromPool(x, y, z);
    }

    /** Empties the calling chunk builder thread's Vec3 pool after a build (see KirChunkBuilder). */
    public static void clearBuilderVec3Pool()
    {
        KirChunkCache.clearThreadVec3Pool();
    }

    /** new ExtendedBlockStorage: 1.4 adds whether the world has sky light. */
    public static ExtendedBlockStorage newBlockStorage(int y, boolean hasSky)
    {
        return new ExtendedBlockStorage(y, hasSky);
    }

    /** World.markBlockNeedsUpdate (markBlockForUpdate from 1.4): resend and redraw one block. */
    public static void markBlockForUpdate(World world, int x, int y, int z)
    {
        world.markBlockForUpdate(x, y, z);
    }

    /** World.markBlocksDirty (markBlockRangeForRenderUpdate from 1.4). */
    public static void markBlocksForRenderUpdate(World world, int x1, int y1, int z1, int x2, int y2, int z2)
    {
        world.markBlockRangeForRenderUpdate(x1, y1, z1, x2, y2, z2);
    }

    /** World.setEntityDead (removeEntity from 1.4): kills the entity and lets the world drop it. */
    public static void removeEntity(World world, Entity entity)
    {
        world.removeEntity(entity);
    }

    /** World.removeEntity (removePlayerEntityDangerously from 1.4): takes the entity out of the world at once. */
    public static void removeEntityNow(World world, Entity entity)
    {
        world.removePlayerEntityDangerously(entity);
    }

    /** EntityThrowable.thrower (private from 1.4, read with getThrower). */
    public static EntityLiving thrower(EntityThrowable entity)
    {
        return entity.getThrower();
    }

    /** The name an item stack shows (the first line of its tooltip). */
    public static String itemName(ItemStack stack, EntityPlayer player)
    {
        return (String)stack.getTooltip(player, false).get(0);
    }

    /** ColorizerFoliage.getFoilageBiomeColorizer (setFoliageBiomeColorizer from 1.4). */
    public static void setFoliageColors(int[] colors)
    {
        ColorizerFoliage.setFoliageBiomeColorizer(colors);
    }

    /** EntityPlayerMP.serverForThisPlayer (playerNetServerHandler from 1.4). */
    public static NetServerHandler netHandler(EntityPlayerMP player)
    {
        return player.playerNetServerHandler;
    }

    /** Whether sender may run an operator command (1.4 adds permission levels; these need level 2). */
    public static boolean canUseCommand(ICommandSender sender, String command)
    {
        return sender.canCommandSenderUseCommand(2, command);
    }

    /** MinecraftServer.theWorldServer (worldServers from 1.4): one per dimension, null entries until loaded. */
    public static WorldServer[] worldServers(MinecraftServer server)
    {
        return server.worldServers;
    }

    /** GuiNewChat.func_73767_b (addToSentMessages from 1.4): adds a line to the chat input's history. */
    public static void addToSentMessages(GuiNewChat chat, String message)
    {
        chat.addToSentMessages(message);
    }

    /** World.lightningFlash (lastLightningBolt from 1.4): ticks left of the sky's lightning flash. */
    public static void setLightningFlash(World world, int ticks)
    {
        world.lastLightningBolt = ticks;
    }

    /** EntityPlayer.inventorySlots (inventoryContainer from 1.4): the player's own inventory container. */
    public static Container inventoryContainer(EntityPlayer player)
    {
        return player.inventoryContainer;
    }

    /** Where from would respawn in world: its bed, if the bed is still there; else null. */
    public static ChunkCoordinates verifyRespawn(World world, EntityPlayer from)
    {
        return EntityPlayer.verifyRespawnCoordinates(world, from.getBedLocation(), from.isSpawnForced());
    }

    /** Gives to the bed spawn point of from (and from 1.4, whether it is forced). */
    public static void copyBedLocation(EntityPlayer to, EntityPlayer from)
    {
        to.setSpawnChunk(from.getBedLocation(), from.isSpawnForced());
    }

    /** EntityPlayer.getSpawnChunk (getBedLocation from 1.4): the bed spawn point, or null. */
    public static ChunkCoordinates bedLocation(EntityPlayer player)
    {
        return player.getBedLocation();
    }

    /** Profiler.getNameOfLastSection: the name of the innermost section being profiled. */
    public static String lastSectionName(Profiler profiler)
    {
        return profiler.getNameOfLastSection();
    }

    /** ModelBiped.setRotationAngles (1.4 adds the entity). */
    public static void setRotationAngles(ModelBiped model, float a, float b, float c, float d, float e, float scale, Entity entity)
    {
        model.setRotationAngles(a, b, c, d, e, scale, entity);
    }

    /** Whether thread is the integrated server's main thread (ThreadServerApplication; ThreadMinecraftServer from 1.4). */
    public static boolean isServerThread(Thread thread)
    {
        return thread instanceof ThreadMinecraftServer;
    }

    /** Puts entity, just moved into world, at or into a nether portal there (Teleporter; one per world from 1.4). */
    public static void placeInPortal(WorldServer world, Entity entity)
    {
        world.getDefaultTeleporter().placeInPortal(entity, entity.posX, entity.posY, entity.posZ, entity.rotationYaw);
    }

    /** PlayerControllerMP.func_78748_a (setPlayerCapabilities from 1.4): flying and the like, from the game type. */
    public static void setPlayerCapabilities(PlayerControllerMP controller, EntityPlayer player)
    {
        controller.setPlayerCapabilities(player);
    }

    /** ItemStack.func_77941_a (onBlockDestroyed from 1.4): wears the tool that broke a block. */
    public static void onBlockDestroyed(ItemStack stack, World world, int blockId, int x, int y, int z, EntityPlayer player)
    {
        stack.onBlockDestroyed(world, blockId, x, y, z, player);
    }

    /** Container.updateCraftingResults (detectAndSendChanges from 1.4): sends what changed to the watchers. */
    public static void detectAndSendChanges(Container container)
    {
        container.detectAndSendChanges();
    }

    /** Tile entities Tile Suppressor must never freeze: machinery that redstone or the player relies on. */
    public static boolean mustKeepTicking(TileEntity tileEntity)
    {
        return tileEntity instanceof TileEntityCommandBlock || tileEntity instanceof TileEntityBeacon || tileEntity instanceof TileEntityHopper || tileEntity instanceof TileEntityComparator || tileEntity instanceof TileEntityDaylightDetector;
    }

    /** Tile entities with nothing to open, so Tile Suppressor lets blocks be placed against them when frozen. */
    public static boolean hasNothingToOpen(TileEntity tileEntity)
    {
        return tileEntity instanceof TileEntitySkull;
    }

    /** Container screens Inventory Tweaks treats like the inventory screen (sort key, shortcuts, settings button). */
    public static boolean isPlainInventoryScreen(GuiScreen screen)
    {
        return screen != null && (screen.getClass() == GuiRepair.class || screen.getClass() == GuiBeacon.class || screen.getClass() == GuiHopper.class);
    }

    /** How far away vanilla draws a tile entity, squared: 64 blocks (from 1.4 a beacon's beam goes 256). */
    public static double renderDistanceSq(TileEntity tileEntity)
    {
        return tileEntity.getMaxRenderDistanceSquared();
    }

    /** IntegratedPlayerList.hostPlayerData: the host player's saved data, which the integrated server keeps. */
    public static Field hostPlayerDataField()
    {
        return KirUtil.findField(IntegratedPlayerList.class, "hostPlayerData");
    }

    /** PlayerControllerMP.prevBlockDamageMP: 1.5 removed it. */
    public static Field prevBlockDamageField()
    {
        return null;
    }

    /** GuiScreen.buttonList: the screen's buttons. */
    public static List buttons(GuiScreen screen)
    {
        return screen.buttonList;
    }

    /** Binds an OpenGL texture by id: 1.5 made RenderEngine.bindTexture(int) private, so this binds it and makes the engine forget its last texture. */
    public static void bindTexture(RenderEngine renderEngine, int texture)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        renderEngine.resetBoundTexture();
    }

    /** Points the cape vanilla draws on player at the downloaded image under url (cloakUrl). */
    public static void setShownCape(EntityPlayer player, String url)
    {
        player.cloakUrl = url;
    }

    /** The URL of the cape vanilla would draw on player. */
    public static String vanillaCapeUrl(EntityPlayer player)
    {
        return "http://skins.minecraft.net/MinecraftCloaks/" + StringUtils.stripControlCodes(player.username) + ".png";
    }

    /** new ChunkCache: 1.5 adds how far around the area chunks are taken (vanilla's WorldRenderer: 1). */
    public static ChunkCache newChunkCache(World world, int x0, int y0, int z0, int x1, int y1, int z1)
    {
        return new ChunkCache(world, x0, y0, z0, x1, y1, z1, 1);
    }

    /** An AxisAlignedBB from the calling thread's pool. */
    public static AxisAlignedBB aabb(double x0, double y0, double z0, double x1, double y1, double z1)
    {
        return AxisAlignedBB.getAABBPool().getAABB(x0, y0, z0, x1, y1, z1);
    }

    /** Whether smooth lighting is on (0 off, 1 minimum, 2 maximum from 1.5). */
    public static boolean smoothLighting(GameSettings settings)
    {
        return settings.ambientOcclusion != 0;
    }

    /** Removes the block at x, y, z, notifying its neighbours and the renderer. */
    public static boolean setBlockToAir(World world, int x, int y, int z)
    {
        return world.setBlockToAir(x, y, z);
    }

    /** Block.furnaceIdle and Block.furnaceBurning: the furnace, unlit and lit. */
    public static Block furnaceIdle()
    {
        return Block.furnaceIdle;
    }

    public static Block furnaceBurning()
    {
        return Block.furnaceBurning;
    }

    /**
     * The logger the integrated server logs its start to: KirLocalGame's filter parks vanilla's server thread at
     * that line. From 1.5 the integrated server logs through its own LogAgent, which writes to the "Minecraft-Server" logger; that logger is held here, as java.util.logging would forget it (and the filter) otherwise.
     */
    public static Logger serverLogger()
    {
        return SERVER_LOGGER;
    }

    /** Whether an adventure mode player may break the block at x, y, z: never in 1.3.2, with the right tool from 1.4. */
    public static boolean adventureMayBreak(EntityPlayer player, int x, int y, int z)
    {
        return player.canCurrentToolHarvestBlock(x, y, z);
    }

    /**
     * Binds the block texture atlas and returns the texture coordinates (u0, v0, u1, v1) of block's texture for
     * a side and metadata: an icon of the stitched map from 1.5.
     */
    public static float[] blockIconUV(Minecraft mc, Block block, int side, int meta)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/terrain.png"));
        return iconUV(block.getIcon(side, meta));
    }

    /** Like blockIconUV, for an item's icon. */
    public static float[] itemIconUV(Minecraft mc, Item item, int damage)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/gui/items.png"));
        return iconUV(item.getIconFromDamage(damage));
    }

    private static float[] iconUV(Icon icon)
    {
        return icon == null ? new float[] {0.0F, 0.0F, 1.0F, 1.0F} : new float[] {icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV()};
    }
}
