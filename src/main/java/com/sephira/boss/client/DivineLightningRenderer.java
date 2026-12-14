package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sephira.boss.entity.DivineLightningEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders ③ Divine Lightning (極太落雷):
 *  - Telegraph (0..24 ticks): Pulsing golden warning circle + slender vertical lock-on beam
 *  - Strike (24..42 ticks): Massive 4-block diameter jagged golden thunderbolt tearing down from Doors of Guf!
 */
public class DivineLightningRenderer extends EntityRenderer<DivineLightningEntity> {
    public DivineLightningRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(DivineLightningEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float life = entity.getLifeTicks() + partialTicks;

        if (life < DivineLightningEntity.TELEGRAPH_TICKS) {
            float u = life / DivineLightningEntity.TELEGRAPH_TICKS;
            VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, 2.8f + 0.5f * Mth.sin(life * 0.6f), life * 7.0f, 1.0f, 0.84f, 0.25f, 0.92f);
            VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 0.18f + 0.22f * u, 0.25f + 0.25f * u, 72.0f, 8, 1.0f, 0.90f, 0.35f, 0.35f + 0.35f * u);
        } else {
            float fade = 1.0f - Mth.clamp((life - DivineLightningEntity.TELEGRAPH_TICKS) / (DivineLightningEntity.TOTAL_LIFE_TICKS - DivineLightningEntity.TELEGRAPH_TICKS), 0.0f, 1.0f);
            VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, 4.5f, life * 12.0f, 1.0f, 0.96f, 0.72f, 0.85f * fade);

            // Colossal 4-block wide multi-layer jagged golden thunderbolt!
            int segments = 9;
            float segH = 8.0f;
            float prevX = 0, prevZ = 0;
            for (int s = 0; s < segments; s++) {
                float seed = (entity.getId() * 17 + s * 31 + (int) (life * 2.0f)) * 1.7f;
                float jx = s == 0 ? 0 : Mth.sin(seed) * 0.85f;
                float jz = s == 0 ? 0 : Mth.cos(seed * 1.3f) * 0.85f;

                poseStack.pushPose();
                poseStack.translate((prevX + jx) * 0.5f, s * segH, (prevZ + jz) * 0.5f);
                VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 1.35f * fade, 1.35f * fade, segH + 0.3f, 10, 1.0f, 0.99f, 0.90f, 0.95f * fade);
                VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 2.35f * fade, 2.35f * fade, segH + 0.3f, 12, 1.0f, 0.80f, 0.18f, 0.48f * fade);
                poseStack.popPose();
                prevX = jx;
                prevZ = jz;
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(DivineLightningEntity entity) {
        return VfxRenderHelper.MAGIC_CIRCLE_TEX;
    }
}
