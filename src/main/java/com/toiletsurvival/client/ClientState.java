package com.toiletsurvival.client;

import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Stato lato client (solo client). */
public class ClientState {
    public static float intestine = 0f;

    public static class Strain { public int mode, count, required; }
    public static final Map<UUID, Strain> STRAIN = new HashMap<>();
    /** giocatori "disintegrati": il loro modello non viene disegnato per qualche tick */
    public static final Map<UUID, Integer> HIDDEN = new HashMap<>();

    /** entita' sporche di cacca: id -> tick rimanenti */
    public static final Map<Integer, Integer> SMEARED = new HashMap<>();

    public static void setIntestine(float v) { intestine = v; }

    public static void smear(int entityId, int ticks) { SMEARED.put(entityId, ticks); }

    public static void setStrain(UUID id, int mode, int count, int required) {
        if (mode == 0) { STRAIN.remove(id); return; }
        Strain s = STRAIN.computeIfAbsent(id, k -> new Strain());
        s.mode = mode; s.count = count; s.required = required;
    }

    public static void fx(int type, double x, double y, double z, float backX, float backZ, int tier, UUID player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (type == 0) HIDDEN.put(player, 60);
        FxSpawner.spawn(mc.level, type, x, y, z, backX, backZ, tier);
    }

    public static void clear() { intestine = 0f; STRAIN.clear(); HIDDEN.clear(); SMEARED.clear(); }
}
