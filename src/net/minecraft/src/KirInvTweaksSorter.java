//#if MC >= b1.0
package net.minecraft.src;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Sorts one section of the open container: the player's inventory by the rules file (ALGORITHM_INVENTORY),
 * or a chest plainly, in columns or in rows (the chest buttons and middle-click). Ported from Inventory
 * Tweaks 1.43b (InvTweaksHandlerSorting, MIT licence); the algorithm is unchanged.
 */
public class KirInvTweaksSorter
{
    public static final int ALGORITHM_DEFAULT = 0;
    public static final int ALGORITHM_VERTICAL = 1;
    public static final int ALGORITHM_HORIZONTAL = 2;
    public static final int ALGORITHM_INVENTORY = 3;

    private static final int MAX_CONTAINER_SIZE = 999;
    private static final int[] NO_LOCKS = new int[MAX_CONTAINER_SIZE];
    private static final boolean[] NO_FROZEN = new boolean[MAX_CONTAINER_SIZE];

    private final Minecraft mc;
    private final KirInvTweaksContainer container;
    private final int section;
    private final int size;
    private final int algorithm;
    private final boolean sortArmorParts;
    private final KirInvTweaksTree tree;
    private List rules;
    private final int[] rulePriority;
    private final int[] keywordOrder;
    private final int[] lockPriorities;
    private final boolean[] frozenSlots;

    public KirInvTweaksSorter(Minecraft mc, KirInvTweaksConfig config, int section, int algorithm, int rowSize, boolean autoEquipArmor)
    {
        this.mc = mc;
        this.container = new KirInvTweaksContainer(mc);

        if (!this.container.hasSection(section))
        {
            throw new IllegalStateException("this screen has no such section");
        }

        this.section = section;
        this.size = this.container.getSize(section);
        this.sortArmorParts = autoEquipArmor && !KirCompat.isCreativeScreen(mc.currentScreen);
        this.rules = config.getRules();
        this.tree = config.getTree();

        if (section == KirInvTweaksContainer.INVENTORY)
        {
            this.lockPriorities = config.getLockPriorities();
            this.frozenSlots = config.getFrozenSlots();
            this.algorithm = ALGORITHM_INVENTORY;
        }
        else
        {
            this.lockPriorities = NO_LOCKS;
            this.frozenSlots = NO_FROZEN;
            this.algorithm = algorithm;

            if (algorithm != ALGORITHM_DEFAULT && rowSize > 0 && this.size >= rowSize)
            {
                this.computeLineSortingRules(rowSize, algorithm == ALGORITHM_HORIZONTAL);
            }
        }

        this.rulePriority = new int[this.size];
        this.keywordOrder = new int[this.size];

        for (int i = 0; i < this.size; ++i)
        {
            this.rulePriority[i] = -1;
            ItemStack stack = this.stack(i);
            this.keywordOrder[i] = stack != null ? this.getItemOrder(stack) : -1;
        }
    }

    private ItemStack stack(int index)
    {
        return this.container.getItemStack(this.section, index);
    }

    private boolean moveStack(int from, int to)
    {
        return this.container.move(this.section, from, this.section, to);
    }

