package dev.micvoxy.voxy_littletiles;

import java.util.HashMap;
import java.util.Map;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import dev.micvoxy.core.MicVoxyConfig;

import team.creative.creativecore.common.util.type.list.Pair;
import team.creative.littletiles.common.block.entity.BETiles;
import team.creative.littletiles.common.block.little.tile.LittleTile;
import team.creative.littletiles.common.block.little.tile.parent.IParentCollection;
import team.creative.littletiles.common.grid.LittleGrid;

/**
 * Turns LittleTiles blocks into something Voxy can voxelize.
 *
 * <p>A LittleTiles block is a single {@code BlockTile} block state whose whole appearance lives in its block entity
 * ({@link BETiles}), rendered dynamically &mdash; so Voxy's ingest, which only reads a section's block-state palette,
 * bakes it to nothing and LittleTiles builds appear as holes in the LOD terrain. Voxels are block-sized at LOD0
 * anyway, so the best possible LOD representation of a tile block is a plain block state: for each {@link BETiles}
 * we pick the tile material with the largest total volume in that block and substitute its {@link BlockState}.</p>
 *
 * <p>{@link #substitute} is called (via {@code VoxelIngestServiceMixin}) for every section Voxy queues for ingest,
 * on the caller's (main) thread where block-entity access is safe. Sections without LittleTiles are returned
 * untouched; otherwise a <em>copy</em> of the section is returned &mdash; the live section is never mutated, and the
 * copy is immutable by the time Voxy's ingest worker reads it. Blocks whose tiles fill less than the configured
 * fraction of the block become air instead, so a lone doorknob-sized tile doesn't turn into a full opaque voxel.</p>
 *
 * <p>Known limitation: Voxy's offline world importer converts region files directly and never goes through the
 * ingest queue, so imported (never-visited) chunks still lack LittleTiles; they fill in as the chunks are actually
 * loaded. Per-tile colors are also not applied &mdash; the substituted state renders with its normal block colors.</p>
 *
 * <p>Only loaded when both Voxy and LittleTiles are present (the mixin config is gated by
 * {@link VoxyLittleTilesMixinPlugin}).</p>
 */
public final class LittleTilesLodSampler {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Substituting must never break Voxy's ingest; after the first failure we log once and stand down. */
    private static volatile boolean broken = false;

    /**
     * @return the section Voxy should ingest for {@code (cx, cy, cz)}: the original if it holds no LittleTiles (or
     *         the patch is disabled/inapplicable), otherwise a copy with every LittleTiles block replaced by its
     *         dominant tile material (or air, below the configured fill threshold).
     */
    public static LevelChunkSection substitute(final int cx, final int cy, final int cz, final LevelChunkSection section) {
        if (section == null || broken || !MicVoxyConfig.voxyLittleTilesInLods())
            return section;
        try {
            final Minecraft mc = Minecraft.getInstance();
            if (mc == null || !mc.isSameThread())
                return section;
            final ClientLevel level = mc.level;
            if (level == null)
                return section;
            final LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk == null)
                return section;

            // Identity check: only substitute if this really is the current client level's live section (it always
            // is on Voxy's normal ingest paths; this guards against e.g. sections queued across a dimension switch).
            final LevelChunkSection[] sections = chunk.getSections();
            final int index = cy - level.getMinSection();
            if (index < 0 || index >= sections.length || sections[index] != section)
                return section;

            final Map<BlockPos, BlockEntity> blockEntities = chunk.getBlockEntities();
            if (blockEntities.isEmpty())
                return section;

            final int minFillPercent = MicVoxyConfig.voxyLittleTilesMinFillPercent();
            LevelChunkSection substituted = null;
            for (final Map.Entry<BlockPos, BlockEntity> entry : blockEntities.entrySet()) {
                if (!(entry.getValue() instanceof final BETiles tiles))
                    continue;
                final BlockPos pos = entry.getKey();
                if (SectionPos.blockToSectionCoord(pos.getY()) != cy)
                    continue;
                if (substituted == null) // lazy: copy the section only once we know it holds LittleTiles
                    substituted = new LevelChunkSection(section.getStates().copy(), section.getBiomes());
                substituted.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15,
                    representativeState(tiles, minFillPercent), false);
            }
            return substituted != null ? substituted : section;
        } catch (final Throwable t) {
            broken = true;
            LOGGER.error("[Make it Compatible: Voxy] Voxy x LittleTiles LODs failed to sample a section; "
                + "disabling the patch for this session.", t);
            return section;
        }
    }

    /**
     * The block state Voxy should voxelize for a tile block: the state of the tile material with the largest total
     * volume, or air if the block's tiles together fill less than {@code minFillPercent} of it.
     */
    private static BlockState representativeState(final BETiles tiles, final int minFillPercent) {
        final BlockState air = Blocks.AIR.defaultBlockState();
        if (!tiles.hasLoaded() || tiles.isEmpty())
            return air;

        final LittleGrid grid = tiles.getGrid();
        final Map<BlockState, Double> volumeByState = new HashMap<>();
        double totalVolume = 0.0; // as a fraction of the whole block (1.0 = completely filled)
        for (final Pair<IParentCollection, LittleTile> pair : tiles.allTiles()) {
            final LittleTile tile = pair.value;
            final BlockState state = tile.getState();
            if (state == null || state.isAir())
                continue;
            final double volume = tile.getPercentVolume(grid);
            if (volume <= 0.0)
                continue;
            totalVolume += volume;
            volumeByState.merge(state, volume, Double::sum);
        }

        if (volumeByState.isEmpty() || totalVolume * 100.0 < minFillPercent)
            return air;

        BlockState dominant = air;
        double dominantVolume = 0.0;
        for (final Map.Entry<BlockState, Double> entry : volumeByState.entrySet()) {
            if (entry.getValue() > dominantVolume) {
                dominant = entry.getKey();
                dominantVolume = entry.getValue();
            }
        }
        return dominant;
    }

    private LittleTilesLodSampler() {}
}
