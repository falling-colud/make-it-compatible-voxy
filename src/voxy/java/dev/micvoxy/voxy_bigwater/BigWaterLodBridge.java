package dev.micvoxy.voxy_bigwater;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;

import bigwater.BigWater;

import dev.micvoxy.core.MicVoxyConfig;

/**
 * Applies Big Water's fluid texture scale to the models Voxy bakes for its LOD terrain.
 *
 * <h2>Why the water changes at the render distance</h2>
 *
 * <p>Big Water spreads one fluid texture across an {@code N&times;N} block area instead of tiling it every block, and it
 * does that in exactly one place: a {@code @Redirect} on Sodium's {@code DefaultFluidRenderer.writeQuad}, which rescales
 * each quad's UVs to the {@code 1/N} slice belonging to that block's world position. (On NeoForge 1.21.1 its vanilla
 * {@code LiquidBlockRenderer} mixins are commented out and the jar only registers {@code bigwater.extra.mixins.json},
 * so the Sodium mesher is the <em>only</em> path it touches.)</p>
 *
 * <p>Voxy does not use Sodium's mesher. It bakes one 16&times;16 image per block face per block state up front, in
 * {@code ModelTextureBakery}, by calling vanilla's {@code BlockRenderDispatcher.renderLiquid} at {@link BlockPos#ZERO}
 * against a stub level - a path Big Water never sees. So the baked water keeps vanilla's mapping of one whole texture
 * per block, and the LOD ends up with fluid detail {@code N} times finer than the chunks in front of it. The ocean
 * visibly changes texture at the handoff, which is the one place a seam is most obvious.</p>
 *
 * <h2>What this does instead</h2>
 *
 * <p>Voxy's bakery hands the fluid renderer a {@code ReuseVertexConsumer}; every UV the fluid produces goes through its
 * {@code setUv}. Wrapping that consumer for the duration of the bake lets us rescale the UVs the same way Big Water
 * does, without touching vanilla's fluid renderer at all - so nothing outside Voxy's bake can be affected, and the
 * patch does not care how {@code LiquidBlockRenderer} computes its UVs internally.</p>
 *
 * <p>Two things are matched:</p>
 * <ul>
 *   <li><b>the sprite</b> - a Big Water resource pack may supply its own larger texture under the {@code bigwater}
 *       namespace, so the UVs are remapped into that sprite's atlas box when {@link BigWater#getTexture} has one;</li>
 *   <li><b>the scale</b> - the UVs are shrunk to a {@code 1/N} slice of the sprite, so a block of LOD water carries
 *       the same amount of texture as a block of Big Water's water does.</li>
 * </ul>
 *
 * <h2>Which slice the LOD gets</h2>
 *
 * <p>A Voxy LOD model is baked per <em>block state</em>, not per position, so one slice has to stand in for all of
 * them - the LOD cannot carry the {@code N&times;N} variation the near chunks have. We take the slice at the sprite's
 * origin, which is the one Big Water itself draws at world coordinates {@code (0, 0)}. The point is the scale, not the
 * slice: LOD terrain is rendered from mip levels of these 16&times;16 bakes, so past the handoff what survives is the
 * texture's density and average colour, and both now agree with the near chunks. Leaving the bake unscaled is what
 * makes the two disagree.</p>
 *
 * <p>When Big Water is installed but idle - no pack active and the default {@code fallbackTextureScale} of 1 - the
 * scale is 1 and no sprite is substituted, so this returns Voxy's own consumer untouched and nothing is wrapped.</p>
 */
public final class BigWaterLodBridge {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Logged once, from the first UV actually rewritten - not from setting the wrapper up. Wrapping proves only that
     * Big Water was read; it says nothing about whether a fluid UV was ever matched to its sprite and rescaled, which
     * is the part that decides whether the LOD changes at all.
     */
    private static volatile boolean loggedFirstRemap;

    /** Set after Big Water throws once, so a broken lookup costs one log line rather than one per block state. */
    private static volatile boolean lookupBroken;

