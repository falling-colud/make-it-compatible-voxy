package dev.micvoxy.betterfog_atmospherics;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Better Fog &times; Atmospherics</b> patch on both {@code betterfog} and {@code atmospherics} being
 * present.
 *
 * <p>Both mods want to own the fog colour. Better Fog writes it from the {@code ComputeFogColor} event and again
 * directly during its render-stage tick; Atmospherics writes its own per-biome colour at the tail of
 * {@code FogRenderer.setupColor}. Whichever lands last wins, which varies by code path, so the two produce a fog
 * colour that neither mod configured. This patch hands colour to Atmospherics outright and leaves Better Fog to do
 * what it is better at here &mdash; the fog's distance, density and shape.</p>
 *
 * <p>Unlike the other patches in this mod, this one has nothing to do with Voxy &mdash; it applies whenever those two
 * mods meet. It sits here because this is where the fog patches live (see the sibling Sable patch, which is likewise
 * gated only on its own target).</p>
 */
public final class BetterFogAtmosphericsMixinPlugin extends RequiredModsMixinPlugin {

    public BetterFogAtmosphericsMixinPlugin() {
        super("Better Fog x Atmospherics", ModIds.BETTER_FOG, ModIds.ATMOSPHERICS);
    }
}
