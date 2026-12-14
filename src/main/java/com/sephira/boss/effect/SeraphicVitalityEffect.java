package com.sephira.boss.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 熾天の再生増幅 (Seraphic Vitality)
 * 最大レベル3。受けるすべての回復量を「5倍 × レベル」に増幅する：
 *  - Lv 1: 回復力 5倍
 *  - Lv 2: 回復力 10倍
 *  - Lv 3: 回復力 15倍
 */
public class SeraphicVitalityEffect extends MobEffect {
    public SeraphicVitalityEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF7EB6);
    }
}
