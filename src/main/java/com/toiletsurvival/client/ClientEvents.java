package com.toiletsurvival.client;

import com.toiletsurvival.ToiletSurvival;
import com.toiletsurvival.network.StrainPressPacket;
import com.toiletsurvival.network.ToiletNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ToiletSurvival.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { ClientState.clear(); return; }
        if (mc.isPaused()) return;

        // tasto V: ogni pressione viene inviata al server
        while (ToiletKeys.STRAIN.consumeClick()) {
            if (mc.screen == null) ToiletNetwork.CHANNEL.sendToServer(new StrainPressPacket());
        }

        // goccioline di sudore sopra chi sta facendo sforzo (visibile a tutti)
        for (Map.Entry<UUID, ClientState.Strain> en : ClientState.STRAIN.entrySet()) {
            Player pl = mc.level.getPlayerByUUID(en.getKey());
            if (pl == null || mc.level.getGameTime() % 4 != 0) continue;
            mc.level.addParticle(ParticleTypes.FALLING_WATER,
                    pl.getX() + (mc.level.random.nextDouble() - 0.5) * 0.5, pl.getY() + 1.9, pl.getZ() + (mc.level.random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
        }

        // entita' sporche: colano gocce, si lavano in acqua, poi tornano pulite
        Iterator<Map.Entry<Integer, Integer>> sm = ClientState.SMEARED.entrySet().iterator();
        while (sm.hasNext()) {
            Map.Entry<Integer, Integer> en = sm.next();
            net.minecraft.world.entity.Entity ent = mc.level.getEntity(en.getKey());
            if (ent == null || !ent.isAlive() || ent.isInWater() || en.getValue() <= 1) { sm.remove(); continue; }
            en.setValue(en.getValue() - 1);
            if (mc.level.getGameTime() % 6 == 0) FxSpawner.drip(mc.level, ent);
        }

        // modelli nascosti dopo l'esplosione
        Iterator<Map.Entry<UUID, Integer>> it = ClientState.HIDDEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> en = it.next();
            if (en.getValue() <= 1) it.remove(); else en.setValue(en.getValue() - 1);
        }
    }

    // --- animazione del giocatore: accovacciato e tremante, visibile a tutti ---
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre e) {
        Player pl = e.getEntity();
        if (ClientState.HIDDEN.containsKey(pl.getUUID())) { e.setCanceled(true); return; }
        ClientState.Strain s = ClientState.STRAIN.get(pl.getUUID());
        if (s == null || s.required <= 0) return;
        float prog = Math.min(1f, s.count / (float) s.required);
        float t = pl.tickCount + e.getPartialTick();
        float amp = 0.012f + 0.03f * prog;
        e.getPoseStack().pushPose();
        e.getPoseStack().translate(Math.sin(t * 2.9) * amp, 0, Math.cos(t * 3.7) * amp);
        e.getPoseStack().scale(1f, 0.88f - 0.05f * prog, 1f);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPost(RenderPlayerEvent.Post e) {
        UUID id = e.getEntity().getUUID();
        ClientState.Strain s = ClientState.STRAIN.get(id);
        if (!ClientState.HIDDEN.containsKey(id) && s != null && s.required > 0) e.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) { ClientState.clear(); }
}
