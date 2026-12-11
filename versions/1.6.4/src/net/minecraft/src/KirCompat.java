package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import java.lang.reflect.Field;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.logging.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import net.minecraft.server.MinecraftServer;

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod supports, behind one API. Each
 * version has its own copy in versions/<version>/src/; shared code calls these instead of the vanilla
 * member, so it compiles for every version. This is the copy for Minecraft 1.6.4.
 *
 * To add one: add the method to every version's KirCompat, each with that version's vanilla call.
 */
public final class KirCompat
{
    /** Inventory click modes, as PlayerControllerMP.windowClick takes them (1.3.2 has only the first two). */
    public static final int CLICK_PICKUP = 0;
    public static final int CLICK_SHIFT = 1;

    /**
     * Whether vanilla drags stacks over slots itself (click modes 5 and 6, from 1.5): Kirmod's Drag Click is then
     * unavailable, so the two don't both act on a drag.
     */
    public static final boolean VANILLA_INVENTORY_DRAG = true;

    /** Whether vanilla's HUD shows the held item's name when you switch to it (from 1.4). */
    public static final boolean VANILLA_HELD_ITEM_NAME = true;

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
    public static Entity thrower(EntityThrowable entity)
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

    /** Binds an OpenGL texture by id (the TextureManager keeps no bound texture of its own from 1.6). */
    public static void bindTexture(Minecraft mc, int texture)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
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

    /*
     * OptiFine's video settings (KirOptifine): the game's options enum, and GameSettings' calls on one of its options,
     * typed Object so shared code never names the enum (EnumOptions; GameSettings.Options from 1.7). OptiFine keeps the game's names for these.
     */
    public static Class optionsClass()
    {
        return EnumOptions.class;
    }

    public static boolean isFloatOption(Object option)
    {
        return ((EnumOptions)option).getEnumFloat();
    }

    /** The option's text, as its button shows it ("Fog: Fancy"). */
    public static String optionText(GameSettings settings, Object option)
    {
        return settings.getKeyBinding((EnumOptions)option);
    }

    /** The option's next value, as a click on its button gives. */
    public static void cycleOption(GameSettings settings, Object option)
    {
        settings.setOptionValue((EnumOptions)option, 1);
    }

    /** A slider option's value, 0 to 1. */
    public static float optionFloat(GameSettings settings, Object option)
    {
        return settings.getOptionFloatValue((EnumOptions)option);
    }

    /** Sets a slider option's value, 0 to 1, as its slider does. */
    public static void setOptionFloat(GameSettings settings, Object option, float value)
    {
        settings.setOptionFloatValue((EnumOptions)option, value);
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
        return player.isCurrentToolAdventureModeExempt(x, y, z);
    }

    /**
     * Binds the block texture atlas and returns the texture coordinates (u0, v0, u1, v1) of block's texture for
     * a side and metadata: an icon of the stitched map from 1.5.
     */
    public static float[] blockIconUV(Minecraft mc, Block block, int side, int meta)
    {
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        return iconUV(block.getIcon(side, meta));
    }

    /** Like blockIconUV, for an item's icon. */
    public static float[] itemIconUV(Minecraft mc, Item item, int damage)
    {
        mc.getTextureManager().bindTexture(TextureMap.locationItemsTexture);
        return iconUV(item.getIconFromDamage(damage));
    }

    private static float[] iconUV(Icon icon)
    {
        return icon == null ? new float[] {0.0F, 0.0F, 1.0F, 1.0F} : new float[] {icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV()};
    }

    /** The game's folder, .minecraft (Minecraft.getMinecraftDir; mc.mcDataDir from 1.6). */
    public static File gameDir()
    {
        return Minecraft.getMinecraft().mcDataDir;
    }

    /** Whether the game runs on macOS (Minecraft.getOs; Util.getOSType from 1.6). */
    public static boolean isMac()
    {
        return Util.getOSType() == EnumOS.MACOS;
    }

    /** Whether the game runs on Windows. */
    public static boolean isWindows()
    {
        return Util.getOSType() == EnumOS.WINDOWS;
    }

    private static final Field GAME_PAUSED = KirUtil.findField(Minecraft.class, "isGamePaused");

    /** Whether singleplayer is paused by a menu (Minecraft.isGamePaused; private from 1.6). */
    public static boolean isGamePaused(Minecraft mc)
    {
        try
        {
            return GAME_PAUSED != null && GAME_PAUSED.getBoolean(mc);
        }
        catch (IllegalAccessException var2)
        {
            return false;
        }
    }

    /** The launcher's session (private from 1.6). */
    public static Session session(Minecraft mc)
    {
        return mc.getSession();
    }

    /** The session id the launcher gave the game (the access token), or null. */
    public static String sessionId(Minecraft mc)
    {
        return mc.getSession() != null ? mc.getSession().getSessionID() : null;
    }

    /** Says message to player in chat (a ChatMessageComponent from 1.6, an IChatComponent from 1.7). */
    public static void sendChat(EntityPlayer player, String message)
    {
        player.sendChatToPlayer(ChatMessageComponent.createFromText(message));
    }

