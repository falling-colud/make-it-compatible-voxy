package dev.micvoxy.voxy_simpleclouds.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;

import dev.micvoxy.voxy_simpleclouds.VoxySimpleCloudsPatch;

import dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer;
import dev.nonamecrackers2.simpleclouds.client.renderer.pipeline.CloudsRenderPipeline;

/**
 * Fixes <b>rain rendering behind the clouds</b> when our Voxy&times;Simple Clouds patch forces the
 * {@code SHADER_SUPPORT} pipeline for behind-LOD occlusion.
 *
 * <p>{@code SHADER_SUPPORT} draws the volumetric clouds in the {@code afterLevel} phase, which Simple Clouds fires
 * <em>after</em> vanilla {@code renderSnowAndRain}. Rain/snow are translucent and don't write depth, so clouds drawn
 * after them simply paint over the rain - the rain looks like it's behind the clouds. (The {@code DEFAULT} pipeline
 * avoids this by drawing clouds before weather.)</p>
 *
 * <p>Both the {@code beforeWeather} and {@code afterLevel} phases run after terrain, so the main depth buffer already
 * holds Voxy's blitted LOD depth in both - weather writes no depth between them. We therefore relocate the cloud draw
 * from {@code afterLevel} to {@code beforeWeather}: clouds are still depth-tested against LOD terrain (behind-LOD
 * preserved), but now draw <em>before</em> rain, so rain sits correctly in front. Done by redirecting the two phase
 * calls on {@link SimpleCloudsRenderer}: {@code renderBeforeWeather} runs {@code afterLevel} instead, and
 * {@code renderAfterLevel} skips it (already rendered).</p>
 *
 * <p>Only active when {@link VoxySimpleCloudsPatch#forcedNonShaderShaderSupport()} - i.e. we forced the pipeline in a
 * non-shader context. Under an Iris shaderpack Simple Clouds selects {@code SHADER_SUPPORT} itself and Iris handles
 * weather compositing, so we leave its {@code afterLevel} timing untouched.</p>
 */
@Mixin(SimpleCloudsRenderer.class)
public abstract class SimpleCloudsRendererMixin {

    /** {@code true} when this frame's cloud draw should move from {@code afterLevel} to {@code beforeWeather}. */
    private static boolean mic$shouldRelocate(final CloudsRenderPipeline pipeline) {
        return pipeline == CloudsRenderPipeline.SHADER_SUPPORT && VoxySimpleCloudsPatch.forcedNonShaderShaderSupport();
    }

    @Redirect(
        method = "renderBeforeWeather",
        at = @At(value = "INVOKE",
            target = "Ldev/nonamecrackers2/simpleclouds/client/renderer/pipeline/CloudsRenderPipeline;"
                + "beforeWeather(Lnet/minecraft/client/Minecraft;"
                + "Ldev/nonamecrackers2/simpleclouds/client/renderer/SimpleCloudsRenderer;"
                + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FDDDLnet/minecraft/client/renderer/culling/Frustum;)V"))
    private void mic$drawCloudsBeforeWeather(final CloudsRenderPipeline pipeline, final Minecraft mc,
                                             final SimpleCloudsRenderer renderer, final Matrix4f modelViewMatrix,
                                             final Matrix4f projectionMatrix, final float partialTick,
                                             final double camX, final double camY, final double camZ,
                                             final Frustum frustum) {
        if (mic$shouldRelocate(pipeline)) {
            // Run the full cloud pass here, before vanilla weather, so rain draws over the clouds.
            pipeline.afterLevel(mc, renderer, modelViewMatrix, projectionMatrix, partialTick, camX, camY, camZ, frustum);
            // The pass blits to the main target; make sure it's bound again for the weather that follows.
            mc.getMainRenderTarget().bindWrite(false);
        } else {
            pipeline.beforeWeather(mc, renderer, modelViewMatrix, projectionMatrix, partialTick, camX, camY, camZ, frustum);
        }
    }

    @Redirect(
        method = "renderAfterLevel",
        at = @At(value = "INVOKE",
            target = "Ldev/nonamecrackers2/simpleclouds/client/renderer/pipeline/CloudsRenderPipeline;"
                + "afterLevel(Lnet/minecraft/client/Minecraft;"
                + "Ldev/nonamecrackers2/simpleclouds/client/renderer/SimpleCloudsRenderer;"
                + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FDDDLnet/minecraft/client/renderer/culling/Frustum;)V"))
    private void mic$skipRelocatedAfterLevel(final CloudsRenderPipeline pipeline, final Minecraft mc,
                                             final SimpleCloudsRenderer renderer, final Matrix4f modelViewMatrix,
                                             final Matrix4f projectionMatrix, final float partialTick,
                                             final double camX, final double camY, final double camZ,
                                             final Frustum frustum) {
        if (mic$shouldRelocate(pipeline))
            return; // already drawn in the beforeWeather phase this frame
        pipeline.afterLevel(mc, renderer, modelViewMatrix, projectionMatrix, partialTick, camX, camY, camZ, frustum);
    }
}
