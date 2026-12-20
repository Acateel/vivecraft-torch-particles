package dev.vrtorch.particle;

import static dev.vrtorch.particle.TorchParticleEmitter.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.vrtorch.vr.TorchTipTransform.Point;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class AttachedFlamesTest {
  @Test
  void stereoPassesClaimOneRenderUpdateAndResetAllowsNewWorldFrames() {
    var attached = new AttachedFlames();
    assertTrue(attached.claimRenderFrame(12));
    assertFalse(attached.claimRenderFrame(12));
    assertFalse(attached.claimRenderFrame(11));
    assertTrue(attached.claimRenderFrame(13));
    attached.reset();
    assertTrue(attached.claimRenderFrame(0));
    assertFalse(attached.claimRenderFrame(-1));
  }

  static class Fake implements AttachedFlames.ParticleHandle {
    double x, y, z, previousX, previousY, previousZ;
    boolean alive = true;

    Fake(double x, double y, double z) {
      this.x = x;
      this.y = y;
      this.z = z;
      previousX = x - .01;
      previousY = y - .01;
      previousZ = z;
    }

    public boolean vrtorch$isAlive() {
      return alive;
    }

    public void vrtorch$remove() {
      alive = false;
    }

    public void vrtorch$shift(double dx, double dy, double dz) {
      x += dx;
      y += dy;
      z += dz;
      previousX += dx;
      previousY += dy;
      previousZ += dz;
    }
  }

  @Test
  void flameFollowsEmitterWithoutLeavingInterpolationAtItsOldPosition() {
    var attached = new AttachedFlames();
    attached.update(Hand.MAIN, new Point(10, 64, 30));
    var fire = new Fake(10.02, 64.1, 30);
    attached.attach(Hand.MAIN, Particle.FLAME, fire);
    attached.update(Hand.MAIN, new Point(20, 65, 25));
    assertEquals(20.02, fire.x, 1e-8);
    assertEquals(65.1, fire.y, 1e-8);
    assertEquals(25, fire.z, 1e-8);
    assertEquals(20.01, fire.previousX, 1e-8);
    assertEquals(65.09, fire.previousY, 1e-8);
    assertEquals(25, fire.previousZ, 1e-8);
    for (int pass = 0; pass < 6; pass++) attached.update(Hand.MAIN, new Point(20, 65, 25));
    assertEquals(20.02, fire.x, 1e-8);
  }

  @Test
  void bothHandsFollowTheirOwnTorchAndSmokeDustDebugNeverMoveWithThem() {
    var attached = new AttachedFlames();
    attached.update(Hand.MAIN, new Point(1, 2, 3));
    attached.update(Hand.OFF, new Point(-1, 2, 3));
    var flame = new Fake(1, 2, 3);
    var soul = new Fake(-1, 2, 3);
    attached.attach(Hand.MAIN, Particle.FLAME, flame);
    attached.attach(Hand.OFF, Particle.SOUL_FLAME, soul);
    var free = new ArrayList<Fake>();
    for (var type : new Particle[] {Particle.SMOKE, Particle.DUST, Particle.DEBUG}) {
      var p = new Fake(1, 2, 3);
      free.add(p);
      attached.attach(Hand.MAIN, type, p);
    }
    attached.update(Hand.MAIN, new Point(6, 2, 3));
    attached.update(Hand.OFF, new Point(-8, 2, 3));
    assertEquals(6, flame.x);
    assertEquals(-8, soul.x);
    attached.clear(Hand.MAIN);
    assertFalse(flame.alive);
    assertTrue(soul.alive);
    for (var p : free) {
      assertEquals(1, p.x);
      assertTrue(p.alive);
    }
  }

  @Test
  void invalidTrackingDiscardsFireInsteadOfFreezingItAtAnOldPosition() {
    var attached = new AttachedFlames();
    attached.update(Hand.MAIN, new Point(1, 2, 3));
    var fire = new Fake(1, 2, 3);
    attached.attach(Hand.MAIN, Particle.FLAME, fire);
    attached.update(Hand.MAIN, new Point(Double.NaN, 2, 3));
    assertFalse(fire.alive);
    assertFalse(attached.hasParticles());
    var stale = new Fake(1, 2, 3);
    attached.attach(Hand.MAIN, Particle.FLAME, stale);
    assertFalse(stale.alive);
  }

  @Test
  void expiredFlamesAndWorldResetReleaseAllReferences() {
    var attached = new AttachedFlames();
    attached.update(Hand.MAIN, new Point(0, 0, 0));
    var dead = new Fake(0, 0, 0);
    attached.attach(Hand.MAIN, Particle.FLAME, dead);
    dead.alive = false;
    attached.update(Hand.MAIN, new Point(1, 0, 0));
    assertFalse(attached.hasParticles());
    var fire = new Fake(1, 0, 0);
    attached.attach(Hand.MAIN, Particle.FLAME, fire);
    assertTrue(attached.hasParticles());
    attached.reset();
    assertFalse(fire.alive);
    assertFalse(attached.hasParticles());
  }

  @Test
  void attachmentStorageIsBoundedEvenIfAnotherModExtendsParticleLifetime() {
    var attached = new AttachedFlames();
    attached.update(Hand.MAIN, new Point(0, 0, 0));
    var all = new ArrayList<Fake>();
    for (int i = 0; i < 200; i++) {
      var p = new Fake(0, 0, 0);
      all.add(p);
      attached.attach(Hand.MAIN, Particle.FLAME, p);
    }
    assertTrue(all.stream().filter(p -> p.alive).count() <= 64);
    attached.reset();
    assertEquals(0, all.stream().filter(p -> p.alive).count());
  }
}
