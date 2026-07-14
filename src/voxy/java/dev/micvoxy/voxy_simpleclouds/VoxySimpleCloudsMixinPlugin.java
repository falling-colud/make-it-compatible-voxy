package dev.micvoxy.voxy_simpleclouds;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy &times; Simple Clouds</b> mixin (atmospheric-cloud restore) on both {@code voxy} and
 * {@code simpleclouds} being present. The event half of this patch ({@link VoxySimpleCloudsPatch}) self-gates via
 * {@code MicVoxy}'s presence check; this plugin does the same for the mixin half.
 */
public final class VoxySimpleCloudsMixinPlugin extends RequiredModsMixinPlugin {

    public VoxySimpleCloudsMixinPlugin() {
        super("Voxy x Simple Clouds (atmospheric clouds)", ModIds.VOXY, ModIds.SIMPLE_CLOUDS);
    }
}
