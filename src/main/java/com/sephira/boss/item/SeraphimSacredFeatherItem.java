package com.sephira.boss.item;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.block.GoldenAltarBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 熾天使の聖羽 (Seraphim's Sacred Feather)
 * - 黄金の祭壇へ右クリック: セフィーラを降臨させる
 * - 空中でスニーク＋右クリック: 現在地の上空に直接セフィーラを降臨させる
 * - 通常右クリック: 最寄りの「雲上の至聖所」の座標を探知する
 */
public class SeraphimSacredFeatherItem extends Item {
    public static final TagKey<Structure> SANCTUARY_TAG =
            TagKey.create(Registries.STRUCTURE, new ResourceLocation(SephiraBossMod.MOD_ID, "sanctuary"));

    public SeraphimSacredFeatherItem() {
        super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            if (player.isShiftKeyDown()) {
                double sx = player.getX() + player.getLookAngle().x * 10.0D;
                double sy = player.getY() + 8.0D;
                double sz = player.getZ() + player.getLookAngle().z * 10.0D;
                if (GoldenAltarBlock.summonSephiraAt(sl, sx, sy, sz, player)) {
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(this, 60);
                }
            } else {
                BlockPos found = sl.findNearestMapStructure(SANCTUARY_TAG, player.blockPosition(), 100, false);
                if (found != null) {
                    player.sendSystemMessage(Component.translatable("message.sephira_boss.sanctuary_found", found.getX(), 186, found.getZ())
                            .withStyle(ChatFormatting.GOLD));
                } else {
                    player.sendSystemMessage(Component.translatable("message.sephira_boss.sanctuary_not_found")
                            .withStyle(ChatFormatting.YELLOW));
                }
                player.getCooldowns().addCooldown(this, 40);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sephira_boss.sacred_feather_1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.sephira_boss.sacred_feather_2").withStyle(ChatFormatting.GRAY));
    }
}
