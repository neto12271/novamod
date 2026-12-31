package com.fan.novamod;

import net.minecraft.world.item.*;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(NovaMod.ID)
public class NovaMod {
    public static final String ID = "novamod";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final RegistryObject<Item> CAPACETE = ITEMS.register("capacete_nova",
        () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> PEITORAL = uniforme("peitoral_nova", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> CALCAS = uniforme("calcas_nova", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BOTAS = uniforme("botas_nova", ArmorItem.Type.BOOTS);

    static RegistryObject<Item> uniforme(String nome, ArmorItem.Type tipo) {
        return ITEMS.register(nome, () -> new ArmorItem(ArmorMaterials.DIAMOND, tipo, new Item.Properties().fireResistant()));
    }

    public NovaMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) { e.accept(CAPACETE); e.accept(PEITORAL); e.accept(CALCAS); e.accept(BOTAS); }
        });
        Rede.registrar();
    }
}
