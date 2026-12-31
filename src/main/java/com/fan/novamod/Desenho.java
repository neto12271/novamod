package com.fan.novamod;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = NovaMod.ID, value = Dist.CLIENT)
public class Desenho {
    static VertexConsumer v;
    static Matrix4f m;

    @SubscribeEvent
    public static void desenhar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || Rede.superPos == null) return;
        double t = (System.currentTimeMillis() - Rede.superInicio) / 1000.0;
        if (t > 6) { Rede.superPos = null; return; }

        var cam = e.getCamera().getPosition();
        var pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(Rede.superPos[0] - cam.x, Rede.superPos[1] - cam.y, Rede.superPos[2] - cam.z);
        m = pose.last().pose();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        v = buffers.getBuffer(RenderType.lightning());

        if (t < 2.5) { // esfera se forma e cai
            double raio = 0.3 + Math.min(t, 2) * 1.2;
            double altura = t < 2 ? 12 : 12 * (1 - (t - 2) / 0.5);
            esfera(altura, raio, t * 3, 80, 160, 255, 110);
            esfera(altura, raio * 0.6, -t * 4, 255, 215, 90, 220);
        } else {
            double k = t - 2.5;
            double cresce = 1 - Math.pow(1 - Math.min(1, k / 0.6), 3);
            int some = (int) (255 * Math.max(0, 1 - k / 3.5));
            for (int i = 0; i < 16; i++) { // raios que brotam do chão
                double a = i * Math.PI / 8;
                boolean longo = i % 2 == 0;
                double compr = (longo ? 8 : 5) * cresce;
                double alto = (longo ? 2.5 : 4.5) * cresce * Math.max(0, 1 - k / 2);
                if (longo) raioChao(a, compr, alto, 255, 190, 40, some);
                else raioChao(a, compr, alto, 70, 150, 255, some);
                raioChao(a, compr * 0.6, alto * 0.7, 255, 250, 220, some);
            }
            anel(0.1, k * 14, 1.2, 140, 200, 255, (int) (220 * Math.max(0, 1 - k))); // onda de choque
            anel(0.03, 0, 4 * cresce, 255, 160, 30, some / 2); // marca no chão
        }
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    // quadrilátero visível dos dois lados
    static void face(double[][] p, int r, int g, int b, int a) {
        for (int i = 0; i < 4; i++) ponto(p[i], r, g, b, a);
        for (int i = 3; i >= 0; i--) ponto(p[i], r, g, b, a);
    }

    static void ponto(double[] q, int r, int g, int b, int a) {
        v.vertex(m, (float) q[0], (float) q[1], (float) q[2]).color(r, g, b, a).endVertex();
    }

    static double[] polar(double a, double d, double y) {
        return new double[]{Math.cos(a) * d, y, Math.sin(a) * d};
    }

    static void raioChao(double a, double compr, double alto, int r, int g, int b, int alfa) {
        double[] base = polar(a, 0.5, 0.1), ponta = polar(a, compr, alto);
        double[] esq = polar(a - 0.17, compr * 0.45, alto * 0.3 + 0.1), dir = polar(a + 0.17, compr * 0.45, alto * 0.3 + 0.1);
        face(new double[][]{base, esq, ponta, dir}, r, g, b, alfa);
    }

    static void anel(double y, double dentro, double largura, int r, int g, int b, int alfa) {
        if (alfa <= 0) return;
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16, c = (i + 1) * Math.PI / 16;
            face(new double[][]{polar(a, dentro, y), polar(a, dentro + largura, y),
                polar(c, dentro + largura, y), polar(c, dentro, y)}, r, g, b, alfa);
        }
    }

    static void esfera(double y, double raio, double giro, int r, int g, int b, int alfa) {
        for (int j = 0; j < 8; j++) {
            double f = Math.PI * j / 8, h = Math.PI * (j + 1) / 8;
            for (int i = 0; i < 12; i++) {
                double a = giro + i * Math.PI / 6, c = giro + (i + 1) * Math.PI / 6;
                face(new double[][]{polar(a, raio * Math.sin(f), y + raio * Math.cos(f)),
                    polar(c, raio * Math.sin(f), y + raio * Math.cos(f)),
                    polar(c, raio * Math.sin(h), y + raio * Math.cos(h)),
                    polar(a, raio * Math.sin(h), y + raio * Math.cos(h))}, r, g, b, alfa);
            }
        }
    }
}
