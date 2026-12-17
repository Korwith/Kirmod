package net.minecraft.src;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Dynamic Lights' light sources and the light they give (Kirmod 1.40; see KirModuleDynamicLights).
 *
 * Nothing is written into the world: the light exists only while chunks are built. Once a tick (Fancy) or every half
 * second (Fast), update() on the render thread finds the entities that give light (holding a light-giving item, a
 * dropped light-giving item, burning, blazes, magma cubes, lit TNT) and publishes them as an unchanging array. A source
 * that moved half a block, changed level or went away has the chunks it reaches (at its old and new place) marked
 * for a rebuild. Every chunk build reads the light through KirLitChunkCache, which takes the sources that reach its
 * area when it is made (on the render thread, also for Multi-Core Chunks' workers) and adds their light to the
 * block light it reports. A source lights the blocks around it with its level minus the distance to them, in
 * sixteenths of a level (the lightmap is filtered, so the light fades smoothly); like OptiFine's, it isn't stopped by
 * walls.
 *
 * From 1.0 entities are lit too: lightEntity() raises the lightmap coordinates RenderManager set for an entity just
 * before it is drawn (Render Crash Guard's wrapper and Kirmod's player renderer call it), and tile entities drawn by
 * KirRenderGlobal get the same. Beta 1.7.3 has no lightmap, so there only blocks are lit.
 */
public final class KirDynamicLights
{
    /** Light given off by items that aren't blocks, by item id (the same in every version): {id, level}. */
    private static final int[][] ITEM_LIGHT = new int[][] {
        {327, 15}, // lava bucket
        {348, 8},  // glowstone dust
        {369, 10}, // blaze rod
        {377, 8},  // blaze powder
        {378, 8}   // magma cream
    };

    /** How far from the viewer sources are looked for, in blocks. */
    private static final double RANGE = 128.0D;

    /** How far a source moves before the chunks around it are rebuilt, squared (half a block). */
    private static final double MOVE_SQ = 0.25D;

    private static final Source[] NONE = new Source[0];

    /** The sources chunks are built with now. Read by KirLitChunkCache on the render thread. */
    private static volatile Source[] sources = NONE;

    /** Each tracked entity's source as last published (where its chunks were last marked for a rebuild). */
    private static final Map tracked = new IdentityHashMap();
    private static World lastWorld;
    private static long lastUpdate;

    private KirDynamicLights() {}

    /** A light source: where it is (the middle of its entity) and its level, 1 to 15. Never changes. */
    static final class Source
    {
        final double x;
        final double y;
        final double z;
        final int level;

        Source(double x, double y, double z, int level)
        {
            this.x = x;
            this.y = y;
            this.z = z;
            this.level = level;
        }
    }

    /** Whether any source gives light now. */
    static boolean hasSources()
    {
        return sources.length > 0;
    }

    /**
     * Finds the sources and marks the chunks of those that changed; render thread, every frame. With active false,
     * the light goes away (the chunks it reached are rebuilt).
     */
    static void update(Minecraft mc, boolean active, long intervalMs)
    {
        World var4 = mc.theWorld;

        if (var4 != lastWorld)
        {
            tracked.clear();
            sources = NONE;
            lastWorld = var4;
        }

        if (!active || var4 == null || mc.thePlayer == null)
        {
            if (!tracked.isEmpty())
            {
                Iterator var5 = tracked.values().iterator();

                while (var5.hasNext())
                {
                    markArea(var4, (Source)var5.next());
                }

                tracked.clear();
                sources = NONE;
            }

            return;
        }

        long var6 = System.currentTimeMillis();

        if (var6 - lastUpdate < intervalMs && var6 >= lastUpdate)
        {
            return;
        }

        lastUpdate = var6;
        Entity var8 = mc.thePlayer;
        IdentityHashMap var9 = new IdentityHashMap();
        List var10 = var4.loadedEntityList;

        for (int var11 = 0; var11 < var10.size(); ++var11)
        {
            Entity var12 = (Entity)var10.get(var11);
            double var13 = var12.posX - var8.posX;
            double var15 = var12.posZ - var8.posZ;

            if (var12.isDead || var13 * var13 + var15 * var15 > RANGE * RANGE)
            {
                continue;
            }

            int var17 = lightLevel(var12);

            if (var17 <= 0)
            {
                continue;
            }

            Source var18 = new Source(var12.posX, (KirCompat.boundingBox(var12).minY + KirCompat.boundingBox(var12).maxY) * 0.5D, var12.posZ, var17);
            Source var19 = (Source)tracked.get(var12);

            if (var19 != null && var19.level == var18.level && distanceSq(var19, var18) < MOVE_SQ)
            {
                // Hasn't moved enough: the chunks keep the light where it was.
                var9.put(var12, var19);
                continue;
            }

            if (var19 != null)
            {
                markArea(var4, var19);
            }

            markArea(var4, var18);
            var9.put(var12, var18);
        }

        Iterator var20 = tracked.entrySet().iterator();

        while (var20.hasNext())
        {
            Map.Entry var21 = (Map.Entry)var20.next();

            if (!var9.containsKey(var21.getKey()))
            {
                markArea(var4, (Source)var21.getValue());
            }
        }

        tracked.clear();
        tracked.putAll(var9);
        sources = (Source[])var9.values().toArray(new Source[var9.size()]);
    }

    private static double distanceSq(Source a, Source b)
    {
        double var2 = a.x - b.x;
        double var4 = a.y - b.y;
        double var6 = a.z - b.z;
        return var2 * var2 + var4 * var4 + var6 * var6;
    }

    /** Marks every chunk the source's light reaches for a rebuild. */
    private static void markArea(World world, Source source)
    {
        if (world == null)
        {
            return;
        }

        int var2 = MathHelper.floor_double(source.x);
        int var3 = MathHelper.floor_double(source.y);
        int var4 = MathHelper.floor_double(source.z);
        int var5 = source.level;
        KirCompat.markBlocksForRenderUpdate(world, var2 - var5, var3 - var5, var4 - var5, var2 + var5, var3 + var5, var4 + var5);
    }

    /** The light the entity gives off, 0 to 15. */
    static int lightLevel(Entity entity)
    {
//#if MC >= 1.0
        if (entity instanceof EntityBlaze)
        {
            return 10;
        }

        if (entity instanceof EntityMagmaCube)
        {
            return 8;
        }

//#endif
//#if MC < b1.0
        if (entity.fire > 0 || entity instanceof EntityTNTPrimed)
//#else
        if (entity.isBurning() || entity instanceof EntityTNTPrimed)
//#endif
        {
            return 15;
        }

        if (entity instanceof EntityItem)
        {
            return itemLight(entityItemStack((EntityItem)entity));
        }

        if (entity instanceof EntityPlayer)
        {
            // EntityLiving.getHeldItem is null for players before 1.4.
            return itemLight(((EntityPlayer)entity).inventory.getCurrentItem());
        }

//#if MC < 1.6
//#if MC >= a1.2
        if (entity instanceof EntityLiving)
        {
            return itemLight(((EntityLiving)entity).getHeldItem());
        }
//#endif
//#else
        if (entity instanceof EntityLivingBase)
        {
            return itemLight(((EntityLivingBase)entity).getHeldItem());
        }
//#endif

        return 0;
    }

    /** EntityItem's stack (a field before 1.4). */
    private static ItemStack entityItemStack(EntityItem entity)
    {
//#if MC < 1.4
        return entity.item;
//#else
        return entity.getEntityItem();
//#endif
    }

    /** The light an item gives off held or dropped: a block's own light, or ITEM_LIGHT's. */
    static int itemLight(ItemStack stack)
    {
        if (stack == null)
        {
            return 0;
        }

        int var1 = KirCompat.itemId(stack);

        for (int var2 = 0; var2 < ITEM_LIGHT.length; ++var2)
        {
            if (ITEM_LIGHT[var2][0] == var1)
            {
                return ITEM_LIGHT[var2][1];
            }
        }

        if (KirCompat.item(var1) instanceof ItemBlock)
        {
            Block var3 = KirCompat.block(var1);
            return var3 == null ? 0 : KirCompat.lightValue(var3);
        }

        return 0;
    }

    /** The sources whose light reaches the box (block coordinates, inclusive), or null if none. Render thread. */
    static Source[] sourcesNear(int x0, int y0, int z0, int x1, int y1, int z1)
    {
        Source[] var6 = sources;

        if (var6.length == 0)
        {
            return null;
        }

        ArrayList var7 = null;

        for (int var8 = 0; var8 < var6.length; ++var8)
        {
            Source var9 = var6[var8];
            double var10 = var9.level;

            if (var9.x + var10 >= x0 && var9.x - var10 <= x1 + 1 && var9.y + var10 >= y0 && var9.y - var10 <= y1 + 1 && var9.z + var10 >= z0 && var9.z - var10 <= z1 + 1)
            {
                if (var7 == null)
                {
                    var7 = new ArrayList();
                }

                var7.add(var9);
            }
        }

        return var7 == null ? null : (Source[])var7.toArray(new Source[var7.size()]);
    }

    /** The dynamic light at a point, in sixteenths of a level (0 to 240, as block light is packed in the lightmap). */
    static int lightAt(Source[] near, double x, double y, double z)
    {
        double var7 = 0.0D;

        for (int var9 = 0; var9 < near.length; ++var9)
        {
            Source var10 = near[var9];
            double var11 = var10.x - x;
            double var13 = var10.y - y;
            double var15 = var10.z - z;
            double var17 = (double)var10.level - Math.sqrt(var11 * var11 + var13 * var13 + var15 * var15);

            if (var17 > var7)
            {
                var7 = var17;
            }
        }

        int var19 = (int)(var7 * 16.0D);
        return var19 > 240 ? 240 : var19;
    }

    /** The dynamic light in the block at x, y, z, in sixteenths of a level. */
    static int lightAt(Source[] near, int x, int y, int z)
    {
        return lightAt(near, (double)x + 0.5D, (double)y + 0.5D, (double)z + 0.5D);
    }

//#if MC < 1.0
    /** The brightness of the dynamic light in the block at x, y, z, from the dimension's brightness table. */
    static float brightnessAt(Source[] near, float[] table, int x, int y, int z)
    {
        int var5 = lightAt(near, x, y, z);
        int var6 = var5 >> 4;
        float var7 = table[var6];
        return var6 >= 15 ? var7 : var7 + (table[var6 + 1] - var7) * (float)(var5 & 15) / 16.0F;
    }
//#else
    /** Packed light (IBlockAccess.getLightBrightnessForSkyBlocks) with the dynamic light at x, y, z added. */
    static int addLight(Source[] near, int packedLight, int x, int y, int z)
    {
        int var5 = lightAt(near, x, y, z);
        return var5 > (packedLight & 65535) ? packedLight & -65536 | var5 : packedLight;
    }

    /**
     * Raises the lightmap coordinates RenderManager set for the entity to the dynamic light at its middle; called
     * right before its renderer draws it.
     */
    static void lightEntity(Entity entity, float partialTicks)
    {
        Source[] var2 = sources;

        if (var2.length == 0 || entity == null || KirCompat.boundingBox(entity) == null)
        {
            return;
        }

        int var3 = lightAt(var2, entity.posX, (KirCompat.boundingBox(entity).minY + KirCompat.boundingBox(entity).maxY) * 0.5D, entity.posZ);

        if (var3 <= 0)
        {
            return;
        }

//#if MC < 1.2.4
        int var4 = entity.getEntityBrightnessForRender(partialTicks);
//#else
        int var4 = entity.getBrightnessForRender(partialTicks);
//#endif

        if (var3 > var4 % 65536)
        {
            KirCompat.setLightmapCoords((float)var3, (float)(var4 / 65536));
        }
    }

    /** As lightEntity, for a tile entity after KirCompat.lightTileEntity. */
    static void lightTileEntity(World world, TileEntity tileEntity)
    {
        Source[] var2 = sources;

        if (var2.length == 0)
        {
            return;
        }

        int var3 = KirCompat.tileX(tileEntity);
        int var4 = KirCompat.tileY(tileEntity);
        int var5 = KirCompat.tileZ(tileEntity);
        int var6 = lightAt(var2, var3, var4, var5);

        if (var6 > 0)
        {
//#if MC < 1.8
            int var7 = world.getLightBrightnessForSkyBlocks(var3, var4, var5, 0);
//#else
            int var7 = world.getCombinedLight(new BlockPos(var3, var4, var5), 0);
//#endif

            if (var6 > var7 % 65536)
            {
                KirCompat.setLightmapCoords((float)var6, (float)(var7 / 65536));
            }
        }
    }
//#endif
}
