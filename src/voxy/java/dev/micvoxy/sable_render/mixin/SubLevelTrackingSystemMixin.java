package dev.micvoxy.sable_render.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.neoforged.neoforge.common.ModConfigSpec;

import dev.micvoxy.core.MicVoxyConfig;
import dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem;

/**
 * Drives Sable's sub-level <em>networking</em> range from our config instead of Sable's fixed
 * {@code SableConfig.SUB_LEVEL_TRACKING_RANGE}.
 *
 * <p>{@code SubLevelTrackingSystem.shouldLoad} is the single gate deciding whether a sub-level is sent to a given
 * player (it compares the player-to-sub-level distance against the tracking range). We redirect the one config read
 * inside it to return our render range in blocks, so distant sub-levels are still networked to the client and can be
 * rendered. This is non-destructive: when our range equals Sable's default it behaves identically.</p>
 */
@Mixin(SubLevelTrackingSystem.class)
public abstract class SubLevelTrackingSystemMixin {

    @Redirect(
        method = "shouldLoad",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/common/ModConfigSpec$DoubleValue;getAsDouble()D"))
    private double mic$overrideTrackingRange(final ModConfigSpec.DoubleValue original) {
        return Math.max(original.getAsDouble(), MicVoxyConfig.sableRenderRangeBlocks());
    }
}
