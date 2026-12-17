//#if MC >= 1.3 && MC < 1.8
package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
//#if MC >= 1.7
import java.lang.reflect.Method;
//#endif

/**
 * The chunk sender of OptiFine Render Fix: a PlayerManager that sends each player the chunks out to the
 * client's render distance instead of the integrated server's fixed 10.
 *
 * Vanilla 1.3.2 sends a square of 10 chunks around the player in singleplayer (IntegratedPlayerList
 * sets viewDistance to 10, and PlayerManager refuses anything over 15). OptiFine draws up to 512 blocks
 * (32 chunks) and vanilla Far 256 (16), so everything past 160 blocks is never sent: the renderers are
 * there but empty, which looks like loading that never finishes.
 *
 * Simply raising the radius isn't enough: vanilla then loads (and generates) the whole square in one
 * tick when a player joins, respawns or changes dimension (4225 chunks at 32), and its send queue is a
 * LinkedList that the entity tracker searches every tick. So this manager tracks the chunks each player
 * watches: joining and moving load the vanilla square right away, as vanilla does, and the rest is
 * added a few chunks per tick, nearest first, while the player's send queue is short.
 *
 * The PlayerInstances and lists are shared with the replaced manager (its fields are copied over), so
 * chunks it was already watching keep working. With the radius at the vanilla 10 it sends exactly
 * what vanilla does. Server thread only.
 */
public class KirPlayerManager extends PlayerManager
{
//#if MC >= 1.7
    /*
     * Minecraft 1.7.10 copy. 1.7's integrated server follows the client's render distance itself, but only up to 20
     * chunks and all at once; this sends up to OptiFine's 32, a few chunks a tick. A chunk's watcher is package-private
     * from 1.7: it is reached by reflection, under its names in 1.7.10 (MCP, obfuscated, searge).
     */
    private static final Method methodGetWatcher = KirUtil.findMethod(PlayerManager.class, "getOrCreateChunkWatcher", new Class[] {Integer.TYPE, Integer.TYPE, Boolean.TYPE});
    private static Class watcherClass = methodGetWatcher != null ? methodGetWatcher.getReturnType() : null;
    private static final Field fieldWatching = watcherField(new String[] {"playersWatchingChunk", "b", "field_73263_b"});
    private static final Method methodWatcherAdd = watcherMethod(new String[] {"addPlayer", "a", "func_73255_a"});
    private static final Method methodWatcherRemove = watcherMethod(new String[] {"removePlayer", "b", "func_73252_b"});

    private static Field watcherField(String[] names)
    {
        for (int var1 = 0; watcherClass != null && var1 < names.length; ++var1)
        {
            try
            {
                Field var2 = watcherClass.getDeclaredField(names[var1]);

                if (var2.getType() == List.class)
                {
                    var2.setAccessible(true);
                    return var2;
                }
            }
            catch (Exception var3)
            {
                ;
            }
        }

        return null;
    }

    private static Method watcherMethod(String[] names)
    {
        for (int var1 = 0; watcherClass != null && var1 < names.length; ++var1)
        {
            try
            {
                Method var2 = watcherClass.getDeclaredMethod(names[var1], new Class[] {EntityPlayerMP.class});
                var2.setAccessible(true);
                return var2;
            }
            catch (Exception var3)
            {
                ;
            }
        }

        return null;
    }

//#endif
    private static final Field fieldWorldManager = KirUtil.findField(WorldServer.class, "thePlayerManager");
//#if MC < 1.7
    private static final Field fieldPlayers = KirUtil.findField(PlayerManager.class, "field_72699_b");
//#endif
//#if MC < 1.4
    private static final Field fieldAllWatchers = KirUtil.findField(PlayerManager.class, "allChunkWathers");
    private static final Field fieldWatchersToUpdate = KirUtil.findField(PlayerManager.class, "chunkWathcherWithPlayers");
    private static final Field fieldViewDistance = KirUtil.findField(PlayerManager.class, "playerViewDistance");
//#elif MC >= 1.7
    private static final Field fieldPlayers = KirUtil.findField(PlayerManager.class, "players");
//#endif
//#if MC >= 1.4
    private static final Field fieldAllWatchers = KirUtil.findField(PlayerManager.class, "playerInstances");
    private static final Field fieldWatchersToUpdate = KirUtil.findField(PlayerManager.class, "chunkWatcherWithPlayers");
    private static final Field fieldViewDistance = KirUtil.findField(PlayerManager.class, "playerViewRadius");
//#endif
    private static final Field fieldWorld = KirUtil.findField(PlayerManager.class, "theWorldServer");

