package dev.micvoxy.sable_render;

import dev.micvoxy.core.ModIds;
import dev.micvoxy.core.RequiredModsMixinPlugin;

/**
 * Gates the <b>Sable render distance</b> patch on {@code sable} being present. Used by both of the patch's mixin
 * configs (the common tracking/keep-loaded mixins and the client render mixins); each config instantiates its own
 * copy. Sodium is <em>not</em> required: when Sable runs without Sodium it falls back to its vanilla sub-level
 * renderer, which is the same {@code VanillaSubLevelRenderDispatcher} the render mixins target.
 */
public final class SableRenderMixinPlugin extends RequiredModsMixinPlugin {

    public SableRenderMixinPlugin() {
        super("Sable render distance", ModIds.SABLE);
    }
}
