package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Rubies: "On" turns emeralds into rubies, client side only. The emerald item shows the unused ruby icon
 * vanilla has kept since 1.3 (textures/items/ruby.png in 1.5) and is called "Ruby"; the block of emerald gets
 * a red tile (kirmod/ruby/ruby_block.png, made by tools/convert_ruby_blocks.py) and is called "Ruby Block";
 * emerald ore becomes Ruby Ore (kirmod/ruby/ruby_ore.png, or ruby_ore_outline.png with Ore Outlines on).
 * With Legacy Storage Blocks on too, the block's Legacy tiles turn red as well.
 *
 * Nothing in the world or the save changes: the item keeps its id, so trading and recipes are untouched.
 *
 * Minecraft 1.7.10's copy: the three images are drawn into vanilla's own icons (emerald, emerald_block,
 * emerald_ore) by KirIconOverride, so no block or item is swapped. The names are written into StringTranslate's
 * table, and again after a language or resource pack change refills it.
 */
public class KirModuleRubies extends KirModule
{
    private static final String[] VALUES = new String[] {"Off", "On"};

    public static final String TEXTURE_DIR = KirModuleChests.TEXTURE_DIR + "ruby/";

    private static final String ITEM_KEY = "item.emerald.name";
    private static final String BLOCK_KEY = "tile.blockEmerald.name";
    private static final String ITEM_NAME = "Ruby";
    private static final String BLOCK_NAME = "Ruby Block";
    private static final String ORE_KEY = "tile.oreEmerald.name";
    private static final String ORE_NAME = "Ruby Ore";


    private boolean available = false;

    /** The translation table the names were last written into, and what was there before. */
    private String oldItemName;
    private String oldBlockName;
    private String oldOreName;
    private Field tableField;

    /** StringTranslate.instance: getInstance is package-private from 1.7. */
    private Field instanceField;

    public KirModuleRubies()
    {
        super("rubies", "Rubies", "Rubies", 0, "rubies", "ruby");
    }

    public String getCategory()
    {
        return CATEGORY_VISUALS;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Turns emeralds into rubies: the ruby icon hidden in vanilla's textures, a red Ruby Block and Ruby Ore. Only the look and the names change; trading and recipes work as before.",
            describeValue("Off", "emeralds and blocks of emerald as normal."),
            describeValue("On", "\"Ruby\" items, \"Ruby Block\" blocks and red Ruby Ore (outlined too with Ore Outlines on).")
        };
    }

    public String[] getValueNames()
    {
        return VALUES;
    }

    public boolean isAvailable()
    {
        return this.available;
    }

    /** True while emeralds are shown as rubies. */
    public boolean showRubies()
    {
        return this.getValue() == 1 && this.available && this.enabled;
    }

    protected void onValueChanged()
    {
        KirUtil.reloadRenderers();
    }

    public void install()
    {
        this.tableField = KirUtil.findField(StringTranslate.class, "languageList");
        this.instanceField = KirUtil.findField(StringTranslate.class, "instance");
        this.available = true;
    }

    /** The icons follow showRubies by themselves (KirIconOverride); the names are kept up here. */
    public void update(Minecraft mc)
    {
        if (this.available)
        {
            this.updateNames(this.showRubies());
        }
    }

    /**
     * Writes the ruby names into the translation table, or puts the old ones back. From 1.6 the game refills the same
     * table when the language or the resource pack changes, so ours are written again whenever they are gone.
     */
    private void updateNames(boolean rubies)
    {
        if (this.tableField == null || this.instanceField == null)
        {
            return;
        }

        Map var2;
        Object var5;

        try
        {
            var5 = this.instanceField.get((Object)null);
            var2 = (Map)this.tableField.get(var5);
        }
        catch (Exception var4)
        {
            KirUtil.log("Could not rename emeralds", var4);
            this.tableField = null;
            return;
        }

        if (var2 == null)
        {
            return;
        }

        synchronized (var5)
        {
            boolean var3 = var2.get(ITEM_KEY) == ITEM_NAME;

            if (rubies && !var3)
            {
                this.oldItemName = (String)var2.get(ITEM_KEY);
                this.oldBlockName = (String)var2.get(BLOCK_KEY);
                this.oldOreName = (String)var2.get(ORE_KEY);
                var2.put(ITEM_KEY, ITEM_NAME);
                var2.put(BLOCK_KEY, BLOCK_NAME);
                var2.put(ORE_KEY, ORE_NAME);
            }
            else if (!rubies && var3)
            {
                restore(var2, ITEM_KEY, this.oldItemName);
                restore(var2, BLOCK_KEY, this.oldBlockName);
                restore(var2, ORE_KEY, this.oldOreName);
            }
        }
    }

    private static void restore(Map table, String key, String value)
    {
        if (value == null)
        {
            table.remove(key);
        }
        else
        {
            table.put(key, value);
        }
    }
}
