package com.toiletsurvival.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.world.level.block.state.BlockState;

/** Frammento solido con fisica (gravita', rimbalzo sul terreno), durata e dimensione personalizzate. */
public class FragmentParticle extends TerrainParticle {
    public FragmentParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                            BlockState state, float scale, int life) {
        super(level, x, y, z, vx, vy, vz, state);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.quadSize *= scale;
        this.lifetime = life;
        this.gravity = 0.9f;
        this.friction = 0.98f;
        this.rCol = 1.0f;
        this.gCol = 1.0f;
        this.bCol = 1.0f;
    }
}
