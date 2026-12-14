package com.sephira.boss.block;

import com.sephira.boss.entity.SephiraEntity;
import com.sephira.boss.registry.ModEntities;
import com.sephira.boss.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 黄金の祭壇 (Golden Altar)
 * 「雲上の至聖所」中央に配置される召喚台座。
 * 『熾天使の聖羽』を右クリックで捧げると黄金のガフの扉が開き、六翼の熾天使セフィーラが降臨する。
 */
public class GoldenAltarBlock extends Block {
    public GoldenAltarBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .strength(12.0f, 1200.0f)
                .sound(SoundType.METAL)
                .lightLevel(state -> 15)
                .requiresCorrectToolForDrops());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(ModItems.SERAPHIM_SACRED_FEATHER.get())) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.sephira_boss.altar_hint").withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (level instanceof ServerLevel sl) {
            if (summonSephiraAt(sl, pos.getX() + 0.5D, pos.getY() + 7.5D, pos.getZ() + 0.5D, player)) {
                if (!player.isCreative()) {
                    held.shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static boolean summonSephiraAt(ServerLevel sl, double x, double y, double z, Player summoner) {
        // Prevent accidental double-summon right next to an already active Sephira
        AABB check = new AABB(x - 64, y - 64, z - 64, x + 64, y + 64, z + 64);
        if (!sl.getEntitiesOfClass(SephiraEntity.class, check, e -> e.isAlive()).isEmpty()) {
            summoner.displayClientMessage(Component.translatable("message.sephira_boss.already_active").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        SephiraEntity sephira = ModEntities.SEPHIRA.get().create(sl);
        if (sephira == null) return false;
        sephira.moveTo(x, y, z, summoner.getYRot() + 180.0f, 0.0f);
        sl.addFreshEntity(sephira);

        sl.playSound(null, x, y, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 3.5f, 1.35f);
        sl.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.5f, 1.0f);
        sl.sendParticles(ParticleTypes.FLASH, x, y + 1.5, z, 4, 0.5, 0.5, 0.5, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, x, y + 1.5, z, 110, 3.5, 3.5, 3.5, 0.22);

        for (ServerPlayer p : java.util.List.copyOf(sl.players())) {
            if (p.distanceToSqr(x, y, z) <= 128.0D * 128.0D) {
                p.sendSystemMessage(Component.translatable("message.sephira_boss.summoned").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
        return true;
    }
}
