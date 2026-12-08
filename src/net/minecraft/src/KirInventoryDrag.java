package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Drag Click: dragging the held stack over slots with a mouse button down, like later versions.
 *
 * - Right-drag (RMB Tweak's feature): one item goes into each slot the mouse passes over, once per slot per
 *   drag. The press itself is vanilla's right-click; the slots after it are right-clicked as they are reached.
 * - Left-drag: the stack is split evenly over the slots passed over; the rest stays held. The press is held
 *   back until the button is released: released on the slot it started on, it is a plain vanilla left-click.
 *   While dragging, the slots show what they will hold.
 *
 * Only slots that can take the held stack without swapping are used (empty, or a stack like it with room).
 * Driven by the module's update(), every frame. Each placement is a normal right-click (one item), so
 * servers see vanilla clicks.
 */
public class KirInventoryDrag
{
    private static final RenderItem itemRenderer = new RenderItem();

    /** The drag going on: which button (-1 none), its container and the slots it has been over, in order. */
    private static int button = -1;
    private static Container container;
    private static final List slots = new ArrayList();

    /** Set by tests instead of the real mouse: the slot under the mouse and the buttons held. Null = real mouse. */
    static Slot testSlot;
    static boolean[] testButtons;

    static boolean isButtonDown(int button)
    {
        return testButtons != null ? testButtons[button] : Mouse.isButtonDown(button);
    }

    static boolean isDragging()
    {
        return button >= 0;
    }

    /**
     * Inventory clicks seen since the last frame (KirModuleDragClick counts them, update() resets them). A
     * press of the mouse is the only click of its frame; a second one in the same frame was made by code.
     */
    static int clicksThisFrame;

    /**
     * A left or right click with a stack held, from the module's onWindowClick. Starts a drag if the button
     * is still down; returns true if the click is held back (a left-drag decides on release).
     *
     * Only the player's own press starts a drag (Kirmod 1.39): the first click since the last frame, on the
     * slot under the mouse. Before, Inventory Tweaks' sort buttons broke it: a sort runs while the button
     * that started it is still down, so its "put the stack down" click looked like the start of a left-drag
     * and was held back, and InvTweaks then dropped the held stack into the player's inventory.
     */
    static boolean onClick(Minecraft mc, Container c, int slotNumber, int mouseButton, EntityPlayer player, boolean allowLeft, boolean allowRight, boolean firstClick)
    {
        ItemStack var6 = player.inventory.getItemStack();

        if (!firstClick || var6 == null || slotNumber < 0 || slotNumber >= c.inventorySlots.size() || !isButtonDown(mouseButton) || button >= 0 || !(mc.currentScreen instanceof GuiContainer))
        {
            return false;
        }

        Slot var7 = c.getSlot(slotNumber);

        if (getSlotUnderMouse(mc, (GuiContainer)mc.currentScreen) != var7 || !KirInventoryClicks.canPlace(var7, var6))
        {
            return false;
        }

        if (mouseButton == 1 && allowRight)
        {
            start(1, c, var7);
            return false;
        }

        if (mouseButton == 0 && allowLeft)
        {
            start(0, c, var7);
            return true;
        }

        return false;
    }

    private static void start(int mouseButton, Container c, Slot first)
    {
        button = mouseButton;
        container = c;
        slots.clear();
        slots.add(first);
    }

    /** Ends the drag without doing anything more (screen closed); a held-back left-click is dropped. */
    static void cancel()
    {
        button = -1;
        container = null;
        slots.clear();
    }

    /** Every frame while Drag Click is on. */
    static void update(Minecraft mc)
    {
        clicksThisFrame = 0;

        if (button < 0)
        {
            return;
        }

        EntityPlayer var1 = mc.thePlayer;

        if (!(mc.currentScreen instanceof GuiContainer) || var1 == null || KirCompat.openContainer(var1) != container || var1.inventory.getItemStack() == null)
        {
            cancel();
            return;
        }

        GuiContainer var2 = (GuiContainer)mc.currentScreen;
        ItemStack var3 = var1.inventory.getItemStack();
        Slot var4 = getSlotUnderMouse(mc, var2);

        if (button == 1)
        {
            if (!isButtonDown(1))
            {
                cancel();
            }
            else if (var4 != null && !slots.contains(var4) && KirInventoryClicks.canPlace(var4, var3))
            {
                slots.add(var4);
                KirInventoryClicks.click(mc, container, var4.slotNumber, 1, var1);

                if (var1.inventory.getItemStack() == null)
                {
                    cancel();
                }
            }

            return;
        }

        if (isButtonDown(1))
        {
            // Right button during a left-drag: called off, like later versions. Nothing was placed yet.
            cancel();
            return;
        }

        if (isButtonDown(0))
        {
            if (var4 != null && !slots.contains(var4) && slots.size() < var3.stackSize && KirInventoryClicks.canPlace(var4, var3))
            {
                slots.add(var4);
            }

            if (slots.size() > 1)
            {
                drawPreview(mc, var2, var3);
            }

            return;
        }

        finishLeft(mc, var1, var3);
    }

    /** Left button released: a plain click if only one slot was dragged over, else the even split. */
    private static void finishLeft(Minecraft mc, EntityPlayer player, ItemStack held)
    {
        Container var3 = container;
        List var4 = new ArrayList(slots);
        cancel();

        if (var4.size() == 1)
        {
            KirInventoryClicks.click(mc, var3, ((Slot)var4.get(0)).slotNumber, 0, player);
            return;
        }

        int[] var5 = getSplit(var4, held);

        for (int var6 = 0; var6 < var4.size(); ++var6)
        {
            Slot var7 = (Slot)var4.get(var6);

            for (int var8 = 0; var8 < var5[var6] && player.inventory.getItemStack() != null; ++var8)
            {
                KirInventoryClicks.click(mc, var3, var7.slotNumber, 1, player);
            }
        }
    }

    /** How many items each slot gets: an even share of the held stack, as far as the slot has room. */
    private static int[] getSplit(List slotList, ItemStack held)
    {
        int[] var2 = new int[slotList.size()];
        int var3 = held.stackSize / slotList.size();

        for (int var4 = 0; var4 < var2.length; ++var4)
        {
            Slot var5 = (Slot)slotList.get(var4);
            ItemStack var6 = var5.getStack();
            int var7 = KirInventoryClicks.getLimit(var5, held) - (var6 == null ? 0 : var6.stackSize);
            var2[var4] = Math.max(0, Math.min(var3, var7));
        }

        return var2;
    }

    /** The slot the mouse is over, the way GuiContainer finds it. */
    private static Slot getSlotUnderMouse(Minecraft mc, GuiContainer gui)
    {
        if (testButtons != null)
        {
            return testSlot;
        }

        ScaledResolution var2 = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);
        int var3 = Mouse.getX() * var2.getScaledWidth() / mc.displayWidth - gui.guiLeft;
        int var4 = var2.getScaledHeight() - Mouse.getY() * var2.getScaledHeight() / mc.displayHeight - 1 - gui.guiTop;
        List var5 = gui.inventorySlots.inventorySlots;

        for (int var6 = 0; var6 < var5.size(); ++var6)
        {
            Slot var7 = (Slot)var5.get(var6);

            if (var3 >= var7.xDisplayPosition - 1 && var3 < var7.xDisplayPosition + 17 && var4 >= var7.yDisplayPosition - 1 && var4 < var7.yDisplayPosition + 17)
            {
                return var7;
            }
        }

        return null;
    }

    /**
     * Draws the dragged slots highlighted, with what they will hold, over the screen (called after it is
     * drawn). Drawn below the held stack, which stays on top.
     */
    private static void drawPreview(Minecraft mc, GuiContainer gui, ItemStack held)
    {
        int[] var3 = getSplit(slots, held);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef((float)gui.guiLeft, (float)gui.guiTop, 80.0F);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);

        for (int var4 = 0; var4 < slots.size(); ++var4)
        {
            Slot var5 = (Slot)slots.get(var4);
            Gui.drawRect(var5.xDisplayPosition, var5.yDisplayPosition, var5.xDisplayPosition + 16, var5.yDisplayPosition + 16, 0xFFC6C6E0);
        }

        GL11.glTranslatef(0.0F, 0.0F, -80.0F);
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        itemRenderer.zLevel = 100.0F;

        for (int var6 = 0; var6 < slots.size(); ++var6)
        {
            Slot var7 = (Slot)slots.get(var6);
            ItemStack var8 = var7.getStack();
            ItemStack var9 = held.copy();
            var9.stackSize = (var8 == null ? 0 : var8.stackSize) + var3[var6];

            if (var9.stackSize > 0)
            {
                itemRenderer.renderItemIntoGUI(mc.fontRenderer, mc.renderEngine, var9, var7.xDisplayPosition, var7.yDisplayPosition);
                itemRenderer.renderItemOverlayIntoGUI(mc.fontRenderer, mc.renderEngine, var9, var7.xDisplayPosition, var7.yDisplayPosition);
            }
        }

        itemRenderer.zLevel = 0.0F;
        RenderHelper.disableStandardItemLighting();
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
