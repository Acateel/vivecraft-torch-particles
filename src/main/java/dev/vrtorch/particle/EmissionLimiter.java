package dev.vrtorch.particle;

import java.util.Arrays;

/**
 * Tick based fractional rates with a two-token bucket. Never integrates more than 50 ms. One
 * pending particle per stream may be deferred by budget contention, never by inactivity.
 */
public final class EmissionLimiter {
  private final double[] phase = new double[6];
  private final long[] queried = new long[6];
  private long lastTick = Long.MIN_VALUE, lastNanos = Long.MIN_VALUE;
  private double dt, tokens;
  private int remaining, candidate = -1;

  public EmissionLimiter() {
    Arrays.fill(queried, Long.MIN_VALUE);
  }

  public boolean beginTick(long tick, long nanos, double perSecond, int perTick) {
    if (tick <= lastTick) return false;
    if (lastNanos != Long.MIN_VALUE && nanos - lastNanos > 250_000_000L) reset();
    dt = lastNanos == Long.MIN_VALUE ? .05 : Math.max(0, Math.min(.05, (nanos - lastNanos) / 1e9));
    lastTick = tick;
    lastNanos = nanos;
    remaining = Math.max(0, Math.min(2, perTick));
    candidate = -1;
    tokens = Math.min(2, tokens + Math.max(0, Math.min(40, perSecond)) * dt);
    return true;
  }

  public boolean due(int stream, double rate) {
    candidate = -1;
    if (queried[stream] == lastTick) return false;
    queried[stream] = lastTick;
    phase[stream] = Math.min(1.999999, phase[stream] + Math.max(0, Math.min(20, rate)) * dt);
    if (phase[stream] + 1e-9 < 1) return false;
    candidate = stream;
    return true;
  }

  public boolean acquire() {
    if (candidate < 0) return false;
    int stream = candidate;
    candidate = -1;
    if (remaining == 0 || tokens + 1e-9 < 1) return false;
    remaining--;
    tokens = Math.max(0, tokens - 1);
    phase[stream] = Math.max(0, phase[stream] - 1);
    return true;
  }

  public void clearStream(int stream) {
    phase[stream] = 0;
  }

  public void reset() {
    Arrays.fill(phase, 0);
    tokens = 0;
    dt = 0;
    remaining = 0;
    candidate = -1;
    lastNanos = Long.MIN_VALUE;
    // Keep lastTick/queried: resetting is never permission to process a tick twice.
  }
}
