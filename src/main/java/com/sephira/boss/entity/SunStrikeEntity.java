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
 * ⑥ サンストライク（20本の巨大光柱 / Sun Strike Pillar）
 * 地面に黄金の魔法陣予兆を出したあと、巨大な光の柱が天から降り注ぎ、魔法ダメージ15（基礎値）を与える。
 */
public class SunStrikeEntity extends Entity {
    private static final EntityDataAccessor<Integer> LIFE_TICKS = SynchedEntityData.defineId(SunStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DELAY_TICKS = SynchedEntityData.defineId(SunStrikeEntity.class, EntityDataSerializers.INT);

    public static final int ACTIVE_DURATION = 16;

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private LivingEntity cachedOwner;
    private boolean detonated = false;

    public SunStrikeEntity(EntityType<? extends SunStrikeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public SunStrikeEntity(Level level, LivingEntity owner, double x, double y, double z, int telegraphTicks) {
        this(ModEntities.SUN_STRIKE.get(), level);
        this.ownerUuid = owner.getUUID();
        this.cachedOwner = owner;
        this.setPos(x, y, z);
        this.entityData.set(DELAY_TICKS, Math.max(12, telegraphTicks));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LIFE_TICKS, 0);
        this.entityData.define(DELAY_TICKS, 22);
    }

    public int getLifeTicks() {
        return this.entityData.get(LIFE_TICKS);
    }

    public int getDelayTicks() {
        return this.entityData.get(DELAY_TICKS);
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
        int delay = this.getDelayTicks();
        if (!this.level().isClientSide) {
            this.entityData.set(LIFE_TICKS, life);
            if (life == delay && !this.detonated) {
                detonatePillar();
            }
            if (life >= delay + ACTIVE_DURATION) {
                this.discard();
            }
        } else {
            if (life < delay && life % 3 == 0) {
                double a = random.nextDouble() * Math.PI * 2;
                this.level().addParticle(ParticleTypes.END_ROD, getX() + Math.cos(a) * 1.8, getY() + 0.15, getZ() + Math.sin(a) * 1.8, 0, 0.15, 0);
            } else if (life >= delay && life < delay + 10) {
                this.level().addParticle(ParticleTypes.FLAME, getX() + (random.nextDouble() - 0.5) * 2.2, getY() + random.nextDouble() * 12.0, getZ() + (random.nextDouble() - 0.5) * 2.2, 0, 0.25, 0);
            }
        }
    }

    private void detonatePillar() {
        this.detonated = true;
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity owner = getOwner();

        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.3f, 0.75f);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.0, getZ(), 24, 1.2, 4.5, 1.2, 0.12);

        AABB pillarBox = new AABB(
                getX() - 2.1D, getY() - 1.0D, getZ() - 2.1D,
                getX() + 2.1D, getY() + 28.0D, getZ() + 2.1D
        );
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, pillarBox, e -> e != owner && e.isAlive());
        for (LivingEntity target : targets) {
            target.invulnerableTime = 0;
            target.hurt(owner != null ? sl.damageSources().indirectMagic(this, owner) : sl.damageSources().magic(), 15.0f);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        this.entityData.set(LIFE_TICKS, tag.getInt("Life"));
        this.entityData.set(DELAY_TICKS, tag.getInt("Delay"));
        this.detonated = tag.getBoolean("Detonated");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
        tag.putInt("Life", this.entityData.get(LIFE_TICKS));
        tag.putInt("Delay", this.entityData.get(DELAY_TICKS));
        tag.putBoolean("Detonated", this.detonated);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 4, getY() - 1, getZ() - 4, getX() + 4, getY() + 45, getZ() + 4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return dist < 160.0D * 160.0D;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
