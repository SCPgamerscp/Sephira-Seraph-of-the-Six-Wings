package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.sephira.boss.SephiraBossMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Shared 3D geometric VFX drawing utilities (cylinders, beams, glowing rings, magic circles, cubes)
 * rendered full-bright via RenderType.lightning() and RenderType.entityTranslucentEmissive().
 */
public final class VfxRenderHelper {
    public static final ResourceLocation MAGIC_CIRCLE_TEX =
            new ResourceLocation(SephiraBossMod.MOD_ID, "textures/environment/magic_circle.png");
    public static final ResourceLocation LONGINUS_TEX =
            new ResourceLocation(SephiraBossMod.MOD_ID, "textures/entity/longinus_spear.png");

    private VfxRenderHelper() {}

    /** Draws a vertical glowing prism/cylinder from y=0 to y=height using RenderType.lightning(). */
    public static void drawVerticalCylinder(
            PoseStack poseStack, MultiBufferSource buffer,
            float radiusBottom, float radiusTop, float height, int sides,
            float r, float g, float b, float a
    ) {
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f mat = poseStack.last().pose();
        for (int i = 0; i < sides; i++) {
            float a1 = (float) (Math.PI * 2.0 * i / sides);
            float a2 = (float) (Math.PI * 2.0 * (i + 1) / sides);
            float xb1 = Mth.cos(a1) * radiusBottom, zb1 = Mth.sin(a1) * radiusBottom;
            float xb2 = Mth.cos(a2) * radiusBottom, zb2 = Mth.sin(a2) * radiusBottom;
            float xt1 = Mth.cos(a1) * radiusTop, zt1 = Mth.sin(a1) * radiusTop;
            float xt2 = Mth.cos(a2) * radiusTop, zt2 = Mth.sin(a2) * radiusTop;

            vc.vertex(mat, xb1, 0, zb1).color(r, g, b, a).endVertex();
            vc.vertex(mat, xb2, 0, zb2).color(r, g, b, a).endVertex();
            vc.vertex(mat, xt2, height, zt2).color(r, g, b, a).endVertex();
            vc.vertex(mat, xt1, height, zt1).color(r, g, b, a).endVertex();
        }
    }

    /** Draws a glowing beam along +Z from z=0 to z=length using RenderType.lightning(). */
    public static void drawBeamAlongZ(
            PoseStack poseStack, MultiBufferSource buffer,
            float radius, float length, int sides,
            float r, float g, float b, float a
    ) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
        drawVerticalCylinder(poseStack, buffer, radius, radius, length, sides, r, g, b, a);
        poseStack.popPose();
    }

    /** Draws a glowing horizontal magic circle on the ground at y=0.06. */
    public static void drawGroundMagicCircle(
            PoseStack poseStack, MultiBufferSource buffer,
            float radius, float spinDeg,
            float r, float g, float b, float a
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0, 0.06, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(spinDeg));
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(MAGIC_CIRCLE_TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();
        int ri = Mth.clamp((int) (r * 255), 0, 255);
        int gi = Mth.clamp((int) (g * 255), 0, 255);
        int bi = Mth.clamp((int) (b * 255), 0, 255);
        int ai = Mth.clamp((int) (a * 255), 0, 255);

        vc.vertex(mat, -radius, 0, -radius).color(ri, gi, bi, ai).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, radius, 0, -radius).color(ri, gi, bi, ai).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, radius, 0, radius).color(ri, gi, bi, ai).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, -radius, 0, radius).color(ri, gi, bi, ai).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        poseStack.popPose();
    }

    /** Draws a solid textured 3D box with full-bright lighting (used for sculpted 3D Spear of Longinus!). */
    public static void drawTexturedBox(
            PoseStack poseStack, VertexConsumer vc,
            float x1, float y1, float z1, float x2, float y2, float z2,
            int r, int g, int b, int a
    ) {
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        int light = LightTexture.FULL_BRIGHT;
        int ov = OverlayTexture.NO_OVERLAY;

        // North (-Z)
        vc.vertex(m, x2, y2, z1).color(r, g, b, a).uv(0, 0).overlayCoords(ov).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, x1, y2, z1).color(r, g, b, a).uv(1, 0).overlayCoords(ov).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1, 1).overlayCoords(ov).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, x2, y1, z1).color(r, g, b, a).uv(0, 1).overlayCoords(ov).uv2(light).normal(n, 0, 0, -1).endVertex();
        // South (+Z)
        vc.vertex(m, x1, y2, z2).color(r, g, b, a).uv(0, 0).overlayCoords(ov).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 0).overlayCoords(ov).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x2, y1, z2).color(r, g, b, a).uv(1, 1).overlayCoords(ov).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, x1, y1, z2).color(r, g, b, a).uv(0, 1).overlayCoords(ov).uv2(light).normal(n, 0, 0, 1).endVertex();
        // East (+X)
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(0, 0).overlayCoords(ov).uv2(light).normal(n, 1, 0, 0).endVertex();
        vc.vertex(m, x2, y2, z1).color(r, g, b, a).uv(1, 0).overlayCoords(ov).uv2(light).normal(n, 1, 0, 0).endVertex();
        vc.vertex(m, x2, y1, z1).color(r, g, b, a).uv(1, 1).overlayCoords(ov).uv2(light).normal(n, 1, 0, 0).endVertex();
        vc.vertex(m, x2, y1, z2).color(r, g, b, a).uv(0, 1).overlayCoords(ov).uv2(light).normal(n, 1, 0, 0).endVertex();
        // West (-X)
        vc.vertex(m, x1, y2, z1).color(r, g, b, a).uv(0, 0).overlayCoords(ov).uv2(light).normal(n, -1, 0, 0).endVertex();
        vc.vertex(m, x1, y2, z2).color(r, g, b, a).uv(1, 0).overlayCoords(ov).uv2(light).normal(n, -1, 0, 0).endVertex();
        vc.vertex(m, x1, y1, z2).color(r, g, b, a).uv(1, 1).overlayCoords(ov).uv2(light).normal(n, -1, 0, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(0, 1).overlayCoords(ov).uv2(light).normal(n, -1, 0, 0).endVertex();
        // Up (+Y)
        vc.vertex(m, x1, y2, z1).color(r, g, b, a).uv(0, 0).overlayCoords(ov).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z1).color(r, g, b, a).uv(1, 0).overlayCoords(ov).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(ov).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y2, z2).color(r, g, b, a).uv(0, 1).overlayCoords(ov).uv2(light).normal(n, 0, 1, 0).endVertex();
        // Down (-Y)
        vc.vertex(m, x1, y1, z2).color(r, g, b, a).uv(0, 0).overlayCoords(ov).uv2(light).normal(n, 0, -1, 0).endVertex();
        vc.vertex(m, x2, y1, z2).color(r, g, b, a).uv(1, 0).overlayCoords(ov).uv2(light).normal(n, 0, -1, 0).endVertex();
        vc.vertex(m, x2, y1, z1).color(r, g, b, a).uv(1, 1).overlayCoords(ov).uv2(light).normal(n, 0, -1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(0, 1).overlayCoords(ov).uv2(light).normal(n, 0, -1, 0).endVertex();
    }
}
