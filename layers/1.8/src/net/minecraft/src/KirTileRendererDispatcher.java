package net.minecraft.src;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.Map;

/**
 * TileEntityRendererDispatcher.instance swapped for a subclass (1.8), for Tile Entity Render Distance and Dynamic
 * Lights' light on tile entities. From 1.8 the dispatcher decides whether a tile entity is near enough to draw
 * (renderTileEntity: 64 blocks, a beacon's beam 256), so the distance is changed there; renderTileEntity is vanilla's
 * with Kirmod's distance and light. Installed with KirRenderGlobal, made without a constructor (TileEntityRendererDispatcher's
 * is private: patches/client/tile-entity-dispatcher-constructor.patch makes it protected only so that this compiles,
 * and the changed class is never shipped), with every field of the original; each tile entity renderer is pointed at
 * it, since they read the camera from their dispatcher.
 */
public class KirTileRendererDispatcher extends TileEntityRendererDispatcher
{
    private static final Field fieldSpecialRenderers = KirUtil.findField(TileEntityRendererDispatcher.class, "mapSpecialRenderers");

    private static boolean failed = false;

    /** Never called: install() makes the instance without a constructor. */
    private KirTileRendererDispatcher()
    {
        super();
    }

    static void install()
    {
        TileEntityRendererDispatcher var0 = TileEntityRendererDispatcher.instance;

        if (failed || var0 == null || var0 instanceof KirTileRendererDispatcher || fieldSpecialRenderers == null)
        {
            return;
        }

        if (var0.getClass() != TileEntityRendererDispatcher.class)
        {
            failed = true;
            KirUtil.log("The tile entity renderer is already changed by another mod (" + var0.getClass().getName() + "), Tile Entity Render Distance is unavailable", (Throwable)null);
            return;
        }

        try
        {
            KirTileRendererDispatcher var1 = (KirTileRendererDispatcher)KirRenderGlobal.allocateInstance(KirTileRendererDispatcher.class);
            KirUtil.copyFields(var0, var1);
            Iterator var2 = ((Map)fieldSpecialRenderers.get(var1)).values().iterator();

            while (var2.hasNext())
            {
                TileEntitySpecialRenderer var3 = (TileEntitySpecialRenderer)var2.next();

                if (var3 != null)
                {
                    var3.setRendererDispatcher(var1);
                }
            }

            TileEntityRendererDispatcher.instance = var1;
        }
        catch (Exception var4)
        {
            failed = true;
            KirUtil.log("Could not hook into the tile entity renderer", var4);
        }
    }

    public void renderTileEntity(TileEntity par1TileEntity, float par2, int par3)
    {
        int var4 = mod_Kirmod.TILE_ENTITY_DISTANCE.getDistance();
        double var5 = par1TileEntity.getMaxRenderDistanceSquared();

        if (var4 > 0)
        {
            // A tile entity vanilla draws further than 64 blocks (a beacon's beam) keeps its own distance if longer.
            double var7 = (double)var4 * (double)var4;
            var5 = var5 > 4096.0D ? Math.max(var7, var5) : var7;
        }

        if (par1TileEntity.getDistanceSq(this.entityX, this.entityY, this.entityZ) < var5)
        {
            int var9 = this.worldObj.getCombinedLight(par1TileEntity.getPos(), 0);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float)(var9 % 65536), (float)(var9 / 65536));
            KirDynamicLights.lightTileEntity(this.worldObj, par1TileEntity);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            BlockPos var10 = par1TileEntity.getPos();
            this.renderTileEntityAt(par1TileEntity, (double)var10.getX() - staticPlayerX, (double)var10.getY() - staticPlayerY, (double)var10.getZ() - staticPlayerZ, par2, par3);
        }
    }
}
