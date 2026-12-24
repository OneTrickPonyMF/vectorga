package com.vectorga.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Espora pálida que flota lento y se apaga de a poco. */
public class SporeParticle extends TextureSheetParticle {
    SporeParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx + (random.nextDouble() - 0.5) * 0.004;
        this.yd = vy;
        this.zd = vz + (random.nextDouble() - 0.5) * 0.004;
        this.gravity = 0F;
        this.friction = 0.99F;
        this.hasPhysics = false;
        this.lifetime = 60 + random.nextInt(41);
        this.quadSize = 0.035F + random.nextFloat() * 0.03F;
        this.alpha = 0.85F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (age > lifetime / 2) {
            alpha = 0.85F * (lifetime - age) / (lifetime / 2F);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new SporeParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
