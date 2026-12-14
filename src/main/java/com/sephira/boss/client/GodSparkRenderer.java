package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sephira.boss.entity.GodSparkEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Renders ⑦ God Spark (Golden Master Spark):
 *  - Charge phase: Converging golden star core + rotating ritual magic circle in front of Sephira
 *  - Firing phase: Colossal 3-layer Golden Master Spark beam (blazing white core + golden plasma cylinder + traveling energy rings!)
 */
public class GodSparkRenderer extends EntityRenderer<GodSparkEntity> {
    public GodSparkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(GodSparkEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float life = entity.getLifeTicks() + partialTicks;
        Vec3 dir = entity.getBeamDirection();
        float yawRad = (float) Math.atan2(dir.x, dir.z);
        float pitchRad = (float) -Math.asin(Mth.clamp(dir.y, -1.0D, 1.0D));

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(yawRad));
        poseStack.mulPose(Axis.XP.rotation(pitchRad));

        // Vertical rotating Golden Magic Circle at emitter muzzle!
        poseStack.pushPose();
        poseStack.translate(0.0, 0.0, 1.4);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
        float circleRad = life < GodSparkEntity.CHARGE_TICKS
                ? 1.5f + 2.5f * (life / GodSparkEntity.CHARGE_TICKS)
                : 4.5f;
        VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, circleRad, life * 14.0f, 1.0f, 0.90f, 0.38f, 0.92f);
        poseStack.popPose();

        if (life < GodSparkEntity.CHARGE_TICKS) {
            float u = life / GodSparkEntity.CHARGE_TICKS;
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 0.22f + 0.35f * u, (float) GodSparkEntity.BEAM_LENGTH, 10, 1.0f, 0.92f, 0.45f, 0.35f + 0.25f * u);
        } else {
            float fireElapsed = life - GodSparkEntity.CHARGE_TICKS;
            float fade = fireElapsed > GodSparkEntity.FIRE_TICKS
                    ? Mth.clamp(1.0f - (fireElapsed - GodSparkEntity.FIRE_TICKS) / 12.0f, 0.0f, 1.0f)
                    : 1.0f;
            float pulse = 1.0f + 0.12f * Mth.sin(life * 1.4f);
            float len = (float) GodSparkEntity.BEAM_LENGTH;

            // Layer 1: Blazing white-hot Master Spark inner core
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 1.35f * pulse * fade, len, 12, 1.0f, 0.99f, 0.92f, 0.96f * fade);
            // Layer 2: Radiant solar gold middle plasma sheath
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 2.45f * pulse * fade, len, 14, 1.0f, 0.84f, 0.24f, 0.62f * fade);
            // Layer 3: Wide heavenly amber outer aura
            VfxRenderHelper.drawBeamAlongZ(poseStack, buffer, 3.35f * pulse * fade, len, 16, 1.0f, 0.68f, 0.12f, 0.28f * fade);

            // Traveling golden shockwave rings surging forward along the Master Spark!
            for (int r = 0; r < 6; r++) {
                float zOff = ((life * 2.8f + r * 9.5f) % len);
                poseStack.pushPose();
                poseStack.translate(0.0, 0.0, zOff);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
                VfxRenderHelper.drawGroundMagicCircle(poseStack, buffer, 3.8f * fade, life * 18.0f + r * 45.0f, 1.0f, 0.92f, 0.42f, 0.65f * fade);
                poseStack.popPose();
            }
        }

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GodSparkEntity entity) {
        return VfxRenderHelper.MAGIC_CIRCLE_TEX;
    }
}