    /** New chunks are only queued while a player's send queue is shorter than this. */
    private static final int QUEUE_LOW = 20;

    /** Chunks added (and loaded or generated) per player per tick, at most; the server sends 5 a tick. */
    private static final int ADD_PER_TICK = 6;

    private static boolean failed = false;

    /** The radius vanilla used for this world (10 in singleplayer), loaded right away on join and move. */
//#if MC < 1.7
    private final int baseRadius;
//#else
    private int baseRadius;
//#endif

    /** The radius being sent now. */
    private int radius;

    private final List players;
    private final LongHashMap watchers;
    private final Map states = new IdentityHashMap();

    /** What one player watches. */
    private static class PlayerState
    {
        final Set watched = new HashSet();
        int centerX;
        int centerZ;

        /** Rings closer than this are complete, so filling starts here. */
        int fillRing = 0;
    }

    private KirPlayerManager(WorldServer world, PlayerManager original) throws IllegalAccessException
    {
//#if MC < 1.7
        super(world, 3);
//#else
        super(world);
        // Everything of the replaced manager (its players, watchers, the lists vanilla ticks) is this one's.
        KirUtil.copyFields(original, this);
//#endif
        this.baseRadius = fieldViewDistance.getInt(original);
        this.radius = this.baseRadius;
        this.players = (List)fieldPlayers.get(original);
        this.watchers = (LongHashMap)fieldAllWatchers.get(original);
//#if MC < 1.7
        fieldPlayers.set(this, this.players);
        fieldAllWatchers.set(this, this.watchers);
        fieldWatchersToUpdate.set(this, fieldWatchersToUpdate.get(original));
        fieldViewDistance.setInt(this, this.baseRadius);
        fieldWorld.set(this, fieldWorld.get(original));
//#endif

        // Players already in the world watch vanilla's square around their last chunk position.
        for (int var3 = 0; var3 < this.players.size(); ++var3)
        {
            EntityPlayerMP var4 = (EntityPlayerMP)this.players.get(var3);
            PlayerState var5 = new PlayerState();
//#if MC < 1.4
            var5.centerX = (int)var4.field_71131_d >> 4;
            var5.centerZ = (int)var4.field_71132_e >> 4;
//#else
            var5.centerX = (int)var4.managedPosX >> 4;
            var5.centerZ = (int)var4.managedPosZ >> 4;
//#endif

            for (int var6 = var5.centerX - this.baseRadius; var6 <= var5.centerX + this.baseRadius; ++var6)
            {
                for (int var7 = var5.centerZ - this.baseRadius; var7 <= var5.centerZ + this.baseRadius; ++var7)
                {
//#if MC < 1.7
                    PlayerInstance var8 = this.getWatcher(var6, var7, false);
//#else
                    Object var8 = this.getWatcher(var6, var7, false);
//#endif

//#if MC < 1.7
                    if (var8 != null && PlayerInstance.getPlayersInChunk(var8).contains(var4))
//#else
                    if (var8 != null && watching(var8).contains(var4))
//#endif
                    {
                        var5.watched.add(Long.valueOf(key(var6, var7)));
                    }
                }
            }

            this.states.put(var4, var5);
        }
    }

