package com.sephira.boss.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * ループ再生・フェードイン／フェードアウト対応のセフィーラ専用戦闘BGMインスタンス。
 */
public class SephiraBossMusicSound extends AbstractTickableSoundInstance {
    private static final float MAX_VOLUME = 0.85f;
    private static final float FADE_IN_STEP = 0.04f;
    private static final float FADE_OUT_STEP = 0.05f;

    private boolean fadingOut = false;

    public SephiraBossMusicSound(SoundEvent soundEvent) {
        super(soundEvent, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.volume = 0.05f;
        this.pitch = 1.0f;
        this.attenuation = Attenuation.NONE;
        this.relative = true;
        this.x = 0.0D;
        this.y = 0.0D;
        this.z = 0.0D;
    }

    public void startFadeOut() {
        this.fadingOut = true;
    }

    public boolean isFadingOut() {
        return this.fadingOut;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (this.fadingOut) {
            this.volume -= FADE_OUT_STEP;
            if (this.volume <= 0.01f) {
                this.volume = 0.0f;
                this.stop();
            }
        } else if (this.volume < MAX_VOLUME) {
            this.volume = Math.min(MAX_VOLUME, this.volume + FADE_IN_STEP);
        }
    }
}
