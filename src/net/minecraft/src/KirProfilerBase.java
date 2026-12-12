//#if MC >= 1.3
package net.minecraft.src;

/**
 * Profiler with the members that were renamed under the same name in every version.
 */
public class KirProfilerBase extends Profiler
{
    /** The name of the innermost section being profiled. */
    protected String lastSectionName()
    {
//#if MC < 1.4
        return super.func_76322_c();
//#else
        return super.getNameOfLastSection();
//#endif
    }

//#if MC < 1.4
    public String func_76322_c()
//#else
    public String getNameOfLastSection()
//#endif
    {
        return this.lastSectionName();
    }
}
//#endif
