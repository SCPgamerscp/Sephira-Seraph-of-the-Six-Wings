package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.effect.DivinePunishmentEffect;
import com.sephira.boss.effect.GufBlessingEffect;
import com.sephira.boss.effect.MagicVulnerabilityEffect;
import com.sephira.boss.effect.SeraphicAegisEffect;
import com.sephira.boss.effect.SeraphicMightEffect;
import com.sephira.boss.effect.SeraphicVitalityEffect;
import com.sephira.boss.effect.StunEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SephiraBossMod.MOD_ID);

    public static final RegistryObject<MobEffect> MAGIC_VULNERABILITY =
            MOB_EFFECTS.register("magic_vulnerability", MagicVulnerabilityEffect::new);

    public static final RegistryObject<MobEffect> DIVINE_PUNISHMENT =
            MOB_EFFECTS.register("divine_punishment", DivinePunishmentEffect::new);

    public static final RegistryObject<MobEffect> STUN =
            MOB_EFFECTS.register("stun", StunEffect::new);

    public static final RegistryObject<MobEffect> GUF_BLESSING =
            MOB_EFFECTS.register("guf_blessing", GufBlessingEffect::new);

    public static final RegistryObject<MobEffect> SERAPHIC_AEGIS =
            MOB_EFFECTS.register("seraphic_aegis", SeraphicAegisEffect::new);

    public static final RegistryObject<MobEffect> SERAPHIC_VITALITY =
            MOB_EFFECTS.register("seraphic_vitality", SeraphicVitalityEffect::new);

    public static final RegistryObject<MobEffect> SERAPHIC_MIGHT =
            MOB_EFFECTS.register("seraphic_might", SeraphicMightEffect::new);
}
