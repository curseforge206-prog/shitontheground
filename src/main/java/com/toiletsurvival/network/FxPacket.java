package com.toiletsurvival.network;

import com.toiletsurvival.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Server -> Client: effetti visivi. type 0 = esplosione intestinale, 1 = espulsione (evacuazione). */
public class FxPacket {
    private final int type, tier;
    private final double x, y, z;
    private final float backX, backZ;
    private final UUID player;

    public FxPacket(int type, double x, double y, double z, float backX, float backZ, int tier, UUID player) {
        this.type = type; this.x = x; this.y = y; this.z = z; this.backX = backX; this.backZ = backZ; this.tier = tier; this.player = player;
    }

    public static void encode(FxPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.type); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        b.writeFloat(m.backX); b.writeFloat(m.backZ); b.writeVarInt(m.tier); b.writeUUID(m.player);
    }
    public static FxPacket decode(FriendlyByteBuf b) {
        return new FxPacket(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readVarInt(), b.readUUID());
    }

    public static void handle(FxPacket m, Supplier<NetworkEvent.Context> s) {
        NetworkEvent.Context c = s.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientState.fx(m.type, m.x, m.y, m.z, m.backX, m.backZ, m.tier, m.player)));
        c.setPacketHandled(true);
    }
}
