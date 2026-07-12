package dev.micvoxy.voxy_littletiles;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy &times; LittleTiles LODs</b> patch on both {@code voxy} and {@code littletiles} being present.
 * The patch makes LittleTiles blocks show up in Voxy's LOD terrain instead of leaving holes (see
 * {@link LittleTilesLodSampler}).
 */
public final class VoxyLittleTilesMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyLittleTilesMixinPlugin() {
        super("Voxy x LittleTiles LODs", ModIds.VOXY, ModIds.LITTLETILES);
    }
}
