package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Mob Health: a mob's health as part of its name tag, as a row of hearts, a number, or both. These old versions give
 * zero feedback on mob HP.
 *
 * With Mob Nametags on every mob's tag has it. Without, the mob at the crosshair (mc.objectMouseOver) gets a tag with
 * it. KirMobNametagRenderer draws them in the world, called from KirRenderGlobal.
 */
public class KirModuleMobHealth extends KirModule
{
    public static final int OFF = 0;
    public static final int HEARTS = 1;
    public static final int NUMBER = 2;
    public static final int BOTH = 3;

    private static final String[] VALUES = new String[] {"Off", "Hearts", "Number", "Both"};

    /** How long the health stays after the player looks away, in milliseconds. */
    private static final long SHOW_TIME = 2000L;

    private EntityLiving target;
    private long targetTime;

    public KirModuleMobHealth()
    {
        super("mobHealth", "Mob Health", "Mob Health", 0, "mobhealth");
    }

    public String getCategory()
    {
        return KirModule.CATEGORY_INTERFACE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Shows the health of mobs on their name tags: of every mob with Mob Nametags on, otherwise of the one you look at.",
            describeValue("Off", "no mob health display."),
            describeValue("Hearts", "a row of hearts under its name."),
            describeValue("Number", "its health as a number under its name."),
            describeValue("Both", "a number and a row of hearts.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return KirRenderGlobal.isAvailable();
    }

    public boolean isActive()
    {
        return this.isEnabled() && this.isAvailable() && this.getValue() != OFF;
    }

    public boolean showsHearts()
    {
        return this.getValue() == HEARTS || this.getValue() == BOTH;
    }

    public boolean showsNumber()
    {
        return this.getValue() == NUMBER || this.getValue() == BOTH;
    }

    public void update(Minecraft mc)
    {
        if (!this.isActive() || mc.thePlayer == null || mc.theWorld == null)
        {
            this.target = null;
            return;
        }

        KirRenderGlobal.install(mc);
        Entity var2 = KirCompat.pointedEntity(mc);

        if (var2 instanceof EntityLiving)
        {
            this.target = (EntityLiving)var2;
            this.targetTime = System.currentTimeMillis();
        }
        else if (System.currentTimeMillis() - this.targetTime >= SHOW_TIME)
        {
            this.target = null;
        }
    }

    /** The mob to show the health of (looked at within the last 2 seconds), or null. */
    public EntityLiving getTarget()
    {
        return this.isActive() ? this.target : null;
    }
}
