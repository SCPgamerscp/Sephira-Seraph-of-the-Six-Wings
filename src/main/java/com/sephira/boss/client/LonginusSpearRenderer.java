package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.sephira.boss.entity.LonginusSpearEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders ② Spear of Longinus:
 *  - Telegraph phase (0..20 ticks): Crimson-gold spinning magic circle on the ground
 *  - Erupt & linger phase (20..90 ticks): Sculpted 3D double-helix crimson-gold twin-pronged Spear piercing skyward!
 */
public class LonginusSpearRenderer extends EntityRenderer<LonginusSpearEntity> {
    public LonginusSpearRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(LonginusSpearEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float life = entity.getLifeTicks() + partialTicks;

        // 1. Ground crimson-gold telegraph magic circle
        float circleAlpha = life < LonginusSpearEntity.TELEGRAPH_TICKS
                ? Mth.clamp(life / 8.0f, 0.25f, 0.95f)
                : Mth.clamp(1.0f - (life - LonginusSpearEntity.TELEGRAPH_TICKS) / 45.0f, 0.0f, 0.85f);
        if (circleAlpha > 0.02f) {
            VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, 1.9f, life * 4.5f, 1.0f, 0.25f, 0.28f, circleAlpha);
        }

        // 2. Sculpted 3D Spear of Longinus emerging from ground!
        if (life >= LonginusSpearEntity.TELEGRAPH_TICKS) {
            float sinceErupt = life - LonginusSpearEntity.TELEGRAPH_TICKS;
            float emerge = Mth.clamp(sinceErupt / LonginusSpearEntity.EMERGE_TICKS, 0.0f, 1.0f);
            float easeOut = 1.0f - (1.0f - emerge) * (1.0f - emerge);
            float fadeAlpha = life > LonginusSpearEntity.TOTAL_LIFE_TICKS - 18
                    ? Mth.clamp((LonginusSpearEntity.TOTAL_LIFE_TICKS - life) / 18.0f, 0.0f, 1.0f)
                    : 1.0f;

            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(entity.getTiltX()));
            poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getTiltZ()));
            poseStack.translate(0.0, -5.2f * (1.0f - easeOut), 0.0);

            VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(VfxRenderHelper.LONGINUS_TEX));
            int alpha = Mth.clamp((int) (fadeAlpha * 255), 0, 255);

            // Double-helix twisted shaft (8 rotating crimson-gold segments from y=0 to y=3.6)
            for (int seg = 0; seg < 8; seg++) {
                float y0 = seg * 0.46f;
                float y1 = y0 + 0.50f;
                float ang = seg * 32.0f;
                float ox = Mth.cos(ang * Mth.DEG_TO_RAD) * 0.14f;
                float oz = Mth.sin(ang * Mth.DEG_TO_RAD) * 0.14f;
                VfxRenderHelper.drawTexturedBox(poseStack, vc, ox - 0.10f, y0, oz - 0.10f, ox + 0.10f, y1, oz + 0.10f, 235, 36, 52, alpha);
                VfxRenderHelper.drawTexturedBox(poseStack, vc, -ox - 0.09f, y0, -oz - 0.09f, -ox + 0.09f, y1, -oz + 0.09f, 248, 200, 74, alpha);
            }

            // Central crimson diamond collar where the helix splits into iconic twin prongs
            VfxRenderHelper.drawTexturedBox(poseStack, vc, -0.26f, 3.45f, -0.26f, 0.26f, 3.85f, 0.26f, 255, 224, 118, alpha);

            // Iconic twin curved bident prongs rising to y = 6.2!
            for (int sgn : new int[]{-1, 1}) {
                poseStack.pushPose();
                poseStack.translate(sgn * 0.22f, 3.75f, 0.0f);
                poseStack.mulPose(Axis.ZP.rotationDegrees(sgn * -16.0f));
                VfxRenderHelper.drawTexturedBox(poseStack, vc, -0.11f, 0.0f, -0.11f, 0.11f, 1.35f, 0.11f, 240, 32, 48, alpha);
                poseStack.translate(0.0f, 1.28f, 0.0f);
                poseStack.mulPose(Axis.ZP.rotationDegrees(sgn * 24.0f));
                VfxRenderHelper.drawTexturedBox(poseStack, vc, -0.07f, 0.0f, -0.07f, 0.07f, 1.45f, 0.07f, 255, 60, 70, alpha);
                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(LonginusSpearEntity entity) {
        return VfxRenderHelper.LONGINUS_TEX;
    }
}
