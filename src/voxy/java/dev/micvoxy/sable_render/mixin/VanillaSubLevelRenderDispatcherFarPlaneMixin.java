package dev.micvoxy.sable_render.mixin;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;

import dev.micvoxy.sable_render.SableRenderState;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher;

/**
 * The render half of the patch: stops Sable sub-levels being clipped by the camera's far plane (and fogged out) while
 * they are being drawn.
 *
 * <p>With Sodium installed, Sable draws sub-levels through {@code ReachAroundSubLevelRenderDispatcher}, which inherits
 * this {@code renderSectionLayer}; without Sodium it uses {@code VanillaSubLevelRenderDispatcher} directly. Either way
 * the geometry is fed the camera's own projection, whose far plane (a few hundred blocks under Voxy + a low vanilla
 * render distance) clips distant sub-levels even when they are loaded. For the duration of the sub-level draw we push
 * that projection's far plane to infinity and the fog out of view, then restore everything on return.</p>
 *
 * <p>This is done on the projection passed into the sub-level pass only - not by rewriting the global camera matrix -
 * so Voxy's LOD (which reconstructs world space from the camera projection) is unaffected. Orthographic projections
 * are skipped so the Iris shadow pass, which renders this same method with an ortho matrix, is left untouched.</p>
 *
 * <p><b>Disabled entirely while an Iris shaderpack is rendering.</b> A pack reconstructs world positions from the
 * depth buffer using its once-per-frame captured {@code gbufferProjection}/{@code gbufferProjectionInverse}; if the
 * sub-level was rasterised with a <em>different</em> (far-plane-extended) projection, the reconstruction is wrong for
 * exactly those pixels - shadows, SSAO and fog smear or vanish on the vehicle while the rest of the world looks fine.
 * Under a pack the sub-level therefore keeps the pack's own projection and simply shares the terrain's far plane;
 * consistent shading is worth more than a few extra blocks of draw distance. If distant vehicles clip under Iris, the
 * {@code extendGlobalFarPlane} config lever is the safe alternative - it rewrites the projection at the source, so the
 * pack captures the same matrix it rasterises with.</p>
 */
@Mixin(VanillaSubLevelRenderDispatcher.class)
public abstract class VanillaSubLevelRenderDispatcherFarPlaneMixin {

    /** Saved [2][2]/[3][2] of the projection so we can restore the caller's matrix exactly. */
    @Unique private float mic$savedM22;
    @Unique private float mic$savedM32;
    @Unique private float mic$savedFogStart;
    @Unique private float mic$savedFogEnd;
    @Unique private int mic$savedDepthFunc;
    @Unique private boolean mic$modified;

    @Inject(method = "renderSectionLayer", at = @At("HEAD"))
    private void mic$extendFarPlane(
            final Iterable<ClientSubLevel> sublevels, final RenderType renderType, final ShaderInstance shader,
            final double cameraX, final double cameraY, final double cameraZ,
            final Matrix4f modelView, final Matrix4f projection, final float partialTicks, final CallbackInfo ci) {

        SableRenderState.IN_SUBLEVEL_RENDER.set(Boolean.TRUE);
        mic$modified = false;

        // Skip orthographic projections (m33 == 1) - that is the Iris shadow pass; only touch the perspective view.
        if (shader == null || Math.abs(projection.m33() - 1.0F) < 0.01F)
            return;

        // Skip while a shaderpack renders: the raster projection must stay identical to the pack's captured
        // gbufferProjection or depth-based effects (shadows, SSAO) break on exactly the sub-level's pixels.
        if (dev.micvoxy.core.IrisPack.inUse())
            return;

        mic$savedM22 = projection.m22();
        mic$savedM32 = projection.m32();
        mic$savedFogStart = RenderSystem.getShaderFogStart();
        mic$savedFogEnd = RenderSystem.getShaderFogEnd();
        mic$savedDepthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        mic$modified = true;

        // Rebuild the depth row of the perspective matrix with the far plane at infinity, keeping the near plane.
        // Reversed-Z (Sodium/Iris) projections have m22 ~ 0; normal-Z have m22 ~ -1.
        if (Math.abs(mic$savedM22) < 0.1F) {
            // reversed-Z infinite far: m22 -> 0, m32 unchanged; depth test becomes GREATER
            projection.m22(0.0F);
            RenderSystem.depthFunc(GL11.GL_GREATER);
        } else {
            // normal-Z infinite far: m22 -> -1, m32 -> -2*near; depth test stays LEQUAL
            final float near = mic$savedM32 / (mic$savedM22 - 1.0F);
            projection.m22(-1.0F);
            projection.m32(-2.0F * near);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
        }

        if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(projection);
            shader.PROJECTION_MATRIX.upload();
        }
        RenderSystem.setShaderFogStart(1.0E7F);
        RenderSystem.setShaderFogEnd(2.0E7F);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    @Inject(method = "renderSectionLayer", at = @At("RETURN"))
    private void mic$restoreFarPlane(
            final Iterable<ClientSubLevel> sublevels, final RenderType renderType, final ShaderInstance shader,
            final double cameraX, final double cameraY, final double cameraZ,
            final Matrix4f modelView, final Matrix4f projection, final float partialTicks, final CallbackInfo ci) {

        SableRenderState.IN_SUBLEVEL_RENDER.set(Boolean.FALSE);
        if (!mic$modified)
            return;
        mic$modified = false;

        projection.m22(mic$savedM22);
        projection.m32(mic$savedM32);
        if (shader != null && shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(projection);
            shader.PROJECTION_MATRIX.upload();
        }
        RenderSystem.depthFunc(mic$savedDepthFunc);
        RenderSystem.setShaderFogStart(mic$savedFogStart);
        RenderSystem.setShaderFogEnd(mic$savedFogEnd);
    }
}
