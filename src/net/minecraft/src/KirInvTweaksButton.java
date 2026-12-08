package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

/**
 * Inventory Tweaks' small 10x10 buttons at the top right of chests and inventories: the "..." settings button
 * and the three sort buttons (default, in columns, in rows), drawn as Inventory Tweaks 1.43b drew them (a
 * vanilla button shrunk to its four corners, or the texture pack's /gui/button10px.png), with their tooltip
 * after the mouse rests on them. Clicking one acts at once, while the mouse button is still down, as in
 * Inventory Tweaks; the sort's clicks go past Kirmod's click hooks, so Drag Click doesn't take them.
 */
public class KirInvTweaksButton extends GuiButton
{
    static final int SETTINGS = 0;
    static final int SORT_DEFAULT = 1;
    static final int SORT_COLUMNS = 2;
    static final int SORT_ROWS = 3;

    private static final long TOOLTIP_DELAY = 800L;

    private final int kind;
    private final String tooltip;
    private long hoverStart;

    public KirInvTweaksButton(int id, int x, int y, int kind, String tooltip)
    {
        super(id, x, y, 10, 10, kind == SETTINGS ? "..." : "");
        this.kind = kind;
        this.tooltip = tooltip;
    }

    public void drawButton(Minecraft mc, int mouseX, int mouseY)
    {
        if (!this.drawButton)
        {
            return;
        }

        boolean over = mouseX >= this.xPosition && mouseY >= this.yPosition && mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;
        int hover = this.getHoverState(over);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.xPosition;
        int y = this.yPosition;
        int w = this.width;
        int h = this.height;

        if (hasCustomTexture(mc))
        {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/gui/button10px.png"));
            this.drawTexturedModalRect(x, y, (hover - 1) * 10, 0, w, h);
        }
        else
        {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, mc.renderEngine.getTexture("/gui/gui.png"));
            this.drawTexturedModalRect(x, y, 1, 46 + hover * 20 + 1, w / 2, h / 2);
            this.drawTexturedModalRect(x, y + h / 2, 1, 46 + hover * 20 + 20 - h / 2 - 1, w / 2, h / 2);
            this.drawTexturedModalRect(x + w / 2, y, 200 - w / 2 - 1, 46 + hover * 20 + 1, w / 2, h / 2);
            this.drawTexturedModalRect(x + w / 2, y + h / 2, 200 - w / 2 - 1, 46 + hover * 20 + 19 - h / 2, w / 2, h / 2);
        }

        int color = !this.enabled ? 0xFFA0A0A0 : (over ? 0xFFFFFFA0 : 0xFFE0E0E0);

        switch (this.kind)
        {
            case SETTINGS:
                this.drawCenteredString(mc.fontRenderer, "...", x + 5, y - 1, color);
                break;

            case SORT_ROWS:
                drawRect(x + 3, y + 3, x + w - 3, y + 4, color);
                drawRect(x + 3, y + 6, x + w - 3, y + 7, color);
                break;

            case SORT_COLUMNS:
                drawRect(x + 3, y + 3, x + 4, y + h - 3, color);
                drawRect(x + 6, y + 3, x + 7, y + h - 3, color);
                break;

            default:
                drawRect(x + 3, y + 3, x + w - 3, y + 4, color);
                drawRect(x + 5, y + 4, x + 6, y + 5, color);
                drawRect(x + 4, y + 5, x + 5, y + 6, color);
                drawRect(x + 3, y + 6, x + w - 3, y + 7, color);
        }

        if (!over)
        {
            this.hoverStart = 0L;
            return;
        }

        long now = System.currentTimeMillis();

        if (this.hoverStart == 0L)
        {
            this.hoverStart = now;
        }

        if (now - this.hoverStart > TOOLTIP_DELAY && this.tooltip != null)
        {
            int width = mc.fontRenderer.getStringWidth(this.tooltip);
            int tx = mouseX + 12;
            int ty = mouseY - 11;

            if (mc.currentScreen != null && tx + width > mc.currentScreen.width)
            {
                tx = mc.currentScreen.width - width;
            }

            GL11.glPushMatrix();
            GL11.glTranslatef(0.0F, 0.0F, 300.0F);
            this.drawGradientRect(tx - 3, ty - 3, tx + width + 3, ty + 11, 0xC0000000, 0xC0000000);
            mc.fontRenderer.drawStringWithShadow(this.tooltip, tx, ty, 0xFFFFFF);
            GL11.glPopMatrix();
        }
    }

    private static boolean hasCustomTexture(Minecraft mc)
    {
        try
        {
            return mc.texturePackList.getSelectedTexturePack().getResourceAsStream("/gui/button10px.png") != null;
        }
        catch (Throwable e)
        {
            return false;
        }
    }

    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY)
    {
        if (!super.mousePressed(mc, mouseX, mouseY))
        {
            return false;
        }

        switch (this.kind)
        {
            case SETTINGS:
                KirInvTweaks.openSettings(mc);
                break;

            case SORT_DEFAULT:
                KirInvTweaks.sortChest(mc, KirInvTweaksSorter.ALGORITHM_DEFAULT);
                break;

            case SORT_COLUMNS:
                KirInvTweaks.sortChest(mc, KirInvTweaksSorter.ALGORITHM_VERTICAL);
                break;

            case SORT_ROWS:
                KirInvTweaks.sortChest(mc, KirInvTweaksSorter.ALGORITHM_HORIZONTAL);
                break;
        }

        return true;
    }
}
