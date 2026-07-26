package dev.micvoxy.voxy_lodfog;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.client.Minecraft;

import dev.micvoxy.core.MicVoxyConfig;
import dev.micvoxy.core.VoxyBridge;

/**
 * Turns the live vanilla fog state into the two uniforms Voxy's final blit needs, so fog actually renders on LOD
 * terrain.
 *
 * <h2>Why LOD has no fog at all today</h2>
 *
 * <p>Voxy's LOD is drawn by its own GL46 pipeline and composited by
 * {@code assets/voxy/shaders/post/blit_texture_depth_cutout.frag}, which <em>does</em> contain a fog step:</p>
 *
 * <pre>
 * if (fogColour.a &gt; 0.0) {
 *     float fogLerp = clamp(fma(length(point.xyz), endParams.x, endParams.y), 0, endParams.z);
 *     colour.rgb = mix(colour.rgb, fogColour.rgb, fogLerp * fogColour.a);
 * }
 * </pre>
 *
 * <p>but {@code NormalRenderPipeline.finish} feeds it literal zeros &mdash; the bytecode is {@code iconst_4} then four
 * {@code fconst_0}, and the same for location 5 &mdash; so {@code fogColour.a} is {@code 0} and the branch never runs.
 * The shader is compiled with the fog path whenever Voxy's own {@code use_environmental_fog} option is on (it is by
 * default); only the values are missing.</p>
 *
 * <p>That is why no fog mod shows up on LOD terrain. It is not something Atmospherics or Better Fog do differently:
 * both write vanilla's shader fog, and Voxy's LOD never reads it. Filling in these two uniforms fixes every fog source
 * at once &mdash; vanilla, Atmospherics, Better Fog &mdash; because they all end up in the same
 * {@link RenderSystem} fog state that this reads.</p>
 *
 * <h2>The mapping</h2>
 *
 * <p>The shader evaluates {@code dist * endParams.x + endParams.y} clamped to {@code endParams.z}, which is linear fog
 * written as a fused multiply-add. For fog running from {@code start} to {@code end}, the factor is
 * {@code (dist - start) / (end - start)}, so:</p>
 *
 * <ul>
 *   <li>{@code endParams.x = 1 / (end - start)}</li>
 *   <li>{@code endParams.y = -start / (end - start)}</li>
 *   <li>{@code endParams.z = 1} &mdash; the usual full-fog clamp</li>
 *   <li>{@code fogColour = (r, g, b, strength)} from the current shader fog colour</li>
 * </ul>
 *
 * <p>{@code length(point.xyz)} is a radial distance, so the LOD fog is spherical. Vanilla terrain fog is spherical too
 * for the normal case, though it switches to a cylindrical shape in a few situations; in those the LOD's falloff is
 * very slightly rounder than the vanilla ring it meets. At the distances Voxy draws, that difference sits far beyond
 * where the two actually touch.</p>
 */
