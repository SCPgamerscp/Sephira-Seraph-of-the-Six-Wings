package com.sephira.boss.combat;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.entity.SephiraEntity;
import com.sephira.boss.registry.ModEffects;
import com.sephira.boss.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Handles Sephira's combat mechanics on the Forge Event Bus:
 *  - Seraphic Might potion (5x * Lv outgoing attack damage on melee, bow/arrow, projectile, and magic; max Lv3 -> 15x)
 *  - Sephira's permanent 95% damage reduction & phase-transition invulnerability
 *  - Multiplicative Divine Punishment (5x) & Magic Vulnerability (5x * Lv, incl. Poison V / Wither V) on Players AND Mobs/Bosses
 *  - Seraphic Aegis potion (multiplicative 99% reduction per level, max Lv3 -> 99.9999%)
 *  - Seraphic Vitality potion (5x * Lv healing multiplier, max Lv3 -> 15x)
 *  - Universal debuff applicator supporting immune mobs (Undead, Spiders, Wither, Ender Dragon, modded bosses)
 *  - Stun enforcement on BOTH Players and Mobs (0 movement/flight, no AI attack, no projectiles, no teleport)
 *  - Guf Blessing debuff immunity
 *  - Sephira Halo / Six Wings reward armor flight, fire/fall immunity, and magic resistance
 */
