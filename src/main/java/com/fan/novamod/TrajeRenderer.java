package com.fan.novamod;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TrajeRenderer extends GeoArmorRenderer<Armadura> {
    public TrajeRenderer() {
        super(new DefaultedItemGeoModel<>(new ResourceLocation(NovaMod.ID, "armor/traje_orbital")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