    public static boolean isAvailable()
    {
//#if MC < 1.7
        return !failed && fieldWorldManager != null && fieldPlayers != null && fieldAllWatchers != null && fieldWatchersToUpdate != null && fieldViewDistance != null && fieldWorld != null;
//#else
        return !failed && methodGetWatcher != null && fieldWatching != null && methodWatcherAdd != null && methodWatcherRemove != null && fieldWorldManager != null && fieldPlayers != null && fieldAllWatchers != null && fieldWatchersToUpdate != null && fieldViewDistance != null && fieldWorld != null;
//#endif
    }

    /**
     * Puts a KirPlayerManager into the world (if it hasn't one) and sends chunks out to the given radius;
     * a radius below the world's vanilla one means the vanilla one. Server thread.
     */
    public static void update(WorldServer world, int wantedRadius)
    {
        if (!isAvailable())
        {
            return;
        }

        PlayerManager var2 = world.getPlayerManager();
        KirPlayerManager var3;

        if (var2 instanceof KirPlayerManager)
        {
            var3 = (KirPlayerManager)var2;
        }
        else
        {
            if (var2.getClass() != PlayerManager.class)
            {
                failed = true;
                KirUtil.log("The chunk sender is already changed by another mod (" + var2.getClass().getName() + "), OptiFine Render Fix is unavailable", (Throwable)null);
                return;
            }

            if (wantedRadius <= fieldViewDistanceOf(var2))
            {
                return;
            }

            try
            {
                var3 = new KirPlayerManager(world, var2);
                fieldWorldManager.set(world, var3);
            }
            catch (Exception var5)
            {
                failed = true;
                KirUtil.log("Could not replace the chunk sender, OptiFine Render Fix is unavailable", var5);
                return;
            }
        }

        var3.setRadius(wantedRadius);
        var3.fill();
    }

    private static int fieldViewDistanceOf(PlayerManager manager)
    {
        return KirUtil.getInt(fieldViewDistance, manager, 10);
    }

    /** The radius a world is sending now, for the tooltip and tests. */
    public static int getRadius(WorldServer world)
    {
        PlayerManager var1 = world.getPlayerManager();
        return var1 instanceof KirPlayerManager ? ((KirPlayerManager)var1).radius : fieldViewDistanceOf(var1);
    }

    private static long key(int x, int z)
    {
        return (long)x + 2147483647L | (long)z + 2147483647L << 32;
    }

    private static int keyX(long key)
    {
        return (int)((key & 4294967295L) - 2147483647L);
    }

    private static int keyZ(long key)
    {
        return (int)((key >>> 32) - 2147483647L);
    }

//#if MC < 1.7
    private PlayerInstance getWatcher(int x, int z, boolean create)
//#else
    private Object getWatcher(int x, int z, boolean create)
//#endif
    {
//#if MC < 1.7
        long var4 = key(x, z);
        PlayerInstance var6 = (PlayerInstance)this.watchers.getValueByKey(var4);
//#else
        try
        {
            return methodGetWatcher.invoke(this, new Object[] {Integer.valueOf(x), Integer.valueOf(z), Boolean.valueOf(create)});
        }
        catch (Exception var5)
        {
            throw new RuntimeException("Kirmod could not reach the chunk watchers", var5);
        }
    }
//#endif

//#if MC < 1.7
        if (var6 == null && create)
//#else
    private static List watching(Object watcher)
    {
        try
//#endif
        {
//#if MC < 1.7
            var6 = new PlayerInstance(this, x, z);
            this.watchers.add(var4, var6);
//#else
            return (List)fieldWatching.get(watcher);
//#endif
        }
//#if MC >= 1.7
        catch (Exception var2)
        {
            throw new RuntimeException("Kirmod could not reach the chunk watchers", var2);
        }
    }
//#endif

//#if MC < 1.7
        return var6;
//#else
    private static void call(Method method, Object watcher, EntityPlayerMP player)
    {
        try
        {
            method.invoke(watcher, new Object[] {player});
        }
        catch (Exception var4)
        {
            throw new RuntimeException("Kirmod could not reach the chunk watchers", var4);
        }
    }

