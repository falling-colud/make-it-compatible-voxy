package dev.micvoxy.sable_render;

/**
 * Shared render-time state for the <b>Sable render distance</b> patch.
 *
 * <p>The patch works by flagging the window during which Sable is drawing its sub-levels and then having every
 * distance/frustum/fog check consult that flag and bypass the normal limits while it is set. The flag is a
 * {@link ThreadLocal} because the render thread is the only one that toggles it, and it must never leak across to
 * unrelated draws on other threads.</p>
 */
public final class SableRenderState {

    /** {@code true} only while Sable's sub-level render dispatcher is mid-draw on this thread. */
    public static final ThreadLocal<Boolean> IN_SUBLEVEL_RENDER = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** @return whether the calling thread is currently inside a Sable sub-level draw. */
    public static boolean inSubLevelRender() {
        return IN_SUBLEVEL_RENDER.get();
    }

    private SableRenderState() {}
}
