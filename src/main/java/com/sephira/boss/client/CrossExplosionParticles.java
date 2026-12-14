package com.sephira.boss.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;

/**
 * Spawns the towering vertical & horizontal Golden Cross-Explosion particle pillar on clients.
 */
public final class CrossExplosionParticles {
    private CrossExplosionParticles() {}

    public static void spawn(double x, double y, double z, float scale) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        level.addParticle(ParticleTypes.FLASH, x, y + 1.5, z, 0, 0, 0);

        // Giant vertical pillar of the Golden Cross
        for (int i = 0; i < 48; i++) {
            double py = y + (i * 0.65D * scale);
            double spread = 0.65D * scale;
            level.addParticle(ParticleTypes.END_ROD,
                    x + (level.random.nextDouble() - 0.5D) * spread,
                    py,
                    z + (level.random.nextDouble() - 0.5D) * spread,
                    0.0D, 0.22D, 0.0D);
            if (i % 2 == 0) {
                level.addParticle(ParticleTypes.FLAME,
                        x + (level.random.nextDouble() - 0.5D) * spread * 1.4,
                        py,
                        z + (level.random.nextDouble() - 0.5D) * spread * 1.4,
                        0.0D, 0.14D, 0.0D);
            }
        }

        // Giant horizontal crossbars (East-West & North-South arms at height y + 16*scale)
        double barY = y + 16.0D * scale;
        for (int i = -18; i <= 18; i++) {
            double off = i * 0.65D * scale;
            level.addParticle(ParticleTypes.END_ROD, x + off, barY, z, 0, 0.04, 0);
            level.addParticle(ParticleTypes.END_ROD, x, barY, z + off, 0, 0.04, 0);
            if (Math.abs(i) % 2 == 0) {
                level.addParticle(ParticleTypes.FLAME, x + off, barY + (level.random.nextDouble() - 0.5D) * 0.7D, z, 0, 0.03, 0);
                level.addParticle(ParticleTypes.FLAME, x, barY + (level.random.nextDouble() - 0.5D) * 0.7D, z + off, 0, 0.03, 0);
            }
        }

        // Ground radial shockwave ring
        for (int k = 0; k < 44; k++) {
            double ang = (Math.PI * 2.0D * k) / 44.0D;
            double vx = Math.cos(ang) * 0.55D * scale;
            double vz = Math.sin(ang) * 0.55D * scale;
            level.addParticle(ParticleTypes.END_ROD, x + Math.cos(ang) * 1.5, y + 0.5, z + Math.sin(ang) * 1.5, vx, 0.08, vz);
        }
    }
}
