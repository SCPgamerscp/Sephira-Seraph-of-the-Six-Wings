package com.sephira.boss.client;

import com.sephira.boss.entity.SephiraEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SephiraRenderer extends GeoEntityRenderer<SephiraEntity> {
    public SephiraRenderer(EntityRendererProvider.Context context) {
        super(context, new SephiraModel());
        this.withScale(1.15f);
        this.shadowRadius = 0.85f;
    }

    @Override
    protected float getDeathMaxRotation(SephiraEntity entityLivingBaseIn) {
        // Keep Sephira upright during her ascending dissolution death animation!
        return 0.0f;
    }
}
