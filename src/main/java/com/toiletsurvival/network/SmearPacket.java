package com.toiletsurvival.network;

import com.toiletsurvival.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> Client: questa entita' e' stata colpita dagli schizzi e resta sporca per "ticks" tick. */
public class SmearPacket {
    private final int entityId, ticks;
    public SmearPacket(int entityId, int ticks) { this.entityId = entityId; this.ticks = ticks; }

    public static void encode(SmearPacket m, FriendlyByteBuf b) { b.writeVarInt(m.entityId); b.writeVarInt(m.ticks); }
    public static SmearPacket decode(FriendlyByteBuf b) { return new SmearPacket(b.readVarInt(), b.readVarInt()); }

    public static void handle(SmearPacket m, Supplier<NetworkEvent.Context> s) {
        NetworkEvent.Context c = s.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.smear(m.entityId, m.ticks)));
        c.setPacketHandled(true);
    }
}
