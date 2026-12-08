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
 * member, so it compiles for every version. This is the copy for Minecraft 1.3.2.
 *
 * To add one: add the method to every version's KirCompat, each with that version's vanilla call.
 */
public final class KirCompat
{
    /** Inventory click modes, as PlayerControllerMP.windowClick takes them from 1.4 (1.3.2 has only these two). */
    public static final int CLICK_PICKUP = 0;
    public static final int CLICK_SHIFT = 1;

    /** Whether Kirmod's Texture Packs screen and bundled packs exist for this version (KirEdition.TEXTURE_PACKS). */
    /**
     * Whether vanilla drags stacks over slots itself (click modes 5 and 6, which come with 1.5): Kirmod's Drag Click is then
     * unavailable, so the two don't both act on a drag.
     */
    public static final boolean VANILLA_INVENTORY_DRAG = false;

    public static final boolean TEXTURE_PACK_SCREEN = true;

    private KirCompat()
    {
    }

    /** Item.shiftedIndex (itemID from 1.4). */
    public static int itemID(Item item)
    {
        return item.shiftedIndex;
    }

    /** EntityPlayer.craftingInventory (openContainer from 1.4): the open container, or the inventory's. */
    public static Container openContainer(EntityPlayer player)
    {
        return player.craftingInventory;
    }

    public static void setOpenContainer(EntityPlayer player, Container container)
    {
        player.craftingInventory = container;
    }

    /** WorldProvider.worldType (dimensionId from 1.4): 0 overworld, -1 Nether, 1 End. */
    public static int dimension(WorldProvider provider)
    {
        return provider.worldType;
    }

    public static void setDimension(WorldProvider provider, int dimension)
    {
        provider.worldType = dimension;
    }

    /**
     * An inventory click: PlayerControllerMP.windowClick with a click mode (CLICK_PICKUP, CLICK_SHIFT). In 1.3.2
     * windowClick takes a shift flag instead of the mode.
     */
    public static ItemStack windowClick(PlayerControllerMP controller, int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return controller.windowClick(windowId, slot, button, mode == CLICK_SHIFT, player);
    }

    /** ItemStack.func_77970_a (areItemStackTagsEqual from 1.4). */
    public static boolean stackTagsEqual(ItemStack a, ItemStack b)
    {
        return ItemStack.func_77970_a(a, b);
    }

    /** A Vec3 from the pool vanilla would use for world: 1.3.2 has one pool per thread. */
    public static Vec3 vec3(World world, double x, double y, double z)
    {
        return Vec3.getVec3Pool().getVecFromPool(x, y, z);
    }

    /** Empties the calling chunk builder thread's Vec3 pool after a build (see KirChunkBuilder). */
    public static void clearBuilderVec3Pool()
    {
        Vec3.getVec3Pool().clear();
    }

    /** new ExtendedBlockStorage: 1.4 adds whether the world has sky light. */
    public static ExtendedBlockStorage newBlockStorage(int y, boolean hasSky)
    {
        return new ExtendedBlockStorage(y);
    }

    /** World.markBlockNeedsUpdate (markBlockForUpdate from 1.4): resend and redraw one block. */
    public static void markBlockForUpdate(World world, int x, int y, int z)
    {
        world.markBlockNeedsUpdate(x, y, z);
    }

    /** World.markBlocksDirty (markBlockRangeForRenderUpdate from 1.4). */
    public static void markBlocksForRenderUpdate(World world, int x1, int y1, int z1, int x2, int y2, int z2)
    {
        world.markBlocksDirty(x1, y1, z1, x2, y2, z2);
    }

    /** World.setEntityDead (removeEntity from 1.4): kills the entity and lets the world drop it. */
    public static void removeEntity(World world, Entity entity)
    {
        world.setEntityDead(entity);
    }

    /** World.removeEntity (removePlayerEntityDangerously from 1.4): takes the entity out of the world at once. */
    public static void removeEntityNow(World world, Entity entity)
    {
        world.removeEntity(entity);
    }

    /** EntityThrowable.thrower (private from 1.4, read with getThrower). */
    public static EntityLiving thrower(EntityThrowable entity)
    {
        return entity.thrower;
    }

    /** The name an item stack shows (the first line of its tooltip). */
    public static String itemName(ItemStack stack, EntityPlayer player)
    {
        return (String)stack.getItemNameandInformation().get(0);
    }

