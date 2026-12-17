package net.minecraft.src;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;

/**
 * Skins: draws a skin of the player's choice on their own player. Like KirCapes it is client-side
 * only, so other players (and servers) see nothing of it.
 *
 * Skins come from three places:
 *   - owned skins: the skin of the logged-in Microsoft account, fetched by KirCapes together with the
 *     account's capes (one /minecraft/profile request serves both)
 *   - skin packs: PNGs bundled with the mod in kirmod/skins/PACK/, listed in kirmod/skins/index.txt
 *     (lib/kirmod/skins/ in MCP)
 *   - the skin folder: PNGs in .minecraft/skins/; importing a skin from anywhere on disk copies it there
 *
 * Only skins that fit the standard (Steve) model are bundled. 64x64 skins keep their own left arm and
 * leg and their outer layer (jacket, sleeves, trouser legs): PlayerRenderer, registered for the
 * player's own entity class, draws the player with KirSkinModel while such a skin is worn. Other players and
 * 64x32 skins use the vanilla model. The choice is saved in Kirmod.cfg as "skin" ("default", "account:SKIN_ID",
 * "pack:PACK/NAME.png" or "owned:NAME.png"). Options > Kirmod... > Skins... (GuiKirmodSkins) or the
 * /skin command change it.
 *
 * Vanilla draws a player's skin from RenderEngine's downloaded-image map, keyed by skinUrl. As with
 * capes, the chosen skin goes into that map under a key of our own and the player's skinUrl is
 * pointed at it every frame.
 */
public class KirSkins
{
    public static final String CONFIG_KEY = "skin";
    public static final String DEFAULT = "default";
    public static final String PACK_DIR = "/kirmod/skins/";
    public static final String PACK_INDEX = PACK_DIR + "index.txt";
    public static final String OWNED_DIR_NAME = "skins";

    private static final String KEY_PREFIX = "kirmod-skin:";

    private static List packs;
    private static String selectedId = DEFAULT;
    private static volatile List accountSkins = Collections.EMPTY_LIST;

    /** The texture (KirCompat.addPlayerTexture) the player's skin is drawn from, or null for the default skin; set by update(). */
    private static Object appliedKey;

    /** Whether the applied skin is a square (64x64-style) image, which needs KirSkinModel. */
    private static boolean appliedSquare;
    private static volatile boolean applyPending = true;

    /** The player whose skin we point at ours, and the skin the game gave it (KirCompat.playerSkin). */
    private static EntityPlayer skinnedPlayer;
    private static Object originalSkin;

    /** Reads the saved choice; called from mod_Kirmod.load(). KirCapes fetches the account's skin. */
    static void load()
    {
        selectedId = mod_Kirmod.getSetting(CONFIG_KEY, DEFAULT);
    }

    /* ------------------------------------------------------------------ Skin lists */

    /** One skin the player can pick. */
    public static class Skin
    {
        public final String id;
        public final String name;

        /** The pack a bundled skin is in, or null. */
        public final String pack;
        private final String resource;
        private final File file;

        /** Already downloaded image of an account skin. */
        private final BufferedImage image;

        Skin(String id, String name, String pack, String resource, File file, BufferedImage image)
        {
            this.id = id;
            this.name = name;
            this.pack = pack;
            this.resource = resource;
            this.file = file;
            this.image = image;
        }

        public String getDisplayName()
        {
            return this.name;
        }

        public boolean isAccount()
        {
            return this.id.startsWith("account:");
        }

        /** Where the skin comes from, for the settings screen. */
        public String getSource()
        {
            return this.isAccount() ? "Your account" : (this.pack != null ? this.pack : "Your skin folder");
        }

        /** Loads the skin as a 64x32-style image, or returns null (and logs) if it can't be read. */
        public BufferedImage loadImage()
        {
            if (this.image != null)
            {
                return this.image;
            }

            try
            {
                InputStream var1 = this.resource != null ? KirSkins.class.getResourceAsStream(this.resource) : new FileInputStream(this.file);

                if (var1 == null)
                {
                    return null;
                }

                try
                {
                    return toSkinImage(ImageIO.read(var1));
                }
                finally
                {
                    var1.close();
                }
            }
            catch (IOException var6)
            {
                KirUtil.log("Could not read skin " + (this.resource != null ? this.resource : this.file.getPath()), var6);
                return null;
            }
        }
    }

    /** A bundled skin pack. */
    public static class Pack
    {
        public final String name;
        public final List skins = new ArrayList();

