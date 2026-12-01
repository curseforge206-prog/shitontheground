
package com.toiletsurvival.server;

import com.toiletsurvival.ToiletConfig;
import com.toiletsurvival.network.FxPacket;
import com.toiletsurvival.network.IntestineSyncPacket;
import com.toiletsurvival.network.StrainStatePacket;
import com.toiletsurvival.network.ToiletNetwork;
import com.toiletsurvival.registry.ModBlocks;
import com.toiletsurvival.registry.ModSounds;
import com.toiletsurvival.util.ModDamage;
import com.toiletsurvival.util.SoundHelper;
import com.toiletsurvival.integration.HemodynamicsBridge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Logica autorevole lato server: digestione, minigioco V, WC ed esplosione. */
public class ServerGameHandler {

    private static final String KEY_BAR = "toiletsurvival_intestine";
    private static final String KEY_PENDING = "toiletsurvival_pending";
    private static final String KEY_STAGE = "toiletsurvival_stage";

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SENT = new HashMap<>();

    private static class Session {
        final boolean toilet;
        final int required, tier;
        int count;
        long last, lastPress = -1, lastGrunt = -1000;
        BlockPos toiletPos;

        Session(boolean toilet, int required, int tier, long now) {
            this.toilet = toilet;
            this.required = required;
            this.tier = tier;
            this.last = now;
        }
    }

    // DATI DEL GIOCATORE

    public static float getBar(Player p) {
        return p.getPersistentData().getFloat(KEY_BAR);
    }

    private static float getPending(Player p) {
        return p.getPersistentData().getFloat(KEY_PENDING);
    }

    private static int stageOf(float v) {
        return v >= 90f ? 2 : (v >= 75f ? 1 : 0);
    }

    public static void setBar(ServerPlayer p, float v) {
        v = Mth.clamp(v, 0f, 100f);
        CompoundTag t = p.getPersistentData();
        t.putFloat(KEY_BAR, v);
        t.putInt(KEY_STAGE, stageOf(v));
        syncBar(p, false);
    }

    public static void setBarCommand(ServerPlayer p, float v) {
        setBar(p, v);
        syncBar(p, true);
    }

