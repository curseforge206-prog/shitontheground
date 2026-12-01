package com.toiletsurvival.util;

import com.toiletsurvival.ToiletConfig;
import com.toiletsurvival.block.PoopBlock;
import com.toiletsurvival.block.StainBlock;
import com.toiletsurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import com.toiletsurvival.network.SmearPacket;
import com.toiletsurvival.network.ToiletNetwork;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class StainHelper {

    private static boolean isFree(ServerLevel level, BlockPos c) {
        BlockState s = level.getBlockState(c);
        return s.isAir() || s.is(ModBlocks.STAIN.get()) || (s.canBeReplaced() && s.getFluidState().isEmpty());
    }

    /** Scansione verso il basso: primo spazio libero con un blocco solido sotto. */
    public static BlockPos findGround(ServerLevel level, Vec3 pos) {
        int x = (int) Math.floor(pos.x), z = (int) Math.floor(pos.z), y0 = (int) Math.floor(pos.y) + 1;
        for (int y = y0; y >= y0 - 5; y--) {
            BlockPos c = new BlockPos(x, y, z), below = c.below();
            if (isFree(level, c) && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return c;
        }
        return null;
    }

    /** Evacuazione: macchia centrale + cacca principale (taglia = difficolta'), 15-30 schizzi radiali, 1-4 pezzi minori. */
    public static void evacuation(ServerLevel level, Vec3 origin, int tier) {
        RandomSource r = level.random;
        int life = ToiletConfig.EVAC_STAIN_LIFETIME.get();
        BlockPos center = findGround(level, origin);
        if (center == null) return;
        PoopBlock.place(level, center, tier + 1, true, life);

        int pieces = 1 + r.nextInt(4);
        for (int i = 0; i < pieces; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 1.0 + r.nextDouble() * 1.8;
            BlockPos g = findGround(level, origin.add(Math.cos(a) * d, 0, Math.sin(a) * d));
            if (g != null && !g.equals(center)) PoopBlock.place(level, g, 1 + r.nextInt(Math.max(1, tier + 1)), false, life);
        }

        int splashes = 15 + r.nextInt(16);
        double reach = 1.6 + tier * 0.6;
        for (int i = 0; i < splashes; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.5 + r.nextDouble() * reach;
            BlockPos g = findGround(level, origin.add(Math.cos(a) * d, 0, Math.sin(a) * d));
            if (g != null) StainBlock.addFace(level, g, Direction.DOWN, false, life);
        }
    }

    /** Esplosione: raggi in tutte le direzioni, macchie su pavimento, pareti e soffitto. */
    public static void explosion(ServerLevel level, Vec3 center, Entity source) {
        RandomSource r = level.random;
        int life = ToiletConfig.EXPLOSION_STAIN_LIFETIME.get();
        int rays = ToiletConfig.STAIN_RAYS.get();
        for (int i = 0; i < rays; i++) {
            Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
            if (d.lengthSqr() < 1.0E-4) continue;
            d = d.normalize().scale(4.0 + r.nextDouble() * 4.0);
            BlockHitResult hit = level.clip(new ClipContext(center, center.add(d), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
            if (hit.getType() != HitResult.Type.BLOCK) continue;
            Direction face = hit.getDirection();
            BlockPos cell = hit.getBlockPos().relative(face);
            Direction support = face.getOpposite();
            StainBlock.addFace(level, cell, support, r.nextInt(8) == 0, life);
            for (Direction dir : Direction.values()) {
                if (dir.getAxis() == face.getAxis()) continue;
                if (r.nextFloat() < 0.30f) StainBlock.addFace(level, cell.relative(dir), support, false, life);
            }
        }
    }

    /**
     * Spruzzo dell'evacuazione: cono dietro al giocatore. Macchie su muri, soffitto e pavimento;
     * giocatori e mob dentro al cono (con linea di vista libera) restano sporchi.
     */
    public static void evacuationSpray(ServerLevel level, Entity source, Vec3 origin, Vec3 back, int tier) {
        RandomSource r = level.random;
        int life = ToiletConfig.EVAC_STAIN_LIFETIME.get();
        double reach = 3.0 + tier * 1.2;

        if (ToiletConfig.EVAC_SPRAY_WALLS.get()) {
            int rays = 16 + tier * 8;
            for (int i = 0; i < rays; i++) {
                double yaw = Math.atan2(back.z, back.x) + (r.nextDouble() - 0.5) * Math.toRadians(110);
                double pitch = (r.nextDouble() - 0.45) * 1.1;
                double ch = Math.cos(pitch);
                Vec3 d = new Vec3(Math.cos(yaw) * ch, Math.sin(pitch), Math.sin(yaw) * ch).scale(reach * (0.5 + 0.5 * r.nextDouble()));
                BlockHitResult hit = level.clip(new ClipContext(origin, origin.add(d), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
                if (hit.getType() != HitResult.Type.BLOCK) continue;
                Direction face = hit.getDirection();
                BlockPos cell = hit.getBlockPos().relative(face);
                Direction support = face.getOpposite();
                StainBlock.addFace(level, cell, support, false, life);
                for (Direction dir : Direction.values()) {
                    if (dir.getAxis() == face.getAxis()) continue;
                    if (r.nextFloat() < 0.35f) StainBlock.addFace(level, cell.relative(dir), support, false, life);
                }
            }
        }

        if (ToiletConfig.SMEAR_ENTITIES.get()) {
            AABB box = new AABB(origin, origin).inflate(reach);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, en -> en != source && en.isAlive() && !en.isSpectator())) {
                Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(origin);
                double dist = to.length();
                if (dist > reach || dist < 1.0E-3) continue;
                if (to.normalize().dot(back) < 0.35) continue;   // solo dentro al cono dietro al giocatore
                BlockHitResult los = level.clip(new ClipContext(origin, origin.add(to), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
                if (los.getType() == HitResult.Type.BLOCK) continue;   // c'e' un muro in mezzo
                ToiletNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e),
                        new SmearPacket(e.getId(), ToiletConfig.SMEAR_SECONDS.get() * 20));
            }
        }
    }
}
