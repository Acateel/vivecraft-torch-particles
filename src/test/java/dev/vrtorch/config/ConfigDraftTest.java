package dev.vrtorch.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigDraftTest {
  @TempDir Path temp;

  @Test
  void editingDoesNotChangeLiveConfigUntilSaved() {
    var manager = new ConfigManager(temp.resolve("config.json"), s -> fail(s));
    manager.reload();
    var before = manager.current();
    var draft = new ConfigDraft(before);
    draft.setNumber("torch.flamePerSecond", "1.5");
    draft.setNumber("offHandOffset.x", "-0.04");
    draft.setToggle("enabled", false);
    assertEquals(before, manager.current());
    var result = draft.build();
    assertEquals(1.5, result.torch().flamePerSecond());
    assertEquals(-.04, result.offHandOffset().x());
    assertFalse(result.enabled());
    assertTrue(manager.save(result));
    var reopened = new ConfigManager(manager.path(), s -> fail(s));
    assertTrue(reopened.reload());
    assertEquals(result, reopened.current());
  }

  @Test
  void localizedDecimalSizeIsValidatedAndSurvivesRoundTrip() {
    var draft = new ConfigDraft(ModConfig.defaults());
    draft.setNumber("particleScale", "0,25");
    assertEquals(.25, draft.build().particleScale());
    for (String value : new String[] {"0", "-0.5", "2.1", "NaN"}) {
      draft.setNumber("particleScale", value);
      assertThrows(IllegalArgumentException.class, draft::build);
    }
  }

  @Test
  void invalidTextAndOutOfRangeValuesCannotBeApplied() {
    for (String value : new String[] {"", "oops", "NaN", "Infinity", "-1", "21"}) {
      var draft = new ConfigDraft(ModConfig.defaults());
      draft.setNumber("torch.flamePerSecond", value);
      assertThrows(IllegalArgumentException.class, draft::build, value);
    }
  }

  @Test
  void resettingEditsRestoresDefaultsWithoutChangingOriginalConfig() {
    var original = ModConfig.defaults().withEnabled(false);
    var draft = new ConfigDraft(original);
    draft.setNumber("torch.flamePerSecond", "1");
    draft.reset();
    assertEquals(ModConfig.defaults(), draft.build());
    assertFalse(original.enabled());
  }
}
