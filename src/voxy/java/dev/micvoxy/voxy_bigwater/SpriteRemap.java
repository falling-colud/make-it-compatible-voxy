package dev.micvoxy.voxy_bigwater;

/**
 * Rewrites a UV that vanilla's fluid renderer produced inside one atlas sprite so it lands inside another (Big Water's
 * larger texture, when a pack supplies one), shrunk to the {@code scalant} slice at that sprite's origin.
 *
 * <p>Source and destination are the same sprite whenever only the scale is being applied.</p>
 *
 * @param scalant Big Water's {@code 1/scale}: the fraction of the texture one block of fluid covers.
 */
record SpriteRemap(float srcU0, float srcU1, float srcV0, float srcV1,
                   float dstU0, float dstU1, float dstV0, float dstV1,
                   float scalant) {

    /** UVs sit strictly inside their sprite's box, but compare with a little slack so a boundary texel isn't missed. */
    private static final float EPSILON = 1.0e-5F;

    /**
     * @return whether this UV came from the sprite this remap is for. Fluid quads carry either the still or the flowing
     *         sprite (and, against a neighbouring block, the overlay), and each occupies its own region of the atlas, so
     *         the box a UV falls in identifies it.
     */
    boolean covers(final float u, final float v) {
        return u >= this.srcU0 - EPSILON && u <= this.srcU1 + EPSILON
            && v >= this.srcV0 - EPSILON && v <= this.srcV1 + EPSILON;
    }

    float remapU(final float u) {
        final float width = this.srcU1 - this.srcU0;
        if (!(width > 0.0F))
            return u;
        return this.dstU0 + ((u - this.srcU0) / width) * this.scalant * (this.dstU1 - this.dstU0);
    }

    float remapV(final float v) {
        final float height = this.srcV1 - this.srcV0;
        if (!(height > 0.0F))
            return v;
        return this.dstV0 + ((v - this.srcV0) / height) * this.scalant * (this.dstV1 - this.dstV0);
    }
}
