package dev.micvoxy.voxy_lodfog.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * Rewrites Voxy's LOD fog from a <b>linear</b> falloff to the same <b>smoothstep</b> falloff Sodium uses, so the fog on
 * the LOD and the fog on the normal chunks match and the seam between them disappears.
 *
 * <h2>Why they didn't match before</h2>
 *
 * <p>Feeding Voxy the same fog start, end and colour as the normal chunks is not enough, because the two use different
 * <em>curves</em>. Sodium's terrain fog ({@code assets/sodium/shaders/include/fog.glsl}) is</p>
 *
 * <pre>smoothstep(fogStart, fogEnd, fragDistance)</pre>
 *
 * <p>while Voxy's LOD blit ({@code blit_texture_depth_cutout.frag}) is a plain linear ramp</p>
 *
 * <pre>clamp(fma(length(point.xyz), endParams.x, endParams.y), 0, endParams.z)</pre>
 *
 * <p>which evaluates to the linear factor {@code (dist - start) / (end - start)}. Linear and smoothstep agree only at
 * the two ends and the midpoint; in between they diverge by up to ~10% opacity. Right at the vanilla&rarr;LOD boundary
 * &mdash; a quarter of the way into the fog for a typical setup &mdash; Sodium shows ~14% while Voxy shows ~24%, a
 * visible step exactly where the two meet. (The distance basis is already reconciled: Sodium's {@code getFragDistance}
 * honours the fog shape, and {@link FogRendererShapeMixin} forces it spherical to match Voxy's {@code length(...)}.)</p>
 *
 * <h2>The rewrite</h2>
 *
 * <p>Voxy builds every shader through one method, {@code ShaderLoader.parse(String)}, which returns the final GLSL
 * source. This injects at its return and wraps Voxy's linear factor in {@code smoothstep(0.0, 1.0, ...)}. Because
 * {@code smoothstep(start, end, dist)} is identically {@code smoothstep(0, 1, (dist - start) / (end - start))}, the LOD
 * now applies the <em>exact</em> same fog curve Sodium does over the same distance &mdash; the two are computed the
 * same way and the seam has nothing left to expose.</p>
 *
 * <p>The replacement is a targeted string swap on the one shader that carries this expression; every other shader
 * passes through untouched. If a future Voxy reshapes the line so the match fails, the swap simply doesn't happen (the
 * LOD falls back to linear fog, i.e. today's behaviour) rather than breaking &mdash; the one-time log line says which
 * way it went. The change is inert whenever the LOD fog is off, since Voxy then feeds a zero fog alpha and the whole
 * fog branch is skipped.</p>
 */
@Mixin(targets = "me.cortex.voxy.client.core.gl.shader.ShaderLoader", remap = false)
public abstract class ShaderLoaderFogCurveMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Voxy's linear LOD-fog factor, verbatim from {@code blit_texture_depth_cutout.frag}. */
    private static final String VOXY_LINEAR_FOG =
        "clamp(fma(length(point.xyz),endParams.x,endParams.y),0,endParams.z)";

    /** Logged once so a bug report shows whether the smoothstep rewrite actually took. */
    private static volatile boolean logged;

    @Inject(method = "parse(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true, require = 0)
    private static void voxyLodFog$smoothstepFog(final String id, final CallbackInfoReturnable<String> cir) {
        final String source = cir.getReturnValue();
        if (source == null || !source.contains(VOXY_LINEAR_FOG))
            return;

        cir.setReturnValue(source.replace(VOXY_LINEAR_FOG, "smoothstep(0.0, 1.0, " + VOXY_LINEAR_FOG + ")"));
        if (!logged) {
            logged = true;
            LOGGER.info("[Make it Compatible: Voxy]   patch 'Voxy LOD fog' rewrote Voxy's LOD fog to smoothstep "
                + "so it matches Sodium's terrain fog curve (removes the vanilla->LOD fog seam).");
        }
    }
}
