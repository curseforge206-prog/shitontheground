package com.toiletsurvival.integration;

import breenihilation.hemodynamics.Hemodynamics;
import breenihilation.hemodynamics.blood.BloodSpillManager;
import breenihilation.hemodynamics.config.HemodynamicsConfig;
import breenihilation.hemodynamics.event.BloodEventPlatform;
import breenihilation.hemodynamics.event.forge.BloodEventPlatformImpl;
import breenihilation.hemodynamics.client.forge.HemodynamicsForgeClient;
import dev.architectury.platform.forge.EventBuses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Avvia il motore originale di Hemodynamics dentro Toilet Survival.
 * Il sistema automatico di sangue da danno è disabilitato: gli schizzi
 * vengono richiesti esplicitamente solo da evacuazione ed esplosione intestinale.
 */
public final class HemodynamicsBridge {
    private static boolean initialized;

    private HemodynamicsBridge() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;

        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        EventBuses.registerModEventBus("toiletsurvival", modBus);
        BloodEventPlatform.install(BloodEventPlatformImpl::registerStartTracking);
        Hemodynamics.init();

        // Nessun effetto automatico quando si feriscono o uccidono mob.
        HemodynamicsConfig config = HemodynamicsConfig.get();
        if (config != null) {
            config.bleedFromDamage = false;
        }

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            HemodynamicsForgeClient.init();
            HemodynamicsBrownPalette.apply();
        });
    }

    public static void evacuationJet(ServerLevel level, Player player, Vec3 origin, Vec3 direction, int tier) {
        float intensity = Math.min(2.0f, 0.75f + tier * 0.16f);
        int droplets = Math.min(180, 56 + tier * 18);
        BloodSpillManager.spawnMouthJet(level, player, origin, direction, intensity, droplets);
    }

    public static void intestinalExplosion(ServerLevel level, Player player) {
        // API originale: stessa esplosione radiale di Hemodynamics.
        breenihilation.hemodynamics.api.HemodynamicsAPI.explode(level, player, true);
    }
}
