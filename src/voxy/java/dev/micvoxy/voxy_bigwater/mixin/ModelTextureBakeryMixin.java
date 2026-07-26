package dev.micvoxy.voxy_bigwater.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import dev.micvoxy.voxy_bigwater.BigWaterLodBridge;

import me.cortex.voxy.client.core.model.bakery.ModelTextureBakery;

/**
 * Bakes Voxy's LOD fluid models at Big Water's texture scale.
 *
 * <p>{@code bakeFluidState} renders each fluid block state through vanilla's {@code BlockRenderDispatcher.renderLiquid}
 * into Voxy's own vertex consumer. Big Water only rescales fluid UVs inside Sodium's chunk mesher, so this path - and
 * therefore every fluid in the LOD - keeps vanilla's one-texture-per-block mapping while the chunks in front of it are
 * spread over {@code N&times;N} blocks. Swapping in a wrapping consumer for the call applies the same rescale here; see
 * {@link BigWaterLodBridge} for what is matched and why the LOD gets a fixed slice.</p>
 *
 * <p>Redirecting the call (rather than injecting around it) keeps the wrapper scoped to exactly this one invocation, so
 * no fluid rendering outside Voxy's bakery can see it.</p>
 */
@Mixin(ModelTextureBakery.class)
public abstract class ModelTextureBakeryMixin {

    @Redirect(
        method = "bakeFluidState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;renderLiquid("
                + "Lnet/minecraft/core/BlockPos;"
                + "Lnet/minecraft/world/level/BlockAndTintGetter;"
                + "Lcom/mojang/blaze3d/vertex/VertexConsumer;"
                + "Lnet/minecraft/world/level/block/state/BlockState;"
                + "Lnet/minecraft/world/level/material/FluidState;)V"))
    private void mic$bakeFluidAtBigWaterScale(final BlockRenderDispatcher dispatcher, final BlockPos pos,
                                              final BlockAndTintGetter level, final VertexConsumer consumer,
                                              final BlockState blockState, final FluidState fluidState) {
        dispatcher.renderLiquid(pos, level,
            BigWaterLodBridge.scaleToBigWater(consumer, level, pos, fluidState), blockState, fluidState);
    }
}
