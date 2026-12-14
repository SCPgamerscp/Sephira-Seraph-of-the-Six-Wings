package com.sephira.boss.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 天罰 (Divine Punishment)
 * 受けるすべてのダメージ（物理・魔法・爆発・状態異常）を5倍にする。
 * 魔法脆弱デバフと乗算で重複する。
 */
public class DivinePunishmentEffect extends MobEffect {
    public DivinePunishmentEffect() {
        super(MobEffectCategory.HARMFUL, 0xF5B82E);
    }
}
