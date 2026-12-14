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
import net.minecraft.util.Mth;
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
 * ⑦ ゴッドスパーク（黄金のマスタースパーク / God Spark）
 * 黄金のガフの扉から力を収束させ、超極太ビームを4秒間（80tick）連続照射。
 * 緩やかにターゲットを追尾（旋回）しながら、無敵時間（invulnerableTime）をリセットして
 * 毎tick魔法ダメージ20（基礎値・毎秒400ダメージ）を与えるセフィーラの象徴的必殺技。
 */
public class GodSparkEntity extends Entity {
    private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(GodSparkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(GodSparkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(GodSparkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE_TICKS = SynchedEntityData.defineId(GodSparkEntity.class, EntityDataSerializers.INT);

    public static final int CHARGE_TICKS = 24;   // 1.2s intense golden gathering
    public static final int FIRE_TICKS = 80;     // 4.0s continuous Master Spark irradiation
    public static final int TOTAL_LIFE_TICKS = CHARGE_TICKS + FIRE_TICKS + 12;
    public static final double BEAM_LENGTH = 58.0D;
    public static final double BEAM_RADIUS = 3.2D;

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private UUID targetUuid;
    @Nullable
    private LivingEntity cachedOwner;
    @Nullable
    private LivingEntity cachedTarget;

    public GodSparkEntity(EntityType<? extends GodSparkEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public GodSparkEntity(Level level, LivingEntity owner, @Nullable LivingEntity target) {
        this(ModEntities.GOD_SPARK.get(), level);
        this.ownerUuid = owner.getUUID();
        this.cachedOwner = owner;
        if (target != null) {
            this.targetUuid = target.getUUID();
            this.cachedTarget = target;
        }
        Vec3 origin = owner.getEyePosition().add(0, -0.4, 0);
        this.setPos(origin.x, origin.y, origin.z);
        Vec3 initDir = target != null
                ? target.getBoundingBox().getCenter().subtract(origin).normalize()
                : owner.getLookAngle().normalize();
        this.setBeamDirection(initDir);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DIR_X, 0.0f);
        this.entityData.define(DIR_Y, 0.0f);
        this.entityData.define(DIR_Z, 1.0f);
        this.entityData.define(LIFE_TICKS, 0);
    }

    public void setBeamDirection(Vec3 dir) {
        Vec3 n = dir.lengthSqr() > 1e-6 ? dir.normalize() : new Vec3(0, 0, 1);
        this.entityData.set(DIR_X, (float) n.x);
        this.entityData.set(DIR_Y, (float) n.y);
        this.entityData.set(DIR_Z, (float) n.z);
    }

    public Vec3 getBeamDirection() {
        return new Vec3(this.entityData.get(DIR_X), this.entityData.get(DIR_Y), this.entityData.get(DIR_Z)).normalize();
    }

    public int getLifeTicks() {
        return this.entityData.get(LIFE_TICKS);
    }

    public boolean isFiring() {
        int l = getLifeTicks();
        return l >= CHARGE_TICKS && l < CHARGE_TICKS + FIRE_TICKS;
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
        int life = this.getLifeTicks() + 1;

        if (!this.level().isClientSide) {
            this.entityData.set(LIFE_TICKS, life);
            LivingEntity owner = getOwner();
            if (owner == null || !owner.isAlive()) {
                this.discard();
                return;
            }

            // Follow Sephira's chest/hands origin
            Vec3 origin = owner.getEyePosition().add(0, -0.45, 0);
            this.setPos(origin.x, origin.y, origin.z);

            // Smooth slow tracking rotation toward target
            LivingEntity target = getTarget();
            Vec3 dir = getBeamDirection();
            if (target != null) {
                Vec3 desired = target.getBoundingBox().getCenter().subtract(origin);
                if (desired.lengthSqr() > 1e-4) {
                    desired = desired.normalize();
                    double turnRate = life < CHARGE_TICKS ? 0.14D : 0.042D; // steady cinematic sweep during firing
                    dir = dir.scale(1.0D - turnRate).add(desired.scale(turnRate)).normalize();
                    setBeamDirection(dir);
                    // Rotate Sephira to face the beam direction!
                    float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0f;
                    owner.setYRot(yaw);
                    owner.yBodyRot = yaw;
                    owner.yHeadRot = yaw;
                }
            }

            if (life == 1) {
                this.level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 4.0f, 0.65f);
            } else if (life == CHARGE_TICKS) {
                this.level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 3.5f, 1.35f);
                this.level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.5f, 1.6f);
            } else if (isFiring() && life % 10 == 0) {
                this.level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 3.0f, 1.8f);
            }

            // Per-tick 20 magic damage bypassing standard invulnerableTime!
            if (isFiring() && this.level() instanceof ServerLevel sl) {
                Vec3 end = origin.add(dir.scale(BEAM_LENGTH));
                AABB beamBox = new AABB(origin, end).inflate(BEAM_RADIUS + 1.5D);
                List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, beamBox, e -> e != owner && e.isAlive());
                for (LivingEntity victim : victims) {
                    Vec3 center = victim.getBoundingBox().getCenter();
                    Vec3 toV = center.subtract(origin);
                    double proj = Mth.clamp(toV.dot(dir), 0.0D, BEAM_LENGTH);
                    Vec3 closest = origin.add(dir.scale(proj));
                    if (closest.distanceToSqr(center) <= (BEAM_RADIUS + victim.getBbWidth() * 0.5D) * (BEAM_RADIUS + victim.getBbWidth() * 0.5D)) {
                        // Reset invulnerability frames per Section 9 spec so 20 magic dmg hits EVERY tick!
                        victim.invulnerableTime = 0;
                        victim.hurt(sl.damageSources().indirectMagic(this, owner), 20.0f);
                    }
                }
            }

