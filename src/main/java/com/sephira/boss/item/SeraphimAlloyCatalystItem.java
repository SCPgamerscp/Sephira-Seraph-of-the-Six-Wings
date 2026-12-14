package com.sephira.boss.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 熾天の金鉄触媒 (Seraphim Electrum Catalyst)
 * 金塊と鉄塊からクラフトするポーション醸造素材。
 * 醸造台で「奇妙なポーション」と組み合わせることで「熾天の守護ポーション（99%ダメージ軽減＋回復力5倍）」を醸造できる。
 */
public class SeraphimAlloyCatalystItem extends Item {
    public SeraphimAlloyCatalystItem() {
        super(new Item.Properties().rarity(Rarity.RARE).fireResistant());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sephira_boss.catalyst_1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.sephira_boss.catalyst_2").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
