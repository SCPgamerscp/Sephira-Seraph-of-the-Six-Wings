package com.sephira.boss.client;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * セフィーラ戦闘BGM制御マネージャ：
 *  - 第1・第2フェーズ（HP 100%〜25%）：「天のラッパが鳴り渡る時」（bgm.phase1）
 *  - 第3フェーズ（HP 25%〜0%）：「怒りの日（ヴェルディ・レクイエム）」（bgm.phase3）へシームレス切替
 *  - 再生中はバニラBGMを停止し、撃破・離脱・ログアウト時はスムーズにフェードアウトする。
 */
@Mod.EventBusSubscriber(modid = SephiraBossMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SephiraBossMusicManager {
    private static SephiraBossMusicSound currentMusic = null;
    private static int currentTrackTier = 0; // 0 = none, 1 = phase1/2, 3 = phase3

    private SephiraBossMusicManager() {}

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopImmediately();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            stopImmediately();
            return;
        }
        if (mc.isPaused()) return;

        boolean bossActive = ClientSkyState.isServerActive();
        if (!bossActive) {
            if (currentMusic != null && !currentMusic.isFadingOut()) {
                currentMusic.startFadeOut();
            }
            if (currentMusic != null && currentMusic.isStopped()) {
                currentMusic = null;
                currentTrackTier = 0;
            }
            return;
        }

        // Prevent vanilla background music from overlapping with Sephira's battle BGM
        mc.getMusicManager().stopPlaying();

        int desiredTier = ClientSkyState.getPhase() >= 3 ? 3 : 1;
        boolean needStart = currentMusic == null
                || currentMusic.isStopped()
                || currentMusic.isFadingOut()
                || currentTrackTier != desiredTier
                || !mc.getSoundManager().isActive(currentMusic);

        if (needStart) {
            if (currentMusic != null && !currentMusic.isStopped()) {
                currentMusic.startFadeOut();
            }
            SoundEvent nextSound = desiredTier == 3
                    ? ModSounds.BGM_PHASE3.get()
                    : ModSounds.BGM_PHASE1.get();
            SephiraBossMusicSound nextInstance = new SephiraBossMusicSound(nextSound);
            mc.getSoundManager().play(nextInstance);
            currentMusic = nextInstance;
            currentTrackTier = desiredTier;
        }
    }

    private static void stopImmediately() {
        if (currentMusic != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getSoundManager() != null) {
                mc.getSoundManager().stop(currentMusic);
            }
            currentMusic = null;
        }
        currentTrackTier = 0;
    }
}
