package dev.micvoxy.voxy_littletiles;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy &times; LittleTiles LOD</b> patch on both {@code voxy} and {@code littletiles} being present.
 * The patch makes Voxy's built-in LittleTiles-in-LOD support configurable: whether LittleTiles blocks are baked into
 * the LOD at all, and how full a block must be before it is (see {@code voxy_littletiles} in the client config).
 */
public final class VoxyLittleTilesMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyLittleTilesMixinPlugin() {
        super("Voxy x LittleTiles LOD", ModIds.VOXY, ModIds.LITTLETILES);
    }
}
