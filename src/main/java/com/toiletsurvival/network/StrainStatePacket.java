package com.toiletsurvival.network;

import com.toiletsurvival.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Server -> Client (giocatore e chi lo vede): stato del minigioco. mode 0=nessuno, 1=minigioco V, 2=WC. */
public class StrainStatePacket {
    private final UUID player;
    private final int mode, count, required;

    public StrainStatePacket(UUID player, int mode, int count, int required) {
        this.player = player; this.mode = mode; this.count = count; this.required = required;
    }

    public static void encode(StrainStatePacket m, FriendlyByteBuf b) {
        b.writeUUID(m.player); b.writeVarInt(m.mode); b.writeVarInt(m.count); b.writeVarInt(m.required);
    }
    public static StrainStatePacket decode(FriendlyByteBuf b) {
        return new StrainStatePacket(b.readUUID(), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }

    public static void handle(StrainStatePacket m, Supplier<NetworkEvent.Context> s) {
        NetworkEvent.Context c = s.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.setStrain(m.player, m.mode, m.count, m.required)));
        c.setPacketHandled(true);
    }
}
