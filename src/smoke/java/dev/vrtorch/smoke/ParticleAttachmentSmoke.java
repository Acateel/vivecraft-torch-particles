package dev.vrtorch.smoke;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.vrtorch.particle.AttachedFlames;
import dev.vrtorch.particle.TorchParticleEmitter.Hand;
import dev.vrtorch.vr.TorchTipTransform.Point;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;

/**
 * Verifies the real Mixin against Minecraft's position fields and bounding box, without a VR fake.
 */
final class ParticleAttachmentSmoke {
  static void verify() {
    var tracker = new AttachedFlames();
    tracker.update(Hand.MAIN, new Point(1, 2, 3));
    var flame = new Probe();
    var smoke = new Probe();
    tracker.attach(
        Hand.MAIN,
        dev.vrtorch.particle.TorchParticleEmitter.Particle.FLAME,
        (AttachedFlames.ParticleHandle) flame);
    tracker.attach(
        Hand.MAIN,
        dev.vrtorch.particle.TorchParticleEmitter.Particle.SMOKE,
        (AttachedFlames.ParticleHandle) smoke);
    tracker.update(Hand.MAIN, new Point(11, 6, 0));
    double[] actual = flame.positions();
    double[] expected = {11, 6, 0, 10.75, 5.75, -.25};
    for (int i = 0; i < actual.length; i++)
      require(Math.abs(actual[i] - expected[i]) < 1e-8, "Particle position/interpolation mismatch");
    require(flame.getBoundingBox().minY == 6, "Bounding box was left at the old flame position");
    require(smoke.positions()[0] == 1, "Smoke was attached unexpectedly");
    tracker.reset();
    require(!flame.isAlive() && smoke.isAlive(), "Attachment cleanup touched wrong particles");
  }

  private static void require(boolean value, String message) {
    if (!value) throw new IllegalStateException(message);
  }

  private static class Probe extends Particle {
    Probe() {
      super(null, 1, 2, 3);
      xo = .75;
      yo = 1.75;
      zo = 2.75;
    }

    double[] positions() {
      return new double[] {x, y, z, xo, yo, zo};
    }

    public void render(VertexConsumer consumer, Camera camera, float delta) {}

    public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }
  }
}
