package com.fan.novamod;

import net.minecraft.core.particles.ParticleTypes;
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

        if (d.getBoolean("novaVisao") && p.tickCount % 10 == 0) { // noturna + térmica
            efeito(p, MobEffects.NIGHT_VISION, 300, 0);
            for (LivingEntity v : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), x -> x != p))
                efeito(v, MobEffects.GLOWING, 15, 0);
        }

        float vel = energia < 100 ? 0.03f : p.isSprinting() ? 0.25f : 0.08f;
        if (!a.mayfly || a.getFlyingSpeed() != vel) {
            a.mayfly = true;
            a.setFlyingSpeed(vel);
            p.onUpdateAbilities();
        }
        d.putBoolean("novaVoo", true);

        if (p.tickCount % 10 == 0) {
            efeito(p, MobEffects.DAMAGE_BOOST, 30, energia < 100 ? 0 : 3);
            efeito(p, MobEffects.MOVEMENT_SPEED, 30, 2);
            efeito(p, MobEffects.DAMAGE_RESISTANCE, 30, 1);
            efeito(p, MobEffects.WATER_BREATHING, 30, 0);
            p.displayClientMessage(Component.literal("§eForça Nova: " + energia + "/" + MAX), true);
        }
    }

    public static void usar(ServerPlayer p, int id) {
        if (!nova(p)) return;
        CompoundTag d = p.getPersistentData();
        long agora = p.level().getGameTime();
        String chave = "novaEspera" + id;
        if (agora < d.getLong(chave)) return;

        if (id == 4) {
            boolean ligar = !d.getBoolean("novaVisao");
            d.putBoolean("novaVisao", ligar);
            if (!ligar) p.removeEffect(MobEffects.NIGHT_VISION);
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
            d.putLong(chave, agora + 200);
        } else if (id == 3) { // Mente Mundial
            if (!gastar(p, 100)) return;
            for (Monster m : p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(40)))
                efeito(m, MobEffects.GLOWING, 200, 0);
            efeito(p, MobEffects.NIGHT_VISION, 400, 0);
            d.putLong(chave, agora + 200);
        }
    }

    static void rajada(ServerPlayer p, boolean forte) {
        Vec3 ini = p.getEyePosition();
        Vec3 fim = p.pick(48, 1, false).getLocation();
        EntityHitResult alvo = ProjectileUtil.getEntityHitResult(p, ini, fim,
            new AABB(ini, fim).inflate(1),
            x -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator(), 48 * 48);
        if (alvo != null) fim = alvo.getEntity().getBoundingBox().getCenter();

        Vec3 passo = fim.subtract(ini);
        for (double t = 1; t < passo.length(); t += 0.5) {
            Vec3 q = ini.add(passo.normalize().scale(t));
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, q.x, q.y - 0.2, q.z, 1, 0, 0, 0, 0);
        }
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
