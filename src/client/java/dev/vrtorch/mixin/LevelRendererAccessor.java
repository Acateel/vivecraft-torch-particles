package dev.vrtorch.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Uses the vanilla distance/settings filter and returns only the newly requested particle. */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
  @Invoker("addParticleInternal")
  Particle vrtorch$createParticle(
      ParticleOptions options,
      boolean force,
      double x,
      double y,
      double z,
      double vx,
      double vy,
      double vz);
}
