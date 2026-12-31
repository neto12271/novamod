package com.fan.novamod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class Rede {
    public static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(NovaMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Poder(int id) {}

    public record Estado(int energia, int[] espera) {}
    // última informação recebida pelo cliente
    public static int energia;
    public static int[] espera = new int[8];

    public record Super(double x, double y, double z) {}
    public static double[] superPos;
    public static long superInicio;

    public static void registrar() {
        CANAL.registerMessage(2, Super.class,
            (m, b) -> { b.writeDouble(m.x()); b.writeDouble(m.y()); b.writeDouble(m.z()); },
            b -> new Super(b.readDouble(), b.readDouble(), b.readDouble()),
            (m, ctx) -> {
                ctx.get().enqueueWork(() -> {
                    superPos = new double[]{m.x(), m.y(), m.z()};
                    superInicio = System.currentTimeMillis();
                });
                ctx.get().setPacketHandled(true);
            });
        CANAL.registerMessage(1, Estado.class,
            (msg, buf) -> { buf.writeInt(msg.energia()); buf.writeVarIntArray(msg.espera()); },
            buf -> new Estado(buf.readInt(), buf.readVarIntArray()),
            (msg, ctx) -> {
                ctx.get().enqueueWork(() -> { energia = msg.energia(); espera = msg.espera(); });
                ctx.get().setPacketHandled(true);
            });
        CANAL.registerMessage(0, Poder.class,
            (msg, buf) -> buf.writeInt(msg.id()),
            buf -> new Poder(buf.readInt()),
            (msg, ctx) -> {
                ctx.get().enqueueWork(() -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) Poderes.usar(p, msg.id());
                });
                ctx.get().setPacketHandled(true);
            });
    }
}
