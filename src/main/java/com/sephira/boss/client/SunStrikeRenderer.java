package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sephira.boss.entity.SunStrikeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders ⑥ Sun Strike (20 golden solar pillars):
 * Ground golden magic circle telegraph -> towering radiant 42-block solar light pillar!
 */
public class SunStrikeRenderer extends EntityRenderer<SunStrikeEntity> {
    public SunStrikeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SunStrikeEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float life = entity.getLifeTicks() + partialTicks;
        int delay = entity.getDelayTicks();

        if (life < delay) {
            float u = life / Math.max(1.0f, delay);
            VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, 2.2f, life * 6.0f, 1.0f, 0.85f, 0.25f, 0.45f + 0.50f * u);
            VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 0.12f, 0.12f, 36.0f, 6, 1.0f, 0.92f, 0.55f, 0.28f * u);
        } else {
            float fade = 1.0f - Mth.clamp((life - delay) / SunStrikeEntity.ACTIVE_DURATION, 0.0f, 1.0f);
            VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, 2.9f, life * 10.0f, 1.0f, 0.96f, 0.72f, 0.90f * fade);
            VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 1.05f * fade, 0.95f * fade, 42.0f, 10, 1.0f, 0.98f, 0.88f, 0.94f * fade);
            VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, 2.05f * fade, 1.85f * fade, 42.0f, 12, 1.0f, 0.76f, 0.16f, 0.48f * fade);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SunStrikeEntity entity) {
        return VfxRenderHelper.MAGIC_CIRCLE_TEX;
    }
}
