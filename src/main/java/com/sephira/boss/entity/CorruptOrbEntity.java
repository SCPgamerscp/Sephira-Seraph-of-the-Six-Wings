package com.sephira.boss.entity;

import com.sephira.boss.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * ④ 腐敗の聖歌 & 熾天使弾幕 (Corrupt Anthem / Seraphim Danmaku Bullet)
 *
 * Supports 4 visual & behavioral danmaku styles so Sephira can weave dense, crisp
 * Touhou-style bullet-hell curtains alongside her signature Poison V + Wither V homing orbs:
 *  - STYLE_CORRUPT_HOMING (0): Purple-Gold homing orb -> Poison V + Wither V (15s)
 *  - STYLE_GOLDEN_STAR    (1): Radiant Golden spiral/ring bullet -> crisp magic dmg
 *  - STYLE_CRIMSON_FLARE  (2): Fiery Crimson curved/fan bullet -> magic dmg + brief Wither II
 *  - STYLE_IRIDESCENT_GUF (3): Cyan-Magenta Doors-of-Guf prismatic bullet -> fast aimed/cross fan
 */
public class CorruptOrbEntity extends Entity {
    public static final int STYLE_CORRUPT_HOMING = 0;
    public static final int STYLE_GOLDEN_STAR = 1;
    public static final int STYLE_CRIMSON_FLARE = 2;
    public static final int STYLE_IRIDESCENT_GUF = 3;

