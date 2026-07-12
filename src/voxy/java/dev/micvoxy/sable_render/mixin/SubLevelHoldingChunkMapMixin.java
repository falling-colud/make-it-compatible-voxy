package dev.micvoxy.sable_render.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import dev.micvoxy.core.MicVoxyConfig;
import dev.ryanhcode.sable.sublevel.storage.holding.SubLevelHoldingChunkMap;

/**
 * Keeps a sub-level's host chunk loaded while a player is within the configured render distance.
 *
 * <p>Extending the tracking range alone is not enough: Sable queues a sub-level's holding chunk for unload as soon as
 * the player leaves the server's chunk-ticking range (roughly the simulation distance), which drops the sub-level
 * from the client long before our render distance. {@code updateChunkStatus(pos, false)} is that unload request - we
 * cancel it whenever a player is still within range, so the sub-level stays loaded and renderable. Sable continues to
 * force-load the chunk through its own ticket path; the cost scales with the number of vehicles, not distance.</p>
 */
@Mixin(SubLevelHoldingChunkMap.class)
public abstract class SubLevelHoldingChunkMapMixin {

    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "updateChunkStatus", at = @At("HEAD"), cancellable = true)
    private void mic$keepLoadedNearPlayers(final ChunkPos pos, final boolean loaded, final CallbackInfo ci) {
        if (loaded || !MicVoxyConfig.sableRenderKeepLoaded())
            return; // only intercept unload requests, and only when keep-loaded is enabled

        final double rangeBlocks = MicVoxyConfig.sableRenderRangeBlocks();
        final double rangeSq = rangeBlocks * rangeBlocks;
        final double centerX = (pos.x << 4) + 8;
        final double centerZ = (pos.z << 4) + 8;

        for (final ServerPlayer player : this.level.players()) {
            final double dx = player.getX() - centerX;
            final double dz = player.getZ() - centerZ;
            if (dx * dx + dz * dz < rangeSq) {
                ci.cancel(); // a player is still in range - don't unload this sub-level
                return;
            }
        }
    }
}