    /** The client's render distance changed (1.7 sends it out to there itself, up to 20): vanilla's radius here. */
    public void func_152622_a(int par1)
    {
        int var2 = MathHelper.clamp_int(par1, 3, 20);
        this.baseRadius = var2;
        KirUtil.setInt(fieldViewDistance, this, var2);
        this.setRadius(Math.max(this.radius, var2));
//#endif
    }

    private void watch(EntityPlayerMP player, PlayerState state, int x, int z)
    {
        if (state.watched.add(Long.valueOf(key(x, z))))
        {
//#if MC < 1.7
            PlayerInstance var5 = this.getWatcher(x, z, true);
//#else
            Object var5 = this.getWatcher(x, z, true);
//#endif

//#if MC < 1.7
            if (!PlayerInstance.getPlayersInChunk(var5).contains(player))
//#else
            if (!watching(var5).contains(player))
//#endif
            {
//#if MC < 1.6
                var5.addPlayerToChunkWatchingList(player);
//#elif MC < 1.7
                var5.addPlayer(player);
//#else
                call(methodWatcherAdd, var5, player);
//#endif
            }
        }
    }

    private void unwatch(EntityPlayerMP player, long key)
    {
//#if MC < 1.7
        PlayerInstance var4 = this.getWatcher(keyX(key), keyZ(key), false);
//#else
        Object var4 = this.getWatcher(keyX(key), keyZ(key), false);
//#endif

        if (var4 != null)
        {
//#if MC < 1.6
            var4.sendThisChunkToPlayer(player);
//#elif MC < 1.7
            var4.removePlayer(player);
//#else
            call(methodWatcherRemove, var4, player);
//#endif
        }
    }

    /** Stops watching everything outside the square of the radius around the player's center. */
    private void trim(EntityPlayerMP player, PlayerState state)
    {
        Iterator var3 = state.watched.iterator();

        while (var3.hasNext())
        {
            long var4 = ((Long)var3.next()).longValue();

            if (Math.abs(keyX(var4) - state.centerX) > this.radius || Math.abs(keyZ(var4) - state.centerZ) > this.radius)
            {
                var3.remove();
                this.unwatch(player, var4);
            }
        }
    }

    /** Watches the vanilla square around the player's center right away. */
    private void watchNear(EntityPlayerMP player, PlayerState state)
    {
        int var3 = Math.min(this.radius, this.baseRadius);

        for (int var4 = state.centerX - var3; var4 <= state.centerX + var3; ++var4)
        {
            for (int var5 = state.centerZ - var3; var5 <= state.centerZ + var3; ++var5)
            {
                this.watch(player, state, var4, var5);
            }
        }
    }

    private PlayerState getState(EntityPlayerMP player)
    {
        PlayerState var2 = (PlayerState)this.states.get(player);

        if (var2 == null)
        {
            var2 = new PlayerState();
//#if MC < 1.4
            var2.centerX = (int)player.field_71131_d >> 4;
            var2.centerZ = (int)player.field_71132_e >> 4;
//#else
            var2.centerX = (int)player.managedPosX >> 4;
            var2.centerZ = (int)player.managedPosZ >> 4;
//#endif
            this.states.put(player, var2);
        }

        return var2;
    }

    void setRadius(int wanted)
    {
        int var2 = Math.max(this.baseRadius, wanted);

        if (var2 == this.radius)
        {
            return;
        }

        boolean var3 = var2 < this.radius;
        this.radius = var2;

        // Over 15 is fine here: playerViewDistance only sizes the queue sort, which is overridden.
        KirUtil.setInt(fieldViewDistance, this, var2);
        Iterator var4 = this.states.entrySet().iterator();

        while (var4.hasNext())
        {
            Map.Entry var5 = (Map.Entry)var4.next();
            PlayerState var6 = (PlayerState)var5.getValue();

            if (var3)
            {
                this.trim((EntityPlayerMP)var5.getKey(), var6);
            }
            else
            {
                var6.fillRing = 0;
            }
        }
    }