    /** ColorizerFoliage.getFoilageBiomeColorizer (setFoliageBiomeColorizer from 1.4). */
    public static void setFoliageColors(int[] colors)
    {
        ColorizerFoliage.getFoilageBiomeColorizer(colors);
    }

    /** EntityPlayerMP.serverForThisPlayer (playerNetServerHandler from 1.4). */
    public static NetServerHandler netHandler(EntityPlayerMP player)
    {
        return player.serverForThisPlayer;
    }

    /** Whether sender may run an operator command (1.4 adds permission levels; these need level 2). */
    public static boolean canUseCommand(ICommandSender sender, String command)
    {
        return sender.canCommandSenderUseCommand(command);
    }

    /** MinecraftServer.theWorldServer (worldServers from 1.4): one per dimension, null entries until loaded. */
    public static WorldServer[] worldServers(MinecraftServer server)
    {
        return server.theWorldServer;
    }

    /** GuiNewChat.func_73767_b (addToSentMessages from 1.4): adds a line to the chat input's history. */
    public static void addToSentMessages(GuiNewChat chat, String message)
    {
        chat.func_73767_b(message);
    }

    /** World.lightningFlash (lastLightningBolt from 1.4): ticks left of the sky's lightning flash. */
    public static void setLightningFlash(World world, int ticks)
    {
        world.lightningFlash = ticks;
    }

    /** EntityPlayer.inventorySlots (inventoryContainer from 1.4): the player's own inventory container. */
    public static Container inventoryContainer(EntityPlayer player)
    {
        return player.inventorySlots;
    }

    /** Where from would respawn in world: its bed, if the bed is still there; else null. */
    public static ChunkCoordinates verifyRespawn(World world, EntityPlayer from)
    {
        return EntityPlayer.verifyRespawnCoordinates(world, from.getSpawnChunk());
    }

    /** Gives to the bed spawn point of from (and from 1.4, whether it is forced). */
    public static void copyBedLocation(EntityPlayer to, EntityPlayer from)
    {
        to.setSpawnChunk(from.getSpawnChunk());
    }

    /** EntityPlayer.getSpawnChunk (getBedLocation from 1.4): the bed spawn point, or null. */
    public static ChunkCoordinates bedLocation(EntityPlayer player)
    {
        return player.getSpawnChunk();
    }

    /** Profiler.func_76322_c: the name of the innermost section being profiled. */
    public static String lastSectionName(Profiler profiler)
    {
        return profiler.func_76322_c();
    }

    /** ModelBiped.setRotationAngles (1.4 adds the entity). */
    public static void setRotationAngles(ModelBiped model, float a, float b, float c, float d, float e, float scale, Entity entity)
    {
        model.setRotationAngles(a, b, c, d, e, scale);
    }

    /** Whether thread is the integrated server's main thread (ThreadServerApplication; ThreadMinecraftServer from 1.4). */
    public static boolean isServerThread(Thread thread)
    {
        return thread instanceof ThreadServerApplication;
    }

    /** Puts entity, just moved into world, at or into a nether portal there (Teleporter; one per world from 1.4). */
    public static void placeInPortal(WorldServer world, Entity entity)
    {
        (new Teleporter()).placeInPortal(world, entity);
    }

    /** PlayerControllerMP.func_78748_a (setPlayerCapabilities from 1.4): flying and the like, from the game type. */
    public static void setPlayerCapabilities(PlayerControllerMP controller, EntityPlayer player)
    {
        controller.func_78748_a(player);
    }

    /** ItemStack.func_77941_a (onBlockDestroyed from 1.4): wears the tool that broke a block. */
    public static void onBlockDestroyed(ItemStack stack, World world, int blockId, int x, int y, int z, EntityPlayer player)
    {
        stack.func_77941_a(world, blockId, x, y, z, player);
    }

    /** Container.updateCraftingResults (detectAndSendChanges from 1.4): sends what changed to the watchers. */
    public static void detectAndSendChanges(Container container)
    {
        container.updateCraftingResults();
    }

    /** Tile entities Tile Suppressor must never freeze: machinery that redstone or the player relies on. */
    public static boolean mustKeepTicking(TileEntity tileEntity)
    {
        return false;
    }

