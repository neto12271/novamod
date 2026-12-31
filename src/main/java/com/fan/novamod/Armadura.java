package com.fan.novamod;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;

public class Armadura extends ArmorItem implements GeoItem {
    static final String[] ACOES = {"rajada", "escudo", "cura", "mente", "carga", "sobrecarga", "investida"};
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Armadura(ArmorItem.Type tipo) {
        super(ArmorMaterials.DIAMOND, tipo, new Item.Properties().fireResistant());
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private TrajeRenderer renderer;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity e, ItemStack s, EquipmentSlot slot, HumanoidModel<?> original) {
                if (renderer == null) renderer = new TrajeRenderer();
                renderer.prepForRender(e, s, slot, original);
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "base", 5, state -> {
            Entity e = state.getData(DataTickets.ENTITY);
            String nome = "repouso";
            if (e instanceof LivingEntity v) {
                if (!v.onGround() && !v.isInWater()) nome = v.isSprinting() ? "impulso" : "voo";
                else if (v.walkAnimation.isMoving()) nome = "andar";
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop(nome));
        }));
        var acao = new AnimationController<>(this, "acao", 3, state -> PlayState.STOP);
        for (String n : ACOES) acao.triggerableAnim(n, RawAnimation.begin().thenPlay(n));
        c.add(acao);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
