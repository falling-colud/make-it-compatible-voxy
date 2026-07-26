package dev.micvoxy.voxy_betterfog;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Voxy &times; Better Fog</b> patch on both {@code voxy} and {@code betterfog} being present.
 *
 * <p>Better Fog closes its fog on the last <em>vanilla</em> render ring (it derives the fog end from
 * {@code getEffectiveRenderDistance() * 16} to hide the world edge), which walls off everything Voxy draws beyond
 * that. When both mods are installed the patch makes Better Fog treat Voxy's LOD edge as the world edge instead, so
 * the fog carries across the vanilla&rarr;LOD boundary and closes at Voxy's far distance rather than at vanilla
 * render distance.</p>
 *
 * <p>Better Fog 1.x and 2.x keep that read in different classes, so the config ships a mixin for each
 * ({@code FogEngineMixin} and {@code BetterFogProcedureMixin}) and whichever matches the installed build applies; the
 * other logs a missing-target warning and is skipped.</p>
 */
public final class VoxyBetterFogMixinPlugin extends RequiredModsMixinPlugin {

    public VoxyBetterFogMixinPlugin() {
        super("Voxy x Better Fog", ModIds.VOXY, ModIds.BETTER_FOG);
    }
}
