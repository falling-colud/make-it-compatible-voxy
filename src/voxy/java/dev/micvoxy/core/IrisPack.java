package dev.micvoxy.core;

import net.neoforged.fml.ModList;

/**
 * Cross-module answer to "is an Iris shaderpack rendering right now" that is safe to call when Iris is not installed.
 *
 * <p>Modules that do not require Iris (e.g. {@code sable_render}) still need to adapt their behaviour when a pack is
 * active - rewriting projection or depth state mid-frame breaks a pack's screen-space reconstruction. They cannot
 * touch Iris classes directly without making Iris a hard dependency, so this helper gates the query on the mod being
 * loaded and only then defers to {@link dev.micvoxy.core.IrisShaders} (whose render-thread-cached
 * sample is safe to read from anywhere). When Iris is absent the class carrying the Iris API reference is never
 * initialised.</p>
 */
public final class IrisPack {

    private IrisPack() {}

    private static Boolean irisLoaded;

    /** @return {@code true} while Iris is installed <em>and</em> a shaderpack is actively rendering. */
    public static boolean inUse() {
        Boolean loaded = irisLoaded;
        if (loaded == null)
            irisLoaded = loaded = ModList.get().isLoaded(ModIds.IRIS);
        return loaded && dev.micvoxy.core.IrisShaders.packInUse();
    }
}
