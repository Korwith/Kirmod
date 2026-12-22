package net.minecraft.src;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
//#if MC >= 1.0
import java.lang.reflect.Field;
//#endif
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

/**
 * Modern F3 key combos on every version: F3 held with another key runs that combo, and the debug screen only
 * toggles when F3 is let go without any combo having run, as in modern Minecraft.
 *
 * Kirmod runs only the combos the version lacks (VANILLA lists the ones each version has itself); a combo the game
 * has still counts as used, so it doesn't toggle the debug screen either. Called every frame while a player exists
 * (mod_Kirmod.frame, right before the frame is drawn when KirFrameHook is in place):
 *
 * - The game toggles the debug screen as F3 goes down (when no screen is open). That toggle is undone here before the
 *   frame is drawn, and done again as F3 goes up if no combo ran.
 * - While F3 is held (from 1.0, where KeyBinding looks keys up in its hash), the combo keys are taken out of
 *   KeyBinding's hash, so F3 + Q doesn't drop the held item and F3 + A doesn't walk left. The key codes stay as they
 *   are (the options file is never saved with a key missing); KirCompat.resetKeyBindings puts them back.
 * - F3 + Esc: the game opens its pause menu on Esc; that menu is swapped for GuiKirmodPaused (just "Game Paused").
 */
public class KirF3Keybinds
{
    /** Every combo key, Esc aside: the game's and Kirmod's. */
    private static final String COMBOS = "ABCDFGHINPQST";

    /** The combos the game has itself in this version: Kirmod leaves them to it. */
//#if MC >= 1.8
    private static final String VANILLA = "ABDFHPST";
//#elif MC >= 1.4
    private static final String VANILLA = "ABFHPST";
//#elif MC >= 1.0
    private static final String VANILLA = "AFST";
//#else
    private static final String VANILLA = "S";
//#endif

//#if MC >= 1.0
    private static final Field KEY_HASH = KirUtil.findField(KeyBinding.class, "hash");
//#endif

    private static boolean f3WasDown;
    private static boolean comboUsed;
    /** Whether the game toggled the debug screen as F3 went down (it doesn't with a screen open). */
    private static boolean pendingToggle;
    /** The debug screen's state at the end of the last update. */
    private static boolean lastDebug;
    private static boolean keysTakenOut;
    private static GuiScreen lastScreen;
    private static final boolean[] wasDown = new boolean[COMBOS.length()];

    private static boolean showChunkBorders;
    private static boolean showEntityHitboxes;
//#if MC >= 1.8
    private static int gameTypeBeforeSpectator = 1;
//#endif

    /** Whether chunk borders are drawn (F3 + G). */
    public static boolean showChunkBorders()
    {
        return showChunkBorders;
    }

    /** Whether Kirmod draws entity hitboxes (F3 + B before 1.4; from 1.4 the game draws its own). */
    public static boolean showEntityHitboxes()
    {
        return showEntityHitboxes;
    }

    /** Whether F3 is held: Kirmod's own hotkeys wait while it is, as the key belongs to a combo. */
    public static boolean isF3Held()
    {
        return Keyboard.isCreated() && Keyboard.isKeyDown(Keyboard.KEY_F3);
    }

    /** Whether Kirmod runs this combo in this version (the game runs it, or nobody does, otherwise). */
    private static boolean kirmodHas(char id)
    {
        if (VANILLA.indexOf(id) >= 0)
        {
            return false;
        }

        switch (id)
        {
            case 'C':
            case 'G':
            case 'Q':
                return true;

            case 'B':
            case 'T':
                return true; // before 1.4 / 1.0, see VANILLA

            case 'A':
            case 'F':
            case 'I':
//#if MC >= b1.0
                return true;
//#else
                return false;
//#endif

            case 'D':
//#if MC >= b1.7
                return true;
//#else
                return false;
//#endif

            case 'N':
//#if MC >= 1.3
                return true;
//#else
                return false;
//#endif

            default:
                return false;
        }
    }

    /** Whether F3 + this key does something in this version, so the key is held back from its key binding. */
    private static boolean isCombo(char id)
    {
        return VANILLA.indexOf(id) >= 0 || kirmodHas(id);
    }

    private static int keyOf(char id)
    {
        return Keyboard.getKeyIndex(String.valueOf(id));
    }

