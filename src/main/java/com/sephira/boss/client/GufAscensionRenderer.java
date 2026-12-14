package com.sephira.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sephira.boss.SephiraBossMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 100%クライアント専用の終末演出「ガフの扉への昇天（瓦礫＋村人・動物の幻影）」。
 * 実際の地形破壊や実エンティティへの干渉は一切行わず、周囲の地面から剥がれ上がった瓦礫と
 * 黄金のオーラに包まれた村人・動物（羊・牛・豚・鶏）の幻影が螺旋を描いて空のガフの扉へ吸い込まれる。
 *
 *  - 第1フェーズ：瓦礫のみ少数（最大22個）がゆっくり浮き始める異変の予兆
 *  - 第2フェーズ：瓦礫（最大48個）＋村人・動物の幻影（最大6体）が上昇開始
 *  - 第3フェーズ（怒りの日）：瓦礫（最大80個）＋村人・動物の幻影（最大15体）＋黄金の光粒が一斉に渦へ吸い込まれる
 */
@Mod.EventBusSubscriber(modid = SephiraBossMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GufAscensionRenderer {

    private enum PhantomKind {
        VILLAGER,
        SHEEP,
        COW,
        PIG,
        CHICKEN
    }

    private static final class AscendingDebris {
        final BlockState state;
        final double centerX;
        final double startY;
        final double centerZ;
        double angle;
        double radius;
        double height;
        double prevX, prevY, prevZ;
        double x, y, z;
        float rotX, rotY, rotZ;
        final float rotSpeedX, rotSpeedY, rotSpeedZ;
        final float baseScale;
        final double angularSpeed;
        final double baseRiseSpeed;
        int age;
        final int maxAge;

        AscendingDebris(BlockState state, double centerX, double startY, double centerZ,
                        double angle, double radius, float baseScale,
                        float rx, float ry, float rz, double angularSpeed, double baseRiseSpeed, int maxAge) {
            this.state = state;
            this.centerX = centerX;
            this.startY = startY;
            this.centerZ = centerZ;
            this.angle = angle;
            this.radius = radius;
            this.height = 0.0D;
            this.baseScale = baseScale;
            this.rotSpeedX = rx;
            this.rotSpeedY = ry;
            this.rotSpeedZ = rz;
            this.angularSpeed = angularSpeed;
            this.baseRiseSpeed = baseRiseSpeed;
            this.maxAge = maxAge;
            updatePos(true);
        }

        void tick(int phase) {
            age++;
            double speedMult = phase >= 3 ? 1.55D : (phase == 2 ? 1.15D : 0.78D);
            double progress = (double) age / (double) maxAge;
            // Accelerate upward and spiral inward toward the overhead Doors of Guf vortex
            height += baseRiseSpeed * speedMult * (0.55D + progress * 1.95D);
            angle += angularSpeed * speedMult * (0.85D + progress * 0.9D);
            radius = Math.max(2.2D, radius * (1.0D - 0.0045D * speedMult));
            rotX += rotSpeedX;
            rotY += rotSpeedY;
            rotZ += rotSpeedZ;
            updatePos(false);
        }

        void updatePos(boolean init) {
            double nx = centerX + Math.cos(angle) * radius;
            double ny = startY + height;
            double nz = centerZ + Math.sin(angle) * radius;
            if (init) {
                prevX = x = nx;
                prevY = y = ny;
                prevZ = z = nz;
            } else {
                prevX = x;
                prevY = y;
                prevZ = z;
                x = nx;
                y = ny;
                z = nz;
            }
        }

        float getScale(float partialTick) {
            float t = (age + partialTick) / (float) maxAge;
            float fadeIn = Mth.clamp(t / 0.12f, 0.0f, 1.0f);
            float fadeOut = Mth.clamp((1.0f - t) / 0.22f, 0.0f, 1.0f);
            return baseScale * fadeIn * fadeOut;
        }
    }

    private static final class AscendingPhantom {
        final PhantomKind kind;
        final double centerX;
        final double startY;
        final double centerZ;
        double angle;
        double radius;
        double height;
        double prevX, prevY, prevZ;
        double x, y, z;
        float yaw, pitch, roll;
        final float yawSpeed, pitchSpeed, rollSpeed;
        final double angularSpeed;
        final double baseRiseSpeed;
        int age;
        final int maxAge;

        AscendingPhantom(PhantomKind kind, double centerX, double startY, double centerZ,
                         double angle, double radius, double angularSpeed, double baseRiseSpeed,
                         float yawSpeed, float pitchSpeed, float rollSpeed, int maxAge) {
            this.kind = kind;
            this.centerX = centerX;
            this.startY = startY;
            this.centerZ = centerZ;
            this.angle = angle;
            this.radius = radius;
            this.height = 0.0D;
            this.angularSpeed = angularSpeed;
            this.baseRiseSpeed = baseRiseSpeed;
            this.yawSpeed = yawSpeed;
            this.pitchSpeed = pitchSpeed;
            this.rollSpeed = rollSpeed;
            this.maxAge = maxAge;
            updatePos(true);
        }

        void tick(int phase) {
            age++;
            double speedMult = phase >= 3 ? 1.45D : 1.0D;
            double progress = (double) age / (double) maxAge;
            height += baseRiseSpeed * speedMult * (0.45D + progress * 1.85D);
            angle += angularSpeed * speedMult * (0.8D + progress * 0.85D);
            radius = Math.max(3.0D, radius * (1.0D - 0.0042D * speedMult));
            yaw += yawSpeed;
            pitch = Mth.clamp(pitch + pitchSpeed, -55.0f, 55.0f);
            roll += rollSpeed;
            updatePos(false);
        }

        void updatePos(boolean init) {
            double nx = centerX + Math.cos(angle) * radius;
            double ny = startY + height;
            double nz = centerZ + Math.sin(angle) * radius;
            if (init) {
                prevX = x = nx;
                prevY = y = ny;
                prevZ = z = nz;
            } else {
                prevX = x;
                prevY = y;
                prevZ = z;
                x = nx;
                y = ny;
                z = nz;
            }
        }

        float getScale(float partialTick) {
            float t = (age + partialTick) / (float) maxAge;
            float fadeIn = Mth.clamp(t / 0.14f, 0.0f, 1.0f);
            float fadeOut = Mth.clamp((1.0f - t) / 0.24f, 0.0f, 1.0f);
            return fadeIn * fadeOut;
        }
    }

    private static final List<AscendingDebris> DEBRIS_LIST = new ArrayList<>();
    private static final List<AscendingPhantom> PHANTOM_LIST = new ArrayList<>();
    private static final Map<PhantomKind, Mob> DUMMY_CACHE = new EnumMap<>(PhantomKind.class);
    @Nullable
    private static ClientLevel cachedLevel = null;

    private GufAscensionRenderer() {}

    private static void clearAll() {
        DEBRIS_LIST.clear();
        PHANTOM_LIST.clear();
        DUMMY_CACHE.clear();
        cachedLevel = null;
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAll();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            clearAll();
            return;
        }
        if (mc.isPaused()) return;

        if (cachedLevel != mc.level) {
            clearAll();
            cachedLevel = mc.level;
        }

        int phase = ClientSkyState.getPhase();
        boolean active = ClientSkyState.isServerActive() && ClientSkyState.getBlendFactor() > 0.15f;

        // Tick existing debris
        Iterator<AscendingDebris> dIt = DEBRIS_LIST.iterator();
        while (dIt.hasNext()) {
            AscendingDebris d = dIt.next();
            d.tick(phase);
            if (d.age >= d.maxAge) {
                dIt.remove();
            } else if (phase >= 2 && (d.age % 16 == 0)) {
                mc.level.addParticle(ParticleTypes.END_ROD, d.x, d.y, d.z, 0.0D, 0.08D, 0.0D);
            }
        }

        // Tick existing mob phantoms
        Iterator<AscendingPhantom> pIt = PHANTOM_LIST.iterator();
        while (pIt.hasNext()) {
            AscendingPhantom p = pIt.next();
            p.tick(phase);
            if (p.age >= p.maxAge) {
                // Burst of golden soul particles when dissolving into the Doors of Guf
                for (int i = 0; i < 4; i++) {
                    mc.level.addParticle(
                            ParticleTypes.END_ROD,
                            p.x + (mc.level.random.nextDouble() - 0.5D) * 1.2D,
                            p.y + (mc.level.random.nextDouble() - 0.5D) * 1.2D,
                            p.z + (mc.level.random.nextDouble() - 0.5D) * 1.2D,
                            0.0D, 0.16D, 0.0D
                    );
                }
                pIt.remove();
            } else if (p.age % 8 == 0) {
                mc.level.addParticle(
                        phase >= 3 ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                        p.x + (mc.level.random.nextDouble() - 0.5D) * 0.6D,
                        p.y + 0.4D,
                        p.z + (mc.level.random.nextDouble() - 0.5D) * 0.6D,
                        0.0D, 0.12D, 0.0D
                );
            }
        }

        if (!active) return;

        RandomSource rand = mc.level.random;
        double centerX = mc.player.getX();
        double centerZ = mc.player.getZ();
        double playerY = mc.player.getY();

        // Phase-scaled caps & spawn cadence
        int maxDebris = phase >= 3 ? 400 : (phase == 2 ? 240 : 110);
        int debrisSpawnsPerTick = phase >= 3 ? 10 : (phase == 2 ? 5 : 2);
        for (int i = 0; i < debrisSpawnsPerTick && DEBRIS_LIST.size() < maxDebris; i++) {
            spawnDebris(mc.level, rand, centerX, playerY, centerZ, phase);
        }

        int maxPhantoms = phase >= 3 ? 75 : (phase == 2 ? 30 : 0);
        int phantomSpawns = phase >= 3 ? 1 : (phase == 2 && rand.nextInt(4) == 0 ? 1 : 0);
        for (int i = 0; i < phantomSpawns && PHANTOM_LIST.size() < maxPhantoms; i++) {
            spawnPhantom(mc.level, rand, centerX, playerY, centerZ, phase);
        }
    }

    private static void spawnDebris(ClientLevel level, RandomSource rand, double cx, double py, double cz, int phase) {
        double angle = rand.nextDouble() * Math.PI * 2.0D;
        double radius = 10.0D + rand.nextDouble() * 78.0D;
        double sx = cx + Math.cos(angle) * radius;
        double sz = cz + Math.sin(angle) * radius;

        GroundSample sample = sampleGroundBlock(level, sx, py, sz);
        float scale = 0.42f + rand.nextFloat() * 0.53f;
        float rx = (rand.nextFloat() - 0.5f) * 9.0f;
        float ry = (rand.nextFloat() - 0.5f) * 9.0f;
        float rz = (rand.nextFloat() - 0.5f) * 9.0f;
        double angSpeed = 0.016D + rand.nextDouble() * 0.022D;
        double riseSpeed = 0.14D + rand.nextDouble() * 0.14D;
        int maxAge = (phase >= 3 ? 110 : 140) + rand.nextInt(55);

        DEBRIS_LIST.add(new AscendingDebris(
                sample.state, cx, sample.y, cz, angle, radius, scale,
                rx, ry, rz, angSpeed, riseSpeed, maxAge
        ));
    }

    private static void spawnPhantom(ClientLevel level, RandomSource rand, double cx, double py, double cz, int phase) {
        double angle = rand.nextDouble() * Math.PI * 2.0D;
        double radius = 14.0D + rand.nextDouble() * 74.0D;
        double sx = cx + Math.cos(angle) * radius;
        double sz = cz + Math.sin(angle) * radius;

        GroundSample sample = sampleGroundBlock(level, sx, py, sz);
        PhantomKind kind = pickPhantomKind(rand);
        double angSpeed = 0.014D + rand.nextDouble() * 0.018D;
        double riseSpeed = 0.13D + rand.nextDouble() * 0.10D;
        float yawSpeed = (rand.nextFloat() - 0.5f) * 5.0f;
        float pitchSpeed = (rand.nextFloat() - 0.5f) * 1.4f;
        float rollSpeed = (rand.nextFloat() - 0.5f) * 2.6f;
        int maxAge = (phase >= 3 ? 130 : 160) + rand.nextInt(50);

        PHANTOM_LIST.add(new AscendingPhantom(
                kind, cx, sample.y + 0.5D, cz, angle, radius, angSpeed, riseSpeed,
                yawSpeed, pitchSpeed, rollSpeed, maxAge
        ));
    }

    private static PhantomKind pickPhantomKind(RandomSource rand) {
        // Weighted toward Villagers & Sheep/Cows for strong apocalyptic visual readability
        int r = rand.nextInt(10);
        if (r < 4) return PhantomKind.VILLAGER;
        if (r < 6) return PhantomKind.SHEEP;
        if (r < 8) return PhantomKind.COW;
        if (r == 8) return PhantomKind.PIG;
        return PhantomKind.CHICKEN;
    }

    private record GroundSample(BlockState state, double y) {}

    private static GroundSample sampleGroundBlock(ClientLevel level, double x, double refY, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int startY = Mth.clamp(Mth.floor(refY) + 8, level.getMinBuildHeight() + 2, level.getMaxBuildHeight() - 2);
        int minY = Math.max(level.getMinBuildHeight(), Mth.floor(refY) - 18);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = startY; y >= minY; y--) {
            pos.set(bx, y, bz);
            BlockState st = level.getBlockState(pos);
            if (!st.isAir() && st.getFluidState().isEmpty() && st.getRenderShape() == RenderShape.MODEL) {
                return new GroundSample(st, y + 0.5D);
            }
        }
        return new GroundSample(Blocks.STONE.defaultBlockState(), refY - 1.0D);
    }

    @Nullable
    private static Mob getOrCreateDummy(ClientLevel level, PhantomKind kind) {
        Mob existing = DUMMY_CACHE.get(kind);
        if (existing != null && existing.level() == level) {
            return existing;
        }
        Mob created = switch (kind) {
            case VILLAGER -> new Villager(EntityType.VILLAGER, level);
            case SHEEP -> new Sheep(EntityType.SHEEP, level);
            case COW -> new Cow(EntityType.COW, level);
            case PIG -> new Pig(EntityType.PIG, level);
            case CHICKEN -> new Chicken(EntityType.CHICKEN, level);
        };
        created.setNoAi(true);
        created.setSilent(true);
        DUMMY_CACHE.put(kind, created);
        return created;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (DEBRIS_LIST.isEmpty() && PHANTOM_LIST.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        BlockRenderDispatcher blockRenderer = mc.getBlockRenderer();
        EntityRenderDispatcher entityRenderer = mc.getEntityRenderDispatcher();

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        // 1. Render ascending rubble blocks (visual-only, zero terrain destruction)
        for (AscendingDebris d : DEBRIS_LIST) {
            float scale = d.getScale(pt);
            if (scale <= 0.02f) continue;

            double rx = Mth.lerp(pt, d.prevX, d.x);
            double ry = Mth.lerp(pt, d.prevY, d.y);
            double rz = Mth.lerp(pt, d.prevZ, d.z);

            poseStack.pushPose();
            poseStack.translate(rx, ry, rz);
            poseStack.mulPose(Axis.YP.rotationDegrees(d.rotY + d.rotSpeedY * pt));
            poseStack.mulPose(Axis.XP.rotationDegrees(d.rotX + d.rotSpeedX * pt));
            poseStack.mulPose(Axis.ZP.rotationDegrees(d.rotZ + d.rotSpeedZ * pt));
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-0.5D, -0.5D, -0.5D);
            try {
                blockRenderer.renderSingleBlock(
                        d.state, poseStack, buffer, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null
                );
            } catch (Exception ignored) {
                // Safeguard against modded custom block models
            }
            poseStack.popPose();
        }

        // 2. Render ascending villager & animal phantoms wrapped in golden-white ascension aura
        if (!PHANTOM_LIST.isEmpty()) {
            entityRenderer.setRenderShadow(false);
            try {
                for (AscendingPhantom p : PHANTOM_LIST) {
                    float scale = p.getScale(pt);
                    if (scale <= 0.02f) continue;

                    Mob dummy = getOrCreateDummy(mc.level, p.kind);
                    if (dummy == null) continue;

                    double rx = Mth.lerp(pt, p.prevX, p.x);
                    double ry = Mth.lerp(pt, p.prevY, p.y);
                    double rz = Mth.lerp(pt, p.prevZ, p.z);

                    dummy.tickCount = p.age;
                    dummy.yBodyRot = 0.0f;
                    dummy.yBodyRotO = 0.0f;
                    dummy.yHeadRot = 0.0f;
                    dummy.yHeadRotO = 0.0f;
                    dummy.setXRot(-25.0f);
                    dummy.xRotO = -25.0f;

                    poseStack.pushPose();
                    poseStack.translate(rx, ry, rz);
                    poseStack.mulPose(Axis.YP.rotationDegrees(p.yaw + p.yawSpeed * pt));
                    poseStack.mulPose(Axis.XP.rotationDegrees(p.pitch));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(p.roll + p.rollSpeed * pt));
                    poseStack.scale(scale, scale, scale);

                    // Golden ascension light-beam/aura wrapping the phantom
                    poseStack.pushPose();
                    poseStack.translate(0.0D, -0.3D, 0.0D);
                    VfxRenderHelper.drawVerticalCylinder(
                            poseStack, buffer, 0.55f, 0.18f, 2.8f, 8,
                            1.0f, 0.88f, 0.45f, 0.32f * scale
                    );
                    poseStack.popPose();

                    try {
                        entityRenderer.render(dummy, 0.0D, 0.0D, 0.0D, 0.0f, pt, poseStack, buffer, LightTexture.FULL_BRIGHT);
                    } catch (Exception ignored) {
                        // Safeguard against third-party entity renderer hooks
                    }
                    poseStack.popPose();
                }
            } finally {
                entityRenderer.setRenderShadow(true);
            }
        }

        poseStack.popPose();
        buffer.endBatch();
    }
}