    /** Tile entities with nothing to open, so Tile Suppressor lets blocks be placed against them when frozen. */
    public static boolean hasNothingToOpen(TileEntity tileEntity)
    {
        return false;
    }

    /** Container screens Inventory Tweaks treats like the inventory screen (sort key, shortcuts, settings button). */
    public static boolean isPlainInventoryScreen(GuiScreen screen)
    {
        return false;
    }

    /** How far away vanilla draws a tile entity, squared: 64 blocks (from 1.4 a beacon's beam goes 256). */
    public static double renderDistanceSq(TileEntity tileEntity)
    {
        return 4096.0D;
    }

    /** IntegratedPlayerList.tagsForLastWrittenPlayer: the host player's saved data, which the integrated server keeps. */
    public static Field hostPlayerDataField()
    {
        return KirUtil.findField(IntegratedPlayerList.class, "tagsForLastWrittenPlayer");
    }

    /** PlayerControllerMP.prevBlockDamageMP. */
    public static Field prevBlockDamageField()
    {
        return KirUtil.findField(PlayerControllerMP.class, "prevBlockDamageMP");
    }

    /** GuiScreen.controlList: the screen's buttons. */
    public static List buttons(GuiScreen screen)
    {
        return screen.controlList;
    }

    /** Binds an OpenGL texture by id. */
    public static void bindTexture(RenderEngine renderEngine, int texture)
    {
        renderEngine.bindTexture(texture);
    }

    /** Points the cape vanilla draws on player at the downloaded image under url (playerCloakUrl). */
    public static void setShownCape(EntityPlayer player, String url)
    {
        player.playerCloakUrl = url;
    }

    /** The URL of the cape vanilla would draw on player. */
    public static String vanillaCapeUrl(EntityPlayer player)
    {
        return player.cloakUrl;
    }

    /** new ChunkCache. */
    public static ChunkCache newChunkCache(World world, int x0, int y0, int z0, int x1, int y1, int z1)
    {
        return new ChunkCache(world, x0, y0, z0, x1, y1, z1);
    }

    /** An AxisAlignedBB from the calling thread's pool. */
    public static AxisAlignedBB aabb(double x0, double y0, double z0, double x1, double y1, double z1)
    {
        return AxisAlignedBB.getAABBPool().addOrModifyAABBInPool(x0, y0, z0, x1, y1, z1);
    }

    /** Whether smooth lighting is on (a boolean until 1.5). */
    public static boolean smoothLighting(GameSettings settings)
    {
        return settings.ambientOcclusion;
    }

    /** Removes the block at x, y, z, notifying its neighbours and the renderer. */
    public static boolean setBlockToAir(World world, int x, int y, int z)
    {
        return world.setBlockWithNotify(x, y, z, 0);
    }

    /** Block.stoneOvenIdle and Block.stoneOvenActive: the furnace, unlit and lit. */
    public static Block furnaceIdle()
    {
        return Block.stoneOvenIdle;
    }

    public static Block furnaceBurning()
    {
        return Block.stoneOvenActive;
    }

    /**
     * The logger the integrated server logs its start to: KirLocalGame's filter parks vanilla's server thread at
     * that line. Until 1.5, MinecraftServer.logger.
     */
    public static Logger serverLogger()
    {
        return MinecraftServer.logger;
    }

    /** Whether an adventure mode player may break the block at x, y, z: never in 1.3.2, with the right tool from 1.4. */
    public static boolean adventureMayBreak(EntityPlayer player, int x, int y, int z)
    {
        return false;
    }

    /**
     * Binds the block texture atlas and returns the texture coordinates (u0, v0, u1, v1) of block's texture for
     * a side and metadata: a terrain.png tile before 1.5.
     */
    public static float[] blockIconUV(Minecraft mc, Block block, int side, int meta)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/terrain.png"));
        return tileUV(block.getBlockTextureFromSideAndMetadata(side, meta));
    }

    /** Like blockIconUV, for an item's icon (a gui/items.png tile before 1.5). */
    public static float[] itemIconUV(Minecraft mc, Item item, int damage)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/gui/items.png"));
        return tileUV(item.getIconFromDamage(damage));
    }

    private static float[] tileUV(int tile)
    {
        float var1 = (float)(tile % 16) / 16.0F;
        float var2 = (float)(tile / 16) / 16.0F;
        return new float[] {var1, var2, var1 + 0.0625F, var2 + 0.0625F};
    }
}