    /**
     * Wraps the consumer Voxy's bakery is about to hand vanilla's fluid renderer, so the baked fluid comes out at Big
     * Water's texture scale.
     *
     * @param target      Voxy's own vertex consumer, returned unchanged when there is nothing to rescale.
     * @param level       the stub level the bakery renders against (what the sprite lookup is resolved from).
     * @param pos         the position the bakery renders at ({@link BlockPos#ZERO}).
     * @param fluidState  the fluid being baked.
     */
    public static VertexConsumer scaleToBigWater(final VertexConsumer target, final BlockAndTintGetter level,
                                                 final BlockPos pos, final FluidState fluidState) {
        if (!MicVoxyConfig.voxyBigWaterMatchScale())
            return target;

        try {
            final TextureAtlasSprite[] sprites = FluidSpriteCache.getFluidSprites(level, pos, fluidState);
            if (sprites == null || sprites.length < 2)
                return target;

            final float scalant = scalantFor(fluidState);
            final SpriteRemap still = remapFor(sprites[0], scalant);
            final SpriteRemap flowing = remapFor(sprites[1], scalant);
            if (still == null && flowing == null)
                return target; // Big Water idle (scale 1, no pack sprite) - leave Voxy's bake exactly as it was

            return new ScaledFluidVertexConsumer(target, still, flowing, fluidId(fluidState), Math.round(1.0F / scalant));
        } catch (final Throwable t) {
            // A Big Water API change or a config read before its config loaded: bake the fluid the way Voxy would
            // have on its own rather than losing the model entirely.
            if (!lookupBroken) {
                lookupBroken = true;
                LOGGER.warn("[Make it Compatible: Voxy]   patch 'Voxy x Big Water' could not read Big Water's fluid "
                    + "texture scale; leaving Voxy's LOD fluids unscaled.", t);
            }
            return target;
        }
    }

    /**
     * Records the first fluid UV this patch actually rewrote, so the log carries proof the rescale reached the bake
     * (and the numbers it used) rather than just proof that the patch loaded.
     */
    static void noteFirstRemap(final String fluidId, final int scale,
                               final float u, final float v, final float remappedU, final float remappedV) {
        if (loggedFirstRemap)
            return;
        loggedFirstRemap = true;
        LOGGER.info("[Make it Compatible: Voxy]   patch 'Voxy x Big Water' baking LOD fluids at Big Water's scale: "
            + "{} now covers 1/{} of its texture per block (first UV {}, {} -> {}, {})",
            fluidId, scale, u, v, remappedU, remappedV);
    }

    /** @return Big Water's {@code 1/scale} for this fluid; {@code 1} when it is not scaling this fluid. */
    private static float scalantFor(final FluidState fluidState) {
        final Tuple<Integer, Float> scale = BigWater.getTextureScale(fluidId(fluidState));
        if (scale == null || scale.getB() == null)
            return 1.0F;
        final float scalant = scale.getB();
        return scalant > 0.0F && scalant <= 1.0F ? scalant : 1.0F;
    }

    /**
     * @return the registry id Big Water keys its per-fluid scales by ({@code minecraft:water},
     *         {@code minecraft:flowing_water}, ...). It reads this from the fluid's own registry holder; going through
     *         the registry gives the identical string without the deprecated call.
     */
    private static String fluidId(final FluidState fluidState) {
        final ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluidState.getType());
        return id == null ? "" : id.toString();
    }

    /**
     * @return how UVs inside {@code original}'s atlas box should be rewritten, or {@code null} when they should be left
     *         alone (no larger sprite to move into and no scale to apply).
     */
    private static SpriteRemap remapFor(final TextureAtlasSprite original, final float scalant) {
        if (original == null)
            return null;

        final TextureAtlasSprite replacement = BigWater.getTexture(original.contents().name().toString());
        final TextureAtlasSprite target = replacement != null ? replacement : original;
        if (target == original && scalant >= 1.0F)
            return null;

        return new SpriteRemap(
            original.getU0(), original.getU1(), original.getV0(), original.getV1(),
            target.getU0(), target.getU1(), target.getV0(), target.getV1(),
            scalant);
    }

    private BigWaterLodBridge() {}
}
