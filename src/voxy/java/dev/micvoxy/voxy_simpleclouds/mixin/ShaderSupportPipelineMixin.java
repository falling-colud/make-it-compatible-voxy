package dev.micvoxy.voxy_simpleclouds.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;

import dev.micvoxy.core.MicVoxyConfig;

import dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer;
import dev.nonamecrackers2.simpleclouds.client.renderer.pipeline.ShaderSupportPipeline;
import dev.nonamecrackers2.simpleclouds.common.config.SimpleCloudsConfig;

/**
 * Restores Simple Clouds' <b>atmospheric cloud</b> layer (the purely-visual 2D "stripe" clouds high in the sky) when
 * our Voxy&times;Simple Clouds patch forces the {@code SHADER_SUPPORT} pipeline for behind-LOD occlusion.
 *
 * <p>Simple Clouds renders that atmospheric layer only in its {@code DefaultPipeline} (and DH pipeline), inside the
 * {@code afterSky} phase &mdash; the {@code ShaderSupportPipeline} draws only the volumetric clouds (in
 * {@code afterLevel}) and leaves {@code afterSky} empty, so the atmospheric layer silently disappears whenever that
 * pipeline is used. Since {@link VoxySimpleCloudsPatch} forces {@code SHADER_SUPPORT} to get clouds behind Voxy's LOD
 * terrain, users lose the sky stripes as a side effect.</p>
 *
 * <p>We re-add exactly what {@code DefaultPipeline.afterSky} does for the atmospheric layer, in the same phase and
 * frame position (after sky, before terrain), gated on the same Simple Clouds {@code atmosphericClouds} option so we
 * respect the user's own toggle. The volumetric clouds still render behind LOD in {@code afterLevel}; only the 2D
 * sky layer is brought back. Guarded by our {@code cloudsBehindLodTerrain} config so it fires only when we are the
 * ones forcing the pipeline. Like Simple Clouds, we rebind the main render target afterward (the atmospheric layer
 * is a post-processing pass that leaves its own target bound).</p>
 */
@Mixin(ShaderSupportPipeline.class)
public abstract class ShaderSupportPipelineMixin {

    @Inject(method = "afterSky", at = @At("HEAD"))
    private void mic$restoreAtmosphericClouds(final Minecraft mc, final SimpleCloudsRenderer renderer,
                                              final Matrix4f modelViewMatrix, final Matrix4f projectionMatrix,
                                              final float partialTick, final double camX, final double camY,
                                              final double camZ, final Frustum frustum, final CallbackInfo ci) {
        if (!MicVoxyConfig.voxySimpleCloudsBehindLod())
            return;
        if (!SimpleCloudsConfig.CLIENT.atmosphericClouds.get())
            return;
        final float[] cloudColor = renderer.getCloudColor(partialTick);
        final PoseStack poseStack = new PoseStack();
        poseStack.mulPose(modelViewMatrix);
        renderer.getAtmosphericCloudRenderer().render(poseStack, projectionMatrix, partialTick,
            camX, camY, camZ, cloudColor[0], cloudColor[1], cloudColor[2]);
        mc.getMainRenderTarget().bindWrite(false);
    }
}