    /** A translated message with its arguments filled in, as the game's commands say them. */
    public static String translate(String key, Object ... args)
    {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    /** The name an item stack is given in chat (Item.func_77653_i; getItemStackDisplayName from 1.7). */
    public static String itemDisplayName(ItemStack stack)
    {
        return Item.itemsList[stack.itemID].getItemStackDisplayName(stack);
    }

    /** An entity's health: a whole number of half hearts until 1.6, a float on EntityLivingBase from 1.6. */
    public static float health(EntityLivingBase entity)
    {
        return entity.getHealth();
    }

    public static void setHealth(EntityLivingBase entity, float health)
    {
        entity.setHealth(health);
    }

    /** Points the view at entity (Minecraft.renderViewEntity: an EntityLiving, an EntityLivingBase from 1.6). */
    public static void setViewEntity(Minecraft mc, Entity entity)
    {
        mc.renderViewEntity = (EntityLivingBase)entity;
    }

    /** Whether the player looks at a block (MovingObjectPosition.typeOfHit: EnumMovingObjectType.TILE; MovingObjectType.BLOCK from 1.7). */
    public static boolean isBlockHit(MovingObjectPosition target)
    {
        return target != null && target.typeOfHit == EnumMovingObjectType.TILE;
    }

    /* Textures: from 1.6 they are resources of the resource packs, by ResourceLocation, held by the TextureManager. */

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
    }

    /**
     * A vanilla texture's path in this version, from its path before 1.6 ("/gui/gui.png"; Kirmod's own are
     * "/kirmod/..."): the same before 1.6. From 1.6 textures are resource pack resources ("textures/gui/widgets.png").
     */
    public static String texturePath(String path)
    {
        String var1 = (String)TEXTURE_PATH_MAP.get(path);
        return var1 != null ? var1 : (path.startsWith("/") ? path.substring(1) : path);
    }

    private static ResourceLocation location(String path)
    {
        return new ResourceLocation(texturePath(path));
    }

    /** Whether a path is one of Kirmod's own images, which the game jar has outside assets/ ("/kirmod/..."). */
    private static boolean isOwn(String path)
    {
        return path.startsWith("/kirmod/");
    }

    /** Whether the game's textures can be read and bound yet. */
    public static boolean texturesReady(Minecraft mc)
    {
        return mc.getTextureManager() != null && mc.getResourceManager() != null;
    }

    /** The GL texture of a texture of the selected pack (or the game) by its path before 1.6, loaded if needed. */
    public static int textureId(Minecraft mc, String path)
    {
        TextureManager var2 = mc.getTextureManager();
        ResourceLocation var3 = location(path);
        Object var4 = var2.getTexture(var3);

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

        return var4 != null ? ((TextureObject)var4).getGlTextureId() : TextureUtil.missingTexture.getGlTextureId();
    }

