package com.toiletsurvival;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configurazione (file toiletsurvival-common.toml nella cartella config). */
public class ToiletConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.DoubleValue FOOD_MULTIPLIER, DIGEST_PER_SECOND, SOUND_VOLUME;
    public static final ForgeConfigSpec.IntValue TH_NORMAL, TH_LOT, TH_HUGE, TH_EXTREME;
    public static final ForgeConfigSpec.IntValue PRESSES_LITTLE, PRESSES_NORMAL, PRESSES_LOT, PRESSES_HUGE, PRESSES_EXTREME;
    public static final ForgeConfigSpec.IntValue FINALE_MIN_TIER, STRAIN_TIMEOUT_TICKS;
    public static final ForgeConfigSpec.IntValue SOUND_RANGE, STAIN_RAYS;
    public static final ForgeConfigSpec.IntValue EVAC_STAIN_LIFETIME, EXPLOSION_STAIN_LIFETIME;
    public static final ForgeConfigSpec.BooleanValue EXPLOSION_ENABLED, EVAC_SPRAY_WALLS, SMEAR_ENTITIES;
    public static final ForgeConfigSpec.IntValue SMEAR_SECONDS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("digestion");
        FOOD_MULTIPLIER = b.comment("Quanta digestione (per punto di cibo) viene aggiunta quando mangi")
                .defineInRange("foodMultiplier", 2.5, 0.0, 50.0);
        DIGEST_PER_SECOND = b.comment("Quanta digestione passa nella barra intestinale ogni secondo (0-100 = barra piena)")
                .defineInRange("digestPerSecond", 0.8, 0.0, 20.0);
        EXPLOSION_ENABLED = b.comment("Se false la barra si ferma al 100% senza far esplodere il giocatore")
                .define("explosionEnabled", true);
        b.pop();

        b.push("minigame");
        TH_NORMAL = b.comment("Barra >= questo valore: difficolta' Normale").defineInRange("thresholdNormal", 20, 1, 100);
        TH_LOT = b.comment("Barra >= questo valore: difficolta' Tanta").defineInRange("thresholdLot", 45, 1, 100);
        TH_HUGE = b.comment("Barra >= questo valore: difficolta' Enorme").defineInRange("thresholdHuge", 70, 1, 100);
        TH_EXTREME = b.comment("Barra >= questo valore: difficolta' Estrema").defineInRange("thresholdExtreme", 90, 1, 100);
        PRESSES_LITTLE = b.defineInRange("pressesLittle", 3, 1, 200);
        PRESSES_NORMAL = b.defineInRange("pressesNormal", 8, 1, 200);
        PRESSES_LOT = b.defineInRange("pressesLot", 15, 1, 200);
        PRESSES_HUGE = b.defineInRange("pressesHuge", 25, 1, 200);
        PRESSES_EXTREME = b.defineInRange("pressesExtreme", 40, 1, 200);
        FINALE_MIN_TIER = b.comment("Da quale difficolta' (0=Poca ... 4=Estrema) il finale ha urlo + esplosione")
                .defineInRange("finaleMinTier", 3, 0, 5);
        STRAIN_TIMEOUT_TICKS = b.comment("Tick senza premere V dopo i quali il minigioco viene annullato")
                .defineInRange("strainTimeoutTicks", 60, 10, 600);
        b.pop();

        b.push("audio");
        SOUND_VOLUME = b.comment("Moltiplicatore del volume di tutti i suoni della mod")
                .defineInRange("soundVolume", 1.0, 0.0, 2.0);
        SOUND_RANGE = b.comment("Distanza (blocchi) entro cui i giocatori ricevono i suoni. Massimo 64.")
                .defineInRange("soundRange", 48, 8, 64);
        b.pop();

        b.push("stains");
        STAIN_RAYS = b.comment("Quanti raggi di schizzi partono dall'esplosione intestinale")
                .defineInRange("explosionStainRays", 80, 0, 400);
        EVAC_STAIN_LIFETIME = b.comment("Secondi dopo cui spariscono macchie e cacche dell'evacuazione (0 = mai). Spariscono subito a contatto con l'acqua.")
                .defineInRange("evacuationStainLifetimeSeconds", 300, 0, 86400);
        EXPLOSION_STAIN_LIFETIME = b.comment("Secondi dopo cui spariscono le macchie dell'esplosione (0 = persistenti)")
                .defineInRange("explosionStainLifetimeSeconds", 0, 0, 86400);
        EVAC_SPRAY_WALLS = b.comment("L'evacuazione schizza anche pareti e soffitto dietro al giocatore")
                .define("evacuationSprayWalls", true);
        SMEAR_ENTITIES = b.comment("Giocatori e mob colpiti dagli schizzi restano sporchi")
                .define("smearEntities", true);
        SMEAR_SECONDS = b.comment("Quanto resta sporco chi viene colpito (si lava entrando in acqua)")
                .defineInRange("smearSeconds", 90, 5, 3600);
        b.pop();

        SPEC = b.build();
    }

    public static int pressesFor(int tier) {
        return switch (tier) {
            case 0 -> PRESSES_LITTLE.get();
            case 1 -> PRESSES_NORMAL.get();
            case 2 -> PRESSES_LOT.get();
            case 3 -> PRESSES_HUGE.get();
            default -> PRESSES_EXTREME.get();
        };
    }

    public static int tierFor(float bar) {
        if (bar >= TH_EXTREME.get()) return 4;
        if (bar >= TH_HUGE.get()) return 3;
        if (bar >= TH_LOT.get()) return 2;
        if (bar >= TH_NORMAL.get()) return 1;
        return 0;
    }
}
