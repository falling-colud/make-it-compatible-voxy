package dev.micvoxy.voxy_bigwater;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy &times; Big Water</b> patch on both {@code voxy} and {@code bigwater} being present. The patch
 * gives Voxy's LOD terrain the same fluid texture scale Big Water gives the chunks in front of it, so the ocean does
 * not change texture at the render-distance edge.
 */
public final class VoxyBigWaterMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyBigWaterMixinPlugin() {
        super("Voxy x Big Water", ModIds.VOXY, ModIds.BIG_WATER);
    }
}
