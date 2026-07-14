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
                .addOption(lodEdge));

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
            .addPage(littleTilesPage);
    }
}
