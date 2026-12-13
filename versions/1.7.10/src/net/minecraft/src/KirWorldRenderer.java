package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * A chunk renderer that builds its chunk itself while Beta Lighting's smooth lighting or Dynamic Lights is on
 * (KirRenderGlobal.buildsChunks), and exactly like vanilla otherwise (Minecraft 1.7.10 copy).
 *
 * updateRenderer is a copy of 1.7.10's that reads the chunk through KirCompat.newChunkCache (a KirLitChunkCache, which
 * adds Dynamic Lights' light) and draws it with KirRenderBlocks while Beta's smooth lighting is on. It opens and closes
 * each pass with vanilla's own preRenderBlocks and postRenderBlocks, so the water pass keeps the vertex state 1.7 sorts
 * its faces by as the viewer moves (updateRendererSort). Forge patches this method; under Forge the copy is not used
 * and Beta's smooth lighting is unavailable (Dynamic Lights then lights only chunks Multi-Core Chunks builds).
 *
 * KirRenderGlobal.loadRenderers makes these from the vanilla renderers without a constructor, which would allocate GL
 * display lists, by copying every field.
 */
public class KirWorldRenderer extends WorldRenderer
{
    private static final Field fieldTileEntities = KirUtil.findField(WorldRenderer.class, "tileEntities");
    private static final Field fieldBytesDrawn = KirUtil.findField(WorldRenderer.class, "bytesDrawn");
    private static final Field fieldIsInitialized = KirUtil.findField(WorldRenderer.class, "isInitialized");
    private static final Field fieldVertexState = KirUtil.findField(WorldRenderer.class, "vertexState");
    private static final Method methodPreRender = KirUtil.findMethod(WorldRenderer.class, "preRenderBlocks", new Class[] {Integer.TYPE});
    private static final Method methodPostRender = KirUtil.findMethod(WorldRenderer.class, "postRenderBlocks", new Class[] {Integer.TYPE, EntityLivingBase.class});

    private static boolean failed = fieldTileEntities == null || fieldBytesDrawn == null || fieldIsInitialized == null || fieldVertexState == null || methodPreRender == null || methodPostRender == null || hasForge();

    /** Never called: wrap() makes the instance without a constructor. */
    private KirWorldRenderer(World par1World, List par2List, int par3, int par4, int par5, int par6)
    {
        super(par1World, par2List, par3, par4, par5, par6);
    }

    /** A KirWorldRenderer with renderer's state, which it replaces; renderer itself if that fails. */
    static WorldRenderer wrap(WorldRenderer renderer) throws Exception
    {
        if (renderer == null || renderer instanceof KirWorldRenderer)
        {
            return renderer;
        }

        KirWorldRenderer var1 = (KirWorldRenderer)KirRenderGlobal.allocateInstance(KirWorldRenderer.class);
        KirUtil.copyFields(renderer, var1);
        return var1;
    }

    private static boolean hasForge()
    {
        try
        {
            Class.forName("net.minecraftforge.client.ForgeHooksClient");
            return true;
        }
        catch (Throwable var1)
        {
            return false;
        }
    }

    public void updateRenderer(EntityLivingBase par1EntityLivingBase)
    {
        if (failed || !this.needsUpdate || !KirRenderGlobal.buildsChunks())
        {
            super.updateRenderer(par1EntityLivingBase);
            return;
        }

        try
        {
            this.buildChunk(par1EntityLivingBase);
        }
        catch (Exception var3)
        {
            failed = true;
            KirUtil.log("Could not build a chunk with Beta's smooth lighting or Dynamic Lights, using vanilla's", var3);
            this.needsUpdate = true;
            super.updateRenderer(par1EntityLivingBase);
        }
    }

    /** Vanilla 1.7.10's updateRenderer with KirRenderBlocks. */
    private void buildChunk(EntityLivingBase viewer) throws Exception
    {
        List var2 = (List)fieldTileEntities.get(this);
        this.needsUpdate = false;
        int var3 = this.posX;
        int var4 = this.posY;
        int var5 = this.posZ;
        int var6 = this.posX + 16;
        int var7 = this.posY + 16;
        int var8 = this.posZ + 16;

        for (int var9 = 0; var9 < 2; ++var9)
        {
            this.skipRenderPass[var9] = true;
        }

        Chunk.isLit = false;
        HashSet var10 = new HashSet();
        var10.addAll(this.tileEntityRenderers);
        this.tileEntityRenderers.clear();
        EntityLivingBase var11 = Minecraft.getMinecraft().renderViewEntity;
        int var12 = MathHelper.floor_double(var11.posX);
        int var13 = MathHelper.floor_double(var11.posY);
        int var14 = MathHelper.floor_double(var11.posZ);
        ChunkCache var15 = KirCompat.newChunkCache(this.worldObj, var3 - 1, var4 - 1, var5 - 1, var6 + 1, var7 + 1, var8 + 1);

        if (!var15.extendedLevelsInChunkCache())
        {
            ++chunksUpdated;
            RenderBlocks var16 = mod_Kirmod.BETA_LIGHTING.isSmoothActive() ? new KirRenderBlocks(var15) : new RenderBlocks(var15);
            fieldBytesDrawn.setInt(this, 0);
            fieldVertexState.set(this, (Object)null);

            for (int var17 = 0; var17 < 2; ++var17)
            {
                boolean var18 = false;
                boolean var19 = false;
                boolean var20 = false;

                for (int var21 = var4; var21 < var7; ++var21)
                {
                    for (int var22 = var5; var22 < var8; ++var22)
                    {
                        for (int var23 = var3; var23 < var6; ++var23)
                        {
                            Block var24 = var15.getBlock(var23, var21, var22);

                            if (var24.getMaterial() != Material.air)
                            {
                                if (!var20)
                                {
                                    var20 = true;
                                    methodPreRender.invoke(this, new Object[] {Integer.valueOf(var17)});
                                }

                                if (var17 == 0 && var24.hasTileEntity())
                                {
                                    TileEntity var25 = var15.getTileEntity(var23, var21, var22);

                                    if (KirCompat.hasSpecialRenderer(var25))
                                    {
                                        this.tileEntityRenderers.add(var25);
                                    }
                                }

                                int var26 = var24.getRenderBlockPass();

                                if (var26 > var17)
                                {
                                    var18 = true;
                                }
                                else if (var26 == var17)
                                {
                                    var19 |= var16.renderBlockByRenderType(var24, var23, var21, var22);

                                    if (var24.getRenderType() == 0 && var23 == var12 && var21 == var13 && var22 == var14)
                                    {
                                        var16.setRenderFromInside(true);
                                        var16.setRenderAllFaces(true);
                                        var16.renderBlockByRenderType(var24, var23, var21, var22);
                                        var16.setRenderFromInside(false);
                                        var16.setRenderAllFaces(false);
                                    }
                                }
                            }
                        }
                    }
                }

                if (var19)
                {
                    this.skipRenderPass[var17] = false;
                }

                if (var20)
                {
                    methodPostRender.invoke(this, new Object[] {Integer.valueOf(var17), viewer});
                }

                if (!var18)
                {
                    break;
                }
            }
        }

        HashSet var27 = new HashSet();
        var27.addAll(this.tileEntityRenderers);
        var27.removeAll(var10);
        var2.addAll(var27);
        var10.removeAll(this.tileEntityRenderers);
        var2.removeAll(var10);
        this.isChunkLit = Chunk.isLit;
        fieldIsInitialized.setBoolean(this, true);
    }
}
