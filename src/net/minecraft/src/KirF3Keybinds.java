package net.minecraft.src;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

/**
 * Modern-style F3 combo keybinds backported to old Minecraft versions. When F3 is held with another key,
 * the combo's action fires instead of the debug screen toggling. If F3 goes up without any combo having
 * been used, the debug screen toggles as usual.
 *
 * Vanilla toggles showDebugInfo on the F3 key-down event (in Minecraft.runTick). This class undoes that
 * toggle on the first frame F3 is detected as newly down, then re-applies it on release only if no combo
 * was used. The result is: F3 alone = debug toggles on key-up; F3+key = combo fires, debug stays put.
 *
 * Called from mod_Kirmod.frame() every frame while in a world.
 */
public class KirF3Keybinds
{
    private static boolean f3WasDown;
    private static boolean f3ComboUsed;
    private static boolean preF3DebugState;

    private static boolean showChunkBorders;
    private static boolean showEntityHitboxes;
    private static boolean advancedTooltips;
    private static boolean pauseOnLostFocus = true;

    private static final int KEY_F3 = Keyboard.KEY_F3;

    /** Whether chunk border rendering is active (F3+G). */
    public static boolean showChunkBorders()
    {
        return showChunkBorders;
    }

    /** Whether entity hitbox rendering is active (F3+B). */
    public static boolean showEntityHitboxes()
    {
        return showEntityHitboxes;
    }

    /** Whether advanced tooltips are active (F3+H): item IDs and durability in tooltips. */
    public static boolean advancedTooltips()
    {
        return advancedTooltips;
    }

    /** Whether the game pauses when the window loses focus (F3+P toggle). */
    public static boolean pauseOnLostFocus()
    {
        return pauseOnLostFocus;
    }

    /**
     * Per-frame update. Detects F3 key state transitions, watches for combo keys while F3 is held,
     * and handles the debug screen toggle suppression.
     */
    static void update(Minecraft mc)
    {
        if (mc.theWorld == null || mc.thePlayer == null)
        {
            f3WasDown = false;
            return;
        }

//#if MC < 1.8
        if (showChunkBorders || showEntityHitboxes)
        {
            KirRenderGlobal.install(mc);
        }
//#endif

        boolean f3Down = Keyboard.isKeyDown(KEY_F3);

        if (f3Down && !f3WasDown)
        {
            // F3 just pressed. Vanilla already toggled showDebugInfo in its key event: undo it.
            // We remember what the state was BEFORE vanilla toggled (the opposite of current).
            preF3DebugState = !KirCompat.showDebugInfo(mc);
            KirCompat.setShowDebugInfo(mc, preF3DebugState);
            f3ComboUsed = false;
        }

        if (f3Down && mc.currentScreen == null)
        {
            checkCombos(mc);
        }

        if (!f3Down && f3WasDown)
        {
            // F3 released.
            if (!f3ComboUsed)
            {
                // No combo was used: toggle the debug screen (what vanilla would have done).
                KirCompat.setShowDebugInfo(mc, !preF3DebugState);
            }
            // If a combo was used, debug state stays at preF3DebugState (unchanged).
        }

        f3WasDown = f3Down;
    }

    /** Tracks per-key "was down" states for edge detection of combo keys while F3 is held. */
    private static boolean wasA, wasB, wasC, wasD, wasG, wasH, wasI, wasL, wasN, wasP, wasQ, wasS, wasT;
    private static boolean wasEsc;

    private static void checkCombos(Minecraft mc)
    {
        checkEsc(mc);
        wasA = checkCombo(mc, Keyboard.KEY_A, wasA, 'A');
        wasB = checkCombo(mc, Keyboard.KEY_B, wasB, 'B');
        wasC = checkCombo(mc, Keyboard.KEY_C, wasC, 'C');
        wasD = checkCombo(mc, Keyboard.KEY_D, wasD, 'D');
        wasG = checkCombo(mc, Keyboard.KEY_G, wasG, 'G');
        wasH = checkCombo(mc, Keyboard.KEY_H, wasH, 'H');
        wasI = checkCombo(mc, Keyboard.KEY_I, wasI, 'I');
        wasL = checkCombo(mc, Keyboard.KEY_L, wasL, 'L');
        wasN = checkCombo(mc, Keyboard.KEY_N, wasN, 'N');
        wasP = checkCombo(mc, Keyboard.KEY_P, wasP, 'P');
        wasQ = checkCombo(mc, Keyboard.KEY_Q, wasQ, 'Q');
        wasS = checkCombo(mc, Keyboard.KEY_S, wasS, 'S');
        wasT = checkCombo(mc, Keyboard.KEY_T, wasT, 'T');
    }

