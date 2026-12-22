package net.minecraft.src;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * A card in Kirmod's Plugins tab (1.41) for one of the plugins made for Kirmod: its icon, name and what it adds, and
 * buttons that open its GitHub page and, once it is published there, its Modrinth page in the browser. Whether the
 * Modrinth page exists is asked of Modrinth's API once per game, in the background, the first time the tab shows.
 */
final class KirPluginAd
{
    static final KirPluginAd EXTRAS = new KirPluginAd("Kirmod Extras", "Gameplay extras: Item Magnet, Fullbright, Freecam, Minecart Speed, Mining Delay, Crop and Furnace Catch-Up, the Recipe Book and HUD tweaks like HUD Bars and Heart Color.", 266, "https://github.com/Korwith/Kirmod-Extras", "kirmod-extras");
    static final KirPluginAd STORAGE_SPACES = new KirPluginAd("Storage Spaces", "Name the areas of your world that hold chests and see what is in them, added up per area and over all of them.", 54, "https://github.com/Korwith/Storage-Spaces", "storage-spaces");

    /** Every card, in the order the tab lists them. */
    static final List ALL;

    static
    {
        ArrayList var0 = new ArrayList();
        var0.add(EXTRAS);
        var0.add(STORAGE_SPACES);
        ALL = Collections.unmodifiableList(var0);
    }

    private static final int UNKNOWN = 0;
    private static final int CHECKING = 1;
    private static final int AVAILABLE = 2;
    private static final int MISSING = 3;

    final String name;
    final String description;
    final String githubUrl;
    private final String modrinthSlug;
    private final int iconItemId;
    private ItemStack icon;
    private volatile int modrinthState = UNKNOWN;

    private KirPluginAd(String name, String description, int iconItemId, String githubUrl, String modrinthSlug)
    {
        this.name = name;
        this.description = description;
        this.iconItemId = iconItemId;
        this.githubUrl = githubUrl;
        this.modrinthSlug = modrinthSlug;
    }

    String getModrinthUrl()
    {
        return "https://modrinth.com/mod/" + this.modrinthSlug;
    }

    /** Whether the plugin is registered with Kirmod in this game (switched on or not). */
    boolean isInstalled()
    {
        Iterator var1 = mod_Kirmod.getPlugins().iterator();

        while (var1.hasNext())
        {
            if (this.name.equals(((KirPlugin)var1.next()).getName()))
            {
                return true;
            }
        }

        return false;
    }

    ItemStack getIcon()
    {
        if (this.icon == null && this.iconItemId >= 0 && this.iconItemId < KirCompat.ITEM_IDS && KirCompat.item(this.iconItemId) != null)
        {
            this.icon = KirCompat.stack(this.iconItemId, 1, 0);
        }

        return this.icon;
    }

    /** Whether Modrinth has the plugin's page: false until the check (checkModrinth) says it does. */
    boolean hasModrinth()
    {
        return this.modrinthState == AVAILABLE;
    }

    /** Asks Modrinth's API whether the plugin's project is public, on a background thread, once per game. */
    void checkModrinth()
    {
        if (this.modrinthState != UNKNOWN)
        {
            return;
        }

        this.modrinthState = CHECKING;
        Thread var1 = new Thread("Kirmod Modrinth check (" + this.name + ")")
        {
            public void run()
            {
                KirPluginAd.this.modrinthState = KirPluginAd.this.askModrinth() ? AVAILABLE : MISSING;
            }
        };
        var1.setDaemon(true);
        var1.start();
    }

    private boolean askModrinth()
    {
        try
        {
            HttpURLConnection var1 = (HttpURLConnection)(new URL("https://api.modrinth.com/v2/project/" + this.modrinthSlug)).openConnection();

            try
            {
                var1.setConnectTimeout(8000);
                var1.setReadTimeout(8000);
                var1.setRequestProperty("User-Agent", "Korwith/Kirmod/" + mod_Kirmod.KIRMOD_VERSION);
                var1.setRequestProperty("Accept", "application/json");
                return var1.getResponseCode() == 200;
            }
            finally
            {
                var1.disconnect();
            }
        }
        catch (Throwable var5)
        {
            KirUtil.log("Could not ask Modrinth about " + this.name + ": " + var5, (Throwable)null);
            return false;
        }
    }

    /** Starts the checks of every card. */
    static void checkAll()
    {
        for (int var0 = 0; var0 < ALL.size(); ++var0)
        {
            ((KirPluginAd)ALL.get(var0)).checkModrinth();
        }
    }
}
