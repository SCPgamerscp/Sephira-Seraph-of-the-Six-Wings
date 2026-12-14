package com.sephira.boss.entity;

import com.sephira.boss.registry.ModEffects;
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
 * ③ 極太落雷（神罰の雷 / Divine Lightning）
 * 約1.2秒（24tick）の警告柱＋チャージ音ののち、直径4〜5ブロック級の極太黄金落雷を落とす。
 * 魔法ダメージ15を与え、命中対象へ「スタン(2.5秒)」と「天罰(10秒：全ダメージ5倍)」を同時付与。
 * スタン付与成功時はセフィーラの処刑コンボAIへ即時通知する。
 */
public class DivineLightningEntity extends Entity {
    private static final EntityDataAccessor<Integer> LIFE_TICKS = SynchedEntityData.defineId(DivineLightningEntity.class, EntityDataSerializers.INT);

    public static final int TELEGRAPH_TICKS = 18;   // 0.9s crisp warning pillar
    public static final int TOTAL_LIFE_TICKS = 36;

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private LivingEntity cachedOwner;
    private boolean struck = false;

    public DivineLightningEntity(EntityType<? extends DivineLightningEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public DivineLightningEntity(Level level, LivingEntity owner, double x, double y, double z) {
        this(ModEntities.DIVINE_LIGHTNING.get(), level);
        this.ownerUuid = owner.getUUID();
        this.cachedOwner = owner;
        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LIFE_TICKS, 0);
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
            if (life == 1) {
                this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.2f, 1.5f);
            }
            if (life == TELEGRAPH_TICKS && !this.struck) {
                strikeThunderbolt();
            }
            if (life >= TOTAL_LIFE_TICKS) {
                this.discard();
            }
        } else {
            if (life < TELEGRAPH_TICKS) {
                double ang = life * 0.45;
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                        getX() + Math.cos(ang) * 2.2, getY() + 0.25, getZ() + Math.sin(ang) * 2.2,
                        0, 0.2, 0);
            } else if (life < TELEGRAPH_TICKS + 10) {
                for (int i = 0; i < 4; i++) {
                    this.level().addParticle(ParticleTypes.END_ROD,
                            getX() + (random.nextDouble() - 0.5) * 4.5,
                            getY() + random.nextDouble() * 14.0,
                            getZ() + (random.nextDouble() - 0.5) * 4.5,
                            0, -0.35, 0);
                }
            }
        }
    }

    private void strikeThunderbolt() {
        this.struck = true;
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity owner = getOwner();

        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 4.0f, 0.85f);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 3.0f, 0.9f);
        sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.5, getZ(), 2, 0.2, 0.2, 0.2, 0.0);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.5, getZ(), 60, 2.5, 4.0, 2.5, 0.25);

        AABB strikeArea = new AABB(
                getX() - 2.8D, getY() - 2.0D, getZ() - 2.8D,
                getX() + 2.8D, getY() + 28.0D, getZ() + 2.8D
        );
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, strikeArea, e -> e != owner && e.isAlive());
        LivingEntity stunnedVictim = null;

        for (LivingEntity target : targets) {
            target.invulnerableTime = 0;
            target.hurt(owner != null ? sl.damageSources().indirectMagic(this, owner) : sl.damageSources().magic(), 15.0f);
            // Stun 2.5s (50 ticks) + Divine Punishment 30s (600 ticks, 3x) — works on Players AND all Mobs/Bosses!
            com.sephira.boss.combat.SephiraCombatEvents.applySephiraDebuff(
                    target, new MobEffectInstance(ModEffects.STUN.get(), 50, 0, false, true, true), owner);
            com.sephira.boss.combat.SephiraCombatEvents.applySephiraDebuff(
                    target, new MobEffectInstance(ModEffects.DIVINE_PUNISHMENT.get(), 600, 0, false, true, true), owner);
            if (target.hasEffect(ModEffects.STUN.get()) && stunnedVictim == null) {
                stunnedVictim = target;
            }
        }

        // Notify Sephira's Execution Combo AI to immediately chain Longinus or Angel Beam!
        if (stunnedVictim != null && owner instanceof SephiraEntity sephira) {
            sephira.notifyExecutionComboTarget(stunnedVictim);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
        this.entityData.set(LIFE_TICKS, tag.getInt("Life"));
        this.struck = tag.getBoolean("Struck");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
        tag.putInt("Life", this.entityData.get(LIFE_TICKS));
        tag.putBoolean("Struck", this.struck);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 5, getY() - 2, getZ() - 5, getX() + 5, getY() + 80, getZ() + 5);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return dist < 180.0D * 180.0D;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
