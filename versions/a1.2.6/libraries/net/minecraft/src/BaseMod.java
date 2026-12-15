package net.minecraft.src;

import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;

/**
 * Compiles Kirmod against Risugami's ModLoader for Alpha 1.2.6 (build 2) without it being decompiled: never shipped
 * ("libraries" in omnimcp.json), the player's own ModLoader is used. MCP 2.5's RetroGuard script doesn't know ModLoader,
 * so decompiling a jar with it renames its methods (func_100039_OSDHook) and reobfuscation never names them back: a
 * mod built that way would call methods that don't exist in game. These are the real names and signatures (javap).
 */
public abstract class BaseMod
{
    public void AddEntityID()
    {
    }

    public int AddFuel(int id)
    {
        return 0;
    }

    public void AddRecipes(CraftingManager recipes)
    {
    }

    public void AddRenderer(Map renderers)
    {
    }

    public int AddSmelting(int id)
    {
        return -1;
    }

    public void GenerateNether(World world, Random random, int x, int z)
    {
    }

    public void GenerateSurface(World world, Random random, int x, int z)
    {
    }

    public GuiScreen OpenModGUI(EntityPlayerSP player, Object type)
    {
        return null;
    }

    public void OSDHook(Minecraft mc)
    {
    }

    public void RegisterBlocks(List blocks)
    {
    }

    public void RegisterTextureOverrides()
    {
    }

    public void RegisterAnimation(Minecraft mc)
    {
    }

    public void RegisterTileEntity()
    {
    }
}
