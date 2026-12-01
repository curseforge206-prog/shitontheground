package com.toiletsurvival.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Effetti visivi: niente fumo ne' nuvole, solo frammenti solidi e gocce. */
public class FxSpawner {
    // pezzi del "modello" del giocatore: pelle, maglia, pantaloni, capelli, scarpe
    private static final BlockState[] BODY = {
            Blocks.WHITE_TERRACOTTA.defaultBlockState(), Blocks.CYAN_WOOL.defaultBlockState(), Blocks.BLUE_WOOL.defaultBlockState(),
            Blocks.BROWN_TERRACOTTA.defaultBlockState(), Blocks.GRAY_CONCRETE.defaultBlockState()};
    private static final BlockState[] BROWN = {
            Blocks.BROWN_WOOL.defaultBlockState(), Blocks.BROWN_CONCRETE.defaultBlockState(), Blocks.BROWN_TERRACOTTA.defaultBlockState()};

    public static void spawn(ClientLevel level, int type, double x, double y, double z, float backX, float backZ, int tier) {
        if (type == 0) explosion(level, x, y, z); else evacuation(level, x, y, z, backX, backZ, tier);
    }

    private static void explosion(ClientLevel level, double x, double y, double z) {
        RandomSource r = level.random;
        for (int i = 0; i < 200; i++) {
            double[] d = dir(r);
            double speed = 0.25 + r.nextDouble() * 0.75;
            BlockState st = BODY[r.nextInt(BODY.length)];
            add(level, new FragmentParticle(level, x + (r.nextDouble() - 0.5) * 0.5, y + (r.nextDouble() - 0.5) * 1.4, z + (r.nextDouble() - 0.5) * 0.5,
                    d[0] * speed, d[1] * speed + 0.2, d[2] * speed, st, 0.8f + r.nextFloat() * 1.0f, 50 + r.nextInt(50)));
        }
        for (int i = 0; i < 220; i++) {
            double[] d = dir(r);
            double speed = 0.3 + r.nextDouble() * 1.0;
            add(level, new FragmentParticle(level, x, y, z, d[0] * speed, d[1] * speed + 0.15, d[2] * speed,
                    BROWN[r.nextInt(BROWN.length)], 0.5f + r.nextFloat() * 0.7f, 30 + r.nextInt(40)));
        }
    }

    private static void evacuation(ClientLevel level, double x, double y, double z, float backX, float backZ, int tier) {
        RandomSource r = level.random;
        int n = 25 + tier * 10;
        for (int i = 0; i < n; i++) {
            double[] d = dir(r);
            double speed = 0.08 + r.nextDouble() * 0.30;
            double vx = backX * (0.12 + r.nextDouble() * 0.35) + d[0] * speed;
            double vz = backZ * (0.12 + r.nextDouble() * 0.35) + d[2] * speed;
            double vy = 0.08 + r.nextDouble() * 0.30 + Math.abs(d[1]) * 0.1;
            add(level, new FragmentParticle(level, x, y, z, vx, vy, vz, BROWN[r.nextInt(BROWN.length)],
                    0.4f + r.nextFloat() * 0.5f, 25 + r.nextInt(30)));
        }
        for (int i = 0; i < 2 + tier; i++) {
            add(level, new FragmentParticle(level, x, y, z, backX * 0.2 + (r.nextDouble() - 0.5) * 0.15, 0.15 + r.nextDouble() * 0.2,
                    backZ * 0.2 + (r.nextDouble() - 0.5) * 0.15, BROWN[r.nextInt(BROWN.length)], 1.2f + r.nextFloat() * 0.6f, 50 + r.nextInt(30)));
        }
    }

    /** Goccia marrone che cola da un'entita' sporca. */
    public static void drip(ClientLevel level, net.minecraft.world.entity.Entity e) {
        RandomSource r = level.random;
        double x = e.getX() + (r.nextDouble() - 0.5) * e.getBbWidth();
        double y = e.getY() + r.nextDouble() * e.getBbHeight();
        double z = e.getZ() + (r.nextDouble() - 0.5) * e.getBbWidth();
        add(level, new FragmentParticle(level, x, y, z, 0, -0.02, 0, BROWN[r.nextInt(BROWN.length)], 0.3f, 18 + r.nextInt(10)));
    }

    private static double[] dir(RandomSource r) {
        double a = r.nextGaussian(), b = r.nextGaussian(), c = r.nextGaussian();
        double len = Math.sqrt(a * a + b * b + c * c);
        if (len < 1.0E-4) return new double[]{0, 1, 0};
        return new double[]{a / len, b / len, c / len};
    }

    private static void add(ClientLevel level, FragmentParticle p) {
        Minecraft.getInstance().particleEngine.add(p);
    }
}