    private static void checkEsc(Minecraft mc)
    {
        boolean down = Keyboard.isKeyDown(Keyboard.KEY_ESCAPE);

        if (down && !wasEsc)
        {
            f3ComboUsed = true;
            doEsc(mc);
        }

        wasEsc = down;
    }

    /**
     * Checks one combo key; returns its new "was down" state. Fires the action on the key's down edge.
     */
    private static boolean checkCombo(Minecraft mc, int key, boolean wasDown, char id)
    {
        boolean down = Keyboard.isKeyDown(key);

        if (down && !wasDown)
        {
            f3ComboUsed = true;
            fireCombo(mc, id);
        }

        return down;
    }

    private static void fireCombo(Minecraft mc, char id)
    {
        switch (id)
        {
            case 'A':
                doReloadChunks(mc);
                break;

            case 'B':
                doToggleHitboxes(mc);
                break;

            case 'C':
                doCopyCoordinates(mc);
                break;

            case 'D':
                doClearChat(mc);
                break;

            case 'G':
                doToggleChunkBorders(mc);
                break;

            case 'H':
                doToggleAdvancedTooltips(mc);
                break;

            case 'I':
                doCopyTargetData(mc);
                break;

            case 'L':
                doToggleProfiling(mc);
                break;

            case 'N':
                doToggleGameMode(mc);
                break;

            case 'P':
                doTogglePauseOnLostFocus(mc);
                break;

            case 'Q':
                doShowHelp(mc);
                break;

            case 'S':
                doReloadSounds(mc);
                break;

            case 'T':
                doReloadTextures(mc);
                break;
        }
    }

    /* ------------------------------------------------------------------ Actions */

    /** F3+Esc: pause without the pause menu — shows a text overlay at the top instead. */
    private static boolean f3Paused;

    static boolean isF3Paused()
    {
        return f3Paused;
    }

    private static void doEsc(Minecraft mc)
    {
        f3Paused = !f3Paused;
    }

    /** Draws the "Game paused" text when F3+Esc is active, from the HUD or overlay. */
    static void drawPauseOverlay(Minecraft mc)
    {
        if (!f3Paused)
        {
            return;
        }

        KirCompat.setupOverlay(mc);
        ScaledResolution var1 = KirCompat.scaledResolution(mc);
        int var2 = var1.getScaledWidth();
        String var3 = "\u00a7eGame paused \u2014 press F3 + Esc to resume";
        int var4 = mc.fontRenderer.getStringWidth(var3);
        int var5 = (var2 - var4) / 2;

        KirCompat.drawRect(var5 - 4, 0, var5 + var4 + 4, 13, 0x90000000);
        mc.fontRenderer.drawStringWithShadow(var3, var5, 2, 0xFFFFFFFF);
    }

    /** F3+G: toggle chunk border rendering. */
    private static void doToggleChunkBorders(Minecraft mc)
    {
        showChunkBorders = !showChunkBorders;
        chatToggle(mc, "Chunk Borders", showChunkBorders);
    }

    /** F3+B: toggle entity hitbox rendering. */
    private static void doToggleHitboxes(Minecraft mc)
    {
        showEntityHitboxes = !showEntityHitboxes;
        chatToggle(mc, "Entity Hitboxes", showEntityHitboxes);
    }

    /** F3+H: toggle advanced tooltips. */
    private static void doToggleAdvancedTooltips(Minecraft mc)
    {
        advancedTooltips = !advancedTooltips;
        chatToggle(mc, "Advanced Tooltips", advancedTooltips);
    }

    /** F3+P: toggle pausing when window loses focus. */
    private static void doTogglePauseOnLostFocus(Minecraft mc)
    {
        pauseOnLostFocus = !pauseOnLostFocus;
        chatToggle(mc, "Pause on Lost Focus", pauseOnLostFocus);
    }

    /** F3+A: reload all chunks. */
    private static void doReloadChunks(Minecraft mc)
    {
        if (mc.renderGlobal != null)
        {
            mc.renderGlobal.loadRenderers();
            KirCompat.printChat(mc, "\u00a7eReloading all chunks");
        }
    }

    /** F3+T: reload textures and resource packs. */
    private static void doReloadTextures(Minecraft mc)
    {
        KirCompat.printChat(mc, "\u00a7eReloading textures");

        try
        {
            KirCompat.refreshTextures(mc);
        }
        catch (Throwable var2)
        {
            KirUtil.log("F3+T: texture reload failed", var2);
        }
    }

