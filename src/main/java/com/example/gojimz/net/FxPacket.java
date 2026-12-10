package com.example.gojimz.net;

import com.example.gojimz.client.ClientFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** One small packet for all client-only effects: camera shake, white flash, nuclear fog. */
public class FxPacket {
    public static final int SHAKE = 0;
    public static final int FLASH = 1;
    public static final int FOG = 2;

    private final int type;
    private final float f;
    private final int a;
    private final int b;
    private final int c;

    public FxPacket(int type, float f, int a, int b, int c) {
        this.type = type;
        this.f = f;
        this.a = a;
        this.b = b;
        this.c = c;
    }

    public static void encode(FxPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.type);
        buf.writeFloat(p.f);
        buf.writeVarInt(p.a);
        buf.writeVarInt(p.b);
        buf.writeVarInt(p.c);
    }

    public static FxPacket decode(FriendlyByteBuf buf) {
        return new FxPacket(buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(FxPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientFx.handle(p.type, p.f, p.a, p.b, p.c)));
        ctx.get().setPacketHandled(true);
    }
}
