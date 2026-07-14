package dev.micvoxy.voxy_littletiles.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import dev.micvoxy.core.MicVoxyConfig;

import me.cortex.voxy.common.compat.LittleTilesLodCompat;

import team.creative.creativecore.common.util.type.list.Pair;
import team.creative.littletiles.common.block.entity.BETiles;
import team.creative.littletiles.common.block.little.tile.LittleTile;
import team.creative.littletiles.common.block.little.tile.parent.IParentCollection;
import team.creative.littletiles.common.grid.LittleGrid;

/**
 * Makes Voxy's built-in LittleTiles-in-LOD support configurable.
 *
 * <p>Voxy's {@link LittleTilesLodCompat#representativeState} turns EVERY LittleTiles block entity into one full LOD
 * voxel of its biggest tile's block state - even a block holding a single tiny tile - so sparse decorations (cables,
 * trims, thin poles) bloat into solid blocks in the distance. Returning {@code null} from that method makes Voxy's
 * ingest skip the block (it simply doesn't appear in the LOD, exactly as before Voxy had the compat), so we cancel
 * at HEAD to apply the {@code voxy_littletiles} client config:</p>
 *
 * <ul>
 *   <li>{@code renderInLod} off &mdash; every LittleTiles block is left out of the LOD.</li>
 *   <li>{@code minFillPercent} &mdash; blocks whose tiles fill less than this much of the block's volume are left
 *       out; fuller blocks keep Voxy's stock behaviour.</li>
 * </ul>
 *
 * <p>Injecting into the compat class (rather than its caller {@code VoxelIngestService}) keeps this working for any
 * ingest path that consults the compat. Ingest runs off-thread, so the fill computation mirrors Voxy's own defensive
 * catch-everything: on any failure we fall back to Voxy's stock behaviour instead of killing the ingest worker.</p>
 */
@Mixin(LittleTilesLodCompat.class)
public abstract class LittleTilesLodCompatMixin {

    @Inject(method = "representativeState", at = @At("HEAD"), cancellable = true)
    private static void mic$applyLittleTilesLodConfig(final BlockEntity be,
                                                      final CallbackInfoReturnable<BlockState> cir) {
        if (!MicVoxyConfig.voxyLittleTilesInLod()) {
            cir.setReturnValue(null);
            return;
        }
        final int minFillPercent = MicVoxyConfig.voxyLittleTilesMinFillPercent();
        if (minFillPercent <= 0 || !(be instanceof BETiles tiles))
            return;
        try {
            final LittleGrid grid = tiles.getGrid();
            final double required = minFillPercent / 100.0;
            double filled = 0.0;
            for (final Pair<IParentCollection, LittleTile> pair : tiles.allTiles()) {
                if (pair.value == null)
                    continue;
                filled += pair.value.getPercentVolume(grid);
                if (filled >= required)
                    return; // threshold met - keep Voxy's stock behaviour
            }
            cir.setReturnValue(null); // too sparse - leave this block out of the LOD
        } catch (final Throwable ignored) {
            // Tile data mid-mutation or an API change: keep Voxy's stock behaviour rather than guessing.
        }
    }
}
