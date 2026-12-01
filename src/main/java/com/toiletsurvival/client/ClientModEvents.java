package com.toiletsurvival.client;

import com.toiletsurvival.ToiletSurvival;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ToiletSurvival.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent e) { e.register(ToiletKeys.STRAIN); }

    /** Strato "sporco" sopra la pelle di tutti i giocatori (skin normale e slim). */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            PlayerRenderer pr = e.getSkin(skin);
            if (pr != null) pr.addLayer(new SmearLayer(pr));
        }
    }

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "intestine", HudOverlays.INTESTINE);
        e.registerAboveAll("strain_bar", HudOverlays.STRAIN);
    }
}
