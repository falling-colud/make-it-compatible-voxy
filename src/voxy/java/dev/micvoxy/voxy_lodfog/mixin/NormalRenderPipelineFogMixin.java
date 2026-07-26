package dev.micvoxy.voxy_lodfog.mixin;

import org.lwjgl.opengl.GL30C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.micvoxy.voxy_lodfog.LodFogBridge;

/**
 * Fills in the fog uniforms Voxy zeroes, so its LOD terrain is fogged by whatever fog the game is currently using.
 *
 * <p>{@code NormalRenderPipeline.finish} binds the final blit and then, when Voxy's own {@code use_environmental_fog}
 * option is on, immediately zeroes the shader's two fog uniforms:</p>
 *
 * <pre>
 * this.finalBlit.bind();
 * if (this.useEnvFog) {
 *     GL30C.glUniform4f(4, 0.0F, 0.0F, 0.0F, 0.0F);   // endParams
 *     GL30C.glUniform4f(5, 0.0F, 0.0F, 0.0F, 0.0F);   // fogColour - alpha 0 disables the fog step
 * }
 * </pre>
 *
 * <p>Redirecting those two calls lets {@link LodFogBridge} substitute the live vanilla fog instead. Both calls go
 * through one handler that switches on the uniform location, so the ordering of the two is irrelevant and the patch
 * survives Voxy reordering them.</p>
 *
 * <p>Gating comes for free: the calls only exist inside the {@code useEnvFog} branch, so if the user has Voxy's
 * environmental fog switched off, the redirect never fires and the LOD stays unfogged exactly as before. When the
 * bridge reports the fog state is unusable (a zero-width range) the original zeroing call is made instead, so the
 * worst case is Voxy's own behaviour rather than a divide-by-zero smeared across the screen.</p>
 *
 * <p>Only the no-shaders pipeline is touched. {@code IrisVoxyRenderPipeline} compiles this same shader without
 * {@code EMIT_COLOUR}/{@code USE_ENV_FOG} (it blits depth only) and shaderpacks apply their own fog to the LOD, so
 * there is nothing to fix on that path.</p>
 */
@Mixin(targets = "me.cortex.voxy.client.core.NormalRenderPipeline", remap = false)
public abstract class NormalRenderPipelineFogMixin {

    @Redirect(
        method = "finish(Lme/cortex/voxy/client/core/rendering/Viewport;III)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL30C;glUniform4f(IFFFF)V"),
        require = 0)
    private void voxyLodFog$supplyFogUniforms(final int location, final float x, final float y, final float z,
            final float w) {
        if (LodFogBridge.shouldFogLod()
            && LodFogBridge.applyFogUniform(location, (fx, fy, fz, fw) -> GL30C.glUniform4f(location, fx, fy, fz, fw)))
            return;

        GL30C.glUniform4f(location, x, y, z, w); // Voxy's own value (zeros): LOD renders unfogged, as before
    }
}
