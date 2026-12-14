package com.sephira.boss.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * セフィーラの光輪 (Helmet) / セフィーラの六翼 (Chestplate)
 * クリエイティブに近い高速飛行、火炎・落下ダメージ無効、魔法ダメージ軽減（1部位35%、2部位70%）を付与。
 */
public class SephiraArmorItem extends ArmorItem {
    public SephiraArmorItem(Type type) {
        super(SeraphimArmorMaterial.SEPHIRA, type, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sephira_boss.seraph_gear_1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.sephira_boss.seraph_gear_2").withStyle(ChatFormatting.AQUA));
    }
}
