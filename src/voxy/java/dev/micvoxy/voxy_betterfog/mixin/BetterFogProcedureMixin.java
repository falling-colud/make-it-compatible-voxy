package dev.micvoxy.voxy_betterfog.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.micvoxy.voxy_betterfog.BetterFogBridge;

import net.minecraft.client.Options;

/**
 * Makes Better Fog <b>2.x</b>'s fog reach as far as Voxy's LOD terrain instead of walling off at the vanilla render
 * distance.
 *
 * <p>{@code BetterFogProcedure.setDefFogData} seeds the fog limits straight from the render distance:</p>
 *
 * <pre>
 * startfog = BiomeColor.fromTo(startfog, options.getEffectiveRenderDistance() * 16 - 32, state);
 * endfog   = BiomeColor.fromTo(endfog,   options.getEffectiveRenderDistance() * 16,      state);
 * </pre>
 *
 * <p>so the fog closes completely on the last <em>vanilla</em> render ring, hiding all of Voxy's LOD terrain behind an
 * opaque wall. Redirecting those two reads to Voxy's LOD distance carries the fog's own density curve across the
 * vanilla&rarr;LOD boundary so it only closes at Voxy's far edge. This seed is also what Better Fog's per-biome
 * settings are applied <em>relative to</em> ({@code fogParam} treats {@code *}, {@code /}, {@code +} and {@code -} as
 * operators on it), so every biome's configured curve follows automatically.</p>
 *
 * <p>The third {@code getEffectiveRenderDistance} call in the method (ordinal 0) is deliberately left alone: it is the
 * {@code viewDistance} argument to {@code CustomFogRenderer.setupColor}, which tints the fog rather than placing it,
 * and feeding that a multi-kilometre value would shift the colour. Only the two distance reads (ordinals 1 and 2) are
 * redirected.</p>
 *
 * <p>Better Fog 2.0 reorganised its classes &mdash; the older {@code net.cloud.betterfog.client.FogEngine} that
 * {@link FogEngineMixin} targets no longer exists &mdash; so both mixins ship side by side and whichever matches the
 * installed build applies. {@code require = 0} keeps the mod loading cleanly either way.</p>
 */
@Mixin(targets = "net.cloud.betterfog.BetterFogProcedure", remap = false)
public abstract class BetterFogProcedureMixin {

    @Redirect(
        method = "setDefFogData(D)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getEffectiveRenderDistance()I", ordinal = 1),
        require = 0)
    private static int voxyBetterFog$extendFogStartToVoxyLod(final Options options) {
        return BetterFogBridge.extendedRenderDistanceChunks(options.getEffectiveRenderDistance());
    }

    @Redirect(
        method = "setDefFogData(D)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getEffectiveRenderDistance()I", ordinal = 2),
        require = 0)
    private static int voxyBetterFog$extendFogEndToVoxyLod(final Options options) {
        return BetterFogBridge.extendedRenderDistanceChunks(options.getEffectiveRenderDistance());
    }
}
