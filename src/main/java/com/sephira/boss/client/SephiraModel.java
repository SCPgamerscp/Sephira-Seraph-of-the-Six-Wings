package com.sephira.boss.client;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.entity.SephiraEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SephiraModel extends GeoModel<SephiraEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(SephiraBossMod.MOD_ID, "geo/sephira.geo.json");
    private static final ResourceLocation TEXTURE_DEFAULT =
            new ResourceLocation(SephiraBossMod.MOD_ID, "textures/entity/sephira.png");
    private static final ResourceLocation TEXTURE_PHASE3 =
            new ResourceLocation(SephiraBossMod.MOD_ID, "textures/entity/sephira_phase3.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(SephiraBossMod.MOD_ID, "animations/sephira.animation.json");

    @Override
    public ResourceLocation getModelResource(SephiraEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(SephiraEntity animatable) {
        return animatable.getPhase() >= 3 ? TEXTURE_PHASE3 : TEXTURE_DEFAULT;
    }

    @Override
    public ResourceLocation getAnimationResource(SephiraEntity animatable) {
        return ANIMATIONS;
    }
}
