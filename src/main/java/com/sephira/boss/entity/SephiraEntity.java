package com.sephira.boss.entity;

import com.sephira.boss.combat.DelayedActionQueue;
import com.sephira.boss.combat.SephiraCombatEvents;
import com.sephira.boss.network.ModNetwork;
import com.sephira.boss.network.SephiraSkySyncPacket;
import com.sephira.boss.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 六翼の熾天使 セフィーラ (Sephira, Seraph of the Six Wings)
 *
 * World/God-tier aerial magic boss built on GeckoLib 4 using the 808-cube / 117-bone
 * Seraphim Girl model with 10 custom boss animations & synchronized 3D facial expressions.
 */
public class SephiraEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SephiraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GOD_SPARK_ACTIVE = SynchedEntityData.defineId(SephiraEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PHASE_INVULNERABLE = SynchedEntityData.defineId(SephiraEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DYING_STATE = SynchedEntityData.defineId(SephiraEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.sephira.idle");
    private static final RawAnimation ANIM_MOVE = RawAnimation.begin().thenLoop("animation.sephira.move");
    private static final RawAnimation ANIM_ANGEL_BEAM = RawAnimation.begin().thenPlay("animation.sephira.angel_beam");
    private static final RawAnimation ANIM_LONGINUS = RawAnimation.begin().thenPlay("animation.sephira.longinus");
    private static final RawAnimation ANIM_LIGHTNING = RawAnimation.begin().thenPlay("animation.sephira.lightning");
    private static final RawAnimation ANIM_MAGIC_CAST = RawAnimation.begin().thenPlay("animation.sephira.magic_cast");
    private static final RawAnimation ANIM_SUN_STRIKE = RawAnimation.begin().thenPlay("animation.sephira.sun_strike");
    private static final RawAnimation ANIM_GOD_SPARK = RawAnimation.begin().thenLoop("animation.sephira.god_spark");
    private static final RawAnimation ANIM_PHASE_CHANGE = RawAnimation.begin().thenPlay("animation.sephira.phase_change");
    private static final RawAnimation ANIM_DEATH = RawAnimation.begin().thenPlayAndHold("animation.sephira.death");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.sephira_boss.sephira"),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int phaseInvulnTicks = 0;
    private int attackCooldown = 18;
    private int teleportCooldown = 85;
    private int godSparkChannelTicks = 0;
    private int grandJudgmentCooldown = 160;
    private int customDeathTicks = 0;
    private float skyPulseIntensity = 0.0f;
    private int strafeDir = 1;
    private int ambientDanmakuTicks = 0;
    private int danmakuPatternIndex = 0;
    private double danmakuSpiralAngle = 0.0D;

    @Nullable
    private LivingEntity executionComboTarget = null;
    private final DelayedActionQueue scheduledActions = new DelayedActionQueue();

    public SephiraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 2500;
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.bossEvent.setDarkenScreen(false);
        this.bossEvent.setCreateWorldFog(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10000.0D)
                .add(Attributes.ARMOR, 28.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 16.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FLYING_SPEED, 0.65D)
                .add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 112.0D)
                .add(Attributes.ATTACK_DAMAGE, 20.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, 1);
        this.entityData.define(GOD_SPARK_ACTIVE, false);
        this.entityData.define(PHASE_INVULNERABLE, false);
        this.entityData.define(DYING_STATE, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 48.0f));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator()));
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    public boolean isPhaseInvulnerable() {
        return this.entityData.get(PHASE_INVULNERABLE);
    }

    public boolean isGodSparkActive() {
        return this.entityData.get(GOD_SPARK_ACTIVE);
    }

    public void notifyExecutionComboTarget(LivingEntity victim) {
        if (victim != null && victim.isAlive()) {
            this.executionComboTarget = victim;
        }
    }

    private void schedule(int delayTicks, Runnable task) {
        this.scheduledActions.schedule(delayTicks, task);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() || this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.90D));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;

        // 1. Permanent Regeneration I passive (1 HP every 2.5s = 50 ticks -> 20 effective HP!)
        if (!this.hasEffect(MobEffects.REGENERATION) || this.tickCount % 80 == 0) {
            this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, true, false, false));
        }

        // 2. Irreversible Phase Checks (100..65% P1, 65..25% P2, 25..0% P3)
        float hpRatio = this.getHealth() / Math.max(1.0f, this.getMaxHealth());
        int currentPhase = this.getPhase();
        if (currentPhase == 1 && hpRatio <= 0.65f) {
            enterPhase(2, sl);
        } else if (currentPhase <= 2 && hpRatio <= 0.25f) {
            enterPhase(3, sl);
        }

        // 3. Update Boss Bar (visible within 96 blocks per spec!)
        updateBossBar(sl);

        // 4. Sync Golden Sky & Golden Doors of Guf to clients within 160 blocks every 5 ticks
        this.skyPulseIntensity = Math.max(0.0f, this.skyPulseIntensity - 0.03f);
        if (this.tickCount % 5 == 0) {
            broadcastSkyState(sl, true);
        }

        // 5. Process scheduled delayed waves / multi-shots safely (re-entrant schedule() cannot CME!)
        this.scheduledActions.tick(() -> this.isAlive() && !this.isRemoved());

        // 6. Phase-transition invulnerability lock (3.0 seconds = 60 ticks)
        if (this.phaseInvulnTicks > 0) {
            this.phaseInvulnTicks--;
            this.setDeltaMovement(0, 0.08D * Math.sin(this.tickCount * 0.25D), 0);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 8, 2.2, 2.2, 2.2, 0.08);
            if (this.phaseInvulnTicks == 0) {
                this.entityData.set(PHASE_INVULNERABLE, false);
            }
            return;
        }

        // 7. God Spark channeling hover lock (sheds Master Spark Touhou star danmaku every 6 ticks!)
        if (this.godSparkChannelTicks > 0) {
            this.godSparkChannelTicks--;
            this.setDeltaMovement(0, 0.02D * Math.sin(this.tickCount * 0.3D), 0);
            LivingEntity sparkTarget = this.getTarget();
            if (sparkTarget != null && sparkTarget.isAlive() && this.godSparkChannelTicks % 6 == 0) {
                this.danmakuSpiralAngle += 0.38D;
                int style = (this.godSparkChannelTicks % 12 == 0)
                        ? CorruptOrbEntity.STYLE_GOLDEN_STAR
                        : CorruptOrbEntity.STYLE_IRIDESCENT_GUF;
                spawnTiltedDanmakuRing(sl, sparkTarget, this.position().add(0, 2.0, 0), 8,
                        this.danmakuSpiralAngle, 0.88D, style, 0.022D, 0.82f, 5.5f, 68);
            }
            if (this.godSparkChannelTicks == 0) {
                this.entityData.set(GOD_SPARK_ACTIVE, false);
            }
            return;
        }

        // 8. Combat AI: Aerial Hovering, Strafe, Continuous Wing Danmaku, Teleportation & Skill Execution
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || (target instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            // Peaceful hover idle when no target
            this.setDeltaMovement(this.getDeltaMovement().scale(0.85D).add(0, 0.02D * Math.sin(this.tickCount * 0.1D), 0));
            return;
        }

        faceEntity(target);
        updateAerialMovement(sl, target);
        tickAmbientWingDanmaku(sl, target);

        // Priority 0: Execution Combo AI! When Divine Lightning stuns a player, IGNORE cooldown and IMMEDIATELY chain Longinus or Angel Beam!
        if (this.executionComboTarget != null) {
            LivingEntity stunned = this.executionComboTarget;
            this.executionComboTarget = null;
            if (stunned.isAlive() && this.distanceToSqr(stunned) <= 96.0D * 96.0D) {
                if (this.random.nextBoolean()) {
                    castLonginus(sl, stunned, this.getPhase() >= 3 ? 2 : 1);
                } else {
                    castAngelBeam(sl, stunned, this.getPhase() >= 3 ? 3 : 2);
                }
                this.attackCooldown = scaleCooldown(18);
                return;
            }
        }

        // Phase 3 periodic Grand Ultimate: "ガフの扉・大審判 (Great Judgment of the Doors of Guf)"
        if (this.getPhase() >= 3) {
            if (this.grandJudgmentCooldown > 0) {
                this.grandJudgmentCooldown--;
            } else if (this.attackCooldown <= 8) {
                castGrandJudgment(sl, target);
                this.grandJudgmentCooldown = 210;
                this.attackCooldown = 62;
                return;
            }
        }

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
            return;
        }

        chooseAndCastSkill(sl, target);
    }

    private void enterPhase(int newPhase, ServerLevel sl) {
        this.entityData.set(PHASE, newPhase);
        this.phaseInvulnTicks = 60; // 3.0s invulnerability
        this.entityData.set(PHASE_INVULNERABLE, true);
        this.entityData.set(GOD_SPARK_ACTIVE, false);
        this.godSparkChannelTicks = 0;
        this.scheduledActions.clear();
        this.executionComboTarget = null;
        this.skyPulseIntensity = 1.0f;

        this.triggerAnim("action", "phase_change");
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 3.5f, 1.25f);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.5f, 0.9f);
        sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 2.0, getZ(), 4, 0.5, 0.5, 0.5, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 90, 4.5, 3.5, 4.5, 0.25);

        // Radial knockback & golden shockwave
        AABB shockBox = this.getBoundingBox().inflate(18.0D);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, shockBox, ent -> ent != this && ent.isAlive())) {
            Vec3 push = e.position().subtract(this.position());
            Vec3 norm = push.lengthSqr() > 1e-4 ? push.normalize() : new Vec3(1, 0.3, 0);
            e.setDeltaMovement(norm.x * 1.8D, 0.65D, norm.z * 1.8D);
            e.hurtMarked = true;
            e.hurt(sl.damageSources().indirectMagic(this, this), 10.0f);
        }

        String langKey = newPhase == 2 ? "message.sephira_boss.phase2" : "message.sephira_boss.phase3";
        for (ServerPlayer p : List.copyOf(sl.players())) {
            if (p.distanceToSqr(this) <= 128.0D * 128.0D) {
                p.sendSystemMessage(Component.translatable(langKey).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    private void updateBossBar(ServerLevel sl) {
        this.bossEvent.setProgress(Mth.clamp(this.getHealth() / Math.max(1.0f, this.getMaxHealth()), 0.0f, 1.0f));
        String phaseKey = switch (this.getPhase()) {
            case 2 -> "bossbar.sephira_boss.phase2";
            case 3 -> "bossbar.sephira_boss.phase3";
            default -> "bossbar.sephira_boss.phase1";
        };
        this.bossEvent.setName(Component.translatable(phaseKey));

        // Add/remove players within 96 blocks radius
        double maxDistSq = 96.0D * 96.0D;
        for (ServerPlayer player : List.copyOf(sl.players())) {
            if (player.distanceToSqr(this) <= maxDistSq) {
                this.bossEvent.addPlayer(player);
            } else {
                this.bossEvent.removePlayer(player);
            }
        }
    }

    private void broadcastSkyState(ServerLevel sl, boolean active) {
        for (ServerPlayer player : List.copyOf(sl.players())) {
            double dSq = player.distanceToSqr(this);
            if (active && dSq <= 128.0D * 128.0D) {
                ModNetwork.sendToPlayer(player, new SephiraSkySyncPacket(true, this.getPhase(), getX(), getY(), getZ(), this.skyPulseIntensity));
            } else if (dSq <= 192.0D * 192.0D) {
                ModNetwork.sendToPlayer(player, new SephiraSkySyncPacket(false, this.getPhase(), getX(), getY(), getZ(), 0.0f));
            }
        }
    }

    private void faceEntity(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0f;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private void updateAerialMovement(ServerLevel sl, LivingEntity target) {
        if (this.tickCount % 55 == 0) {
            this.strafeDir = -this.strafeDir;
        }
        Vec3 toTarget = target.position().subtract(this.position());
        double horizDist = Math.hypot(toTarget.x, toTarget.z);
        double desiredY = target.getY() + 5.8D + Math.sin(this.tickCount * 0.11D) * 1.8D;
        double vy = Mth.clamp((desiredY - this.getY()) * 0.12D, -0.45D, 0.52D);

        Vec3 horizDir = horizDist > 0.1D ? new Vec3(toTarget.x / horizDist, 0, toTarget.z / horizDist) : new Vec3(1, 0, 0);
        Vec3 strafe = new Vec3(-horizDir.z * strafeDir, 0, horizDir.x * strafeDir);

        double approach = 0.0D;
        if (horizDist > 20.0D) approach = 0.44D;
        else if (horizDist < 9.5D) approach = -0.30D;

        Vec3 desiredVel = horizDir.scale(approach).add(strafe.scale(0.36D)).add(0, vy, 0);
        this.setDeltaMovement(this.getDeltaMovement().scale(0.70D).add(desiredVel.scale(0.30D)));

        // Tactical Celestial Teleportation (leaves a blooming 12-way golden danmaku ring!)
        if (this.teleportCooldown > 0) {
            this.teleportCooldown--;
        } else if (horizDist > 34.0D || horizDist < 5.0D) {
            Vec3 oldOrigin = this.position().add(0, 1.8, 0);
            spawnTiltedDanmakuRing(sl, target, oldOrigin, 12, this.danmakuSpiralAngle, 0.78D,
                    CorruptOrbEntity.STYLE_GOLDEN_STAR, 0.018D, 0.85f, 6.0f, 72);

            double ang = this.random.nextDouble() * Math.PI * 2.0D;
            double r = 13.0D + this.random.nextDouble() * 7.0D;
            double tx = target.getX() + Math.cos(ang) * r;
            double tz = target.getZ() + Math.sin(ang) * r;
            double ty = Math.max(target.getY() + 5.5D, findGroundY(sl, tx, tz, target.getY()) + 6.0D);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 28, 0.9, 1.5, 0.9, 0.12);
            this.teleportTo(tx, ty, tz);
            sl.playSound(null, tx, ty, tz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.6f, 1.55f);
            sl.sendParticles(ParticleTypes.END_ROD, tx, ty + 1.5, tz, 28, 0.9, 1.5, 0.9, 0.12);
            this.teleportCooldown = this.getPhase() >= 3 ? 65 : 95;
        }
    }

    /**
     * Continuous wing danmaku weaver: keeps a rhythmic Touhou-style bullet curtain flowing
     * between major skills so the arena never feels empty!
     */
    private void tickAmbientWingDanmaku(ServerLevel sl, LivingEntity target) {
        int phase = this.getPhase();
        int interval = phase >= 3 ? 10 : (phase == 2 ? 14 : 20);
        this.ambientDanmakuTicks++;
        if (this.ambientDanmakuTicks < interval) return;
        this.ambientDanmakuTicks = 0;

        this.danmakuSpiralAngle += (phase >= 3 ? 0.34D : 0.28D) * this.strafeDir;
        Vec3 origin = this.position().add(0, 2.0, 0);
        int count = phase >= 3 ? 12 : (phase == 2 ? 10 : 8);
        int style = (this.tickCount / interval) % 2 == 0
                ? CorruptOrbEntity.STYLE_GOLDEN_STAR
                : (phase >= 3 ? CorruptOrbEntity.STYLE_IRIDESCENT_GUF : CorruptOrbEntity.STYLE_CRIMSON_FLARE);
        double curve = ((this.tickCount / interval) % 2 == 0 ? 1.0D : -1.0D) * (phase >= 3 ? 0.022D : 0.015D);
        double speed = phase >= 3 ? 0.88D : (phase == 2 ? 0.80D : 0.72D);

        spawnTiltedDanmakuRing(sl, target, origin, count, this.danmakuSpiralAngle, speed, style, curve, 0.82f, 5.5f, 70);
    }

    private int scaleCooldown(int baseTicks) {
        int phase = this.getPhase();
        if (phase >= 3) return Math.max(10, Math.round(baseTicks * 0.62f));
        if (phase == 2) return Math.max(14, Math.round(baseTicks * 0.82f));
        return baseTicks;
    }

    private void chooseAndCastSkill(ServerLevel sl, LivingEntity target) {
        int phase = this.getPhase();
        int roll = this.random.nextInt(100);

        if (phase == 1) {
            // Phase 1: High-tempo danmaku opening (Seraphim Danmaku + Corrupt Anthem ~50% weight!)
            if (roll < 28) {
                castSeraphimDanmaku(sl, target);
                this.attackCooldown = scaleCooldown(26);
            } else if (roll < 52) {
                castCorruptAnthem(sl, target);
                this.attackCooldown = scaleCooldown(28);
            } else if (roll < 74) {
                castAngelBeam(sl, target, 1);
                this.attackCooldown = scaleCooldown(26);
            } else if (roll < 92) {
                castLonginus(sl, target, 1);
                this.attackCooldown = scaleCooldown(30);
            } else {
                castSoulBrand(sl, target);
                this.attackCooldown = scaleCooldown(32);
            }
        } else if (phase == 2) {
            // Phase 2: Relentless bullet-hell rhythm + Divine Lightning combo + 2-shot beams + Sun Strike
            if (roll < 26) {
                castSeraphimDanmaku(sl, target);
                this.attackCooldown = scaleCooldown(24);
            } else if (roll < 44) {
                castCorruptAnthem(sl, target);
                this.attackCooldown = scaleCooldown(26);
            } else if (roll < 58) {
                castDivineLightning(sl, target);
                this.attackCooldown = scaleCooldown(26);
            } else if (roll < 72) {
                castSunStrike(sl, target);
                this.attackCooldown = scaleCooldown(30);
            } else if (roll < 84) {
                castAngelBeam(sl, target, 2);
                this.attackCooldown = scaleCooldown(24);
            } else if (roll < 93) {
                castLonginus(sl, target, 2);
                this.attackCooldown = scaleCooldown(26);
            } else {
                castSoulBrand(sl, target);
                this.attackCooldown = scaleCooldown(26);
            }
        } else {
            // Phase 3: Lunatic bullet-hell tempo — 4-shot beams, 3-wave Longinus, God Spark + star curtains!
            if (roll < 24) {
                castSeraphimDanmaku(sl, target);
                this.attackCooldown = scaleCooldown(22);
            } else if (roll < 42) {
                castCorruptAnthem(sl, target);
                this.attackCooldown = scaleCooldown(24);
            } else if (roll < 58) {
                castGodSpark(sl, target);
                this.attackCooldown = scaleCooldown(40);
            } else if (roll < 70) {
                castAngelBeam(sl, target, 4);
                this.attackCooldown = scaleCooldown(28);
            } else if (roll < 81) {
                castDivineLightning(sl, target);
                this.attackCooldown = scaleCooldown(24);
            } else if (roll < 90) {
                castLonginus(sl, target, 3);
                this.attackCooldown = scaleCooldown(28);
            } else if (roll < 96) {
                castSunStrike(sl, target);
                this.attackCooldown = scaleCooldown(28);
            } else {
                castSoulBrand(sl, target);
                this.attackCooldown = scaleCooldown(22);
            }
        }
    }

    // --- Dedicated Bullet-Hell Skill: 熾天使の輪舞・六翼弾幕 (3 Rotating Touhou Spellcard Patterns) ---
    private void castSeraphimDanmaku(ServerLevel sl, LivingEntity target) {
        this.triggerAnim("action", "magic_cast");
        this.skyPulseIntensity = Math.max(this.skyPulseIntensity, 0.72f);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2.8f, 1.45f);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.8f, 1.25f);

        int phase = this.getPhase();
        int pattern = this.danmakuPatternIndex++ % 3;

        if (pattern == 0) {
            // Pattern A: Double Counter-Rotating Golden & Iridescent Spiral Rose (5 rapid bursts!)
            int waves = phase >= 3 ? 6 : (phase == 2 ? 5 : 4);
            int perWave = phase >= 3 ? 16 : (phase == 2 ? 12 : 10);
            for (int w = 0; w < waves; w++) {
                int waveIdx = w;
                schedule(2 + w * 4, () -> {
                    LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                    if (t == null || !t.isAlive()) return;
                    Vec3 origin = this.position().add(0, 2.0, 0);
                    double baseAng = this.danmakuSpiralAngle + waveIdx * 0.24D;
                    int style = (waveIdx % 2 == 0)
                            ? CorruptOrbEntity.STYLE_GOLDEN_STAR
                            : (phase >= 3 ? CorruptOrbEntity.STYLE_IRIDESCENT_GUF : CorruptOrbEntity.STYLE_CRIMSON_FLARE);
                    double curve = (waveIdx % 2 == 0 ? 0.026D : -0.026D);
                    double speed = 0.78D + waveIdx * 0.04D;
                    spawnTiltedDanmakuRing(sl, t, origin, perWave, baseAng, speed, style, curve, 0.86f, 6.0f, 75);
                    if (waveIdx % 2 == 1) {
                        spawnAimedFan(sl, t, origin, phase >= 3 ? 7 : 5, 52.0D, 0.96D,
                                CorruptOrbEntity.STYLE_IRIDESCENT_GUF, false, 0.84f, 6.0f, 68);
                    }
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.HOSTILE, 1.2f, 1.2f + waveIdx * 0.1f);
                });
            }
        } else if (pattern == 1) {
            // Pattern B: Alternating Odd/Even Aimed Cross-Fans (Horizontal + Vertical Lattice!) + Homing Finisher
            int waves = phase >= 3 ? 5 : 4;
            for (int w = 0; w < waves; w++) {
                int waveIdx = w;
                schedule(2 + w * 4, () -> {
                    LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                    if (t == null || !t.isAlive()) return;
                    Vec3 origin = this.getEyePosition().add(0, -0.25, 0);
                    boolean even = (waveIdx % 2 == 1);
                    int fanCount = (phase >= 3 ? 9 : (phase == 2 ? 7 : 5)) + (even ? 1 : 0);
                    int style = even ? CorruptOrbEntity.STYLE_CRIMSON_FLARE : CorruptOrbEntity.STYLE_GOLDEN_STAR;
                    double speed = 0.86D + waveIdx * 0.05D;
                    spawnAimedFan(sl, t, origin, fanCount, 68.0D, speed, style, false, 0.88f, 6.0f, 72);
                    // Add vertical cross-bar fan so flying players must weave in 3D!
                    spawnAimedFan(sl, t, origin, phase >= 3 ? 7 : 5, 52.0D, speed * 0.94D,
                            CorruptOrbEntity.STYLE_IRIDESCENT_GUF, true, 0.82f, 6.0f, 70);
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.HOSTILE, 1.1f, 0.75f + waveIdx * 0.15f);
                });
            }
        } else {
            // Pattern C: 3-Layer 3D Spherical Halo Supernova (Golden -> Crimson -> Prismatic)
            int[] styles = {
                    CorruptOrbEntity.STYLE_GOLDEN_STAR,
                    CorruptOrbEntity.STYLE_CRIMSON_FLARE,
                    CorruptOrbEntity.STYLE_IRIDESCENT_GUF
            };
            int rings = phase >= 3 ? 3 : 2;
            for (int w = 0; w < rings; w++) {
                int waveIdx = w;
                schedule(2 + w * 6, () -> {
                    LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                    if (t == null || !t.isAlive()) return;
                    Vec3 origin = this.position().add(0, 2.0, 0);
                    double speed = 0.74D + waveIdx * 0.09D;
                    int eqCount = phase >= 3 ? 16 : (phase == 2 ? 14 : 12);
                    int sideCount = phase >= 3 ? 10 : 8;
                    spawnSphericalHaloBurst(sl, t, origin, eqCount, sideCount, speed, styles[waveIdx % styles.length],
                            this.danmakuSpiralAngle + waveIdx * 0.35D, 0.86f, 6.0f, 76);
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.5f, 1.3f + waveIdx * 0.2f);
                });
            }
        }
    }

    // --- Skill ①: 天使光線（十字架爆発）＋黄金リング弾幕 ---
    private void castAngelBeam(ServerLevel sl, LivingEntity target, int shots) {
        this.triggerAnim("action", "angel_beam");
        this.skyPulseIntensity = 0.65f;
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.2f, 1.45f);

        for (int i = 0; i < shots; i++) {
            int shotIdx = i;
            int delay = 4 + i * 6;
            schedule(delay, () -> {
                LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                if (t == null || !t.isAlive()) return;
                Vec3 start = this.getEyePosition().add(0, -0.35, 0);
                Vec3 aim = t.getBoundingBox().getCenter();
                AngelBeamEntity beam = new AngelBeamEntity(sl, this, start, aim);
                sl.addFreshEntity(beam);
                // Accompany each Angel Beam with a crisp golden radial danmaku burst!
                spawnTiltedDanmakuRing(sl, t, start, this.getPhase() >= 3 ? 12 : 8,
                        this.danmakuSpiralAngle + shotIdx * 0.4D, 0.84D,
                        CorruptOrbEntity.STYLE_GOLDEN_STAR, (shotIdx % 2 == 0 ? 0.016D : -0.016D), 0.82f, 5.5f, 68);
            });
        }
    }

    // --- Skill ②: 聖槍ロンギヌス（半径10ブロック地面突き出し）＋紅蓮扇弾幕 ---
    private void castLonginus(ServerLevel sl, LivingEntity target, int waves) {
        this.triggerAnim("action", "longinus");
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.HOSTILE, 2.4f, 0.75f);

        for (int w = 0; w < waves; w++) {
            int delay = 4 + w * 10;
            int waveIdx = w;
            schedule(delay, () -> {
                LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                Vec3 center = (t != null && t.isAlive()) ? t.position() : this.position();
                int spearCount = (this.getPhase() >= 3 ? 16 : 13) + waveIdx * 2;
                spawnLonginusField(sl, center, 10.5D, spearCount, false);
                if (t != null && t.isAlive()) {
                    spawnAimedFan(sl, t, this.getEyePosition(), this.getPhase() >= 3 ? 9 : 7, 62.0D, 0.88D,
                            CorruptOrbEntity.STYLE_CRIMSON_FLARE, false, 0.84f, 6.0f, 68);
                }
            });
        }
    }

    public void spawnLonginusField(ServerLevel sl, Vec3 center, double radius, int count, boolean applyVuln) {
        // Always place 1 directly beneath target center + rings/scatter across radius 10!
        double gy0 = findGroundY(sl, center.x, center.z, center.y);
        sl.addFreshEntity(new LonginusSpearEntity(sl, this, center.x, gy0, center.z, applyVuln));
        for (int i = 1; i < count; i++) {
            double ang = (Math.PI * 2.0D * i) / (count - 1) + this.random.nextDouble() * 0.45D;
            double r = 2.0D + this.random.nextDouble() * (radius - 2.0D);
            double sx = center.x + Math.cos(ang) * r;
            double sz = center.z + Math.sin(ang) * r;
            double sy = findGroundY(sl, sx, sz, center.y);
            sl.addFreshEntity(new LonginusSpearEntity(sl, this, sx, sy, sz, applyVuln));
        }
    }

    // --- Skill ③: 極太落雷（神罰の雷：スタン2.5秒＋天罰10秒）＋虹色リング弾幕 ---
    private void castDivineLightning(ServerLevel sl, LivingEntity target) {
        this.triggerAnim("action", "lightning");
        this.skyPulseIntensity = 1.0f;
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 2.0f, 1.35f);

        int bolts = this.getPhase() >= 3 ? 3 : 2;
        for (int b = 0; b < bolts; b++) {
            int boltIdx = b;
            schedule(5 + b * 8, () -> {
                LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                if (t == null || !t.isAlive()) return;
                double leadX = t.getX() + t.getDeltaMovement().x * (boltIdx * 4.5D);
                double leadZ = t.getZ() + t.getDeltaMovement().z * (boltIdx * 4.5D);
                double gy = findGroundY(sl, leadX, leadZ, t.getY());
                sl.addFreshEntity(new DivineLightningEntity(sl, this, leadX, gy, leadZ));
                if (boltIdx == 0) {
                    spawnTiltedDanmakuRing(sl, t, this.position().add(0, 2.0, 0), 10,
                            this.danmakuSpiralAngle, 0.85D, CorruptOrbEntity.STYLE_IRIDESCENT_GUF, 0.02D, 0.84f, 5.5f, 68);
                }
            });
        }
    }

    // --- Skill ④: 腐敗の聖歌（6翼からの超高密度・多層弾幕＋毒V＆ウィザーV追尾弾）---
    private void castCorruptAnthem(ServerLevel sl, LivingEntity target) {
        this.triggerAnim("action", "magic_cast");
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.2f, 0.90f);

        int phase = this.getPhase();
        int spiralWaves = phase >= 3 ? 4 : (phase == 2 ? 3 : 2);
        int spiralCount = phase >= 3 ? 16 : (phase == 2 ? 12 : 10);

        // Layer 1: Rapid overlapping spiral curtains from her 6 wings
        for (int w = 0; w < spiralWaves; w++) {
            int waveIdx = w;
            schedule(2 + w * 4, () -> {
                LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                if (t == null || !t.isAlive()) return;
                Vec3 origin = this.position().add(0, 2.0, 0);
                int style = (waveIdx % 2 == 0) ? CorruptOrbEntity.STYLE_GOLDEN_STAR : CorruptOrbEntity.STYLE_CRIMSON_FLARE;
                double curve = (waveIdx % 2 == 0 ? 0.024D : -0.024D);
                spawnTiltedDanmakuRing(sl, t, origin, spiralCount, this.danmakuSpiralAngle + waveIdx * 0.31D,
                        0.76D + waveIdx * 0.05D, style, curve, 0.84f, 6.0f, 74);
            });
        }

        // Layer 2: Aimed prismatic fan forcing lateral evasion
        schedule(6, () -> {
            LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
            if (t == null || !t.isAlive()) return;
            spawnAimedFan(sl, t, this.getEyePosition(), phase >= 3 ? 9 : (phase == 2 ? 7 : 5),
                    64.0D, 0.94D, CorruptOrbEntity.STYLE_IRIDESCENT_GUF, false, 0.84f, 6.0f, 68);
        });

        // Layer 3: Signature 6-wing blooming Homing Corruption Orbs (Poison V + Wither V 15s!)
        int homingCount = phase >= 3 ? 14 : (phase == 2 ? 10 : 8);
        for (int i = 0; i < homingCount; i++) {
            int idx = i;
            schedule(4 + (i % 7) * 2, () -> {
                LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
                double ang = (Math.PI * 2.0D * idx) / homingCount + this.danmakuSpiralAngle;
                double wingX = Math.cos(ang) * 3.6D;
                double wingY = 1.5D + (idx % 3) * 0.70D;
                double wingZ = Math.sin(ang) * 3.6D;
                Vec3 start = this.position().add(wingX, wingY, wingZ);
                // Bloom cleanly outward for 10 ticks before curving in!
                Vec3 initVel = new Vec3(Math.cos(ang) * 0.62D, 0.24D - (idx % 3) * 0.08D, Math.sin(ang) * 0.62D);
                sl.addFreshEntity(new CorruptOrbEntity(
                        sl, this, t, start, initVel,
                        CorruptOrbEntity.STYLE_CORRUPT_HOMING, 0.96f, 6.0f,
                        0.15D, 10, 1.02D, 0.0D, 100, true
                ));
            });
        }
    }

    // --- Skill ⑤: 魂の刻印（魔法脆弱 5倍×レベル 衝撃波＋二重物理弾幕リング）---
    private void castSoulBrand(ServerLevel sl, LivingEntity target) {
        this.triggerAnim("action", "magic_cast");
        this.skyPulseIntensity = 0.95f;
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 3.5f, 0.70f);

        schedule(10, () -> {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.2f, 1.45f);
            for (int r = 4; r <= 28; r += 6) {
                for (int k = 0; k < 24; k++) {
                    double a = (Math.PI * 2.0D * k) / 24.0D;
                    sl.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + 1.5, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0.02);
                }
            }
            AABB waveBox = this.getBoundingBox().inflate(30.0D);
            List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, waveBox, e -> e != this && e.isAlive());
            for (LivingEntity v : victims) {
                v.hurt(sl.damageSources().indirectMagic(this, this), 8.0f);
                // 36 seconds (720 ticks, 3x duration), increments amplifier +1 up to Lv5 (25x)!
                SephiraCombatEvents.applyMagicVulnerabilityStack(v, 720);
            }
            // Accompany Soul Brand with a dazzling expanding 18/24-way danmaku shockwave!
            LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
            if (t != null && t.isAlive()) {
                int count = this.getPhase() >= 3 ? 24 : 18;
                Vec3 origin = this.position().add(0, 1.9, 0);
                spawnTiltedDanmakuRing(sl, t, origin, count, this.danmakuSpiralAngle, 0.88D,
                        CorruptOrbEntity.STYLE_CRIMSON_FLARE, 0.015D, 0.90f, 6.0f, 72);
                schedule(5, () -> {
                    LivingEntity t2 = this.getTarget() != null ? this.getTarget() : t;
                    if (t2 != null && t2.isAlive()) {
                        spawnTiltedDanmakuRing(sl, t2, this.position().add(0, 1.9, 0), count,
                                this.danmakuSpiralAngle + Math.PI / count, 0.78D,
                                CorruptOrbEntity.STYLE_GOLDEN_STAR, -0.015D, 0.86f, 6.0f, 72);
                    }
                });
            }
        });
    }

    // --- Skill ⑥: サンストライク（20〜28本の巨大光柱＋黄金星弾バースト）---
    private void castSunStrike(ServerLevel sl, LivingEntity target) {
        this.triggerAnim("action", "sun_strike");
        this.skyPulseIntensity = 0.9f;
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.8f, 1.6f);

        schedule(6, () -> {
            LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
            Vec3 center = (t != null && t.isAlive()) ? t.position() : this.position();
            int pillars = this.getPhase() >= 3 ? 28 : 20;
            for (int i = 0; i < pillars; i++) {
                double sx, sz;
                if (i == 0) {
                    sx = center.x;
                    sz = center.z;
                } else {
                    // Spiral galaxy distribution for dramatic bullet-hell pillar choreography!
                    double ang = i * 0.72D + this.danmakuSpiralAngle;
                    double dist = 2.6D + (i / (double) pillars) * 20.0D;
                    sx = center.x + Math.cos(ang) * dist;
                    sz = center.z + Math.sin(ang) * dist;
                }
                double sy = findGroundY(sl, sx, sz, center.y);
                int staggerTelegraph = 12 + (i % 6) * 2;
                sl.addFreshEntity(new SunStrikeEntity(sl, this, sx, sy, sz, staggerTelegraph));
            }
            if (t != null && t.isAlive()) {
                spawnTiltedDanmakuRing(sl, t, this.position().add(0, 2.0, 0), 14, this.danmakuSpiralAngle,
                        0.82D, CorruptOrbEntity.STYLE_GOLDEN_STAR, 0.02D, 0.86f, 6.0f, 70);
            }
        });
    }

    // --- Skill ⑦: ゴッドスパーク（黄金のマスタースパーク連続照射＋星弾幕シャワー）---
    private void castGodSpark(ServerLevel sl, LivingEntity target) {
        this.entityData.set(GOD_SPARK_ACTIVE, true);
        this.godSparkChannelTicks = GodSparkEntity.TOTAL_LIFE_TICKS;
        this.skyPulseIntensity = 1.0f;

        for (ServerPlayer p : List.copyOf(sl.players())) {
            if (p.distanceToSqr(this) <= 96.0D * 96.0D) {
                p.sendSystemMessage(Component.translatable("message.sephira_boss.god_spark").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            }
        }
        sl.addFreshEntity(new GodSparkEntity(sl, this, target));
    }

    // --- Phase 3 Grand Ultimate: ガフの扉・大審判（高速4連波＋全方位弾幕嵐）---
    private void castGrandJudgment(ServerLevel sl, LivingEntity target) {
        this.skyPulseIntensity = 1.0f;
        for (ServerPlayer p : List.copyOf(sl.players())) {
            if (p.distanceToSqr(this) <= 128.0D * 128.0D) {
                p.sendSystemMessage(Component.translatable("message.sephira_boss.grand_judgment").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
        // Wave 1: Divine Lightning + immediate Seraphim Danmaku spiral storm!
        castDivineLightning(sl, target);
        castSeraphimDanmaku(sl, target);
        // Wave 2: Rapid Longinus Field + Crimson Fan
        schedule(18, () -> {
            LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
            if (t != null && t.isAlive()) castLonginus(sl, t, 2);
        });
        // Wave 3: 4-Shot Cross Explosion Angel Beams + Golden Rings
        schedule(38, () -> {
            LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
            if (t != null && t.isAlive()) castAngelBeam(sl, t, 4);
        });
        // Wave 4: God Spark Master Spark Finale (with continuous star danmaku!)
        schedule(64, () -> {
            LivingEntity t = this.getTarget() != null ? this.getTarget() : target;
            if (t != null && t.isAlive()) castGodSpark(sl, t);
        });
    }

    // --- 3D Touhou Danmaku Geometry Generators ---

    /**
     * Spawns a radial danmaku ring whose emission cone is tilted toward the target's altitude,
     * so bullets sweep right through the player's height in 3D Minecraft space!
     */
    private void spawnTiltedDanmakuRing(
            ServerLevel sl, LivingEntity target, Vec3 origin,
            int count, double angleOffset, double speed,
            int style, double curveRad, float scale, float damage, int maxLife
    ) {
        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(origin);
        double horiz = Math.max(4.0D, Math.hypot(toTarget.x, toTarget.z));
        double vyRatio = Mth.clamp(toTarget.y / Math.hypot(horiz, toTarget.y), -0.48D, 0.35D);
        double horizScale = Math.sqrt(Math.max(0.05D, 1.0D - vyRatio * vyRatio));

        for (int i = 0; i < count; i++) {
            double ang = angleOffset + (Math.PI * 2.0D * i) / count;
            Vec3 vel = new Vec3(
                    Math.cos(ang) * horizScale * speed,
                    vyRatio * speed,
                    Math.sin(ang) * horizScale * speed
            );
            Vec3 pos = origin.add(Math.cos(ang) * 1.4D, 0.0D, Math.sin(ang) * 1.4D);
            sl.addFreshEntity(new CorruptOrbEntity(
                    sl, this, target, pos, vel,
                    style, scale, damage, 0.0D, 0, speed, curveRad, maxLife, false
            ));
        }
    }

    /**
     * Spawns a crisp aimed horizontal or vertical fan curtain directly targeting the player.
     */
    private void spawnAimedFan(
            ServerLevel sl, LivingEntity target, Vec3 origin,
            int count, double totalSpreadDeg, double speed,
            int style, boolean verticalFan, float scale, float damage, int maxLife
    ) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        if (aim.lengthSqr() < 1e-4) aim = new Vec3(0, 0, 1);
        Vec3 fwd = aim.normalize();
        Vec3 worldUp = new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(worldUp);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(fwd).normalize();

        Vec3 spreadAxis = verticalFan ? up : right;
        double spreadRad = Math.toRadians(totalSpreadDeg);

        for (int i = 0; i < count; i++) {
            double frac = count <= 1 ? 0.0D : ((double) i / (count - 1)) - 0.5D;
            double a = frac * spreadRad;
            Vec3 dir = fwd.scale(Math.cos(a)).add(spreadAxis.scale(Math.sin(a))).normalize();
            Vec3 pos = origin.add(dir.scale(1.3D));
            sl.addFreshEntity(new CorruptOrbEntity(
                    sl, this, target, pos, dir.scale(speed),
                    style, scale, damage, 0.0D, 0, speed, 0.0D, maxLife, false
            ));
        }
    }

    /**
     * Spawns a 3-ring 3D spherical halo shell centered around the boss-to-target axis.
     */
    private void spawnSphericalHaloBurst(
            ServerLevel sl, LivingEntity target, Vec3 origin,
            int eqCount, int sideCount, double speed,
            int style, double angleOffset, float scale, float damage, int maxLife
    ) {
        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(origin);
        double horiz = Math.max(4.0D, Math.hypot(toTarget.x, toTarget.z));
        double basePitch = Math.atan2(toTarget.y, horiz);
        double[] pitches = {basePitch - 0.34D, basePitch, basePitch + 0.34D};
        int[] counts = {sideCount, eqCount, sideCount};

        for (int r = 0; r < 3; r++) {
            double p = Mth.clamp(pitches[r], -1.15D, 1.15D);
            double cp = Math.cos(p);
            double sp = Math.sin(p);
            int cnt = counts[r];
            double off = angleOffset + r * 0.25D;
            for (int i = 0; i < cnt; i++) {
                double ang = off + (Math.PI * 2.0D * i) / cnt;
                Vec3 dir = new Vec3(Math.cos(ang) * cp, sp, Math.sin(ang) * cp);
                sl.addFreshEntity(new CorruptOrbEntity(
                        sl, this, target, origin.add(dir.scale(1.5D)), dir.scale(speed),
                        style, scale, damage, 0.0D, 0, speed, 0.0D, maxLife, false
                ));
            }
        }
    }

    private double findGroundY(ServerLevel sl, double x, double z, double fallbackY) {
        BlockPos start = BlockPos.containing(x, Math.min(sl.getMaxBuildHeight() - 2, fallbackY + 4), z);
        for (int dy = 0; dy <= 32; dy++) {
            BlockPos check = start.below(dy);
            if (!sl.getBlockState(check).isAir() && sl.getBlockState(check.above()).isAir()) {
                return check.getY() + 1.0D;
            }
        }
        int hm = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return Math.abs(hm - fallbackY) <= 32 ? hm : fallbackY;
    }

    @Override
    protected void tickDeath() {
        this.customDeathTicks++;
        if (!this.level().isClientSide) {
            this.entityData.set(DYING_STATE, true);
            this.entityData.set(GOD_SPARK_ACTIVE, false);
            this.setDeltaMovement(0, 0.04D, 0);

            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 14, 2.0, 2.2, 2.0, 0.08);
                if (this.customDeathTicks == 1) {
                    this.scheduledActions.clear();
                    this.executionComboTarget = null;
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.5f, 0.8f);
                    for (ServerPlayer p : List.copyOf(sl.players())) {
                        if (p.distanceToSqr(this) <= 128.0D * 128.0D) {
                            p.sendSystemMessage(Component.translatable("message.sephira_boss.defeated").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                        }
                    }
                }
                if (this.customDeathTicks >= 60) {
                    broadcastSkyState(sl, false);
                    this.bossEvent.removeAllPlayers();
                    dropBossRewards(sl);
                    sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 2.0, getZ(), 3, 0.3, 0.3, 0.3, 0.0);
                    sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0, getZ(), 120, 3.0, 3.0, 3.0, 0.25);
                    this.remove(RemovalReason.KILLED);
                }
            }
        }
    }

    private void dropBossRewards(ServerLevel sl) {
        this.spawnAtLocation(new ItemStack(ModItems.LANCE_OF_LONGINUS.get(), 1));
        this.spawnAtLocation(new ItemStack(ModItems.SEPHIRA_HALO.get(), 1));
        this.spawnAtLocation(new ItemStack(ModItems.SEPHIRA_WINGS.get(), 1));
        this.spawnAtLocation(new ItemStack(ModItems.GUF_FRAGMENT.get(), 6 + this.random.nextInt(5)));
    }

    @Override
    public void remove(RemovalReason reason) {
        this.scheduledActions.clear();
        this.executionComboTarget = null;
        if (this.level() instanceof ServerLevel sl) {
            broadcastSkyState(sl, false);
            this.bossEvent.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SephiraPhase", this.getPhase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SephiraPhase")) {
            this.entityData.set(PHASE, Mth.clamp(tag.getInt("SephiraPhase"), 1, 3));
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    // --- GeckoLib 4 Animation Controllers (All 10 Spec Section 8 Animations!) ---
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (this.entityData.get(DYING_STATE) || this.isDeadOrDying()) {
                return state.setAndContinue(ANIM_DEATH);
            }
            if (this.isGodSparkActive()) {
                return state.setAndContinue(ANIM_GOD_SPARK);
            }
            if (this.getDeltaMovement().horizontalDistanceSqr() > 0.025D) {
                return state.setAndContinue(ANIM_MOVE);
            }
            return state.setAndContinue(ANIM_IDLE);
        }));

        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("angel_beam", ANIM_ANGEL_BEAM)
                .triggerableAnim("longinus", ANIM_LONGINUS)
                .triggerableAnim("lightning", ANIM_LIGHTNING)
                .triggerableAnim("magic_cast", ANIM_MAGIC_CAST)
                .triggerableAnim("sun_strike", ANIM_SUN_STRIKE)
                .triggerableAnim("phase_change", ANIM_PHASE_CHANGE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
