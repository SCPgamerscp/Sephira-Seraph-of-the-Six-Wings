package com.sephira.boss.combat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies exact spec math from Sephira_Boss_Spec.md Section 1 & Section 3 plus new potion effects:
 *  - Sephira permanent 95% damage reduction (except BYPASSES_INVULNERABILITY)
 *  - Multiplicative damage scaling table for Lance of Longinus (base 10), Sun Strike (base 15), and God Spark (base 20/tick)
 *  - Sephira Halo / Six Wings magic resistance mitigation
 *  - Seraphic Aegis potion: multiplicative 99% damage reduction per level
 *  - Seraphic Vitality potion: 5x * level healing multiplier at every level
 *  - Seraphic Might potion: 5x * level attack damage multiplier at every level
 */
class SephiraDamageCalculatorTest {

    @Test
    void testSephiraNinetyFivePercentReduction() {
        assertEquals(5.0f, SephiraDamageCalculator.applySephiraPassiveReduction(100.0f, false), 1e-4f);
        assertEquals(0.5f, SephiraDamageCalculator.applySephiraPassiveReduction(10.0f, false), 1e-4f);
        // /kill and VOID bypasses invulnerability and must NOT be reduced
        assertEquals(Float.MAX_VALUE, SephiraDamageCalculator.applySephiraPassiveReduction(Float.MAX_VALUE, true), 1e-4f);
    }

    @Test
    void testLonginusSpecDamageTable() {
        // Base 10 magic damage table from Sephira_Boss_Spec.md Section 3
        assertEquals(10.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 0, true, 0), 1e-4f);
        assertEquals(50.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, true, 0, true, 0), 1e-4f);
        assertEquals(50.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 1, true, 0), 1e-4f);
        assertEquals(250.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, true, 1, true, 0), 1e-4f);
        assertEquals(100.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 2, true, 0), 1e-4f);
        assertEquals(500.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, true, 2, true, 0), 1e-4f);
        assertEquals(150.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 3, true, 0), 1e-4f);
        assertEquals(750.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, true, 3, true, 0), 1e-4f);
        assertEquals(250.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 5, true, 0), 1e-4f);
        assertEquals(1250.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, true, 5, true, 0), 1e-4f);
    }

    @Test
    void testSunStrikeAndGodSparkMultipliers() {
        // Sun Strike base 15 + Lv1(5x) + Divine Punishment(5x) = 375 per spec Section 4.6
        assertEquals(375.0f, SephiraDamageCalculator.computeModifiedTargetDamage(15f, true, 1, true, 0), 1e-4f);
        // God Spark base 20/tick + Lv5(25x) + Divine Punishment(5x) = 2500/tick
        assertEquals(2500.0f, SephiraDamageCalculator.computeModifiedTargetDamage(20f, true, 5, true, 0), 1e-4f);
        // Physical damage ignores Magic Vulnerability but still takes 5x from Divine Punishment
        assertEquals(50.0f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, true, 5, false, 0), 1e-4f);
    }

    @Test
    void testSeraphimRewardGearMagicMitigation() {
        // 1 piece = 35% reduction -> 65% taken; 2 pieces (Halo + Wings) = 70% reduction -> 30% taken
        assertEquals(65.0f, SephiraDamageCalculator.computeModifiedTargetDamage(100f, false, 0, true, 1), 1e-4f);
        assertEquals(30.0f, SephiraDamageCalculator.computeModifiedTargetDamage(100f, false, 0, true, 2), 1e-4f);
    }

    @Test
    void testSeraphicAegisMultiplicative99PercentReduction() {
        // Lv1: 99% reduction -> 1% remaining
        assertEquals(10_000.0f, SephiraDamageCalculator.applySeraphicAegisReduction(1_000_000.0f, 1, false), 1e-3f);
        // Lv2: 99% of 99% -> 0.01% remaining (99.99% reduction)
        assertEquals(100.0f, SephiraDamageCalculator.applySeraphicAegisReduction(1_000_000.0f, 2, false), 1e-4f);
        // Lv3: 99% of 99% of 99% -> 0.0001% remaining (99.9999% reduction)
        assertEquals(1.0f, SephiraDamageCalculator.applySeraphicAegisReduction(1_000_000.0f, 3, false), 1e-5f);
        // Higher command-applied levels continue scaling beyond the brewing tiers.
        assertEquals(0.0001f, SephiraDamageCalculator.applySeraphicAegisReduction(1_000_000.0f, 5, false), 1e-8f);
        // Bypass invulnerability (/kill) is not reduced
        assertEquals(1_000_000.0f, SephiraDamageCalculator.applySeraphicAegisReduction(1_000_000.0f, 3, true), 1e-3f);
    }

    @Test
    void testSeraphicVitalityAndMightMultipliers() {
        // Healing: 5x * level at every level
        assertEquals(20.0f, SephiraDamageCalculator.computeModifiedHealing(4.0f, 1), 1e-4f);
        assertEquals(40.0f, SephiraDamageCalculator.computeModifiedHealing(4.0f, 2), 1e-4f);
        assertEquals(60.0f, SephiraDamageCalculator.computeModifiedHealing(4.0f, 3), 1e-4f);
        assertEquals(100.0f, SephiraDamageCalculator.computeModifiedHealing(4.0f, 5), 1e-4f);

        // Attack Damage: 5x * level at every level
        assertEquals(50.0f, SephiraDamageCalculator.computeModifiedAttackDamage(10.0f, 1), 1e-4f);
        assertEquals(100.0f, SephiraDamageCalculator.computeModifiedAttackDamage(10.0f, 2), 1e-4f);
        assertEquals(150.0f, SephiraDamageCalculator.computeModifiedAttackDamage(10.0f, 3), 1e-4f);
        assertEquals(250.0f, SephiraDamageCalculator.computeModifiedAttackDamage(10.0f, 5), 1e-4f);
    }

    @Test
    void testMagicVulnerabilityBeyondLevelFive() {
        assertEquals(Integer.MAX_VALUE, SephiraDamageCalculator.levelFromAmplifier(Integer.MAX_VALUE));
        assertEquals(5, SephiraDamageCalculator.stackedMagicVulnerabilityAmplifier(4, 1));
        assertEquals(7, SephiraDamageCalculator.stackedMagicVulnerabilityAmplifier(-1, 8));
        assertEquals(127, SephiraDamageCalculator.stackedMagicVulnerabilityAmplifier(127, Integer.MAX_VALUE));
        assertEquals(180, SephiraDamageCalculator.stackedMagicVulnerabilityAmplifier(180, 1));
        assertEquals(300f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 6, true, 0));
        assertEquals(10f, SephiraDamageCalculator.computeModifiedTargetDamage(10f, false, 6, false, 0));
    }
}
