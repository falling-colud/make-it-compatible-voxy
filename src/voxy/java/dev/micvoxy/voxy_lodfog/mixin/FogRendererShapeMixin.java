package dev.micvoxy.voxy_lodfog.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;

import dev.micvoxy.voxy_lodfog.LodFogBridge;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;

/**
 * Forces the vanilla terrain fog to a <b>spherical</b> shape so it lines up with Voxy's LOD fog and the seam between
 * the two disappears.
 *
 * <p>Voxy composites its LOD fog in {@code blit_texture_depth_cutout.frag} as
 * {@code clamp(fma(length(point.xyz), ...))} &mdash; the fog factor is the <em>straight-line</em> distance from the
 * camera to the fragment. Vanilla terrain fog, however, is <b>cylindrical</b>: {@code FogRenderer.setupFog} sets
 * {@code FogShape.CYLINDER} for {@code FOG_TERRAIN}, so its factor is the <em>horizontal</em> distance and ignores how
 * far up or down the fragment is. The two agree only for terrain at eye level; a hill or valley right at the
 * vanilla&rarr;LOD boundary is a different distance under the two formulas, so the normal chunks and the LOD reach a
 * given fog opacity at different places and the boundary shows as a seam &mdash; but only while the normal chunks are
 * loaded, since that is the only time both fogs are drawn together. (With them unloaded there is just the LOD fog and
 * nothing to mismatch, which is why it looks fine then.)</p>
 *
 * <p>Voxy's factor is fixed in its shader and cannot be made cylindrical from here, so the fix is the other direction:
 * switch vanilla's terrain fog to {@code FogShape.SPHERE} so it measures the same straight-line distance Voxy does.
 * The two fogs then share one distance basis as well as one start/end/colour, and the seam has nothing left to stand
 * on. Only {@code FOG_TERRAIN} is touched; the sky-fog pass keeps whatever shape it had.</p>
 *
 * <p>Gated on the LOD-fog patch being on (and thus on Voxy being present), so with the patch off vanilla's own
 * cylindrical terrain fog is left exactly as it was. {@code require = 0} keeps the mod loading if a future Minecraft
 * reshapes {@code setupFog}.</p>
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererShapeMixin {

    @Inject(method = "setupFog", at = @At("TAIL"), require = 0)
    private static void voxyLodFog$matchFogShapeToVoxy(final Camera camera, final FogRenderer.FogMode fogMode,
            final float renderDistance, final boolean thickFog, final float partialTick, final CallbackInfo ci) {
        if (fogMode == FogRenderer.FogMode.FOG_TERRAIN && LodFogBridge.shouldFogLod())
            RenderSystem.setShaderFogShape(FogShape.SPHERE);
    }
}
