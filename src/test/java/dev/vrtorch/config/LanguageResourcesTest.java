package dev.vrtorch.config;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LanguageResourcesTest {
  private static final Pattern PLACEHOLDER = Pattern.compile("%s");
  private static final List<String> CONTROLS =
      List.of(
          "enabled",
          "scale",
          "respect",
          "capSecond",
          "capTick",
          "jitter",
          "debug",
          "effectEnabled",
          "flame",
          "smoke",
          "dust",
          "offset.x",
          "offset.y",
          "offset.z",
          "reset",
          "cancel",
          "save");

  @ParameterizedTest
  @ValueSource(
      strings = {
        "en_us", "ru_ru", "de_de", "fr_fr", "es_es", "pt_br", "zh_cn", "zh_tw", "ja_jp",
        "ko_kr", "it_it", "pl_pl"
      })
  void everyLanguageHasCompleteTextTooltipsAndMatchingPlaceholders(String locale) throws Exception {
    var english = load("en_us");
    var translated = load(locale);
    assertEquals(english.keySet(), translated.keySet(), locale + ": missing or unexpected keys");
    for (var entry : translated.entrySet()) {
      assertTrue(entry.getValue().isJsonPrimitive(), locale + ": " + entry.getKey());
      assertTrue(entry.getValue().getAsJsonPrimitive().isString());
      String value = entry.getValue().getAsString();
      assertFalse(value.isBlank(), locale + ": " + entry.getKey());
      assertFalse(value.contains("\uFFFD"), locale + ": invalid Unicode");
      assertEquals(
          PLACEHOLDER.matcher(english.get(entry.getKey()).getAsString()).results().count(),
          PLACEHOLDER.matcher(value).results().count(),
          locale + ": broken format arguments in " + entry.getKey());
    }
    for (String control : CONTROLS) {
      String key = "vrtorch.config." + control + ".tooltip";
      assertTrue(translated.has(key), locale + ": missing help for " + control);
    }
    assertEquals(
        2,
        PLACEHOLDER
            .matcher(translated.get("vrtorch.config.range").getAsString())
            .results()
            .count());
    assertEquals(
        3,
        PLACEHOLDER
            .matcher(translated.get("vrtorch.config.invalid").getAsString())
            .results()
            .count());
  }

  private static JsonObject load(String locale) throws Exception {
    String path = "/assets/vivecraft_torch_particles/lang/" + locale + ".json";
    try (var stream = LanguageResourcesTest.class.getResourceAsStream(path)) {
      assertNotNull(stream, "Missing packaged language: " + locale);
      try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
        return JsonParser.parseReader(reader).getAsJsonObject();
      }
    }
  }
}
