package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.imageio.ImageIO;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Vanilla names and calls that differ between the Minecraft versions Kirmod supports, behind one API. Each
 * version has its own copy in versions/<version>/src/; shared code calls these instead of the vanilla
 * member, so it compiles for every version. This is the copy for Minecraft 1.7.10.
 *
 * 1.7 made blocks and items objects in registries (their ids remain, which Kirmod keeps using), made chat messages
 * components, moved networking to Netty and sound to SoundHandler; its MCP (9.08) also leaves many members with their
 * searge names (field_146128_h is GuiButton.xPosition), which are only used here and in versions/1.7.10/src/.
 *
 * To add one: add the method to every version's KirCompat, each with that version's vanilla call.
 */
public final class KirCompat
{
    /** Inventory click modes, as PlayerControllerMP.windowClick takes them (1.3.2 has only the first two). */
    public static final int CLICK_PICKUP = 0;
    public static final int CLICK_SHIFT = 1;
    public static final int CLICK_HOTBAR = 2;
    public static final int CLICK_CLONE = 3;
    public static final int CLICK_THROW = 4;

    /**
     * Whether vanilla drags stacks over slots itself (click modes 5 and 6, from 1.5): Kirmod's Drag Click is then
     * unavailable, so the two don't both act on a drag.
     */
    public static final boolean VANILLA_INVENTORY_DRAG = true;

    /** Whether vanilla's HUD shows the held item's name when you switch to it (from 1.4). */
    public static final boolean VANILLA_HELD_ITEM_NAME = true;


    private KirCompat()
    {
    }