    /** Per-frame update (see the class comment). */
    static void update(Minecraft mc)
    {
        boolean var2 = KirCompat.showDebugInfo(mc);

        if (mc.theWorld == null || mc.thePlayer == null)
        {
            if (f3WasDown)
            {
                release(mc);
            }

            lastDebug = var2;
            lastScreen = mc.currentScreen;
            return;
        }

//#if MC < 1.8
        if (showChunkBorders || showEntityHitboxes)
        {
            KirRenderGlobal.install(mc);
        }
//#else
        if (showChunkBorders)
        {
            KirRenderGlobal.install(mc);
        }
//#endif

        boolean var3 = Keyboard.isKeyDown(Keyboard.KEY_F3);

        if (var3 && !f3WasDown)
        {
            comboUsed = false;
            pendingToggle = var2 != lastDebug;

            if (pendingToggle)
            {
                // The game toggled it on the key going down: put it back until F3 goes up.
                KirCompat.setShowDebugInfo(mc, lastDebug);
                var2 = lastDebug;
            }

            for (int var4 = 0; var4 < wasDown.length; ++var4)
            {
                wasDown[var4] = Keyboard.isKeyDown(keyOf(COMBOS.charAt(var4)));
            }

            takeOutKeys();
        }

        f3WasDown = var3;

        if (var3)
        {
            checkScreens(mc);

            if (mc.currentScreen == null)
            {
                checkCombos(mc);
            }
        }
        else if (pendingToggle || keysTakenOut)
        {
            if (pendingToggle && !comboUsed)
            {
                var2 = !var2;
                KirCompat.setShowDebugInfo(mc, var2);
            }

            release(mc);
        }

        lastDebug = KirCompat.showDebugInfo(mc);
        lastScreen = mc.currentScreen;
    }

    private static void release(Minecraft mc)
    {
        f3WasDown = false;
        pendingToggle = false;
        putBackKeys();
    }

    /** Takes the combo keys out of KeyBinding's hash while F3 is held (from 1.0), except keys already held down. */
    private static void takeOutKeys()
    {
//#if MC >= 1.0
        if (KEY_HASH == null)
        {
            return;
        }

        try
        {
            IntHashMap var1 = (IntHashMap)KEY_HASH.get((Object)null);

            for (int var2 = 0; var2 < COMBOS.length(); ++var2)
            {
                char var3 = COMBOS.charAt(var2);
                int var4 = keyOf(var3);

                if (isCombo(var3) && !Keyboard.isKeyDown(var4) && var1.lookup(var4) != null)
                {
                    var1.removeObject(var4);
                    keysTakenOut = true;
                }
            }
        }
        catch (Throwable var5)
        {
            KirUtil.log("F3 combos: could not hold the keys back from their key bindings", var5);
        }
//#endif
    }

    private static void putBackKeys()
    {
        if (keysTakenOut)
        {
            keysTakenOut = false;
            KirCompat.resetKeyBindings();
        }
    }

    /**
     * Screens the game opened on a key pressed with F3 held: its pause menu (Esc) becomes GuiKirmodPaused, and the
     * chat (before 1.0 its key can't be held back) is closed again when its key is a combo key.
     */
    private static void checkScreens(Minecraft mc)
    {
        GuiScreen var1 = mc.currentScreen;

        if (var1 == null || lastScreen != null)
        {
            return;
        }

        if (var1.getClass() == GuiIngameMenu.class && Keyboard.isKeyDown(Keyboard.KEY_ESCAPE))
        {
            comboUsed = true;
            mc.displayGuiScreen(new GuiKirmodPaused());
        }
        else if (var1.getClass() == GuiChat.class)
        {
            int var2 = KirCompat.keyCode(mc.gameSettings.keyBindChat);

            for (int var3 = 0; var3 < COMBOS.length(); ++var3)
            {
                char var4 = COMBOS.charAt(var3);

                if (keyOf(var4) == var2 && isCombo(var4))
                {
                    mc.displayGuiScreen((GuiScreen)null);
                    break;
                }
            }
        }
    }

    private static void checkCombos(Minecraft mc)
    {
        for (int var2 = 0; var2 < COMBOS.length(); ++var2)
        {
            char var3 = COMBOS.charAt(var2);
            boolean var4 = Keyboard.isKeyDown(keyOf(var3));

            if (var4 && !wasDown[var2] && isCombo(var3))
            {
                comboUsed = true;

                if (kirmodHas(var3))
                {
                    try
                    {
                        fireCombo(mc, var3);
                    }
                    catch (Throwable var6)
                    {
                        KirUtil.log("F3 + " + var3 + " failed", var6);
                    }
                }
            }

            wasDown[var2] = var4;
        }
    }

    private static void fireCombo(Minecraft mc, char id)
    {
        switch (id)
        {
            case 'A':
                doReloadChunks(mc);
                break;

            case 'B':
                showEntityHitboxes = !showEntityHitboxes;
                chatToggle(mc, "Hitboxes", showEntityHitboxes);
                break;

            case 'C':
                doCopyLocation(mc);
                break;

            case 'D':
                doClearChat(mc);
                break;

            case 'F':
                doRenderDistance(mc);
                break;

            case 'G':
                showChunkBorders = !showChunkBorders;
                chatToggle(mc, "Chunk borders", showChunkBorders);
                break;

            case 'I':
                doCopyTarget(mc);
                break;

            case 'N':
                doToggleGameMode(mc);
                break;

            case 'Q':
                doShowHelp(mc);
                break;

            case 'T':
                doReloadTextures(mc);
                break;
        }
    }

    /* ------------------------------------------------------------------ Actions */

