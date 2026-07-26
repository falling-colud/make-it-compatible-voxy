package dev.micvoxy.voxy_simpleclouds;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

import dev.micvoxy.core.MicVoxyConfig;
import dev.micvoxy.core.VoxyBridge;

import dev.nonamecrackers2.simpleclouds.api.client.event.ModifyCloudRenderDistanceEvent;
import dev.nonamecrackers2.simpleclouds.client.event.impl.DetermineCloudRenderPipelineEvent;
import dev.nonamecrackers2.simpleclouds.client.renderer.pipeline.CloudsRenderPipeline;

/**
 * <b>Voxy &times; Simple Clouds</b> patch (client only). Registered on the NeoForge game event bus only when both
 * {@code voxy} and {@code simpleclouds} are present, so its references to both mods' classes are always safe.
 *
 * <p>Two seams, both first-party Simple Clouds events fired every frame:</p>
 * <ul>
 *   <li><b>Render distance</b> &mdash; {@link ModifyCloudRenderDistanceEvent} sets the far extent of cloud
 *       rendering (in blocks). We set it to Voxy's effective render distance so clouds reach as far as the LOD
 *       terrain. Simple Clouds clamps this to the cloud area's geometric maximum (set by its Level Of Detail
 *       option), so very large Voxy distances are capped there.</li>
 *   <li><b>Depth / occlusion</b> &mdash; {@link DetermineCloudRenderPipelineEvent} lets us pick the cloud render
 *       pipeline. We force {@link CloudsRenderPipeline#SHADER_SUPPORT}, which draws the clouds <em>after</em>
 *       terrain and depth-tests them against the main framebuffer. Voxy blits its LOD-terrain depth into that same
 *       main/vanilla depth buffer during the terrain pass, so the clouds are then correctly occluded by distant
 *       LOD terrain. (When an Iris shaderpack is active Simple Clouds already selects this pipeline; forcing it
 *       makes the behaviour identical with or without shaders.)</li>
 * </ul>
 */
public final class VoxySimpleCloudsPatch {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static int lastLoggedDistance = -1;

    /**
     * True for the current frame when we overrode a <em>non</em>-{@code SHADER_SUPPORT} pipeline (i.e. Simple Clouds
     * would have used {@code DEFAULT}/DH: no Iris shaderpack driving the choice) up to {@code SHADER_SUPPORT} for
     * behind-LOD occlusion. In that case the cloud draw must be relocated from the {@code afterLevel} phase (after
     * vanilla weather) to {@code beforeWeather}, or rain renders behind the clouds - see
     * {@link dev.micvoxy.voxy_simpleclouds.mixin.SimpleCloudsRendererMixin}. Reset every frame by the pipeline event.
     */
    private static volatile boolean forcedNonShaderShaderSupport;

    /**
     * The cloud render distance in blocks actually in force this frame &mdash; ours when we drive it, otherwise Simple
     * Clouds' own. Recorded so {@link dev.micvoxy.voxy_simpleclouds.CloudFogBridge} can scale the fog to the distance
     * the clouds are really drawn over. {@code -1} until the event has fired at least once.
     */
    private static volatile float cloudRenderDistanceBlocks = -1.0F;

    private VoxySimpleCloudsPatch() {}

    /** @return the cloud render distance in blocks in force this frame, or {@code -1} if not known yet. */
    public static float cloudRenderDistanceBlocks() {
        return cloudRenderDistanceBlocks;
    }

    /**
     * @return whether this frame's {@code SHADER_SUPPORT} pipeline is one we forced over a non-shader default. When a
     *         shaderpack is active Simple Clouds already selects {@code SHADER_SUPPORT} itself, so we leave its cloud
     *         phase timing (and Iris' own weather compositing) alone and this returns {@code false}.
     */
    public static boolean forcedNonShaderShaderSupport() {
        return forcedNonShaderShaderSupport;
    }

    /** Drive Simple Clouds' render distance from Voxy's. Runs LAST so it has the final say over the value. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onModifyCloudRenderDistance(final ModifyCloudRenderDistanceEvent event) {
        try {
            applyCloudRenderDistance(event);
        } finally {
            // Whatever the final value is - ours, or Simple Clouds' own when we don't drive it - remember it so the
            // cloud fog can be scaled to the distance the clouds actually span. We run at LOWEST priority, so by here
            // every other handler has had its say.
            cloudRenderDistanceBlocks = event.getRenderDistance();
        }
    }

    private static void applyCloudRenderDistance(final ModifyCloudRenderDistanceEvent event) {
        if (!MicVoxyConfig.voxySimpleCloudsMatchDistance())
            return;
        final int voxyBlocks = VoxyBridge.renderDistanceBlocks();
        if (voxyBlocks <= 0)
            return; // Voxy not ready / no world - leave Simple Clouds' own value untouched
        final int percent = MicVoxyConfig.voxySimpleCloudsRenderPercent();
        int target = Math.max(1, (int) Math.round(voxyBlocks * (percent / 100.0)));
        final int cap = MicVoxyConfig.voxySimpleCloudsMaxBlocks();
        final boolean capped = cap > 0 && target > cap;
        if (capped)
            target = cap;
        event.setRenderDistance(target);
        if (target != lastLoggedDistance) {
            lastLoggedDistance = target;
            if (capped)
                LOGGER.info("[Voxy x Simple Clouds] cloud render distance set to {} blocks (capped; {}% of Voxy's {}).",
                        target, percent, voxyBlocks);
            else
                LOGGER.info("[Voxy x Simple Clouds] cloud render distance set to {} blocks ({}% of Voxy's {}).",
                        target, percent, voxyBlocks);
        }
    }

    /** Force the depth-tested, draw-after-terrain pipeline so clouds sit behind Voxy LOD terrain. */
    @SubscribeEvent
    public static void onDetermineRenderPipeline(final DetermineCloudRenderPipelineEvent event) {
        // Reset each frame; only set true below when we actually force the pipeline over a non-shader default.
        forcedNonShaderShaderSupport = false;
        if (!MicVoxyConfig.voxySimpleCloudsBehindLod())
            return;
        final CloudsRenderPipeline current =
            event.getOverridenPipeline() != null ? event.getOverridenPipeline() : event.getRenderPipeline();
        if (current != CloudsRenderPipeline.SHADER_SUPPORT) {
            event.overridePipeline(CloudsRenderPipeline.SHADER_SUPPORT);
            forcedNonShaderShaderSupport = true;
        }
    }
}