    /** Item.shiftedIndex (itemID from 1.4, Item.getIdFromItem from 1.7). */
    public static int itemID(Item item)
    {
        return Item.getIdFromItem(item);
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

    /** An inventory click: PlayerControllerMP.windowClick with a click mode (CLICK_PICKUP, CLICK_SHIFT...). */
    public static ItemStack windowClick(PlayerControllerMP controller, int windowId, int slot, int button, int mode, EntityPlayer player)
    {
        return controller.windowClick(windowId, slot, button, mode, player);
    }

    public static boolean stackTagsEqual(ItemStack a, ItemStack b)
    {
        return ItemStack.areItemStackTagsEqual(a, b);
    }

    /** A Vec3 (1.7 has no pools; Vec3.createVectorHelper makes a new one). */
    public static Vec3 vec3(World world, double x, double y, double z)
    {
        return Vec3.createVectorHelper(x, y, z);
    }

    /** Empties the calling chunk builder thread's Vec3 pool after a build: 1.7 has none. */
    public static void clearBuilderVec3Pool()
    {
    }

    /** 1.7 has no AxisAlignedBB pool to clean. */
    public static void cleanAABBPool()
    {
    }

    public static ExtendedBlockStorage newBlockStorage(int y, boolean hasSky)
    {
        return new ExtendedBlockStorage(y, hasSky);
    }

    /** World.markBlockForUpdate (func_147471_g in 1.7's MCP): resend and redraw one block. */
    public static void markBlockForUpdate(World world, int x, int y, int z)
    {
        world.func_147471_g(x, y, z);
    }

    public static void markBlocksForRenderUpdate(World world, int x1, int y1, int z1, int x2, int y2, int z2)
    {
        world.markBlockRangeForRenderUpdate(x1, y1, z1, x2, y2, z2);
    }

    public static void removeEntity(World world, Entity entity)
    {
        world.removeEntity(entity);
    }

    public static void removeEntityNow(World world, Entity entity)
    {
        world.removePlayerEntityDangerously(entity);
    }

    /** EntityThrowable.getThrower: an EntityLivingBase from 1.6. */
    public static Entity thrower(EntityThrowable entity)
    {
        return entity.getThrower();
    }

    /** The name an item stack shows (the first line of its tooltip). */
    public static String itemName(ItemStack stack, EntityPlayer player)
    {
        return (String)stack.getTooltip(player, false).get(0);
    }

    public static void setFoliageColors(int[] colors)
    {
        ColorizerFoliage.setFoliageBiomeColorizer(colors);
    }

    /** EntityPlayerMP.playerNetServerHandler (a NetHandlerPlayServer from 1.7). */
    public static NetHandlerPlayServer netHandler(EntityPlayerMP player)
    {
        return player.playerNetServerHandler;
    }

    /** Whether sender may run an operator command (permission level 2). */
    public static boolean canUseCommand(ICommandSender sender, String command)
    {
        return sender.canCommandSenderUseCommand(2, command);
    }

    public static WorldServer[] worldServers(MinecraftServer server)
    {
        return server.worldServers;
    }

    /** GuiNewChat.addToSentMessages (func_146239_a in 1.7's MCP): adds a line to the chat input's history. */
    public static void addToSentMessages(GuiNewChat chat, String message)
    {
        chat.func_146239_a(message);
    }

    public static void setLightningFlash(World world, int ticks)
    {
        world.lastLightningBolt = ticks;
    }

    public static Container inventoryContainer(EntityPlayer player)
    {
        return player.inventoryContainer;
    }

    public static ChunkCoordinates verifyRespawn(World world, EntityPlayer from)
    {
        return EntityPlayer.verifyRespawnCoordinates(world, from.getBedLocation(), from.isSpawnForced());
    }

    public static void copyBedLocation(EntityPlayer to, EntityPlayer from)
    {
        to.setSpawnChunk(from.getBedLocation(), from.isSpawnForced());
    }

    public static ChunkCoordinates bedLocation(EntityPlayer player)
    {
        return player.getBedLocation();
    }

    public static String lastSectionName(Profiler profiler)
    {
        return profiler.getNameOfLastSection();
    }

    public static void setRotationAngles(ModelBiped model, float a, float b, float c, float d, float e, float scale, Entity entity)
    {
        model.setRotationAngles(a, b, c, d, e, scale, entity);
    }

    /** Whether thread is the integrated server's main thread (from 1.7 a plain Thread named "Server thread"). */
    public static boolean isServerThread(Thread thread)
    {
        return "Server thread".equals(thread.getName());
    }

    public static void placeInPortal(WorldServer world, Entity entity)
    {
        world.getDefaultTeleporter().placeInPortal(entity, entity.posX, entity.posY, entity.posZ, entity.rotationYaw);
    }

    public static void setPlayerCapabilities(PlayerControllerMP controller, EntityPlayer player)
    {
        controller.setPlayerCapabilities(player);
    }

    /** ItemStack.onBlockDestroyed (func_150999_a, which takes the Block from 1.7): wears the tool that broke a block. */
    public static void onBlockDestroyed(ItemStack stack, World world, int blockId, int x, int y, int z, EntityPlayer player)
    {
        stack.func_150999_a(world, Block.getBlockById(blockId), x, y, z, player);
    }

    public static void detectAndSendChanges(Container container)
    {
        container.detectAndSendChanges();
    }

    /** Tile entities Tile Suppressor must never freeze: machinery that redstone or the player relies on. */
    public static boolean mustKeepTicking(TileEntity tileEntity)
    {
        return tileEntity instanceof TileEntityCommandBlock || tileEntity instanceof TileEntityBeacon || tileEntity instanceof TileEntityHopper || tileEntity instanceof TileEntityComparator || tileEntity instanceof TileEntityDaylightDetector;
    }

    public static boolean hasNothingToOpen(TileEntity tileEntity)
    {
        return tileEntity instanceof TileEntitySkull;
    }

    public static boolean isPlainInventoryScreen(GuiScreen screen)
    {
        return screen != null && (screen.getClass() == GuiRepair.class || screen.getClass() == GuiBeacon.class || screen.getClass() == GuiHopper.class);
    }

    public static double renderDistanceSq(TileEntity tileEntity)
    {
        return tileEntity.getMaxRenderDistanceSquared();
    }

    public static Field hostPlayerDataField()
    {
        return KirUtil.findField(IntegratedPlayerList.class, "hostPlayerData");
    }

    /** PlayerControllerMP.prevBlockDamageMP: removed in 1.5. */
    public static Field prevBlockDamageField()
    {
        return null;
    }

    private static final Field BUTTON_LIST = KirUtil.findField(GuiScreen.class, "buttonList");

    /** GuiScreen.buttonList: the screen's buttons (protected from 1.7). */
    public static List buttons(GuiScreen screen)
    {
        try
        {
            return (List)BUTTON_LIST.get(screen);
        }
        catch (IllegalAccessException var2)
        {
            throw new RuntimeException(var2);
        }
    }

    /** Binds an OpenGL texture by id (the TextureManager keeps no bound texture of its own). */
    public static void bindTexture(Minecraft mc, int texture)
    {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    public static ChunkCache newChunkCache(World world, int x0, int y0, int z0, int x1, int y1, int z1)
    {
        return new ChunkCache(world, x0, y0, z0, x1, y1, z1, 1);
    }

    /** An AxisAlignedBB (1.7 has no pool: AxisAlignedBB.getBoundingBox makes a new one). */
    public static AxisAlignedBB aabb(double x0, double y0, double z0, double x1, double y1, double z1)
    {
        return AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
    }

    /*
     * OptiFine's video settings (KirOptifine): the game's options enum, and GameSettings' calls on one of its options,
     * typed Object so shared code never names the enum (EnumOptions; GameSettings.Options from 1.7). OptiFine keeps the game's names for these.
     */
    public static Class optionsClass()
    {
        return GameSettings.Options.class;
    }

    public static boolean isFloatOption(Object option)
    {
        return ((GameSettings.Options)option).getEnumFloat();
    }

    /** The option's text, as its button shows it ("Fog: Fancy"). */
    public static String optionText(GameSettings settings, Object option)
    {
        return settings.getKeyBinding((GameSettings.Options)option);
    }

    /** The option's next value, as a click on its button gives. */
    public static void cycleOption(GameSettings settings, Object option)
    {
        settings.setOptionValue((GameSettings.Options)option, 1);
    }

    /** A slider option's value, 0 to 1 (1.7's sliders have ranges of their own: normalized as its slider does). */
    public static float optionFloat(GameSettings settings, Object option)
    {
        GameSettings.Options var2 = (GameSettings.Options)option;
        return var2.normalizeValue(settings.getOptionFloatValue(var2));
    }

    /** Sets a slider option's value, 0 to 1, as its slider does (to the option's range, snapped to its steps). */
    public static void setOptionFloat(GameSettings settings, Object option, float value)
    {
        GameSettings.Options var3 = (GameSettings.Options)option;
        settings.setOptionFloatValue(var3, var3.denormalizeValue(value));
    }

    /** Whether smooth lighting is on (0 off, 1 minimum, 2 maximum). */
    public static boolean smoothLighting(GameSettings settings)
    {
        return settings.ambientOcclusion != 0;
    }

    public static boolean setBlockToAir(World world, int x, int y, int z)
    {
        return world.setBlockToAir(x, y, z);
    }

    /** The furnace, unlit and lit (Blocks.furnace and lit_furnace from 1.7). */
    public static Block furnaceIdle()
    {
        return Blocks.furnace;
    }

    public static Block furnaceBurning()
    {
        return Blocks.lit_furnace;
    }

    public static boolean adventureMayBreak(EntityPlayer player, int x, int y, int z)
    {
        return player.isCurrentToolAdventureModeExempt(x, y, z);
    }

    /** Binds the block atlas and returns the texture coordinates (u0, v0, u1, v1) of block's texture for a side and metadata. */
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

    private static float[] iconUV(IIcon icon)
    {
        return icon == null ? new float[] {0.0F, 0.0F, 1.0F, 1.0F} : new float[] {icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV()};
    }

    /** The game's folder, .minecraft (mc.mcDataDir from 1.6). */
    public static File gameDir()
    {
        return Minecraft.getMinecraft().mcDataDir;
    }

    public static boolean isMac()
    {
        return Util.getOSType() == Util.EnumOS.OSX;
    }

    public static boolean isWindows()
    {
        return Util.getOSType() == Util.EnumOS.WINDOWS;
    }

    private static final Field GAME_PAUSED = KirUtil.findField(Minecraft.class, "isGamePaused");

    /** Whether singleplayer is paused by a menu (Minecraft.isGamePaused, a private field). */
    public static boolean isGamePaused(Minecraft mc)
    {
        return KirUtil.getBoolean(GAME_PAUSED, mc, false);
    }

    public static Session session(Minecraft mc)
    {
        return mc.getSession();
    }

    /** The session id the launcher gave the game ("token:ACCESS_TOKEN:UUID" when logged in), or null. */
    public static String sessionId(Minecraft mc)
    {
        return mc.getSession() != null ? mc.getSession().getSessionID() : null;
    }

    /** Says message to player in chat (an IChatComponent from 1.7). */
    public static void sendChat(EntityPlayer player, String message)
    {
        player.addChatMessage(new ChatComponentText(message));
    }

    /** A translated message with its arguments filled in, as the game's commands say them. */
    public static String translate(String key, Object ... args)
    {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    public static String itemDisplayName(ItemStack stack)
    {
        return stack.getItem().getItemStackDisplayName(stack);
    }

    public static float health(EntityLivingBase entity)
    {
        return entity.getHealth();
    }

    public static void setHealth(EntityLivingBase entity, float health)
    {
        entity.setHealth(health);
    }

    public static void setViewEntity(Minecraft mc, Entity entity)
    {
        mc.renderViewEntity = (EntityLivingBase)entity;
    }

    /** Whether the player looks at a block (MovingObjectPosition.MovingObjectType.BLOCK from 1.7). */
    public static boolean isBlockHit(MovingObjectPosition target)
    {
        return target != null && target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
    }

    /* Textures: resources of the resource packs, by ResourceLocation, held by the TextureManager (as from 1.6). */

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

    /** A vanilla texture's path in this version, from its path before 1.6 ("/gui/gui.png"; Kirmod's own are "/kirmod/..."). */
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

    public static boolean texturesReady(Minecraft mc)
    {
        return mc.getTextureManager() != null && mc.getResourceManager() != null;
    }

    /** The GL texture of a texture of the selected packs (or the game) by its path before 1.6, loaded if needed. */
    public static int textureId(Minecraft mc, String path)
    {
        TextureManager var2 = mc.getTextureManager();
        ResourceLocation var3 = location(path);
        ITextureObject var4 = var2.getTexture(var3);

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

        return var4 != null ? var4.getGlTextureId() : TextureUtil.missingTexture.getGlTextureId();
    }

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
     * A file of the selected resource packs (the game's if none has it) by its path before 1.6; null if none has it.
     * Kirmod's own files, which a pack may replace as assets/minecraft/kirmod/..., come from the mod itself otherwise.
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
        return String.valueOf(mc.gameSettings.resourcePacks);
    }

    public static int newTexture(Minecraft mc, BufferedImage image)
    {
        return TextureUtil.uploadTextureImage(TextureUtil.glGenTextures(), image);
    }

    public static void deleteTexture(Minecraft mc, int texture)
    {
        TextureUtil.deleteTexture(texture);
    }

    /** Overwrites EntityRenderer's lightmap (its field lightmapTexture, a DynamicTexture) with 16 x 16 colors. */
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

    public static void renderItemIntoGUI(RenderItem renderer, Minecraft mc, ItemStack stack, int x, int y)
    {
        renderer.renderItemIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
    }

    public static void renderItemOverlayIntoGUI(RenderItem renderer, Minecraft mc, ItemStack stack, int x, int y)
    {
        renderer.renderItemOverlayIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x, y);
    }

    /** Prints message in the chat, for the player only (GuiNewChat.printChatMessage takes a chat component from 1.7). */
    public static void printChat(Minecraft mc, String message)
    {
        mc.ingameGUI.getChatGUI().func_146227_a(new ChatComponentText(message));
    }

    /** One of Kirmod's own images as a texture: read through the resource packs (see packResource) at every reload. */
    private static class OwnTexture extends AbstractTexture
    {
        private final String path;

        OwnTexture(String path)
        {
            this.path = path;
        }

        public void loadTexture(IResourceManager par1ResourceManager) throws IOException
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

    private static final Field SKIN_LOCATION = KirUtil.findField(AbstractClientPlayer.class, "locationSkin");
    private static final Field CAPE_LOCATION = KirUtil.findField(AbstractClientPlayer.class, "locationCape");

    /** Each player's own cape, from before Kirmod changed it; NO_CAPE for none. */
    private static final Map VANILLA_CAPES = new WeakHashMap();
    private static final Object NO_CAPE = new Object();

    public static boolean canSwapPlayerTextures(Minecraft mc)
    {
        return SKIN_LOCATION != null && CAPE_LOCATION != null && mc.getTextureManager() != null;
    }

    /** Adds image to the game's textures under key; returns what setPlayerSkin and setShownCape take (its location). */
    public static Object addPlayerTexture(Minecraft mc, String key, BufferedImage image) throws Exception
    {
        ResourceLocation var3 = new ResourceLocation("kirmod/players/" + key.toLowerCase().replaceAll("[^a-z0-9._-]", "_"));
        mc.getTextureManager().loadTexture(var3, new DynamicTexture(image));
        return var3;
    }

    public static boolean hasPlayerTexture(Minecraft mc, Object texture)
    {
        return !(texture instanceof ResourceLocation) || mc.getTextureManager().getTexture((ResourceLocation)texture) != null;
    }

    public static void removePlayerTexture(Minecraft mc, Object texture) throws Exception
    {
        if (texture instanceof ResourceLocation)
        {
            mc.getTextureManager().func_147645_c((ResourceLocation)texture);
        }
    }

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

    public static void setPlayerSkin(EntityPlayer player, Object skin)
    {
        try
        {
            if (player instanceof AbstractClientPlayer && SKIN_LOCATION.get(player) != skin)
            {
                SKIN_LOCATION.set(player, skin);
            }
        }
        catch (Exception var3)
        {
            ;
        }
    }

    /** Points the cape vanilla draws on player at a texture from addPlayerTexture, at vanillaCape, or at none (null). */
    public static void setShownCape(EntityPlayer player, Object cape)
    {
        if (!(player instanceof AbstractClientPlayer))
        {
            return;
        }

        vanillaCape(player);

        try
        {
            CAPE_LOCATION.set(player, cape instanceof ResourceLocation ? cape : null);
        }
        catch (Exception var3)
        {
            ;
        }
    }

    /** The cape vanilla would draw on player (its own, from before Kirmod changed it), for setShownCape. */
    public static Object vanillaCape(EntityPlayer player)
    {
        Object var1 = VANILLA_CAPES.get(player);

        if (var1 == null && player instanceof AbstractClientPlayer)
        {
            try
            {
                var1 = CAPE_LOCATION.get(player);
            }
            catch (Exception var3)
            {
                var1 = null;
            }

            var1 = var1 != null ? var1 : NO_CAPE;
            VANILLA_CAPES.put(player, var1);
        }

        return var1 == NO_CAPE ? null : var1;
    }

    /** Plays a sound for the player only, not placed in the world (a click, InvTweaks' sounds): SoundHandler from 1.7. */
    public static void playUiSound(Minecraft mc, String name, float volume, float pitch)
    {
        if (mc.getSoundHandler() != null)
        {
            mc.getSoundHandler().playSound(new UiSound(new ResourceLocation(name), volume * 0.25F, pitch));
        }
    }

    /** Plays a sound at a place in the world for the player only. */
    public static void playSoundAt(Minecraft mc, String name, float x, float y, float z, float volume, float pitch)
    {
        if (mc.getSoundHandler() != null)
        {
            mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(name), volume, pitch, x, y, z));
        }
    }

    /** A sound that isn't placed anywhere, at any volume (PositionedSoundRecord's GUI sounds are always 0.25). */
    private static class UiSound extends PositionedSound
    {
        UiSound(ResourceLocation sound, float volume, float pitch)
        {
            super(sound);
            this.field_147662_b = volume;
            this.field_147663_c = pitch;
            this.field_147666_i = ISound.AttenuationType.NONE;
        }
    }

    /** Where Options gets its Kirmod... button (150 x 20): the free place beside Super Secret Settings in 1.7. */
    public static int[] optionsButtonPosition(int width, int height)
    {
        return new int[] {width / 2 - 155, height / 6 + 48 - 6};
    }

    /* GUI widgets: GuiButton's fields have searge names in 1.7's MCP. */

    public static int buttonX(GuiButton button)
    {
        return button.field_146128_h;
    }

    public static int buttonY(GuiButton button)
    {
        return button.field_146129_i;
    }

    private static final Field BUTTON_WIDTH = KirUtil.findField(GuiButton.class, "field_146120_f");
    private static final Field BUTTON_HEIGHT = KirUtil.findField(GuiButton.class, "field_146121_g");

    public static int buttonWidth(GuiButton button)
    {
        return KirUtil.getInt(BUTTON_WIDTH, button, 200);
    }

    public static int buttonHeight(GuiButton button)
    {
        return KirUtil.getInt(BUTTON_HEIGHT, button, 20);
    }

    /** Whether the button is drawn (GuiButton.visible, field_146125_m in 1.7's MCP). */
    public static boolean buttonVisible(GuiButton button)
    {
        return button.field_146125_m;
    }

    /* Keys: KeyBinding's fields are private from 1.7. */

    public static int keyCode(KeyBinding key)
    {
        return key.getKeyCode();
    }

    public static void setKeyCode(KeyBinding key, int code)
    {
        key.setKeyCode(code);
    }

    public static boolean keyHeld(KeyBinding key)
    {
        return key.getIsKeyPressed();
    }

    public static String keyName(KeyBinding key)
    {
        return key.getKeyDescription();
    }

    /** A new key binding, in the "Kirmod" category of Options > Controls (from 1.7 every key has a category). */
    public static KeyBinding newKeyBinding(String name, int code)
    {
        return new KeyBinding(name, code, "Kirmod");
    }

    /* Items and blocks by id: from 1.7 they are objects in registries, still with ids. */

    public static int itemId(ItemStack stack)
    {
        return stack.getItem() != null ? Item.getIdFromItem(stack.getItem()) : 0;
    }

    /** How many item ids there are (Item.itemsList's length before 1.7). */
    public static final int ITEM_IDS = 32000;

    public static Item item(int id)
    {
        return id > 0 && id < ITEM_IDS ? Item.getItemById(id) : null;
    }

    /** The block with that id, or null for air and unused ids (the registry gives air for those from 1.7). */
    public static Block block(int id)
    {
        Block var1 = id > 0 && id < 4096 ? Block.getBlockById(id) : null;
        return var1 == Blocks.air ? null : var1;
    }

    public static int blockId(Block block)
    {
        return Block.getIdFromBlock(block);
    }

    public static int blockIdAt(IBlockAccess world, int x, int y, int z)
    {
        return Block.getIdFromBlock(world.getBlock(x, y, z));
    }

    public static TileEntity tileEntityAt(IBlockAccess world, int x, int y, int z)
    {
        return world.getTileEntity(x, y, z);
    }

    /* Entities and worlds. */

    public static String username(EntityPlayer player)
    {
        return player.getCommandSenderName();
    }

    public static int entityId(Entity entity)
    {
        return entity.getEntityId();
    }

    public static void setEntityId(Entity entity, int id)
    {
        entity.setEntityId(id);
    }

    /** Whether the world is the client's copy (World.isRemote; isClient in 1.7's MCP). */
    public static boolean isRemote(World world)
    {
        return world.isClient;
    }

    /** The world's ticking tile entities (World.loadedTileEntityList; field_147482_g in 1.7's MCP). */
    public static List loadedTileEntities(World world)
    {
        return world.field_147482_g;
    }

    public static ScaledResolution scaledResolution(Minecraft mc)
    {
        return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
    }

    public static ScaledResolution scaledResolution(Minecraft mc, int width, int height)
    {
        return new ScaledResolution(mc, width, height);
    }

    private static final Field CHAT_INPUT = KirUtil.findField(GuiChat.class, "field_146415_a");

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

    /** The chat screen's text field (GuiChat.inputField, protected and field_146415_a in 1.7's MCP). */
    public static GuiTextField chatInput(GuiChat chat)
    {
        try
        {
            return (GuiTextField)CHAT_INPUT.get(chat);
        }
        catch (IllegalAccessException var2)
        {
            throw new RuntimeException(var2);
        }
    }

    public static void setMaxLength(GuiTextField field, int length)
    {
        field.func_146203_f(length);
    }

    public static void setDrawsBackground(GuiTextField field, boolean draws)
    {
        field.func_146185_a(draws);
    }

    /** GuiScreen.drawBackground (func_146278_c in 1.7's MCP): the dirt background of menus, tinted. */
    public static void drawDirtBackground(GuiScreen screen, int tint)
    {
        screen.func_146278_c(tint);
    }

    /** A container screen's container (GuiContainer.inventorySlots; field_147002_h in 1.7's MCP). */
    public static Container containerOf(GuiContainer gui)
    {
        return gui.field_147002_h;
    }

    private static final Field GUI_LEFT = KirUtil.findField(GuiContainer.class, "field_147003_i");
    private static final Field GUI_TOP = KirUtil.findField(GuiContainer.class, "field_147009_r");
    private static final Field GUI_WIDTH = KirUtil.findField(GuiContainer.class, "field_146999_f");

    public static int guiLeft(GuiContainer gui)
    {
        return KirUtil.getInt(GUI_LEFT, gui, 0);
    }

    public static int guiTop(GuiContainer gui)
    {
        return KirUtil.getInt(GUI_TOP, gui, 0);
    }

    public static int guiWidth(GuiContainer gui)
    {
        return KirUtil.getInt(GUI_WIDTH, gui, 176);
    }

    /**
     * Whether the container is the creative inventory's. From 1.7 its class is package-private and nested in
     * GuiContainerCreative, so it is told by the screen showing it.
     */
    public static boolean isCreativeContainer(Container container)
    {
        GuiScreen var1 = Minecraft.getMinecraft().currentScreen;
        return var1 instanceof GuiContainerCreative && containerOf((GuiContainer)var1) == container;
    }

    private static final Map WRAPPING_SLOTS = new HashMap();

    /**
     * Whether the slot is one of the creative inventory's, which wraps the real slot: from 1.7 a package-private class
     * nested in GuiContainerCreative, told by the Slot it holds.
     */
    public static boolean isCreativeSlot(Slot slot)
    {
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
    }

    /** Drops the stack from the player as if thrown (EntityPlayer.dropPlayerItemWithRandomChoice from 1.7). */
    public static void dropItem(EntityPlayer player, ItemStack stack)
    {
        player.dropPlayerItemWithRandomChoice(stack, false);
    }

    /* Rendering, screenshots, the server. */

    /** Saves a screenshot of the frame under dir/screenshots/name; returns the game's message about it. */
    public static String saveScreenshot(Minecraft mc, File dir, String name)
    {
        IChatComponent var3 = ScreenShotHelper.saveScreenshot(dir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        return var3 != null ? var3.getUnformattedText() : null;
    }

    private static final Field ITEM_RENDERER = KirUtil.findField(EntityRenderer.class, "itemRenderer");

    /** Swaps the renderer of the held item (EntityRenderer.itemRenderer; final from 1.7). */
    public static void setItemRenderer(Minecraft mc, ItemRenderer renderer)
    {
        try
        {
            KirUtil.setFinalField(ITEM_RENDERER, mc.entityRenderer, renderer);
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not swap the item renderer", var3);
        }
    }

    /** Draws an entity at x, y, z with the given yaw (RenderManager.renderEntityWithPosYaw; func_147940_a in 1.7's MCP). */
    public static void renderEntity(Entity entity, double x, double y, double z, float yaw, float partialTicks)
    {
        RenderManager.instance.func_147940_a(entity, x, y, z, yaw, partialTicks);
    }

    /** Whether a world of the server must not save now (WorldServer.canNotSave; levelSaving in 1.7's MCP). */
    public static boolean canNotSave(WorldServer world)
    {
        return world.levelSaving;
    }

    public static void setCanNotSave(WorldServer world, boolean value)
    {
        world.levelSaving = value;
    }

    private static final Field SERVER_STOPPED = KirUtil.findField(MinecraftServer.class, "serverStopped");

    public static boolean isServerStopped(MinecraftServer server)
    {
        return KirUtil.getBoolean(SERVER_STOPPED, server, true);
    }

    /** The player of that name on the server, or null (getPlayerForUsername; func_152612_a in 1.7's MCP). */
    public static EntityPlayerMP playerByName(MinecraftServer server, String name)
    {
        return server.getConfigurationManager().func_152612_a(name);
    }

    private static final Field ITEM_IN_WORLD_MANAGER = KirUtil.findField(EntityPlayerMP.class, "theItemInWorldManager");

    /** Swaps the server player's block clicking (EntityPlayerMP.theItemInWorldManager; final from 1.7). */
    public static void setItemInWorldManager(EntityPlayerMP player, ItemInWorldManager manager) throws IllegalAccessException
    {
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
    }

    /** ItemBlock.canPlaceItemBlockOnSide (func_150936_a in 1.7's MCP). */
    public static boolean canPlaceItemBlockOnSide(ItemBlock item, World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack)
    {
        return item.func_150936_a(world, x, y, z, side, player, stack);
    }

    /** Sends the server a block placement (C08PacketPlayerBlockPlacement from 1.7). */
    public static void sendPlaceBlock(EntityClientPlayerMP player, int x, int y, int z, int side, ItemStack stack, float hitX, float hitY, float hitZ)
    {
        player.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(x, y, z, side, stack, hitX, hitY, hitZ));
    }

    /** Sends a server player the contents of one slot of a window (S2FPacketSetSlot from 1.7). */
    public static void sendSlot(EntityPlayerMP player, int window, int slot, ItemStack stack)
    {
        player.playerNetServerHandler.sendPacket(new S2FPacketSetSlot(window, slot, stack));
    }

    /** A new stack of the item with that id (ItemStack takes the Item from 1.7). */
    public static ItemStack stack(int id, int count, int damage)
    {
        return new ItemStack(Item.getItemById(id), count, damage);
    }

    /* Biomes. */

    public static BiomeGenBase[] biomes()
    {
        return BiomeGenBase.getBiomeGenArray();
    }

    /** A biome's own grass color (from 1.7 it takes a place; the color doesn't change with it for vanilla's biomes). */
    public static int biomeGrassColor(BiomeGenBase biome)
    {
        return biome.getBiomeGrassColor(0, 64, 0);
    }

    public static int biomeFoliageColor(BiomeGenBase biome)
    {
        return biome.getBiomeFoliageColor(0, 64, 0);
    }

    /** A chunk manager with the one biome everywhere (WorldChunkManagerHell, which takes only the rain from 1.7). */
    public static WorldChunkManager singleBiome(BiomeGenBase biome)
    {
        return new WorldChunkManagerHell(biome, biome.rainfall);
    }

    /** Lights a chunk's sky light again (Chunk.updateSkylight; func_150804_b in 1.7's MCP). */
    public static void updateSkylight(Chunk chunk)
    {
        chunk.func_150804_b(false);
    }

    /** The render distance in blocks (GameSettings.renderDistanceChunks from 1.7). */
    public static int renderDistanceBlocks(GameSettings settings)
    {
        return settings.renderDistanceChunks * 16;
    }

    /** A tile entity's place (TileEntity.xCoord, yCoord, zCoord; field_145851_c, _d, _e in 1.7's MCP). */
    public static int tileX(TileEntity tileEntity)
    {
        return tileEntity.field_145851_c;
    }

    public static int tileY(TileEntity tileEntity)
    {
        return tileEntity.field_145848_d;
    }

    public static int tileZ(TileEntity tileEntity)
    {
        return tileEntity.field_145849_e;
    }

    /*
     * Swapping a block or item for a subclass (KirUtil.replaceBlock, replaceItem): from 1.7 they are in registries by
     * name and id, and a block's item holds the block itself.
     */

    /** 1.7's blocks are constructed without an id: nothing to free. */
    public static int freeBlockSlot(int id)
    {
        return id;
    }

    private static final Field ITEM_BLOCK = KirUtil.findField(ItemBlock.class, "field_150939_a");

    /** Makes replacement the block of original's id and name (or puts original back), and its item's block. */
    public static void putBlock(Block original, Block replacement)
    {
        int var2 = Block.getIdFromBlock(original);
        String var3 = Block.blockRegistry.getNameForObject(original);

        if (var3 == null || original == replacement)
        {
            return;
        }

        Block.blockRegistry.addObject(var2, var3, replacement);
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
        }
    }

