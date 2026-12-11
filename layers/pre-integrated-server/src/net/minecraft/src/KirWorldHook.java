package net.minecraft.src;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import net.minecraft.client.Minecraft;

/**
 * A hook into the world's tick, used by Tile Suppressor, Sign Ticking, Sneak Place, Item Magnet and Minecart Speed
 * Limit (copy for the versions before 1.3).
 *
 * From 1.3 Kirmod wraps each world's profiler; before 1.3 there is no profiler instance. Instead the world's
 * loadedTileEntityList is replaced by a KirTileEntityList. The only thing that walks that list with an iterator is
 * World.updateEntities, once per tick, right where it ticks the tile entities (where 1.3's "tileEntities" section
 * starts), on the world's own thread. So its iterator() is the hook: it does the world's per-tick work for the modules
 * and returns an iterator that skips the tile entities Tile Suppressor and Sign Ticking freeze. They stay in the list,
 * so nothing has to be put back, and the world still removes them when they break or their chunk unloads.
 *
 * Before 1.3 a singleplayer world is the client's own world (there is no server's copy), so the "server world" work
 * of the modules (onServerWorldTick, onServerWorldTickEnd, the player's tick) runs on it, here.
 */
public class KirWorldHook
{
    public static boolean isAvailable()
    {
        return true;
    }

    /** Keeps the client's world hooked. */
    public static void installAll(Minecraft mc)
    {
        install(mc.theWorld);
    }

    private static void install(World world)
    {
        if (world != null && world.loadedTileEntityList != null && !(world.loadedTileEntityList instanceof KirTileEntityList))
        {
            world.loadedTileEntityList = new KirTileEntityList(world, world.loadedTileEntityList);
        }
    }

    /** Whether a tile entity may tick with the current Tile Suppressor and Sign Ticking settings. */
    public static boolean shouldTickTileEntity(TileEntity tileEntity)
    {
        return mod_Kirmod.TILE_SUPPRESSOR.shouldTickTileEntity(tileEntity) && mod_Kirmod.SIGN_TICKING.shouldTickTileEntity(tileEntity);
    }

    private static boolean suppressesAny()
    {
        return mod_Kirmod.TILE_SUPPRESSOR.suppressesAny() || mod_Kirmod.SIGN_TICKING.suppressesAny();
    }

    /** The world's tick, from KirTileEntityList.iterator(). */
    static void tick(World world)
    {
        if (!KirCompat.isRemote(world))
        {
            // Minecart Speed (Kirmod Extras) moves fast minecarts ahead here, say.
            mod_Kirmod.tickServerWorld(world);
            KirInteraction.updateServerWorld(world);
            mod_Kirmod.tickServerWorldEnd(world);
        }
    }

    /** World.loadedTileEntityList, hooked (see KirWorldHook). */
    static class KirTileEntityList extends ArrayList
    {
        private final World world;

        /** The world time of the last tick, so a second iterator() in a tick (another mod's) does nothing twice. */
        private long lastTick = Long.MIN_VALUE;

        KirTileEntityList(World world, Collection contents)
        {
            super(contents);
            this.world = world;
        }

        public Iterator iterator()
        {
            long var1 = KirCompat.worldTime(this.world);

            if (var1 != this.lastTick)
            {
                this.lastTick = var1;

                try
                {
                    tick(this.world);
                }
                catch (Throwable var4)
                {
                    KirUtil.log("World tick hook failed", var4);
                }
            }

            return suppressesAny() ? new Skipping() : super.iterator();
        }

        /** The list's tile entities but those that shouldn't tick; remove() removes from the list. */
        private class Skipping implements Iterator
        {
            private int cursor;
            private int last = -1;

            public boolean hasNext()
            {
                while (this.cursor < KirTileEntityList.this.size())
                {
                    TileEntity var1 = (TileEntity)KirTileEntityList.this.get(this.cursor);

                    // Invalid ones still come through, so the world removes them as usual.
                    if (var1 == null || KirCompat.isInvalid(var1) || shouldTickTileEntity(var1))
                    {
                        break;
                    }

                    ++this.cursor;
                }

                return this.cursor < KirTileEntityList.this.size();
            }

            public Object next()
            {
                if (!this.hasNext())
                {
                    throw new NoSuchElementException();
                }

                this.last = this.cursor;
                return KirTileEntityList.this.get(this.cursor++);
            }

            public void remove()
            {
                if (this.last < 0)
                {
                    throw new IllegalStateException();
                }

                KirTileEntityList.this.remove(this.last);

                if (this.last < this.cursor)
                {
                    --this.cursor;
                }

                this.last = -1;
            }
        }
    }
}
