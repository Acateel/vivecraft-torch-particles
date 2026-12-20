package dev.vrtorch.particle;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EmissionLimiterTest {
  @Test
  void twoHandsKeepIndependentEightAndFourPerSecondForAMinute() {
    var l = new EmissionLimiter();
    int[] counts = new int[4];
    for (int tick = 0; tick < 1200; tick++) {
      assertTrue(l.beginTick(tick, tick * 50_000_000L, 24, 2));
      for (int j = 0; j < 4; j++) {
        int slot = (j + tick) % 4;
        if (l.due(slot, slot % 2 == 0 ? 8 : 4) && l.acquire()) counts[slot]++;
      }
    }
    // A boundary tick can make four streams due, while only two can be served.
    // The specification permits rounding; at most one request per stream remains pending.
    for (int i = 0; i < 4; i++) assertEquals(i % 2 == 0 ? 480 : 240, counts[i], 1);
  }

  @Test
  void repeatedCallsCannotRefillBudgetOrStreams() {
    var l = new EmissionLimiter();
    int count = 0;
    for (int tick = 0; tick < 200; tick++) {
      assertTrue(l.beginTick(tick, tick * 50_000_000L, 40, 2));
      int thisTick = 0;
      for (int slot = 0; slot < 6; slot++) if (l.due(slot, 20) && l.acquire()) thisTick++;
      assertTrue(thisTick <= 2);
      count += thisTick;
      for (int pass = 0; pass < 8; pass++)
        assertFalse(l.beginTick(tick, tick * 50_000_000L, 40, 2));
    }
    assertEquals(400, count);
  }

  @Test
  void lagDoesNotCreateCatchUpBurstsAndResetDropsFractionalDebt() {
    var l = new EmissionLimiter();
    l.beginTick(0, 0, 24, 2);
    assertFalse(l.due(0, 8));
    l.reset();
    l.beginTick(1, 10_000_000_000L, 24, 2);
    assertFalse(l.due(0, 8));
    l.beginTick(2, 20_000_000_000L, 24, 2);
    assertFalse(l.due(0, 8));
    l.clearStream(0);
    l.beginTick(3, 20_050_000_000L, 24, 2);
    assertFalse(l.due(0, 8));
  }

  @Test
  void fastCatchUpTicksCannotIncreaseWallClockEmission() {
    var l = new EmissionLimiter();
    int emitted = 0;
    for (int tick = 0; tick < 1000; tick++) {
      l.beginTick(tick, tick * 1_000_000L, 24, 2);
      if (l.due(0, 20) && l.acquire()) emitted++;
    }
    assertTrue(emitted <= 21);
  }
}
