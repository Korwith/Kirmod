package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

/**
 * The lines of modern Minecraft's debug screen (F3) that Beta 1.0 to 1.7.10 lack, drawn on the right under the game's
 * memory lines: block and chunk position, facing as a compass direction, light, biome, day, and the block or entity
 * the crosshair is on. 1.8's debug screen has them itself (Alpha has no debug screen). Also what F3 + C and F3 + I
 * (KirF3Keybinds) copy.
 */
public class KirF3Info
{
    private static final String[] DIRECTIONS = {"south (Towards positive Z)", "west (Towards negative X)", "north (Towards negative Z)", "east (Towards positive X)"};

    /** Draws the lines while the debug screen is on (from mod_Kirmod, after the frame is drawn). */
    static void draw(Minecraft mc)
    {
//#if MC >= b1.0 && MC < 1.8
        if (!KirCompat.showDebugInfo(mc) || KirCompat.hideGUI(mc) || mc.theWorld == null || mc.thePlayer == null)
        {
            return;
        }

        if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiKirmodPaused))
        {
            return;
        }

        List var1 = lines(mc);
        KirCompat.setupOverlay(mc);
        int var2 = KirCompat.scaledResolution(mc).getScaledWidth();
        FontRenderer var3 = mc.fontRenderer;

        for (int var4 = 0; var4 < var1.size(); ++var4)
        {
            String var5 = (String)var1.get(var4);
            var3.drawStringWithShadow(var5, var2 - var3.getStringWidth(var5) - 2, 32 + var4 * 10, 14737632);
        }
//#endif
    }

//#if MC >= b1.0 && MC < 1.8
    private static List lines(Minecraft mc)
    {
        List var1 = new ArrayList();
        EntityPlayer var2 = mc.thePlayer;
        World var3 = mc.theWorld;
        int var4 = MathHelper.floor_double(var2.posX);
        int var5 = MathHelper.floor_double(feetY(var2));
        int var6 = MathHelper.floor_double(var2.posZ);

        var1.add("Block: " + var4 + " " + var5 + " " + var6);
        var1.add("Chunk: " + (var4 & 15) + " " + (var5 & 15) + " " + (var6 & 15) + " in " + (var4 >> 4) + " " + (var5 >> 4) + " " + (var6 >> 4));

        float var7 = wrapDegrees(var2.rotationYaw);
        int var8 = MathHelper.floor_double((double)(var2.rotationYaw * 4.0F / 360.0F) + 0.5D) & 3;
        var1.add(String.format(Locale.ROOT, "Facing: %s (%.1f / %.1f)", new Object[] {DIRECTIONS[var8], Float.valueOf(var7), Float.valueOf(wrapDegrees(var2.rotationPitch))}));

        if (var5 >= 0 && var3.blockExists(var4, var5, var6))
        {
            int var9 = var3.getSavedLightValue(EnumSkyBlock.Sky, var4, var5, var6);
            int var10 = var3.getSavedLightValue(EnumSkyBlock.Block, var4, var5, var6);
            var1.add("Light: " + var3.getBlockLightValue(var4, var5, var6) + " (" + var9 + " sky, " + var10 + " block)");
//#if MC < 1.2
            BiomeGenBase var11 = var3.getWorldChunkManager().getBiomeGenAt(var4, var6);
//#elif MC < 1.2.4
            BiomeGenBase var11 = var3.func_48454_a(var4, var6);
//#else
            BiomeGenBase var11 = var3.getBiomeGenForCoords(var4, var6);
//#endif

            if (var11 != null)
            {
                var1.add("Biome: " + var11.biomeName);
            }
        }

//#if MC < 1.3
        long var12 = KirCompat.worldTime(var3);
//#else
        long var12 = var3.getWorldTime();
//#endif
        var1.add("Day " + var12 / 24000L);

        String var14 = describeTarget(mc);

        if (var14 != null)
        {
            var1.add("");
            var1.add("Targeted " + var14);
        }

        return var1;
    }
//#endif

    /** The feet's height (from Beta to 1.7 the player's posY is at the eyes in a client world). */
    static double feetY(Entity entity)
    {
//#if MC >= b1.0
        return KirCompat.boundingBox(entity).minY;
//#else
        return entity.boundingBox.minY;
//#endif
    }

    /** An angle in -180..180, as modern Minecraft shows yaw. */
    static float wrapDegrees(float angle)
    {
        angle %= 360.0F;

        if (angle >= 180.0F)
        {
            angle -= 360.0F;
        }

        if (angle < -180.0F)
        {
            angle += 360.0F;
        }

        return angle;
    }

    /** The block or entity under the crosshair ("Block: 1:0 at 10, 64, -3"), or null. */
    static String describeTarget(Minecraft mc)
    {
//#if MC >= b1.0
        MovingObjectPosition var1 = mc.objectMouseOver;

        if (var1 == null || mc.theWorld == null)
        {
            return null;
        }

        if (KirCompat.isBlockHit(var1))
        {
//#if MC < 1.8
            int var2 = var1.blockX;
            int var3 = var1.blockY;
            int var4 = var1.blockZ;
            int var5 = mc.theWorld.getBlockMetadata(var2, var3, var4);
//#if MC < 1.7
            String var6 = String.valueOf(KirCompat.blockIdAt(mc.theWorld, var2, var3, var4));
//#else
            String var6 = Block.blockRegistry.getNameForObject(mc.theWorld.getBlock(var2, var3, var4));
//#endif
//#else
            BlockPos var7 = var1.getBlockPos();
            int var2 = var7.getX();
            int var3 = var7.getY();
            int var4 = var7.getZ();
            IBlockState var8 = mc.theWorld.getBlockState(var7);
            String var6 = String.valueOf(Block.blockRegistry.getNameForObject(var8.getBlock()));
            int var5 = var8.getBlock().getMetaFromState(var8);
//#endif
            return "Block: " + var6 + ":" + var5 + " at " + var2 + ", " + var3 + ", " + var4;
        }

        if (var1.entityHit != null)
        {
            Entity var9 = var1.entityHit;
            String var10 = EntityList.getEntityString(var9);
            return "Entity: " + (var10 != null ? var10 : var9.getClass().getSimpleName()) + " at " + MathHelper.floor_double(var9.posX) + ", " + MathHelper.floor_double(feetY(var9)) + ", " + MathHelper.floor_double(var9.posZ);
        }
//#endif

        return null;
    }
}