    /** F3+S: reload sounds (pre-1.19 behavior). */
    private static void doReloadSounds(Minecraft mc)
    {
        KirCompat.printChat(mc, "\u00a7eReloading sounds");

        try
        {
            KirCompat.reloadSounds(mc);
        }
        catch (Throwable var2)
        {
            KirUtil.log("F3+S: sound reload failed", var2);
        }
    }

    /** F3+D: clear chat history. */
    private static void doClearChat(Minecraft mc)
    {
        KirCompat.clearChat(mc);
        KirCompat.printChat(mc, "\u00a7eChat cleared");
    }

    /** F3+C: copy the player's coordinates to the clipboard. */
    private static void doCopyCoordinates(Minecraft mc)
    {
        if (mc.thePlayer != null)
        {
            int var1 = (int)Math.floor(mc.thePlayer.posX);
            int var2 = (int)Math.floor(mc.thePlayer.posY);
            int var3 = (int)Math.floor(mc.thePlayer.posZ);
            float var4 = mc.thePlayer.rotationYaw;
            float var5 = mc.thePlayer.rotationPitch;

            String var6 = "/tp " + var1 + " " + var2 + " " + var3 + " " + String.format("%.1f", var4) + " " + String.format("%.1f", var5);

            try
            {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(var6), null);
                KirCompat.printChat(mc, "\u00a7eCopied coordinates: " + var6);
            }
            catch (Throwable var7)
            {
                KirCompat.printChat(mc, "\u00a7cCould not copy to clipboard");
            }
        }
    }

    /** F3+I: copy targeted block or entity data. */
    private static void doCopyTargetData(Minecraft mc)
    {
        if (mc.objectMouseOver == null)
        {
            KirCompat.printChat(mc, "\u00a7cNot looking at anything");
            return;
        }

//#if MC >= b1.0 && MC < 1.8
        String var1 = null;

//#if MC < 1.7
        if (mc.objectMouseOver.typeOfHit == EnumMovingObjectType.TILE)
//#else
        if (mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
//#endif
        {
            int var2 = mc.objectMouseOver.blockX;
            int var3 = mc.objectMouseOver.blockY;
            int var4 = mc.objectMouseOver.blockZ;
//#if MC < 1.7
            int var5 = mc.theWorld.getBlockId(var2, var3, var4);
            int var6 = mc.theWorld.getBlockMetadata(var2, var3, var4);
            var1 = "Block at " + var2 + ", " + var3 + ", " + var4 + " \u2014 ID " + var5 + ":" + var6;
//#else
            Block var5 = mc.theWorld.getBlock(var2, var3, var4);
            int var6 = mc.theWorld.getBlockMetadata(var2, var3, var4);
            var1 = "Block at " + var2 + ", " + var3 + ", " + var4 + " \u2014 " + Block.blockRegistry.getNameForObject(var5) + ":" + var6;
//#endif
        }
//#if MC < 1.7
        else if (mc.objectMouseOver.typeOfHit == EnumMovingObjectType.ENTITY && mc.objectMouseOver.entityHit != null)
//#else
        else if (mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mc.objectMouseOver.entityHit != null)
//#endif
        {
            Entity var7 = mc.objectMouseOver.entityHit;
            var1 = "Entity: " + var7.getClass().getSimpleName() + " at " + (int)var7.posX + ", " + (int)var7.posY + ", " + (int)var7.posZ;
        }

        if (var1 != null)
        {
            try
            {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(var1), null);
                KirCompat.printChat(mc, "\u00a7eCopied: " + var1);
            }
            catch (Throwable var8)
            {
                KirCompat.printChat(mc, "\u00a7cCould not copy to clipboard");
            }
        }
//#elif MC >= 1.8
        String var1 = null;

        if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && mc.objectMouseOver.getBlockPos() != null)
        {
            BlockPos var2 = mc.objectMouseOver.getBlockPos();
            IBlockState var3 = mc.theWorld.getBlockState(var2);
            Block var4 = var3.getBlock();
            var1 = "Block at " + var2.getX() + ", " + var2.getY() + ", " + var2.getZ()
                    + " \u2014 " + Block.blockRegistry.getNameForObject(var4) + ":" + var4.getMetaFromState(var3);
        }
        else if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY
                && mc.objectMouseOver.entityHit != null)
        {
            Entity var5 = mc.objectMouseOver.entityHit;
            var1 = "Entity: " + var5.getClass().getSimpleName() + " at " + (int)var5.posX + ", " + (int)var5.posY + ", " + (int)var5.posZ;
        }

        if (var1 != null)
        {
            try
            {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(var1), null);
                KirCompat.printChat(mc, "\u00a7eCopied: " + var1);
            }
            catch (Throwable var6)
            {
                KirCompat.printChat(mc, "\u00a7cCould not copy to clipboard");
            }
        }