            if (life >= TOTAL_LIFE_TICKS) {
                this.discard();
            }
        } else {
            Vec3 dir = getBeamDirection();
            if (isFiring()) {
                for (int i = 0; i < 6; i++) {
                    double d = random.nextDouble() * 44.0D;
                    Vec3 p = this.position().add(dir.scale(d));
                    this.level().addParticle(ParticleTypes.END_ROD,
                            p.x + (random.nextDouble() - 0.5) * 4.0,
                            p.y + (random.nextDouble() - 0.5) * 4.0,
                            p.z + (random.nextDouble() - 0.5) * 4.0,
                            dir.x * 0.6, dir.y * 0.6, dir.z * 0.6);
                }
            } else if (life < CHARGE_TICKS) {
                for (int i = 0; i < 4; i++) {
                    double rx = (random.nextDouble() - 0.5) * 5.0;
                    double ry = (random.nextDouble() - 0.5) * 5.0;
                    double rz = (random.nextDouble() - 0.5) * 5.0;
                    this.level().addParticle(ParticleTypes.END_ROD,
                            getX() + rx, getY() + ry, getZ() + rz,
                            -rx * 0.14, -ry * 0.14, -rz * 0.14);
                }
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        if (tag.hasUUID("Target")) this.targetUuid = tag.getUUID("Target");
        this.entityData.set(DIR_X, tag.getFloat("DirX"));
        this.entityData.set(DIR_Y, tag.getFloat("DirY"));
        this.entityData.set(DIR_Z, tag.getFloat("DirZ"));
        this.entityData.set(LIFE_TICKS, tag.getInt("Life"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
        if (this.targetUuid != null) tag.putUUID("Target", this.targetUuid);
        tag.putFloat("DirX", this.entityData.get(DIR_X));
        tag.putFloat("DirY", this.entityData.get(DIR_Y));
        tag.putFloat("DirZ", this.entityData.get(DIR_Z));
        tag.putInt("Life", this.entityData.get(LIFE_TICKS));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        Vec3 end = this.position().add(getBeamDirection().scale(BEAM_LENGTH));
        return new AABB(this.position(), end).inflate(8.0D);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return dist < 192.0D * 192.0D;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
