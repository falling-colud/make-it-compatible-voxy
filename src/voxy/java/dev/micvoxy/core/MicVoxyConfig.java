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

    /** Default cloud-fog end as a percent of the cloud render distance. */
    public static final int VOXY_SC_FOG_PERCENT_DEFAULT = 100;

    /** Default sub-level render distance, in chunks (512 blocks - matches the reference mod's default). */
    public static final int SABLE_RENDER_DISTANCE_DEFAULT = 32;

    /** Default minimum block-fill percent for a LittleTiles block to be baked into Voxy's LOD (0 = bake all). */
    public static final int VOXY_LT_MIN_FILL_DEFAULT = 0;

    /**
     * Default fog end for the Atmospherics patch, as a percent of Voxy's <em>LOD edge</em> (where terrain actually
     * runs out), not of its render distance.
     *
     * <p>At 100 the fog would close exactly at the edge of the loaded LOD; the default sits a little inside that so the
     * outermost ring of terrain is already solid fog and the world edge is comfortably hidden, while the near chunks,
     * the vanilla&rarr;LOD seam and the LOD all share one continuous linear curve. Lower still means denser near fog
     * and a smoother seam at the cost of visible LOD; higher exposes the edge. The old behaviour anchored this to the
     * render distance (8192) instead of the edge (~1536 with distant gen), which stretched the fog five times too far
     * and left the near chunks looking unfogged.</p>
     */
    public static final int VOXY_ATMO_FOG_PERCENT_DEFAULT = 75;

    /** Default strength of the fog applied to Voxy's LOD terrain, as a percent (100 = match the vanilla terrain). */
    public static final int VOXY_LOD_FOG_STRENGTH_DEFAULT = 100;

    // --- CLIENT: Voxy x Simple Clouds ---
    private static final ModConfigSpec.BooleanValue VOXY_SC_MATCH_DISTANCE;
    private static final ModConfigSpec.IntValue VOXY_SC_RENDER_PERCENT;
    private static final ModConfigSpec.IntValue VOXY_SC_MAX_BLOCKS;
    private static final ModConfigSpec.BooleanValue VOXY_SC_BEHIND_LOD;
    private static final ModConfigSpec.BooleanValue VOXY_SC_BEHIND_LOD_SHADERS;
    private static final ModConfigSpec.BooleanValue VOXY_SC_FOG_FOLLOWS_CLOUDS;
    private static final ModConfigSpec.IntValue VOXY_SC_FOG_PERCENT;

    // --- CLIENT: Voxy LOD transition ---
    private static final ModConfigSpec.IntValue VOXY_LOD_OVERLAP_BLOCKS;

    // --- CLIENT: Voxy x LittleTiles LOD ---
    private static final ModConfigSpec.BooleanValue VOXY_LT_IN_LOD;
    private static final ModConfigSpec.IntValue VOXY_LT_MIN_FILL_PERCENT;

    // --- CLIENT: Voxy x Big Water ---
    private static final ModConfigSpec.BooleanValue VOXY_BW_MATCH_SCALE;

    // --- CLIENT: Voxy x Atmospherics ---
    private static final ModConfigSpec.BooleanValue VOXY_ATMO_MATCH_FOG;
    private static final ModConfigSpec.IntValue VOXY_ATMO_FOG_PERCENT;

    // --- CLIENT: Better Fog x Atmospherics ---
    private static final ModConfigSpec.BooleanValue BF_ATMO_OWNS_FOG_COLOUR;
    private static final ModConfigSpec.BooleanValue BF_ATMO_BF_OWNS_DISTANCE;

    // --- CLIENT: Voxy LOD fog ---
    private static final ModConfigSpec.BooleanValue VOXY_LOD_FOG;
    private static final ModConfigSpec.IntValue VOXY_LOD_FOG_STRENGTH;
    private static final ModConfigSpec.BooleanValue VOXY_LOD_FOG_FADE_EDGE;
    private static final ModConfigSpec.BooleanValue VOXY_ATMO_FOG_COLOUR_FROM_SKY;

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
        VOXY_SC_FOG_FOLLOWS_CLOUDS = b
            .comment("Fog the clouds over the CLOUD render distance instead of the terrain's. Simple Clouds fogs its",
                     "clouds with the ordinary shader fog, which is tuned for terrain - and terrain fog is set to close",
                     "at Voxy's LOD data edge, far nearer than the distance clouds are drawn over. Every cloud past that",
                     "point is then clamped to fully fogged and the sky flattens into a sheet of fog colour. With this",
                     "on, the fog is stretched to the cloud distance just for the cloud pass (same curve, same colour,",
                     "just spread over the range the clouds actually occupy) and restored straight after, so terrain and",
                     "sky are untouched. Only ever pushes the fog outward - if clouds already sit inside the terrain fog",
                     "nothing changes.")
            .translation(T + "voxysc.cloudFogFollowsClouds")
            .define("cloudFogFollowsCloudDistance", true);
        VOXY_SC_FOG_PERCENT = b
            .comment("How far out the cloud fog closes, as a percent of the cloud render distance. 100 = a cloud on the",
                     "far horizon is fully fogged, exactly as terrain is at the terrain horizon. Lower brings the fog in",
                     "so distant clouds fade sooner; higher keeps far clouds clearer.")
            .translation(T + "voxysc.cloudFogPercent")
            .defineInRange("cloudFogPercent", VOXY_SC_FOG_PERCENT_DEFAULT, 10, 200);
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

        b.comment("Voxy x Big Water compatibility").translation(T + "section.voxybw").push("voxy_bigwater");
        VOXY_BW_MATCH_SCALE = b
            .comment("Bake Voxy's LOD fluids at Big Water's texture scale, so water doesn't change texture where the",
                     "LOD takes over. Big Water spreads one fluid texture across an NxN block area, but it only does",
                     "that inside Sodium's chunk mesher. Voxy bakes its LOD models through vanilla's fluid renderer",
                     "instead, which Big Water never touches - so the LOD keeps vanilla's one-texture-per-block mapping",
                     "and distant water carries N times finer detail than the water in front of it, right at the seam",
                     "where it shows most. With this on, the bake uses Big Water's sprite and scale as well.",
                     "A LOD model is baked per BLOCK STATE, so it gets one fixed slice of the texture (the one Big Water",
                     "draws at world 0,0) rather than the NxN variation the near chunks have - the scale matches, the",
                     "per-block variation can't. LOD is drawn from mips of those bakes, so past the handoff what shows",
                     "is the texture's density and average colour, and both then agree.",
                     "Applies as block states are first baked - already-baked LOD models keep the old scale until Voxy's",
                     "model cache is rebuilt. Does nothing while Big Water is idle (no pack active and its scale at 1).")
            .translation(T + "voxybw.matchFluidTextureScale")
            .define("matchFluidTextureScale", true);
        b.pop();

        b.comment("Voxy x Atmospherics compatibility").translation(T + "section.voxyatmo").push("voxy_atmospherics");
        VOXY_ATMO_MATCH_FOG = b
            .comment("Move Atmospherics' fog end out to Voxy's LOD horizon instead of letting it close inside the",
                     "vanilla render distance. Atmospherics fogs to full opacity at a fixed block distance (150 by",
                     "default), but Voxy's LOD terrain renders with no fog at all - so distant LOD stays crisp and fully",
                     "lit right behind a wall of fog. Pushing the end out leaves the fog near zero where the unfogged",
                     "LOD takes over, which is what that handoff needs to blend. Atmospherics' own fog START is left",
                     "alone, so fog still builds from near the camera. Off = use Atmospherics' distances unchanged.")
            .translation(T + "voxyatmo.matchFogDistance")
            .define("matchFogDistance", true);
        VOXY_ATMO_FOG_PERCENT = b
            .comment("Where the fog closes, as a percent of the LOD EDGE - where terrain actually runs out (the distant-",
                     "gen radius, ~1536 blocks by default), NOT the render distance. 100 = fog solid exactly at the",
                     "edge: the normal chunks, the seam and the LOD all sit on one continuous curve that hides the world",
                     "edge with no kink at the handoff. Lower closes the fog before the edge - denser fog on the normal",
                     "chunks and a smoother seam, trading away some visible LOD. The fog is linear, so this really sets",
                     "how much haze the near view carries: 100 is the lightest that still covers the edge, 60-70 gives",
                     "obvious near fog. Never pulls the fog closer than Atmospherics asked for.")
            .translation(T + "voxyatmo.fogDistancePercent")
            .defineInRange("fogDistancePercent", VOXY_ATMO_FOG_PERCENT_DEFAULT, 10, 200);
        VOXY_ATMO_FOG_COLOUR_FROM_SKY = b
            .comment("Use Atmospherics' SKY colour for the fog as well, instead of its separate fog colour. Terrain",
                     "that has fully faded out is exactly the fog colour, so it only really disappears if the sky",
                     "behind it is that colour too - vanilla derives its fog colour from the sky and Better Fog",
                     "repaints the sky to match its fog, which is why neither ever shows a hard rim where terrain runs",
                     "out. Atmospherics sets fog colour and sky colour independently, so when they differ the far edge",
                     "of Voxy's LOD reads as a disc of fog colour cut out of a different sky, and adding more fog only",
                     "makes that disc more solid.",
                     "This recolours the fog everywhere - near ring and LOD alike - so they cannot disagree. Doing it",
                     "for the distant terrain only would swap the rim at the horizon for a colour break at the",
                     "render-distance handoff, which is worse and more obvious. Where a biome already has both colours",
                     "set the same (Atmospherics' defaults do) this changes nothing.")
            .translation(T + "voxyatmo.fogColourFromSky")
            .define("fogColourFromSky", true);
        b.pop();

        b.comment("Better Fog x Atmospherics compatibility").translation(T + "section.bfatmo").push("betterfog_atmospherics");
        BF_ATMO_OWNS_FOG_COLOUR = b
            .comment("Let Atmospherics own the fog COLOUR and stop Better Fog from writing it. Both mods set the fog",
                     "colour - Better Fog from the ComputeFogColor event and again during its render-stage tick,",
                     "Atmospherics from its own per-biome settings - so whichever lands last wins and you get a colour",
                     "neither mod configured. With this on, Atmospherics' per-biome colours apply cleanly and Better Fog",
                     "still controls the fog's distance, density and shape. Off = both mods write the colour (Better",
                     "Fog's own behaviour). Only does anything when BOTH mods are installed.")
            .translation(T + "bfatmo.atmosphericsOwnsFogColour")
            .define("atmosphericsOwnsFogColour", true);
        BF_ATMO_BF_OWNS_DISTANCE = b
            .comment("Let Better Fog own the fog's DISTANCE and stop Atmospherics from setting it. Pairs with the",
                     "option above to split the job down the middle: Better Fog drives everything distance-shaped -",
                     "where the fog starts and closes, its density curve and shape, its cave/void/water/lava handling -",
                     "and Atmospherics drives the colour. Each mod does the half it is better at instead of the two",
                     "overwriting each other's uniforms.",
                     "Without this, Atmospherics wins the distance purely by ordering: Better Fog sets its distances",
                     "from the RenderFog event fired inside FogRenderer.setupFog, and Atmospherics writes its own from",
                     "an injection at that same method's tail, which runs afterwards. Off = Atmospherics sets the fog",
                     "distance as well (and wins). Only does anything when BOTH mods are installed.")
            .translation(T + "bfatmo.betterFogOwnsFogDistance")
            .define("betterFogOwnsFogDistance", true);
        b.pop();

        b.comment("Voxy LOD fog").translation(T + "section.voxylodfog").push("voxy_lod_fog");
        VOXY_LOD_FOG = b
            .comment("Render fog on Voxy's LOD terrain. Voxy's LOD is drawn unfogged - its blit shader has a fog step,",
                     "but Voxy hands it an all-zero fog colour, so the step never runs. That is why fog from ANY mod",
                     "(vanilla, Atmospherics, Better Fog) stops at the vanilla render distance and the LOD behind it",
                     "stays crisp and fully lit. With this on, the LOD is fogged by whatever fog the game is currently",
                     "using, so distant terrain recedes into it properly. Requires Voxy's own 'use environmental fog'",
                     "option to be on (it is by default) - the uniforms this fills in only exist when it is.")
            .translation(T + "voxylodfog.renderFogOnLod")
            .define("renderFogOnLod", true);
        VOXY_LOD_FOG_STRENGTH = b
            .comment("How strongly the fog tints LOD terrain, as a percent. 100 = the same fog the vanilla terrain in",
                     "front of it gets, so the two match seamlessly; lower keeps distant LOD clearer than the fog says",
                     "it should be, which trades a little realism for seeing further. Pair with the fog-distance",
                     "options above: those decide WHERE the fog closes, this decides how opaque it gets on the LOD.")
            .translation(T + "voxylodfog.fogStrength")
            .defineInRange("fogStrength", VOXY_LOD_FOG_STRENGTH_DEFAULT, 0, 100);
        VOXY_LOD_FOG_FADE_EDGE = b
            .comment("Give the LOD its OWN fog curve that closes at the world edge, instead of reusing the same curve as",
                     "the normal chunks. OFF by default, and usually best left off. The idea was to let the near view",
                     "stay clear while still fogging the far LOD edge, but because that second curve is pinned to the",
                     "render-distance handoff it has a high floor: LOD that appears close to the player - which happens",
                     "whenever the normal chunks around you haven't finished loading - comes out far too foggy. With",
                     "this off, the LOD uses exactly the same fog as the normal chunks, so a near LOD chunk looks like",
                     "near terrain whether or not its normal chunk has loaded, and the fog-distance percent alone",
                     "decides where everything closes. Leave off unless you specifically want the separate far-edge",
                     "fade and always keep your normal chunks loaded.")
            .translation(T + "voxylodfog.fadeAtEdge")
            .define("fadeAtWorldEdge", false);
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

    /** @return true if the fog should be stretched to the cloud render distance during the cloud pass. */
    public static boolean voxySimpleCloudsFogFollowsClouds() {
        return !CLIENT_SPEC.isLoaded() || VOXY_SC_FOG_FOLLOWS_CLOUDS.get();
    }

    /** Sets and persists whether cloud fog follows the cloud render distance. */
    public static void setVoxySimpleCloudsFogFollowsClouds(final boolean value) {
        VOXY_SC_FOG_FOLLOWS_CLOUDS.set(value);
        VOXY_SC_FOG_FOLLOWS_CLOUDS.save();
    }

    /** @return where the cloud fog closes, as a percent of the cloud render distance. */
    public static int voxySimpleCloudsFogPercent() {
        return CLIENT_SPEC.isLoaded() ? VOXY_SC_FOG_PERCENT.get() : VOXY_SC_FOG_PERCENT_DEFAULT;
    }

    /** Sets and persists the cloud-fog percent. */
    public static void setVoxySimpleCloudsFogPercent(final int percent) {
        VOXY_SC_FOG_PERCENT.set(Math.max(10, Math.min(200, percent)));
        VOXY_SC_FOG_PERCENT.save();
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

    // --- Voxy x Big Water (CLIENT) ---

    /** @return true if Voxy's LOD fluid models should be baked at Big Water's texture scale. */
    public static boolean voxyBigWaterMatchScale() {
        return !CLIENT_SPEC.isLoaded() || VOXY_BW_MATCH_SCALE.get();
    }

    /** Sets and persists whether Voxy's LOD fluids follow Big Water's texture scale. */
    public static void setVoxyBigWaterMatchScale(final boolean value) {
        VOXY_BW_MATCH_SCALE.set(value);
        VOXY_BW_MATCH_SCALE.save();
    }

    // --- Voxy x Atmospherics (CLIENT) ---

    /** @return true if Atmospherics' fog end should be moved out to Voxy's LOD horizon. */
    public static boolean voxyAtmosphericsMatchFogDistance() {
        return !CLIENT_SPEC.isLoaded() || VOXY_ATMO_MATCH_FOG.get();
    }

    /** Sets and persists whether Atmospherics' fog end follows Voxy's LOD distance. */
    public static void setVoxyAtmosphericsMatchFogDistance(final boolean value) {
        VOXY_ATMO_MATCH_FOG.set(value);
        VOXY_ATMO_MATCH_FOG.save();
    }

    /** @return where the fog closes, as a percent of Voxy's render distance (100 = at the LOD horizon). */
    public static int voxyAtmosphericsFogPercent() {
        return CLIENT_SPEC.isLoaded() ? VOXY_ATMO_FOG_PERCENT.get() : VOXY_ATMO_FOG_PERCENT_DEFAULT;
    }

    /** Sets and persists the Atmospherics fog-end percent (used by the in-game video-settings slider). */
    public static void setVoxyAtmosphericsFogPercent(final int percent) {
        VOXY_ATMO_FOG_PERCENT.set(Math.max(10, Math.min(400, percent)));
        VOXY_ATMO_FOG_PERCENT.save();
    }

    /** @return true if Atmospherics' sky colour should drive the fog colour too, so fogged terrain matches the sky. */
    public static boolean voxyAtmosphericsFogColourFromSky() {
        return !CLIENT_SPEC.isLoaded() || VOXY_ATMO_FOG_COLOUR_FROM_SKY.get();
    }

    /** Sets and persists whether the fog colour is taken from Atmospherics' sky colour. */
    public static void setVoxyAtmosphericsFogColourFromSky(final boolean value) {
        VOXY_ATMO_FOG_COLOUR_FROM_SKY.set(value);
        VOXY_ATMO_FOG_COLOUR_FROM_SKY.save();
    }

    // --- Better Fog x Atmospherics (CLIENT) ---

    /**
     * @return true if Atmospherics should own the fog colour, with Better Fog's colour writes dropped. Read from the
     *         render path on every fog update, so it takes effect the moment it is toggled.
     */
    public static boolean atmosphericsOwnsFogColour() {
        return !CLIENT_SPEC.isLoaded() || BF_ATMO_OWNS_FOG_COLOUR.get();
    }

    /** Sets and persists whether Atmospherics owns the fog colour instead of Better Fog. */
    public static void setAtmosphericsOwnsFogColour(final boolean value) {
        BF_ATMO_OWNS_FOG_COLOUR.set(value);
        BF_ATMO_OWNS_FOG_COLOUR.save();
    }

    /** @return true if Better Fog should own the fog distance, with Atmospherics declining to set it. */
    public static boolean betterFogOwnsFogDistance() {
        return !CLIENT_SPEC.isLoaded() || BF_ATMO_BF_OWNS_DISTANCE.get();
    }

    /** Sets and persists whether Better Fog owns the fog distance. */
    public static void setBetterFogOwnsFogDistance(final boolean value) {
        BF_ATMO_BF_OWNS_DISTANCE.set(value);
        BF_ATMO_BF_OWNS_DISTANCE.save();
    }

    // --- Voxy LOD fog (CLIENT) ---

    /** @return true if Voxy's LOD terrain should be fogged with the game's current fog. */
    public static boolean voxyLodFogEnabled() {
        return !CLIENT_SPEC.isLoaded() || VOXY_LOD_FOG.get();
    }

    /** Sets and persists whether Voxy's LOD terrain is fogged. */
    public static void setVoxyLodFogEnabled(final boolean value) {
        VOXY_LOD_FOG.set(value);
        VOXY_LOD_FOG.save();
    }

    /** @return how strongly fog tints LOD terrain, as a percent (100 = match the vanilla terrain in front of it). */
    public static int voxyLodFogStrength() {
        return CLIENT_SPEC.isLoaded() ? VOXY_LOD_FOG_STRENGTH.get() : VOXY_LOD_FOG_STRENGTH_DEFAULT;
    }

    /** Sets and persists the LOD fog strength percent. */
    public static void setVoxyLodFogStrength(final int percent) {
        VOXY_LOD_FOG_STRENGTH.set(Math.max(0, Math.min(100, percent)));
        VOXY_LOD_FOG_STRENGTH.save();
    }

    /** @return true if the LOD should use its own fog curve, closing at the world edge rather than reusing vanilla's. */
    public static boolean voxyLodFogFadeAtEdge() {
        return !CLIENT_SPEC.isLoaded() || VOXY_LOD_FOG_FADE_EDGE.get();
    }

    /** Sets and persists whether the LOD fog closes at the world edge. */
    public static void setVoxyLodFogFadeAtEdge(final boolean value) {
        VOXY_LOD_FOG_FADE_EDGE.set(value);
        VOXY_LOD_FOG_FADE_EDGE.save();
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
