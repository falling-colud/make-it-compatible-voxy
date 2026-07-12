package dev.micvoxy.voxy_iris;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the clouds-behind-LOD-under-shaders mixin (part of Voxy &times; Simple Clouds) on both {@code voxy} and
 * {@code iris} being present.
 */
public final class VoxyIrisMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyIrisMixinPlugin() {
        super("Voxy x Simple Clouds (shaders)", ModIds.VOXY, ModIds.IRIS);
    }
}
