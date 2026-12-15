//#if MC >= b1.0
package net.minecraft.src;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Inventory Tweaks' item tree (config/InvTweaksTree.txt): categories of items, nested, each item with an id,
 * an optional damage value and its place in the tree's order. Sorting rules name a category or an item, and
 * items sort in tree order. Ported from Inventory Tweaks 1.43b by Jimeo Wan (MIT licence, see
 * KirInvTweaks), file format unchanged.
 */
public class KirInvTweaksTree
{
    /** The tree version Inventory Tweaks 1.43b writes; an older file is replaced by the default one. */
    public static final String TREE_VERSION = "1.3.0";

    private final Map categories = new HashMap();
    private final Map itemsById = new HashMap(500);
    private final Map itemsByName = new HashMap(500);
    private String rootCategory;

    /** Whether keyword (an item or a category) covers any of items, one item's entries. */
    public boolean matches(List items, String keyword)
    {
        if (items == null)
        {
            return false;
        }

        for (int i = 0; i < items.size(); ++i)
        {
            if (((Item)items.get(i)).name.equals(keyword))
            {
                return true;
            }
        }

        Category category = this.getCategory(keyword);

        if (category != null)
        {
            for (int i = 0; i < items.size(); ++i)
            {
                if (category.contains((Item)items.get(i)))
                {
                    return true;
                }
            }
        }

        return keyword.equals(this.rootCategory);
    }

    public int getKeywordDepth(String keyword)
    {
        Category root = this.getRootCategory();
        return root == null ? 0 : root.findKeywordDepth(keyword);
    }

    public int getKeywordOrder(String keyword)
    {
        List items = this.getItems(keyword);

        if (items != null && !items.isEmpty())
        {
            return ((Item)items.get(0)).order;
        }

        Category root = this.getRootCategory();
        return root == null ? -1 : root.findCategoryOrder(keyword);
    }

    public boolean isKeywordValid(String keyword)
    {
        return this.itemsByName.containsKey(keyword) || this.getCategory(keyword) != null;
    }

    public Category getRootCategory()
    {
        return (Category)this.categories.get(this.rootCategory);
    }

    public Category getCategory(String keyword)
    {
        return (Category)this.categories.get(keyword);
    }

    public boolean isItemUnknown(int id, int damage)
    {
        return this.itemsById.get(Integer.valueOf(id)) == null;
    }

    /**
     * The tree's entries for an item. An item the tree doesn't know is added under the root as "ID-DAMAGE"
     * and "ID", after every known item, so it sorts last but stays with its own kind.
     */
    public List getItems(int id, int damage)
    {
        List items = (List)this.itemsById.get(Integer.valueOf(id));
        ArrayList filtered = new ArrayList();

        if (items != null)
        {
            for (int i = 0; i < items.size(); ++i)
            {
                Item item = (Item)items.get(i);

                if (item.damage == -1 || item.damage == damage)
                {
                    filtered.add(item);
                }
            }
        }

        if (filtered.isEmpty() && this.getRootCategory() != null)
        {
            Item exact = new Item(id + "-" + damage, id, damage, 5000 + id * 16 + damage);
            Item any = new Item(Integer.toString(id), id, -1, 5000 + id * 16);
            this.addItem(this.rootCategory, exact);
            this.addItem(this.rootCategory, any);
            filtered.add(exact);
            filtered.add(any);
        }

        return filtered;
    }

    public List getItems(String name)
    {
        return (List)this.itemsByName.get(name);
    }

    void setRootCategory(Category category)
    {
        this.rootCategory = category.name;
        this.categories.put(this.rootCategory, category);
    }

    void addCategory(String parent, Category category)
    {
        ((Category)this.categories.get(parent.toLowerCase())).subCategories.add(category);
        this.categories.put(category.name, category);
    }

    void addItem(String parent, Item item)
    {
        ((Category)this.categories.get(parent.toLowerCase())).addItem(item);
        addTo(this.itemsByName, item.name, item);
        addTo(this.itemsById, Integer.valueOf(item.id), item);
    }

    private static void addTo(Map map, Object key, Item item)
    {
        List list = (List)map.get(key);

        if (list == null)
        {
            list = new ArrayList();
            map.put(key, list);
        }

        list.add(item);
    }

    /** One item entry: a name (the rules' keyword), id, damage (-1 for any) and its order in the tree. */
    public static class Item
    {
        public final String name;
        public final int id;
        public final int damage;
        public final int order;

        Item(String name, int id, int damage, int order)
        {
            this.name = name;
            this.id = id;
            this.damage = damage;
            this.order = order;
        }

        /** Inventory Tweaks' matching: same id, and same damage unless this one takes any (-1). Not symmetric. */
        public boolean equals(Object o)
        {
            if (!(o instanceof Item))
            {
                return false;
            }

            Item other = (Item)o;
            return this.id == other.id && (this.damage == -1 || this.damage == other.damage);
        }

        public String toString()
        {
            return this.name;
        }
    }

