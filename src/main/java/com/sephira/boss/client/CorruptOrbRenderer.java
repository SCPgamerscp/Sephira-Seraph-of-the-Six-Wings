package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sephira.boss.entity.CorruptOrbEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders Sephira's 4-style luminous Touhou-grade danmaku bullets:
 *  - 0: Corrupt Homing Orb (radiant gold core + violet-black aura)
 *  - 1: Golden Star Danmaku (white-hot core + brilliant golden crystal halo)
 *  - 2: Crimson Flare Danmaku (blazing amber core + scarlet-rose outer diamond)
 *  - 3: Iridescent Guf Danmaku (pure white core + cycling cyan/magenta prismatic shell)
 */
public class CorruptOrbRenderer extends EntityRenderer<CorruptOrbEntity> {
    public CorruptOrbRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(CorruptOrbEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTicks;
        int style = entity.getStyle();
        float s = entity.getVisualScale();

        float coreR, coreG, coreB;
        float shellR, shellG, shellB, shellA;

        switch (style) {
            case CorruptOrbEntity.STYLE_GOLDEN_STAR -> {
                coreR = 1.0f; coreG = 0.99f; coreB = 0.86f;
                shellR = 1.0f; shellG = 0.80f; shellB = 0.14f; shellA = 0.72f;
            }
            case CorruptOrbEntity.STYLE_CRIMSON_FLARE -> {
                coreR = 1.0f; coreG = 0.92f; coreB = 0.70f;
                shellR = 0.98f; shellG = 0.18f; shellB = 0.24f; shellA = 0.74f;
            }
            case CorruptOrbEntity.STYLE_IRIDESCENT_GUF -> {
                float wave = 0.5f + 0.5f * Mth.sin(t * 0.28f + entity.getId());
                coreR = 1.0f; coreG = 1.0f; coreB = 1.0f;
                shellR = Mth.lerp(wave, 0.24f, 0.96f);
                shellG = Mth.lerp(wave, 0.95f, 0.26f);
                shellB = Mth.lerp(wave, 1.0f, 0.92f);
                shellA = 0.76f;
            }
            default -> {
                coreR = 1.0f; coreG = 0.90f; coreB = 0.34f;
                shellR = 0.58f; shellG = 0.12f; shellB = 0.82f; shellA = 0.68f;
            }
        }

        poseStack.pushPose();
        poseStack.translate(0.0, 0.35, 0.0);
        poseStack.scale(s, s, s);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 16.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(t * 11.0f));

        // Inner incandescent crystal core (high-visibility Touhou bullet core)
        poseStack.pushPose();
        poseStack.translate(0, -0.24, 0);
        VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 0.02f, 0.26f, 0.24f, 6, coreR, coreG, coreB, 0.98f);
        poseStack.translate(0, 0.24, 0);
        VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 0.26f, 0.02f, 0.24f, 6, coreR, coreG, coreB, 0.98f);
        poseStack.popPose();

        // Outer radiant colored aura diamond
        poseStack.pushPose();
        poseStack.translate(0, -0.45, 0);
        VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 0.04f, 0.45f, 0.45f, 8, shellR, shellG, shellB, shellA);
        poseStack.translate(0, 0.45, 0);
        VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 0.45f, 0.04f, 0.45f, 8, shellR, shellG, shellB, shellA);
        poseStack.popPose();

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(CorruptOrbEntity entity) {
        return VfxRenderHelper.MAGIC_CIRCLE_TEX;
    }
}
