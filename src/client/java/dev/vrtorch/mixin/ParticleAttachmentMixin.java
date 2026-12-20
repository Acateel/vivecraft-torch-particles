package dev.vrtorch.mixin;

import dev.vrtorch.particle.AttachedFlames;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** No per-particle fields or tick/render injections. Called only for this mod's tracked flames. */
@Mixin(Particle.class)
public abstract class ParticleAttachmentMixin implements AttachedFlames.ParticleHandle {
  @Shadow protected double x, y, z, xo, yo, zo;

  @Shadow
  public abstract void setPos(double x, double y, double z);

  @Shadow
  public abstract boolean isAlive();

  @Shadow
  public abstract void remove();

  @Override
  public boolean vrtorch$isAlive() {
    return isAlive();
  }

  @Override
  public void vrtorch$remove() {
    remove();
  }

  @Override
  public void vrtorch$shift(double dx, double dy, double dz) {
    setPos(x + dx, y + dy, z + dz);
    // Both endpoints must move together, or vanilla interpolation draws a trail to the old hand.
    xo += dx;
    yo += dy;
    zo += dz;
  }
}
