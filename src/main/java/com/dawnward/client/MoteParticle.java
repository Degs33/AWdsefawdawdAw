package com.dawnward.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class MoteParticle extends TextureSheetParticle {
    protected MoteParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        super(level, x, y, z);
        xd = dx;
        yd = dy;
        zd = dz;
        gravity = 0;
        friction = 0.9F;
        lifetime = 12 + random.nextInt(14);
        quadSize = 0.05F + random.nextFloat() * 0.05F;
    }

    @Override
    public void tick() {
        super.tick();
        alpha = 1 - (float) age / lifetime;
    }

    @Override
    public int getLightColor(float partial) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            MoteParticle mote = new MoteParticle(level, x, y, z, dx, dy, dz);
            mote.pickSprite(sprites);
            return mote;
        }
    }
}
