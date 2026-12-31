package com.fan.novamod;

import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import java.util.*;

@Mod.EventBusSubscriber(modid = NovaMod.ID)
public class Efeitos {
    static final ParticleOptions NUCLEO = new DustColorTransitionOptions(
        new Vector3f(1f, 0.95f, 0.6f), new Vector3f(1f, 0.55f, 0f), 2.5f);
    static final int DURACAO = 16;

    static class Salva {
        ServerPlayer dono; ServerLevel mundo; Vec3 ini, alvo; int t;
    }
    static final List<Salva> ATIVAS = new ArrayList<>();

    static Salva queda;

    static boolean supernova(ServerPlayer p) {
        if (queda != null) return false;
        Vec3 q = p.pick(40, 1, false).getLocation();
        var bloco = net.minecraft.core.BlockPos.containing(q.x, q.y + 0.1, q.z);
        for (int i = 0; i < 30 && p.level().getBlockState(bloco.below()).isAir(); i++) bloco = bloco.below();
        queda = new Salva();
        queda.dono = p; queda.mundo = p.serverLevel(); queda.alvo = new Vec3(q.x, bloco.getY() + 0.05, q.z);
        var msg = new Rede.Super(queda.alvo.x, queda.alvo.y, queda.alvo.z);
        Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.DIMENSION.with(p.level()::dimension), msg);
        return true;
    }

    static void salva(ServerPlayer p, Vec3 alvo) {
        Salva s = new Salva();
        s.dono = p; s.mundo = p.serverLevel(); s.alvo = alvo;
        s.ini = p.position().add(0, 1.2, 0);
        ATIVAS.add(s);
    }

    static void p(ServerLevel m, ParticleOptions tipo, Vec3 q, int n, double esp, double vel) {
        m.sendParticles(tipo, q.x, q.y, q.z, n, esp, esp, esp, vel);
    }

    // seis rastros que se abrem em leque e convergem no alvo
    static Vec3 ponto(Salva s, int i, double k) {
        Vec3 frente = s.alvo.subtract(s.ini).normalize();
        Vec3 lado = frente.cross(new Vec3(0, 1, 0)).normalize();
        double abre = (i % 2 == 0 ? 1 : -1) * (2.5 + i / 2 * 1.8);
        Vec3 meio = s.ini.lerp(s.alvo, 0.3).add(lado.scale(abre)).add(0, 6 - i / 2, 0);
        return s.ini.lerp(meio, k).lerp(meio.lerp(s.alvo, k), k);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (queda != null && ++queda.t >= 50) { // impacto aos 2,5 s
            Salva s = queda;
            queda = null;
            estouro(s.mundo, s.alvo.add(0, 1, 0));
            for (LivingEntity v : s.mundo.getEntitiesOfClass(LivingEntity.class,
                    new AABB(s.alvo, s.alvo).inflate(8), x -> x != s.dono))
                v.hurt(s.dono.damageSources().playerAttack(s.dono), 50);
            s.mundo.playSound(null, net.minecraft.core.BlockPos.containing(s.alvo),
                net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.PLAYERS, 4, 0.6f);
        }
        for (Iterator<Salva> it = ATIVAS.iterator(); it.hasNext(); ) {
            Salva s = it.next();
            s.t++;
            for (int i = 0; i < 6; i++) {
                for (int j = 0; j < 3; j++)
                    p(s.mundo, NUCLEO, ponto(s, i, (s.t - j / 3.0) / DURACAO), 1, 0.05, 0);
                if (s.t % 2 == 0) p(s.mundo, ParticleTypes.LARGE_SMOKE, ponto(s, i, (s.t - 2.0) / DURACAO), 1, 0.05, 0.005);
            }
            if (s.t >= DURACAO) {
                estouro(s.mundo, s.alvo);
                for (LivingEntity v : s.mundo.getEntitiesOfClass(LivingEntity.class,
                        new AABB(s.alvo, s.alvo).inflate(3), x -> x != s.dono))
                    v.hurt(s.dono.damageSources().playerAttack(s.dono), 30);
                s.mundo.explode(s.dono, s.alvo.x, s.alvo.y, s.alvo.z, 3, Level.ExplosionInteraction.NONE);
                it.remove();
            }
        }
    }

    static void estouro(ServerLevel m, Vec3 q) {
        p(m, ParticleTypes.FLASH, q, 1, 0, 0);
        p(m, ParticleTypes.FLAME, q, 60, 0.5, 0.12);
        p(m, NUCLEO, q, 30, 1, 0);
        p(m, ParticleTypes.LARGE_SMOKE, q, 15, 0.8, 0.03);
    }

    // arco que sobe girando em volta do personagem
    static void arco(ServerPlayer d, int t) {
        for (int j = 0; j < 8; j++) {
            double a = (t + j / 8.0) * 0.8;
            p(d.serverLevel(), NUCLEO, d.position().add(Math.cos(a) * 1.1, (t % 20) * 0.1, Math.sin(a) * 1.1), 1, 0, 0);
        }
    }
}
