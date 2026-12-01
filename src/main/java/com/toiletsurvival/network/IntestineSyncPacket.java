package com.toiletsurvival.network;

import com.toiletsurvival.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> Client (solo il proprietario): valore della barra intestinale 0-100. */
public class IntestineSyncPacket {
    private final float value;
    public IntestineSyncPacket(float value) { this.value = value; }

    public static void encode(IntestineSyncPacket m, FriendlyByteBuf b) { b.writeFloat(m.value); }
    public static IntestineSyncPacket decode(FriendlyByteBuf b) { return new IntestineSyncPacket(b.readFloat()); }

    public static void handle(IntestineSyncPacket m, Supplier<NetworkEvent.Context> s) {
        NetworkEvent.Context c = s.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.setIntestine(m.value)));
        c.setPacketHandled(true);
    }
}
