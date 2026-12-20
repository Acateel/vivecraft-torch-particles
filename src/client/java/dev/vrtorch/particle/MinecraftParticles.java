package dev.vrtorch.particle;

import dev.vrtorch.mixin.LevelRendererAccessor;
import dev.vrtorch.particle.TorchParticleEmitter.*;
import dev.vrtorch.vr.TorchTipTransform.Point;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Thin Minecraft boundary. Uses the normal, non-forced world particle path. */
public final class MinecraftParticles implements Inventory, ParticleSink {
  private final Minecraft minecraft;

  public MinecraftParticles(Minecraft minecraft) {
    this.minecraft = minecraft;
  }

  private ItemStack stack(Hand hand) {
    return minecraft.player.getItemInHand(
        hand == Hand.MAIN ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
  }

  @Override
  public Kind kind(Hand hand) {
    var stack = stack(hand);
    if (stack.is(Items.TORCH)) return Kind.TORCH;
    if (stack.is(Items.SOUL_TORCH)) return Kind.SOUL_TORCH;
    if (stack.is(Items.REDSTONE_TORCH)) return Kind.REDSTONE_TORCH;
    return Kind.NONE;
  }

  @Override
  public Object identity(Hand hand) {
    return stack(hand);
  }

  @Override
  public int slot(Hand hand) {
    return hand == Hand.MAIN ? minecraft.player.getInventory().selected : 40;
  }

  @Override
  public void emit(Hand hand, Particle type, Point position, double jitter, double scale) {
    var level = minecraft.level;
    if (level == null) return;
    ParticleOptions particle =
        switch (type) {
          case FLAME -> ParticleTypes.FLAME;
          case SOUL_FLAME -> ParticleTypes.SOUL_FIRE_FLAME;
          case SMOKE -> ParticleTypes.SMOKE;
          case DUST -> DustParticleOptions.REDSTONE;
          case DEBUG -> ParticleTypes.END_ROD;
        };
    var random = level.random;
    double x = position.x() + (random.nextDouble() * 2 - 1) * jitter;
    double y = position.y() + (random.nextDouble() * 2 - 1) * jitter;
    double z = position.z() + (random.nextDouble() * 2 - 1) * jitter;
    // Smoke scales its random base motion by .1 and ADDS supplied velocity unchanged.
    // Particle physics and constructor jitter remain entirely vanilla.
    double up = TorchParticleEmitter.velocityY(type, random.nextDouble());
    var created =
        ((LevelRendererAccessor) minecraft.levelRenderer)
            .vrtorch$createParticle(particle, false, x, y, z, 0, up, 0);
    if (created != null && scale != 1) created.scale((float) scale);
  }
}
