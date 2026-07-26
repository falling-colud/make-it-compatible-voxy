package dev.micvoxy.voxy_simpleclouds;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import dev.micvoxy.core.MicVoxyConfig;

/**
 * Rescales the shader fog for the duration of Simple Clouds' render pass, so clouds fade over <em>their own</em> render
 * distance instead of the terrain's.
 *
 * <h2>Why clouds drown in fog</h2>
 *
 * <p>Simple Clouds fogs its clouds with the ordinary shader fog uniforms &mdash; {@code clouds.fsh} does
 * {@code mix(color, FogColor, smoothstep(FogStart, FogEnd, fogDistance))} and its screen-space world-fog pass does the
 * same &mdash; and those uniforms carry the <em>terrain</em> fog. That is fine while clouds sit inside the terrain's
 * fog range, but this mod deliberately drives the cloud render distance from Voxy's (thousands of blocks) while the
 * terrain fog is tuned to close at the LOD data edge, which is much nearer. Every cloud past the terrain fog end is
 * therefore clamped to fully fogged and the whole cloudscape flattens into fog colour.</p>
 *
 * <p>Note the curve itself is already consistent &mdash; Simple Clouds uses the same {@code smoothstep} Sodium does, so
 * nothing needs correcting there. Only the <em>range</em> is wrong for clouds.</p>
 *
 * <h2>What this does</h2>
 *
 * <p>Around the cloud pass the fog is stretched so it closes at the cloud render distance rather than the terrain's:
 * both the start and the end are multiplied by {@code cloudDistance / terrainFogEnd}, which keeps the shape of the fog
 * the user configured and simply spreads it over the distance the clouds actually occupy. A cloud on the far horizon
 * ends up as fogged as terrain on the terrain horizon, and nearer clouds keep their depth instead of all clamping to
 * solid. The original values are restored immediately afterwards, so terrain, sky and everything else are untouched.</p>
 *
 * <p>The stretch only ever pushes the fog <em>out</em>: if the clouds already fall inside the terrain fog range there
 * is nothing to fix and the fog is left exactly as it is.</p>
 */
public final class CloudFogBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static float savedStart;
    private static float savedEnd;
    private static boolean active;

    private static volatile boolean logged;

    /**
     * Swaps in cloud-scaled fog. Must be paired with {@link #pop()}.
     *
     * <p>Not re-entrant, and deliberately so: Simple Clouds runs one cloud pass per frame, and a nested call would
     * capture already-modified values as the "original". A second push while one is active is ignored.</p>
     */
    public static void push() {
        if (active || !MicVoxyConfig.voxySimpleCloudsFogFollowsClouds())
            return;

        final float start = RenderSystem.getShaderFogStart();
        final float end = RenderSystem.getShaderFogEnd();
        if (!Float.isFinite(start) || !Float.isFinite(end) || !(end > start) || end <= 0.0F)
            return; // no usable fog set (or fog effectively off) - leave it alone

        final float cloudDistance = VoxySimpleCloudsPatch.cloudRenderDistanceBlocks();
        if (!(cloudDistance > 0.0F))
            return; // cloud distance not known yet

        final float target = cloudDistance * (MicVoxyConfig.voxySimpleCloudsFogPercent() / 100.0F);
        if (target <= end)
            return; // clouds already sit inside the terrain fog - nothing to stretch

        final float ratio = target / end;
        savedStart = start;
        savedEnd = end;
        active = true;

        RenderSystem.setShaderFogStart(start * ratio);
        RenderSystem.setShaderFogEnd(target);

        if (!logged) {
            logged = true;
            LOGGER.info("[Voxy x Simple Clouds] cloud fog stretched from {}..{} to {}..{} blocks "
                + "({}% of the {}-block cloud render distance), so clouds fade over their own range.",
                Math.round(start), Math.round(end), Math.round(start * ratio), Math.round(target),
                MicVoxyConfig.voxySimpleCloudsFogPercent(), Math.round(cloudDistance));
        }
    }

    /** Restores the terrain fog. Safe to call when {@link #push()} did nothing. */
    public static void pop() {
        if (!active)
            return;
        active = false;
        RenderSystem.setShaderFogStart(savedStart);
        RenderSystem.setShaderFogEnd(savedEnd);
    }

    private CloudFogBridge() {}
}
