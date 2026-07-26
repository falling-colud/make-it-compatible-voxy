package dev.micvoxy.voxy_simpleclouds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.micvoxy.voxy_simpleclouds.CloudFogBridge;

import dev.nonamecrackers2.simpleclouds.client.renderer.SimpleCloudsRenderer;

/**
 * Brackets Simple Clouds' render passes so the clouds are fogged over their own render distance rather than the
 * terrain's &mdash; see {@link CloudFogBridge} for why they otherwise flatten into fog colour.
 *
 * <p>The swap is done around the two outer entry points rather than deeper inside, because the cloud fog is applied in
 * more than one place: the cloud shader itself ({@code clouds.fsh}) and the screen-space world-fog pass
 * ({@code screen_space_world_fog.fsh}) both read the same shader-fog uniforms. Wrapping the whole pass covers every
 * consumer at once and keeps the change to a single push/pop pair.</p>
 *
 * <p>Both passes are bracketed because which one actually draws depends on the pipeline in force: {@code DEFAULT}
 * draws in {@code renderBeforeWeather}, {@code SHADER_SUPPORT} in {@code renderAfterLevel} (and this mod relocates that
 * to the earlier phase in some cases &mdash; see {@link SimpleCloudsRendererMixin}). {@link CloudFogBridge#push()} is
 * not re-entrant and {@link CloudFogBridge#pop()} is a no-op when nothing was pushed, so bracketing both is harmless
 * whichever runs.</p>
 *
 * <p>{@code require = 0} keeps the mod loading if a future Simple Clouds renames these methods; the fog then simply
 * stays as it is today.</p>
 */
@Mixin(SimpleCloudsRenderer.class)
public abstract class SimpleCloudsFogMixin {

    @Inject(method = "renderBeforeWeather", at = @At("HEAD"), require = 0)
    private void mic$cloudFogPushBeforeWeather(final CallbackInfo ci) {
        CloudFogBridge.push();
    }

    @Inject(method = "renderBeforeWeather", at = @At("RETURN"), require = 0)
    private void mic$cloudFogPopBeforeWeather(final CallbackInfo ci) {
        CloudFogBridge.pop();
    }

    @Inject(method = "renderAfterLevel", at = @At("HEAD"), require = 0)
    private void mic$cloudFogPushAfterLevel(final CallbackInfo ci) {
        CloudFogBridge.push();
    }

    @Inject(method = "renderAfterLevel", at = @At("RETURN"), require = 0)
    private void mic$cloudFogPopAfterLevel(final CallbackInfo ci) {
        CloudFogBridge.pop();
    }
}
