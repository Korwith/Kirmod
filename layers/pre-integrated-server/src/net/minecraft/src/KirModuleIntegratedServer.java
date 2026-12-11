package net.minecraft.src;

import net.minecraft.client.Minecraft;

/**
 * Integrated Server (copy for the versions before 1.3): Minecraft before 1.3 has no integrated server, so the setting
 * has nothing to do and shows as unavailable. Singleplayer already runs on the client's own thread, in one world,
 * which is what the setting's Off imitates from 1.3 on. Kept so its key stays in Kirmod.cfg and the sidebar has a
 * status to show.
 */
public class KirModuleIntegratedServer extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public KirModuleIntegratedServer()
    {
        super("integratedServer", "Integrated Server (Experimental)", "Int. Server (Exp.)", 1, "integratedserver");
        this.unavailableBecause("Minecraft " + KirEdition.MC_VERSION + " has no integrated server (it came with 1.3): singleplayer already runs on the client, so this is off.");
    }

    public String getCategory()
    {
        return CATEGORY_OTHER;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "From Minecraft 1.3, whether singleplayer worlds run on the integrated server or on the client itself.",
            "§eMinecraft " + KirEdition.MC_VERSION + " has no integrated server: singleplayer already runs on the client, so this is off."
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    /** Never: there is no integrated server. */
    public boolean isOnline(Minecraft mc)
    {
        return false;
    }

    /** The sidebar's status lines (colour codes included): Online/Offline, then two details. */
    public String[] getStatusLines(Minecraft mc)
    {
        return new String[] {"Offline", mc.theWorld == null ? "§7Not running" : (KirCompat.isRemote(mc.theWorld) ? "§7Remote server" : "§7Local world"), "§7No integrated server before 1.3"};
    }
}
