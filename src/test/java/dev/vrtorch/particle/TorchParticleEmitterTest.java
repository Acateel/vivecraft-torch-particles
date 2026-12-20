package dev.vrtorch.particle;

import static dev.vrtorch.particle.TorchParticleEmitter.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.vrtorch.config.ModConfig;
import dev.vrtorch.vr.PoseProvider;
import dev.vrtorch.vr.TorchTipTransform.Point;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TorchParticleEmitterTest {
  @Test
  void publishesLiveHandAnchorsAndClearsAttachmentsOnTrackingLossAndReset() {
    var f =
        new Fake() {
          final Point[] anchors = new Point[2];

          @Override
          public void updateHand(Hand hand, Kind kind, Point point) {
            anchors[hand.ordinal()] = point;
          }

          @Override
          public void clearHand(Hand hand) {
            anchors[hand.ordinal()] = null;
          }

          @Override
          public void reset() {
            anchors[0] = anchors[1] = null;
          }
        };
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    var world = new Object();
    run(e, world, 0, 20, Quality.ALL);
    assertNotNull(f.anchors[0]);
    assertNotNull(f.anchors[1]);
    f.tracked[0] = false;
    run(e, world, 20, 1, Quality.ALL);
    assertNull(f.anchors[0]);
    assertNotNull(f.anchors[1]);
    e.reset();
    assertNull(f.anchors[0]);
    assertNull(f.anchors[1]);
  }

  static class Fake implements PoseProvider, Inventory, ParticleSink {
    boolean active = true;
    boolean[] tracked = {true, true};
    Kind[] kinds = {Kind.TORCH, Kind.SOUL_TORCH};
    Object[] stacks = {new Object(), new Object()};
    List<Event> events = new ArrayList<>();

    public boolean beginFrame() {
      return active;
    }

    public Point tip(Hand h, Kind k, ModConfig.Offset itemOffset, ModConfig.Offset handOffset) {
      return tracked[h.ordinal()] ? new Point(h == Hand.MAIN ? 10 : -10, 65, 20) : null;
    }

    public Kind kind(Hand h) {
      return kinds[h.ordinal()];
    }

    public Object identity(Hand h) {
      return stacks[h.ordinal()];
    }

    public int slot(Hand h) {
      return 0;
    }

    public void emit(Hand h, Particle p, Point pos, double jitter, double scale) {
      events.add(new Event(h, p, pos, scale));
    }
  }

  record Event(Hand hand, Particle particle, Point point, double scale) {}

  @Test
  void emittedEffectsCarryConfiguredVisualSizeWhileDebugRemainsReadable() {
    var f = new Fake();
    var e = new TorchParticleEmitter(ModConfig.parse("{\"debug\":true}"), f, f, f);
    run(e, new Object(), 0, 200, Quality.ALL);
    assertTrue(f.events.stream().anyMatch(x -> x.particle == Particle.DEBUG));
    assertTrue(f.events.stream().anyMatch(x -> x.particle == Particle.FLAME));
    assertTrue(
        f.events.stream().filter(x -> x.particle != Particle.DEBUG).allMatch(x -> x.scale == .5));
    assertTrue(
        f.events.stream().filter(x -> x.particle == Particle.DEBUG).allMatch(x -> x.scale == 1));
  }

  static void run(TorchParticleEmitter e, Object world, int start, int ticks, Quality q) {
    for (int i = start; i < start + ticks; i++) e.tick(i, i * 50_000_000L, world, true, q);
  }

  @Test
  void logicalHandsChooseDistinctFlamesAndWorldPositions() {
    var f = new Fake();
    // Test requested per-hand rates with a sufficient budget; the new default 8/s cap is separate.
    var config = ModConfig.parse("{\"configVersion\":2,\"maxParticlesPerSecond\":12}");
    var e = new TorchParticleEmitter(config, f, f, f);
    run(e, new Object(), 0, 200, Quality.ALL);
    assertEquals(120, f.events.size(), 4);
    assertEquals(40, f.events.stream().filter(x -> x.particle == Particle.FLAME).count(), 1);
    assertEquals(40, f.events.stream().filter(x -> x.particle == Particle.SOUL_FLAME).count(), 1);
    assertTrue(f.events.stream().allMatch(x -> x.point.x() == (x.hand == Hand.MAIN ? 10 : -10)));
  }

  @Test
  void desktopMissingPoseEmptyHandsPauseAndWorldExitSuppressEmission() {
    var f = new Fake();
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    var world = new Object();
    f.active = false;
    run(e, world, 0, 20, Quality.ALL);
    assertTrue(f.events.isEmpty());
    f.active = true;
    f.tracked[0] = false;
    f.kinds[1] = Kind.NONE;
    run(e, world, 20, 20, Quality.ALL);
    assertTrue(f.events.isEmpty());
    f.tracked[0] = true;
    for (int i = 40; i < 60; i++) e.tick(i, i * 50_000_000L, world, false, Quality.ALL);
    for (int i = 60; i < 80; i++) e.tick(i, i * 50_000_000L, null, true, Quality.ALL);
    assertTrue(f.events.isEmpty());
  }

  @Test
  void itemChangesAndWorldChangesDiscardFractionalTimers() {
    var f = new Fake();
    f.kinds[1] = Kind.NONE;
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    var w = new Object();
    run(e, w, 0, 2, Quality.ALL);
    assertTrue(f.events.isEmpty());
    f.stacks[0] = new Object();
    run(e, w, 2, 1, Quality.ALL);
    assertTrue(f.events.isEmpty());
    run(e, new Object(), 3, 1, Quality.ALL);
    assertTrue(f.events.isEmpty());
    f.tracked[0] = false;
    run(e, w, 4, 1, Quality.ALL);
    f.tracked[0] = true;
    run(e, w, 5, 1, Quality.ALL);
    assertTrue(f.events.isEmpty());
  }

  @Test
  void extraStereoAndMirrorInvocationsCannotEmitTwice() {
    var f = new Fake();
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    var w = new Object();
    for (int i = 0; i < 200; i++)
      for (int pass = 0; pass < 8; pass++) e.tick(i, i * 50_000_000L, w, true, Quality.ALL);
    assertEquals(80, f.events.size(), 4);
  }

  @Test
  void vanillaSettingsReduceOrDisableBudget() {
    var f = new Fake();
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    var w = new Object();
    run(e, w, 0, 200, Quality.MINIMAL);
    assertTrue(f.events.isEmpty());
    run(e, w, 200, 200, Quality.DECREASED);
    assertEquals(40, f.events.size(), 4);
  }

  @Test
  void redstoneCanBeDisabledAndNeverEmitsSmoke() {
    var f = new Fake();
    f.kinds[0] = Kind.REDSTONE_TORCH;
    f.kinds[1] = Kind.NONE;
    var disabled = ModConfig.parse("{\"configVersion\":2,\"redstoneTorch\":{\"enabled\":false}}");
    var e = new TorchParticleEmitter(disabled, f, f, f);
    var w = new Object();
    run(e, w, 0, 20, Quality.ALL);
    assertTrue(f.events.isEmpty());
    e.configure(ModConfig.parse("{\"redstoneTorch\":{\"enabled\":true}}"));
    run(e, w, 20, 100, Quality.ALL);
    assertEquals(10, f.events.size());
    assertTrue(f.events.stream().allMatch(x -> x.particle == Particle.DUST));
  }

  @Test
  void debugMarkersShareTheHardBudget() {
    var f = new Fake();
    var config =
        ModConfig.parse("{\"configVersion\":2,\"debug\":true,\"maxParticlesPerSecond\":10}");
    var e = new TorchParticleEmitter(config, f, f, f);
    var w = new Object();
    for (int i = 0; i < 400; i++) {
      int before = f.events.size();
      run(e, w, i, 1, Quality.ALL);
      assertTrue(f.events.size() - before <= 2);
    }
    assertTrue(f.events.size() <= 200);
    assertTrue(f.events.stream().anyMatch(x -> x.particle == Particle.DEBUG));
  }

  @Test
  void pauseToggleAndTrackingLossDiscardAlreadyPendingEmission() {
    var f = new Fake();
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    var w = new Object();
    run(e, w, 0, 100, Quality.ALL);
    assertTrue(f.events.size() > 0);
    int before = f.events.size();
    e.tick(100, 5_000_000_000L, w, false, Quality.ALL);
    f.active = false;
    run(e, w, 101, 20, Quality.ALL);
    assertEquals(before, f.events.size());
    f.active = true;
    e.configure(ModConfig.parse("{\"enabled\":false}"));
    run(e, w, 121, 20, Quality.ALL);
    assertEquals(before, f.events.size());
    e.configure(ModConfig.defaults());
    run(e, w, 141, 2, Quality.ALL);
    assertEquals(before, f.events.size());
  }

  @Test
  void invalidFakeWorldCoordinatesAreNeverPassedToTheParticleSink() {
    var f =
        new Fake() {
          @Override
          public Point tip(Hand h, Kind k, ModConfig.Offset a, ModConfig.Offset b) {
            return new Point(Double.NaN, 65, 20);
          }
        };
    var e = new TorchParticleEmitter(ModConfig.defaults(), f, f, f);
    run(e, new Object(), 0, 200, Quality.ALL);
    assertTrue(f.events.isEmpty());
  }

  @Test
  void motionIsWorldVerticalAndAccountsForSmokeAddingSuppliedVelocityDirectly() {
    assertEquals(.01, TorchParticleEmitter.velocityY(Particle.SMOKE, .5), 1e-8);
    assertEquals(.005, TorchParticleEmitter.velocityY(Particle.FLAME, 0), 1e-8);
    assertEquals(.01, TorchParticleEmitter.velocityY(Particle.SOUL_FLAME, 1), 1e-8);
    assertEquals(0, TorchParticleEmitter.velocityY(Particle.DUST, .5));
  }
}