@Mod.EventBusSubscriber(modid = SephiraBossMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SephiraCombatEvents {
    private static final String TAG_FLIGHT_GRANTED = "sephira_boss_flight_granted";

    /**
     * Applies any Sephira debuff cleanly to Players AND Mobs (including Undead, Spiders,
     * WitherBoss, EnderDragon, and modded bosses that override addEffect/canBeAffected).
     * Still respects Guf Blessing immunity.
     */
    public static void applySephiraDebuff(LivingEntity target, MobEffectInstance instance, @Nullable Entity source) {
        if (target == null || instance == null || target.level().isClientSide) return;
        if (target.hasEffect(ModEffects.GUF_BLESSING.get())) return;

        MobEffect effect = instance.getEffect();
        // 1. Standard path (works cleanly for Players & normal Mobs)
        target.addEffect(new MobEffectInstance(instance), source);
        if (isEffectAtLeast(target, instance)) return;

        // 2. Bypass WitherBoss / EnderDragon addEffect() overrides via forceAddEffect()
        target.forceAddEffect(new MobEffectInstance(instance), source);
        if (isEffectAtLeast(target, instance)) {
            syncEffectToTracking(target, target.getEffect(effect));
            return;
        }

        // 3. Direct map fallback for mobs overriding canBeAffected() (e.g. Undead/Spider Poison, Wither/WitherSkeleton Wither, modded bosses)
        Map<MobEffect, MobEffectInstance> map = target.getActiveEffectsMap();
        MobEffectInstance existing = map.get(effect);
        MobEffectInstance toApply = new MobEffectInstance(instance);
        if (existing != null) {
            int newAmp = Math.max(existing.getAmplifier(), toApply.getAmplifier());
            int newDur = Math.max(existing.getDuration(), toApply.getDuration());
            boolean ampChanged = newAmp != existing.getAmplifier();
            if (ampChanged) {
                effect.removeAttributeModifiers(target, target.getAttributes(), existing.getAmplifier());
            }
            MobEffectInstance merged = new MobEffectInstance(
                    effect, newDur, newAmp, toApply.isAmbient(), toApply.isVisible(), toApply.showIcon()
            );
            map.put(effect, merged);
            if (ampChanged) {
                effect.addAttributeModifiers(target, target.getAttributes(), newAmp);
            }
            syncEffectToTracking(target, merged);
        } else {
            map.put(effect, toApply);
            effect.addAttributeModifiers(target, target.getAttributes(), toApply.getAmplifier());
            syncEffectToTracking(target, toApply);
        }
    }

    private static boolean isEffectAtLeast(LivingEntity target, MobEffectInstance desired) {
        MobEffectInstance cur = target.getEffect(desired.getEffect());
        return cur != null
                && cur.getAmplifier() >= desired.getAmplifier()
                && cur.getDuration() >= desired.getDuration() - 2;
    }

    private static void syncEffectToTracking(LivingEntity target, @Nullable MobEffectInstance inst) {
        if (inst == null || !(target.level() instanceof ServerLevel sl)) return;
        ClientboundUpdateMobEffectPacket pkt = new ClientboundUpdateMobEffectPacket(target.getId(), inst);
        if (target instanceof ServerPlayer sp) {
            sp.connection.send(pkt);
        }
        for (ServerPlayer viewer : List.copyOf(sl.players())) {
            if (viewer != target && viewer.distanceToSqr(target) <= 96.0D * 96.0D) {
                viewer.connection.send(pkt);
            }
        }
    }

    public static void applyMagicVulnerabilityStack(LivingEntity target, int durationTicks) {
        applyMagicVulnerabilityStack(target, durationTicks, 1, null);
    }

    public static void applyMagicVulnerabilityStack(LivingEntity target, int durationTicks, int stacksToAdd) {
        applyMagicVulnerabilityStack(target, durationTicks, stacksToAdd, null);
    }

    public static void applyMagicVulnerabilityStack(LivingEntity target, int durationTicks, int stacksToAdd, @Nullable Entity source) {
        if (target == null || target.level().isClientSide) return;
        MobEffect effect = ModEffects.MAGIC_VULNERABILITY.get();
        MobEffectInstance existing = target.getEffect(effect);
        int nextAmp = SephiraDamageCalculator.stackedMagicVulnerabilityAmplifier(
                existing == null ? -1 : existing.getAmplifier(), stacksToAdd);
        int finalDuration = existing == null ? durationTicks : Math.max(durationTicks, existing.getDuration());
        applySephiraDebuff(target, new MobEffectInstance(effect, finalDuration, nextAmp, false, true, true), source);
    }

    public static int countSeraphimGear(LivingEntity entity) {
        int count = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SEPHIRA_HALO.get())) count++;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SEPHIRA_WINGS.get())) count++;
        return count;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        boolean bypass = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        float amount = event.getAmount();

        // 0. Attacker's Seraphic Might potion (5x * Lv outgoing attack damage on melee, bow/arrow, projectile & magic; max Lv3 -> 15x)
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity) && event.getSource().getDirectEntity() instanceof Projectile proj) {
            attacker = proj.getOwner();
        }
        if (attacker instanceof LivingEntity livingAttacker && livingAttacker != victim) {
            MobEffectInstance mightInst = livingAttacker.getEffect(ModEffects.SERAPHIC_MIGHT.get());
            if (mightInst != null) {
                amount = SephiraDamageCalculator.computeModifiedAttackDamage(amount, SephiraDamageCalculator.levelFromAmplifier(mightInst.getAmplifier()));
            }
        }

        // 1. Sephira's 95% permanent reduction + phase-change invulnerability
        if (victim instanceof SephiraEntity sephira) {
            if (!bypass && sephira.isPhaseInvulnerable()) {
                event.setCanceled(true);
                return;
            }
            amount = SephiraDamageCalculator.applySephiraPassiveReduction(amount, bypass);
            MobEffectInstance aegisInst = victim.getEffect(ModEffects.SERAPHIC_AEGIS.get());
            if (aegisInst != null) {
                amount = SephiraDamageCalculator.applySeraphicAegisReduction(amount, SephiraDamageCalculator.levelFromAmplifier(aegisInst.getAmplifier()), bypass);
            }
            event.setAmount(amount);
            return;
        }

        // 2. Sephira Halo / Six Wings fire immunity
        int gearCount = countSeraphimGear(victim);
        if (gearCount > 0 && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            victim.clearFire();
            event.setCanceled(true);
            return;
        }

        // 3. Debuff multiplicative damage scaling (Divine Punishment x Magic Vulnerability) on Players AND Mobs + Gear mitigation
        boolean hasDivine = victim.hasEffect(ModEffects.DIVINE_PUNISHMENT.get());
        MobEffectInstance vulnInst = victim.getEffect(ModEffects.MAGIC_VULNERABILITY.get());
        int vulnLevel = vulnInst != null ? SephiraDamageCalculator.levelFromAmplifier(vulnInst.getAmplifier()) : 0;
        boolean isMagic = SephiraDamageCalculator.isMagicDamage(event.getSource());

        if (hasDivine || (isMagic && (vulnLevel > 0 || gearCount > 0))) {
            amount = SephiraDamageCalculator.computeModifiedTargetDamage(
                    amount,
                    hasDivine,
                    vulnLevel,
                    isMagic,
                    gearCount
            );
        }

        // 4. Victim's Seraphic Aegis potion (multiplicative 99% reduction per level, max Lv3 -> 99.9999%)
        MobEffectInstance aegisInst = victim.getEffect(ModEffects.SERAPHIC_AEGIS.get());
        if (aegisInst != null) {
            amount = SephiraDamageCalculator.applySeraphicAegisReduction(amount, SephiraDamageCalculator.levelFromAmplifier(aegisInst.getAmplifier()), bypass);
        }

        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        MobEffectInstance vitalityInst = entity.getEffect(ModEffects.SERAPHIC_VITALITY.get());
        if (vitalityInst != null) {
            float boosted = SephiraDamageCalculator.computeModifiedHealing(event.getAmount(), SephiraDamageCalculator.levelFromAmplifier(vitalityInst.getAmplifier()));
            event.setAmount(boosted);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof SephiraEntity || countSeraphimGear(entity) > 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        MobEffect incoming = event.getEffectInstance().getEffect();
        if (entity.hasEffect(ModEffects.GUF_BLESSING.get())) {
            if (incoming == ModEffects.DIVINE_PUNISHMENT.get()
                    || incoming == ModEffects.MAGIC_VULNERABILITY.get()
                    || incoming == ModEffects.STUN.get()
                    || incoming == MobEffects.POISON
                    || incoming == MobEffects.WITHER) {
                event.setResult(Event.Result.DENY);
            }
            return;
        }
        // Allow Sephira's custom debuffs on ALL mobs (including Undead / Bosses) even via /effect or potions
        if (incoming == ModEffects.DIVINE_PUNISHMENT.get()
                || incoming == ModEffects.MAGIC_VULNERABILITY.get()
                || incoming == ModEffects.STUN.get()) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();

        // Stun full paralysis on BOTH Players and Mobs (including flying mobs & bosses!)
        if (entity.hasEffect(ModEffects.STUN.get())) {
            Vec3 dm = entity.getDeltaMovement();
            boolean isFlyingMob = entity instanceof Mob m && (m.isNoGravity() || m instanceof FlyingMob);
            entity.setDeltaMovement(0.0D, isFlyingMob ? 0.0D : Math.min(0.0D, dm.y), 0.0D);
            entity.hurtMarked = true;

            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setJumping(false);
                mob.setZza(0.0F);
                mob.setXxa(0.0F);
                mob.setYya(0.0F);
                mob.setAggressive(false);
                mob.stopUsingItem();
                mob.setYRot(mob.yRotO);
                mob.yBodyRot = mob.yBodyRotO;
                mob.yHeadRot = mob.yHeadRotO;
                mob.setXRot(mob.xRotO);
                if (!mob.level().isClientSide && mob.tickCount % 4 == 0 && mob.level() instanceof ServerLevel sl) {
                    sl.sendParticles(
                            ParticleTypes.ELECTRIC_SPARK,
                            mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(),
                            4, mob.getBbWidth() * 0.45D, mob.getBbHeight() * 0.35D, mob.getBbWidth() * 0.45D, 0.04D
                    );
                }
            }

            if (entity.level().isClientSide && entity.tickCount % 3 == 0) {
                entity.level().addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        entity.getX() + (entity.getRandom().nextDouble() - 0.5D) * Math.max(0.9D, entity.getBbWidth()),
                        entity.getY() + entity.getRandom().nextDouble() * entity.getBbHeight(),
                        entity.getZ() + (entity.getRandom().nextDouble() - 0.5D) * Math.max(0.9D, entity.getBbWidth()),
                        0.0D, 0.05D, 0.0D
                );
            }
        }

        // Sephira Halo / Six Wings creative-like smooth flight on server
        if (entity instanceof Player player && !player.level().isClientSide) {
            int gear = countSeraphimGear(player);
            boolean shouldFly = gear > 0;
            boolean alreadyGranted = player.getPersistentData().getBoolean(TAG_FLIGHT_GRANTED);

            if (shouldFly) {
                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    player.getAbilities().setFlyingSpeed(gear >= 2 ? 0.095f : 0.075f);
                    player.onUpdateAbilities();
                } else if (gear >= 2 && player.getAbilities().getFlyingSpeed() < 0.09f) {
                    player.getAbilities().setFlyingSpeed(0.095f);
                    player.onUpdateAbilities();
                }
                player.getPersistentData().putBoolean(TAG_FLIGHT_GRANTED, true);
                if (player.isOnFire()) {
                    player.clearFire();
                }
            } else if (alreadyGranted) {
                player.getPersistentData().putBoolean(TAG_FLIGHT_GRANTED, false);
                if (!player.isCreative() && !player.isSpectator()) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.getAbilities().setFlyingSpeed(0.05f);
                    player.onUpdateAbilities();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        // Block ALL melee/ability attacks performed by stunned Mobs or Players!
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity le && le.hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        // Block stunned Mobs (Skeletons, Blazes, Ghasts, Withers, Pillagers, modded mobs) from firing projectiles!
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Projectile proj
                && proj.getOwner() instanceof LivingEntity owner
                && !(owner instanceof Player)
                && owner.hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityTeleport(EntityTeleportEvent event) {
        // Prevent stunned Endermen / Shulkers / teleporting mobs from blinking away!
        if (event.getEntity() instanceof LivingEntity le && le.hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity().hasEffect(ModEffects.STUN.get())) {
            Vec3 dm = event.getEntity().getDeltaMovement();
            event.getEntity().setDeltaMovement(0.0D, Math.min(0.0D, dm.y), 0.0D);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity().hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().hasEffect(ModEffects.STUN.get())) {
            event.setCanceled(true);
        }
    }
}
