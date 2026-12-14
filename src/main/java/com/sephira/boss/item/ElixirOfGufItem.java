package com.sephira.boss.item;

import com.sephira.boss.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * ガフの聖杯霊薬 (Elixir of Guf)
 * ガフの欠片からクラフトする専用霊薬。全有害デバフ（天罰・魔法脆弱・毒V・ウィザーV等）を即時解除し、
 * 90秒間の「ガフの加護」（天罰・魔法脆弱・スタン・毒・ウィザー完全耐性）を付与する。
 */
public class ElixirOfGufItem extends Item {
    public ElixirOfGufItem() {
        super(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 24;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            List<MobEffect> toRemove = new ArrayList<>();
            for (MobEffectInstance inst : entity.getActiveEffects()) {
                if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(inst.getEffect());
                }
            }
            for (MobEffect eff : toRemove) {
                entity.removeEffect(eff);
            }
            // Grant 90 seconds (1800 ticks) of Guf Blessing!
            entity.addEffect(new MobEffectInstance(ModEffects.GUF_BLESSING.get(), 1800, 0, false, true, true));
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.4f, 1.4f);
        }
        if (entity instanceof Player player && !player.isCreative()) {
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sephira_boss.elixir_1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.sephira_boss.elixir_2").withStyle(ChatFormatting.GREEN));
    }
}