    /** Adds a few missing chunks per player, nearest ring first, while their send queue is short. */
    void fill()
    {
        Iterator var1 = this.states.entrySet().iterator();

        while (var1.hasNext())
        {
            Map.Entry var2 = (Map.Entry)var1.next();
            EntityPlayerMP var3 = (EntityPlayerMP)var2.getKey();
            PlayerState var4 = (PlayerState)var2.getValue();

//#if MC < 1.4
            if (var4.fillRing > this.radius || var3.chunksToLoad.size() >= QUEUE_LOW)
//#else
            if (var4.fillRing > this.radius || var3.loadedChunks.size() >= QUEUE_LOW)
//#endif
            {
                continue;
            }

            int var5 = 0;

            while (var4.fillRing <= this.radius && var5 < ADD_PER_TICK)
            {
                int var6 = var4.fillRing;
                boolean var7 = true;

                for (int var8 = -var6; var8 <= var6 && var5 < ADD_PER_TICK; ++var8)
                {
                    for (int var9 = -var6; var9 <= var6 && var5 < ADD_PER_TICK; ++var9)
                    {
                        if (Math.abs(var8) != var6 && Math.abs(var9) != var6)
                        {
                            continue;
                        }

                        int var10 = var4.centerX + var8;
                        int var11 = var4.centerZ + var9;

                        if (!var4.watched.contains(Long.valueOf(key(var10, var11))))
                        {
                            this.watch(var3, var4, var10, var11);
                            ++var5;
                        }
                    }
                }

                // The ring is complete only if the loops ran to the end without hitting the budget.
                if (var5 >= ADD_PER_TICK)
                {
                    var7 = this.isRingComplete(var4, var6);
                }

                if (!var7)
                {
                    break;
                }

                ++var4.fillRing;
            }
        }
    }

    private boolean isRingComplete(PlayerState state, int ring)
    {
        for (int var3 = -ring; var3 <= ring; ++var3)
        {
            for (int var4 = -ring; var4 <= ring; ++var4)
            {
                if ((Math.abs(var3) == ring || Math.abs(var4) == ring) && !state.watched.contains(Long.valueOf(key(state.centerX + var3, state.centerZ + var4))))
                {
                    return false;
                }
            }
        }

        return true;
    }

    /** A player joins this world. */
//#if MC < 1.4
    public void func_72683_a(EntityPlayerMP par1EntityPlayerMP)
//#else
    public void addPlayer(EntityPlayerMP par1EntityPlayerMP)
//#endif
    {
//#if MC < 1.4
        par1EntityPlayerMP.field_71131_d = par1EntityPlayerMP.posX;
        par1EntityPlayerMP.field_71132_e = par1EntityPlayerMP.posZ;
//#else
        par1EntityPlayerMP.managedPosX = par1EntityPlayerMP.posX;
        par1EntityPlayerMP.managedPosZ = par1EntityPlayerMP.posZ;
//#endif
        PlayerState var2 = new PlayerState();
        var2.centerX = (int)par1EntityPlayerMP.posX >> 4;
        var2.centerZ = (int)par1EntityPlayerMP.posZ >> 4;
        this.states.put(par1EntityPlayerMP, var2);
        this.watchNear(par1EntityPlayerMP, var2);
        this.players.add(par1EntityPlayerMP);
//#if MC < 1.4
        this.func_72691_b(par1EntityPlayerMP);
//#else
        this.filterChunkLoadQueue(par1EntityPlayerMP);
//#endif
    }

    /** Sorts the player's send queue nearest first. */
//#if MC < 1.4
    public void func_72691_b(EntityPlayerMP par1EntityPlayerMP)
//#else
    public void filterChunkLoadQueue(EntityPlayerMP par1EntityPlayerMP)
//#endif
    {
        final int var2 = (int)par1EntityPlayerMP.posX >> 4;
        final int var3 = (int)par1EntityPlayerMP.posZ >> 4;
//#if MC < 1.4
        ArrayList var4 = new ArrayList(par1EntityPlayerMP.chunksToLoad);
//#else
        ArrayList var4 = new ArrayList(par1EntityPlayerMP.loadedChunks);
//#endif
        Collections.sort(var4, new Comparator()
        {
            public int compare(Object a, Object b)
            {
                return distance((ChunkCoordIntPair)a) - distance((ChunkCoordIntPair)b);
            }
            private int distance(ChunkCoordIntPair pos)
            {
                int var2a = pos.chunkXPos - var2;
                int var3a = pos.chunkZPos - var3;
                return var2a * var2a + var3a * var3a;
            }
        });
//#if MC < 1.4
        par1EntityPlayerMP.chunksToLoad.clear();
        par1EntityPlayerMP.chunksToLoad.addAll(var4);
//#else
        par1EntityPlayerMP.loadedChunks.clear();
        par1EntityPlayerMP.loadedChunks.addAll(var4);
//#endif
    }

