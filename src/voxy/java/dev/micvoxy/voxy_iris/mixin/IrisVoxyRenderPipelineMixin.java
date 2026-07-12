package dev.micvoxy.voxy_iris.mixin;

import java.lang.reflect.Method;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import dev.micvoxy.core.MicVoxyConfig;

import me.cortex.voxy.client.core.AbstractRenderPipeline;
import me.cortex.voxy.client.core.IrisVoxyRenderPipeline;
import me.cortex.voxy.client.core.rendering.Viewport;
import me.cortex.voxy.client.core.rendering.post.FullscreenBlit;
import me.cortex.voxy.client.core.rendering.util.DepthFramebuffer;

/**
 * Forces Simple Clouds to render <em>behind</em> Voxy's LOD terrain under an Iris shaderpack.
 *
 * <p>Without this, Voxy only writes its LOD depth into the buffer Simple Clouds depth-tests against for shaderpacks
 * that opt in via a {@code voxy.json} patch; packs that don't (Complementary, &hellip;) leave the LOD out of that
 * depth, so the cloud slab draws straight over distant LOD mountains. We replicate Voxy's own depth write at the head
 * of {@code IrisVoxyRenderPipeline.finish}: blit the LOD depth (depth only, colour masked off) into the vanilla buffer
 * so the LOD occludes the clouds. {@code transformBlitDepth} is {@code protected static}, called via a cached
 * reflective handle; any failure just doesn't cancel, leaving Voxy's original behaviour (so this can only no-op).</p>
 *
 * <p>This is the "clouds behind LOD" fallback, not perfect depth: the shaderpack's projection isn't guaranteed to line
 * up, so a cloud right in front of a near LOD hill can also be hidden. Correct per-pixel ordering needs a
 * shaderpack-specific {@code voxy.json}. Controlled by {@code voxy_simpleclouds.cloudsBehindLodWithShaders}.</p>
 */
@Mixin(IrisVoxyRenderPipeline.class)
public abstract class IrisVoxyRenderPipelineMixin {

    @Shadow @Final private FullscreenBlit depthBlit;
    @Shadow @Final public DepthFramebuffer fbTranslucent;

    private static final Logger MIC_LOGGER = LogUtils.getLogger();
    private static volatile Method MIC_BLIT_METHOD;
    private static volatile boolean MIC_BLIT_UNAVAILABLE;
    private static boolean MIC_LOGGED;

    private static Method mic$blitMethod() {
        Method m = MIC_BLIT_METHOD;
        if (m == null && !MIC_BLIT_UNAVAILABLE) {
            try {
                m = AbstractRenderPipeline.class.getDeclaredMethod("transformBlitDepth",
                        FullscreenBlit.class, int.class, int.class, Viewport.class, Matrix4f.class);
                m.setAccessible(true);
                MIC_BLIT_METHOD = m;
            } catch (final Throwable t) {
                MIC_BLIT_UNAVAILABLE = true;
                MIC_LOGGER.warn("[Voxy x Simple Clouds] could not resolve transformBlitDepth; clouds-behind-LOD "
                        + "under shaders disabled.", t);
            }
        }
        return m;
    }

    @Inject(method = "finish", at = @At("HEAD"), cancellable = true)
    private void mic$writeLodDepthForClouds(final Viewport<?> viewport, final int sourceFrameBuffer,
            final int srcWidth, final int srcHeight, final CallbackInfo ci) {
        if (!MicVoxyConfig.voxySimpleCloudsBehindLodShaders())
            return;
        final Method blit = mic$blitMethod();
        if (blit == null)
            return;
        try {
            GL11.glColorMask(false, false, false, false);
            blit.invoke(null, this.depthBlit, this.fbTranslucent.getDepthTex().id, sourceFrameBuffer,
                    viewport, new Matrix4f(viewport.vanillaProjection).mul(viewport.modelView));
            GL11.glColorMask(true, true, true, true);
            ci.cancel();
            if (!MIC_LOGGED) {
                MIC_LOGGED = true;
                MIC_LOGGER.info("[Voxy x Simple Clouds] writing LOD depth to the vanilla buffer so clouds render "
                        + "behind LOD terrain under shaders.");
            }
        } catch (final Throwable t) {
            GL11.glColorMask(true, true, true, true);
            if (!MIC_LOGGED) {
                MIC_LOGGED = true;
                MIC_LOGGER.warn("[Voxy x Simple Clouds] LOD-depth blit failed; leaving Voxy default behaviour.", t);
            }
        }
    }
}