        Pack(String name)
        {
            this.name = name;
        }
    }

    /**
     * The bundled packs, in the order of index.txt. A "[Pack name]" line starts a pack, whose PNGs are in
     * the folder of that name; a "FILE.png=Name" line adds a skin to it.
     */
    public static List getPacks()
    {
        if (packs == null)
        {
            packs = new ArrayList();
            InputStream var0 = KirSkins.class.getResourceAsStream(PACK_INDEX);

            if (var0 == null)
            {
                KirUtil.log("No skin packs found at " + PACK_INDEX, (Throwable)null);
                return packs;
            }

            try
            {
                BufferedReader var1 = new BufferedReader(new InputStreamReader(var0, "UTF-8"));
                Pack var2 = null;
                String var3;

                while ((var3 = var1.readLine()) != null)
                {
                    var3 = var3.trim();

                    if (var3.startsWith("[") && var3.endsWith("]"))
                    {
                        var2 = new Pack(var3.substring(1, var3.length() - 1));
                        packs.add(var2);
                    }
                    else if (var2 != null && !var3.startsWith("#") && var3.length() > 0)
                    {
                        int var4 = var3.indexOf('=');
                        String var5 = var4 < 0 ? var3 : var3.substring(0, var4).trim();
                        String var6 = var4 < 0 ? stripExtension(var5) : var3.substring(var4 + 1).trim();
                        String var7 = var2.name + "/" + var5;
                        var2.skins.add(new Skin("pack:" + var7, var6, var2.name, PACK_DIR + var7, (File)null, (BufferedImage)null));
                    }
                }

                var1.close();
            }
            catch (IOException var8)
            {
                KirUtil.log("Could not read " + PACK_INDEX, var8);
            }
        }

        return packs;
    }

    /** .minecraft/skins/, created if missing. */
    public static File getOwnedDir()
    {
        File var0 = new File(KirCompat.gameDir(), OWNED_DIR_NAME);
        var0.mkdirs();
        return var0;
    }

