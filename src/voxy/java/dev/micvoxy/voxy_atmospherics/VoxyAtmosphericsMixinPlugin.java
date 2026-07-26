package dev.micvoxy.voxy_atmospherics;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy &times; Atmospherics</b> patch on both {@code voxy} and {@code atmospherics} being present.
 *
 * <p>Atmospherics fogs to full opacity at a fixed block distance (150 by default), while Voxy's LOD terrain renders
 * with no fog at all &mdash; so distant LOD appears crisp and fully lit directly behind a wall of fog. When both mods
 * are installed the patch stretches Atmospherics' fog curve across Voxy's LOD distance, so the fog is near zero where
 * the unfogged LOD takes over and closes at the LOD horizon instead.</p>
 */
public final class VoxyAtmosphericsMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyAtmosphericsMixinPlugin() {
        super("Voxy x Atmospherics", ModIds.VOXY, ModIds.ATMOSPHERICS);
    }
}
