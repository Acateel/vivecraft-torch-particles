package dev.vrtorch.particle;

import dev.vrtorch.config.ModConfig;
import dev.vrtorch.vr.PoseProvider;
import dev.vrtorch.vr.TorchTipTransform.Point;
import java.util.Arrays;

public final class TorchParticleEmitter {
  public enum Hand {
    MAIN,
    OFF
  }

  public enum Kind {
    NONE,
    TORCH,
    SOUL_TORCH,
    REDSTONE_TORCH
  }

  public enum Particle {
    FLAME,
    SOUL_FLAME,
    SMOKE,
    DUST,
    DEBUG
  }

  public enum Quality {
    ALL,
    DECREASED,
    MINIMAL
  }

  public interface Inventory {
    Kind kind(Hand hand);

    Object identity(Hand hand);

    int slot(Hand hand);
  }

  public interface ParticleSink {
    void emit(Hand hand, Particle particle, Point position, double jitter, double scale);

    default void updateHand(Hand hand, Kind kind, Point point) {}

    default void clearHand(Hand hand) {}

    default void reset() {}
  }

  private static final Hand[] HANDS = Hand.values();
  private final PoseProvider pose;
  private final Inventory inventory;
  private final ParticleSink sink;
  private final EmissionLimiter limiter = new EmissionLimiter();
  private final Object[] identities = new Object[2];
  private final int[] slots = {-1, -1};
  private final Kind[] kinds = {Kind.NONE, Kind.NONE};
  private final Point[] points = new Point[2];
  private final ModConfig.Effect[] effects = new ModConfig.Effect[2];
  private final long[][] counts = new long[2][Particle.values().length];
  private ModConfig config;
  private Object lastWorld;
  private long lastTick = Long.MIN_VALUE, total;
  private String state = "waiting";

  public TorchParticleEmitter(
      ModConfig config, PoseProvider pose, Inventory inventory, ParticleSink sink) {
    this.config = config;
    this.pose = pose;
    this.inventory = inventory;
    this.sink = sink;
  }

  public void configure(ModConfig config) {
    this.config = config;
    reset();
  }

  public void reset() {
    sink.reset();
    limiter.reset();
    Arrays.fill(identities, null);
    Arrays.fill(kinds, Kind.NONE);
    Arrays.fill(slots, -1);
    Arrays.fill(points, null);
    Arrays.fill(effects, null);
    lastWorld = null;
    state = "inactive";
  }

  public long totalRequests() {
    return total;
  }

  public long requests(Hand hand, Particle particle) {
    return counts[hand.ordinal()][particle.ordinal()];
  }

  public String state() {
    return state;
  }

  public static double velocityY(Particle type, double randomUnit) {
    return type == Particle.SMOKE
        ? .01
        : type == Particle.FLAME || type == Particle.SOUL_FLAME ? .005 + randomUnit * .005 : 0;
  }

  public void tick(long tick, long nanos, Object world, boolean allowed, Quality quality) {
    if (tick <= lastTick) return;
    lastTick = tick;
    if (world != lastWorld) {
      reset();
      lastWorld = world;
    }
    double qualityFactor =
        config.respectVanillaParticleSettings()
            ? switch (quality) {
              case ALL -> 1;
              case DECREASED -> .5;
              case MINIMAL -> 0;
            }
            : 1;
    if (!allowed
        || world == null
        || !config.enabled()
        || qualityFactor == 0
        || !pose.beginFrame()) {
      reset();
      return;
    }
    if (!limiter.beginTick(
        tick, nanos, config.maxParticlesPerSecond() * qualityFactor, config.maxParticlesPerTick()))
      return;
    state = "no tracked torch";
    for (Hand hand : HANDS) {
      int h = hand.ordinal();
      Kind kind = inventory.kind(hand);
      Object identity = inventory.identity(hand);
      int slot = inventory.slot(hand);
      if (identity != identities[h] || kind != kinds[h] || slot != slots[h]) clearHand(h);
      identities[h] = identity;
      kinds[h] = kind;
      slots[h] = slot;
      var effect =
          switch (kind) {
            case TORCH -> config.torch();
            case SOUL_TORCH -> config.soulTorch();
            case REDSTONE_TORCH -> config.redstoneTorch();
            case NONE -> null;
          };
      var point =
          effect != null && effect.enabled()
              ? pose.tip(
                  hand,
                  kind,
                  effect.localTipOffset(),
                  hand == Hand.MAIN ? config.mainHandOffset() : config.offHandOffset())
              : null;
      if (point == null
          || !Double.isFinite(point.x())
          || !Double.isFinite(point.y())
          || !Double.isFinite(point.z())) {
        clearHand(h);
        continue;
      }
      points[h] = point;
      effects[h] = effect;
      sink.updateHand(hand, kind, point);
      state = "emitting";
    }
    // Rotate service order: two hands and debug compete fairly for one shared bucket.
    for (int i = 0; i < 6; i++) {
      int stream = (int) ((tick + i) % 6), h = stream / 3, type = stream % 3;
      if (points[h] == null) continue;
      var effect = effects[h];
      Kind kind = kinds[h];
      double rate =
          type == 2
              ? (config.debug() ? 1 : 0)
              : type == 1
                  ? (kind == Kind.REDSTONE_TORCH ? 0 : effect.smokePerSecond())
                  : (kind == Kind.REDSTONE_TORCH
                      ? effect.dustPerSecond()
                      : effect.flamePerSecond());
      if (!limiter.due(stream, rate * qualityFactor) || !limiter.acquire()) continue;
      Particle particle =
          type == 2
              ? Particle.DEBUG
              : type == 1
                  ? Particle.SMOKE
                  : switch (kind) {
                    case SOUL_TORCH -> Particle.SOUL_FLAME;
                    case REDSTONE_TORCH -> Particle.DUST;
                    default -> Particle.FLAME;
                  };
      sink.emit(
          HANDS[h],
          particle,
          points[h],
          type == 2 ? 0 : config.spawnJitter(),
          type == 2 ? 1 : config.particleScale());
      counts[h][particle.ordinal()]++;
      total++;
    }
  }

  private void clearHand(int hand) {
    sink.clearHand(HANDS[hand]);
    for (int stream = hand * 3; stream < hand * 3 + 3; stream++) limiter.clearStream(stream);
    points[hand] = null;
    effects[hand] = null;
  }
}