    /** The PNGs in .minecraft/skins/, sorted by name. Read fresh each call, so new files show up. */
    public static List getOwned()
    {
        ArrayList var0 = new ArrayList();
        File[] var1 = getOwnedDir().listFiles();

        if (var1 == null)
        {
            return var0;
        }

        Arrays.sort(var1, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                return ((File)a).getName().compareToIgnoreCase(((File)b).getName());
            }
        });

        for (int var2 = 0; var2 < var1.length; ++var2)
        {
            if (var1[var2].isFile() && var1[var2].getName().toLowerCase().endsWith(".png"))
            {
                var0.add(new Skin("owned:" + var1[var2].getName(), stripExtension(var1[var2].getName()), (String)null, (String)null, var1[var2], (BufferedImage)null));
            }
        }

        return var0;
    }

    /**
     * Copies a skin PNG into .minecraft/skins/ (as NAME 2.png and so on if the name is taken) and returns
     * it. Throws with a message for the player if the file is missing, not a skin, or can't be copied.
     */
    public static Skin importSkin(File file) throws IOException
    {
        if (!file.isFile())
        {
            throw new IOException("File not found: " + file.getName());
        }

        BufferedImage var1;

        try
        {
            var1 = toSkinImage(ImageIO.read(file));
        }
        catch (IOException var13)
        {
            var1 = null;
        }

        if (var1 == null)
        {
            throw new IOException(file.getName() + " is not a skin (needs a 64x32 or 64x64 PNG)");
        }

        File var2 = getOwnedDir();

        if (file.getAbsoluteFile().getParentFile().equals(var2.getAbsoluteFile()))
        {
            return findById("owned:" + file.getName());
        }

        String var3 = stripExtension(file.getName());
        File var4 = new File(var2, var3 + ".png");

        for (int var5 = 2; var4.exists(); ++var5)
        {
            var4 = new File(var2, var3 + " " + var5 + ".png");
        }

        InputStream var6 = new FileInputStream(file);

        try
        {
            OutputStream var7 = new FileOutputStream(var4);

            try
            {
                byte[] var8 = new byte[8192];
                int var9;

                while ((var9 = var6.read(var8)) > 0)
                {
                    var7.write(var8, 0, var9);
                }
            }
            finally
            {
                var7.close();
            }
        }
        finally
        {
            var6.close();
        }

        return new Skin("owned:" + var4.getName(), stripExtension(var4.getName()), (String)null, (String)null, var4, (BufferedImage)null);
    }

    /** Finds a skin by id, or returns null (for "default" or a skin that is gone). */
    public static Skin findById(String id)
    {
        if (id == null || id.equals(DEFAULT))
        {
            return null;
        }

        List var1 = getAllSkins(id.startsWith("account:"), id.startsWith("owned:"), id.startsWith("pack:"));

        for (int var2 = 0; var2 < var1.size(); ++var2)
        {
            if (((Skin)var1.get(var2)).id.equals(id))
            {
                return (Skin)var1.get(var2);
            }
        }

        return null;
    }

    /** Finds an account, folder or pack skin by name, ignoring case and punctuation. */
    public static Skin findByName(String name)
    {
        String var1 = KirUtil.normalize(name);
        List var2 = getAllSkins(true, true, true);

        for (int var3 = 0; var3 < var2.size(); ++var3)
        {
            Skin var4 = (Skin)var2.get(var3);

            if (KirUtil.normalize(var4.name).equals(var1))
            {
                return var4;
            }
        }

        return null;
    }

    private static List getAllSkins(boolean account, boolean owned, boolean pack)
    {
        ArrayList var3 = new ArrayList();

        if (account)
        {
            var3.addAll(getAccountSkins());
        }

        if (owned)
        {
            var3.addAll(getOwned());
        }

        if (pack)
        {
            List var4 = getPacks();

            for (int var5 = 0; var5 < var4.size(); ++var5)
            {
                var3.addAll(((Pack)var4.get(var5)).skins);
            }
        }

        return var3;
    }

    /* ------------------------------------------------------------------ Account skins */

    /** The account's skins (in practice the one it wears); empty until KirCapes has fetched them. */
    public static List getAccountSkins()
    {
        return accountSkins;
    }

    /** Downloads the skins of a profile, given as KirCapes.parseProfileList(json, "skins") arrays. */
    static List downloadAccountSkins(List profileSkins)
    {
        ArrayList var1 = new ArrayList();

        for (int var2 = 0; var2 < profileSkins.size(); ++var2)
        {
            String[] var3 = (String[])profileSkins.get(var2);
            BufferedImage var4 = toSkinImage(KirCapes.download(var3[1]));

            if (var4 != null)
            {
                String var5 = "SLIM".equalsIgnoreCase(var3[2]) ? " (slim arms)" : "";
                var1.add(new Skin("account:" + var3[0], "Account Skin" + var5, (String)null, (String)null, (File)null, var4));
            }
        }

        return Collections.unmodifiableList(var1);
    }

    static void setAccountSkins(List skins)
    {
        accountSkins = skins;

        if (selectedId.startsWith("account:"))
        {
            applyPending = true;
        }
    }

    /* ------------------------------------------------------------------ Selection */

    public static String getSelectedId()
    {
        return selectedId;
    }

    public static Skin getSelected()
    {
        return findById(selectedId);
    }

    /** Wears the skin (null for the default one), saves the choice and updates the player straight away. */
    public static void select(Skin skin)
    {
        selectedId = skin == null ? DEFAULT : skin.id;
        applyPending = true;
        mod_Kirmod.setSetting(CONFIG_KEY, selectedId);
    }

    /** Re-reads the chosen skin's file, e.g. after it was edited. */
    public static void reload()
    {
        applyPending = true;
    }

    /* ------------------------------------------------------------------ Drawing it on the player */

    /** Called every frame: loads the chosen skin if needed and points the player's skin at it. */
    static void update(Minecraft mc)
    {
        if (!KirCompat.canSwapPlayerTextures(mc))
        {
            return;
        }

        if (!applyPending && appliedKey != null)
        {
            // The world releases a player's skin when it unloads them, which drops our entry (before 1.6).
            applyPending = !KirCompat.hasPlayerTexture(mc, appliedKey);
        }

        if (applyPending)
        {
            applyPending = false;
            applySkin(mc);
        }

        EntityPlayerSP var1 = mc.thePlayer;

        if (var1 != skinnedPlayer)
        {
            skinnedPlayer = var1;
            originalSkin = var1 != null ? KirCompat.playerSkin(var1) : null;
        }

        if (var1 != null)
        {
            KirCompat.setPlayerSkin(var1, appliedKey != null ? appliedKey : originalSkin);
        }
    }

    /** Replaces the skin texture Kirmod added to the game with the chosen one. */
    private static void applySkin(Minecraft mc)
    {
        try
        {
            if (appliedKey != null)
            {
                KirCompat.removePlayerTexture(mc, appliedKey);
                appliedKey = null;
                appliedSquare = false;
            }

            Skin var2 = getSelected();
            BufferedImage var3 = var2 != null ? var2.loadImage() : null;
//#if MC >= 1.8

            if (var3 != null && !isSquare(var3))
            {
                var3 = toSquareSkin(var3);
            }
//#endif

            if (var3 != null)
            {
                // A new key each time, so nothing else holding the old one can draw a stale texture.
                appliedKey = KirCompat.addPlayerTexture(mc, KEY_PREFIX + var2.id + "#" + System.nanoTime(), var3);
                appliedSquare = isSquare(var3);
            }
            else if (var2 == null && !DEFAULT.equals(selectedId) && !selectedId.startsWith("account:"))
            {
                KirUtil.log("Skin '" + selectedId + "' is gone, showing the default skin", (Throwable)null);
            }
        }
        catch (Exception var4)
        {
            KirUtil.log("Could not apply the skin", var4);
        }
    }