    public static Class blockFieldsClass()
    {
        return Blocks.class;
    }

    public static int freeItemSlot(int id)
    {
        return id;
    }

    public static void putItem(Item original, Item replacement)
    {
        String var2 = Item.itemRegistry.getNameForObject(original);

        if (var2 != null && original != replacement)
        {
            Item.itemRegistry.addObject(Item.getIdFromItem(original), var2, replacement);
        }
    }

    public static Class itemFieldsClass()
    {
        return Items.class;
    }

    /** The light the block gives off, 0 to 15 (a field of each block from 1.7). */
    public static int lightValue(Block block)
    {
        return block.getLightValue();
    }

    private static final Field CAN_BLOCK_GRASS = KirUtil.findField(Block.class, "canBlockGrass");

    public static boolean canBlockGrass(Block block)
    {
        return KirUtil.getBoolean(CAN_BLOCK_GRASS, block, false);
    }

    public static boolean hasSpecialRenderer(TileEntity tileEntity)
    {
        return TileEntityRendererDispatcher.instance.hasSpecialRenderer(tileEntity);
    }

    /** The world the tile entity renderers draw this frame (TileEntityRendererDispatcher.field_147550_f), or null. */
    public static World tileRenderWorld()
    {
        return TileEntityRendererDispatcher.instance.field_147550_f;
    }

