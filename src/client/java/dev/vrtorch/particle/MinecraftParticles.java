package dev.vrtorch.particle;

import dev.vrtorch.config.ModConfig;
import dev.vrtorch.mixin.LevelRendererAccessor;
import dev.vrtorch.particle.TorchParticleEmitter.*;
import dev.vrtorch.vr.TorchTipTransform.Point;
import dev.vrtorch.vr.VivecraftPoseProvider;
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
  private final AttachedFlames flames = new AttachedFlames();
  private static final Hand[] HANDS = Hand.values();
  private final Object[] owners = new Object[2];
  private final int[] ownerSlots = {-1, -1};
  private final Kind[] ownerKinds = {Kind.NONE, Kind.NONE};
  private Object attachmentWorld;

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
  public void updateHand(Hand hand, Kind kind, Point point) {
    if (attachmentWorld != minecraft.level) {
      reset();
      attachmentWorld = minecraft.level;
    }
    int h = hand.ordinal();
    owners[h] = identity(hand);
    ownerSlots[h] = slot(hand);
    ownerKinds[h] = kind;
    flames.update(hand, point);
  }

  @Override
  public void clearHand(Hand hand) {
    flames.clear(hand);
    int h = hand.ordinal();
    owners[h] = null;
    ownerSlots[h] = -1;
    ownerKinds[h] = Kind.NONE;
  }

  @Override
  public void reset() {
    flames.reset();
    for (Hand hand : HANDS) {
      int h = hand.ordinal();
      owners[h] = null;
      ownerSlots[h] = -1;
      ownerKinds[h] = Kind.NONE;
    }
    attachmentWorld = null;
  }

  /** Render callbacks move living flames only; all emission stays on the client tick. */
  public void updateRender(VivecraftPoseProvider poses, ModConfig config, boolean allowed) {
    if (!flames.hasParticles()) return;
    if (!allowed || !config.enabled() || attachmentWorld != minecraft.level) {
      reset();
      return;
    }
    if (!poses.isVRActive()) {
      reset();
      return;
    }
    if (!flames.claimRenderFrame(poses.renderFrameId())) return;
    if (!poses.beginRenderFrame()) {
      reset();
      return;
    }
    for (Hand hand : HANDS) {
      if (!flames.hasParticles(hand)) continue;
      int h = hand.ordinal();
      Kind kind = kind(hand);
      if (kind != ownerKinds[h] || identity(hand) != owners[h] || slot(hand) != ownerSlots[h]) {
        clearHand(hand);
        continue;
      }
      var effect =
          kind == Kind.TORCH ? config.torch() : kind == Kind.SOUL_TORCH ? config.soulTorch() : null;
      if (effect == null || !effect.enabled()) {
        clearHand(hand);
        continue;
      }
      var point =
          poses.tip(
              hand,
              kind,
              effect.localTipOffset(),
              hand == Hand.MAIN ? config.mainHandOffset() : config.offHandOffset());
      flames.update(hand, point);
    }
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
    if (created != null) flames.attach(hand, type, (AttachedFlames.ParticleHandle) created);
  }
}
