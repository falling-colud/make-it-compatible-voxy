package dev.micvoxy.voxy_lod;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy LOD transition</b> patch on {@code voxy} being present. The patch removes the brief gap where a
 * chunk that just switched from normal rendering to LOD disappears for a moment.
 */
public final class VoxyLodMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyLodMixinPlugin() {
        super("Voxy LOD transition", ModIds.VOXY);
    }
}
