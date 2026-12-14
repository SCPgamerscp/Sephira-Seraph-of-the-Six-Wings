package com.sephira.boss.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * ガフの加護 (Guf Blessing)
 * ガフの欠片からクラフトする霊薬で付与。天罰・魔法脆弱・スタン・毒・ウィザーへの完全耐性を与える。
 */
public class GufBlessingEffect extends MobEffect {
    public GufBlessingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFF2A6);
    }
}
