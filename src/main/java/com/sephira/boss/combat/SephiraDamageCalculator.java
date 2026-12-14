package com.sephira.boss.combat;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

/**
 * Pure, unit-testable damage multiplier & reduction calculator implementing Sephira_Boss_Spec.md:
 *   - Sephira permanent passive: 95% reduction on all non-VOID/non-bypass-invuln damage (effective HP = 200,000)
 *   - Divine Punishment: 5.0x multiplier on ALL damage types
 *   - Magic Vulnerability (from Lv1): (5.0 * level)x multiplier on magic damage (including Poison V & Wither V!)
 *   - Combined multiplier is multiplicative: e.g. base 10 * Lv5(25x) * DivinePunishment(5x) = 1,250 damage
 *   - Sephira Halo / Six Wings reward gear: 35% magic damage mitigation per piece (max 70%)
 *   - Seraphic Aegis Potion (from Lv1): multiplicative 99% damage reduction per level (0.01^level)
 *   - Seraphic Vitality Potion (from Lv1): healing multiplier of (5.0 * level)x
 *   - Seraphic Might Potion (from Lv1): outgoing attack damage multiplier of (5.0 * level)x
 */
public final class SephiraDamageCalculator {
    public static final float SEPHIRA_DAMAGE_TAKEN_MULTIPLIER = 0.05f;
    public static final float DIVINE_PUNISHMENT_MULTIPLIER = 5.0f;
    public static final float MAGIC_VULNERABILITY_PER_LEVEL = 5.0f;
    public static final float SERAPHIM_GEAR_MAGIC_REDUCTION_PER_PIECE = 0.35f;

    public static final double SERAPHIC_AEGIS_REMAINING_PER_LEVEL = 0.01d; // 99% reduction per level
    public static final float SERAPHIC_VITALITY_HEAL_PER_LEVEL = 5.0f;
    public static final float SERAPHIC_MIGHT_ATTACK_PER_LEVEL = 5.0f;

    private SephiraDamageCalculator() {}

    static int levelFromAmplifier(int amplifier) {
        return amplifier == Integer.MAX_VALUE ? Integer.MAX_VALUE : amplifier + 1;
    }

    static int stackedMagicVulnerabilityAmplifier(int existingAmplifier, int stacksToAdd) {
        // -1 represents no existing effect. The 1.20.1 save format uses a signed byte.
        long next = (long) Math.max(-1, existingAmplifier) + Math.max(1, stacksToAdd);
        return (int) Math.max(existingAmplifier, Math.min(Byte.MAX_VALUE, next));
    }

    private static float multiplyFinite(float amount, float multiplier) {
        return (float) Math.min(Float.MAX_VALUE, (double) amount * multiplier);
    }

    public static float applySephiraPassiveReduction(float incomingAmount, boolean bypassesInvulnerability) {
        if (bypassesInvulnerability || incomingAmount <= 0.0f) {
            return incomingAmount;
        }
        return incomingAmount * SEPHIRA_DAMAGE_TAKEN_MULTIPLIER;
    }

    /**
     * Applies Seraphic Aegis multiplicative 99% reduction per level:
     *  - Lv1: 99% reduction (x 0.01)
     *  - Lv2: 99.99% reduction (x 0.0001)
     *  - Lv3: 99.9999% reduction (x 0.000001)
     */
    public static float applySeraphicAegisReduction(float incomingAmount, int aegisLevel, boolean bypassesInvulnerability) {
        if (bypassesInvulnerability || incomingAmount <= 0.0f || aegisLevel <= 0) {
            return incomingAmount;
        }
        double multiplier = Math.pow(SERAPHIC_AEGIS_REMAINING_PER_LEVEL, aegisLevel);
        return (float) (incomingAmount * multiplier);
    }

    /**
     * Applies Seraphic Vitality healing multiplier (5x * level).
     */
    public static float computeModifiedHealing(float baseHealAmount, int vitalityLevel) {
        if (baseHealAmount <= 0.0f || vitalityLevel <= 0) {
            return baseHealAmount;
        }
        return multiplyFinite(baseHealAmount, SERAPHIC_VITALITY_HEAL_PER_LEVEL * vitalityLevel);
    }

    /**
     * Applies Seraphic Might outgoing attack damage multiplier (5x * level).
     */
    public static float computeModifiedAttackDamage(float baseDamage, int mightLevel) {
        if (baseDamage <= 0.0f || mightLevel <= 0) {
            return baseDamage;
        }
        return multiplyFinite(baseDamage, SERAPHIC_MIGHT_ATTACK_PER_LEVEL * mightLevel);
    }

    /**
     * Determines whether a DamageSource counts as magic for Magic Vulnerability scaling.
     * Includes direct magic, indirect magic (Poison V / potion magic), Wither V, and Witch-resistant magic sources.
     */
    public static boolean isMagicDamage(DamageSource source) {
        if (source == null) {
            return false;
        }
        return source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.SONIC_BOOM)
                || source.is(DamageTypeTags.WITCH_RESISTANT_TO);
    }

    /**
     * Applies Sephira's multiplicative debuff scaling and optional reward-gear magic mitigation.
     *
     * @param baseAmount               Incoming damage before Sephira debuff multipliers
     * @param hasDivinePunishment      Whether target has Divine Punishment (5x all damage)
     * @param magicVulnerabilityLevel  actual level if target has Magic Vulnerability, 0 if none
     * @param isMagicSource            Whether the damage source counts as magic
     * @param seraphimGearPieces       0..2 count of equipped Sephira Halo / Six Wings pieces
     */
    public static float computeModifiedTargetDamage(
            float baseAmount,
            boolean hasDivinePunishment,
            int magicVulnerabilityLevel,
            boolean isMagicSource,
            int seraphimGearPieces
    ) {
        if (baseAmount <= 0.0f) {
            return 0.0f;
        }
        float amount = baseAmount;

        // Step 1: Divine Punishment multiplies ALL damage by 5x
        if (hasDivinePunishment) {
            amount *= DIVINE_PUNISHMENT_MULTIPLIER;
        }

        // Step 2: Magic Vulnerability multiplies magic damage by (5x * level), stacking multiplicatively with Divine Punishment
        if (isMagicSource && magicVulnerabilityLevel > 0) {
            amount = multiplyFinite(amount, MAGIC_VULNERABILITY_PER_LEVEL * magicVulnerabilityLevel);
        }

        // Step 3: Sephira Halo / Six Wings reward equipment mitigates incoming magic damage
        if (isMagicSource && seraphimGearPieces > 0) {
            float reduction = Math.min(0.70f, seraphimGearPieces * SERAPHIM_GEAR_MAGIC_REDUCTION_PER_PIECE);
            amount *= (1.0f - reduction);
        }

        return amount;
    }
}
