//#if MC < 1.8
package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import org.lwjgl.opengl.GL11;

/**
 * A chunk renderer that builds its chunk itself while Beta Lighting's smooth lighting or Dynamic Lights is on
 * (KirRenderGlobal.buildsChunks), and exactly like vanilla otherwise.
 *
 * updateRenderer() is a copy of vanilla's that reads the chunk through KirCompat.newChunkCache (a KirLitChunkCache,
 * which adds Dynamic Lights' light) and draws it with KirRenderBlocks while Beta's smooth lighting is on. Before 1.2
 * WorldRenderer also takes its size (16; updateRenderer is the same as 1.2's for that size); Beta 1.7.3 doesn't count
 * the bytes drawn.
 * Forge patches this method (render pass and per-block texture hooks, Block.hasTileEntity(metadata) and
 * canRenderInPass), so when Forge is there the copy calls those through reflection, in the same places
 * Forge's version does.
 *
 * KirRenderGlobal.loadRenderers makes these from the vanilla renderers without a constructor, which
 * would allocate GL display lists, by copying every field.
 */
public class KirWorldRenderer extends WorldRenderer
{
    private static final Field fieldGlRenderList = KirUtil.findField(WorldRenderer.class, "glRenderList");
//#if MC < b1.0
    private static final Field fieldTileEntities = KirUtil.findField(WorldRenderer.class, "field_1737_F");
//#else
    private static final Field fieldTileEntities = KirUtil.findField(WorldRenderer.class, "tileEntities");
//#endif
//#if MC >= 1.0
    private static final Field fieldBytesDrawn = KirUtil.findField(WorldRenderer.class, "bytesDrawn");
//#endif
    private static final Field fieldIsInitialized = KirUtil.findField(WorldRenderer.class, "isInitialized");

    /** Forge's hooks, all null without Forge. */
    private static Method beforeRenderPass;
    private static Method afterRenderPass;
    private static Method beforeBlockRender;
    private static Method afterBlockRender;
    private static Method hasTileEntityMeta;
    private static Method canRenderInPass;

    static
    {
        try
        {
            Class var0 = Class.forName("net.minecraftforge.client.ForgeHooksClient");
            beforeRenderPass = var0.getMethod("beforeRenderPass", new Class[] {Integer.TYPE});
            afterRenderPass = var0.getMethod("afterRenderPass", new Class[] {Integer.TYPE});
            beforeBlockRender = var0.getMethod("beforeBlockRender", new Class[] {Block.class, RenderBlocks.class});
            afterBlockRender = var0.getMethod("afterBlockRender", new Class[] {Block.class, RenderBlocks.class});
            hasTileEntityMeta = Block.class.getMethod("hasTileEntity", new Class[] {Integer.TYPE});
            canRenderInPass = Block.class.getMethod("canRenderInPass", new Class[] {Integer.TYPE});
        }
        catch (ClassNotFoundException var1)
        {
            ;
        }
        catch (Exception var2)
        {
            beforeRenderPass = null;
            KirUtil.log("Forge's chunk render hooks not found, Beta Lighting's smooth lighting is unavailable", var2);
        }
    }

//#if MC < 1.0
    private static boolean failed = fieldGlRenderList == null || fieldTileEntities == null || fieldIsInitialized == null;
//#else
    private static boolean failed = fieldGlRenderList == null || fieldTileEntities == null || fieldBytesDrawn == null || fieldIsInitialized == null;
//#endif

    /** Never called: wrap() makes the instance without a constructor. */
    private KirWorldRenderer(World par1World, List par2List, int par3, int par4, int par5, int par6)
    {
//#if MC < 1.2
        super(par1World, par2List, par3, par4, par5, 16, par6);
//#else
        super(par1World, par2List, par3, par4, par5, par6);
//#endif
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
        return beforeRenderPass != null;
    }

//#if MC < b1.0
    public void func_1198_a()
//#else
    public void updateRenderer()
//#endif
    {
        if (failed || !this.needsUpdate || !KirRenderGlobal.buildsChunks())
        {
            this.vanillaUpdate();
            return;
        }

        try
        {
            this.buildChunk();
        }
        catch (Exception var2)
        {
            failed = true;
            KirUtil.log("Could not build a chunk with Beta's smooth lighting or Dynamic Lights, using vanilla's", var2);
            this.needsUpdate = true;
            this.vanillaUpdate();
        }
    }

    private void vanillaUpdate()
    {
//#if MC < b1.0
        super.func_1198_a();
//#else
        super.updateRenderer();
//#endif
    }

