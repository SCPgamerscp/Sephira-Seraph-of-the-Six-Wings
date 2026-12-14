package com.sephira.boss.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * スタン (Stun)
 * 移動速度0・ジャンプ不可・攻撃およびアイテム使用不可。極太落雷で天罰と同時に付与される。
 */
public class StunEffect extends MobEffect {
    public static final String MOVE_LOCK_UUID = "d3a81f4c-5b20-48e1-932a-710c2e9f8811";
    public static final String ATTACK_LOCK_UUID = "91e47b12-8a45-4c32-b91e-24c890a34102";

    public StunEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFE066);
        this.addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                MOVE_LOCK_UUID,
                -1.0D,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );
        this.addAttributeModifier(
                Attributes.ATTACK_SPEED,
                ATTACK_LOCK_UUID,
                -1.0D,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );
    }
}
