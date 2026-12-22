package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Mob Health Display: shows the health of the mob the player is looking at, over its head like a name tag, as a bar,
 * a number, or both. These old versions give zero feedback on mob HP.
 *
 * Uses mc.objectMouseOver to find the entity at the crosshair; KirMobNametagRenderer draws its name and health in the
 * world, called from KirRenderGlobal.
 */
public class KirModuleMobHealth extends KirModule
{
    public static final int OFF = 0;
    public static final int BAR = 1;
    public static final int NUMBER = 2;
    public static final int BOTH = 3;

    private static final String[] VALUES = new String[] {"Off", "Bar", "Number", "Both"};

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
            "Shows the health of the mob you are looking at, above its head.",
            describeValue("Off", "no mob health display."),
            describeValue("Bar", "its name and a health bar."),
            describeValue("Number", "its name and its health as a number."),
            describeValue("Both", "its name, a health bar and a number.")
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
