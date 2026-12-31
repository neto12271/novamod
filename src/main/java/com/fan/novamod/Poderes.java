package com.fan.novamod;

import net.minecraft.core.particles.*;
import software.bernie.geckolib.animatable.GeoItem;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NovaMod.ID)
public class Poderes {
    static final int MAX = 1000;

    static boolean nova(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(NovaMod.CAPACETE.get());
    }

    static boolean gastar(ServerPlayer p, int custo) {
        CompoundTag d = p.getPersistentData();
        if (d.getInt("novaEnergia") < custo) {
            p.displayClientMessage(Component.literal("Força Nova insuficiente"), true);
            return false;
        }
        d.putInt("novaEnergia", d.getInt("novaEnergia") - custo);
        return true;
    }

    static void efeito(LivingEntity e, MobEffect m, int ticks, int nivel) {
        e.addEffect(new MobEffectInstance(m, ticks, nivel, false, false));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        CompoundTag d = p.getPersistentData();
        var a = p.getAbilities();
        boolean livre = p.isCreative() || p.isSpectator();

        if (!nova(p)) {
            if (d.getBoolean("novaVoo")) {
                d.putBoolean("novaVoo", false);
                a.setFlyingSpeed(0.05f);
                if (!livre) { a.mayfly = false; a.flying = false; }
                p.onUpdateAbilities();
            }
            return;
        }

        int energia = Math.min(MAX, d.getInt("novaEnergia") + (a.flying ? 0 : 2));
        if (a.flying && !livre) energia = Math.max(0, energia - (p.isSprinting() ? 2 : 0));
        boolean completo = p.getItemBySlot(EquipmentSlot.CHEST).is(NovaMod.PEITORAL.get())
            && p.getItemBySlot(EquipmentSlot.LEGS).is(NovaMod.CALCAS.get())
            && p.getItemBySlot(EquipmentSlot.FEET).is(NovaMod.BOTAS.get());
        if (completo && !a.flying) energia = Math.min(MAX, energia + 1);
        d.putInt("novaEnergia", energia);

        if (p.tickCount % 40 == 0) // autorreparo
            for (var peca : p.getArmorSlots())
                if ((peca.is(NovaMod.CAPACETE.get()) || peca.is(NovaMod.PEITORAL.get()) || peca.is(NovaMod.CALCAS.get())
                        || peca.is(NovaMod.BOTAS.get())) && peca.isDamaged())
                    peca.setDamageValue(peca.getDamageValue() - 1);

        if (d.getBoolean("novaVisao") && p.tickCount % 40 == 0) { // noturna + térmica
            efeito(p, MobEffects.NIGHT_VISION, 300, 0);
            for (LivingEntity v : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), x -> x != p).stream().limit(20).toList())
                efeito(v, MobEffects.GLOWING, 45, 0);
        }

        boolean turbo = d.getLong("novaSobrecarga") > p.level().getGameTime();
        float meta = energia < 100 ? 0.03f : p.isSprinting() ? (turbo ? 0.4f : 0.25f) : 0.08f;
        float atual = a.getFlyingSpeed();
        float vel = meta > atual ? Math.min(meta, atual + 0.004f) : meta;
        if (a.flying && vel == meta && meta >= 0.25f && atual < meta) {
            particulas(p, ParticleTypes.FLASH, p.position(), 1, 0);
            som(p, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST);
        }
        if (a.flying && p.tickCount % 2 == 0)
            particulas(p, OURO, p.position(), p.isSprinting() ? 4 : 2, 0.15);
        continuas(p, d, turbo);
        if (p.tickCount % 4 == 0) {
            int[] espera = new int[9];
            for (int i = 0; i < 9; i++)
                espera[i] = (int) Math.max(0, d.getLong("novaEspera" + i) - p.level().getGameTime());
            Rede.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Rede.Estado(energia, espera));
        }
        if (!a.mayfly || a.getFlyingSpeed() != vel) {
            a.mayfly = true;
            a.setFlyingSpeed(vel);
            p.onUpdateAbilities();
        }
        d.putBoolean("novaVoo", true);

        if (p.tickCount % 10 == 0) {
            efeito(p, MobEffects.DAMAGE_BOOST, 30, energia < 100 ? 0 : turbo ? 5 : 3);
            efeito(p, MobEffects.MOVEMENT_SPEED, 30, 2);
            efeito(p, MobEffects.DAMAGE_RESISTANCE, 30, 1);
            efeito(p, MobEffects.WATER_BREATHING, 30, 0);
        }
    }

    // ids: 0 rajada, 1 escudo, 2 cura, 3 mente, 5 canhão, 6 sobrecarga, 7 investida, 8 supernova
    static final String[] ANIM = {"rajada", "escudo", "cura", "mente", null, "carga", "sobrecarga", "investida", "carga"};

    public static void usar(ServerPlayer p, int id) {
        if (id < 0 || id >= ANIM.length) return;
        long antes = p.getPersistentData().getLong("novaEspera" + id);
        executar(p, id);
        if (ANIM[id] == null || p.getPersistentData().getLong("novaEspera" + id) == antes) return;
        for (var peca : p.getArmorSlots())
            if (peca.getItem() instanceof Armadura traje)
                traje.triggerAnim(p, GeoItem.getOrAssignId(peca, p.serverLevel()), "acao", ANIM[id]);
    }

    static void executar(ServerPlayer p, int id) {
        if (!nova(p)) return;
        p.getPersistentData().putInt("novaMaos", 20);
        CompoundTag d = p.getPersistentData();
        long agora = p.level().getGameTime();
        String chave = "novaEspera" + id;
        if (agora < d.getLong(chave)) return;

        if (id == 4) {
            boolean ligar = !d.getBoolean("novaVisao");
            d.putBoolean("novaVisao", ligar);
            if (!ligar) p.removeEffect(MobEffects.NIGHT_VISION);
        } else if (id == 8) { // supernova
            if (d.getInt("novaEnergia") < 800) { gastar(p, 800); return; }
            if (!Efeitos.supernova(p)) return;
            gastar(p, 800);
            d.putLong(chave, agora + 600);
            som(p, SoundEvents.BEACON_ACTIVATE);
        } else if (id == 5) { // canhão: carrega 1,5 s e dispara
            if (!gastar(p, 500)) return;
            d.putInt("novaCarga", 30);
            d.putLong(chave, agora + 400);
            som(p, SoundEvents.BEACON_ACTIVATE);
        } else if (id == 6) { // sobrecarga: 10 s
            if (!gastar(p, 400)) return;
            d.putLong("novaSobrecarga", agora + 200);
            d.putLong(chave, agora + 1200);
            particulas(p, ParticleTypes.FLASH, p.position(), 1, 0);
            som(p, SoundEvents.BEACON_POWER_SELECT);
            Efeitos.estouro(p.serverLevel(), p.position().add(0, 0.5, 0));
        } else if (id == 7) { // investida
            if (!gastar(p, 150)) return;
            p.setDeltaMovement(p.getLookAngle().scale(3));
            p.hurtMarked = true;
            d.putInt("novaInvestida", 10);
            d.putLong(chave, agora + 100);
            som(p, SoundEvents.FIREWORK_ROCKET_LAUNCH);
        } else if (id == 0) { // rajada; agachado = carregada
            boolean forte = p.isShiftKeyDown();
            if (!gastar(p, forte ? 250 : 60)) return;
            rajada(p, forte);
            d.putLong(chave, agora + (forte ? 60 : 10));
        } else if (id == 1) { // campo de força
            if (!gastar(p, 300)) return;
            efeito(p, MobEffects.ABSORPTION, 200, 4);
            efeito(p, MobEffects.DAMAGE_RESISTANCE, 200, 3);
            d.putLong(chave, agora + 600);
        } else if (id == 2) { // cura
            if (p.getHealth() >= p.getMaxHealth() || !gastar(p, 200)) return;
            p.heal(10);
            for (int i = 0; i < 40; i++)
                particulas(p, ParticleTypes.HAPPY_VILLAGER, p.position().add(Math.cos(i * 0.5), i * 0.05, Math.sin(i * 0.5)), 1, 0);
            d.putLong(chave, agora + 200);
        } else if (id == 3) { // Mente Mundial
            if (!gastar(p, 100)) return;
            for (Monster m : p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(40)))
                efeito(m, MobEffects.GLOWING, 200, 0);
            efeito(p, MobEffects.NIGHT_VISION, 400, 0);
            for (int i = 0; i < 120; i++)
                particulas(p, ParticleTypes.ELECTRIC_SPARK, p.position().add(Math.cos(i * 0.052) * 6, 1, Math.sin(i * 0.052) * 6), 1, 0);
            d.putLong(chave, agora + 200);
        }
    }

    static final DustParticleOptions OURO = new DustParticleOptions(new Vector3f(1f, 0.8f, 0.1f), 1.2f);

    static void particulas(ServerPlayer p, ParticleOptions tipo, Vec3 q, int n, double esp) {
        p.serverLevel().sendParticles(tipo, q.x, q.y, q.z, n, esp, esp, esp, 0);
    }

    static void som(ServerPlayer p, SoundEvent s) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 1, 1);
    }

    static void continuas(ServerPlayer p, CompoundTag d, boolean turbo) {
        Vec3 centro = p.position().add(0, 1, 0);
        if (turbo) Efeitos.arco(p, p.tickCount);

        // esfera do campo de força (10 s de 30 s de recarga)
        if (d.getLong("novaEspera1") - p.level().getGameTime() > 400 && p.tickCount % 5 == 0)
            for (int i = 0; i < 30; i++) {
                double y = 1 - 2 * (i + 0.5) / 30, r = Math.sqrt(1 - y * y), ang = i * 2.4 + p.tickCount * 0.05;
                particulas(p, OURO, centro.add(Math.cos(ang) * r * 1.6, y * 1.6, Math.sin(ang) * r * 1.6), 1, 0);
            }

        int maos = d.getInt("novaMaos");
        if (maos > 0 || turbo) {
            d.putInt("novaMaos", Math.max(0, maos - 1));
            if (p.tickCount % 2 == 0) {
                double giro = Math.toRadians(p.yBodyRot);
                Vec3 lado = new Vec3(-Math.cos(giro), 0, -Math.sin(giro)).scale(0.45);
                for (Vec3 mao : new Vec3[]{lado, lado.reverse()})
                    particulas(p, ParticleTypes.SOUL_FIRE_FLAME, p.position().add(0, 0.8, 0).add(mao), 2, 0.07);
            }
        }

        int carga = d.getInt("novaCarga");
        if (carga > 0) {
            d.putInt("novaCarga", carga - 1);
            particulas(p, ParticleTypes.END_ROD, centro.add(p.getLookAngle()), 4, carga * 0.02);
            if (carga == 1) canhao(p);
        }

        int inv = d.getInt("novaInvestida");
        if (inv > 0) {
            d.putInt("novaInvestida", inv - 1);
            particulas(p, OURO, centro, 20, 0.4);
            for (LivingEntity v : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.5), x -> x != p))
                v.hurt(p.damageSources().playerAttack(p), 16);
        }
    }

    static void canhao(ServerPlayer p) {
        Vec3 ini = p.getEyePosition();
        Vec3 fim = p.pick(64, 1, false).getLocation();
        EntityHitResult alvo = ProjectileUtil.getEntityHitResult(p, ini, fim,
            new AABB(ini, fim).inflate(1),
            x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator(), 64 * 64);
        if (alvo != null) fim = alvo.getEntity().getBoundingBox().getCenter();
        Vec3 passo = fim.subtract(ini);
        for (double t = 2; t < passo.length(); t += 1.0)
            particulas(p, ParticleTypes.END_ROD, ini.add(passo.normalize().scale(t)), 3, 0.25);
        if (alvo != null) alvo.getEntity().hurt(p.damageSources().playerAttack(p), 60);
        p.level().explode(p, fim.x, fim.y, fim.z, 5, Level.ExplosionInteraction.NONE);
        som(p, SoundEvents.GENERIC_EXPLODE);
    }

    static void rajada(ServerPlayer p, boolean forte) {
        Vec3 ini = p.getEyePosition();
        Vec3 fim = p.pick(48, 1, false).getLocation();
        EntityHitResult alvo = ProjectileUtil.getEntityHitResult(p, ini, fim,
            new AABB(ini, fim).inflate(1),
            x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator(), 48 * 48);
        if (alvo != null) fim = alvo.getEntity().getBoundingBox().getCenter();

        if (forte) { Efeitos.salva(p, fim); som(p, SoundEvents.FIREWORK_ROCKET_LAUNCH); return; }

        Vec3 passo = fim.subtract(ini);
        for (double t = 1; t < passo.length(); t += 0.5) {
            Vec3 q = ini.add(passo.normalize().scale(t));
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, q.x, q.y - 0.2, q.z, 1, 0, 0, 0, 0);
        }
        particulas(p, ParticleTypes.FLASH, fim, 1, 0);
        particulas(p, ParticleTypes.ELECTRIC_SPARK, fim, 12, 0.3);
        if (alvo != null) alvo.getEntity().hurt(p.damageSources().playerAttack(p), forte ? 30 : 12);
        if (forte) p.level().explode(p, fim.x, fim.y, fim.z, 4, Level.ExplosionInteraction.NONE);
        p.level().playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1, 1);
    }

    @SubscribeEvent
    public static void embaralhador(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof ServerPlayer p && nova(p) && p.getMainHandItem().isEmpty()
                && p.distanceTo(e.getEntity()) < 5 && p.getPersistentData().getInt("novaEnergia") >= 40
                && gastar(p, 40)) {
            efeito(e.getEntity(), MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
            efeito(e.getEntity(), MobEffects.WEAKNESS, 60, 1);
        }
    }

    @SubscribeEvent
    public static void queda(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p && nova(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void explosao(LivingHurtEvent e) {
        // evita que a própria rajada carregada machuque o usuário
        if (e.getEntity() instanceof Player p && nova(p) && e.getSource().getEntity() == p) e.setCanceled(true);
    }
}
