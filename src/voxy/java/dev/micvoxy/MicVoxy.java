package dev.micvoxy;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import dev.micvoxy.core.MicVoxyConfig;
import dev.micvoxy.core.ModIds;
import dev.micvoxy.voxy_simpleclouds.VoxySimpleCloudsPatch;

/**
 * <b>Make it Compatible: Voxy</b> &mdash; the Voxy half of Make it Compatible: small, self-contained compatibility
 * patches that make <a href="https://modrinth.com/mod/voxy">Voxy</a> play nicely with other mods. Each patch lives
 * in its own sub-package under {@code dev.micvoxy} and activates only when the mods it bridges are present, so the
 * mod loads cleanly with any subset of them installed.
 *
 * <h2>Patches shipped here</h2>
 * <ul>
 *   <li><b>Voxy &times; Simple Clouds</b> &mdash; cloud render distance follows Voxy's, and clouds render behind
 *       Voxy LOD terrain (event patch + a shader-path mixin, client).</li>
 *   <li><b>Voxy LOD transition</b> &mdash; removes the ring of missing chunks where vanilla rendering hands off to
 *       Voxy's LOD (mixin, client).</li>
 *   <li><b>Sable render distance</b> &mdash; the Sable&times;Voxy compat: Sable sub-levels (vehicles/physics
 *       objects) render and stay loaded far past the vanilla render distance so they don't pop out over Voxy's LOD
 *       terrain (mixins; the keep-loaded half runs on the server, hence this mod loads on both sides).</li>
 *   <li><b>Voxy &times; LittleTiles LOD</b> &mdash; config control over how much of LittleTiles renders in Voxy's
 *       LOD: a toggle, and a minimum block-fill percent so sparse decorations don't bloat into full blocks at
 *       distance (mixin, client).</li>
 *   <li><b>Voxy &times; Big Water</b> &mdash; bakes Voxy's LOD fluids at Big Water's texture scale, so the ocean
 *       doesn't switch from one texture per {@code N&times;N} blocks to one per block at the render-distance edge
 *       (mixin, client).</li>
 * </ul>
 *
 * <p>Rendering LittleTiles in LOD at all is handled by Voxy itself now (its {@code LittleTilesLodCompat}), so the
 * former Voxy&times;LittleTiles patch that lived here has been retired; the patch above only makes Voxy's built-in
 * support configurable.</p>
 *
 * <p>The Sable-only fixes (LittleTiles&times;Sable, Sable&times;Iris) live in the sibling mod
 * <b>Make it Compatible: Sable</b>; the Simple Clouds improvements live in <b>Better Simple Clouds</b>.</p>
 */
@Mod(MicVoxy.MOD_ID)
public final class MicVoxy {

    public static final String MOD_ID = "micvoxy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MicVoxy(final IEventBus modBus, final ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, MicVoxyConfig.COMMON_SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT)
            container.registerConfig(ModConfig.Type.CLIENT, MicVoxyConfig.CLIENT_SPEC);

        LOGGER.info("[Make it Compatible: Voxy] loaded - scanning for applicable compatibility patches.");

        // Mixin patches self-activate via their config plugins; we only log their status here.
        logPatch("Voxy x Simple Clouds (shaders)", ModIds.VOXY, ModIds.IRIS);
        logPatch("Voxy LOD transition", ModIds.VOXY);
        logPatch("Voxy LOD fog", ModIds.VOXY);
        logPatch("Voxy x Better Fog", ModIds.VOXY, ModIds.BETTER_FOG);
        logPatch("Voxy x Atmospherics", ModIds.VOXY, ModIds.ATMOSPHERICS);
        logPatch("Better Fog x Atmospherics", ModIds.BETTER_FOG, ModIds.ATMOSPHERICS);
        logPatch("Sable render distance", ModIds.SABLE);
        logPatch("Voxy x LittleTiles LOD", ModIds.VOXY, ModIds.LITTLETILES);
        logPatch("Voxy x Big Water", ModIds.VOXY, ModIds.BIG_WATER);

        // Event patches: register only when their mods are present and on the right side.
        registerVoxySimpleClouds();
    }

    private void registerVoxySimpleClouds() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            // client-only patch; on a dedicated server it is simply inactive
            logPatchStatus("Voxy x Simple Clouds", "inactive (server side)");
            return;
        }
        if (allPresent(ModIds.VOXY, ModIds.SIMPLE_CLOUDS)) {
            NeoForge.EVENT_BUS.register(VoxySimpleCloudsPatch.class);
            logPatchStatus("Voxy x Simple Clouds", "ACTIVE");
        } else {
            logPatch("Voxy x Simple Clouds", ModIds.VOXY, ModIds.SIMPLE_CLOUDS);
        }
    }

    private static boolean allPresent(final String... modIds) {
        final ModList mods = ModList.get();
        if (mods == null)
            return false;
        for (final String id : modIds)
            if (!mods.isLoaded(id))
                return false;
        return true;
    }

    private static void logPatch(final String name, final String... requiredMods) {
        final ModList mods = ModList.get();
        final StringBuilder missing = new StringBuilder();
        for (final String id : requiredMods)
            if (mods == null || !mods.isLoaded(id))
                missing.append(missing.length() == 0 ? "" : ", ").append(id);
        logPatchStatus(name, missing.length() == 0 ? "ACTIVE" : "dormant (missing: " + missing + ")");
    }

    private static void logPatchStatus(final String name, final String status) {
        LOGGER.info("[Make it Compatible: Voxy]   patch '{}' -> {}", name, status);
    }
}