    public static double tileRenderDistanceSq(TileEntity tileEntity)
    {
        TileEntityRendererDispatcher var1 = TileEntityRendererDispatcher.instance;
        return tileEntity.getDistanceFrom(var1.field_147560_j, var1.field_147561_k, var1.field_147558_l);
    }

    public static void renderTileEntityAt(TileEntity tileEntity, float partialTicks)
    {
        TileEntityRendererDispatcher.instance.func_147549_a(tileEntity, (double)tileX(tileEntity) - TileEntityRendererDispatcher.staticPlayerX, (double)tileY(tileEntity) - TileEntityRendererDispatcher.staticPlayerY, (double)tileZ(tileEntity) - TileEntityRendererDispatcher.staticPlayerZ, partialTicks);
    }

    /** WorldRenderer.updateRenderer, which takes the viewer from 1.7 (it sorts the water's faces for them). */
    public static void updateRenderer(WorldRenderer renderer, Entity viewer)
    {
        renderer.updateRenderer((EntityLivingBase)viewer);
    }

    /** Until when vanilla's screenshot key is held off (nanoTime); each frame a camera key is on extends it. */
    private static long screenshotHeldUntil;

    /**
     * Keeps vanilla from taking its own F2 screenshot while on (Kirmod's isometric or panorama key is F2). From 1.7
     * vanilla takes it on the key's press, so the screenshot key it checks is swapped (once) for one that matches no
     * key while held; Options > Controls keeps the real one.
     */
    public static void holdVanillaScreenshot(Minecraft mc, boolean on)
    {
        if (on)
        {
            screenshotHeldUntil = System.nanoTime() + 250000000L;
        }

        if (on && mc.gameSettings != null && !(mc.gameSettings.keyBindScreenshot instanceof HeldScreenshotKey))
        {
            mc.gameSettings.keyBindScreenshot = new HeldScreenshotKey(mc.gameSettings.keyBindScreenshot);
        }
    }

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
    public static Field tileEntitiesToRemoveField()
    {
        return KirUtil.findField(World.class, "field_147483_b");
    }

    /** The screen Options returns to (GuiOptions.parentScreen; field_146441_g in 1.7's MCP). */
    public static Field optionsParentField()
    {
        return KirUtil.findField(GuiOptions.class, "field_146441_g");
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
        return new GuiYesNo((GuiYesNoCallback)parent, question, detail, id);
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