//#endif
    }

    /** F3+N: toggle between creative and survival (older MC doesn't have spectator). */
    private static void doToggleGameMode(Minecraft mc)
    {
//#if MC >= 1.3
        if (mc.thePlayer != null && mc.playerController != null)
        {
            if (mc.playerController.isInCreativeMode())
            {
//#if MC < 1.7
                mc.playerController.setGameType(EnumGameType.SURVIVAL);
//#else
                mc.playerController.setGameType(WorldSettings.GameType.SURVIVAL);
//#endif
                KirCompat.printChat(mc, "\u00a7eGame mode: Survival");
            }
            else
            {
//#if MC < 1.7
                mc.playerController.setGameType(EnumGameType.CREATIVE);
//#else
                mc.playerController.setGameType(WorldSettings.GameType.CREATIVE);
//#endif
                KirCompat.printChat(mc, "\u00a7eGame mode: Creative");
            }
        }
//#else
        KirCompat.printChat(mc, "\u00a77Game mode switching requires 1.3+");
//#endif
    }

    /** F3+L: toggle profiler results (the pie chart). */
    private static void doToggleProfiling(Minecraft mc)
    {
//#if MC >= 1.3
        mc.mcProfiler.profilingEnabled = !mc.mcProfiler.profilingEnabled;
        chatToggle(mc, "Profiler", mc.mcProfiler.profilingEnabled);
//#else
        KirCompat.printChat(mc, "\u00a77Profiler requires 1.3+");
//#endif
    }

    /** F3+Q: show a list of all F3 keybinds in chat. */
    private static void doShowHelp(Minecraft mc)
    {
        KirCompat.printChat(mc, "\u00a7e--- F3 Keybinds ---");
        KirCompat.printChat(mc, "\u00a7bF3\u00a7f — Toggle debug screen");
        KirCompat.printChat(mc, "\u00a7bF3 + Esc\u00a7f — Pause without menu (singleplayer)");
        KirCompat.printChat(mc, "\u00a7bF3 + A\u00a7f — Reload all chunks");
        KirCompat.printChat(mc, "\u00a7bF3 + B\u00a7f — Toggle entity hitboxes");
        KirCompat.printChat(mc, "\u00a7bF3 + C\u00a7f — Copy coordinates to clipboard");
        KirCompat.printChat(mc, "\u00a7bF3 + D\u00a7f — Clear chat");
        KirCompat.printChat(mc, "\u00a7bF3 + G\u00a7f — Toggle chunk borders");
        KirCompat.printChat(mc, "\u00a7bF3 + H\u00a7f — Toggle advanced tooltips");
        KirCompat.printChat(mc, "\u00a7bF3 + I\u00a7f — Copy targeted block/entity data");
        KirCompat.printChat(mc, "\u00a7bF3 + L\u00a7f — Toggle profiler");
        KirCompat.printChat(mc, "\u00a7bF3 + N\u00a7f — Toggle creative/survival");
        KirCompat.printChat(mc, "\u00a7bF3 + P\u00a7f — Toggle pause on lost focus");
        KirCompat.printChat(mc, "\u00a7bF3 + Q\u00a7f — Show this help");
        KirCompat.printChat(mc, "\u00a7bF3 + S\u00a7f — Reload sounds");
        KirCompat.printChat(mc, "\u00a7bF3 + T\u00a7f — Reload textures");
    }

    /* ------------------------------------------------------------------ Helpers */

    private static void chatToggle(Minecraft mc, String name, boolean on)
    {
        KirCompat.printChat(mc, "\u00a7e" + name + ": " + (on ? "\u00a7aOn" : "\u00a7cOff"));
    }

    /** Resets transient state when the world changes. */
    static void onWorldChange()
    {
        f3WasDown = false;
        f3ComboUsed = false;
        f3Paused = false;
        wasA = wasB = wasC = wasD = wasG = wasH = wasI = wasL = wasN = wasP = wasQ = wasS = wasT = false;
        wasEsc = false;
    }
}
