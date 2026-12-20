package dev.vrtorch.config;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigUpdateTest {
  @TempDir Path temp;

  @Test
  void newDefaultsHaveBudgetEightAndEnabledRedstoneWithoutOverwritingExplicitSettings() {
    var c = ModConfig.defaults();
    assertEquals(8, c.maxParticlesPerSecond());
    assertTrue(c.redstoneTorch().enabled());
    assertEquals(8, ModConfig.parse("{\"configVersion\":2}").maxParticlesPerSecond());
    var custom =
        ModConfig.parse(
            "{\"configVersion\":2,\"maxParticlesPerSecond\":12,\"redstoneTorch\":{\"enabled\":false}}");
    assertEquals(12, custom.maxParticlesPerSecond());
    assertFalse(custom.redstoneTorch().enabled());
  }

  @Test
  void newInstallHasHalfTheEmissionAndHalfVisualSize() {
    var config = ModConfig.defaults();
    assertEquals(4, config.torch().flamePerSecond());
    assertEquals(2, config.torch().smokePerSecond());
    assertEquals(2, config.redstoneTorch().dustPerSecond());
    assertEquals(8, config.maxParticlesPerSecond());
    var json = new Gson().toJsonTree(config).getAsJsonObject();
    assertNotNull(json.get("particleScale"));
    assertEquals(.5, json.get("particleScale").getAsDouble());
  }

  @Test
  void legacyRatesAreHalvedWithoutLosingOffsetsOrToggles() {
    var config =
        ModConfig.parse(
            """
            {"configVersion":1,"enabled":false,"maxParticlesPerSecond":30,
             "torch":{"enabled":false,"flamePerSecond":12,"smokePerSecond":6,
              "localTipOffset":{"x":0.12}},"redstoneTorch":{"enabled":true,"dustPerSecond":6},
             "offHandOffset":{"z":-0.1},"debug":true}
            """);
    assertEquals(2, config.configVersion());
    assertEquals(6, config.torch().flamePerSecond());
    assertEquals(3, config.torch().smokePerSecond());
    assertEquals(3, config.redstoneTorch().dustPerSecond());
    assertEquals(15, config.maxParticlesPerSecond());
    assertFalse(config.enabled());
    assertFalse(config.torch().enabled());
    assertTrue(config.redstoneTorch().enabled());
    assertTrue(config.debug());
    assertEquals(.12, config.torch().localTipOffset().x());
    assertEquals(-.1, config.offHandOffset().z());
  }

  @Test
  void migrationBacksUpOriginalAndNeverHalvesAgainOnReload() throws Exception {
    Path path = temp.resolve("config.json");
    String original = "{\"configVersion\":1,\"torch\":{\"flamePerSecond\":8}}";
    Files.writeString(path, original);
    var manager = new ConfigManager(path, s -> {});
    assertTrue(manager.reload());
    assertEquals(4, manager.current().torch().flamePerSecond());
    assertEquals(original, Files.readString(temp.resolve("config.json.v1.bak")));
    assertTrue(manager.reload());
    assertEquals(4, manager.current().torch().flamePerSecond());
    assertEquals(2, manager.current().configVersion());
    assertEquals(manager.current(), ModConfig.parse(Files.readString(path)));
  }

  @Test
  void currentSchemaDoesNotHalveCustomizedRatesAgain() {
    var config =
        ModConfig.parse(
            "{\"configVersion\":2,\"torch\":{\"flamePerSecond\":8,\"smokePerSecond\":4}}");
    assertEquals(8, config.torch().flamePerSecond());
    assertEquals(4, config.torch().smokePerSecond());
    assertEquals(config, ModConfig.parse(new Gson().toJson(config)));
  }
}
