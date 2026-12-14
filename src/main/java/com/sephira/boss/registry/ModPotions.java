package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 新規ポーション登録クラス（すべてLv1〜Lv3、通常3分／延長8分）：
 * 1. 熾天の守護ポーション：
 *    - Lv 1: 熾天の絶対守護 I (99%軽減) + 熾天の再生増幅 I (回復力5倍)
 *    - Lv 2: 熾天の絶対守護 II (99.99%軽減) + 熾天の再生増幅 II (回復力10倍)
 *    - Lv 3: 熾天の絶対守護 III (99.9999%軽減) + 熾天の再生増幅 III (回復力15倍)
 * 2. 熾天の剛力ポーション：
 *    - Lv 1: 熾天の剛力 I (攻撃力5倍)
 *    - Lv 2: 熾天の剛力 II (攻撃力10倍)
 *    - Lv 3: 熾天の剛力 III (攻撃力15倍)
 */
public class ModPotions {
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(ForgeRegistries.POTIONS, SephiraBossMod.MOD_ID);

    private static final int DURATION_NORMAL = 20 * 180; // 3:00
    private static final int DURATION_LONG = 20 * 480;   // 8:00

    // --- 熾天の守護ポーション (99%乗算軽減 + 回復力5倍×Lv) ---
    public static final RegistryObject<Potion> SERAPHIC_AEGIS_I =
            POTIONS.register("seraphic_aegis_1", () -> new Potion(
                    "seraphic_aegis_1",
                    new MobEffectInstance(ModEffects.SERAPHIC_AEGIS.get(), DURATION_NORMAL, 0),
                    new MobEffectInstance(ModEffects.SERAPHIC_VITALITY.get(), DURATION_NORMAL, 0)
            ));

    public static final RegistryObject<Potion> SERAPHIC_AEGIS_I_LONG =
            POTIONS.register("seraphic_aegis_1_long", () -> new Potion(
                    "seraphic_aegis_1",
                    new MobEffectInstance(ModEffects.SERAPHIC_AEGIS.get(), DURATION_LONG, 0),
                    new MobEffectInstance(ModEffects.SERAPHIC_VITALITY.get(), DURATION_LONG, 0)
            ));

    public static final RegistryObject<Potion> SERAPHIC_AEGIS_II =
            POTIONS.register("seraphic_aegis_2", () -> new Potion(
                    "seraphic_aegis_2",
                    new MobEffectInstance(ModEffects.SERAPHIC_AEGIS.get(), DURATION_NORMAL, 1),
                    new MobEffectInstance(ModEffects.SERAPHIC_VITALITY.get(), DURATION_NORMAL, 1)
            ));

    public static final RegistryObject<Potion> SERAPHIC_AEGIS_II_LONG =
            POTIONS.register("seraphic_aegis_2_long", () -> new Potion(
                    "seraphic_aegis_2",
                    new MobEffectInstance(ModEffects.SERAPHIC_AEGIS.get(), DURATION_LONG, 1),
                    new MobEffectInstance(ModEffects.SERAPHIC_VITALITY.get(), DURATION_LONG, 1)
            ));

    public static final RegistryObject<Potion> SERAPHIC_AEGIS_III =
            POTIONS.register("seraphic_aegis_3", () -> new Potion(
                    "seraphic_aegis_3",
                    new MobEffectInstance(ModEffects.SERAPHIC_AEGIS.get(), DURATION_NORMAL, 2),
                    new MobEffectInstance(ModEffects.SERAPHIC_VITALITY.get(), DURATION_NORMAL, 2)
            ));

    public static final RegistryObject<Potion> SERAPHIC_AEGIS_III_LONG =
            POTIONS.register("seraphic_aegis_3_long", () -> new Potion(
                    "seraphic_aegis_3",
                    new MobEffectInstance(ModEffects.SERAPHIC_AEGIS.get(), DURATION_LONG, 2),
                    new MobEffectInstance(ModEffects.SERAPHIC_VITALITY.get(), DURATION_LONG, 2)
            ));

    // --- 熾天の剛力ポーション (攻撃力5倍×Lv) ---
    public static final RegistryObject<Potion> SERAPHIC_MIGHT_I =
            POTIONS.register("seraphic_might_1", () -> new Potion(
                    "seraphic_might_1",
                    new MobEffectInstance(ModEffects.SERAPHIC_MIGHT.get(), DURATION_NORMAL, 0)
            ));

    public static final RegistryObject<Potion> SERAPHIC_MIGHT_I_LONG =
            POTIONS.register("seraphic_might_1_long", () -> new Potion(
                    "seraphic_might_1",
                    new MobEffectInstance(ModEffects.SERAPHIC_MIGHT.get(), DURATION_LONG, 0)
            ));

    public static final RegistryObject<Potion> SERAPHIC_MIGHT_II =
            POTIONS.register("seraphic_might_2", () -> new Potion(
                    "seraphic_might_2",
                    new MobEffectInstance(ModEffects.SERAPHIC_MIGHT.get(), DURATION_NORMAL, 1)
            ));

    public static final RegistryObject<Potion> SERAPHIC_MIGHT_II_LONG =
            POTIONS.register("seraphic_might_2_long", () -> new Potion(
                    "seraphic_might_2",
                    new MobEffectInstance(ModEffects.SERAPHIC_MIGHT.get(), DURATION_LONG, 1)
            ));

    public static final RegistryObject<Potion> SERAPHIC_MIGHT_III =
            POTIONS.register("seraphic_might_3", () -> new Potion(
                    "seraphic_might_3",
                    new MobEffectInstance(ModEffects.SERAPHIC_MIGHT.get(), DURATION_NORMAL, 2)
            ));

    public static final RegistryObject<Potion> SERAPHIC_MIGHT_III_LONG =
            POTIONS.register("seraphic_might_3_long", () -> new Potion(
                    "seraphic_might_3",
                    new MobEffectInstance(ModEffects.SERAPHIC_MIGHT.get(), DURATION_LONG, 2)
            ));
}