    /** Binds a texture of the selected pack (or the game) by its path before 1.6. */
    public static void bindTexture(Minecraft mc, String path)
    {
        if (isOwn(path))
        {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId(mc, path));
        }
        else
        {
            mc.getTextureManager().bindTexture(location(path));
        }
    }

    /**
     * A file of the selected resource pack (the game's if the pack hasn't got it, as packs do) by its path before 1.6;
     * null if none has it. Kirmod's own files, which a pack may replace as assets/minecraft/kirmod/..., come from the
     * mod itself otherwise.
     */
    public static InputStream packResource(Minecraft mc, String path)
    {
        try
        {
            return mc.getResourceManager().getResource(location(path)).getInputStream();
        }
        catch (Exception var3)
        {
            return isOwn(path) ? KirCompat.class.getResourceAsStream(path) : null;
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

    /** The selected resource pack (its name; 1.6 has one at a time), to notice a change (compare with equals). */
    public static Object selectedPack(Minecraft mc)
    {
        return String.valueOf(mc.gameSettings.skin);
    }

    /** A new GL texture holding image. */
    public static int newTexture(Minecraft mc, BufferedImage image)
    {
        return TextureUtil.uploadTextureImage(TextureUtil.glGenTextures(), image);
    }

    public static void deleteTexture(Minecraft mc, int texture)
    {
        GL11.glDeleteTextures(texture);
    }

    /** Overwrites EntityRenderer's lightmap (its field lightmapTexture: a DynamicTexture from 1.6) with 16 x 16 colors. */
    public static void uploadLightmap(Minecraft mc, Field lightmapTexture, int[] colors)
    {
        try
        {
            DynamicTexture var3 = (DynamicTexture)lightmapTexture.get(mc.entityRenderer);
            System.arraycopy(colors, 0, var3.getTextureData(), 0, 256);
            var3.updateDynamicTexture();
        }
        catch (IllegalAccessException var4)
        {
            ;
        }
    }

    /** RenderItem.renderItemIntoGUI (it takes the TextureManager from 1.6). */
    public static void renderItemIntoGUI(RenderItem renderer, Minecraft mc, ItemStack stack, int x, int y)
    {
        renderer.renderItemIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
    }

    /** RenderItem.renderItemOverlayIntoGUI: the stack size and damage bar. */
    public static void renderItemOverlayIntoGUI(RenderItem renderer, Minecraft mc, ItemStack stack, int x, int y)
    {
        renderer.renderItemOverlayIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
    }

    /** Prints message in the chat, for the player only (a chat component from 1.7). */
    public static void printChat(Minecraft mc, String message)
    {
        mc.ingameGUI.getChatGUI().printChatMessage(message);
    }

    /** One of Kirmod's own images as a texture: read through the resource packs (see packResource) at every reload. */
    private static class OwnTexture extends AbstractTexture
    {
        private final String path;

        OwnTexture(String path)
        {
            this.path = path;
        }

        public void loadTexture(ResourceManager par1ResourceManager) throws IOException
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
     * Skins and capes (KirSkins, KirCapes): from 1.6 a player draws its skin from its locationSkin and its cape from
     * its locationCape (once downloadImageCape is uploaded), textures of the TextureManager.
     */

    private static final Field SKIN_LOCATION = KirUtil.findField(AbstractClientPlayer.class, "locationSkin");
    private static final Field CAPE_LOCATION = KirUtil.findField(AbstractClientPlayer.class, "locationCape");
    private static final Field CAPE_IMAGE = KirUtil.findField(AbstractClientPlayer.class, "downloadImageCape");
    private static final Field TEXTURE_OBJECTS = KirUtil.findField(TextureManager.class, "mapTextureObjects");

    /** No cape: an image that is never uploaded, so the player draws none. */
    private static final PlayerTexture NO_CAPE = new PlayerTexture((ResourceLocation)null, new PlayerImage((BufferedImage)null));

    /** Each player's own cape, from before Kirmod changed it. */
    private static final Map VANILLA_CAPES = new WeakHashMap();

    /** A skin or cape texture: where the TextureManager has it, and the image. */
    private static class PlayerTexture
    {
        final ResourceLocation location;
        final ThreadDownloadImageData image;

        PlayerTexture(ResourceLocation location, ThreadDownloadImageData image)
        {
            this.location = location;
            this.image = image;
        }
    }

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
    public static boolean canSwapPlayerTextures(Minecraft mc)
    {
        return SKIN_LOCATION != null && CAPE_LOCATION != null && CAPE_IMAGE != null && TEXTURE_OBJECTS != null && mc.getTextureManager() != null;
    }

    /** Adds image to the game's skins and capes under key; returns what setPlayerSkin and setShownCape take. */
    public static Object addPlayerTexture(Minecraft mc, String key, BufferedImage image) throws Exception
    {
        PlayerTexture var3 = new PlayerTexture(new ResourceLocation("kirmod/players/" + key.toLowerCase().replaceAll("[^a-z0-9._-]", "_")), new PlayerImage(image));
        mc.getTextureManager().loadTexture(var3.location, var3.image);
        return var3;
    }

    /** Whether the game still has it. */
    public static boolean hasPlayerTexture(Minecraft mc, Object texture)
    {
        return !(texture instanceof PlayerTexture) || mc.getTextureManager().getTexture(((PlayerTexture)texture).location) != null;
    }

    public static void removePlayerTexture(Minecraft mc, Object texture) throws Exception
    {
        if (texture instanceof PlayerTexture)
        {
            TextureObject var2 = (TextureObject)((Map)TEXTURE_OBJECTS.get(mc.getTextureManager())).remove(((PlayerTexture)texture).location);

            if (var2 != null)
            {
                GL11.glDeleteTextures(var2.getGlTextureId());
            }
        }
    }

    /** The skin the game draws player with (its locationSkin), to hand back to setPlayerSkin. */
    public static Object playerSkin(EntityPlayer player)
    {
        try
        {
            return player instanceof AbstractClientPlayer ? SKIN_LOCATION.get(player) : null;
        }
        catch (Exception var2)
        {
            return null;
        }
    }

    /** Points player's skin at a texture from addPlayerTexture, or back at what playerSkin gave. */
    public static void setPlayerSkin(EntityPlayer player, Object skin)
    {
        try
        {
            if (player instanceof AbstractClientPlayer)
            {
                SKIN_LOCATION.set(player, skin instanceof PlayerTexture ? ((PlayerTexture)skin).location : skin);
            }
        }
        catch (Exception var3)
        {
            ;
        }
    }

    /**
     * Points the cape vanilla draws on player at a texture from addPlayerTexture, at vanillaCape, or at none (null).
     */
    public static void setShownCape(EntityPlayer player, Object cape)
    {
        if (!(player instanceof AbstractClientPlayer))
        {
            return;
        }

        vanillaCape(player);
        PlayerTexture var2 = cape instanceof PlayerTexture ? (PlayerTexture)cape : NO_CAPE;

        try
        {
            CAPE_LOCATION.set(player, var2.location);
            CAPE_IMAGE.set(player, var2.image);
        }
        catch (Exception var4)
        {
            ;
        }
    }

    /** The cape vanilla would draw on player (its own, from before Kirmod changed it), for setShownCape. */
    public static Object vanillaCape(EntityPlayer player)
    {
        PlayerTexture var1 = (PlayerTexture)VANILLA_CAPES.get(player);

        if (var1 == null && player instanceof AbstractClientPlayer)
        {
            AbstractClientPlayer var2 = (AbstractClientPlayer)player;
            var1 = new PlayerTexture(var2.getLocationCape(), var2.getTextureCape());
            VANILLA_CAPES.put(player, var1);
        }

        return var1;
    }

    /** Plays a sound for the player only, not placed in the world (a click, InvTweaks' sounds): SoundManager.playSoundFX. */
    public static void playUiSound(Minecraft mc, String name, float volume, float pitch)
    {
        if (mc.sndManager != null)
        {
            mc.sndManager.playSoundFX(name, volume, pitch);
        }
    }

    /** Plays a sound at a place in the world for the player only (SoundManager.playSound). */
    public static void playSoundAt(Minecraft mc, String name, float x, float y, float z, float volume, float pitch)
    {
        if (mc.sndManager != null)
        {
            mc.sndManager.playSound(name, x, y, z, volume, pitch);
        }
    }

    /** Where Options gets its Kirmod... button (150 x 20): the free place beside Touchscreen Mode (1.6 put Resource Packs where it was before). */
    public static int[] optionsButtonPosition(int width, int height)
    {
        return new int[] {width / 2 + 5, height / 6 - 12 + 72};
    }

    /* GUI widgets: GuiButton's fields have searge names in 1.7's MCP. */

    public static int buttonX(GuiButton button)
    {
        return button.xPosition;
    }

    public static int buttonY(GuiButton button)
    {
        return button.yPosition;
    }

    public static int buttonWidth(GuiButton button)
    {
        return button.width;
    }

    public static int buttonHeight(GuiButton button)
    {
        return button.height;
    }

    /** Whether the button is drawn (GuiButton.drawButton). */
    public static boolean buttonVisible(GuiButton button)
    {
        return button.drawButton;
    }

    /* Keys: KeyBinding's fields are private from 1.7. */

    public static int keyCode(KeyBinding key)
    {
        return key.keyCode;
    }

    public static void setKeyCode(KeyBinding key, int code)
    {
        key.keyCode = code;
    }

    /** Whether the key is held down now (KeyBinding.pressed). */
    public static boolean keyHeld(KeyBinding key)
    {
        return key.pressed;
    }

    /** The key's name as Options > Controls and options.txt have it (KeyBinding.keyDescription). */
    public static String keyName(KeyBinding key)
    {
        return key.keyDescription;
    }

    /** A new key binding (from 1.7 every key belongs to a category of Options > Controls: "Kirmod"). */
    public static KeyBinding newKeyBinding(String name, int code)
    {
        return new KeyBinding(name, code);
    }

    /* Items and blocks by id: from 1.7 they are objects in registries, still with ids. */

    /** The item id of a stack (ItemStack.itemID). */
    public static int itemId(ItemStack stack)
    {
        return stack.itemID;
    }

    /** How many item ids there are (Item.itemsList's length; blocks are the first 4096 from 1.7 too). */
    public static final int ITEM_IDS = Item.itemsList.length;

    /** The item with that id, or null (Item.itemsList; Item.getItemById from 1.7). */
    public static Item item(int id)
    {
        return id >= 0 && id < Item.itemsList.length ? Item.itemsList[id] : null;
    }

    /** The block with that id, or null for air and unused ids (Block.blocksList; Block.getBlockById from 1.7). */
    public static Block block(int id)
    {
        return id >= 0 && id < Block.blocksList.length ? Block.blocksList[id] : null;
    }

    /** Block.blockID (Block.getIdFromBlock from 1.7). */
    public static int blockId(Block block)
    {
        return block.blockID;
    }

    /** The id of the block at x, y, z, 0 for air (IBlockAccess.getBlockId; getBlock from 1.7). */
    public static int blockIdAt(IBlockAccess world, int x, int y, int z)
    {
        return world.getBlockId(x, y, z);
    }

    /** The tile entity at x, y, z, or null (getBlockTileEntity; getTileEntity from 1.7). */
    public static TileEntity tileEntityAt(IBlockAccess world, int x, int y, int z)
    {
        return world.getBlockTileEntity(x, y, z);
    }

    /* Entities and worlds. */

    /** The player's name (EntityPlayer.username; getCommandSenderName from 1.7). */
    public static String username(EntityPlayer player)
    {
        return player.username;
    }

    public static int entityId(Entity entity)
    {
        return entity.entityId;
    }

    public static void setEntityId(Entity entity, int id)
    {
        entity.entityId = id;
    }

    /** Whether the world is the client's copy (World.isRemote; isClient in 1.7's MCP). */
    public static boolean isRemote(World world)
    {
        return world.isRemote;
    }

    /** The world's ticking tile entities (World.loadedTileEntityList). */
    public static List loadedTileEntities(World world)
    {
        return world.loadedTileEntityList;
    }

    /** The GUI scale of the window as it is (from 1.7 ScaledResolution takes the Minecraft). */
    public static ScaledResolution scaledResolution(Minecraft mc)
    {
        return new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);
    }

    /** The GUI scale for a window of width x height. */
    public static ScaledResolution scaledResolution(Minecraft mc, int width, int height)
    {
        return new ScaledResolution(mc.gameSettings, width, height);
    }

    /** The text typed in the chat screen (its text field). */
    public static String chatText(GuiChat chat)
    {
        return chatInput(chat).getText();
    }

    /** Adds a line to the chat input's history (GuiNewChat's sent messages). */
    public static void addSentMessage(Minecraft mc, String message)
    {
        addToSentMessages(mc.ingameGUI.getChatGUI(), message);
    }

    /** The chat screen's text field (GuiChat.inputField). */
    public static GuiTextField chatInput(GuiChat chat)
    {
        return chat.inputField;
    }

    public static void setMaxLength(GuiTextField field, int length)
    {
        field.setMaxStringLength(length);
    }

    public static void setDrawsBackground(GuiTextField field, boolean draws)
    {
        field.setEnableBackgroundDrawing(draws);
    }

    /** GuiScreen.drawBackground: the dirt background of menus, tinted. */
    public static void drawDirtBackground(GuiScreen screen, int tint)
    {
        screen.drawBackground(tint);
    }

    /** A container screen's container (GuiContainer.inventorySlots). */
    public static Container containerOf(GuiContainer gui)
    {
        return gui.inventorySlots;
    }

    /** Where a container screen's panel is (GuiContainer.guiLeft, guiTop, xSize). */
    public static int guiLeft(GuiContainer gui)
    {
        return gui.guiLeft;
    }

    public static int guiTop(GuiContainer gui)
    {
        return gui.guiTop;
    }

    public static int guiWidth(GuiContainer gui)
    {
        return gui.xSize;
    }

    /** Whether the container is the creative inventory's (ContainerCreative; nested in GuiContainerCreative from 1.7). */
    public static boolean isCreativeContainer(Container container)
    {
        return container instanceof ContainerCreative;
    }

    /** Whether the slot is one of the creative inventory's, which wraps the real slot (SlotCreativeInventory). */
    public static boolean isCreativeSlot(Slot slot)
    {
        return slot instanceof SlotCreativeInventory;
    }

    /** Drops the stack from the player as if thrown (EntityPlayer.dropPlayerItem). */
    public static void dropItem(EntityPlayer player, ItemStack stack)
    {
        player.dropPlayerItem(stack);
    }

    /* Rendering, screenshots, the server. */

    /** Saves a screenshot of the frame under dir/screenshots/name; returns the game's message about it. */
    public static String saveScreenshot(Minecraft mc, File dir, String name)
    {
        return ScreenShotHelper.func_74292_a(dir, name, mc.displayWidth, mc.displayHeight);
    }

    private static final Field ITEM_RENDERER = KirUtil.findField(EntityRenderer.class, "itemRenderer");

    /** Swaps the renderer of the held item (EntityRenderer.itemRenderer; final from 1.7). */
    public static void setItemRenderer(Minecraft mc, ItemRenderer renderer)
    {
        try
        {
            ITEM_RENDERER.set(mc.entityRenderer, renderer);
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not swap the item renderer", var3);
        }
    }

    /** Draws an entity at x, y, z with the given yaw (RenderManager.renderEntityWithPosYaw). */
    public static void renderEntity(Entity entity, double x, double y, double z, float yaw, float partialTicks)
    {
        RenderManager.instance.renderEntityWithPosYaw(entity, x, y, z, yaw, partialTicks);
    }

    /** Whether a world of the server must not save now (WorldServer.canNotSave). */
    public static boolean canNotSave(WorldServer world)
    {
        return world.canNotSave;
    }

    public static void setCanNotSave(WorldServer world, boolean value)
    {
        world.canNotSave = value;
    }

    public static boolean isServerStopped(MinecraftServer server)
    {
        return server.isServerStopped();
    }

    /** The player of that name on the server, or null. */
    public static EntityPlayerMP playerByName(MinecraftServer server, String name)
    {
        return server.getConfigurationManager().getPlayerForUsername(name);
    }

    private static final Field ITEM_IN_WORLD_MANAGER = KirUtil.findField(EntityPlayerMP.class, "theItemInWorldManager");

    /** Swaps the server player's block clicking (EntityPlayerMP.theItemInWorldManager; final from 1.7). */
    public static void setItemInWorldManager(EntityPlayerMP player, ItemInWorldManager manager) throws IllegalAccessException
    {
        ITEM_IN_WORLD_MANAGER.set(player, manager);
    }

    /** ItemBlock.canPlaceItemBlockOnSide: whether the held block could be placed against side of x, y, z. */
    public static boolean canPlaceItemBlockOnSide(ItemBlock item, World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack)
    {
        return item.canPlaceItemBlockOnSide(world, x, y, z, side, player, stack);
    }

    /** Sends the server a block placement (Packet15Place; C08PacketPlayerBlockPlacement from 1.7). */
    public static void sendPlaceBlock(EntityClientPlayerMP player, int x, int y, int z, int side, ItemStack stack, float hitX, float hitY, float hitZ)
    {
        player.sendQueue.addToSendQueue(new Packet15Place(x, y, z, side, stack, hitX, hitY, hitZ));
    }

    /** Sends a server player the contents of one slot of a window (Packet103SetSlot; S2FPacketSetSlot from 1.7). */
    public static void sendSlot(EntityPlayerMP player, int window, int slot, ItemStack stack)
    {
        netHandler(player).sendPacketToPlayer(new Packet103SetSlot(window, slot, stack));
    }

    /** A new stack of the item with that id (from 1.7 ItemStack takes the Item). */
    public static ItemStack stack(int id, int count, int damage)
    {
        return new ItemStack(id, count, damage);
    }

    /* Biomes. */

    /** Every biome by id (BiomeGenBase.biomeList; getBiomeGenArray from 1.7). */
    public static BiomeGenBase[] biomes()
    {
        return BiomeGenBase.biomeList;
    }

    /** A biome's own grass color, before Kirmod's Global Grass Color (from 1.7 it takes a place). */
    public static int biomeGrassColor(BiomeGenBase biome)
    {
        return biome.getBiomeGrassColor();
    }

    public static int biomeFoliageColor(BiomeGenBase biome)
    {
        return biome.getBiomeFoliageColor();
    }

    /** A chunk manager with the one biome everywhere (WorldChunkManagerHell). */
    public static WorldChunkManager singleBiome(BiomeGenBase biome)
    {
        return new WorldChunkManagerHell(biome, biome.temperature, biome.rainfall);
    }

    /** Lights a chunk's sky light again (Chunk.updateSkylight). */
    public static void updateSkylight(Chunk chunk)
    {
        chunk.updateSkylight();
    }

    /** The render distance in blocks (GameSettings.renderDistance: 0 Far 256 ... 3 Tiny 32; chunks from 1.7). */
    public static int renderDistanceBlocks(GameSettings settings)
    {
        return 256 >> (settings.renderDistance & 3);
    }

    /** A tile entity's place (TileEntity.xCoord, yCoord, zCoord). */
    public static int tileX(TileEntity tileEntity)
    {
        return tileEntity.xCoord;
    }

    public static int tileY(TileEntity tileEntity)
    {
        return tileEntity.yCoord;
    }

    public static int tileZ(TileEntity tileEntity)
    {
        return tileEntity.zCoord;
    }

    /** Empties the AxisAlignedBB pool of the calling thread (1.7 has none). */
    public static void cleanAABBPool()
    {
        AxisAlignedBB.getAABBPool().cleanPool();
    }

    /* Swapping a block or item for a subclass (KirUtil.replaceBlock, replaceItem): Block.blocksList and Item.itemsList until 1.7. */

    private static int savedSlot = -1;
    private static boolean savedOpaque;
    private static int savedOpacity;
    private static boolean savedCanBlockGrass;

    /** Frees a block id for a replacement to be constructed in (its constructor refuses an occupied slot); returns id. */
    public static int freeBlockSlot(int id)
    {
        // Block's constructor overwrites these tables for its id; putBlock puts them back.
        savedSlot = id;
        savedOpaque = Block.opaqueCubeLookup[id];
        savedOpacity = Block.lightOpacity[id];
        savedCanBlockGrass = Block.canBlockGrass[id];
        Block.blocksList[id] = null;
        return id;
    }

    /** Makes replacement the block of original's id (or puts original back). */
    public static void putBlock(Block original, Block replacement)
    {
        int var2 = original.blockID;
        Block.blocksList[var2] = replacement;

        if (savedSlot == var2)
        {
            Block.opaqueCubeLookup[var2] = savedOpaque;
            Block.lightOpacity[var2] = savedOpacity;
            Block.canBlockGrass[var2] = savedCanBlockGrass;
            savedSlot = -1;
        }
    }

    /** The class whose static fields name the blocks (Block.stone...; Blocks from 1.7). */
    public static Class blockFieldsClass()
    {
        return Block.class;
    }

    /** Frees an item id (less 256) for a replacement, without vanilla's "CONFLICT @" warning; returns id. */
    public static int freeItemSlot(int id)
    {
        Item.itemsList[256 + id] = null;
        return id;
    }

    public static void putItem(Item original, Item replacement)
    {
        Item.itemsList[itemID(original)] = replacement;
    }

    public static Class itemFieldsClass()
    {
        return Item.class;
    }

    /** Block.lightValue: the light the block gives off, 0 to 15. */
    public static int lightValue(Block block)
    {
        return Block.lightValue[block.blockID];
    }

    /** Block.canBlockGrass: whether grass under the block stays grass. */
    public static boolean canBlockGrass(Block block)
    {
        return Block.canBlockGrass[block.blockID];
    }

    /** Whether a tile entity is drawn by a renderer of its own (TileEntityRenderer; TileEntityRendererDispatcher from 1.7). */
    public static boolean hasSpecialRenderer(TileEntity tileEntity)
    {
        return TileEntityRenderer.instance.hasSpecialRenderer(tileEntity);
    }

    /** The world the tile entity renderers draw this frame, or null. */
    public static World tileRenderWorld()
    {
        return TileEntityRenderer.instance.worldObj;
    }

    /** How far a tile entity is from the camera of the tile entity renderers, squared. */
    public static double tileRenderDistanceSq(TileEntity tileEntity)
    {
        return tileEntity.getDistanceFrom(TileEntityRenderer.instance.playerX, TileEntityRenderer.instance.playerY, TileEntityRenderer.instance.playerZ);
    }

    /** Draws a tile entity with its renderer, where it is (the lightmap is set by the caller). */
    public static void renderTileEntityAt(TileEntity tileEntity, float partialTicks)
    {
        TileEntityRenderer.instance.renderTileEntityAt(tileEntity, (double)tileX(tileEntity) - TileEntityRenderer.staticPlayerX, (double)tileY(tileEntity) - TileEntityRenderer.staticPlayerY, (double)tileZ(tileEntity) - TileEntityRenderer.staticPlayerZ, partialTicks);
    }

    /** WorldRenderer.updateRenderer: rebuilds the chunk (from 1.7 it takes the viewer, for sorting water). */
    public static void updateRenderer(WorldRenderer renderer, Entity viewer)
    {
        renderer.updateRenderer();
    }

    private static final Field TAKING_SCREENSHOT = KirUtil.findField(Minecraft.class, "isTakingScreenshot");

    /**
     * Keeps vanilla from taking its own F2 screenshot while on (Kirmod's isometric or panorama key is F2): until 1.7
     * Minecraft.isTakingScreenshot, set while F2 is down, makes vanilla think it is still held from its last one.
     */
    public static void holdVanillaScreenshot(Minecraft mc, boolean on)
    {
        if (on && TAKING_SCREENSHOT != null && Keyboard.isKeyDown(Keyboard.KEY_F2))
        {
            try
            {
                TAKING_SCREENSHOT.setBoolean(mc, true);
            }
            catch (IllegalAccessException var3)
            {
                ;
            }
        }
    }

    /** World's list of tile entities it removes at the end of the tick (World.entityRemoval). */
    public static Field tileEntitiesToRemoveField()
    {
        return KirUtil.findField(World.class, "entityRemoval");
    }

    /** The screen Options returns to (GuiOptions.parentScreen). */
    public static Field optionsParentField()
    {
        return KirUtil.findField(GuiOptions.class, "parentScreen");
    }

    /* Added for the versions before 1.3, which name these otherwise or lack them. */

    /** The longest start of text that fits in width pixels (FontRenderer.trimStringToWidth). */
    public static String trimToWidth(FontRenderer font, String text, int width)
    {
        return font.trimStringToWidth(text, width);
    }

    /** text broken into lines of at most width pixels, colour codes carried over (FontRenderer.listFormattedStringToWidth). */
    public static java.util.List wrapToWidth(FontRenderer font, String text, int width)
    {
        return font.listFormattedStringToWidth(text, width);
    }

    /** The GUI scale (ScaledResolution.getScaleFactor). */
    public static int scaleFactor(ScaledResolution resolution)
    {
        return resolution.getScaleFactor();
    }

    /** The world's provider (World.provider; worldProvider before 1.3). */
    public static WorldProvider provider(World world)
    {
        return world.provider;
    }

    /** The class of this client's own player entity, which only it uses (EntityClientPlayerMP from 1.3). */
    public static Class localPlayerClass()
    {
        return EntityClientPlayerMP.class;
    }

    /** Whether the screen is one of the version's own container screens Inventory Tweaks treats like the inventory. */
    public static boolean isVanillaContainerScreen(GuiScreen screen)
    {
        Class var1 = screen.getClass();
        return var1 == GuiBrewingStand.class || var1 == GuiEnchantment.class || var1 == GuiMerchant.class || var1 == GuiContainerCreative.class && containerOf((GuiContainer)screen).inventorySlots.size() == 46;
    }

    /** Slot.isSlotInInventory: whether the slot shows that index of inventory. */
    public static boolean isSlotInInventory(Slot slot, IInventory inventory, int index)
    {
        return slot.isSlotInInventory(inventory, index);
    }

    /** ChunkCache.extendedLevelsInChunkCache: whether the cached area is nothing but air. */
    public static boolean isEmptyCache(ChunkCache cache)
    {
        return cache.extendedLevelsInChunkCache();
    }

    /** Opens a section of the world's profiler (World.theProfiler). */
    public static void profilerStart(World world, String name)
    {
        world.theProfiler.startSection(name);
    }

    public static void profilerEnd(World world)
    {
        world.theProfiler.endSection();
    }

    /** Sends a server player their held item's slot again (after /rename changed it); the client's own player needs nothing. */
    public static void sendHeldSlot(EntityPlayer player, ItemStack stack)
    {
        if (player instanceof EntityPlayerMP)
        {
            sendSlot((EntityPlayerMP)player, 0, 36 + player.inventory.currentItem, stack);
        }
    }

    /**
     * Whether Vec3 has one pool for every thread (Vec3D before 1.3): then chunk building can't be moved to other
     * threads safely, so Multi-Core Chunks is unavailable.
     */
    public static final boolean SHARED_VEC3_POOL = false;

    /** RenderGlobal's world (RenderGlobal.theWorld). */
    public static Field renderGlobalWorldField()
    {
        return KirUtil.findField(RenderGlobal.class, "theWorld");
    }

    /* Added for the versions before 1.2 (which have them otherwise or not at all). */

    /** Gui.drawRect: fills a rectangle with an ARGB color (an instance method before 1.2). */
    public static void drawRect(int x1, int y1, int x2, int y2, int color)
    {
        Gui.drawRect(x1, y1, x2, y2, color);
    }

    /** A yes/no question screen that answers parent.confirmClicked(yes, id). */
    public static GuiScreen yesNo(GuiScreen parent, String question, String detail, int id)
    {
        return new GuiYesNo(parent, question, detail, id);
    }

    /** RenderHelper.enableGUIStandardItemLighting: the lighting items are drawn with in screens. */
    public static void enableGuiItemLighting()
    {
        RenderHelper.enableGUIStandardItemLighting();
    }

    /** Sets the lightmap coordinates the next vertices are drawn with (OpenGlHelper.setLightmapTextureCoords). */
    public static void setLightmapCoords(float u, float v)
    {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, u, v);
    }

    /** Switches the client texture unit to the lightmap's (true) or the default one (false). */
    public static void clientTextureLightmap(boolean lightmap)
    {
        OpenGlHelper.setClientActiveTexture(lightmap ? OpenGlHelper.lightmapTexUnit : OpenGlHelper.defaultTexUnit);
    }

    /** Whether the block has a tile entity (Block.hasTileEntity). */
    public static boolean hasTileEntity(Block block)
    {
        return block.hasTileEntity();
    }

    /** Tessellator.setTranslation: the offset added to every vertex. */
    public static void setTranslation(Tessellator tessellator, double x, double y, double z)
    {
        tessellator.setTranslation(x, y, z);
    }

    /** An entity's head yaw and the last tick's (from 1.2 the head turns apart from the body), to put back with setHeadYaw. */
    public static float[] headYaw(Entity entity)
    {
        return new float[] {((EntityLivingBase)entity).rotationYawHead, ((EntityLivingBase)entity).prevRotationYawHead};
    }

    public static void setHeadYaw(Entity entity, float[] yaw)
    {
        ((EntityLivingBase)entity).rotationYawHead = yaw[0];
        ((EntityLivingBase)entity).prevRotationYawHead = yaw[1];
    }

    /** The jungle biome (from 1.2), for previews. */
    public static BiomeGenBase jungleBiome()
    {
        return BiomeGenBase.jungle;
    }

    /** EntityRenderer's lightmap texture field (EntityRenderer.lightmapTexture). */
    public static Field lightmapTextureField()
    {
        return KirUtil.findField(EntityRenderer.class, "lightmapTexture");
    }

    /** Whether the stack carries NBT data (ItemStack.hasTagCompound). */
    public static boolean hasTag(ItemStack stack)
    {
        return stack.hasTagCompound();
    }

    /** The stack's NBT data (ItemStack.stackTagCompound), or null. */
    public static NBTTagCompound stackTag(ItemStack stack)
    {
        return stack.stackTagCompound;
    }

    public static void setStackTag(ItemStack stack, NBTTagCompound tag)
    {
        stack.setTagCompound(tag);
    }

    /** RenderItem.zLevel: how far in front items are drawn. */
    public static void setZLevel(RenderItem renderer, float z)
    {
        renderer.zLevel = z;
    }

    /** Whether the HUD draws a row of armor or air bubbles above the hotbar (the held item's name then goes higher). */
    public static boolean hasArmorOrAirRow(EntityPlayer player)
    {
        return player.getTotalArmorValue() > 0 || player.isInsideOfMaterial(Material.water) || player.getAir() < 300;
    }

    /** Copies how a player model holds its items and stands (ModelBiped's pose fields) from one model to another. */
    public static void copyBipedPose(ModelBiped from, ModelBiped to)
    {
        to.heldItemLeft = from.heldItemLeft;
        to.heldItemRight = from.heldItemRight;
        to.isSneak = from.isSneak;
        to.aimedBow = from.aimedBow;
    }

    /* Added for Beta 1.7.3, which has these otherwise or not at all. */

    /** A container's slots (Container.inventorySlots). */
    public static java.util.List slots(Container container)
    {
        return container.inventorySlots;
    }

    /** Whether the screen is the creative inventory (GuiContainerCreative). */
    public static boolean isCreativeScreen(GuiScreen screen)
    {
        return screen instanceof GuiContainerCreative;
    }

    public static boolean isEnchantingScreen(GuiScreen screen)
    {
        return screen instanceof GuiEnchantment;
    }

    public static boolean isEnchantingContainer(Container container)
    {
        return container instanceof ContainerEnchantment;
    }

    public static boolean isBrewingContainer(Container container)
    {
        return container instanceof ContainerBrewingStand;
    }

    /** Item.isDamageable: whether the item wears out. */
    public static boolean isDamageable(Item item)
    {
        return item.isDamageable();
    }

    /** ColorizerGrass.setGrassBiomeColorizer: the grass colormap. */
    public static void setGrassColors(int[] colors)
    {
        ColorizerGrass.setGrassBiomeColorizer(colors);
    }

    /** EntityRenderer.setupOverlayRendering: the 2D projection the HUD and screens are drawn with. */
    public static void setupOverlay(Minecraft mc)
    {
        mc.entityRenderer.setupOverlayRendering();
    }

    /** KeyBinding.resetKeyBindingArrayAndHash: after key codes change. */
    public static void resetKeyBindings()
    {
        KeyBinding.resetKeyBindingArrayAndHash();
    }

    /** GameSettings.thirdPersonView: 0 first person, 1 behind, 2 in front. */
    public static int thirdPersonView(GameSettings settings)
    {
        return settings.thirdPersonView;
    }

    public static void setThirdPersonView(GameSettings settings, int view)
    {
        settings.thirdPersonView = view;
    }

    /** GameSettings.fovSetting: 0 is 70 degrees, 1 is 110. */
    public static float fovSetting(GameSettings settings)
    {
        return settings.fovSetting;
    }

    public static void setFovSetting(GameSettings settings, float fov)
    {
        settings.fovSetting = fov;
    }

    /** EntityRenderer.enableLightmap and disableLightmap, around drawing tile entities. */
    public static void enableLightmap(Minecraft mc, float partialTicks)
    {
        mc.entityRenderer.enableLightmap((double)partialTicks);
    }

    public static void disableLightmap(Minecraft mc, float partialTicks)
    {
        mc.entityRenderer.disableLightmap((double)partialTicks);
    }

    /** Lights a tile entity about to be drawn, as TileEntityRenderer does: the lightmap at its block. */
    public static void lightTileEntity(World world, TileEntity tileEntity)
    {
        int var2 = world.getLightBrightnessForSkyBlocks(tileX(tileEntity), tileY(tileEntity), tileZ(tileEntity), 0);
        setLightmapCoords((float)(var2 % 65536), (float)(var2 / 65536));
    }

    /** TileEntity.isInvalid: removed from the world. */
    public static boolean isInvalid(TileEntity tileEntity)
    {
        return tileEntity.isInvalid();
    }

    /** Whether the tile entity is an end portal's (from 1.0). */
    public static boolean isEndPortal(TileEntity tileEntity)
    {
        return tileEntity instanceof TileEntityEndPortal;
    }

    /** The inventory a slot shows (Slot.inventory). */
    public static IInventory slotInventory(Slot slot)
    {
        return slot.inventory;
    }

    /** Whether the version has the End (from 1.0). */
    public static final boolean HAS_END = true;

    /** Whether the title screen has a panorama (from 1.0), which Panorama Screenshots take pictures for. */
    public static final boolean HAS_TITLE_PANORAMA = true;

    /** Whether item stacks carry NBT data (from 1.0), which /rename writes the name into. */
    public static final boolean HAS_ITEM_NBT = true;
}
