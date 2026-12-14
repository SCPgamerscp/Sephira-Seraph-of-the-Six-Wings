package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sephira.boss.entity.AngelBeamEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Renders ① Angel Beam (golden laser) + Giant 3D Cross-Explosion Light Pillar at impact point!
 */
public class AngelBeamRenderer extends EntityRenderer<AngelBeamEntity> {
    public AngelBeamRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(AngelBeamEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float life = entity.getLifeTicks() + partialTicks;
        Vec3 diff = entity.getEndPos().subtract(entity.position());
        float len = (float) Math.max(0.5D, diff.length());
        Vec3 dir = diff.normalize();
        float yawRad = (float) Math.atan2(dir.x, dir.z);
        float pitchRad = (float) -Math.asin(Mth.clamp(dir.y, -1.0D, 1.0D));

        // 1. Beam from Sephira to impact point
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(yawRad));
        poseStack.mulPose(Axis.XP.rotation(pitchRad));
        if (life < AngelBeamEntity.CHARGE_TICKS) {
            float u = life / AngelBeamEntity.CHARGE_TICKS;
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 0.14f + 0.12f * u, len, 8, 1.0f, 0.90f, 0.45f, 0.42f);
        } else {
            float fade = 1.0f - Mth.clamp((life - AngelBeamEntity.CHARGE_TICKS) / (AngelBeamEntity.TOTAL_LIFE_TICKS - AngelBeamEntity.CHARGE_TICKS), 0.0f, 1.0f);
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 0.55f * fade, len, 10, 1.0f, 0.99f, 0.92f, 0.95f * fade);
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 1.25f * fade, len, 12, 1.0f, 0.80f, 0.22f, 0.50f * fade);
        }
        poseStack.popPose();

        // 2. Towering 3D Cross-Explosion (十字架爆発) at impact coordinates!
        if (life >= AngelBeamEntity.CHARGE_TICKS) {
            float expT = (life - AngelBeamEntity.CHARGE_TICKS) / (float) (AngelBeamEntity.TOTAL_LIFE_TICKS - AngelBeamEntity.CHARGE_TICKS);
            float expand = Mth.clamp(expT * 5.0f, 0.2f, 1.0f);
            float fade = 1.0f - expT * expT;

            poseStack.pushPose();
            poseStack.translate(diff.x, diff.y, diff.z);

            // Vertical Light Pillar of the Cross (up to 34 blocks tall!)
            float vRad = (1.6f + 1.2f * expand) * fade;
            VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, vRad * 0.55f, vRad * 0.45f, 34.0f * expand, 12, 1.0f, 0.98f, 0.88f, 0.92f * fade);
            VfxRenderHelper.drawVerticalCylinder(poseStack, buffer, vRad * 1.2f, vRad * 0.95f, 34.0f * expand, 12, 1.0f, 0.78f, 0.20f, 0.46f * fade);

            // Horizontal Crossbars intersecting at Y = +18 blocks (both X and Z axes so it reads as a majestic cross from ANY angle!)
            float crossY = 18.0f * expand;
            float armHalf = 14.0f * expand;
            for (int axis = 0; axis < 2; axis++) {
                poseStack.pushPose();
                poseStack.translate(0, crossY, 0);
                if (axis == 1) poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
                poseStack.translate(0, 0, -armHalf);
                VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, vRad * 0.5f, armHalf * 2.0f, 10, 1.0f, 0.98f, 0.86f, 0.90f * fade);
                VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, vRad * 1.05f, armHalf * 2.0f, 10, 1.0f, 0.78f, 0.22f, 0.42f * fade);
                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AngelBeamEntity entity) {
        return VfxRenderHelper.MAGIC_CIRCLE_TEX;
    }
}
