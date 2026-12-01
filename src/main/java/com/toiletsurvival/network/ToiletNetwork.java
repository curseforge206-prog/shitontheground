package com.toiletsurvival.network;

import com.toiletsurvival.ToiletSurvival;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ToiletNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ToiletSurvival.MOD_ID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, StrainPressPacket.class, StrainPressPacket::encode, StrainPressPacket::decode, StrainPressPacket::handle);
        CHANNEL.registerMessage(id++, IntestineSyncPacket.class, IntestineSyncPacket::encode, IntestineSyncPacket::decode, IntestineSyncPacket::handle);
        CHANNEL.registerMessage(id++, StrainStatePacket.class, StrainStatePacket::encode, StrainStatePacket::decode, StrainStatePacket::handle);
        CHANNEL.registerMessage(id++, FxPacket.class, FxPacket::encode, FxPacket::decode, FxPacket::handle);
        CHANNEL.registerMessage(id++, SmearPacket.class, SmearPacket::encode, SmearPacket::decode, SmearPacket::handle);
    }
}
