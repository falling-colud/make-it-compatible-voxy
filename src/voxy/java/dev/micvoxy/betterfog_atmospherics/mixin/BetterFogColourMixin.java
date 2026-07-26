package dev.micvoxy.betterfog_atmospherics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mojang.blaze3d.systems.RenderSystem;

import dev.micvoxy.betterfog_atmospherics.BetterFogColourBridge;

import net.neoforged.neoforge.client.event.ViewportEvent.ComputeFogColor;

/**
 * Stops Better Fog from writing the fog colour when Atmospherics is installed, so Atmospherics' per-biome colours win
 * cleanly instead of the two mods overwriting each other.
 *
 * <p>Better Fog funnels everything through one method, {@code BetterFogProcedure.setFog(FogShape, float, float, Map)},
 * which splits by the stage it is being called in:</p>
 *
 * <pre>
 * if (renderable(Stage.FOG)) {          // the RenderFog event - DISTANCE, left alone
 *     _fog.setFogShape(shape);
 *     _fog.setNearPlaneDistance(start);
 *     _fog.setFarPlaneDistance(end);
 *     _fog.setCanceled(true);
 * } else {                              // COLOUR, redirected away below
 *     float[] color = getColor(map);
 *     if (_stage == Stage.FOGCOLOR) {   // the ComputeFogColor event
 *         _fogColor.setRed(color[0]); _fogColor.setGreen(color[1]); _fogColor.setBlue(color[2]);
 *     } else {                          // the RenderLevelStage tick
 *         RenderSystem.setShaderFogColor(color[0], color[1], color[2], color[3]);
 *     }
 * }
 * </pre>
 *
 * <p>Because the colour and distance branches are separate, redirecting the four colour writes removes Better Fog's
 * colour entirely while leaving its distance, density and fog shape working &mdash; including the Voxy LOD extension
 * that {@link dev.micvoxy.voxy_betterfog.mixin.BetterFogProcedureMixin} applies. Cancelling Better Fog's
 * {@code fogColor(ComputeFogColor)} handler instead would <em>not</em> be enough: the {@code else} branch writes the
 * shader fog colour directly from the render-stage tick, outside that event.</p>
 *
 * <p>{@code getColor(map)} is deliberately still called &mdash; only the writes are dropped &mdash; so Better Fog's
 * own colour smoothing keeps ticking and nothing jumps if the option is switched back off mid-session.</p>
 */
@Mixin(targets = "net.cloud.betterfog.BetterFogProcedure", remap = false)
public abstract class BetterFogColourMixin {

    /** Better Fog's single fog-applying method; every colour write this patch drops lives in it. */
    private static final String SET_FOG = "setFog(Lcom/mojang/blaze3d/shaders/FogShape;FFLjava/util/Map;)V";

    @Redirect(
        method = SET_FOG,
        at = @At(value = "INVOKE",
                 target = "Lnet/neoforged/neoforge/client/event/ViewportEvent$ComputeFogColor;setRed(F)V"),
        require = 0)
    private static void betterFogAtmospherics$skipRed(final ComputeFogColor event, final float value) {
        if (!BetterFogColourBridge.suppressBetterFogColour())
            event.setRed(value);
    }

    @Redirect(
        method = SET_FOG,
        at = @At(value = "INVOKE",
                 target = "Lnet/neoforged/neoforge/client/event/ViewportEvent$ComputeFogColor;setGreen(F)V"),
        require = 0)
    private static void betterFogAtmospherics$skipGreen(final ComputeFogColor event, final float value) {
        if (!BetterFogColourBridge.suppressBetterFogColour())
            event.setGreen(value);
    }

    @Redirect(
        method = SET_FOG,
        at = @At(value = "INVOKE",
                 target = "Lnet/neoforged/neoforge/client/event/ViewportEvent$ComputeFogColor;setBlue(F)V"),
        require = 0)
    private static void betterFogAtmospherics$skipBlue(final ComputeFogColor event, final float value) {
        if (!BetterFogColourBridge.suppressBetterFogColour())
            event.setBlue(value);
    }

    @Redirect(
        method = SET_FOG,
        at = @At(value = "INVOKE",
                 target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogColor(FFFF)V"),
        require = 0)
    private static void betterFogAtmospherics$skipShaderColour(final float red, final float green, final float blue,
            final float alpha) {
        if (!BetterFogColourBridge.suppressBetterFogColour())
            RenderSystem.setShaderFogColor(red, green, blue, alpha);
    }
}
