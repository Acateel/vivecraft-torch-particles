package dev.vrtorch.config;

import com.google.gson.*;

public record ModConfig(
    int configVersion,
    boolean enabled,
    boolean respectVanillaParticleSettings,
    int maxParticlesPerSecond,
    int maxParticlesPerTick,
    double spawnJitter,
    double particleScale,
    Effect torch,
    Effect soulTorch,
    Effect redstoneTorch,
    Offset mainHandOffset,
    Offset offHandOffset,
    boolean debug) {
  public record Offset(double x, double y, double z) {
    public static final Offset ZERO = new Offset(0, 0, 0);
  }

  public record Effect(
      boolean enabled,
      double flamePerSecond,
      double smokePerSecond,
      double dustPerSecond,
      Offset localTipOffset) {}

  public static ModConfig defaults() {
    var torch = new Effect(true, 4, 2, 0, Offset.ZERO);
    return new ModConfig(
        2,
        true,
        true,
        8,
        2,
        .01,
        .5,
        torch,
        torch,
        new Effect(true, 0, 0, 2, Offset.ZERO),
        Offset.ZERO,
        Offset.ZERO,
        false);
  }

  public ModConfig withEnabled(boolean value) {
    return new ModConfig(
        configVersion,
        value,
        respectVanillaParticleSettings,
        maxParticlesPerSecond,
        maxParticlesPerTick,
        spawnJitter,
        particleScale,
        torch,
        soulTorch,
        redstoneTorch,
        mainHandOffset,
        offHandOffset,
        debug);
  }

  public ModConfig withDebug(boolean value) {
    return new ModConfig(
        configVersion,
        enabled,
        respectVanillaParticleSettings,
        maxParticlesPerSecond,
        maxParticlesPerTick,
        spawnJitter,
        particleScale,
        torch,
        soulTorch,
        redstoneTorch,
        mainHandOffset,
        offHandOffset,
        value);
  }

  public static ModConfig parse(String json) {
    try {
      var root = JsonParser.parseString(json);
      if (!root.isJsonObject()) throw new IllegalArgumentException("Expected a JSON object");
      var o = root.getAsJsonObject();
      var d = defaults();
      int version = integer(o, "configVersion", 1, 1, 2);
      double migrationFactor = version == 1 ? .5 : 1;
      return new ModConfig(
          2,
          bool(o, "enabled", true),
          bool(o, "respectVanillaParticleSettings", true),
          o.has("maxParticlesPerSecond")
              ? (int)
                  Math.ceil(
                      integer(o, "maxParticlesPerSecond", d.maxParticlesPerSecond, 0, 40)
                          * migrationFactor)
              : d.maxParticlesPerSecond,
          integer(o, "maxParticlesPerTick", 2, 0, 2),
          number(o, "spawnJitter", .01, 0, .01),
          number(o, "particleScale", .5, .1, 2),
          effect(o, "torch", d.torch, migrationFactor),
          effect(o, "soulTorch", d.soulTorch, migrationFactor),
          effect(o, "redstoneTorch", d.redstoneTorch, migrationFactor),
          offset(o, "mainHandOffset"),
          offset(o, "offHandOffset"),
          bool(o, "debug", false));
    } catch (RuntimeException e) {
      throw new IllegalArgumentException("Invalid config: " + e.getMessage(), e);
    }
  }

  public static boolean needsMigration(String json) {
    return integer(JsonParser.parseString(json).getAsJsonObject(), "configVersion", 1, 1, 2) == 1;
  }

  private static JsonObject object(JsonObject o, String key) {
    if (!o.has(key)) return new JsonObject();
    if (!o.get(key).isJsonObject()) throw new IllegalArgumentException(key + " must be an object");
    return o.getAsJsonObject(key);
  }

  private static Effect effect(JsonObject root, String key, Effect defaults, double factor) {
    var o = object(root, key);
    return new Effect(
        bool(o, "enabled", defaults.enabled),
        number(o, "flamePerSecond", defaults.flamePerSecond / factor, 0, 20) * factor,
        number(o, "smokePerSecond", defaults.smokePerSecond / factor, 0, 20) * factor,
        number(o, "dustPerSecond", defaults.dustPerSecond / factor, 0, 20) * factor,
        offset(o, "localTipOffset"));
  }

  private static Offset offset(JsonObject root, String key) {
    var o = object(root, key);
    return new Offset(number(o, "x", 0, -1, 1), number(o, "y", 0, -1, 1), number(o, "z", 0, -1, 1));
  }

  private static boolean bool(JsonObject o, String k, boolean fallback) {
    if (!o.has(k)) return fallback;
    if (!o.get(k).isJsonPrimitive() || !o.getAsJsonPrimitive(k).isBoolean())
      throw new IllegalArgumentException(k + " must be boolean");
    return o.get(k).getAsBoolean();
  }

  private static double number(JsonObject o, String k, double fallback, double min, double max) {
    if (!o.has(k)) return fallback;
    if (!o.get(k).isJsonPrimitive() || !o.getAsJsonPrimitive(k).isNumber())
      throw new IllegalArgumentException(k + " must be numeric");
    double n = o.get(k).getAsDouble();
    if (!Double.isFinite(n) || n < min || n > max)
      throw new IllegalArgumentException(k + " must be in [" + min + ", " + max + "]");
    return n;
  }

  private static int integer(JsonObject o, String k, int fallback, int min, int max) {
    double n = number(o, k, fallback, min, max);
    if (n != Math.rint(n)) throw new IllegalArgumentException(k + " must be an integer");
    return (int) n;
  }
}
