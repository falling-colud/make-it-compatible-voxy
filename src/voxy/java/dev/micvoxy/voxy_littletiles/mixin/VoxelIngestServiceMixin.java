package dev.micvoxy.voxy_littletiles.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;

import dev.micvoxy.voxy_littletiles.LittleTilesLodSampler;

import me.cortex.voxy.common.world.WorldEngine;
import me.cortex.voxy.common.world.service.VoxelIngestService;

/**
 * Makes LittleTiles blocks render in Voxy's LOD terrain.
 *
 * <p>Every path that feeds Voxy's voxel data &mdash; chunk add/unload ({@code enqueueIngest}) and single-section
 * updates from Sodium rebuilds / edge block changes ({@code rawIngest0}) &mdash; queues a private
 * {@code IngestSection(cx, cy, cz, world, section, blockLight, skyLight)} record whose section is later voxelized
 * from its block-state palette alone, so block-entity-rendered LittleTiles bake to nothing and leave holes in the
 * LOD. This hooks the one choke point all those paths share: the record's construction, still on the caller's main
 * thread where block entities are safely readable. {@link LittleTilesLodSampler} swaps the queued section for a
 * copy in which each LittleTiles block carries its dominant tile material's block state (sections without
 * LittleTiles pass through untouched).</p>
 */
@Mixin(value = VoxelIngestService.class, remap = false)
public abstract class VoxelIngestServiceMixin {

    @ModifyArg(
        method = {"enqueueIngest", "rawIngest0"},
        at = @At(
            value = "INVOKE",
            target = "Lme/cortex/voxy/common/world/service/VoxelIngestService$IngestSection;<init>"
                + "(IIILme/cortex/voxy/common/world/WorldEngine;Lnet/minecraft/world/level/chunk/LevelChunkSection;"
                + "Lnet/minecraft/world/level/chunk/DataLayer;Lnet/minecraft/world/level/chunk/DataLayer;)V"),
        index = 4)
    private LevelChunkSection mic$substituteLittleTilesSection(final int cx, final int cy, final int cz,
            final WorldEngine world, final LevelChunkSection section,
            final DataLayer blockLight, final DataLayer skyLight) {
        return LittleTilesLodSampler.substitute(cx, cy, cz, section);
    }
}
