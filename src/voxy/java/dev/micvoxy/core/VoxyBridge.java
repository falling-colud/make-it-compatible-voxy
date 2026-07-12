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

    private VoxyBridge() {}
}