    /** F3 + A (Beta, which lacks it): reloads all chunks. */
    private static void doReloadChunks(Minecraft mc)
    {
//#if MC >= b1.0
        if (mc.renderGlobal != null)
        {
            mc.renderGlobal.loadRenderers();
            debugMessage(mc, "Reloading all chunks");
        }
//#endif
    }

    /** F3 + F (Beta, which lacks it): the next render distance, the previous one with Shift. */
    private static void doRenderDistance(Minecraft mc)
    {
//#if MC >= b1.0 && MC < 1.0
        boolean var1 = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        mc.gameSettings.setOptionValue(EnumOptions.RENDER_DISTANCE, var1 ? -1 : 1);
        debugMessage(mc, "Render distance: " + mc.gameSettings.getKeyBinding(EnumOptions.RENDER_DISTANCE));
//#endif
    }

    /** F3 + T (Alpha and Beta, which lack it): reloads the textures. */
    private static void doReloadTextures(Minecraft mc)
    {
        debugMessage(mc, "Reloading textures");
        KirCompat.refreshTextures(mc);
    }

    /** F3 + D (where the game doesn't): clears the chat. */
    private static void doClearChat(Minecraft mc)
    {
        KirCompat.clearChat(mc);
    }

    /** F3 + C: copies the player's location as a /tp command, as modern versions do. */
    private static void doCopyLocation(Minecraft mc)
    {
        String var1 = String.format(java.util.Locale.ROOT, "/tp %.2f %.2f %.2f %.2f %.2f", new Object[] {Double.valueOf(mc.thePlayer.posX), Double.valueOf(KirF3Info.feetY(mc.thePlayer)), Double.valueOf(mc.thePlayer.posZ), Float.valueOf(KirF3Info.wrapDegrees(mc.thePlayer.rotationYaw)), Float.valueOf(mc.thePlayer.rotationPitch)});
        copy(mc, var1, "Copied location to clipboard");
    }

    /** F3 + I: copies what the crosshair is on: the block (id, data and position) or the entity. */
    private static void doCopyTarget(Minecraft mc)
    {
        String var1 = KirF3Info.describeTarget(mc);

        if (var1 == null)
        {
            debugMessage(mc, "Not looking at a block or entity");
        }
        else
        {
            copy(mc, var1, "Copied: " + var1);
        }
    }

    /** F3 + N (from 1.3): creative and survival, by /gamemode (cheats needed); on 1.8 spectator and the mode before. */
    private static void doToggleGameMode(Minecraft mc)
    {
//#if MC >= 1.8
        if (mc.thePlayer.isSpectator())
        {
            mc.thePlayer.sendChatMessage("/gamemode " + gameTypeBeforeSpectator);
        }
        else
        {
            gameTypeBeforeSpectator = mc.playerController.getCurrentGameType().getID();
            mc.thePlayer.sendChatMessage("/gamemode 3");
        }
//#elif MC >= 1.3
        mc.thePlayer.sendChatMessage(mc.playerController.isInCreativeMode() ? "/gamemode 0" : "/gamemode 1");
//#endif
    }

    /** F3 + Q: lists the combos of this version in the chat. */
    private static void doShowHelp(Minecraft mc)
    {
        KirCompat.printChat(mc, "\u00a7e\u00a7l[Debug]:\u00a7r Key bindings:");
        help(mc, "Esc", "Pause without pause menu");
        help(mc, "A", "Reload chunks");
        help(mc, "B", "Show hitboxes");
        help(mc, "C", "Copy location as /tp command");
        help(mc, "D", "Clear chat");
        help(mc, "F", "Cycle render distance (Shift to reverse)");
        help(mc, "G", "Show chunk borders");
        help(mc, "H", "Advanced tooltips");
        help(mc, "I", "Copy targeted block or entity");
        help(mc, "N", "Cycle game mode (needs cheats)");
        help(mc, "P", "Pause on lost focus");
        help(mc, "Q", "Show this list");
        help(mc, "S", "Reload sounds and resources");
        help(mc, "T", "Reload textures");
    }

    private static void help(Minecraft mc, String key, String text)
    {
        if (key.length() == 1 && !isCombo(key.charAt(0)))
        {
            return;
        }

        KirCompat.printChat(mc, "F3 + " + key + " = " + text);
    }

    /* ------------------------------------------------------------------ Helpers */

    private static void copy(Minecraft mc, String text, String message)
    {
        try
        {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), (java.awt.datatransfer.ClipboardOwner)null);
            debugMessage(mc, message);
        }
        catch (Throwable var4)
        {
            debugMessage(mc, "\u00a7cCould not copy to the clipboard");
        }
    }

    private static void debugMessage(Minecraft mc, String text)
    {
        KirCompat.printChat(mc, "\u00a7e\u00a7l[Debug]:\u00a7r " + text);
    }

    private static void chatToggle(Minecraft mc, String name, boolean on)
    {
        debugMessage(mc, name + ": " + (on ? "shown" : "hidden"));
    }
}
