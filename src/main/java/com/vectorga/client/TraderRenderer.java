package com.vectorga.client;

import com.vectorga.VectorgaMod;
import com.vectorga.entity.TraderEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Dibuja al comerciante con el modelo de jugador y la apariencia de su rol. */
public class TraderRenderer extends HumanoidMobRenderer<TraderEntity, HumanoidModel<TraderEntity>> {
    public TraderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TraderEntity entity) {
        return new ResourceLocation(VectorgaMod.MOD_ID, "textures/entity/comerciante/" + entity.role().id() + ".png");
    }
}
