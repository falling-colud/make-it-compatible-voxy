package dev.micvoxy.sable_render.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;

import dev.micvoxy.sable_render.SableRenderState;

/**
 * Treats everything as visible while a Sable sub-level is being drawn, so the camera frustum can't cull distant
 * sub-level geometry. Only active inside the sub-level render window (see {@link SableRenderState}); ordinary terrain
 * and entity culling is untouched. High priority so the early-return wins over other frustum mixins.
 */
@Mixin(value = Frustum.class, priority = 1500)
public abstract class SubLevelFrustumMixin {

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void mic$alwaysVisible(final AABB box, final CallbackInfoReturnable<Boolean> cir) {
        if (SableRenderState.inSubLevelRender())
            cir.setReturnValue(true);
    }

    @Inject(method = "cubeInFrustum", at = @At("HEAD"), cancellable = true)
    private void mic$cubeAlwaysVisible(
            final double minX, final double minY, final double minZ,
            final double maxX, final double maxY, final double maxZ,
            final CallbackInfoReturnable<Boolean> cir) {
        if (SableRenderState.inSubLevelRender())
            cir.setReturnValue(true);
    }
}
