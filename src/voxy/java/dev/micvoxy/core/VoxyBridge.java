package dev.micvoxy.core;

import me.cortex.voxy.client.config.VoxyConfig;

/**
 * Thin read-only bridge to Voxy's live render distance.
 *
 * <p>Voxy has no public API; the stable read point is its config singleton
 * {@code me.cortex.voxy.client.config.VoxyConfig.CONFIG}, whose {@code sectionRenderDistance} counts LOD regions of
 * 32&times;32 chunks (one region = 512 blocks). Effective render distance in blocks is therefore
 * {@code sectionRenderDistance * 512} (default 16 &rarr; 8192 blocks).</p>
 *
 * <p>This class directly references Voxy classes, so it must only be loaded when Voxy is present. Every caller in
 * this mod is gated on the {@code voxy} mod being loaded (client patches register only when present; mixins are
 * gated by {@link RequiredModsMixinPlugin}), so that invariant holds.</p>
 */
public final class VoxyBridge {

    /** Blocks per Voxy LOD section-render-distance unit (32 chunks &times; 16 blocks). */
    public static final int BLOCKS_PER_SECTION = 512;

    /**
     * Last valid reading, cached so the value never momentarily drops to {@code -1} (e.g. while Voxy recreates its
     * render system on a shader/dimension reload). A transient {@code -1} fed into the Sable tracking-range override
     * would shrink the range for a tick and make the server churn start/stop-tracking on distant sub-levels.
     */
    private static volatile int lastValidBlocks = -1;

    /**
     * @return Voxy's effective render distance in blocks, or {@code -1} if it has never been readable. Once a valid
     *         value has been read it is cached and returned even if a later read transiently fails, so the value is
     *         stable across Voxy render-system recreations.
     */
    public static int renderDistanceBlocks() {
        try {
            final VoxyConfig cfg = VoxyConfig.CONFIG;
            if (cfg != null) {
                final int sections = cfg.sectionRenderDistance;
                if (sections > 0) {
                    lastValidBlocks = sections * BLOCKS_PER_SECTION;
                    return lastValidBlocks;
                }
            }
        } catch (final Throwable ignored) {
            // fall through to the cached value
        }
        return lastValidBlocks;
    }

    /**
     * @return the distance in blocks at which Voxy's LOD terrain actually <em>runs out</em>, or {@code -1} if Voxy is
     *         not readable yet.
     *
     * <p>This is deliberately not {@link #renderDistanceBlocks()}. That value is how far Voxy will <em>draw</em> LOD
     * (its {@code sectionRenderDistance} of 512-block regions, 8192 by default), but LOD only exists where there is
     * data for it. With distant generation on &mdash; the default &mdash; Voxy keeps the area around the player topped
     * up out to {@code distantGenRadius}, which {@code DistantWorldGenerator.topUp} counts in <b>chunks</b> (96 by
     * default, so 1536 blocks). Past that there is only terrain the player has actually visited, so the edge of the
     * world sits at the smaller of the two, not at the render distance.</p>
     *
     * <p>Anything that wants fog to close where the world ends has to use this. Aiming at the render distance instead
     * leaves the LOD's outer edge only a fifth fogged, which reads as a visible rim no matter how the fog is tuned.</p>
     */
    public static int lodEdgeBlocks() {
        try {
            final VoxyConfig cfg = VoxyConfig.CONFIG;
            if (cfg != null) {
                final int renderBlocks = renderDistanceBlocks();
                if (renderBlocks <= 0)
                    return -1;
                if (cfg.distantGenEnabled && cfg.distantGenRadius > 0)
                    return Math.min(renderBlocks, cfg.distantGenRadius * 16);
                return renderBlocks;
            }
        } catch (final Throwable ignored) {
            // fall through
        }
        return renderDistanceBlocks();
    }

    private VoxyBridge() {}
}
