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
        // 1ª passada: cor sólida (aparece de dia); 2ª: brilho
        v = buffers.getBuffer(RenderType.debugQuads());
        cena(t, 1.0, 0.85);
        buffers.endBatch(RenderType.debugQuads());
        v = buffers.getBuffer(RenderType.lightning());
        cena(t, 1.18, 0.45);
        buffers.endBatch(RenderType.lightning());
        pose.popPose();
    }

    static int al(double a) { return (int) Math.max(0, Math.min(255, a)); }

    static void cena(double t, double esc, double forca) {
        double pulso = 1 + 0.08 * Math.sin(t * 25);
        if (t < 2.5) {
            double raio = (0.3 + Math.min(t, 2) * 1.3) * pulso * esc;
            double y = t < 2 ? 12 : 12 * (1 - (t - 2) / 0.5);
            esfera(y, raio, t * 3, 20, 90, 255, al(120 * forca));
            esfera(y, raio * 0.65, -t * 5, 255, 180, 20, al(220 * forca));
            if (esc == 1) esfera(y, raio * 0.35, t * 8, 255, 255, 230, 255);
            for (int k = 0; k < 3; k++) // anéis girando em volta da esfera
                orbita(y, raio * (1.35 + k * 0.25), t * (4 + k), k * 1.05, al(230 * forca));
            for (int i = 0; i < 24; i++) { // energia sendo sugada para a esfera
                double f = 1 - (t * 1.5 + i * 0.137) % 1, a = i * 2.4;
                double d = raio + f * 6, alt = y + Math.sin(i * 1.7) * f * 5;
                face(new double[][]{polar(a, d, alt), polar(a + 0.03, d + 0.3, alt), polar(a, d + 1.2, alt),
                    polar(a - 0.03, d + 0.3, alt)}, 120, 200, 255, al(255 * (1 - f) * forca));
            }
            anel(0.05, 7 * (1 - Math.min(1, t / 2)) + 1, 0.3, 255, 200, 40, al(200 * forca)); // mira no chão
            return;
        }
        double k = t - 2.5;
        double cresce = 1 - Math.pow(1 - Math.min(1, k / 0.45), 3);
        double some = Math.max(0, 1 - k / 3.5) * forca;
        double sobe = Math.max(0, 1 - k / 1.4);
        // pilar de luz
        cilindro(1.6 * sobe * esc * pulso, 30 * cresce, 40, 130, 255, al(150 * sobe * forca));
        cilindro(0.7 * sobe * esc, 30 * cresce, 255, 240, 180, al(255 * sobe * forca));
        for (int i = 0; i < 20; i++) { // cristais de energia irregulares
            double a = i * Math.PI / 10 + Math.sin(i * 7.3) * 0.12;
            double compr = (5 + 4 * Math.abs(Math.sin(i * 3.1))) * cresce * esc;
            double alto = (2 + 4 * Math.abs(Math.cos(i * 5.7))) * cresce * Math.max(0, 1 - k / 2.2) * pulso;
            if (i % 2 == 0) raioChao(a, compr, alto, 255, 150, 0, al(240 * some));
            else raioChao(a, compr, alto, 20, 90, 255, al(240 * some));
            raioChao(a, compr * 0.55, alto * 0.75, 255, 245, 200, al(255 * some));
        }
        for (int i = 0; i < 30; i++) { // estilhaços voando
            double a = i * 2.4, d = k * (4 + i % 5), y = k * (6 + i % 7) - 6 * k * k;
            if (y > 0) esfera2(polar(a, d, y), 0.18 * esc, al(255 * some));
        }
        anel(0.12, k * 16, 1.5 * esc, 150, 215, 255, al(240 * forca * (1 - k)));
        anel(0.3, k * 10, 0.6, 255, 210, 60, al(240 * forca * (1 - k / 1.2)));
        anel(0.04, 0, 4.5 * cresce, 255, 130, 0, al(130 * some));
    }

    static void cilindro(double r, double alto, int cr, int cg, int cb, int a) {
        if (a <= 0) return;
        for (int i = 0; i < 16; i++) {
            double x = i * Math.PI / 8, z = (i + 1) * Math.PI / 8;
            face(new double[][]{polar(x, r, 0), polar(z, r, 0), polar(z, r, alto), polar(x, r, alto)}, cr, cg, cb, a);
        }
    }

    static void orbita(double y, double r, double giro, double incl, int a) {
        for (int i = 0; i < 24; i++) {
            double x = giro + i * Math.PI / 12, z = giro + (i + 1) * Math.PI / 12;
            double hx = y + Math.sin(x + incl) * r * 0.6, hz = y + Math.sin(z + incl) * r * 0.6;
            face(new double[][]{polar(x, r, hx), polar(z, r, hz), polar(z, r, hz + 0.18), polar(x, r, hx + 0.18)},
                255, 215, 80, a);
        }
    }

    static void esfera2(double[] q, double s, int a) {
        face(new double[][]{{q[0] - s, q[1], q[2]}, {q[0], q[1] + s * 2, q[2]},
            {q[0] + s, q[1], q[2]}, {q[0], q[1] - s * 2, q[2]}}, 255, 225, 120, a);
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
