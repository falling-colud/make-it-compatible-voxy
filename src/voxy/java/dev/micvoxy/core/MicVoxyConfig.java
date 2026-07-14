package dev.micvoxy.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Make it Compatible: Voxy's two configs:
 *
 * <ul>
 *   <li><b>CLIENT</b> ({@code micvoxy-client.toml}) &mdash; the video/render options (Voxy &times; Simple Clouds
 *       distance/occlusion, Voxy LOD edge overlap, LittleTiles-in-LOD amount). These are surfaced in Sodium's video
 *       settings (and Reese's Sodium Options) via the Sodium config integration.</li>
 *   <li><b>COMMON</b> ({@code micvoxy-common.toml}) &mdash; the Sable render-distance / chunk-loading settings, which
 *       the (integrated) server must also read (keeping distant sub-levels loaded happens server-side). This is the
 *       Sable&times;Voxy compat: it exists so Sable sub-levels don't pop out at distance over Voxy's LOD terrain.
 *       Adjustable from Sodium's video settings too.</li>
 * </ul>
 *
 * <p>All accessors guard {@link ModConfigSpec#isLoaded()} and fall back to the default, so they are safe to call
 * before the configs have loaded. Every value sets an explicit {@code translation(...)} key defined in
 * {@code assets/micvoxy/lang/en_us.json}.</p>
 */
public final class MicVoxyConfig {

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec COMMON_SPEC;

    /** Prefix for every option's display-name translation key (see the lang file). */
    private static final String T = "micvoxy.config.";

    /** Default Simple Clouds render distance as a percent of Voxy's. */
    public static final int VOXY_SC_RENDER_PERCENT_DEFAULT = 100;

    /** Default sub-level render distance, in chunks (512 blocks - matches the reference mod's default). */
    public static final int SABLE_RENDER_DISTANCE_DEFAULT = 32;

    /** Default minimum block-fill percent for a LittleTiles block to be baked into Voxy's LOD (0 = bake all). */
    public static final int VOXY_LT_MIN_FILL_DEFAULT = 0;

    // --- CLIENT: Voxy x Simple Clouds ---
    private static final ModConfigSpec.BooleanValue VOXY_SC_MATCH_DISTANCE;
    private static final ModConfigSpec.IntValue VOXY_SC_RENDER_PERCENT;
    private static final ModConfigSpec.IntValue VOXY_SC_MAX_BLOCKS;
    private static final ModConfigSpec.BooleanValue VOXY_SC_BEHIND_LOD;
    private static final ModConfigSpec.BooleanValue VOXY_SC_BEHIND_LOD_SHADERS;

    // --- CLIENT: Voxy LOD transition ---
    private static final ModConfigSpec.IntValue VOXY_LOD_OVERLAP_BLOCKS;

    // --- CLIENT: Voxy x LittleTiles LOD ---
    private static final ModConfigSpec.BooleanValue VOXY_LT_IN_LOD;
    private static final ModConfigSpec.IntValue VOXY_LT_MIN_FILL_PERCENT;

    // --- COMMON: Sable render distance (Separate Sable Render Distance) ---
    private static final ModConfigSpec.IntValue SABLE_RENDER_DISTANCE_CHUNKS;
    private static final ModConfigSpec.BooleanValue SABLE_RENDER_KEEP_LOADED;
    private static final ModConfigSpec.BooleanValue SABLE_RENDER_GLOBAL_FAR_PLANE;

    static {
        // ================================ CLIENT ================================
        final ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Voxy x Simple Clouds compatibility").translation(T + "section.voxysc").push("voxy_simpleclouds");
        VOXY_SC_MATCH_DISTANCE = b
            .comment("Match Simple Clouds' render distance to Voxy's render distance.")
            .translation(T + "voxysc.matchRenderDistance")
            .define("matchRenderDistance", true);
        VOXY_SC_RENDER_PERCENT = b
            .comment("When matching is on, render clouds out to this percent of Voxy's render distance.",
                     "100 = exactly Voxy's distance; 50 = half (clouds end well before the LOD horizon); 200 = double.",
                     "Simple Clouds still clamps to its own cloud-area maximum, so very high values cap out there.")
            .translation(T + "voxysc.cloudRenderPercent")
            .defineInRange("cloudRenderPercent", VOXY_SC_RENDER_PERCENT_DEFAULT, 10, 400);
        VOXY_SC_MAX_BLOCKS = b
            .comment("Hard cap on the matched cloud render distance, in blocks (applied AFTER the percent above).",
                     "0 = no cap (let clouds follow Voxy all the way out). Voxy's LOD reaches very far (its default",
                     "16 sections = 8192 blocks), and matching clouds that far means Simple Clouds meshes a huge cloud",
                     "volume every frame. Lowering this trims the far cloud chunks for extra headroom. Try ~4096 if you",
                     "want clouds far but not all the way to the LOD horizon.")
            .translation(T + "voxysc.cloudRenderDistanceMaxBlocks")
            .defineInRange("cloudRenderDistanceMaxBlocks", 0, 0, 16384);
        VOXY_SC_BEHIND_LOD = b
            .comment("Render clouds behind Voxy's LOD terrain (force the depth-tested, draw-after-terrain pipeline",
                     "so distant LOD terrain occludes the clouds).")
            .translation(T + "voxysc.cloudsBehindLodTerrain")
            .define("cloudsBehindLodTerrain", true);
        VOXY_SC_BEHIND_LOD_SHADERS = b
            .comment("Under an Iris shaderpack, force Simple Clouds to render BEHIND Voxy's LOD terrain by writing the",
                     "LOD depth into the buffer the clouds depth-test against. Without this, the cloud layer draws over",
                     "distant LOD mountains. This is a 'behind LOD' fallback, not perfect depth: on shaderpacks that",
                     "don't natively support Voxy (e.g. Complementary) the projection isn't a perfect match, so a cloud",
                     "right in front of a near LOD hill can also be hidden. Turn off to let clouds draw over LOD instead.",
                     "Requires Iris.")
            .translation(T + "voxysc.cloudsBehindLodWithShaders")
            .define("cloudsBehindLodWithShaders", true);
        b.pop();

        b.comment("Voxy LOD transition smoothing").translation(T + "section.voxylod").push("voxy_lod");
        VOXY_LOD_OVERLAP_BLOCKS = b
            .comment("Aligns Voxy's LOD-cull edge with where vanilla actually stops rendering, to remove the ring of",
                     "missing chunks (void) at the render-distance edge. Voxy masks LOD by a chunk's NEAREST CORNER",
                     "while Sodium renders by ~chunk CENTRE, a ~half-chunk (8-block) mismatch that leaves a void. This",
                     "pulls Voxy's cull radius inward by this many blocks. ~8 is the sweet spot for most render",
                     "distances: too low still shows the void; too high (~16+) makes LOD overlap INTO the vanilla edge",
                     "and you see a border/seam (worst through water). Nudge by 2-4 if your render distance shows either.",
                     "0 = off (Voxy default void).")
            .translation(T + "voxylod.lodEdgeOverlapBlocks")
            .defineInRange("lodEdgeOverlapBlocks", 8, 0, 256);
        b.pop();

        b.comment("Voxy x LittleTiles LOD").translation(T + "section.voxylt").push("voxy_littletiles");
        VOXY_LT_IN_LOD = b
            .comment("Render LittleTiles blocks in Voxy's distant LOD terrain. Voxy bakes each LittleTiles block into",
                     "the LOD as ONE FULL voxel of its biggest tile's material. Turn off to leave LittleTiles out of",
                     "the LOD entirely (they still render normally inside the vanilla render distance). Applies as",
                     "chunks are scanned into the LOD - already-baked LOD data only updates when its chunks are next",
                     "loaded/changed.")
            .translation(T + "voxylt.renderInLod")
            .define("renderInLod", true);
        VOXY_LT_MIN_FILL_PERCENT = b
            .comment("Only bake a LittleTiles block into the LOD if its tiles fill at least this percent of the block's",
                     "volume. Because any included block becomes a FULL voxel at distance, sparse decorations (cables,",
                     "trims, thin poles) otherwise bloat into solid blocks in the LOD. 0 = bake every LittleTiles block",
                     "(Voxy's default behaviour); ~10-25 keeps substantial builds while dropping thin decor; 100 = only",
                     "completely filled blocks.")
            .translation(T + "voxylt.minFillPercent")
            .defineInRange("minFillPercent", VOXY_LT_MIN_FILL_DEFAULT, 0, 100);
        b.pop();

        CLIENT_SPEC = b.build();

        // ================================ COMMON ================================
        final ModConfigSpec.Builder c = new ModConfigSpec.Builder();

        c.comment("Sable render distance - let Sable sub-levels (vehicles/physics objects) render and stay loaded",
                  "far past the vanilla render distance, so they don't pop out at distance (e.g. with Voxy/LOD).",
                  "COMMON because keeping distant sub-levels loaded happens on the (integrated) server.")
            .translation(T + "section.sable")
            .push("sable_render");
        SABLE_RENDER_DISTANCE_CHUNKS = c
            .comment("How far away (in chunks) Sable sub-levels stay loaded and rendered. Higher values keep distant",
                     "sub-levels simulating + force-load their host chunks, which costs performance the further out",
                     "you go. Adjustable in-game from Sodium's video settings (Mod Options -> Make it Compatible: Voxy).")
            .translation(T + "sable.renderDistanceChunks")
            .defineInRange("renderDistanceChunks", SABLE_RENDER_DISTANCE_DEFAULT, 2, 4096);
        SABLE_RENDER_KEEP_LOADED = c
            .comment("Keep distant sub-levels (and their host chunks) loaded out to the render distance above. Required",
                     "for sub-levels to actually render at distance - Sable otherwise unloads them at the server's",
                     "chunk-ticking range (~the vanilla simulation distance), regardless of render distance.")
            .translation(T + "sable.keepSubLevelsLoaded")
            .define("keepSubLevelsLoaded", true);
        SABLE_RENDER_GLOBAL_FAR_PLANE = c
            .comment("Escape hatch: also push the whole camera's far clip plane out (vanilla GameRenderer projection).",
                     "The per-sub-level far-plane fix already covers the normal Sodium render path, so this is OFF by",
                     "default - it can desync Voxy's LOD terrain (Voxy reads the camera projection). Only enable if",
                     "sub-levels still clip at distance on the non-Sodium renderer.")
            .translation(T + "sable.extendGlobalFarPlane")
            .define("extendGlobalFarPlane", false);
        c.pop();

        COMMON_SPEC = c.build();
    }

    // --- Voxy x Simple Clouds (CLIENT) ---

    /** @return true if Simple Clouds' render distance should be driven by Voxy's. */
    public static boolean voxySimpleCloudsMatchDistance() {
        return !CLIENT_SPEC.isLoaded() || VOXY_SC_MATCH_DISTANCE.get();
    }

    /** Sets and persists whether Simple Clouds' render distance is matched to Voxy's. */
    public static void setVoxySimpleCloudsMatchDistance(final boolean value) {
        VOXY_SC_MATCH_DISTANCE.set(value);
        VOXY_SC_MATCH_DISTANCE.save();
    }

    /** @return Simple Clouds render distance as a percent of Voxy's render distance (when matching is on). */
    public static int voxySimpleCloudsRenderPercent() {
        return CLIENT_SPEC.isLoaded() ? VOXY_SC_RENDER_PERCENT.get() : VOXY_SC_RENDER_PERCENT_DEFAULT;
    }

    /** Sets and persists the Simple Clouds render-distance percent (used by the in-game video-settings slider). */
    public static void setVoxySimpleCloudsRenderPercent(final int percent) {
        VOXY_SC_RENDER_PERCENT.set(Math.max(10, Math.min(400, percent)));
        VOXY_SC_RENDER_PERCENT.save();
    }

    /** @return hard cap (blocks) on the matched cloud render distance, or {@code 0} for no cap. */
    public static int voxySimpleCloudsMaxBlocks() {
        return CLIENT_SPEC.isLoaded() ? VOXY_SC_MAX_BLOCKS.get() : 0;
    }

    /** Sets and persists the hard cap (blocks) on the matched cloud render distance (0 = no cap). */
    public static void setVoxySimpleCloudsMaxBlocks(final int blocks) {
        VOXY_SC_MAX_BLOCKS.set(Math.max(0, Math.min(16384, blocks)));
        VOXY_SC_MAX_BLOCKS.save();
    }

    /** @return true if clouds should be forced behind Voxy LOD terrain. */
    public static boolean voxySimpleCloudsBehindLod() {
        return !CLIENT_SPEC.isLoaded() || VOXY_SC_BEHIND_LOD.get();
    }

    /** Sets and persists whether clouds render behind Voxy LOD terrain. */
    public static void setVoxySimpleCloudsBehindLod(final boolean value) {
        VOXY_SC_BEHIND_LOD.set(value);
        VOXY_SC_BEHIND_LOD.save();
    }

    /** @return true if Voxy's LOD depth should be written into the vanilla buffer so clouds sit behind LOD under Iris. */
    public static boolean voxySimpleCloudsBehindLodShaders() {
        return !CLIENT_SPEC.isLoaded() || VOXY_SC_BEHIND_LOD_SHADERS.get();
    }

    /** Sets and persists whether clouds render behind Voxy LOD under an Iris shaderpack. */
    public static void setVoxySimpleCloudsBehindLodShaders(final boolean value) {
        VOXY_SC_BEHIND_LOD_SHADERS.set(value);
        VOXY_SC_BEHIND_LOD_SHADERS.save();
    }

    // --- Voxy LOD transition (CLIENT) ---

    /** @return blocks to pull Voxy's LOD-cull radius inward, so LOD fills the void ring at the vanilla render-distance edge. */
    public static int voxyLodEdgeOverlapBlocks() {
        return CLIENT_SPEC.isLoaded() ? VOXY_LOD_OVERLAP_BLOCKS.get() : 8;
    }

    /** Sets and persists the Voxy LOD edge overlap (blocks). */
    public static void setVoxyLodEdgeOverlapBlocks(final int blocks) {
        VOXY_LOD_OVERLAP_BLOCKS.set(Math.max(0, Math.min(256, blocks)));
        VOXY_LOD_OVERLAP_BLOCKS.save();
    }

    // --- Voxy x LittleTiles LOD (CLIENT) ---

    /** @return true if LittleTiles blocks should be baked into Voxy's LOD terrain at all. */
    public static boolean voxyLittleTilesInLod() {
        return !CLIENT_SPEC.isLoaded() || VOXY_LT_IN_LOD.get();
    }

    /** Sets and persists whether LittleTiles blocks are baked into Voxy's LOD terrain. */
    public static void setVoxyLittleTilesInLod(final boolean value) {
        VOXY_LT_IN_LOD.set(value);
        VOXY_LT_IN_LOD.save();
    }

    /** @return minimum percent of a block's volume LittleTiles must fill for it to be baked into the LOD (0 = all). */
    public static int voxyLittleTilesMinFillPercent() {
        return CLIENT_SPEC.isLoaded() ? VOXY_LT_MIN_FILL_PERCENT.get() : VOXY_LT_MIN_FILL_DEFAULT;
    }

    /** Sets and persists the minimum LittleTiles block-fill percent for LOD inclusion. */
    public static void setVoxyLittleTilesMinFillPercent(final int percent) {
        VOXY_LT_MIN_FILL_PERCENT.set(Math.max(0, Math.min(100, percent)));
        VOXY_LT_MIN_FILL_PERCENT.save();
    }

    // --- Sable render distance (COMMON) ---

    /** @return Sable sub-level render distance in chunks. */
    public static int sableRenderDistanceChunks() {
        return COMMON_SPEC.isLoaded() ? SABLE_RENDER_DISTANCE_CHUNKS.get() : SABLE_RENDER_DISTANCE_DEFAULT;
    }

    /** @return Sable sub-level tracking/render range in blocks (render distance x 16). */
    public static double sableRenderRangeBlocks() {
        return sableRenderDistanceChunks() * 16.0;
    }

    /**
     * Sets and persists the Sable sub-level render distance (in chunks). Used by the in-game video-settings slider;
     * clamped to the configured range.
     */
    public static void setSableRenderDistanceChunks(final int chunks) {
        SABLE_RENDER_DISTANCE_CHUNKS.set(Math.max(2, Math.min(4096, chunks)));
        SABLE_RENDER_DISTANCE_CHUNKS.save();
    }

    /** @return true if distant sub-levels (and their host chunks) should be kept loaded out to the render distance. */
    public static boolean sableRenderKeepLoaded() {
        return !COMMON_SPEC.isLoaded() || SABLE_RENDER_KEEP_LOADED.get();
    }

    /** Sets and persists whether distant Sable sub-levels (and their host chunks) stay loaded. */
    public static void setSableRenderKeepLoaded(final boolean value) {
        SABLE_RENDER_KEEP_LOADED.set(value);
        SABLE_RENDER_KEEP_LOADED.save();
    }

    /** @return true if the whole-camera far clip plane should also be extended (off by default; can desync Voxy LOD). */
    public static boolean sableRenderExtendGlobalFarPlane() {
        return COMMON_SPEC.isLoaded() && SABLE_RENDER_GLOBAL_FAR_PLANE.get();
    }

    /** Sets and persists whether the whole-camera far clip plane is also extended for Sable sub-levels. */
    public static void setSableRenderExtendGlobalFarPlane(final boolean value) {
        SABLE_RENDER_GLOBAL_FAR_PLANE.set(value);
        SABLE_RENDER_GLOBAL_FAR_PLANE.save();
    }

    private MicVoxyConfig() {}
}
