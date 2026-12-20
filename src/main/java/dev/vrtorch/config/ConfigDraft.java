package dev.vrtorch.config;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;

/** Editable settings kept separate from the live configuration until Save is pressed. */
public final class ConfigDraft {
  private static final Gson JSON = new Gson();
  private JsonObject root;
  private final Map<String, String> edits = new LinkedHashMap<>();

  public ConfigDraft(ModConfig config) {
    root = JSON.toJsonTree(config).getAsJsonObject();
  }

  public void setNumber(String path, String value) {
    edits.put(path, value);
  }

  public void setToggle(String path, boolean value) {
    parent(root, path).addProperty(leaf(path), value);
  }

  public String number(String path) {
    return edits.getOrDefault(path, parent(root, path).get(leaf(path)).getAsString());
  }

  public boolean toggle(String path) {
    return parent(root, path).get(leaf(path)).getAsBoolean();
  }

  public ModConfig build() {
    var candidate = root.deepCopy();
    for (var edit : edits.entrySet()) {
      try {
        double value = Double.parseDouble(edit.getValue().trim().replace(',', '.'));
        if (!Double.isFinite(value)) throw new NumberFormatException("Non-finite number");
        parent(candidate, edit.getKey()).addProperty(leaf(edit.getKey()), value);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException(edit.getKey() + ": enter a finite number", e);
      }
    }
    return ModConfig.parse(candidate.toString());
  }

  public void reset() {
    root = JSON.toJsonTree(ModConfig.defaults()).getAsJsonObject();
    edits.clear();
  }

  private static JsonObject parent(JsonObject json, String path) {
    var parts = path.split("\\.");
    for (int i = 0; i < parts.length - 1; i++) json = json.getAsJsonObject(parts[i]);
    return json;
  }

  private static String leaf(String path) {
    return path.substring(path.lastIndexOf('.') + 1);
  }
}