    /** A category: its items (by id) and subcategories. */
    public static class Category
    {
        public final String name;
        private final Map items = new HashMap();
        private final List itemNames = new ArrayList();
        final List subCategories = new ArrayList();
        private int order = -1;

        Category(String name)
        {
            this.name = name.toLowerCase();
        }

        public boolean contains(Item item)
        {
            List stored = (List)this.items.get(Integer.valueOf(item.id));

            if (stored != null)
            {
                for (int i = 0; i < stored.size(); ++i)
                {
                    if (stored.get(i).equals(item))
                    {
                        return true;
                    }
                }
            }

            for (int i = 0; i < this.subCategories.size(); ++i)
            {
                if (((Category)this.subCategories.get(i)).contains(item))
                {
                    return true;
                }
            }

            return false;
        }

        void addItem(Item item)
        {
            addTo(this.items, Integer.valueOf(item.id), item);
            this.itemNames.add(item.name);

            if (this.order == -1 || this.order > item.order)
            {
                this.order = item.order;
            }
        }

        int getCategoryOrder()
        {
            if (this.order != -1)
            {
                return this.order;
            }

            for (int i = 0; i < this.subCategories.size(); ++i)
            {
                int order = ((Category)this.subCategories.get(i)).getCategoryOrder();

                if (order != -1)
                {
                    return order;
                }
            }

            return -1;
        }

        int findCategoryOrder(String keyword)
        {
            if (keyword.equals(this.name))
            {
                return this.getCategoryOrder();
            }

            for (int i = 0; i < this.subCategories.size(); ++i)
            {
                int result = ((Category)this.subCategories.get(i)).findCategoryOrder(keyword);

                if (result != -1)
                {
                    return result;
                }
            }

            return -1;
        }

        int findKeywordDepth(String keyword)
        {
            if (this.name.equals(keyword))
            {
                return 0;
            }

            if (this.itemNames.contains(keyword))
            {
                return 1;
            }

            for (int i = 0; i < this.subCategories.size(); ++i)
            {
                int result = ((Category)this.subCategories.get(i)).findKeywordDepth(keyword);

                if (result != -1)
                {
                    return result + 1;
                }
            }

            return -1;
        }

        public String toString()
        {
            return this.name;
        }
    }

    /* ------------------------------------------------------------------ Loading */

    /** Reads a tree file (InvTweaksTree.txt's XML). */
    public static KirInvTweaksTree load(File file) throws Exception
    {
        Loader loader = new Loader();
        SAXParserFactory.newInstance().newSAXParser().parse(file, loader);

        if (loader.tree.getRootCategory() == null)
        {
            throw new IllegalArgumentException("the tree has no root category");
        }

        return loader.tree;
    }

    /** The treeVersion attribute of a tree file, or null. */
    public static String readVersion(File file) throws Exception
    {
        Loader loader = new Loader();
        SAXParserFactory.newInstance().newSAXParser().parse(file, loader);
        return loader.version;
    }

    private static class Loader extends DefaultHandler
    {
        final KirInvTweaksTree tree = new KirInvTweaksTree();
        String version;
        private int itemOrder;
        private final LinkedList stack = new LinkedList();

        public void startElement(String uri, String localName, String name, Attributes attributes)
        {
            String rangeMin = attributes.getValue("min");
            String rangeDMin = attributes.getValue("dmin");

            if (attributes.getLength() != 0 && this.version != null && rangeMin == null && rangeDMin == null)
            {
                if (attributes.getValue("id") != null && !this.stack.isEmpty())
                {
                    int id = Integer.parseInt(attributes.getValue("id"));
                    int damage = attributes.getValue("damage") != null ? Integer.parseInt(attributes.getValue("damage")) : -1;
                    this.tree.addItem((String)this.stack.getLast(), new Item(name.toLowerCase(), id, damage, this.itemOrder++));
                }

                return;
            }

            if (this.version == null)
            {
                this.version = attributes.getValue("treeVersion");
            }

            if (this.stack.isEmpty())
            {
                this.tree.setRootCategory(new Category(name));
            }
            else
            {
                this.tree.addCategory((String)this.stack.getLast(), new Category(name));
            }

            if (rangeMin != null)
            {
                int max = Integer.parseInt(attributes.getValue("max"));

                for (int id = Integer.parseInt(rangeMin); id <= max; ++id)
                {
                    this.tree.addItem(name, new Item((name + id).toLowerCase(), id, -1, this.itemOrder++));
                }
            }
            else if (rangeDMin != null)
            {
                int id = Integer.parseInt(attributes.getValue("id"));
                int max = Integer.parseInt(attributes.getValue("dmax"));

                for (int damage = Integer.parseInt(rangeDMin); damage <= max; ++damage)
                {
                    this.tree.addItem(name, new Item((name + id + "-" + damage).toLowerCase(), id, damage, this.itemOrder++));
                }
            }

            this.stack.add(name);
        }

        public void endElement(String uri, String localName, String name)
        {
            if (!this.stack.isEmpty() && name.equals(this.stack.getLast()))
            {
                this.stack.removeLast();
            }
        }
    }
}
//#endif
