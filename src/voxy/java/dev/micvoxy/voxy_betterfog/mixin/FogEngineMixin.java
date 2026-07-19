package dev.micvoxy.voxy_betterfog.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.micvoxy.core.VoxyBridge;

import net.minecraft.client.Options;

/**
 * Makes Better Fog's fog reach as far as Voxy's LOD terrain instead of walling off at the vanilla render distance.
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
 * <p>Better Fog is a Fabric mod (mod id {@code betterfog}); this patch assumes it is loaded into the NeoForge runtime
 * (e.g. via Sinytra Connector). The target class is referenced by name and the whole patch is gated on both
 * {@code voxy} and {@code betterfog} by {@link dev.micvoxy.voxy_betterfog.VoxyBetterFogMixinPlugin}. {@code require = 0}
 * keeps the mod loading cleanly if a future Better Fog reshapes {@code tick}.</p>
 */
@Mixin(targets = "net.cloud.betterfog.client.FogEngine", remap = false)
public abstract class FogEngineMixin {

    @Redirect(
        method = "tick(Lnet/minecraft/client/Minecraft;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getEffectiveRenderDistance()I"),
        require = 0)
    private int voxyBetterFog$extendFogToVoxyLod(final Options options) {
        final int vanillaChunks = options.getEffectiveRenderDistance();
        final int voxyBlocks = VoxyBridge.renderDistanceBlocks();
        if (voxyBlocks <= 0) {
            return vanillaChunks; // Voxy not rendering / not readable yet: leave Better Fog untouched
        }
        // Ceil to chunks so the fog far-limit reaches at least Voxy's furthest LOD, never one chunk short.
        final int voxyChunks = (voxyBlocks + 15) / 16;
        return Math.max(vanillaChunks, voxyChunks);
    }
}
