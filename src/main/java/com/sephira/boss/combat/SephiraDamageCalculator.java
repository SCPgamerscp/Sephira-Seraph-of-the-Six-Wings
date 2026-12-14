package com.sephira.boss.combat;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

/**
 * Pure, unit-testable damage multiplier & reduction calculator implementing Sephira_Boss_Spec.md:
 *   - Sephira permanent passive: 95% reduction on all non-VOID/non-bypass-invuln damage (effective HP = 200,000)
 *   - Divine Punishment: 5.0x multiplier on ALL damage types
 *   - Magic Vulnerability (Lv1..Lv5): (5.0 * level)x multiplier on magic damage (including Poison V & Wither V!)
 *   - Combined multiplier is multiplicative: e.g. base 10 * Lv5(25x) * DivinePunishment(5x) = 1,250 damage
 *   - Sephira Halo / Six Wings reward gear: 35% magic damage mitigation per piece (max 70%)
 *   - Seraphic Aegis Potion (Lv1..Lv3): multiplicative 99% damage reduction per level (0.01^level)
 *   - Seraphic Vitality Potion (Lv1..Lv3): healing multiplier of (5.0 * level)x
 *   - Seraphic Might Potion (Lv1..Lv3): outgoing attack damage multiplier of (5.0 * level)x
 */
public final class SephiraDamageCalculator {
    public static final float SEPHIRA_DAMAGE_TAKEN_MULTIPLIER = 0.05f;
    public static final float DIVINE_PUNISHMENT_MULTIPLIER = 5.0f;
    public static final float MAGIC_VULNERABILITY_PER_LEVEL = 5.0f;
    public static final int MAX_MAGIC_VULNERABILITY_LEVEL = 5;
    public static final float SERAPHIM_GEAR_MAGIC_REDUCTION_PER_PIECE = 0.35f;

    public static final double SERAPHIC_AEGIS_REMAINING_PER_LEVEL = 0.01d; // 99% reduction per level
    public static final int MAX_SERAPHIC_AEGIS_LEVEL = 3;
    public static final float SERAPHIC_VITALITY_HEAL_PER_LEVEL = 5.0f;
    public static final int MAX_SERAPHIC_VITALITY_LEVEL = 3;
    public static final float SERAPHIC_MIGHT_ATTACK_PER_LEVEL = 5.0f;
    public static final int MAX_SERAPHIC_MIGHT_LEVEL = 3;

    private SephiraDamageCalculator() {}

    public static float applySephiraPassiveReduction(float incomingAmount, boolean bypassesInvulnerability) {
        if (bypassesInvulnerability || incomingAmount <= 0.0f) {
            return incomingAmount;
        }
        return incomingAmount * SEPHIRA_DAMAGE_TAKEN_MULTIPLIER;
    }

    /**
     * Applies Seraphic Aegis multiplicative 99% reduction per level (max Lv3):
     *  - Lv1: 99% reduction (x 0.01)
     *  - Lv2: 99.99% reduction (x 0.0001)
     *  - Lv3: 99.9999% reduction (x 0.000001)
     */
    public static float applySeraphicAegisReduction(float incomingAmount, int aegisLevel, boolean bypassesInvulnerability) {
        if (bypassesInvulnerability || incomingAmount <= 0.0f || aegisLevel <= 0) {
            return incomingAmount;
        }
        int clampedLevel = Math.min(aegisLevel, MAX_SERAPHIC_AEGIS_LEVEL);
        double multiplier = Math.pow(SERAPHIC_AEGIS_REMAINING_PER_LEVEL, clampedLevel);
        return (float) (incomingAmount * multiplier);
    }

    /**
     * Applies Seraphic Vitality healing multiplier (5x * level, max Lv3 -> 15x).
     */
    public static float computeModifiedHealing(float baseHealAmount, int vitalityLevel) {
        if (baseHealAmount <= 0.0f || vitalityLevel <= 0) {
            return baseHealAmount;
        }
        int clampedLevel = Math.min(vitalityLevel, MAX_SERAPHIC_VITALITY_LEVEL);
        return baseHealAmount * (SERAPHIC_VITALITY_HEAL_PER_LEVEL * clampedLevel);
    }

    /**
     * Applies Seraphic Might outgoing attack damage multiplier (5x * level, max Lv3 -> 15x).
     */
    public static float computeModifiedAttackDamage(float baseDamage, int mightLevel) {
        if (baseDamage <= 0.0f || mightLevel <= 0) {
            return baseDamage;
        }
        int clampedLevel = Math.min(mightLevel, MAX_SERAPHIC_MIGHT_LEVEL);
        return baseDamage * (SERAPHIC_MIGHT_ATTACK_PER_LEVEL * clampedLevel);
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
     * @param magicVulnerabilityLevel  1..5 if target has Magic Vulnerability, 0 if none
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
            int clampedLevel = Math.min(magicVulnerabilityLevel, MAX_MAGIC_VULNERABILITY_LEVEL);
            amount *= (MAGIC_VULNERABILITY_PER_LEVEL * clampedLevel);
        }

        // Step 3: Sephira Halo / Six Wings reward equipment mitigates incoming magic damage
        if (isMagicSource && seraphimGearPieces > 0) {
            float reduction = Math.min(0.70f, seraphimGearPieces * SERAPHIM_GEAR_MAGIC_REDUCTION_PER_PIECE);
            amount *= (1.0f - reduction);
        }

        return amount;
    }
}
