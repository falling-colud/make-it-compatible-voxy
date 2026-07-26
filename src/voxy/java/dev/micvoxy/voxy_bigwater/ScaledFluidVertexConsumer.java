package dev.micvoxy.voxy_bigwater;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * A pass-through {@link VertexConsumer} that rewrites fluid UVs on their way into Voxy's model bakery, and forwards
 * everything else untouched.
 *
 * <p>Vanilla's fluid renderer builds each vertex as a chain -
 * {@code addVertex(...).setColor(...).setUv(...).setLight(...).setNormal(...)} - so every method has to return
 * <em>this</em> wrapper rather than the delegate, or the chain would escape after the first call and the UVs would
 * never reach us.</p>
 *
 * <p>Only lives for the length of one {@code renderLiquid} call, so it holds no shared state and needs no
 * synchronisation.</p>
 */
final class ScaledFluidVertexConsumer implements VertexConsumer {

    private final VertexConsumer delegate;
    private final SpriteRemap still;
    private final SpriteRemap flowing;
    private final String fluidId;
    private final int scale;

    ScaledFluidVertexConsumer(final VertexConsumer delegate, final SpriteRemap still, final SpriteRemap flowing,
                              final String fluidId, final int scale) {
        this.delegate = delegate;
        this.still = still;
        this.flowing = flowing;
        this.fluidId = fluidId;
        this.scale = scale;
    }

    @Override
    public VertexConsumer setUv(final float u, final float v) {
        final SpriteRemap remap = remapFor(u, v);
        if (remap == null) {
            this.delegate.setUv(u, v);
            return this;
        }
        final float remappedU = remap.remapU(u);
        final float remappedV = remap.remapV(v);
        BigWaterLodBridge.noteFirstRemap(this.fluidId, this.scale, u, v, remappedU, remappedV);
        this.delegate.setUv(remappedU, remappedV);
        return this;
    }

    /** @return the remap owning this UV, or {@code null} for a sprite we aren't rescaling (e.g. the water overlay). */
    private SpriteRemap remapFor(final float u, final float v) {
        if (this.still != null && this.still.covers(u, v))
            return this.still;
        if (this.flowing != null && this.flowing.covers(u, v))
            return this.flowing;
        return null;
    }

    @Override
    public VertexConsumer addVertex(final float x, final float y, final float z) {
        this.delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(final int red, final int green, final int blue, final int alpha) {
        this.delegate.setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setUv1(final int u, final int v) {
        this.delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(final int u, final int v) {
        this.delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(final float normalX, final float normalY, final float normalZ) {
        this.delegate.setNormal(normalX, normalY, normalZ);
        return this;
    }
}
