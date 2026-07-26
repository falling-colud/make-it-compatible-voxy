package dev.micvoxy.voxy_atmospherics;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import dev.micvoxy.core.MicVoxyConfig;
import dev.micvoxy.core.VoxyBridge;

/**
 * Pushes Atmospherics' fog end out to Voxy's LOD horizon, so its fog stops closing inside the vanilla render distance.
 *
 * <p>Atmospherics stores fog distances as <em>absolute blocks</em> in its per-biome settings
 * ({@code BiomeFogSettings.startDistance} / {@code endDistance}, 2 and 150 by default) and writes them straight to
 * {@code RenderSystem.setShaderFogStart/End}. Nothing in it is derived from the render distance, so there is no
 * render-distance read to redirect the way the Better Fog patch does &mdash; the end has to be moved outright.</p>
 *
 * <h2>Why the fog has to move at all</h2>
 *
 * <p>Voxy's LOD terrain is drawn by its own GL46 pipeline and comes out unfogged: its render pipelines compile an
 * environmental-fog path into the final blit but pass an all-zero fog colour, so the shader's {@code fogColour.a > 0}
 * branch never runs. Atmospherics' fog therefore only ever applies to the vanilla-rendered ring near the camera. Left
 * alone the two mods produce a hard seam &mdash; vanilla terrain is at full fog opacity by 150 blocks, and then the LOD
 * beyond the render distance appears crisp and fully lit right behind it. Moving the fog end out to the LOD horizon
 * leaves the fog near zero where the unfogged LOD takes over, which is what that handoff needs in order to blend.</p>
 *
 * <h2>Anchored to the LOD edge, not the render distance</h2>
 *
 * <p>The end is set to a percent of {@link VoxyBridge#lodEdgeBlocks()} &mdash; where LOD terrain actually <em>runs
 * out</em> &mdash; and pointedly not of {@link VoxyBridge#renderDistanceBlocks()}, which is how far Voxy would draw LOD
 * if the data reached that far. With distant generation on (the default) those differ by a lot: terrain fills to the
 * distant-gen radius (1536 blocks) while the render distance is 8192. Anchoring to the render distance stretches the
 * fog five times past where the world ends, and because the fog is linear that thins it <em>everywhere</em> &mdash;
 * only a few percent opaque out at the terrain edge, so it never hides the edge, and barely a whisper at the
 * render-distance handoff, so the near chunks look unfogged. Both are the same mistake: aiming the far end of the fog
 * at empty space instead of at the terrain.</p>
 *
 * <p>Anchoring to the LOD edge instead means the near chunks, the vanilla&rarr;LOD seam and the LOD all sit on one
 * continuous fog curve that closes right where the terrain stops. At 100% the fog is solid exactly at the edge; the
 * near chunks pick up real fog on the way there, and the seam has no kink because both sides are the same line.
 * {@link MicVoxyConfig#voxyAtmosphericsFogPercent()} dials the near-field density against how much LOD stays visible:
 * lower closes the fog before the edge (denser near, shorter view), higher lets more terrain show. Only the end moves;
 * Atmospherics' own start is left alone, and turning the patch off restores its distances exactly.</p>
 *
 * <p>Should a future Voxy actually wire up its environmental fog, this stays the right fix: the LOD would then be
 * fogged by the same distances, and an unmoved Atmospherics end would bury it rather than merely fail to blend.</p>
 */
public final class AtmosphericsFogBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Logged once, the first time the patch actually moves the fog end, so bug reports show the numbers used. */
    private static volatile boolean loggedFirstStretch;

    /**
     * Moves one of Atmospherics' fog ends out to close at (a percent of) Voxy's LOD edge.
     *
     * @param end the biome's blended fog end in blocks, or {@code NaN} &mdash; Atmospherics' "no fog configured here"
     *            sentinel, which is passed straight through so its own {@code isNaN} check still sees it.
     * @return the end to use; never nearer than the one Atmospherics asked for, so a small LOD edge or a low percent
     *         can only leave the fog alone, never tighten it.
     */
    public static float stretchFogEnd(final float end) {
        if (Float.isNaN(end) || Float.isInfinite(end))
            return end;
        if (!MicVoxyConfig.voxyAtmosphericsMatchFogDistance())
            return end;

        final int edgeBlocks = VoxyBridge.lodEdgeBlocks();
        if (edgeBlocks <= 0)
            return end; // Voxy not rendering / not readable yet: leave Atmospherics untouched

        final int percent = MicVoxyConfig.voxyAtmosphericsFogPercent();
        final float target = edgeBlocks * (percent / 100.0F);
        if (target <= end)
            return end;

        if (!loggedFirstStretch) {
            loggedFirstStretch = true;
            LOGGER.info("[Make it Compatible: Voxy]   patch 'Voxy x Atmospherics' fog end {} -> {} blocks "
                + "({}% of the {}-block LOD edge)", Math.round(end), Math.round(target), percent, edgeBlocks);
        }
        return target;
    }

    private AtmosphericsFogBridge() {}
}
