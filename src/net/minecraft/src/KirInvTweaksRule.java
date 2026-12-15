//#if MC >= b1.0
package net.minecraft.src;

/**
 * One sorting rule of Inventory Tweaks' rules file: a slot constraint ("a1", "d", "1", "a1-c9", "a1-d3v",
 * "dr"...) and the keyword (item or category) that goes there. Slots are numbered in rows of rowSize, top
 * row "a", left column "1". Ported from Inventory Tweaks 1.43b (InvTweaksConfigSortingRule, MIT licence).
 *
 * Rules on fewer slots win: a single slot beats a column, a column a row, a row a rectangle; then deeper
 * keywords in the tree beat broader ones.
 */
public class KirInvTweaksRule implements Comparable
{
    public static final int RECTANGLE = 1;
    public static final int ROW = 2;
    public static final int COLUMN = 3;
    public static final int SLOT = 4;

    private final String constraint;
    private final String keyword;
    private final int type;
    private final int[] preferredSlots;
    private final int priority;

    public KirInvTweaksRule(KirInvTweaksTree tree, String constraint, String keyword, int containerSize, int rowSize)
    {
        this.constraint = constraint;
        this.keyword = keyword;
        this.type = getRuleType(constraint, rowSize);
        this.preferredSlots = getPreferredSlots(constraint, containerSize, rowSize);
        this.priority = getLowestPriority(this.type) + 100000 + tree.getKeywordDepth(keyword) * 1000 - tree.getKeywordOrder(keyword);
    }

    public int getType()
    {
        return this.type;
    }

    public int[] getPreferredSlots()
    {
        return this.preferredSlots;
    }

    public String getKeyword()
    {
        return this.keyword;
    }

    public int getPriority()
    {
        return this.priority;
    }

    public int compareTo(Object o)
    {
        int other = ((KirInvTweaksRule)o).priority;
        return this.priority < other ? -1 : (this.priority == other ? 0 : 1);
    }

    public String toString()
    {
        return this.constraint + " " + this.keyword;
    }

    /** The lowest priority of a rule type; "locked" slots get one less than their constraint's type. */
    public static int getLowestPriority(int type)
    {
        return type * 1000000;
    }

    /** The slot indexes (row * rowSize + column) a constraint covers, in the order they are filled. */
    public static int[] getPreferredSlots(String constraint, int containerSize, int rowSize)
    {
        int columnSize = containerSize / rowSize;

        if (constraint.length() >= 5)
        {
            boolean vertical = constraint.indexOf('v') >= 0;

            if (vertical)
            {
                constraint = constraint.replaceAll("v", "");
            }

            String[] ends = constraint.split("-");

            if (ends.length != 2)
            {
                return new int[0];
            }

            int[] from = getPreferredSlots(ends[0], containerSize, rowSize);
            int[] to = getPreferredSlots(ends[1], containerSize, rowSize);

            if (from.length != 1 || to.length != 1)
            {
                return new int[0];
            }

            int x1 = from[0] % rowSize;
            int y1 = from[0] / rowSize;
            int x2 = to[0] % rowSize;
            int y2 = to[0] / rowSize;

            if (vertical)
            {
                int swap = x1;
                x1 = y1;
                y1 = swap;
                swap = x2;
                x2 = y2;
                y2 = swap;
            }

            int[] result = new int[(Math.abs(y2 - y1) + 1) * (Math.abs(x2 - x1) + 1)];
            int n = 0;
            int stepY = y1 <= y2 ? 1 : -1;
            int stepX = x1 <= x2 ? 1 : -1;

            for (int y = y1; stepY > 0 ? y <= y2 : y >= y2; y += stepY)
            {
                for (int x = x1; stepX > 0 ? x <= x2 : x >= x2; x += stepX)
                {
                    result[n++] = vertical ? x * rowSize + y : y * rowSize + x;
                }
            }

            if (constraint.indexOf('r') >= 0)
            {
                for (int left = 0, right = result.length - 1; left < right; ++left, --right)
                {
                    int swap = result[left];
                    result[left] = result[right];
                    result[right] = swap;
                }
            }

            return result;
        }

        int column = -1;
        int row = -1;
        boolean reverse = false;

        for (int i = 0; i < constraint.length(); ++i)
        {
            char c = constraint.charAt(i);

            if (c >= '1' && c - '1' <= rowSize)
            {
                column = c - '1';
            }
            else if (c >= 'a' && c - 'a' <= columnSize)
            {
                row = c - 'a';
            }
            else if (c == 'r')
            {
                reverse = true;
            }
        }

        if (column != -1 && row != -1)
        {
            return new int[] {row * rowSize + column};
        }

        int[] result;

        if (row != -1)
        {
            result = new int[rowSize];

            for (int i = 0; i < rowSize; ++i)
            {
                result[i] = row * rowSize + (reverse ? rowSize - 1 - i : i);
            }
        }
        else
        {
            result = new int[columnSize];

            for (int i = 0; i < columnSize; ++i)
            {
                // A column fills from the bottom (the hotbar) up, or from the top with "r".
                result[i] = (reverse ? i : columnSize - 1 - i) * rowSize + column;
            }
        }

        return result;
    }

    public static int getRuleType(String constraint, int rowSize)
    {
        if (constraint.length() == 1 || constraint.length() == 2 && constraint.indexOf('r') >= 0)
        {
            char c = constraint.replace("r", "").charAt(0);
            return c >= '1' && c - '1' <= rowSize ? COLUMN : ROW;
        }

        if (constraint.length() > 4)
        {
            if (constraint.charAt(1) == constraint.charAt(4))
            {
                return COLUMN;
            }

            return constraint.charAt(0) == constraint.charAt(3) ? ROW : RECTANGLE;
        }

        return SLOT;
    }
}
//#endif
