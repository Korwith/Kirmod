package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Efficient Furnaces: furnaces tick every 2 or 4 ticks and do 2 or 4 ticks' worth of work each time.
 *
 * The furnace blocks are swapped for subclasses whose tile entity is a KirFurnace, and the "Furnace"
 * tile entity name is pointed at KirFurnace so furnaces already in a world load as one too. The result
 * of a batch is exactly the same as running the normal furnace update that many times, fuel included.
 *
 * From 1.5 hoppers fill and empty furnaces through TileEntityFurnace's sided inventory, which KirFurnace
 * keeps as it is: a batch reads the slots afresh, so an item a hopper puts in is smelted from the next batch
 * (at most 3 ticks later), and every smelted item calls onInventoryChanged, which updates comparators.
 */
public class KirModuleFurnaces extends KirModule
{
    private static final String[] VALUES = new String[] {"Normal", "Optimized", "Extra Optimized"};

    /** Tick interval (and progress multiplier) for each value. */
    private static final int[] INTERVALS = new int[] {1, 2, 4};

    private static final Field fieldTileNameToClass = KirUtil.findField(TileEntity.class, "nameToClassMap");
    private static final Field fieldTileClassToName = KirUtil.findField(TileEntity.class, "classToNameMap");

    private boolean available = false;

    public KirModuleFurnaces()
    {
        super("furnaces", "Efficient Furnaces", "Furnaces", 0, "furnaces");
    }

    public String getCategory()
    {
        return CATEGORY_PERFORMANCE;
    }

    public String[] getTooltip()
    {
        return new String[] {
            "Makes furnaces cheaper to run: they update less often but do several ticks' worth of smelting each time. Smelting time, fuel use and output stay exactly the same.",
            describeValue("Normal", "vanilla, furnaces update every tick."),
            describeValue("Optimized", "furnaces update every 2 ticks."),
            describeValue("Extra Optimized", "furnaces update every 4 ticks. The progress arrow moves in bigger steps.")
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

    /** Ticks between batched furnace updates with the current setting; 1 means vanilla. */
    public int getInterval()
    {
        return this.available && this.enabled ? INTERVALS[this.getValue()] : 1;
    }

    public void install()
    {
        if (!KirFurnaceBase.isAvailable() || fieldTileNameToClass == null || fieldTileClassToName == null)
        {
            KirUtil.log("Efficient furnaces are unavailable (furnace internals not found)", (Throwable)null);
            return;
        }

        try
        {
            boolean var1 = KirUtil.replaceBlock(KirCompat.furnaceIdle(), new KirBlockFurnace(KirCompat.furnaceIdle(), false));
            boolean var2 = KirUtil.replaceBlock(KirCompat.furnaceBurning(), new KirBlockFurnace(KirCompat.furnaceBurning(), true));

            if (var1 && var2)
            {
                // Furnaces saved in the world load as KirFurnace, and KirFurnace saves as "Furnace".
                ((Map)fieldTileNameToClass.get((Object)null)).put("Furnace", KirFurnace.class);
                ((Map)fieldTileClassToName.get((Object)null)).put(KirFurnace.class, "Furnace");
                this.available = true;
            }
        }
        catch (Exception var3)
        {
            KirUtil.log("Could not install efficient furnaces", var3);
        }
    }

    public static class KirBlockFurnace extends KirBlockFurnaceBase
    {
        public KirBlockFurnace(Block original, boolean lit)
        {
            super(original, lit);
        }

        protected TileEntity newTileEntity(World world)
        {
            return new KirFurnace();
        }
    }

    public static class KirFurnace extends KirFurnaceBase
    {
        /** Ticks counted towards the next batched update; -1 until first ticked. */
        private int tickCounter = -1;

//#if MC < 1.8
        public void updateEntity()
//#else
        public void update()
//#endif
        {
            int var1 = mod_Kirmod.FURNACES.getInterval();

            if (var1 <= 1)
            {
                this.vanillaTick();
                return;
            }

            if (this.tickCounter < 0)
            {
                // Spread furnaces over the interval so they do not all do their work on the same tick.
                this.tickCounter = ((this.tileX() * 31 + this.tileZ() * 17 + this.tileY()) & Integer.MAX_VALUE) % var1;
            }

            if (++this.tickCounter >= var1)
            {
                this.tickCounter = 0;
                runFurnaceTicks(this, var1);
            }
        }

        /** One normal (vanilla, or Forge's) furnace tick. */
        void tickNormally()
        {
            this.vanillaTick();
        }
    }

    /**
     * Advances a furnace by the given number of ticks with exactly the same result as running its
     * normal update that many times. Stretches where only the counters change (fuel stays lit, no item
     * finishes) are done in one step; the ticks where fuel runs out or gets lit are run through the
     * furnace's own update so fuel handling stays identical, Forge's included.
     */
    private static void runFurnaceTicks(KirFurnace furnace, int ticks)
    {
        if (furnace.isClientSide())
        {
            // The client only counts burn time down; the server sends everything else.
            furnace.setBurnTime(Math.max(0, furnace.burnTime() - ticks));
            return;
        }

        boolean var2 = false;

        while (ticks > 0)
        {
            boolean var3 = furnace.canSmeltNow();

            if (var3 && furnace.burnTime() > 1)
            {
                int var4 = Math.min(ticks, Math.min(furnace.burnTime() - 1, furnace.cookTotal() - furnace.cookTime()));
                furnace.setBurnTime(furnace.burnTime() - var4);
                furnace.setCookTime(furnace.cookTime() + var4);
                ticks -= var4;

                if (furnace.cookTime() >= furnace.cookTotal())
                {
                    furnace.setCookTime(0);
                    furnace.smelt();
                    var2 = true;
                }
            }
            else if (!var3 && furnace.burnTime() > ticks)
            {
                // Nothing to smelt and the fuel outlasts the batch: it just burns down.
                furnace.setBurnTime(furnace.burnTime() - ticks);
                furnace.setCookTime(0);
                break;
            }
//#if MC < 1.8
            else if (!var3 && furnace.burnTime() == 0)
//#else
            // From 1.8 an idle furnace's progress goes back 2 a tick: those ticks run normally until it is 0.
            else if (!var3 && furnace.burnTime() == 0 && furnace.cookTime() == 0)
//#endif
            {
                // Idle furnace: nothing would change for the rest of the batch.
                furnace.setCookTime(0);
                break;
            }
            else
            {
                furnace.tickNormally();
                --ticks;
            }
        }

        if (var2)
        {
            furnace.changed();
        }
    }
}