    private static final EntityDataAccessor<Integer> STYLE =
            SynchedEntityData.defineId(CorruptOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(CorruptOrbEntity.class, EntityDataSerializers.FLOAT);

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private UUID targetUuid;
    @Nullable
    private LivingEntity cachedOwner;
    @Nullable
    private LivingEntity cachedTarget;

    private int life = 0;
    private int maxLife = 95;
    private int homingDelay = 6;
    private double homingStrength = 0.16D;
    private double maxSpeed = 0.98D;
    private double angularCurveRad = 0.0D; // horizontal spiral swirl per tick
    private float damage = 6.0f;
    private boolean inflictFullCorrupt = true;

    public CorruptOrbEntity(EntityType<? extends CorruptOrbEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * Classic homing Corrupt Anthem orb (Poison V + Wither V 15s).
     */
    public CorruptOrbEntity(Level level, LivingEntity owner, @Nullable LivingEntity target, Vec3 start, Vec3 initialVel) {
        this(level, owner, target, start, initialVel, STYLE_CORRUPT_HOMING, 1.0f, 6.0f, 0.17D, 8, 1.02D, 0.0D, 105, true);
    }

    /**
     * Full-featured danmaku constructor for spiral curtains, aimed fans, curved petals, and 3D halo bursts.
     */
    public CorruptOrbEntity(
            Level level,
            LivingEntity owner,
            @Nullable LivingEntity target,
            Vec3 start,
            Vec3 initialVel,
            int style,
            float scale,
            float damage,
            double homingStrength,
            int homingDelay,
            double maxSpeed,
            double angularCurveRad,
            int maxLife,
            boolean inflictFullCorrupt
    ) {
        this(ModEntities.CORRUPT_ORB.get(), level);
        this.ownerUuid = owner.getUUID();
        this.cachedOwner = owner;
        if (target != null) {
            this.targetUuid = target.getUUID();
            this.cachedTarget = target;
        }
        this.entityData.set(STYLE, style);
        this.entityData.set(SCALE, scale);
        this.damage = damage;
        this.homingStrength = homingStrength;
        this.homingDelay = homingDelay;
        this.maxSpeed = maxSpeed;
        this.angularCurveRad = angularCurveRad;
        this.maxLife = maxLife;
        this.inflictFullCorrupt = inflictFullCorrupt;
        this.setPos(start.x, start.y, start.z);
        this.setDeltaMovement(initialVel);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(STYLE, STYLE_CORRUPT_HOMING);
        this.entityData.define(SCALE, 1.0f);
    }

    public int getStyle() {
        return this.entityData.get(STYLE);
    }

    public float getVisualScale() {
        return this.entityData.get(SCALE);
    }

    @Nullable
    private LivingEntity getOwner() {
        if (this.cachedOwner != null && !this.cachedOwner.isRemoved()) return this.cachedOwner;
        if (this.ownerUuid != null && this.level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(this.ownerUuid);
            if (e instanceof LivingEntity le) {
                this.cachedOwner = le;
                return le;
            }
        }
        return null;
    }

    @Nullable
    private LivingEntity getTarget() {
        if (this.cachedTarget != null && this.cachedTarget.isAlive()) return this.cachedTarget;
        if (this.targetUuid != null && this.level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(this.targetUuid);
            if (e instanceof LivingEntity le && le.isAlive()) {
                this.cachedTarget = le;
                return le;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        this.life++;

        if (!this.level().isClientSide) {
            LivingEntity owner = getOwner();
            LivingEntity target = getTarget();
            Vec3 vel = this.getDeltaMovement();
            boolean velChanged = false;

            // Optional horizontal spiral swirl (classic Touhou curving danmaku!)
            if (Math.abs(this.angularCurveRad) > 1e-5) {
                double cos = Math.cos(this.angularCurveRad);
                double sin = Math.sin(this.angularCurveRad);
                double nx = vel.x * cos - vel.z * sin;
                double nz = vel.x * sin + vel.z * cos;
                vel = new Vec3(nx, vel.y, nz);
                velChanged = true;
            }

            // Optional delayed homing lock-on (blooms out first, then arcs toward target!)
            if (this.homingStrength > 0.0D && target != null && this.life >= this.homingDelay && this.life < this.maxLife - 15) {
                Vec3 toTarget = target.getBoundingBox().getCenter().subtract(this.position());
                if (toTarget.lengthSqr() > 1e-4) {
                    Vec3 desired = toTarget.normalize().scale(this.maxSpeed);
                    vel = vel.scale(1.0D - this.homingStrength).add(desired.scale(this.homingStrength));
                    double spd = vel.length();
                    if (spd > this.maxSpeed) {
                        vel = vel.normalize().scale(this.maxSpeed);
                    }
                    velChanged = true;
                }
            }

            if (velChanged) {
                this.setDeltaMovement(vel);
                this.hurtMarked = true;
            }

            Vec3 nextPos = this.position().add(vel);
            this.setPos(nextPos.x, nextPos.y, nextPos.z);

            double hitInflate = 0.38D + 0.16D * this.getVisualScale();
            AABB hitBox = this.getBoundingBox().inflate(hitInflate);
            List<LivingEntity> hits = this.level().getEntitiesOfClass(LivingEntity.class, hitBox, e -> e != owner && e.isAlive());
            if (!hits.isEmpty()) {
                LivingEntity hit = hits.get(0);
                hit.invulnerableTime = 0;
                hit.hurt(owner != null ? this.level().damageSources().indirectMagic(this, owner) : this.level().damageSources().magic(), this.damage);
                int style = this.getStyle();
                if (this.inflictFullCorrupt || style == STYLE_CORRUPT_HOMING) {
                    // Tripled debuff durations: Poison V 45s (900 ticks) + Wither V 45s (900 ticks) — works on all Mobs/Undead/Bosses!
                    com.sephira.boss.combat.SephiraCombatEvents.applySephiraDebuff(
                            hit, new MobEffectInstance(MobEffects.POISON, 900, 4, false, true, true), owner);
                    com.sephira.boss.combat.SephiraCombatEvents.applySephiraDebuff(
                            hit, new MobEffectInstance(MobEffects.WITHER, 900, 4, false, true, true), owner);
                } else if (style == STYLE_CRIMSON_FLARE) {
                    // Tripled debuff duration: Wither II 15s (300 ticks) — works on all Mobs/Bosses!
                    com.sephira.boss.combat.SephiraCombatEvents.applySephiraDebuff(
                            hit, new MobEffectInstance(MobEffects.WITHER, 300, 1, false, true, true), owner);
                }
                this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 0.7f, style == STYLE_CORRUPT_HOMING ? 0.7f : 1.45f);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(style == STYLE_CORRUPT_HOMING ? ParticleTypes.WITCH : ParticleTypes.END_ROD, getX(), getY(), getZ(), 6, 0.2, 0.2, 0.2, 0.06);
                }
                this.discard();
                return;
            }

            if (this.life > this.maxLife || this.level().getBlockState(this.blockPosition()).isSolid()) {
                this.discard();
            }
        } else {
            Vec3 dm = getDeltaMovement();
            this.setPos(this.getX() + dm.x, this.getY() + dm.y, this.getZ() + dm.z);
            int style = this.getStyle();
            // Lightweight trail particles so 60+ simultaneous danmaku bullets stay silky-smooth!
            if (style == STYLE_CORRUPT_HOMING) {
                if (this.life % 2 == 0) {
                    this.level().addParticle(ParticleTypes.WITCH, getX(), getY() + 0.3, getZ(), 0, 0.01, 0);
                }
            } else if (this.life % 4 == 0) {
                this.level().addParticle(
                        style == STYLE_CRIMSON_FLARE ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                        getX(), getY() + 0.3, getZ(), 0, 0.01, 0
                );
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        if (tag.hasUUID("Target")) this.targetUuid = tag.getUUID("Target");
        this.life = tag.getInt("Life");
        this.maxLife = tag.contains("MaxLife") ? tag.getInt("MaxLife") : 95;
        this.entityData.set(STYLE, tag.getInt("Style"));
        this.entityData.set(SCALE, tag.contains("Scale") ? tag.getFloat("Scale") : 1.0f);
        this.damage = tag.contains("Damage") ? tag.getFloat("Damage") : 6.0f;
        this.homingStrength = tag.getDouble("Homing");
        this.homingDelay = tag.getInt("HomingDelay");
        this.maxSpeed = tag.contains("MaxSpeed") ? tag.getDouble("MaxSpeed") : 0.98D;
        this.angularCurveRad = tag.getDouble("Curve");
        this.inflictFullCorrupt = tag.getBoolean("FullCorrupt");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
        if (this.targetUuid != null) tag.putUUID("Target", this.targetUuid);
        tag.putInt("Life", this.life);
        tag.putInt("MaxLife", this.maxLife);
        tag.putInt("Style", this.getStyle());
        tag.putFloat("Scale", this.getVisualScale());
        tag.putFloat("Damage", this.damage);
        tag.putDouble("Homing", this.homingStrength);
        tag.putInt("HomingDelay", this.homingDelay);
        tag.putDouble("MaxSpeed", this.maxSpeed);
        tag.putDouble("Curve", this.angularCurveRad);
        tag.putBoolean("FullCorrupt", this.inflictFullCorrupt);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 144.0D * 144.0D;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
