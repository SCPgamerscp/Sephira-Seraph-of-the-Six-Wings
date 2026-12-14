package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.entity.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SephiraBossMod.MOD_ID);

    public static final RegistryObject<EntityType<SephiraEntity>> SEPHIRA =
            ENTITY_TYPES.register("sephira", () -> EntityType.Builder.of(SephiraEntity::new, MobCategory.MONSTER)
                    .sized(1.4f, 3.1f)
                    .fireImmune()
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build("sephira"));

    public static final RegistryObject<EntityType<AngelBeamEntity>> ANGEL_BEAM =
            ENTITY_TYPES.register("angel_beam", () -> EntityType.Builder.<AngelBeamEntity>of(AngelBeamEntity::new, MobCategory.MISC)
                    .sized(1.5f, 1.5f)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("angel_beam"));

    public static final RegistryObject<EntityType<LonginusSpearEntity>> LONGINUS_SPEAR =
            ENTITY_TYPES.register("longinus_spear", () -> EntityType.Builder.<LonginusSpearEntity>of(LonginusSpearEntity::new, MobCategory.MISC)
                    .sized(1.2f, 4.5f)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("longinus_spear"));

    public static final RegistryObject<EntityType<DivineLightningEntity>> DIVINE_LIGHTNING =
            ENTITY_TYPES.register("divine_lightning", () -> EntityType.Builder.<DivineLightningEntity>of(DivineLightningEntity::new, MobCategory.MISC)
                    .sized(3.5f, 12.0f)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("divine_lightning"));

    public static final RegistryObject<EntityType<CorruptOrbEntity>> CORRUPT_ORB =
            ENTITY_TYPES.register("corrupt_orb", () -> EntityType.Builder.<CorruptOrbEntity>of(CorruptOrbEntity::new, MobCategory.MISC)
                    .sized(0.7f, 0.7f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("corrupt_orb"));

    public static final RegistryObject<EntityType<SunStrikeEntity>> SUN_STRIKE =
            ENTITY_TYPES.register("sun_strike", () -> EntityType.Builder.<SunStrikeEntity>of(SunStrikeEntity::new, MobCategory.MISC)
                    .sized(2.6f, 24.0f)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .build("sun_strike"));

    public static final RegistryObject<EntityType<GodSparkEntity>> GOD_SPARK =
            ENTITY_TYPES.register("god_spark", () -> EntityType.Builder.<GodSparkEntity>of(GodSparkEntity::new, MobCategory.MISC)
                    .sized(2.5f, 2.5f)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(14)
                    .updateInterval(1)
                    .build("god_spark"));
}
