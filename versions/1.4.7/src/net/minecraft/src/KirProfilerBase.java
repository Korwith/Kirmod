package net.minecraft.src;

/**
 * Profiler with the members that were renamed under the same name in every version (Minecraft 1.4.7 copy).
 */
public class KirProfilerBase extends Profiler
{
    /** The name of the innermost section being profiled. */
    protected String lastSectionName()
    {
        return super.getNameOfLastSection();
    }

    public String getNameOfLastSection()
    {
        return this.lastSectionName();
    }
}
