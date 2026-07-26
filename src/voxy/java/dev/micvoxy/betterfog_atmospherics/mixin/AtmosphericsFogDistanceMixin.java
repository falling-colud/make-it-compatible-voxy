package dev.micvoxy.betterfog_atmospherics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.micvoxy.core.MicVoxyConfig;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Hands the fog's <em>distance</em> to Better Fog by making Atmospherics decline to set it, so the two mods split the
 * job cleanly instead of overwriting each other.
 *
 * <p>Together with {@link BetterFogColourMixin} this draws the line down the middle: <b>Better Fog owns every
 * distance-shaped aspect of the fog</b> &mdash; where it starts, where it closes, its density curve, its shape, and
 * its cave/void/water/lava handling &mdash; and <b>Atmospherics owns the colour</b>. Each mod ends up doing the half
 * it is better at, and neither is fighting the other for the same uniforms.</p>
 *
 * <p>Without this, Atmospherics wins the distance by accident of ordering rather than by design. Better Fog sets its
 * distances from the {@code RenderFog} event, which NeoForge fires from inside {@code FogRenderer.setupFog};
 * Atmospherics writes {@code RenderSystem.setShaderFogStart/End} from an injection at that method's <em>tail</em>,
 * which runs afterwards and simply overwrites them.</p>
 *
 * <p>Rather than fight that with injection ordering, this uses the opt-out Atmospherics already has. Its fog hook
 * reads the start with {@code Float.NaN} as the "nothing configured here" sentinel and skips <em>both</em> writes when
 * it gets one back:</p>
 *
 * <pre>
 * float start = AtmosphericEnvironmentVisuals.getFogStart(world, pos, Float.NaN);
 * if (!Float.isNaN(start)) {                     // &larr; returning NaN here skips the whole block
 *     RenderSystem.setShaderFogStart(start);
 *     RenderSystem.setShaderFogEnd(end);
 * }
 * </pre>
 *
 * <p>So returning {@code NaN} from the start getter leaves Better Fog's distances standing untouched, on Atmospherics'
 * own terms, with no injection-priority games and nothing to break if it reorders its internals. Its colour path is a
 * separate method and is not affected.</p>
 */
@Mixin(targets = "com.beash.atmospherics.util.AtmosphericEnvironmentVisuals", remap = false)
public abstract class AtmosphericsFogDistanceMixin {

    @Inject(
        method = "getFogStart(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;F)F",
        at = @At("RETURN"),
        cancellable = true,
        require = 0)
    private static void betterFogAtmospherics$yieldFogDistanceToBetterFog(final ClientLevel world, final Vec3 pos,
            final float original, final CallbackInfoReturnable<Float> cir) {
        if (MicVoxyConfig.betterFogOwnsFogDistance())
            cir.setReturnValue(Float.NaN);
    }
}
