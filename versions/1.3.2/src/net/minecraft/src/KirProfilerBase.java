package net.minecraft.src;

/**
 * Profiler with the members that were renamed under the same name in every version (Minecraft 1.3.2 copy).
 */
public class KirProfilerBase extends Profiler
{
    /** The name of the innermost section being profiled. */
    protected String lastSectionName()
    {
        return super.func_76322_c();
    }

    public String func_76322_c()
    {
        return this.lastSectionName();
    }
}
