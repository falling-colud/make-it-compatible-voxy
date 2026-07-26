package dev.micvoxy.voxy_lodfog;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy LOD fog</b> patch on {@code voxy} being present.
 *
 * <p>Voxy's LOD terrain renders with no fog at all: its blit shader has a fog step, but the pipeline hands it an
 * all-zero fog colour so the step never runs. That is why fog from any mod &mdash; vanilla, Atmospherics, Better Fog
 * &mdash; stops dead at the vanilla render distance and the LOD behind it stays crisp and fully lit. This patch feeds
 * that shader the live fog state, so distant LOD recedes into the fog like the terrain in front of it.</p>
 *
 * <p>Only {@code voxy} is required &mdash; the fix applies to whatever fog the game happens to be using, so it is not
 * tied to any particular fog mod.</p>
 */
public final class VoxyLodFogMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyLodFogMixinPlugin() {
        super("Voxy LOD fog", ModIds.VOXY);
    }
}
