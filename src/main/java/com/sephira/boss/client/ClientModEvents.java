package com.sephira.boss.client;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SephiraBossMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientModEvents {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SEPHIRA.get(), SephiraRenderer::new);
        event.registerEntityRenderer(ModEntities.ANGEL_BEAM.get(), AngelBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.LONGINUS_SPEAR.get(), LonginusSpearRenderer::new);
        event.registerEntityRenderer(ModEntities.DIVINE_LIGHTNING.get(), DivineLightningRenderer::new);
        event.registerEntityRenderer(ModEntities.CORRUPT_ORB.get(), CorruptOrbRenderer::new);
        event.registerEntityRenderer(ModEntities.SUN_STRIKE.get(), SunStrikeRenderer::new);
        event.registerEntityRenderer(ModEntities.GOD_SPARK.get(), GodSparkRenderer::new);
    }
}