//#if MC >= 1.8
    /** Where 1.8 copies a 64x32 skin's right arm and leg to, for the left ones (ImageBufferDownload): to, then from. */
    private static final int[] LEFT_LIMBS = new int[] {
        24, 48, 20, 52, 4, 16, 8, 20, 28, 48, 24, 52, 8, 16, 12, 20, 20, 52, 16, 64, 8, 20, 12, 32,
        24, 52, 20, 64, 4, 20, 8, 32, 28, 52, 24, 64, 0, 20, 4, 32, 32, 52, 28, 64, 12, 20, 16, 32,
        40, 48, 36, 52, 44, 16, 48, 20, 44, 48, 40, 52, 48, 16, 52, 20, 36, 52, 32, 64, 48, 20, 52, 32,
        40, 52, 36, 64, 44, 20, 48, 32, 44, 52, 40, 64, 40, 20, 44, 32, 48, 52, 44, 64, 52, 20, 56, 32
    };

    /**
     * A 64x32-style skin in 1.8's square layout, which its player model reads: the left arm and leg mirrored from the
     * right ones, as 1.8 does for downloaded skins, at the skin's own resolution (HD skins too).
     */
    static BufferedImage toSquareSkin(BufferedImage image)
    {
        int var1 = image.getWidth() / 64;
        BufferedImage var2 = new BufferedImage(image.getWidth(), image.getWidth(), BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics var3 = var2.getGraphics();
        var3.drawImage(image, 0, 0, (java.awt.image.ImageObserver)null);

        for (int var4 = 0; var4 < LEFT_LIMBS.length; var4 += 8)
        {
            var3.drawImage(var2, LEFT_LIMBS[var4] * var1, LEFT_LIMBS[var4 + 1] * var1, LEFT_LIMBS[var4 + 2] * var1, LEFT_LIMBS[var4 + 3] * var1, LEFT_LIMBS[var4 + 4] * var1, LEFT_LIMBS[var4 + 5] * var1, LEFT_LIMBS[var4 + 6] * var1, LEFT_LIMBS[var4 + 7] * var1, (java.awt.image.ImageObserver)null);
        }

        var3.dispose();
        return var2;
    }

//#endif
    /** Whether the player wears a 64x64-style skin, so PlayerRenderer should draw them with KirSkinModel. */
    static boolean isWideSkinApplied()
    {
        return appliedSquare && appliedKey != null;
    }

    /* ------------------------------------------------------------------ Helpers */

    /**
     * Checks a skin image: 2:1 images (64x32) and square ones (64x64 skins with their outer layer), or HD
     * multiples of either, are accepted; anything else is refused (null). As vanilla does for downloaded
     * skins, a hat layer without any transparent pixel (an old skin that filled it in) is cleared, so it
     * doesn't cover the head.
     */
    public static BufferedImage toSkinImage(BufferedImage image)
    {
        if (image == null)
        {
            return null;
        }

        int var1 = image.getWidth();
        int var2 = image.getHeight();

        if (var1 < 64 || var1 % 64 != 0 || var2 != var1 / 2 && var2 != var1)
        {
            return null;
        }

        BufferedImage var3 = new BufferedImage(var1, var2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D var4 = var3.createGraphics();
        var4.drawImage(image, 0, 0, null);
        var4.dispose();
        int var5 = var1 / 64;
        boolean var6 = false;

        for (int var7 = 32 * var5; var7 < 64 * var5 && !var6; ++var7)
        {
            for (int var8 = 0; var8 < 16 * var5; ++var8)
            {
                if ((var3.getRGB(var7, var8) >>> 24) < 128)
                {
                    var6 = true;
                    break;
                }
            }
        }

        if (!var6)
        {
            for (int var9 = 32 * var5; var9 < 64 * var5; ++var9)
            {
                for (int var10 = 0; var10 < 16 * var5; ++var10)
                {
                    var3.setRGB(var9, var10, var3.getRGB(var9, var10) & 0xFFFFFF);
                }
            }
        }

        return var3;
    }

    /** Whether a skin image is square, i.e. a 64x64 skin with a separate left arm and leg and an outer layer. */
    public static boolean isSquare(BufferedImage image)
    {
        return image != null && image.getWidth() == image.getHeight();
    }

    private static String stripExtension(String fileName)
    {
        return fileName.toLowerCase().endsWith(".png") ? fileName.substring(0, fileName.length() - 4) : fileName;
    }

    /** Opens .minecraft/skins/ in the system file manager. */
    public static void openOwnedDir()
    {
        KirCapes.openDir(getOwnedDir());
    }

    /* ------------------------------------------------------------------ 64x64 skins */

    /**
     * The renderer of the player's own entity: vanilla, except that while a 64x64 skin is worn the body
     * and the first-person hand are drawn with KirSkinModel. Registered by mod_Kirmod.addRenderer() for
     * EntityClientPlayerMP only, so other players keep the vanilla renderer.
     */
//#if MC >= 1.8
    private static final java.lang.reflect.Field SKIN_MAP = KirUtil.findField(RenderManager.class, "skinMap");
    private static final java.lang.reflect.Field PLAYER_RENDERER = KirUtil.findField(RenderManager.class, "playerRenderer");

    /**
     * From 1.8 every player is drawn by one of RenderManager's two player renderers (Steve's arms and Alex's slim
     * ones, by skin type), not by the entity map, and 1.8 draws 64x64 skins itself: PlayerRenderer takes both places,
     * for the panorama camera and Dynamic Lights.
     */
    static void installRenderers()
    {
        try
        {
            Map var0 = (Map)SKIN_MAP.get(KirCompat.renderManager());
            PlayerRenderer var1 = new PlayerRenderer();
            var0.put("default", var1);
            var0.put("slim", new PlayerRenderer(true));
            PLAYER_RENDERER.set(KirCompat.renderManager(), var1);
        }
        catch (Exception var2)
        {
            KirUtil.log("Could not hook into the player renderers", var2);
        }
    }

//#endif
    public static class PlayerRenderer extends KirRenderPlayerBase
    {
        private final ModelBase vanillaModel;
        private final KirSkinModel wideModel;
//#if MC >= 1.8

        PlayerRenderer(boolean smallArms)
        {
            super(smallArms);
            this.vanillaModel = this.mainModel;
            this.wideModel = null;
        }
//#endif

        public PlayerRenderer()
        {
//#if MC < b1.0
            // RenderLiving.mainModel (Alpha's MCP misnames it).
            this.vanillaModel = this.unusedRenderBlocks;
//#else
            this.vanillaModel = this.mainModel;
//#endif
//#if MC < 1.8
            this.wideModel = new KirSkinModel((ModelBiped)this.vanillaModel);
//#else
            this.wideModel = null;
//#endif
        }

        private static boolean useWideModel(Entity entity)
        {
//#if MC < 1.8
            Minecraft var1 = ModLoader.getMinecraftInstance();
            return isWideSkinApplied() && var1 != null && entity == var1.thePlayer;
//#else
            return false;
//#endif
        }

        /**
         * Actually renders the given argument. This is a synthetic bridge method, always casting down its argument and then
         * handing it off to a worker function which does the actual work.
         */
        public void doRenderShadowAndFire(Entity par1Entity, double par2, double par4, double par6, float par8, float par9)
        {
//#if MC < b1.0
            if (true)
//#else
            if (!KirCamera.hidesPlayer(par1Entity))
//#endif
            {
                super.doRenderShadowAndFire(par1Entity, par2, par4, par6, par8, par9);
            }
        }

//#if MC < 1.8
        public void doRender(Entity par1Entity, double par2, double par4, double par6, float par8, float par9)
//#else
        public void doRender(AbstractClientPlayer par1Entity, double par2, double par4, double par6, float par8, float par9)
//#endif
        {
//#if MC >= b1.0
            if (KirCamera.hidesPlayer(par1Entity))
            {
                // A panorama is being taken from inside this player's head.
                return;
            }
//#endif

//#if MC >= 1.0
            KirDynamicLights.lightEntity(par1Entity, par9);
//#endif

            if (!useWideModel(par1Entity))
            {
                super.doRender(par1Entity, par2, par4, par6, par8, par9);
                return;
            }

//#if MC < b1.0
            this.unusedRenderBlocks = this.wideModel;
//#else
            this.mainModel = this.wideModel;
//#endif

            try
            {
                super.doRender(par1Entity, par2, par4, par6, par8, par9);
            }
            finally
            {
//#if MC < b1.0
                this.unusedRenderBlocks = this.vanillaModel;
//#else
                this.mainModel = this.vanillaModel;
//#endif
            }
        }

//#if MC < b1.0
        /** RenderPlayer.renderSpecials: Alpha draws no capes, so the chosen one is drawn first, as Beta draws it. */
        protected void func_4015_a(EntityPlayer par1EntityPlayer, float par2)
        {
            KirAlphaCape.draw(par1EntityPlayer, par2);
            super.func_4015_a(par1EntityPlayer, par2);
        }

//#endif
        protected void renderArm(EntityPlayer player)
        {
            if (!useWideModel(player))
            {
                this.vanillaRenderArm(player);
                return;
            }

//#if MC < b1.0
            this.wideModel.field_1244_k = 0.0F;
//#elif MC < 1.8
            this.wideModel.onGround = 0.0F;
//#else
            this.wideModel.swingProgress = 0.0F;
//#endif
            KirCompat.setRotationAngles(this.wideModel, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, player);
            this.wideModel.renderRightArm(0.0625F);
        }
    }

    /* ------------------------------------------------------------------ Command */

    static void registerCommand()
    {
        mod_CommandLib.registerCommand(new ClientCommand("skin", "[gui | default | list [pack] | <name>]", "Picks the skin you wear (only you see it)")
        {
            public void execute(String[] args)
            {
                String var2 = KirCapes.joinArgs(args);

                if (var2.length() == 0 || var2.equalsIgnoreCase("gui"))
                {
                    mod_Kirmod.openScreenNextTick(new GuiKirmodSkins((GuiScreen)null));
                }
                else if (var2.equalsIgnoreCase(DEFAULT))
                {
                    KirSkins.select((Skin)null);
                    this.reply("Skin: default");
                }
                else if (var2.equalsIgnoreCase("list"))
                {
                    this.reply("§eYour account: §f" + (KirCapes.isLoggedIn() ? joinNames(KirSkins.getAccountSkins()) : "not logged in"));
                    this.reply("§eSkin folder: §f" + joinNames(KirSkins.getOwned()));
                    StringBuilder var3 = new StringBuilder();
                    List var4 = KirSkins.getPacks();

                    for (int var5 = 0; var5 < var4.size(); ++var5)
                    {
                        Pack var6 = (Pack)var4.get(var5);
                        var3.append(var5 > 0 ? ", " : "").append(var6.name).append(" (").append(var6.skins.size()).append(")");
                    }

                    this.reply("§eSkin packs: §f" + var3 + " §7- /skin list <pack> lists one");
                }
                else if (var2.toLowerCase().startsWith("list "))
                {
                    String var7 = KirUtil.normalize(var2.substring(5));
                    List var8 = KirSkins.getPacks();

                    for (int var9 = 0; var9 < var8.size(); ++var9)
                    {
                        Pack var10 = (Pack)var8.get(var9);

                        if (KirUtil.normalize(var10.name).equals(var7) || KirUtil.normalize(var10.name.replace(" Skin Pack", "")).equals(var7))
                        {
                            this.reply("§e" + var10.name + ": §f" + joinNames(var10.skins));
                            return;
                        }
                    }

                    throw new ClientCommandException("No skin pack called '" + var2.substring(5).trim() + "'. Try /skin list");
                }
                else
                {
                    Skin var11 = KirSkins.findByName(var2);

                    if (var11 == null)
                    {
                        throw new ClientCommandException("No skin called '" + var2 + "'. Try /skin list");
                    }

                    KirSkins.select(var11);
                    this.reply("Skin: " + var11.getDisplayName());
                }
            }
        });
    }

    private static String joinNames(List skins)
    {
        if (skins.isEmpty())
        {
            return "(none)";
        }

        StringBuilder var1 = new StringBuilder();

        for (int var2 = 0; var2 < skins.size(); ++var2)
        {
            var1.append(var2 > 0 ? ", " : "").append(((Skin)skins.get(var2)).name);
        }

        return var1.toString();
    }
}
