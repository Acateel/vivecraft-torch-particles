package dev.vrtorch.particle;

import dev.vrtorch.particle.TorchParticleEmitter.Hand;
import dev.vrtorch.particle.TorchParticleEmitter.Particle;
import dev.vrtorch.vr.TorchTipTransform.Point;
import java.util.ArrayList;
import java.util.List;

/** Tracks only this mod's living flame particles. Smoke/dust remain in world space. */
public final class AttachedFlames {
  public interface ParticleHandle {
    boolean vrtorch$isAlive();

    void vrtorch$shift(double x, double y, double z);

    void vrtorch$remove();
  }

  private static final int MAX_PER_HAND = 64;
  private final List<ArrayList<ParticleHandle>> particles =
      List.of(new ArrayList<>(8), new ArrayList<>(8));
  private final Point[] origins = new Point[2];
  private long lastRenderFrame = Long.MIN_VALUE;

  public void update(Hand hand, Point point) {
    int h = hand.ordinal();
    var previous = origins[h];
    if (point == null
        || !Double.isFinite(point.x())
        || !Double.isFinite(point.y())
        || !Double.isFinite(point.z())) {
      clear(hand);
      return;
    }
    double dx = previous == null ? 0 : point.x() - previous.x();
    double dy = previous == null ? 0 : point.y() - previous.y();
    double dz = previous == null ? 0 : point.z() - previous.z();
    if (!Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)) {
      clear(hand);
      return;
    }
    var live = particles.get(h);
    for (int i = live.size() - 1; i >= 0; i--) {
      var particle = live.get(i);
      if (!particle.vrtorch$isAlive()) live.remove(i);
      else if (dx != 0 || dy != 0 || dz != 0) particle.vrtorch$shift(dx, dy, dz);
    }
    origins[h] = point;
  }

  public void attach(Hand hand, Particle type, ParticleHandle particle) {
    if (type != Particle.FLAME && type != Particle.SOUL_FLAME) return;
    var live = particles.get(hand.ordinal());
    if (origins[hand.ordinal()] == null || live.size() >= MAX_PER_HAND) {
      particle.vrtorch$remove();
      return;
    }
    live.add(particle);
  }

  public void clear(Hand hand) {
    var live = particles.get(hand.ordinal());
    for (int i = live.size() - 1; i >= 0; i--) live.get(i).vrtorch$remove();
    live.clear();
    origins[hand.ordinal()] = null;
  }

  public void reset() {
    clear(Hand.MAIN);
    clear(Hand.OFF);
    lastRenderFrame = Long.MIN_VALUE;
  }

  public boolean hasParticles(Hand hand) {
    return !particles.get(hand.ordinal()).isEmpty();
  }

  public boolean hasParticles() {
    return hasParticles(Hand.MAIN) || hasParticles(Hand.OFF);
  }

  public boolean claimRenderFrame(long frame) {
    if (frame < 0 || frame <= lastRenderFrame) return false;
    lastRenderFrame = frame;
    return true;
  }
}
