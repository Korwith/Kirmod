//#if MC >= 1.5
package net.minecraft.src;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
//#if MC < 1.6
import java.util.Properties;
//#endif
//#if MC >= 1.6
import java.util.Map;
//#endif

/**
 * Rubies: "On" turns emeralds into rubies, client side only. The emerald item shows the unused ruby icon
 * vanilla has kept since 1.3 (textures/items/ruby.png in 1.5) and is called "Ruby"; the block of emerald gets
 * a red tile (kirmod/ruby/ruby_block.png, made by tools/convert_ruby_blocks.py) and is called "Ruby Block";
 * emerald ore becomes Ruby Ore (kirmod/ruby/ruby_ore.png, or ruby_ore_outline.png with Ore Outlines on).
 * With Legacy Storage Blocks on too, the block's Legacy tiles turn red as well.
 *
 * Nothing in the world or the save changes: the item keeps its id, so trading and recipes are untouched.
 *
 * From 1.5 (layers/atlas-textures has the one before): the three images are drawn into vanilla's own icons (emerald,
 * blockEmerald and oreEmerald in 1.5; emerald_block and emerald_ore from 1.6) by KirIconOverride, so no block or item
 * is swapped. The names are written into StringTranslate's table, and again after a language change replaces the
 * table (from 1.6, after a language or resource pack change refills it).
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
//#if MC < 1.6
    private Properties namedTable;
//#endif
    private String oldItemName;
    private String oldBlockName;
    private String oldOreName;
    private Field tableField;
//#if MC >= 1.7

    /** StringTranslate.instance: getInstance is package-private from 1.7. */
    private Field instanceField;
//#endif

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
//#if MC < 1.6
        this.tableField = KirUtil.findField(StringTranslate.class, "translateTable");
//#else
        this.tableField = KirUtil.findField(StringTranslate.class, "languageList");
//#endif
//#if MC >= 1.7
        this.instanceField = KirUtil.findField(StringTranslate.class, "instance");
//#endif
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

//#if MC < 1.6
    /** Writes the ruby names into the current translation table, or puts the old ones back. */
//#else
    /**
     * Writes the ruby names into the translation table, or puts the old ones back. From 1.6 the game refills the same
     * table when the language or the resource pack changes, so ours are written again whenever they are gone.
     */
//#endif
    private void updateNames(boolean rubies)
    {
//#if MC < 1.7
        if (this.tableField == null)
//#else
        if (this.tableField == null || this.instanceField == null)
//#endif
        {
            return;
        }

//#if MC < 1.6
        Properties var2;
//#else
        Map var2;
//#endif
//#if MC >= 1.7
        Object var5;
//#endif

        try
        {
//#if MC < 1.6
            var2 = (Properties)this.tableField.get(StringTranslate.getInstance());
//#elif MC < 1.7
            var2 = (Map)this.tableField.get(StringTranslate.getInstance());
//#else
            var5 = this.instanceField.get((Object)null);
            var2 = (Map)this.tableField.get(var5);
//#endif
        }
        catch (Exception var4)
        {
            KirUtil.log("Could not rename emeralds", var4);
            this.tableField = null;
            return;
        }

//#if MC < 1.6
        if (var2 != this.namedTable)
//#else
        if (var2 == null)
//#endif
        {
//#if MC < 1.6
            // A new language: nothing of ours is in it.
            this.namedTable = null;
//#else
            return;
//#endif
        }

//#if MC < 1.6
        if (rubies && this.namedTable == null && var2 != null)
//#elif MC < 1.7
        synchronized (StringTranslate.getInstance())
//#else
        synchronized (var5)
//#endif
        {
//#if MC < 1.6
            this.oldItemName = var2.getProperty(ITEM_KEY);
            this.oldBlockName = var2.getProperty(BLOCK_KEY);
            this.oldOreName = var2.getProperty(ORE_KEY);
            var2.setProperty(ITEM_KEY, ITEM_NAME);
            var2.setProperty(BLOCK_KEY, BLOCK_NAME);
            var2.setProperty(ORE_KEY, ORE_NAME);
            this.namedTable = var2;
        }
        else if (!rubies && this.namedTable != null)
        {
            restore(var2, ITEM_KEY, this.oldItemName);
            restore(var2, BLOCK_KEY, this.oldBlockName);
            restore(var2, ORE_KEY, this.oldOreName);
            this.namedTable = null;
//#else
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
//#endif
        }
    }

//#if MC < 1.6
    private static void restore(Properties table, String key, String value)
//#else
    private static void restore(Map table, String key, String value)
//#endif
    {
        if (value == null)
        {
            table.remove(key);
        }
        else
        {
//#if MC < 1.6
            table.setProperty(key, value);
//#else
            table.put(key, value);
//#endif
        }
    }
}
//#endif
