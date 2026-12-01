package com.toiletsurvival.network;

import com.toiletsurvival.server.ServerGameHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> Server: il giocatore ha premuto V. */
public class StrainPressPacket {
    public static void encode(StrainPressPacket m, FriendlyByteBuf b) {}
    public static StrainPressPacket decode(FriendlyByteBuf b) { return new StrainPressPacket(); }

    public static void handle(StrainPressPacket m, Supplier<NetworkEvent.Context> s) {
        NetworkEvent.Context c = s.get();
        c.enqueueWork(() -> {
            ServerPlayer p = c.getSender();
            if (p != null) ServerGameHandler.handlePress(p);
        });
        c.setPacketHandled(true);
    }
}
