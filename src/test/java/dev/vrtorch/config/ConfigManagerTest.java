package dev.vrtorch.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigManagerTest {
  @TempDir Path temp;

  @Test
  void partialLegacyConfigUsesSafeDefaults() {
    var c = ModConfig.parse("{\"torch\":{\"flamePerSecond\":3.5}}");
    assertEquals(1.75, c.torch().flamePerSecond());
    assertEquals(2, c.torch().smokePerSecond());
    assertFalse(c.redstoneTorch().enabled());
    assertEquals(12, c.maxParticlesPerSecond());
  }

  @Test
  void invalidVersionsTypesRangesAndNumbersAreRejected() {
    for (String json :
        new String[] {
          "null",
          "[]",
          "{",
          "{\"configVersion\":3}",
          "{\"enabled\":\"true\"}",
          "{\"torch\":null}",
          "{\"maxParticlesPerSecond\":41}",
          "{\"maxParticlesPerTick\":3}",
          "{\"maxParticlesPerTick\":1.5}",
          "{\"spawnJitter\":-1}",
          "{\"torch\":{\"flamePerSecond\":1e999}}",
          "{\"torch\":{\"localTipOffset\":{\"x\":1.1}}}"
        }) {
      assertThrows(IllegalArgumentException.class, () -> ModConfig.parse(json), json);
    }
  }

  @Test
  void createsAndRoundTripsConfigWithoutExtraRuntimeLibrary() throws Exception {
    var manager = new ConfigManager(temp.resolve("config.json"), s -> fail(s));
    assertTrue(manager.reload());
    assertTrue(Files.exists(manager.path()));
    assertEquals(manager.current(), ModConfig.parse(Files.readString(manager.path())));
    assertTrue(manager.setEnabled(false));
    assertFalse(manager.current().enabled());
    var again = new ConfigManager(manager.path(), s -> fail(s));
    again.reload();
    assertFalse(again.current().enabled());
  }

  @Test
  void corruptReloadKeepsLastGoodStateAndNeverOverwritesFile() throws Exception {
    var warnings = new ArrayList<String>();
    var m = new ConfigManager(temp.resolve("c.json"), warnings::add);
    m.reload();
    m.setEnabled(false);
    Files.writeString(m.path(), "broken");
    assertFalse(m.reload());
    assertFalse(m.reload());
    assertFalse(m.current().enabled());
    assertFalse(m.setEnabled(true));
    assertEquals("broken", Files.readString(m.path()));
    assertEquals(1, warnings.size());
  }

  @Test
  void toggleCannotOverwriteAnExternallyCorruptedFileBeforeReload() throws Exception {
    var m = new ConfigManager(temp.resolve("c.json"), s -> {});
    m.reload();
    Files.writeString(m.path(), "broken");
    assertFalse(m.setEnabled(false));
    assertEquals("broken", Files.readString(m.path()));
  }
}
