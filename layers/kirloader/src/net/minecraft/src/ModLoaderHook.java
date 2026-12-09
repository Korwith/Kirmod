package net.minecraft.src;

/**
 * The game's profiler while Kirmod's ModLoader is running (see ModLoader.bootstrap): it took over the original's
 * state and passes every call on, so the F3 profiler works as before. Minecraft.runGameLoop opens the same sections
 * every frame, whether profiling is on or not:
 *
 *   root > tick (the game ticks) > render > display (the window update) ... root > gameRenderer (the frame) ...
 *
 * so the first "root" is the first frame (ModLoader.init), "display" is right before the frame is drawn
 * (ModLoader.beforeFrame) and the end of the top "gameRenderer" right after (ModLoader.afterFrame, where
 * EntityRenderer called ModLoader.onTick before 1.6). The game tick has a "gameRenderer" of its own, under "tick".
 */
public class ModLoaderHook extends Profiler
{
    private final String[] sections = new String[64];
    private int depth;

    public void startSection(String par1Str)
    {
        if ("root".equals(par1Str))
        {
            // Only Minecraft.runGameLoop opens "root", at the top: puts the count right if a mod left one open.
            this.depth = 0;
            ModLoader.init();
        }
        else if (this.depth == 2 && "display".equals(par1Str) && "render".equals(this.sections[1]))
        {
            try
            {
                ModLoader.beforeFrame();
            }
            catch (Throwable var3)
            {
                ModLoader.getLogger().severe("Frame hook failed: " + var3);
                var3.printStackTrace();
            }
        }

        if (this.depth < this.sections.length)
        {
            this.sections[this.depth] = par1Str;
        }

        ++this.depth;
        super.startSection(par1Str);
    }

    public void endSection()
    {
        super.endSection();

        if (this.depth > 0)
        {
            --this.depth;
        }

        if (this.depth == 1 && "gameRenderer".equals(this.sections[1]) && "root".equals(this.sections[0]))
        {
            this.sections[1] = null;

            try
            {
                ModLoader.afterFrame();
            }
            catch (Throwable var2)
            {
                ModLoader.getLogger().severe("Tick hook failed: " + var2);
                var2.printStackTrace();
            }
        }
    }
}
