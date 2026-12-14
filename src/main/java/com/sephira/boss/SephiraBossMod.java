package com.sephira.boss;

import com.mojang.logging.LogUtils;
import com.sephira.boss.entity.SephiraEntity;
import com.sephira.boss.network.ModNetwork;
import com.sephira.boss.recipe.SephiraBrewingRecipes;
import com.sephira.boss.registry.*;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(SephiraBossMod.MOD_ID)
public class SephiraBossMod {
    public static final String MOD_ID = "sephira_boss";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SephiraBossMod() {
        GeckoLib.initialize();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModEffects.MOB_EFFECTS.register(modBus);
        ModPotions.POTIONS.register(modBus);
        ModSounds.SOUND_EVENTS.register(modBus);
        ModCreativeTabs.CREATIVE_TABS.register(modBus);
        ModStructures.STRUCTURE_TYPES.register(modBus);
        ModStructures.STRUCTURE_PIECES.register(modBus);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onEntityAttributes);

        LOGGER.info("Loaded Sephira: Seraph of the Six Wings Boss Mod (Forge 1.20.1 / GeckoLib 4)");
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            SephiraBrewingRecipes.register();
        });
    }

    private void onEntityAttributes(final EntityAttributeCreationEvent event) {
        event.put(ModEntities.SEPHIRA.get(), SephiraEntity.createAttributes().build());
    }
}
