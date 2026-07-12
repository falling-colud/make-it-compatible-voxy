package dev.micvoxy.sable_render.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.GameRenderer;

import dev.micvoxy.core.MicVoxyConfig;

/**
 * Optional escape hatch: pushes the whole camera's far clip plane to infinity at the source ({@code getProjectionMatrix}).
 *
 * <p>The per-sub-level far-plane fix ({@link VanillaSubLevelRenderDispatcherFarPlaneMixin}) already covers the normal
 * Sodium reach-around path without touching the global matrix. This blunter lever exists only for the non-Sodium
 * vanilla renderer, where sub-levels can still clip, and is therefore <b>off by default</b> - rewriting the camera
 * projection globally can desync Voxy's LOD terrain (Voxy reconstructs world space from it) and is a no-op under Iris
 * (Iris supplies its own projection). Gated on {@code sable_render.extendGlobalFarPlane}.</p>
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererProjectionMixin {

    @Inject(method = "getProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void mic$extendGlobalFarPlane(final double fov, final CallbackInfoReturnable<Matrix4f> cir) {
        if (!MicVoxyConfig.sableRenderExtendGlobalFarPlane())
            return;

        final Matrix4f proj = new Matrix4f(cir.getReturnValue());
        // Infinite far plane, reversed-Z aware (matches the per-sub-level fix). Ortho matrices (m33 == 1) are left alone.
        if (Math.abs(proj.m33() - 1.0F) < 0.01F)
            return;
        if (Math.abs(proj.m22()) < 0.1F) {
            proj.m22(0.0F);
        } else {
            final float near = proj.m32() / (proj.m22() - 1.0F);
            proj.m22(-1.0F);
            proj.m32(-2.0F * near);
        }
        cir.setReturnValue(proj);
    }
}
