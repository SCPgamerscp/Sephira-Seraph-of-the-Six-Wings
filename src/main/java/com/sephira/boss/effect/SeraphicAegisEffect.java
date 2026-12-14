package com.sephira.boss.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 熾天の絶対守護 (Seraphic Aegis)
 * 最大レベル3。レベルごとに被ダメージを乗算で99%軽減する：
 *  - Lv 1: 99%軽減（被ダメージ 1%）
 *  - Lv 2: 99.99%軽減（被ダメージ 0.01%）
 *  - Lv 3: 99.9999%軽減（被ダメージ 0.0001%）
 */
public class SeraphicAegisEffect extends MobEffect {
    public SeraphicAegisEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFD966);
    }
}