    /** A player leaves this world. */
//#if MC < 1.4
    public void func_72695_c(EntityPlayerMP par1EntityPlayerMP)
//#else
    public void removePlayer(EntityPlayerMP par1EntityPlayerMP)
//#endif
    {
        PlayerState var2 = (PlayerState)this.states.remove(par1EntityPlayerMP);

        if (var2 == null)
        {
//#if MC < 1.4
            super.func_72695_c(par1EntityPlayerMP);
//#else
            super.removePlayer(par1EntityPlayerMP);
//#endif
            return;
        }

        Iterator var3 = var2.watched.iterator();

        while (var3.hasNext())
        {
            this.unwatch(par1EntityPlayerMP, ((Long)var3.next()).longValue());
        }

        this.players.remove(par1EntityPlayerMP);
    }

    /** A player moved; same thresholds as vanilla (8 blocks, a new chunk). */
//#if MC < 1.4
    public void func_72685_d(EntityPlayerMP par1EntityPlayerMP)
//#else
    public void updateMountedMovingPlayer(EntityPlayerMP par1EntityPlayerMP)
//#endif
    {
//#if MC < 1.4
        double var2 = par1EntityPlayerMP.field_71131_d - par1EntityPlayerMP.posX;
        double var4 = par1EntityPlayerMP.field_71132_e - par1EntityPlayerMP.posZ;
//#else
        double var2 = par1EntityPlayerMP.managedPosX - par1EntityPlayerMP.posX;
        double var4 = par1EntityPlayerMP.managedPosZ - par1EntityPlayerMP.posZ;
//#endif

        if (var2 * var2 + var4 * var4 < 64.0D)
        {
            return;
        }

        int var6 = (int)par1EntityPlayerMP.posX >> 4;
        int var7 = (int)par1EntityPlayerMP.posZ >> 4;
//#if MC < 1.4
        int var8 = (int)par1EntityPlayerMP.field_71131_d >> 4;
        int var9 = (int)par1EntityPlayerMP.field_71132_e >> 4;
//#else
        int var8 = (int)par1EntityPlayerMP.managedPosX >> 4;
        int var9 = (int)par1EntityPlayerMP.managedPosZ >> 4;
//#endif

        if (var6 == var8 && var7 == var9)
        {
            return;
        }

        PlayerState var10 = this.getState(par1EntityPlayerMP);
        var10.centerX = var6;
        var10.centerZ = var7;
        var10.fillRing = 0;
        this.trim(par1EntityPlayerMP, var10);
        this.watchNear(par1EntityPlayerMP, var10);
//#if MC < 1.4
        this.func_72691_b(par1EntityPlayerMP);
        par1EntityPlayerMP.field_71131_d = par1EntityPlayerMP.posX;
        par1EntityPlayerMP.field_71132_e = par1EntityPlayerMP.posZ;
//#else
        this.filterChunkLoadQueue(par1EntityPlayerMP);
        par1EntityPlayerMP.managedPosX = par1EntityPlayerMP.posX;
        par1EntityPlayerMP.managedPosZ = par1EntityPlayerMP.posZ;
//#endif
    }

    /** How many chunks a player watches (for tests). */
    public int getWatchedCount(EntityPlayerMP player)
    {
        PlayerState var2 = (PlayerState)this.states.get(player);
        return var2 == null ? -1 : var2.watched.size();
    }
}
//#endif
