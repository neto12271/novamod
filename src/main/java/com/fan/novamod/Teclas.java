package com.fan.novamod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class Teclas {
    static final KeyMapping[] T = {
        tecla("rajada", InputConstants.KEY_R), tecla("escudo", InputConstants.KEY_G),
        tecla("cura", InputConstants.KEY_H), tecla("mente", InputConstants.KEY_V),
        tecla("visao", InputConstants.KEY_B),
        tecla("canhao", InputConstants.KEY_X), tecla("sobrecarga", InputConstants.KEY_N),
        tecla("investida", InputConstants.KEY_C),
        tecla("supernova", InputConstants.KEY_M)
    };

    static final KeyMapping ZOOM = tecla("zoom", InputConstants.KEY_Z);

    static KeyMapping tecla(String n, int k) {
        return new KeyMapping("key.novamod." + n, k, "key.categories.novamod");
    }

    @Mod.EventBusSubscriber(modid = NovaMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Registro {
        @SubscribeEvent
        public static void registrar(RegisterKeyMappingsEvent e) {
            for (KeyMapping k : T) e.register(k);
            e.register(ZOOM);
        }
    }

    @Mod.EventBusSubscriber(modid = NovaMod.ID, value = Dist.CLIENT)
    public static class Uso {
        @SubscribeEvent
        public static void zoom(net.minecraftforge.client.event.ComputeFovModifierEvent e) {
            if (ZOOM.isDown() && e.getPlayer().getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                    .is(NovaMod.CAPACETE.get()))
                e.setNewFovModifier(0.25f);
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            for (int i = 0; i < T.length; i++)
                while (T[i].consumeClick()) Rede.CANAL.sendToServer(new Rede.Poder(i));
        }
    }
}
