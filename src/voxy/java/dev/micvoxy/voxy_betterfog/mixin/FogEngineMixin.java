package dev.micvoxy.voxy_betterfog.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.micvoxy.voxy_betterfog.BetterFogBridge;

import net.minecraft.client.Options;

/**
 * Makes Better Fog <b>1.x</b>'s fog reach as far as Voxy's LOD terrain instead of walling off at the vanilla render
 * distance.
 *
 * <p>Better Fog's {@code FogEngine.tick} derives its fog far-limit from
 * {@code minecraft.options.getEffectiveRenderDistance() * 16} and then caps the fog end to it, so the fog closes
 * completely on the last <em>vanilla</em> render ring &mdash; hiding all of Voxy's LOD terrain behind an opaque wall,
 * and (via the same value) telling Better Fog's sky-glow logic that the world ends there. Voxy has no public API; its
 * live LOD distance is read through {@link VoxyBridge}. We redirect that one render-distance read to the larger of
 * vanilla and Voxy's LOD distance, so the fog's own density curve carries continuously across the vanilla&rarr;LOD
 * boundary and only closes at Voxy's far edge. Dense fog configs still fade distant LOD (that is the configured
 * density, applied consistently); the change removes the artificial cut-off, not the fog.
 *
 * <p><b>Applies to Better Fog 1.x only.</b> Better Fog 2.0 dropped this class &mdash; its fog seeding moved to
 * {@code net.cloud.betterfog.BetterFogProcedure.setDefFogData}, which {@link BetterFogProcedureMixin} handles. Both
 * ship side by side and whichever matches the installed build applies; the other logs a missing-target warning and is
 * skipped. The target class is referenced by name and the whole patch is gated on both {@code voxy} and
 * {@code betterfog} by {@link dev.micvoxy.voxy_betterfog.VoxyBetterFogMixinPlugin}. {@code require = 0} keeps the mod
 * loading cleanly if a future Better Fog reshapes {@code tick}.</p>
 */
@Mixin(targets = "net.cloud.betterfog.client.FogEngine", remap = false)
public abstract class FogEngineMixin {

    @Redirect(
        method = "tick(Lnet/minecraft/client/Minecraft;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getEffectiveRenderDistance()I"),
        require = 0)
    private int voxyBetterFog$extendFogToVoxyLod(final Options options) {
        return BetterFogBridge.extendedRenderDistanceChunks(options.getEffectiveRenderDistance());
    }
}
