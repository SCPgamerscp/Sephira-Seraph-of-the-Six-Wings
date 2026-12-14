package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * セフィーラ戦闘BGMサウンド登録：
 *  - bgm.phase1: 天のラッパが鳴り渡る時（第1・第2フェーズ）
 *  - bgm.phase3: 怒りの日 / ヴェルディ・レクイエム（第3フェーズ・最終局面）
 */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SephiraBossMod.MOD_ID);

    public static final RegistryObject<SoundEvent> BGM_PHASE1 =
            SOUND_EVENTS.register("bgm.phase1",
                    () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(SephiraBossMod.MOD_ID, "bgm.phase1")));

    public static final RegistryObject<SoundEvent> BGM_PHASE3 =
            SOUND_EVENTS.register("bgm.phase3",
                    () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(SephiraBossMod.MOD_ID, "bgm.phase3")));
}
