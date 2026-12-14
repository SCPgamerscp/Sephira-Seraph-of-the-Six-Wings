package com.sephira.boss.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.sephira.boss.SephiraBossMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Pure Skybox Renderer for the "Golden Doors of Guf" (黄金のガフの扉).
 *
 * Renders strictly in Minecraft's skybox pass (RenderLevelStageEvent.Stage.AFTER_SKY)
 * centered at infinity around the camera with zero world entities, zero particles,
 * and fog temporarily disabled so the full-sky vortex stays razor-sharp and luminous:
 *
 *  1. Full-Sphere Golden Twilight Backdrop (replaces vanilla day/night skybox)
 *  2. Full-Sky-Dome Concentric Golden-Amber Vortex (guf_skybox_vortex.png, 64x28 polar sphere)
 *     - Phase 1: Spans zenith down to 74° sky dome, majestic slow rotation
 *     - Phase 2: Expands to 90° enveloping the entire horizon, accelerated rotation
 *     - Phase 3: Full 106° apocalyptic skybox aperture wrapping past the horizon
 *  3. Dual Counter-Rotating Iridescent Rainbow-Oval Abyss Core (guf_skybox_core.png, additive skybox pass)
 */
@Mod.EventBusSubscriber(modid = SephiraBossMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GufSkyRenderer {
    private static final ResourceLocation VORTEX_TEX =
            new ResourceLocation(SephiraBossMod.MOD_ID, "textures/environment/guf_skybox_vortex.png");
    private static final ResourceLocation CORE_TEX =
            new ResourceLocation(SephiraBossMod.MOD_ID, "textures/environment/guf_skybox_core.png");

    private static final float SKYBOX_RADIUS = 104.0f;
    private static final int AZIMUTH_SEGMENTS = 64;
    private static final int VORTEX_RINGS = 28;
    private static final int CORE_RINGS = 12;

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientSkyState.reset();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        // Pure skybox state tick (no sky particles spawned!)
        ClientSkyState.tick();
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (!ClientSkyState.isVisible()) return;
        float blend = ClientSkyState.getBlendFactor();
        int phase = ClientSkyState.getPhase();

        // Warm fiery golden-amber atmospheric horizon fog matching the Doors of Guf skybox
        float targetR = 0.98f;
        float targetG = phase == 3 ? 0.62f : (phase == 2 ? 0.70f : 0.76f);
        float targetB = phase == 3 ? 0.14f : (phase == 2 ? 0.20f : 0.28f);

        event.setRed(Mth.lerp(blend, event.getRed(), targetR));
        event.setGreen(Mth.lerp(blend, event.getGreen(), targetG));
        event.setBlue(Mth.lerp(blend, event.getBlue(), targetB));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        if (!ClientSkyState.isVisible()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        float blend = ClientSkyState.getBlendFactor();
        int phase = ClientSkyState.getPhase();
        float timeSec = (mc.level.getGameTime() + event.getPartialTick()) * 0.05f;
        PoseStack poseStack = event.getPoseStack();

        // Temporarily disable world fog so the distant skybox renders with full anime contrast!
        float prevFogStart = RenderSystem.getShaderFogStart();
        float prevFogEnd = RenderSystem.getShaderFogEnd();

        try {
            RenderSystem.setShaderFogStart(Float.MAX_VALUE);
            RenderSystem.setShaderFogEnd(Float.MAX_VALUE);
            RenderSystem.enableBlend();
            RenderSystem.depthMask(false);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.disableCull();

            // 1. Full 360° x 180° Twilight Backdrop Sphere (overrides day/night skybox, sun, moon, stars)
            renderTwilightBackdropSphere(poseStack, blend, phase);

            // 2. Main Skybox Vortex Dome (centered strictly on camera at infinity — true skybox!)
            float baseMaxPhiDeg = phase == 3 ? 106.0f : (phase == 2 ? 90.0f : 74.0f);
            float breath = 1.0f + 0.025f * Mth.sin(timeSec * 1.4f) + ClientSkyState.getPulseIntensity() * 0.06f;
            float maxPhiRad = Mth.clamp(baseMaxPhiDeg * breath, 55.0f, 118.0f) * Mth.DEG_TO_RAD;
            float spinSpeed = phase == 3 ? 15.0f : (phase == 2 ? 9.0f : 4.2f);

            poseStack.pushPose();
            // Subtle 10° tilt toward the horizon makes the central abyss dramatically visible while fighting!
            poseStack.mulPose(Axis.XP.rotationDegrees(10.0f));

            // Layer A: Main Concentric Golden-Amber-Bronze Vortex + Black Abyss & Orange Bullseye
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, VORTEX_TEX);

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * spinSpeed));
            drawPolarDome(poseStack.last().pose(), SKYBOX_RADIUS, maxPhiRad, AZIMUTH_SEGMENTS, VORTEX_RINGS, 1.0f, 1.0f, 1.0f, blend);
            poseStack.popPose();

            // Layer B: Counter-Rotating Iridescent Rainbow/Magenta/Cyan Oval Rings inside the Central Abyss!
            float coreMaxPhiRad = maxPhiRad * 0.285f;
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderTexture(0, CORE_TEX);

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-timeSec * spinSpeed * 2.2f));
            drawPolarDome(poseStack.last().pose(), SKYBOX_RADIUS - 2.0f, coreMaxPhiRad, 48, CORE_RINGS, 1.0f, 0.98f, 1.0f, 0.96f * blend);
            poseStack.popPose();

            // Layer C: Secondary Shimmering Prismatic Ring (slower opposite rotation for hypnotic depth)
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(timeSec * spinSpeed * 1.35f + 52.0f));
            drawPolarDome(poseStack.last().pose(), SKYBOX_RADIUS - 3.0f, coreMaxPhiRad * 0.88f, 48, CORE_RINGS, 0.95f, 0.88f, 1.0f, 0.52f * blend);
            poseStack.popPose();

            poseStack.popPose();
        } finally {
            RenderSystem.setShaderFogStart(prevFogStart);
            RenderSystem.setShaderFogEnd(prevFogEnd);
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    /**
     * Draws a seamless full-sphere twilight indigo-to-golden-amber sky backdrop behind the vortex dome.
     */
    private static void renderTwilightBackdropSphere(PoseStack poseStack, float blend, int phase) {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        float r = SKYBOX_RADIUS + 4.0f;
        int stacks = 12;
        int slices = 32;

        // Sky vertical gradient: deep twilight slate-indigo zenith -> warm golden-amber horizon -> dusky amber nadir
        float topR = 0.20f, topG = 0.16f, topB = 0.25f;
        float horR = phase == 3 ? 0.96f : 0.86f;
        float horG = phase == 3 ? 0.56f : 0.58f;
        float horB = phase == 3 ? 0.12f : 0.20f;
        float botR = 0.26f, botG = 0.16f, botB = 0.12f;

        for (int st = 0; st < stacks; st++) {
            float phi0 = (float) (Math.PI * st / stacks);
            float phi1 = (float) (Math.PI * (st + 1) / stacks);
            float[] c0 = sampleBackdropColor(phi0, topR, topG, topB, horR, horG, horB, botR, botG, botB);
            float[] c1 = sampleBackdropColor(phi1, topR, topG, topB, horR, horG, horB, botR, botG, botB);

            float y0 = r * Mth.cos(phi0), rad0 = r * Mth.sin(phi0);
            float y1 = r * Mth.cos(phi1), rad1 = r * Mth.sin(phi1);

            for (int sl = 0; sl < slices; sl++) {
                float th0 = (float) (Math.PI * 2.0 * sl / slices);
                float th1 = (float) (Math.PI * 2.0 * (sl + 1) / slices);
                float ct0 = Mth.cos(th0), st0 = Mth.sin(th0);
                float ct1 = Mth.cos(th1), st1 = Mth.sin(th1);

                buf.vertex(mat, rad0 * ct0, y0, rad0 * st0).color(c0[0], c0[1], c0[2], blend).endVertex();
                buf.vertex(mat, rad0 * ct1, y0, rad0 * st1).color(c0[0], c0[1], c0[2], blend).endVertex();
                buf.vertex(mat, rad1 * ct1, y1, rad1 * st1).color(c1[0], c1[1], c1[2], blend).endVertex();
                buf.vertex(mat, rad1 * ct0, y1, rad1 * st0).color(c1[0], c1[1], c1[2], blend).endVertex();
            }
        }
        BufferUploader.drawWithShader(buf.end());
    }

    private static float[] sampleBackdropColor(
            float phi,
            float topR, float topG, float topB,
            float horR, float horG, float horB,
            float botR, float botG, float botB
    ) {
        float halfPi = (float) (Math.PI * 0.5);
        if (phi <= halfPi) {
            float t = Mth.clamp(phi / halfPi, 0.0f, 1.0f);
            float s = t * t;
            return new float[]{Mth.lerp(s, topR, horR), Mth.lerp(s, topG, horG), Mth.lerp(s, topB, horB)};
        } else {
            float t = Mth.clamp((phi - halfPi) / halfPi, 0.0f, 1.0f);
            return new float[]{Mth.lerp(t, horR, botR), Mth.lerp(t, horG, botG), Mth.lerp(t, horB, botB)};
        }
    }

    /**
     * Draws a polar-mapped spherical sky dome from zenith (phi=0) out to maxPhiRad.
     * Maps circular texture coordinates cleanly in polar space so concentric rings remain
     * 100% circular and distortion-free across the entire 360° sky dome!
     */
    private static void drawPolarDome(
            Matrix4f mat, float radius, float maxPhiRad,
            int azimuthSegments, int elevationRings,
            float cr, float cg, float cb, float ca
    ) {
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int ring = 0; ring < elevationRings; ring++) {
            float f0 = (float) ring / elevationRings;
            float f1 = (float) (ring + 1) / elevationRings;
            float phi0 = f0 * maxPhiRad;
            float phi1 = f1 * maxPhiRad;

            float y0 = radius * Mth.cos(phi0);
            float r0 = radius * Mth.sin(phi0);
            float y1 = radius * Mth.cos(phi1);
            float r1 = radius * Mth.sin(phi1);

            float uvR0 = f0 * 0.495f;
            float uvR1 = f1 * 0.495f;

            for (int seg = 0; seg < azimuthSegments; seg++) {
                float th0 = (float) (Math.PI * 2.0 * seg / azimuthSegments);
                float th1 = (float) (Math.PI * 2.0 * (seg + 1) / azimuthSegments);
                float c0 = Mth.cos(th0), s0 = Mth.sin(th0);
                float c1 = Mth.cos(th1), s1 = Mth.sin(th1);

                float u00 = 0.5f + uvR0 * c0, v00 = 0.5f + uvR0 * s0;
                float u01 = 0.5f + uvR0 * c1, v01 = 0.5f + uvR0 * s1;
                float u11 = 0.5f + uvR1 * c1, v11 = 0.5f + uvR1 * s1;
                float u10 = 0.5f + uvR1 * c0, v10 = 0.5f + uvR1 * s0;

                buf.vertex(mat, r0 * c0, y0, r0 * s0).uv(u00, v00).color(cr, cg, cb, ca).endVertex();
                buf.vertex(mat, r0 * c1, y0, r0 * s1).uv(u01, v01).color(cr, cg, cb, ca).endVertex();
                buf.vertex(mat, r1 * c1, y1, r1 * s1).uv(u11, v11).color(cr, cg, cb, ca).endVertex();
                buf.vertex(mat, r1 * c0, y1, r1 * s0).uv(u10, v10).color(cr, cg, cb, ca).endVertex();
            }
        }
        BufferUploader.drawWithShader(buf.end());
    }
}