    public void sort()
    {
        if (this.container.getHeldStack() != null)
        {
            int empty = this.container.getFirstEmptyIndex(KirInvTweaksContainer.INVENTORY);

            if (empty == -1)
            {
                return;
            }

            this.container.putHoldItemDown(KirInvTweaksContainer.INVENTORY, empty);
        }

        if (this.algorithm != ALGORITHM_DEFAULT)
        {
            if (this.algorithm == ALGORITHM_INVENTORY)
            {
                this.emptyCraftingGrid();
                this.mergeAndEquip();
            }

            // Applying the rules.
            for (Iterator it = this.rules.iterator(); it.hasNext();)
            {
                KirInvTweaksRule rule = (KirInvTweaksRule)it.next();
                int priority = rule.getPriority();

                for (int i = 0; i < this.size; ++i)
                {
                    ItemStack from = this.stack(i);

                    if (!this.hasToBeMoved(i) || this.lockPriorities[i] >= priority)
                    {
                        continue;
                    }

                    List items = this.tree.getItems(KirCompat.itemId(from), from.getItemDamage());

                    if (!this.tree.matches(items, rule.getKeyword()))
                    {
                        continue;
                    }

                    int[] preferred = rule.getPreferredSlots();
                    int current = i;

                    for (int j = 0; j < preferred.length; ++j)
                    {
                        int k = preferred[j];

                        if (k >= this.size)
                        {
                            continue;
                        }

                        int result = this.move(current, k, priority);

                        if (result != -1)
                        {
                            if (result == k)
                            {
                                break;
                            }

                            // A stack was swapped out to result; keep placing it if the rule still matches.
                            from = this.stack(result);

                            if (from == null || !this.tree.matches(this.tree.getItems(KirCompat.itemId(from), from.getItemDamage()), rule.getKeyword()))
                            {
                                break;
                            }

                            current = result;
                            j = -1;
                        }
                    }
                }
            }

            // Locking stacks.
            for (int i = 0; i < this.size; ++i)
            {
                if (this.hasToBeMoved(i) && this.lockPriorities[i] > 0)
                {
                    this.rulePriority[i] = 1;
                }
            }
        }

        this.defaultSorting();

        if (this.container.getHeldStack() != null)
        {
            int empty = this.container.getFirstEmptyIndex(KirInvTweaksContainer.INVENTORY);

            if (empty != -1)
            {
                this.container.putHoldItemDown(KirInvTweaksContainer.INVENTORY, empty);
            }
        }
    }

    /** Moves the crafting grid's items into the inventory first, like Inventory Tweaks. */
    private void emptyCraftingGrid()
    {
        if (!this.container.hasSection(KirInvTweaksContainer.CRAFTING_IN))
        {
            return;
        }

        // Kirmod Extras' Crafting Grid Storage replaces ContainerPlayer with a subclass that keeps the grid's
        // items: when it is in use, the grid is extra storage and sorting should leave it alone.
        if (this.container.getContainer().getClass() != ContainerPlayer.class)
        {
            return;
        }

        List grid = this.container.getSlots(KirInvTweaksContainer.CRAFTING_IN);
        int empty = this.container.getFirstEmptyIndex(KirInvTweaksContainer.INVENTORY);

        for (int i = 0; i < grid.size() && empty != -1; ++i)
        {
            Slot slot = (Slot)grid.get(i);

            if (slot.getHasStack())
            {
                this.container.move(KirInvTweaksContainer.CRAFTING_IN, i, KirInvTweaksContainer.INVENTORY, empty);
                empty = this.container.getFirstEmptyIndex(KirInvTweaksContainer.INVENTORY);
            }
        }
    }

