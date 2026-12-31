package com.fan.novamod;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NovaMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Hud {
    // ordem das habilidades = ids usados no servidor
    static final int[] IDS = {0, 1, 2, 3, 5, 6, 7, 8};
    static final String[] NOMES = {"Rajada", "Escudo", "Cura", "Mente", "Canhão", "Sobrecarga", "Investida", "Supernova"};

    @SubscribeEvent
    public static void registrar(RegisterGuiOverlaysEvent e) {
        e.registerBelowAll("nova_ceu", (gui, g, parcial, largura, altura) -> {
            long t = System.currentTimeMillis() - Rede.superInicio;
            if (Rede.superPos == null || t > 3500) return;
            int alfa = (int) (110 * Math.min(1, Math.min(t / 800.0, (3500 - t) / 800.0)));
            if (alfa > 3) g.fill(0, 0, largura, altura, alfa << 24 | 0x05081A);
        });
        e.registerAboveAll("nova_hud", (gui, g, parcial, largura, altura) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.player == null
                    || !mc.player.getItemBySlot(EquipmentSlot.HEAD).is(NovaMod.CAPACETE.get())) return;
            int en = Rede.energia;
            boolean baixa = en < 200;
            int cor = baixa ? 0xFFFF4040 : en >= Poderes.MAX ? 0xFFFFFFAA : 0xFFFFC400;
            g.fill(8, 8, 112, 18, 0xAA000000);
            g.fill(10, 10, 10 + en / 10, 16, cor);
            g.drawString(mc.font, baixa ? "Energia baixa!" : "Força Nova " + en, 10, 21, cor);
            for (int i = 0; i < IDS.length; i++) {
                int espera = IDS[i] < Rede.espera.length ? Rede.espera[IDS[i]] : 0;
                String tecla = Teclas.T[IDS[i]].getTranslatedKeyMessage().getString();
                String texto = "[" + tecla + "] " + NOMES[i] + (espera > 0 ? " " + (espera + 19) / 20 + "s" : "");
                g.drawString(mc.font, texto, 10, 34 + i * 10, espera > 0 ? 0xFF888888 : 0xFFFFFFFF);
            }
        });
    }
}