    /** Vanilla's (or Forge's) updateRenderer from a KirLitChunkCache, with KirRenderBlocks for Beta's smooth lighting. */
    private void buildChunk() throws Exception
    {
        Tessellator var1 = Tessellator.instance;
        int var2 = fieldGlRenderList.getInt(this);
        List var3 = (List)fieldTileEntities.get(this);
        this.needsUpdate = false;
//#if MC < b1.0
        int var4 = this.field_1761_c;
        int var5 = this.field_1760_d;
        int var6 = this.field_1759_e;
        int var7 = this.field_1761_c + 16;
        int var8 = this.field_1760_d + 16;
        int var9 = this.field_1759_e + 16;
//#else
        int var4 = this.posX;
        int var5 = this.posY;
        int var6 = this.posZ;
        int var7 = this.posX + 16;
        int var8 = this.posY + 16;
        int var9 = this.posZ + 16;
//#endif

        for (int var10 = 0; var10 < 2; ++var10)
        {
            this.skipRenderPass[var10] = true;
        }

        Chunk.isLit = false;
        HashSet var11 = new HashSet();
        var11.addAll(this.tileEntityRenderers);
        this.tileEntityRenderers.clear();
        byte var12 = 1;
        ChunkCache var13 = KirCompat.newChunkCache(this.worldObj, var4 - var12, var5 - var12, var6 - var12, var7 + var12, var8 + var12, var9 + var12);

        if (!KirCompat.isEmptyCache(var13))
        {
            ++chunksUpdated;
            RenderBlocks var14 = mod_Kirmod.BETA_LIGHTING.isSmoothActive() ? new KirRenderBlocks(var13) : new RenderBlocks(var13);
            int var15 = 0;

            for (int var16 = 0; var16 < 2; ++var16)
            {
                boolean var17 = false;
                boolean var18 = false;
                boolean var19 = false;

                for (int var20 = var5; var20 < var8; ++var20)
                {
                    for (int var21 = var6; var21 < var9; ++var21)
                    {
                        for (int var22 = var4; var22 < var7; ++var22)
                        {
                            int var23 = KirCompat.blockIdAt(var13, var22, var20, var21);

                            if (var23 > 0)
                            {
                                if (!var19)
                                {
                                    var19 = true;
                                    GL11.glNewList(var2 + var16, GL11.GL_COMPILE);
                                    GL11.glPushMatrix();
                                    GL11.glTranslatef((float)this.posXClip, (float)this.posYClip, (float)this.posZClip);
                                    float var24 = 1.000001F;
                                    GL11.glTranslatef(-8.0F, -8.0F, -8.0F);
                                    GL11.glScalef(var24, var24, var24);
                                    GL11.glTranslatef(8.0F, 8.0F, 8.0F);

                                    if (hasForge())
                                    {
                                        beforeRenderPass.invoke((Object)null, new Object[] {Integer.valueOf(var16)});
                                    }

                                    var1.startDrawingQuads();
//#if MC < b1.0
                                    KirCompat.setTranslation(var1, (double)(-this.field_1761_c), (double)(-this.field_1760_d), (double)(-this.field_1759_e));
//#else
                                    KirCompat.setTranslation(var1, (double)(-this.posX), (double)(-this.posY), (double)(-this.posZ));
//#endif
                                }

                                Block var25 = KirCompat.block(var23);

                                if (var25 != null)
                                {
                                    if (var16 == 0 && this.hasTileEntity(var25, var13, var22, var20, var21))
                                    {
                                        TileEntity var26 = KirCompat.tileEntityAt(var13, var22, var20, var21);

                                        if (KirCompat.hasSpecialRenderer(var26))
                                        {
                                            this.tileEntityRenderers.add(var26);
                                        }
                                    }

                                    int var27 = var25.getRenderBlockPass();

                                    if (hasForge())
                                    {
                                        if (var27 > var16)
                                        {
                                            var17 = true;
                                        }

                                        if (((Boolean)canRenderInPass.invoke(var25, new Object[] {Integer.valueOf(var16)})).booleanValue())
                                        {
                                            beforeBlockRender.invoke((Object)null, new Object[] {var25, var14});
                                            var18 |= var14.renderBlockByRenderType(var25, var22, var20, var21);
                                            afterBlockRender.invoke((Object)null, new Object[] {var25, var14});
                                        }
                                    }
                                    else if (var27 != var16)
                                    {
                                        var17 = true;
                                    }
                                    else
                                    {
                                        var18 |= var14.renderBlockByRenderType(var25, var22, var20, var21);
                                    }
                                }
                            }
                        }
                    }
                }

                if (var19)
                {
                    if (hasForge())
                    {
                        afterRenderPass.invoke((Object)null, new Object[] {Integer.valueOf(var16)});
                    }

//#if MC < 1.0
                    var1.draw();
//#else
                    var15 += var1.draw();
//#endif
                    GL11.glPopMatrix();
                    GL11.glEndList();
                    KirCompat.setTranslation(var1, 0.0D, 0.0D, 0.0D);
                }
                else
                {
                    var18 = false;
                }

                if (var18)
                {
                    this.skipRenderPass[var16] = false;
                }

                if (!var17)
                {
                    break;
                }
            }

//#if MC >= 1.0
            fieldBytesDrawn.setInt(this, var15);
//#endif
        }

        HashSet var28 = new HashSet();
        var28.addAll(this.tileEntityRenderers);
        var28.removeAll(var11);
        var3.addAll(var28);
        var11.removeAll(this.tileEntityRenderers);
        var3.removeAll(var11);
        this.isChunkLit = Chunk.isLit;
        fieldIsInitialized.setBoolean(this, true);
    }

    private boolean hasTileEntity(Block block, ChunkCache access, int x, int y, int z) throws Exception
    {
        if (hasForge())
        {
            return ((Boolean)hasTileEntityMeta.invoke(block, new Object[] {Integer.valueOf(access.getBlockMetadata(x, y, z))})).booleanValue();
        }

        return KirCompat.hasTileEntity(block);
    }
}
//#endif
