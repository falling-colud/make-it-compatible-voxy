package dev.micvoxy.betterfog_atmospherics;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import dev.micvoxy.core.MicVoxyConfig;

/**
 * Decides whether Better Fog's fog-colour writes should be dropped in favour of Atmospherics' per-biome colours.
 *
 * <p>Split out of the mixin so the decision is made in one place and can announce itself: the redirects in
 * {@link dev.micvoxy.betterfog_atmospherics.mixin.BetterFogColourMixin} carry {@code require = 0}, which means a
 * redirect that failed to bind would silently do nothing and look exactly like a working one. The one-shot log below
 * is what tells a bug report the difference.</p>
 */
public final class BetterFogColourBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Logged once, the first time a colour write is actually dropped. */
    private static volatile boolean loggedFirstSkip;

    /**
     * @return {@code true} if Better Fog's colour write should be dropped, leaving the fog colour to Atmospherics.
     *         Read fresh on every fog update, so toggling the option applies immediately.
     */
    public static boolean suppressBetterFogColour() {
        if (!MicVoxyConfig.atmosphericsOwnsFogColour())
            return false;

        if (!loggedFirstSkip) {
            loggedFirstSkip = true;
            LOGGER.info("[Make it Compatible: Voxy]   patch 'Better Fog x Atmospherics' active - dropping Better Fog's "
                + "fog-colour writes; Atmospherics owns the colour, Better Fog keeps distance/density/shape.");
        }
        return true;
    }

    private BetterFogColourBridge() {}
}
