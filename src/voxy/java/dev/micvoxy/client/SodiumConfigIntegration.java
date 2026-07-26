package dev.micvoxy.client;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPointForge;
import net.caffeinemc.mods.sodium.api.config.option.OptionImpact;
import net.caffeinemc.mods.sodium.api.config.structure.BooleanOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.IntegerOptionBuilder;
import net.caffeinemc.mods.sodium.api.config.structure.OptionPageBuilder;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import dev.micvoxy.core.MicVoxyConfig;
import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Surfaces Make it Compatible: Voxy's video/render options inside Sodium's video settings (and therefore Reese's
 * Sodium Options), split into pages, with the mod's icon on its entry.
 *
 * <p><b>Self-gating:</b> referenced nowhere in our own code; Sodium's config scanner finds it via the
 * {@link ConfigEntryPointForge} annotation, so nothing loads it when Sodium is absent. Each option binds straight to a
 * shared {@link MicVoxyConfig} setter/getter (edits apply immediately and persist). Every stateful option needs a
 * storage handler or Sodium 0.8 refuses to build it; our setters already save, so it's a no-op.</p>
 *
 * <p>Every bridged mod is optional, so each option is {@code setEnabled(false)} (greyed out, with the tooltip saying
 * which mod is needed) when its patch's target mods aren't installed - mirroring how the patches themselves stay
 * dormant.</p>
 */
@ConfigEntryPointForge("micvoxy")
public final class SodiumConfigIntegration implements ConfigEntryPoint {

    private static ResourceLocation id(final String path) {
        return ResourceLocation.fromNamespaceAndPath("micvoxy", path);
    }

    private static Component blocks(final int value) {
        return Component.literal(value + " blocks");
    }

    private static Component percent(final int value) {
        return Component.literal(value + "%");
    }

    /** The option's tooltip, with a "why is this greyed out" line appended when its target mods are missing. */
    private static Component gatedTooltip(final String text, final boolean enabled, final String requires) {
        return enabled ? Component.literal(text)
            : Component.literal(text + "\n\nDISABLED - requires " + requires + ", which isn't installed.");
    }

    @Override
    public void registerConfigLate(final ConfigBuilder builder) {
        // Presence of each patch's target mods; missing mods grey the options out rather than hiding them.
        final boolean hasVoxyClouds = RequiredModsMixinPlugin.allPresent(ModIds.VOXY, ModIds.SIMPLE_CLOUDS);
        final boolean hasVoxyCloudsIris = RequiredModsMixinPlugin.allPresent(ModIds.VOXY, ModIds.SIMPLE_CLOUDS, ModIds.IRIS);
        final boolean hasSable = RequiredModsMixinPlugin.allPresent(ModIds.SABLE);
        final boolean hasVoxy = RequiredModsMixinPlugin.allPresent(ModIds.VOXY);
        final boolean hasVoxyLittleTiles = RequiredModsMixinPlugin.allPresent(ModIds.VOXY, ModIds.LITTLETILES);
        final boolean hasVoxyBigWater = RequiredModsMixinPlugin.allPresent(ModIds.VOXY, ModIds.BIG_WATER);
        final boolean hasVoxyAtmospherics = RequiredModsMixinPlugin.allPresent(ModIds.VOXY, ModIds.ATMOSPHERICS);
        final boolean hasBetterFogAtmospherics = RequiredModsMixinPlugin.allPresent(ModIds.BETTER_FOG, ModIds.ATMOSPHERICS);

        // ---------- Cloud distance & occlusion (Voxy x Simple Clouds) ----------
        final BooleanOptionBuilder matchDistance = builder
            .createBooleanOption(id("cloud_match_distance"))
            .setName(Component.literal("Match Cloud Distance to Voxy"))
            .setTooltip(gatedTooltip(
                "Drive Simple Clouds' render distance from Voxy's LOD distance, so clouds reach as far as the LOD "
                    + "terrain. Off = Simple Clouds uses its own render distance.",
                hasVoxyClouds, "Voxy + Simple Clouds"))
            .setEnabled(hasVoxyClouds)
            .setImpact(OptionImpact.HIGH)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxySimpleCloudsMatchDistance,
                MicVoxyConfig::voxySimpleCloudsMatchDistance);

