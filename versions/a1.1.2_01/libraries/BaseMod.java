
import java.util.List;
import java.util.Map;

/**
 * Compiles Kirmod against Risugami's ModLoader for Alpha 1.1.2_01 without it being decompiled: never shipped
 * ("libraries" in omnimcp.json), the player's own ModLoader is used. RevEng's RetroGuard script doesn't know ModLoader,
 * so decompiling a jar with it renames its methods (func_109_AddAllRenderers) and reobfuscation never names them back: a
 * mod built that way would call methods that don't exist in game. These are the real names and signatures (javap).
 */
public abstract class BaseMod
{
    public void AddRecipes(CraftingManager recipes)
    {
    }

    public void RegisterBlocks(List blocks)
    {
    }

    public void AddRenderer(Map renderers)
    {
    }

    public void AddEntityID()
    {
    }

    public int AddSmelting(int id)
    {
        return -1;
    }

    public int AddFuel(int id)
    {
        return 0;
    }
}