public final class LodFogBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Voxy's uniform locations in {@code blit_texture_depth_cutout.frag}. */
    public static final int LOCATION_END_PARAMS = 4;
    public static final int LOCATION_FOG_COLOUR = 5;

    /** Logged once, the first time real fog values are pushed, so bug reports show what the LOD is being fogged with. */
    private static volatile boolean loggedFirstFog;

    /**
     * @return {@code true} if this patch should supply Voxy's fog uniforms rather than letting it zero them. Read
     *         fresh every frame, so toggling the option applies immediately.
     */
    public static boolean shouldFogLod() {
        return MicVoxyConfig.voxyLodFogEnabled();
    }

    /**
     * Pushes the current vanilla fog into Voxy's blit shader.
     *
     * <p>Called in place of Voxy's own zeroing calls, once per uniform, while its final blit program is bound.</p>
     *
     * @param location which uniform Voxy was about to zero &mdash; {@link #LOCATION_END_PARAMS} or
     *                 {@link #LOCATION_FOG_COLOUR}.
     * @return {@code false} if the fog state is unusable (a zero-width or inverted range), in which case the caller
     *         should fall back to Voxy's zeros and leave the LOD unfogged rather than divide by zero.
     */
    public static boolean applyFogUniform(final int location, final FogUniformSink sink) {
        final float start = RenderSystem.getShaderFogStart();
        final float end = RenderSystem.getShaderFogEnd();
        final float span = end - start;
        if (!(span > 0.0F) || !Float.isFinite(span) || !Float.isFinite(start))
            return false;

        if (location == LOCATION_END_PARAMS) {
            final float[] curve = lodFogCurve(start, span);
            sink.accept(curve[0], curve[1], 1.0F, 0.0F);
            return true;
        }

        if (location == LOCATION_FOG_COLOUR) {
            final float[] colour = RenderSystem.getShaderFogColor();
            if (colour == null || colour.length < 3)
                return false;

            final float strength = MicVoxyConfig.voxyLodFogStrength() / 100.0F;
            if (!(strength > 0.0F))
                return false;

            if (!loggedFirstFog) {
                loggedFirstFog = true;
                LOGGER.info("[Make it Compatible: Voxy]   patch 'Voxy LOD fog' feeding Voxy's blit real fog: "
                    + "{}..{} blocks, colour #{}{}{}, strength {}% (LOD data edge {} blocks)",
                    Math.round(start), Math.round(end), hex(colour[0]), hex(colour[1]), hex(colour[2]),
                    MicVoxyConfig.voxyLodFogStrength(), VoxyBridge.lodEdgeBlocks());
            }

            sink.accept(colour[0], colour[1], colour[2], strength);
            return true;
        }

        return false; // some other uniform we don't know about - leave Voxy's own call alone
    }

    /**
     * Builds the {@code (slope, intercept)} of the linear fog the LOD should use, which is <em>not</em> the one the
     * vanilla terrain is using.
     *
     * <h2>Why the LOD needs its own curve</h2>
     *
     * <p>Handing Voxy the vanilla fog verbatim forces an impossible choice, because the fog is linear. A span long
     * enough to leave the near view clear is only a fifth opaque out where the LOD stops, so the world's edge shows as
     * a rim; shortening it until that rim is covered drags the same straight line down over everything close by and
     * fogs the whole scene in. One line cannot be flat near and steep far.</p>
     *
     * <p>Two lines can. The vanilla terrain keeps the fog its mod configured &mdash; whatever look the user set up
     * near the camera is untouched &mdash; and the LOD gets a second line pinned through two points:</p>
     *
     * <ul>
     *   <li><b>the handoff</b>, at the vanilla render distance, matching vanilla's fog opacity exactly there, so the
     *       two meet with no step and the seam stays invisible;</li>
     *   <li><b>the edge</b>, at {@link dev.micvoxy.core.VoxyBridge#lodEdgeBlocks()}, at full opacity, so the outermost
     *       LOD is solid fog colour and the point where terrain runs out is buried.</li>
     * </ul>
     *
     * <p>The result is light fog up close and a proper close-off at the horizon from the same frame, which is what
     * distance fog is supposed to do and what no single setting of the vanilla curve can produce.</p>
     *
     * @return {@code [slope, intercept]} for the shader's {@code clamp(fma(dist, slope, intercept), 0, 1)}; falls back
     *         to the vanilla curve when the LOD edge is unknown or sits inside the render distance.
     */
    private static float[] lodFogCurve(final float start, final float span) {
        final float[] vanilla = { 1.0F / span, -start / span };

        if (!MicVoxyConfig.voxyLodFogFadeAtEdge())
            return vanilla;

        final int edge = VoxyBridge.lodEdgeBlocks();
        if (edge <= 0)
            return vanilla;

        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.options == null)
            return vanilla;

        final float handoff = minecraft.options.getEffectiveRenderDistance() * 16.0F;
        // Needs real room between the handoff and the edge, or the "curve" is a cliff (or runs backwards).
        if (!(edge > handoff + 16.0F))
            return vanilla;

        // Vanilla's opacity where the LOD takes over - the LOD line starts from exactly this, so there is no step.
        final float atHandoff = Math.max(0.0F, Math.min(1.0F, (handoff - start) / span));
        final float slope = (1.0F - atHandoff) / (edge - handoff);
        if (!Float.isFinite(slope) || slope <= 0.0F)
            return vanilla;

        return new float[] { slope, atHandoff - handoff * slope };
    }

    private static String hex(final float channel) {
        return String.format("%02x", Math.max(0, Math.min(255, Math.round(channel * 255.0F))));
    }

    /** Receives the four floats destined for a {@code vec4} uniform. */
    @FunctionalInterface
    public interface FogUniformSink {
        void accept(float x, float y, float z, float w);
    }

    private LodFogBridge() {}
}