    public static void syncBar(ServerPlayer p, boolean force) {
        float v = getBar(p);
        int fl = (int) v;
        Integer last = LAST_SENT.get(p.getUUID());

        if (force || last == null || last != fl) {
            LAST_SENT.put(p.getUUID(), fl);
            ToiletNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> p),
                    new IntestineSyncPacket(v)
            );
        }
    }

    private static void sendState(ServerPlayer p, int mode, int count, int required) {
        ToiletNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new StrainStatePacket(p.getUUID(), mode, count, required)
        );
    }

    private static void sendFx(ServerPlayer p, int type, Vec3 pos, Vec3 back, int tier) {
        ServerLevel level = p.serverLevel();

        FxPacket pkt = new FxPacket(
                type, pos.x, pos.y, pos.z,
                (float) back.x, (float) back.z,
                tier, p.getUUID()
        );

        ToiletNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() ->
                        new PacketDistributor.TargetPoint(
                                pos.x, pos.y, pos.z, 64, level.dimension()
                        )
                ),
                pkt
        );
    }

    // MINIGIOCO

    public static void handlePress(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || p.isCreative()) return;

        long now = p.server.getTickCount();
        UUID id = p.getUUID();
        Session s = SESSIONS.get(id);

        if (s != null && s.toilet) return;

        if (s == null) {
            float bar = getBar(p);

            if (bar < 1f) {
                p.displayClientMessage(
                        Component.translatable("message.toiletsurvival.not_needed"),
                        true
                );
                return;
            }

            int tier = ToiletConfig.tierFor(bar);
            s = new Session(false, ToiletConfig.pressesFor(tier), tier, now);
            SESSIONS.put(id, s);
        }

        if (s.lastPress == now) return;

        s.lastPress = now;
        s.last = now;
        s.count++;

        playPressSounds(p, s, now);

        if (s.count >= s.required) {
            finishStrain(p, s);
        } else {
            sendState(p, 1, s.count, s.required);
        }
    }

    private static void playPressSounds(ServerPlayer p, Session s, long now) {
        RandomSource r = p.getRandom();
        float prog = s.count / (float) s.required;

        int slices = ModSounds.FART_SLICES[s.tier];
        int idx = (int) Math.min(
                slices - 1,
                ((long) (s.count - 1) * slices) / s.required
        );

        SoundHelper.play(
                p,
                ModSounds.FART.get(idx),
                0.75f + 0.25f * prog,
                1.0f + (r.nextFloat() - 0.5f) * 0.06f
        );

        if (s.count == 1 || (s.count % 2 == 0 && now - s.lastGrunt >= 20)) {
            grunt(p, prog);
            s.lastGrunt = now;
        }
    }

    private static void grunt(ServerPlayer p, float prog) {
        RandomSource r = p.getRandom();

        RegistryObject<SoundEvent> g =
                prog < 0.34f ? ModSounds.STRAIN_1 :
                (prog < 0.75f ? ModSounds.STRAIN_2 : ModSounds.STRAIN_3);

        SoundHelper.play(
                p,
                g,
                0.5f + 0.5f * prog,
                1.0f + (r.nextFloat() - 0.5f) * 0.12f
        );
    }

    private static Vec3 backVec(ServerPlayer p) {
        Vec3 look = p.getLookAngle();

        double bx = -look.x;
        double bz = -look.z;
        double len = Math.sqrt(bx * bx + bz * bz);

        if (len < 1.0E-3) {
            double yaw = Math.toRadians(p.getYRot());
            bx = Math.sin(yaw);
            bz = -Math.cos(yaw);
        } else {
            bx /= len;
            bz /= len;
        }

        return new Vec3(bx, 0, bz);
    }

    // EVACUAZIONE: SOLO HEMODYNAMICS

    private static void finishStrain(ServerPlayer p, Session s) {
        SESSIONS.remove(p.getUUID());
        sendState(p, 0, 0, 0);

        ServerLevel level = p.serverLevel();
        Vec3 back = backVec(p);

        Vec3 origin = new Vec3(
                p.getX() + back.x * 0.45,
                p.getY() + 0.65,
                p.getZ() + back.z * 0.45
        );

        // Nuovo effetto direzionale Hemodynamics.
        HemodynamicsBridge.evacuationJet(level, p, origin, back, s.tier);

        if (s.tier >= ToiletConfig.FINALE_MIN_TIER.get()) {
            SoundHelper.play(p, ModSounds.SCREAM, 1.0f, 1.0f);
            SoundHelper.play(p, ModSounds.EXPLOSION, 0.9f, 1.0f);
        } else {
            SoundHelper.play(p, ModSounds.SPLAT, 0.9f, 1.0f);
        }

        setBar(p, 0f);
    }

    // WC

    public static void startToilet(ServerPlayer p, BlockPos pos) {
        if (SESSIONS.containsKey(p.getUUID()) ||
                !p.isAlive() || p.isSpectator() || p.isCreative()) return;

        float bar = getBar(p);

        if (bar < 1f) {
            p.displayClientMessage(
                    Component.translatable("message.toiletsurvival.not_needed"),
                    true
            );
            return;
        }

        int tier = ToiletConfig.tierFor(bar);
        int duration = Math.max(40, ToiletConfig.pressesFor(tier) * 5);

        Session s = new Session(true, duration, tier, p.server.getTickCount());
        s.toiletPos = pos;

        SESSIONS.put(p.getUUID(), s);
        sendState(p, 2, 0, duration);
    }

    private static void tickSession(ServerPlayer p, Session s) {
        long now = p.server.getTickCount();

        if (!s.toilet) {
            if (now - s.last > ToiletConfig.STRAIN_TIMEOUT_TICKS.get()) {
                cancelSession(p, true);
            }
            return;
        }

        boolean stillThere =
                p.distanceToSqr(Vec3.atCenterOf(s.toiletPos)) <= 6.25 &&
                p.level().getBlockState(s.toiletPos).is(ModBlocks.TOILET.get());

        if (!stillThere) {
            cancelSession(p, true);
            return;
        }

        s.count++;

        if (s.count % 20 == 10) {
            grunt(p, s.count / (float) s.required);
        }

        if (s.count % 4 == 0) {
            sendState(p, 2, s.count, s.required);
        }

        if (s.count >= s.required) {
            SESSIONS.remove(p.getUUID());
            sendState(p, 0, 0, 0);
            SoundHelper.play(p, ModSounds.FLUSH, 1.0f, 1.0f);
            setBar(p, 0f);
        }
    }

    private static void cancelSession(ServerPlayer p, boolean message) {
        if (SESSIONS.remove(p.getUUID()) != null) {
            sendState(p, 0, 0, 0);

            if (message) {
                p.displayClientMessage(
                        Component.translatable("message.toiletsurvival.cancelled"),
                        true
                );
            }
        }
    }

    // DIGESTIONE ED ESPLOSIONE INTESTINALE

    private static void digest(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();

        float pending = t.getFloat(KEY_PENDING);
        float bar = t.getFloat(KEY_BAR);

        if (pending > 0f) {
            float moved = Math.min(
                    pending,
                    (float) (double) ToiletConfig.DIGEST_PER_SECOND.get()
            );

            pending -= moved;
            bar += moved;
            t.putFloat(KEY_PENDING, pending);
        }

        bar = Math.min(bar, 100f);

        if (stageOf(bar) > t.getInt(KEY_STAGE)) {
            SoundHelper.play(p, ModSounds.RUMBLE, 0.9f, 1.0f);
        }

        setBar(p, bar);

        if (bar >= 100f && ToiletConfig.EXPLOSION_ENABLED.get()) {
            explode(p);
        }
    }

    private static void explode(ServerPlayer p) {
        cancelSession(p, false);

        ServerLevel level = p.serverLevel();

        // Nuovo effetto radiale Hemodynamics.
        HemodynamicsBridge.intestinalExplosion(level, p);

        SoundHelper.play(p, ModSounds.SCREAM, 1.0f, 1.0f);
        SoundHelper.play(p, ModSounds.EXPLOSION, 1.0f, 0.95f);

        p.getPersistentData().putFloat(KEY_PENDING, 0f);
        setBar(p, 0f);

        p.hurt(ModDamage.explosion(level), Float.MAX_VALUE);
    }

    // EVENTI

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END ||
                e.side != LogicalSide.SERVER ||
                !(e.player instanceof ServerPlayer p)) return;

        if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
            if (SESSIONS.containsKey(p.getUUID())) {
                cancelSession(p, false);
            }
            return;
        }

        Session s = SESSIONS.get(p.getUUID());

        if (s != null) {
            tickSession(p, s);
        }

        if (p.tickCount % 20 == 0) {
            digest(p);
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isCreative()) return;

        ItemStack st = e.getItem();
        FoodProperties fp = st.getFoodProperties(p);

        if (fp == null) return;

        CompoundTag t = p.getPersistentData();

        float add = (float) (
                fp.getNutrition() * ToiletConfig.FOOD_MULTIPLIER.get()
        );

        t.putFloat(
                KEY_PENDING,
                Math.min(t.getFloat(KEY_PENDING) + add, 400f)
        );
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            syncBar(p, true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            syncBar(p, true);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            syncBar(p, true);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag nt = e.getEntity().getPersistentData();

        if (e.isWasDeath()) {
            nt.putFloat(KEY_BAR, 0f);
            nt.putFloat(KEY_PENDING, 0f);
            nt.putInt(KEY_STAGE, 0);
        } else {
            CompoundTag ot = e.getOriginal().getPersistentData();

            nt.putFloat(KEY_BAR, ot.getFloat(KEY_BAR));
            nt.putFloat(KEY_PENDING, ot.getFloat(KEY_PENDING));
            nt.putInt(KEY_STAGE, ot.getInt(KEY_STAGE));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            cancelSession(p, false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();

        SESSIONS.remove(id);
        LAST_SENT.remove(id);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        SESSIONS.clear();
        LAST_SENT.clear();
    }
}
