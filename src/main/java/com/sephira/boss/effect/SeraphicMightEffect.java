package com.sephira.boss.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 熾天の剛力 (Seraphic Might)
 * 最大レベル3。与える攻撃ダメージを「5倍 × レベル」に増幅する：
 *  - Lv 1: 攻撃力 5倍
 *  - Lv 2: 攻撃力 10倍
 *  - Lv 3: 攻撃力 15倍
 */
public class SeraphicMightEffect extends MobEffect {
    public SeraphicMightEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF4B3E);
    }
}
