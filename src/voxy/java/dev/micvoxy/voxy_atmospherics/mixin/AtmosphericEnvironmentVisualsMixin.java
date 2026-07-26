package dev.micvoxy.voxy_atmospherics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.micvoxy.core.MicVoxyConfig;
import dev.micvoxy.voxy_atmospherics.AtmosphericsFogBridge;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Moves Atmospherics' per-biome fog end out to Voxy's LOD horizon, so its fog stops walling off LOD terrain.
 *
 * <p>Atmospherics resolves the blended fog start/end for the camera's biome here and its {@code FogRenderer} mixin
 * feeds them straight to {@code RenderSystem.setShaderFogStart/End}. Both are absolute block distances from the biome
 * config (2 and 150 by default) with no render-distance term, so the fog reaches full opacity long before the vanilla
 * render distance ends &mdash; while Voxy's LOD terrain, which its pipelines draw unfogged, keeps rendering crisp and
 * fully lit behind it. {@link AtmosphericsFogBridge} moves the end out to a percent of Voxy's distance, which leaves
 * the fog near zero where the unfogged LOD takes over.</p>
 *
 * <p>Only the end is touched: Atmospherics' start already sits near the camera (2 by default), so leaving it alone
 * keeps the fog building from up close and simply spreads it over the whole LOD view. This getter is the only reader
 * of the blended fog end in Atmospherics, so patching it here covers the whole fog path in one place and leaves its
 * colour, sky and haze handling untouched. The patch is gated on both {@code voxy} and {@code atmospherics} by
 * {@link dev.micvoxy.voxy_atmospherics.VoxyAtmosphericsMixinPlugin}, and {@code require = 0} keeps the mod loading
 * cleanly if a future Atmospherics reshapes this method.</p>
 */
@Mixin(targets = "com.beash.atmospherics.util.AtmosphericEnvironmentVisuals", remap = false)
public abstract class AtmosphericEnvironmentVisualsMixin {

    /** Atmospherics' own blended sky colour for this position - the colour the terrain has to disappear into. */
    @Shadow
    private static int getSkyColor(final ClientLevel world, final Vec3 pos, final int original) {
        throw new AssertionError("shadow");
    }

    /**
     * Paints the fog in Atmospherics' <em>sky</em> colour, so terrain that has faded out completely matches what is
     * behind it and the edge of the world stops being visible.
     *
     * <p>Fully fogged terrain is exactly the fog colour. It therefore only actually disappears if the sky it is drawn
     * against is that same colour &mdash; vanilla gets this for free by deriving its fog colour from the sky, and
     * Better Fog gets it by repainting the sky to match its fog, which is why neither ever shows a hard rim where
     * terrain runs out. Atmospherics keeps {@code fogColor} and {@code skyColor} as independent per-biome settings, so
     * they routinely differ, and then the far edge of Voxy's LOD reads as a disc of fog colour cut out of a different
     * sky. No amount of extra fog fixes that; more fog just makes the disc more solid.</p>
     *
     * <p>This is deliberately applied to the fog <em>colour itself</em> rather than only to the LOD. Recolouring just
     * the distant terrain would leave the vanilla ring near the camera still fading to the old fog colour, which trades
     * the rim at the horizon for a colour break at the handoff &mdash; a worse artefact in a more noticeable place.
     * Overriding the colour once means the near fog, the LOD fog and the sky are all the same colour and everything
     * agrees.</p>
     *
     * <p>The cost is that Atmospherics' separate fog tint stops applying; its sky tint drives both. Where a biome has
     * them set to the same value &mdash; Atmospherics' own defaults do &mdash; this changes nothing at all.</p>
     */
    @Inject(
        method = "getFogColor(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;I)I",
        at = @At("RETURN"),
        cancellable = true,
        require = 0)
    private static void voxyAtmospherics$matchFogColourToSky(final ClientLevel world, final Vec3 pos,
            final int original, final CallbackInfoReturnable<Integer> cir) {
        if (!MicVoxyConfig.voxyAtmosphericsFogColourFromSky())
            return;
        cir.setReturnValue(getSkyColor(world, pos, cir.getReturnValue()));
    }

    @Inject(
        method = "getFogEnd(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;F)F",
        at = @At("RETURN"),
        cancellable = true,
        require = 0)
    private static void voxyAtmospherics$stretchFogEnd(final ClientLevel world, final Vec3 pos, final float original,
            final CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(AtmosphericsFogBridge.stretchFogEnd(cir.getReturnValueF()));
    }
}
