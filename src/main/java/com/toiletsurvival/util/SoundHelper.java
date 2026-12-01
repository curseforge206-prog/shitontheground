package com.toiletsurvival.util;

import com.toiletsurvival.ToiletConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.RegistryObject;

public class SoundHelper {
    /**
     * Suono posizionale partente dal giocatore, inviato dal server a tutti i giocatori vicini.
     * Passa dal sistema audio normale di Minecraft, quindi Sound Physics Remastered applica riverbero e occlusione.
     */
    public static void play(ServerPlayer p, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        ServerLevel level = p.serverLevel();
        double x = p.getX(), y = p.getEyeY() - 0.5, z = p.getZ();
        float v = (float) (volume * ToiletConfig.SOUND_VOLUME.get());
        Holder<SoundEvent> holder = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.get());
        ClientboundSoundPacket pkt = new ClientboundSoundPacket(holder, SoundSource.PLAYERS, x, y, z, v, pitch, level.random.nextLong());
        level.getServer().getPlayerList().broadcast(null, x, y, z, ToiletConfig.SOUND_RANGE.get(), level.dimension(), pkt);
    }
}
