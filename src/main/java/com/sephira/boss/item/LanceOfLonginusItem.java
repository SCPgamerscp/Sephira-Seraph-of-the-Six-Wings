package com.sephira.boss.item;

import com.sephira.boss.combat.SephiraCombatEvents;
import com.sephira.boss.entity.LonginusSpearEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 聖槍ロンギヌス（レプリカ）(Lance of Longinus - Replica)
 * 魔法・近接武器：右クリックで前方（またはスニーク時は周囲）半径10ブロックの地面から
 * 無数の聖槍を突き出し、魔法ダメージ10＋魔法脆弱デバフを付与する。
 */
public class LanceOfLonginusItem extends SwordItem {
    public LanceOfLonginusItem() {
        super(Tiers.NETHERITE, 10, -2.2f, new Item.Properties().durability(4096).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide) {
            SephiraCombatEvents.applyMagicVulnerabilityStack(target, 600);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            Vec3 center = player.isShiftKeyDown()
                    ? player.position()
                    : player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(8.0D));

            // Spawn 12 piercing Longinus spears across radius 10 blocks (10 magic dmg + Magic Vulnerability!)
            for (int i = 0; i < 12; i++) {
                double ang = (Math.PI * 2.0D * i) / 12.0D + sl.random.nextDouble() * 0.4D;
                double r = i == 0 ? 0.5D : (2.2D + sl.random.nextDouble() * 7.8D);
                double sx = center.x + Math.cos(ang) * r;
                double sz = center.z + Math.sin(ang) * r;
                double sy = findGroundY(sl, sx, sz, player.getY());
                sl.addFreshEntity(new LonginusSpearEntity(sl, player, sx, sy, sz, true));
            }
            sl.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.8f, 0.75f);
            player.getCooldowns().addCooldown(this, 60); // 3.0s cooldown
            stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private double findGroundY(ServerLevel sl, double x, double z, double fallbackY) {
        BlockPos start = BlockPos.containing(x, Math.min(sl.getMaxBuildHeight() - 2, fallbackY + 4), z);
        for (int dy = 0; dy <= 24; dy++) {
            BlockPos check = start.below(dy);
            if (!sl.getBlockState(check).isAir() && sl.getBlockState(check.above()).isAir()) {
                return check.getY() + 1.0D;
            }
        }
        int hm = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        return Math.abs(hm - fallbackY) <= 24 ? hm : fallbackY;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sephira_boss.longinus_1").withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.sephira_boss.longinus_2").withStyle(ChatFormatting.GOLD));
    }
}