    /** Puts on better armor (Auto-Equip Armor) and merges stacks into locked slots holding the same item. */
    private void mergeAndEquip()
    {
        for (int i = this.size - 1; i >= 0; --i)
        {
            ItemStack from = this.stack(i);

            if (from == null)
            {
                continue;
            }

            Item item = from.getItem();

            if (item != null && KirCompat.isDamageable(item))
            {
                if (this.sortArmorParts && item instanceof ItemArmor && this.container.hasSection(KirInvTweaksContainer.ARMOR))
                {
                    ItemArmor armor = (ItemArmor)item;
                    List armorSlots = this.container.getSlots(KirInvTweaksContainer.ARMOR);

                    for (int a = 0; a < armorSlots.size(); ++a)
                    {
                        Slot slot = (Slot)armorSlots.get(a);
                        ItemStack worn = slot.getStack();
                        ItemStack current = this.stack(i);

                        if (current == null)
                        {
                            break;
                        }

                        boolean better = worn == null;

                        if (worn != null && worn.getItem() instanceof ItemArmor)
                        {
                            int level = ((ItemArmor)worn.getItem()).damageReduceAmount;
                            better = level < armor.damageReduceAmount || level == armor.damageReduceAmount && worn.getItemDamage() < current.getItemDamage();
                        }

                        if (better && slot.isItemValid(current))
                        {
                            this.container.move(this.section, i, KirInvTweaksContainer.ARMOR, a);
                        }
                    }
                }
            }
            else
            {
                for (int j = 0; j < this.lockPriorities.length && j < this.size; ++j)
                {
                    if (this.lockPriorities[j] > 0)
                    {
                        ItemStack locked = this.stack(j);

                        if (locked != null && from.isItemEqual(locked))
                        {
                            this.move(i, j, Integer.MAX_VALUE);
                            this.rulePriority[j] = -1;

                            if (this.stack(i) == null)
                            {
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private void defaultSorting()
    {
        List remaining = new ArrayList();
        List next = new ArrayList();

        for (int i = 0; i < this.size; ++i)
        {
            if (this.hasToBeMoved(i))
            {
                remaining.add(Integer.valueOf(i));
                next.add(Integer.valueOf(i));
            }
        }

        for (int iterations = 0; !remaining.isEmpty() && iterations < 50; ++iterations)
        {
            for (int n = 0; n < remaining.size(); ++n)
            {
                int i = ((Integer)remaining.get(n)).intValue();

                if (this.hasToBeMoved(i))
                {
                    for (int j = 0; j < this.size; ++j)
                    {
                        if (this.move(i, j, 1) != -1)
                        {
                            next.remove(Integer.valueOf(j));
                            break;
                        }
                    }
                }
                else
                {
                    next.remove(Integer.valueOf(i));
                }
            }

            remaining.clear();
            remaining.addAll(next);
        }
    }

    /**
     * Tries to move the stack at i to j with a rule's priority: onto an empty slot, by merging, or by swapping
     * with a stack of lower priority. Returns where the moved stack (or what was left of it) ended up, j if it
     * all went there, or -1 if nothing moved.
     */
    private int move(int i, int j, int priority)
    {
        ItemStack from = this.stack(i);
        ItemStack to = this.stack(j);

        if (from == null || this.frozenSlots[j] || this.frozenSlots[i] || this.lockPriorities[i] > priority)
        {
            return -1;
        }

        if (i == j)
        {
            this.rulePriority[i] = priority;
            return j;
        }

        if (to == null && this.lockPriorities[j] <= priority)
        {
            this.rulePriority[i] = -1;
            this.keywordOrder[i] = -1;
            this.rulePriority[j] = priority;
            this.keywordOrder[j] = this.getItemOrder(from);
            this.moveStack(i, j);
            return j;
        }

        if (to == null)
        {
            return -1;
        }

        boolean canBeSwappedOrMerged = false;

        if (this.lockPriorities[j] <= priority)
        {
            canBeSwappedOrMerged = this.rulePriority[j] < priority || this.rulePriority[j] == priority && this.isOrderedBefore(i, j);
        }

        if (!KirCompat.hasTag(from) && !KirCompat.hasTag(to) && from.isItemEqual(to))
        {
            if (to.stackSize < to.getMaxStackSize())
            {
                canBeSwappedOrMerged = true;
            }
            else if (from.stackSize > from.getMaxStackSize())
            {
                canBeSwappedOrMerged = false;
            }
        }

        if (!canBeSwappedOrMerged)
        {
            return -1;
        }

        this.keywordOrder[j] = this.keywordOrder[i];
        this.rulePriority[j] = priority;
        this.rulePriority[i] = -1;
        this.moveStack(i, j);
        ItemStack remains = this.stack(i);

        if (remains == null)
        {
            return j;
        }

        int dropSlot = i;

        if (this.lockPriorities[j] > this.lockPriorities[i])
        {
            for (int k = 0; k < this.size; ++k)
            {
                if (this.stack(k) == null && this.lockPriorities[k] == 0)
                {
                    dropSlot = k;
                    break;
                }
            }
        }

        if (dropSlot != i)
        {
            this.moveStack(i, dropSlot);
        }

        this.rulePriority[dropSlot] = -1;
        this.keywordOrder[dropSlot] = this.getItemOrder(remains);
        return dropSlot;
    }

    private boolean hasToBeMoved(int slot)
    {
        return this.stack(slot) != null && this.rulePriority[slot] == -1;
    }

    private boolean isOrderedBefore(int i, int j)
    {
        ItemStack a = this.stack(i);
        ItemStack b = this.stack(j);

        if (b == null)
        {
            return true;
        }

        if (a == null || this.keywordOrder[i] == -1)
        {
            return false;
        }

        if (this.keywordOrder[i] != this.keywordOrder[j])
        {
            return this.keywordOrder[i] < this.keywordOrder[j];
        }

        if (KirCompat.itemId(a) != KirCompat.itemId(b))
        {
            return KirCompat.itemId(a) > KirCompat.itemId(b);
        }

        if (a.getItemDamage() != b.getItemDamage())
        {
            return a.isItemStackDamageable() ? a.getItemDamage() > b.getItemDamage() : a.getItemDamage() < b.getItemDamage();
        }

        return a.stackSize > b.stackSize;
    }

    private int getItemOrder(ItemStack stack)
    {
        List items = this.tree.getItems(KirCompat.itemId(stack), stack.getItemDamage());
        return items != null && !items.isEmpty() ? ((KirInvTweaksTree.Item)items.get(0)).order : Integer.MAX_VALUE;
    }

    /**
     * The chest buttons' "in columns" and "in rows": made-up rules giving each kind of item in the chest a
     * block of columns (or rows), the most common kinds first.
     */
    private void computeLineSortingRules(int rowSize, boolean horizontal)
    {
        this.rules = new ArrayList();
        Map stats = this.computeContainerStats();
        List itemOrder = new ArrayList();
        int distinctItems = stats.size();
        int columnSize = this.size / rowSize;
        int availableSlots = this.size;
        int remainingStacks = 0;

        for (Iterator it = stats.values().iterator(); it.hasNext();)
        {
            remainingStacks += ((Integer)it.next()).intValue();
        }

        if (distinctItems == 0)
        {
            return;
        }

        List unordered = new ArrayList(stats.keySet());
        boolean found = true;

        // Kinds with more stacks than a line holds go first.
        while (found)
        {
            found = false;

            for (Iterator it = unordered.iterator(); it.hasNext();)
            {
                KirInvTweaksTree.Item item = (KirInvTweaksTree.Item)it.next();

                if (((Integer)stats.get(item)).intValue() > (horizontal ? rowSize : columnSize) && !itemOrder.contains(item))
                {
                    found = true;
                    itemOrder.add(item);
                    unordered.remove(item);
                    break;
                }
            }
        }

        Collections.sort(unordered, new java.util.Comparator()
        {
            public int compare(Object a, Object b)
            {
                // Inventory Tweaks sorts by reverse natural order, which for its items is tree order.
                int oa = ((KirInvTweaksTree.Item)a).order;
                int ob = ((KirInvTweaksTree.Item)b).order;
                return oa < ob ? -1 : (oa == ob ? 0 : 1);
            }
        });
        itemOrder.addAll(unordered);
        int spaceWidth;
        int spaceHeight;

        if (horizontal)
        {
            spaceHeight = 1;
            spaceWidth = rowSize / ((distinctItems + columnSize - 1) / columnSize);
        }
        else
        {
            spaceWidth = 1;
            spaceHeight = columnSize / ((distinctItems + rowSize - 1) / rowSize);
        }

        char row = 'a';
        char maxRow = (char)(row - 1 + columnSize);
        char column = '1';
        char maxColumn = (char)(column - 1 + rowSize);

        for (Iterator it = itemOrder.iterator(); it.hasNext();)
        {
            KirInvTweaksTree.Item item = (KirInvTweaksTree.Item)it.next();
            int thisSpaceWidth = spaceWidth;
            int thisSpaceHeight = spaceHeight;

            while (((Integer)stats.get(item)).intValue() > thisSpaceHeight * thisSpaceWidth)
            {
                if (horizontal)
                {
                    if (column + thisSpaceWidth < maxColumn)
                    {
                        thisSpaceWidth = maxColumn - column + 1;
                    }
                    else
                    {
                        if (row + thisSpaceHeight >= maxRow)
                        {
                            break;
                        }

                        ++thisSpaceHeight;
                    }
                }
                else if (row + thisSpaceHeight < maxRow)
                {
                    thisSpaceHeight = maxRow - row + 1;
                }
                else
                {
                    if (column + thisSpaceWidth >= maxColumn)
                    {
                        break;
                    }

                    ++thisSpaceWidth;
                }
            }

            if (horizontal && column + thisSpaceWidth == maxColumn)
            {
                ++thisSpaceWidth;
            }
            else if (!horizontal && row + thisSpaceHeight == maxRow)
            {
                ++thisSpaceHeight;
            }

            String constraint = row + "" + column + "-" + (char)(row - 1 + thisSpaceHeight) + (char)(column - 1 + thisSpaceWidth);

            if (!horizontal)
            {
                constraint = constraint + 'v';
            }

            this.rules.add(new KirInvTweaksRule(this.tree, constraint, item.name, this.size, rowSize));
            availableSlots -= thisSpaceHeight * thisSpaceWidth;
            remainingStacks -= ((Integer)stats.get(item)).intValue();

            if (availableSlots < remainingStacks)
            {
                break;
            }

            if (horizontal)
            {
                if (column + thisSpaceWidth + spaceWidth <= maxColumn + 1)
                {
                    column = (char)(column + thisSpaceWidth);
                }
                else
                {
                    column = '1';
                    row = (char)(row + thisSpaceHeight);
                }
            }
            else if (row + thisSpaceHeight + spaceHeight <= maxRow + 1)
            {
                row = (char)(row + thisSpaceHeight);
            }
            else
            {
                row = 'a';
                column = (char)(column + thisSpaceWidth);
            }

            if (row > maxRow || column > maxColumn)
            {
                break;
            }
        }

        String rest = horizontal ? maxRow + "1-a" + maxColumn : "a" + maxColumn + "-" + maxRow + "1v";
        this.rules.add(new KirInvTweaksRule(this.tree, rest, this.tree.getRootCategory().name, this.size, rowSize));
    }

    /** How many stacks of each kind the section holds. */
    private Map computeContainerStats()
    {
        // By identity, like Inventory Tweaks: tree items' equals() is not symmetric.
        Map stats = new java.util.IdentityHashMap();
        Map byKey = new HashMap();

        for (int i = 0; i < this.size; ++i)
        {
            ItemStack stack = this.stack(i);

            if (stack == null)
            {
                continue;
            }

            Integer key = Integer.valueOf(KirCompat.itemId(stack) * 100000 + (stack.getMaxStackSize() != 1 ? stack.getItemDamage() : 0));
            KirInvTweaksTree.Item item = (KirInvTweaksTree.Item)byKey.get(key);

            if (item == null)
            {
                item = (KirInvTweaksTree.Item)this.tree.getItems(KirCompat.itemId(stack), stack.getItemDamage()).get(0);
                byKey.put(key, item);
                stats.put(item, Integer.valueOf(1));
            }
            else
            {
                stats.put(item, Integer.valueOf(((Integer)stats.get(item)).intValue() + 1));
            }
        }

        return stats;
    }
}
//#endif
