package dev.micvoxy.voxy_betterfog;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import dev.micvoxy.core.VoxyBridge;

/**
 * Shared maths for the <b>Voxy &times; Better Fog</b> patch: the render distance Better Fog should treat as the edge
 * of the world.
 *
 * <p>Better Fog derives its fog limits from {@code getEffectiveRenderDistance() * 16}, so its fog closes completely on
 * the last <em>vanilla</em> render ring &mdash; hiding everything Voxy draws beyond it. Substituting Voxy's LOD
 * distance for that read makes the fog's own density curve carry across the vanilla&rarr;LOD boundary and close at
 * Voxy's far edge instead.</p>
 *
 * <p>Unlike the Atmospherics patch, no percent dial is needed here: Better Fog's numbers are already expressed
 * <em>relative to</em> the render distance, so handing it a bigger world scales its whole configured curve for free.
 * That is also why redirecting the one seed read is enough &mdash; Better Fog 2.x applies its per-biome settings as
 * operators ({@code *}, {@code /}, {@code +}, {@code -}) on top of that seed, so they all follow. Only a biome
 * configured with an absolute {@code =} distance stays put, which is what asking for an absolute distance should do.</p>
 */
public final class BetterFogBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Logged once, the first time the patch actually extends the distance, so bug reports show the numbers used. */
    private static volatile boolean loggedFirstExtend;

    /**
     * @param vanillaChunks Better Fog's own reading of {@code getEffectiveRenderDistance()}, in chunks.
     * @return the render distance in chunks Better Fog should use &mdash; the larger of vanilla and Voxy's LOD
     *         distance, so the patch only ever pushes fog outward and leaves it alone when Voxy is unreadable.
     */
    public static int extendedRenderDistanceChunks(final int vanillaChunks) {
        final int voxyBlocks = VoxyBridge.renderDistanceBlocks();
        if (voxyBlocks <= 0)
            return vanillaChunks; // Voxy not rendering / not readable yet: leave Better Fog untouched

        // Ceil to chunks so the fog far-limit reaches at least Voxy's furthest LOD, never one chunk short.
        final int voxyChunks = (voxyBlocks + 15) / 16;
        if (voxyChunks <= vanillaChunks)
            return vanillaChunks;

        if (!loggedFirstExtend) {
            loggedFirstExtend = true;
            LOGGER.info("[Make it Compatible: Voxy]   patch 'Voxy x Better Fog' render distance {} -> {} chunks "
                + "({} blocks of Voxy LOD)", vanillaChunks, voxyChunks, voxyBlocks);
        }
        return voxyChunks;
    }

    private BetterFogBridge() {}
}