        final IntegerOptionBuilder cloudPercent = builder
            .createIntegerOption(id("cloud_render_percent"))
            .setName(Component.literal("Cloud Distance (% of Voxy)"))
            .setTooltip(gatedTooltip(
                "When matching is on, render Simple Clouds out to this percent of Voxy's render distance. 100% = the "
                    + "LOD horizon; lower pulls clouds in, higher pushes them out (Simple Clouds caps at its own max).",
                hasVoxyClouds, "Voxy + Simple Clouds"))
            .setEnabled(hasVoxyClouds)
            .setRange(10, 400, 10)
            .setDefaultValue(MicVoxyConfig.VOXY_SC_RENDER_PERCENT_DEFAULT)
            .setImpact(OptionImpact.HIGH)
            .setValueFormatter(SodiumConfigIntegration::percent)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxySimpleCloudsRenderPercent,
                MicVoxyConfig::voxySimpleCloudsRenderPercent);

        final IntegerOptionBuilder cloudMaxBlocks = builder
            .createIntegerOption(id("cloud_max_blocks"))
            .setName(Component.literal("Cloud Distance Cap"))
            .setTooltip(gatedTooltip(
                "Hard cap on the matched cloud render distance, in blocks (applied after the percent above). Off = no "
                    + "cap (follow Voxy all the way out). Lower trims far cloud chunks for extra headroom.",
                hasVoxyClouds, "Voxy + Simple Clouds"))
            .setEnabled(hasVoxyClouds)
            .setRange(0, 16384, 512)
            .setDefaultValue(0)
            .setImpact(OptionImpact.HIGH)
            .setValueFormatter(value -> value == 0 ? Component.literal("Off") : blocks(value))
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxySimpleCloudsMaxBlocks,
                MicVoxyConfig::voxySimpleCloudsMaxBlocks);

        final BooleanOptionBuilder behindLod = builder
            .createBooleanOption(id("cloud_behind_lod"))
            .setName(Component.literal("Clouds Behind LOD Terrain"))
            .setTooltip(gatedTooltip(
                "Render clouds behind Voxy's LOD terrain (draw-after-terrain, depth-tested) so distant LOD mountains "
                    + "occlude the clouds instead of clouds drawing over them.",
                hasVoxyClouds, "Voxy + Simple Clouds"))
            .setEnabled(hasVoxyClouds)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxySimpleCloudsBehindLod,
                MicVoxyConfig::voxySimpleCloudsBehindLod);

        final BooleanOptionBuilder behindLodShaders = builder
            .createBooleanOption(id("cloud_behind_lod_shaders"))
            .setName(Component.literal("Clouds Behind LOD (Shaders)"))
            .setTooltip(gatedTooltip(
                "Under an Iris shaderpack, write Voxy's LOD depth into the buffer clouds depth-test against, so clouds "
                    + "sit behind LOD terrain with shaders too. A fallback, not perfect depth on every shaderpack.",
                hasVoxyCloudsIris, "Voxy + Simple Clouds + Iris"))
            .setEnabled(hasVoxyCloudsIris)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxySimpleCloudsBehindLodShaders,
                MicVoxyConfig::voxySimpleCloudsBehindLodShaders);

        // ---------- Sable sub-levels (Sable x Voxy compat) ----------
        final IntegerOptionBuilder subLevelDistance = builder
            .createIntegerOption(id("sable_render_distance"))
            .setName(Component.literal("Sub-Level Render Distance"))
            .setTooltip(gatedTooltip(
                "How far (in chunks) Sable sub-levels - vehicles and physics objects - render and stay loaded. Higher "
                    + "keeps them visible further out (e.g. over Voxy/LOD terrain) but costs more performance.",
                hasSable, "Sable"))
            .setEnabled(hasSable)
            .setRange(16, 4096, 16)
            .setDefaultValue(MicVoxyConfig.SABLE_RENDER_DISTANCE_DEFAULT)
            .setImpact(OptionImpact.HIGH)
            .setValueFormatter(value -> Component.literal(value + " chunks"))
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setSableRenderDistanceChunks,
                MicVoxyConfig::sableRenderDistanceChunks);

        final BooleanOptionBuilder sableKeepLoaded = builder
            .createBooleanOption(id("sable_keep_loaded"))
            .setName(Component.literal("Keep Sub-Levels Loaded"))
            .setTooltip(gatedTooltip(
                "Keep distant sub-levels (and their host chunks) loaded out to the render distance above. Required for "
                    + "them to actually render at distance; off lets Sable unload them at the server's ticking range.",
                hasSable, "Sable"))
            .setEnabled(hasSable)
            .setImpact(OptionImpact.MEDIUM)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setSableRenderKeepLoaded, MicVoxyConfig::sableRenderKeepLoaded);

        final BooleanOptionBuilder sableFarPlane = builder
            .createBooleanOption(id("sable_far_plane"))
            .setName(Component.literal("Extend Global Far Plane"))
            .setTooltip(gatedTooltip(
                "Escape hatch: also push the whole camera's far clip plane out (vanilla projection). Off by default - "
                    + "it can desync Voxy's LOD terrain. Only enable if sub-levels still clip at distance.",
                hasSable, "Sable"))
            .setEnabled(hasSable)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(false)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setSableRenderExtendGlobalFarPlane,
                MicVoxyConfig::sableRenderExtendGlobalFarPlane);

        // ---------- Voxy LOD ----------
        final IntegerOptionBuilder lodEdge = builder
            .createIntegerOption(id("voxy_lod_edge_overlap"))
            .setName(Component.literal("Voxy LOD Edge Overlap"))
            .setTooltip(gatedTooltip(
                "Pull Voxy's LOD-cull radius inward by this many blocks to remove the ring of missing chunks (void) at "
                    + "the render-distance edge. ~8 is the sweet spot; too high makes LOD overlap into the vanilla edge. "
                    + "0 = off.",
                hasVoxy, "Voxy"))
            .setEnabled(hasVoxy)
            .setRange(0, 256, 1)
            .setDefaultValue(8)
            .setImpact(OptionImpact.LOW)
            .setValueFormatter(SodiumConfigIntegration::blocks)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyLodEdgeOverlapBlocks,
                MicVoxyConfig::voxyLodEdgeOverlapBlocks);

        // ---------- Fog on LOD terrain (Voxy) ----------
        final BooleanOptionBuilder lodFog = builder
            .createBooleanOption(id("voxy_lod_fog"))
            .setName(Component.literal("Fog on LOD Terrain"))
            .setTooltip(gatedTooltip(
                "Render fog on Voxy's LOD terrain. Voxy draws its LOD unfogged, which is why fog from any mod stops "
                    + "dead at the vanilla render distance and the LOD behind it stays crisp and fully lit. On, the "
                    + "LOD is fogged by whatever fog the game is using, so distance actually reads as distance. "
                    + "Needs Voxy's own 'environmental fog' option on.",
                hasVoxy, "Voxy"))
            .setEnabled(hasVoxy)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyLodFogEnabled, MicVoxyConfig::voxyLodFogEnabled);

        final IntegerOptionBuilder lodFogStrength = builder
            .createIntegerOption(id("voxy_lod_fog_strength"))
            .setName(Component.literal("LOD Fog Strength"))
            .setTooltip(gatedTooltip(
                "How strongly fog tints LOD terrain. 100% matches the vanilla terrain in front of it, so the two "
                    + "blend seamlessly; lower keeps distant LOD clearer than the fog says it should be, trading "
                    + "realism for seeing further. The fog-distance options decide where fog closes; this decides how "
                    + "opaque it gets out there.",
                hasVoxy, "Voxy"))
            .setEnabled(hasVoxy)
            .setRange(0, 100, 5)
            .setDefaultValue(MicVoxyConfig.VOXY_LOD_FOG_STRENGTH_DEFAULT)
            .setImpact(OptionImpact.LOW)
            .setValueFormatter(SodiumConfigIntegration::percent)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyLodFogStrength, MicVoxyConfig::voxyLodFogStrength);

        final BooleanOptionBuilder lodFogEdge = builder
            .createBooleanOption(id("voxy_lod_fog_edge"))
            .setName(Component.literal("Close Fog at World Edge"))
            .setTooltip(gatedTooltip(
                "Give the LOD its own fog curve that goes solid exactly where the terrain runs out. Fog is linear, so "
                    + "one curve can't be light up close AND cover the far edge - stretch it and the LOD's rim shows, "
                    + "shorten it and everything fogs in. This keeps your near fog exactly as configured and fades "
                    + "only the LOD, from the handoff to solid at the edge. Off = LOD reuses the vanilla curve.",
                hasVoxy, "Voxy"))
            .setEnabled(hasVoxy)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyLodFogFadeAtEdge, MicVoxyConfig::voxyLodFogFadeAtEdge);

        // ---------- LittleTiles in LOD (Voxy x LittleTiles) ----------
        final BooleanOptionBuilder littleTilesInLod = builder
            .createBooleanOption(id("littletiles_in_lod"))
            .setName(Component.literal("LittleTiles in Voxy LOD"))
            .setTooltip(gatedTooltip(
                "Bake LittleTiles blocks into Voxy's distant LOD terrain (each block becomes one full voxel of its "
                    + "biggest tile's material). Off leaves LittleTiles out of the LOD; they still render normally up "
                    + "close. Applies to newly scanned chunks - already-baked LOD updates as its chunks reload.",
                hasVoxyLittleTiles, "Voxy + LittleTiles"))
            .setEnabled(hasVoxyLittleTiles)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyLittleTilesInLod, MicVoxyConfig::voxyLittleTilesInLod);

        final IntegerOptionBuilder littleTilesMinFill = builder
            .createIntegerOption(id("littletiles_min_fill"))
            .setName(Component.literal("Min Block Fill for LOD"))
            .setTooltip(gatedTooltip(
                "Only bake a LittleTiles block into the LOD if its tiles fill at least this percent of the block. Any "
                    + "included block becomes a FULL block at distance, so sparse decor (cables, trims, thin poles) "
                    + "bloats into solid blocks - raise this to drop it. 0% = include everything (Voxy default). "
                    + "Applies to newly scanned chunks.",
                hasVoxyLittleTiles, "Voxy + LittleTiles"))
            .setEnabled(hasVoxyLittleTiles)
            .setRange(0, 100, 5)
            .setDefaultValue(MicVoxyConfig.VOXY_LT_MIN_FILL_DEFAULT)
            .setImpact(OptionImpact.LOW)
            .setValueFormatter(SodiumConfigIntegration::percent)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyLittleTilesMinFillPercent,
                MicVoxyConfig::voxyLittleTilesMinFillPercent);

        // ---------- Fluid texture scale in LOD (Voxy x Big Water) ----------
        final BooleanOptionBuilder bigWaterScale = builder
            .createBooleanOption(id("bigwater_match_scale"))
            .setName(Component.literal("Match Fluid Texture Scale in LOD"))
            .setTooltip(gatedTooltip(
                "Bake Voxy's LOD fluids at Big Water's texture scale. Big Water spreads one fluid texture over an NxN "
                    + "block area, but only inside Sodium's chunk mesher - Voxy bakes its LOD through vanilla's fluid "
                    + "renderer, so distant water otherwise carries N times finer detail than the water in front of "
                    + "it, right at the seam. Applies as block states are first baked into the LOD.",
                hasVoxyBigWater, "Voxy + Big Water"))
            .setEnabled(hasVoxyBigWater)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyBigWaterMatchScale, MicVoxyConfig::voxyBigWaterMatchScale);

        // ---------- Fog distance (Voxy x Atmospherics) ----------
        final BooleanOptionBuilder matchFog = builder
            .createBooleanOption(id("atmospherics_match_fog"))
            .setName(Component.literal("Match Fog Distance to Voxy"))
            .setTooltip(gatedTooltip(
                "Move Atmospherics' fog end out to Voxy's LOD horizon instead of letting it close inside the vanilla "
                    + "render distance. Voxy's LOD renders unfogged, so without this the LOD sits crisp and fully lit "
                    + "right behind a wall of fog. Fog still builds from near the camera - only the end moves. "
                    + "Off = Atmospherics' own distances, unchanged.",
                hasVoxyAtmospherics, "Voxy + Atmospherics"))
            .setEnabled(hasVoxyAtmospherics)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyAtmosphericsMatchFogDistance,
                MicVoxyConfig::voxyAtmosphericsMatchFogDistance);

        final IntegerOptionBuilder fogPercent = builder
            .createIntegerOption(id("atmospherics_fog_percent"))
            .setName(Component.literal("Fog Distance (% of Voxy)"))
            .setTooltip(gatedTooltip(
                "Where the fog closes, as a percent of the LOD edge - where terrain actually runs out (~1536 blocks), "
                    + "not the render distance. 100% = fog solid right at the edge: normal chunks, seam and LOD share "
                    + "one continuous curve, so the world edge is hidden and the seam has no kink. Lower closes it "
                    + "sooner for denser near fog and a smoother seam, trading some visible LOD. 60-70% = obvious haze.",
                hasVoxyAtmospherics, "Voxy + Atmospherics"))
            .setEnabled(hasVoxyAtmospherics)
            .setRange(10, 200, 5)
            .setDefaultValue(MicVoxyConfig.VOXY_ATMO_FOG_PERCENT_DEFAULT)
            .setImpact(OptionImpact.LOW)
            .setValueFormatter(SodiumConfigIntegration::percent)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyAtmosphericsFogPercent,
                MicVoxyConfig::voxyAtmosphericsFogPercent);

        final BooleanOptionBuilder atmosphericsOwnsColour = builder
            .createBooleanOption(id("atmospherics_owns_fog_colour"))
            .setName(Component.literal("Atmospherics Owns Fog Colour"))
            .setTooltip(gatedTooltip(
                "Let Atmospherics set the fog colour and stop Better Fog writing it. Both mods write the colour and "
                    + "overwrite each other, so you get one neither configured. On, Atmospherics' per-biome colours "
                    + "apply cleanly and Better Fog still drives the fog's distance, density and shape.",
                hasBetterFogAtmospherics, "Better Fog + Atmospherics"))
            .setEnabled(hasBetterFogAtmospherics)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setAtmosphericsOwnsFogColour,
                MicVoxyConfig::atmosphericsOwnsFogColour);

        final BooleanOptionBuilder fogColourFromSky = builder
            .createBooleanOption(id("atmospherics_fog_colour_from_sky"))
            .setName(Component.literal("Fog Colour from Sky"))
            .setTooltip(gatedTooltip(
                "Use Atmospherics' sky colour for the fog too. Fully fogged terrain IS the fog colour, so it only "
                    + "disappears if the sky behind it matches - vanilla and Better Fog both guarantee that, "
                    + "Atmospherics sets the two separately. When they differ, the far edge of the LOD shows as a disc "
                    + "of fog colour against a different sky, and more fog only makes it more solid.",
                hasVoxyAtmospherics, "Voxy + Atmospherics"))
            .setEnabled(hasVoxyAtmospherics)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setVoxyAtmosphericsFogColourFromSky,
                MicVoxyConfig::voxyAtmosphericsFogColourFromSky);

        final BooleanOptionBuilder betterFogOwnsDistance = builder
            .createBooleanOption(id("betterfog_owns_distance"))
            .setName(Component.literal("Better Fog Owns Fog Distance"))
            .setTooltip(gatedTooltip(
                "Split the fog between the two mods: Better Fog drives everything distance-shaped - where the fog "
                    + "starts and closes, its density curve and shape, its cave/void/water/lava handling - and "
                    + "Atmospherics drives the colour. Without this, Atmospherics overwrites Better Fog's distances "
                    + "purely because its injection runs later in the same method.",
                hasBetterFogAtmospherics, "Better Fog + Atmospherics"))
            .setEnabled(hasBetterFogAtmospherics)
            .setImpact(OptionImpact.LOW)
            .setDefaultValue(true)
            .setStorageHandler(() -> {})
            .setBinding(MicVoxyConfig::setBetterFogOwnsFogDistance, MicVoxyConfig::betterFogOwnsFogDistance);

        // ===================== Pages (each shows as its own category in Reese's) =====================
        final OptionPageBuilder cloudsPage = builder.createOptionPage()
            .setName(Component.literal("Clouds x Voxy"))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("Distance & Occlusion"))
                .addOption(matchDistance)
                .addOption(cloudPercent)
                .addOption(cloudMaxBlocks)
                .addOption(behindLod)
                .addOption(behindLodShaders));

        final OptionPageBuilder sablePage = builder.createOptionPage()
            .setName(Component.literal("Sable"))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("Sable Sub-Levels"))
                .addOption(subLevelDistance)
                .addOption(sableKeepLoaded)
                .addOption(sableFarPlane));

        final OptionPageBuilder voxyLodPage = builder.createOptionPage()
            .setName(Component.literal("Voxy LOD"))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("LOD Transition"))
                .addOption(lodEdge))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("LOD Fog"))
                .addOption(lodFog)
                .addOption(lodFogEdge)
                .addOption(lodFogStrength))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("Fluids in LOD"))
                .addOption(bigWaterScale));

        final OptionPageBuilder atmosphericsPage = builder.createOptionPage()
            .setName(Component.literal("Atmospherics"))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("Fog Distance"))
                .addOption(matchFog)
                .addOption(fogPercent))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("Fog Colour"))
                .addOption(fogColourFromSky)
                .addOption(atmosphericsOwnsColour)
                .addOption(betterFogOwnsDistance));

        final OptionPageBuilder littleTilesPage = builder.createOptionPage()
            .setName(Component.literal("Little Tiles"))
            .addOptionGroup(builder.createOptionGroup()
                .setName(Component.literal("LittleTiles in LOD"))
                .addOption(littleTilesInLod)
                .addOption(littleTilesMinFill));

        builder.registerOwnModOptions()
            .setName("Make it Compatible: Voxy")
            .setNonTintedIcon(ResourceLocation.fromNamespaceAndPath("micvoxy", "textures/gui/mod_icon.png"))
            .addPage(cloudsPage)
            .addPage(sablePage)
            .addPage(voxyLodPage)
            .addPage(littleTilesPage)
            .addPage(atmosphericsPage);
    }
}
