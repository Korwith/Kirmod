package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Mob Health Display: shows the health of the mob the player is looking at, drawn on the HUD as a bar,
 * a number, or both. These old versions give zero feedback on mob HP.
 *
 * Uses mc.objectMouseOver to find the entity at the crosshair, then renders its health during the HUD
 * overlay pass in KirHud.
 */
public class KirModuleMobHealth extends KirModule
{
    public static final int OFF = 0;
    public static final int BAR = 1;
    public static final int NUMBER = 2;
    public static final int BOTH = 3;

    private static final String[] VALUES = new String[] {"Off", "Bar", "Number", "Both"};

    private float targetHealth;
    private float targetMaxHealth;
    private String targetName;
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
            "Shows the health of the mob you are looking at on the HUD.",
            describeValue("Off", "no mob health display."),
            describeValue("Bar", "a health bar above the crosshair."),
            describeValue("Number", "health as a number above the crosshair."),
            describeValue("Both", "a health bar and a number.")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public void update(Minecraft mc)
    {
        if (this.getValue() == OFF || mc.thePlayer == null || mc.theWorld == null)
        {
            return;
        }

        Entity var2 = KirCompat.pointedEntity(mc);

        if (var2 instanceof EntityLiving)
        {
            EntityLiving var3 = (EntityLiving)var2;
            this.targetHealth = KirCompat.entityHealth(var3);
            this.targetMaxHealth = KirCompat.entityMaxHealth(var3);
            String var4 = KirCompat.entityCustomName(var3);
            this.targetName = var4 != null && var4.length() > 0 ? var4 : KirCompat.translate("entity." + EntityList.getEntityString(var3) + ".name");
            this.targetTime = System.currentTimeMillis();
        }
    }

    /** Whether there is a mob to display (looked at within the last 2 seconds). */
    public boolean hasTarget()
    {
        return this.getValue() != OFF && System.currentTimeMillis() - this.targetTime < 2000L;
    }

    public float getTargetHealth()
    {
        return this.targetHealth;
    }

    public float getTargetMaxHealth()
    {
        return this.targetMaxHealth;
    }

    public String getTargetName()
    {
        return this.targetName;
    }
}
