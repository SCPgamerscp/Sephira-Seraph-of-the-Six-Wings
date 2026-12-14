package com.sephira.boss.entity;

import com.sephira.boss.combat.SephiraCombatEvents;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * ② 聖槍ロンギヌス（地面突き出し / Lance of Longinus）
 * 約1.0秒（20tick）の赤い魔法陣予兆の後、地面から3D聖槍が高速で突き出し魔法ダメージ10を与える。
 * 突き出した聖槍は数秒間フィールドに残留したのち、光の粒子となって消滅する。
 */
public class LonginusSpearEntity extends Entity {
    private static final EntityDataAccessor<Integer> LIFE_TICKS = SynchedEntityData.defineId(LonginusSpearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TILT_X = SynchedEntityData.defineId(LonginusSpearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT_Z = SynchedEntityData.defineId(LonginusSpearEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> APPLY_VULN = SynchedEntityData.defineId(LonginusSpearEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int TELEGRAPH_TICKS = 16;   // 0.8s crisp warning magic circle
    public static final int EMERGE_TICKS = 5;       // rapid upward pierce
    public static final int TOTAL_LIFE_TICKS = 78;  // lingers ~2.8s then dissolves into light particles

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private LivingEntity cachedOwner;
    private boolean dealtDamage = false;

    public LonginusSpearEntity(EntityType<? extends LonginusSpearEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public LonginusSpearEntity(Level level, @Nullable LivingEntity owner, double x, double y, double z, boolean applyVulnerability) {
        this(ModEntities.LONGINUS_SPEAR.get(), level);
        if (owner != null) {
            this.ownerUuid = owner.getUUID();
            this.cachedOwner = owner;
        }
        this.setPos(x, y, z);
        this.entityData.set(TILT_X, (level.random.nextFloat() - 0.5f) * 18.0f);
        this.entityData.set(TILT_Z, (level.random.nextFloat() - 0.5f) * 18.0f);
        this.entityData.set(APPLY_VULN, applyVulnerability);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LIFE_TICKS, 0);
        this.entityData.define(TILT_X, 0.0f);
        this.entityData.define(TILT_Z, 0.0f);
        this.entityData.define(APPLY_VULN, false);
    }

    public int getLifeTicks() {
        return this.entityData.get(LIFE_TICKS);
    }

    public float getTiltX() {
        return this.entityData.get(TILT_X);
    }

    public float getTiltZ() {
        return this.entityData.get(TILT_Z);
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
            if (life == TELEGRAPH_TICKS && !this.dealtDamage) {
                eruptAndPierce();
            }
            if (life == TOTAL_LIFE_TICKS - 8 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.5, this.getZ(), 16, 0.5, 2.0, 0.5, 0.06);
            }
            if (life >= TOTAL_LIFE_TICKS) {
                this.discard();
            }
        } else {
            if (life < TELEGRAPH_TICKS && life % 2 == 0) {
                double ang = random.nextDouble() * Math.PI * 2.0;
                this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
                        this.getX() + Math.cos(ang) * 1.4,
                        this.getY() + 0.15,
                        this.getZ() + Math.sin(ang) * 1.4,
                        0, 0.08, 0);
            } else if (life >= TOTAL_LIFE_TICKS - 15) {
                this.level().addParticle(ParticleTypes.END_ROD,
                        this.getX() + (random.nextDouble() - 0.5) * 0.8,
                        this.getY() + random.nextDouble() * 5.0,
                        this.getZ() + (random.nextDouble() - 0.5) * 0.8,
                        0, 0.12, 0);
            }
        }
    }

    private void eruptAndPierce() {
        this.dealtDamage = true;
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity owner = getOwner();
        boolean applyVuln = this.entityData.get(APPLY_VULN);

        sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 0.85f, 1.35f);
        sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 12, 0.4, 1.4, 0.4, 0.08);
        sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.5, this.getZ(), 14, 0.35, 2.0, 0.35, 0.06);

        AABB pierceBox = new AABB(
                this.getX() - 1.65D, this.getY() - 0.5D, this.getZ() - 1.65D,
                this.getX() + 1.65D, this.getY() + 6.5D, this.getZ() + 1.65D
        );
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, pierceBox, e -> e != owner && e.isAlive());
        for (LivingEntity target : targets) {
            target.invulnerableTime = 0;
            boolean hurt = target.hurt(
                    owner != null ? sl.damageSources().indirectMagic(this, owner) : sl.damageSources().magic(),
                    10.0f
            );
            if (hurt && applyVuln) {
                SephiraCombatEvents.applyMagicVulnerabilityStack(target, 720);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        this.entityData.set(LIFE_TICKS, tag.getInt("Life"));
        this.entityData.set(TILT_X, tag.getFloat("TiltX"));
        this.entityData.set(TILT_Z, tag.getFloat("TiltZ"));
        this.entityData.set(APPLY_VULN, tag.getBoolean("ApplyVuln"));
        this.dealtDamage = tag.getBoolean("Dealt");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
        tag.putInt("Life", this.entityData.get(LIFE_TICKS));
        tag.putFloat("TiltX", this.entityData.get(TILT_X));
        tag.putFloat("TiltZ", this.entityData.get(TILT_Z));
        tag.putBoolean("ApplyVuln", this.entityData.get(APPLY_VULN));
        tag.putBoolean("Dealt", this.dealtDamage);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 3, getY() - 1, getZ() - 3, getX() + 3, getY() + 8, getZ() + 3);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
