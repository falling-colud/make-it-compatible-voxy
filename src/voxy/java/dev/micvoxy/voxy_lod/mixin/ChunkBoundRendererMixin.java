package dev.micvoxy.voxy_lod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import dev.micvoxy.core.MicVoxyConfig;

import me.cortex.voxy.client.core.rendering.ChunkBoundRenderer;

/**
 * Fixes the ring of missing chunks at the edge of the vanilla render distance.
 *
 * <p>{@link ChunkBoundRenderer#render} builds a depth mask that hides Voxy's LOD wherever vanilla terrain draws, using
 * {@code renderDistance = getEffectiveRenderDistance() * 16} blocks as the cull radius. That radius slightly overshoots
 * where vanilla/Sodium actually renders, so a thin band at the very edge is masked (LOD culled) but not drawn by
 * vanilla either - a void ring. We pull that radius inward by {@code voxy_lod.lodEdgeOverlapBlocks} blocks so LOD draws
 * under the outer vanilla ring and fills the gap (depth-tested, so it stays hidden behind solid vanilla terrain). Voxy's
 * own per-chunk {@code lod_boundary_buffer} does the same but is capped at a few blocks; this can go as wide as needed.</p>
 */
@Mixin(ChunkBoundRenderer.class)
public abstract class ChunkBoundRendererMixin {

    @ModifyVariable(method = "render", at = @At("STORE"), ordinal = 0)
    private float mic$pullCullRadiusInward(final float renderDistance) {
        final int overlap = MicVoxyConfig.voxyLodEdgeOverlapBlocks();
        if (overlap <= 0)
            return renderDistance;
        // Keep at least a chunk of radius so we never collapse the mask entirely.
        return Math.max(16.0F, renderDistance - overlap);
    }
}
