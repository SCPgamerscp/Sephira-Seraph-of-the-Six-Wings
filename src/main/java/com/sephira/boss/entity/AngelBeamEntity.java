package com.sephira.boss.entity;

import com.sephira.boss.network.CrossExplosionPacket;
import com.sephira.boss.network.ModNetwork;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * ① 天使光線（十字架爆発 / Angel Beam + Cross Explosion）
 * 高出力の黄金ビームを発射し、着弾点で地形破壊なし・爆発力10の爆発＋巨大な光の十字架柱を発生させる。
 * 直撃・爆風ともに魔法ダメージ判定を含むため、天罰・魔法脆弱の恩恵を受ける。
 */
public class AngelBeamEntity extends Entity {
    private static final EntityDataAccessor<Float> END_X = SynchedEntityData.defineId(AngelBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Y = SynchedEntityData.defineId(AngelBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Z = SynchedEntityData.defineId(AngelBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> EXPLODED = SynchedEntityData.defineId(AngelBeamEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LIFE_TICKS = SynchedEntityData.defineId(AngelBeamEntity.class, EntityDataSerializers.INT);

    public static final int CHARGE_TICKS = 10;
    public static final int TOTAL_LIFE_TICKS = 38;

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private LivingEntity cachedOwner;

    public AngelBeamEntity(EntityType<? extends AngelBeamEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public AngelBeamEntity(Level level, LivingEntity owner, Vec3 start, Vec3 targetPos) {
        this(ModEntities.ANGEL_BEAM.get(), level);
        this.ownerUuid = owner.getUUID();
        this.cachedOwner = owner;
        this.setPos(start.x, start.y, start.z);

        Vec3 dir = targetPos.subtract(start);
        double dist = Math.min(72.0D, Math.max(8.0D, dir.length() + 4.0D));
        Vec3 norm = dir.lengthSqr() > 1e-6 ? dir.normalize() : new Vec3(0, -0.2, 1);
        Vec3 rawEnd = start.add(norm.scale(dist));

        BlockHitResult hit = level.clip(new ClipContext(start, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 end = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : targetPos;
        this.setEndPos(end);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(END_X, 0.0f);
        this.entityData.define(END_Y, 0.0f);
        this.entityData.define(END_Z, 0.0f);
        this.entityData.define(EXPLODED, false);
        this.entityData.define(LIFE_TICKS, 0);
    }

    public void setEndPos(Vec3 pos) {
        this.entityData.set(END_X, (float) pos.x);
        this.entityData.set(END_Y, (float) pos.y);
        this.entityData.set(END_Z, (float) pos.z);
    }

    public Vec3 getEndPos() {
        return new Vec3(this.entityData.get(END_X), this.entityData.get(END_Y), this.entityData.get(END_Z));
    }

    public boolean hasExploded() {
        return this.entityData.get(EXPLODED);
    }

    public int getLifeTicks() {
        return this.entityData.get(LIFE_TICKS);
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

    @Override
    public void tick() {
        super.tick();
        int life = this.getLifeTicks() + 1;
        if (!this.level().isClientSide) {
            this.entityData.set(LIFE_TICKS, life);
            if (life == CHARGE_TICKS && !this.hasExploded()) {
                detonateCrossExplosion();
            }
            if (life >= TOTAL_LIFE_TICKS) {
                this.discard();
            }
        } else {
            Vec3 end = this.getEndPos();
            if (life < CHARGE_TICKS) {
                this.level().addParticle(ParticleTypes.END_ROD,
                        this.getX() + (random.nextDouble() - 0.5) * 1.4,
                        this.getY() + (random.nextDouble() - 0.5) * 1.4,
                        this.getZ() + (random.nextDouble() - 0.5) * 1.4,
                        0, 0.05, 0);
            } else if (life % 2 == 0) {
                this.level().addParticle(ParticleTypes.GLOW,
                        end.x + (random.nextDouble() - 0.5) * 4.0,
                        end.y + random.nextDouble() * 14.0,
                        end.z + (random.nextDouble() - 0.5) * 4.0,
                        0, 0.25, 0);
            }
        }
    }

    private void detonateCrossExplosion() {
        this.entityData.set(EXPLODED, true);
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity owner = getOwner();
        Vec3 start = this.position();
        Vec3 end = this.getEndPos();

        // 1. Direct magic damage along the beam corridor
        Vec3 diff = end.subtract(start);
        double len = Math.max(1.0D, diff.length());
        Vec3 dir = diff.normalize();
        AABB corridor = new AABB(start, end).inflate(2.5D);
        List<LivingEntity> beamHits = sl.getEntitiesOfClass(LivingEntity.class, corridor, e -> e != owner && e.isAlive());
        for (LivingEntity target : beamHits) {
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(start);
            double proj = Math.max(0.0D, Math.min(len, toTarget.dot(dir)));
            Vec3 closest = start.add(dir.scale(proj));
            if (closest.distanceToSqr(target.getBoundingBox().getCenter()) <= 4.5D) {
                target.hurt(owner != null ? sl.damageSources().indirectMagic(this, owner) : sl.damageSources().magic(), 14.0f);
            }
        }

        // 2. Non-destructive Explosion Power 10 (地形破壊なし・爆発力10)
        sl.explode(owner != null ? owner : this, end.x, end.y, end.z, 10.0f, Level.ExplosionInteraction.NONE);

        // 3. Additional Magic Damage component within the Cross Explosion blast radius (scales with Divine Punishment & Magic Vulnerability!)
        AABB blastBox = new AABB(end, end).inflate(10.0D);
        List<LivingEntity> blastHits = sl.getEntitiesOfClass(LivingEntity.class, blastBox, e -> e != owner && e.isAlive());
        for (LivingEntity target : blastHits) {
            double dist = target.position().distanceTo(end);
            if (dist <= 10.0D) {
                float magicFalloff = (float) Math.max(6.0D, 14.0D * (1.0D - dist / 12.0D));
                target.invulnerableTime = 0;
                target.hurt(owner != null ? sl.damageSources().indirectMagic(this, owner) : sl.damageSources().magic(), magicFalloff);
            }
        }

        sl.playSound(null, end.x, end.y, end.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0f, 0.7f);
        sl.playSound(null, end.x, end.y, end.z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2.5f, 1.35f);
        ModNetwork.sendToTracking(sl, end.x, end.y, end.z, 140.0D, new CrossExplosionPacket(end.x, end.y, end.z, 1.0f));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        this.entityData.set(END_X, tag.getFloat("EndX"));
        this.entityData.set(END_Y, tag.getFloat("EndY"));
        this.entityData.set(END_Z, tag.getFloat("EndZ"));
        this.entityData.set(EXPLODED, tag.getBoolean("Exploded"));
        this.entityData.set(LIFE_TICKS, tag.getInt("Life"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
        tag.putFloat("EndX", this.entityData.get(END_X));
        tag.putFloat("EndY", this.entityData.get(END_Y));
        tag.putFloat("EndZ", this.entityData.get(END_Z));
        tag.putBoolean("Exploded", this.entityData.get(EXPLODED));
        tag.putInt("Life", this.entityData.get(LIFE_TICKS));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(this.position(), this.getEndPos()).inflate(22.0D);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
