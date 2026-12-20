package dev.vrtorch.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

public final class ConfigManager {
  private final Path path;
  private final Consumer<String> warning;
  private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
  private ModConfig current = ModConfig.defaults();
  private boolean writable = true;
  private String lastWarning;

  public ConfigManager(Path path, Consumer<String> warning) {
    this.path = path;
    this.warning = warning;
  }

  public Path path() {
    return path;
  }

  public ModConfig current() {
    return current;
  }

  public boolean reload() {
    try {
      if (!Files.exists(path)) {
        write(current);
        writable = true;
        lastWarning = null;
        return true;
      }
      if (Files.size(path) > 65_536) throw new IOException("Config exceeds 64 KiB");
      String json = Files.readString(path);
      var parsed = ModConfig.parse(json);
      current = parsed;
      if (ModConfig.needsMigration(json)) {
        var backup = path.resolveSibling(path.getFileName() + ".v1.bak");
        if (!Files.exists(backup)) Files.copy(path, backup);
        else if (!Files.isRegularFile(backup))
          throw new IOException("Migration backup is not a file: " + backup);
        write(parsed);
        warning.accept(
            "VRTorch: migrated config v1 to v2; emission rates halved once. Original saved to "
                + backup);
      }
      writable = true;
      lastWarning = null;
      return true;
    } catch (IOException | IllegalArgumentException e) {
      writable = false;
      warn(
          "Cannot load "
              + path
              + ": "
              + e.getMessage()
              + ". Keeping last valid config/defaults; file preserved.");
      return false;
    }
  }

  public boolean setEnabled(boolean enabled) {
    return save(current.withEnabled(enabled));
  }

  public boolean setDebug(boolean debug) {
    return save(current.withDebug(debug));
  }

  public boolean save(ModConfig next) {
    try {
      next = ModConfig.parse(JSON.toJson(next));
    } catch (IllegalArgumentException e) {
      warn("Invalid settings: " + e.getMessage());
      return false;
    }
    if (!writable) return false;
    try {
      // Commands may read disk; the emission path never does. Preserve malformed external edits.
      if (Files.exists(path)) {
        if (Files.size(path) > 65_536) throw new IOException("Config exceeds 64 KiB");
        ModConfig.parse(Files.readString(path));
      }
      write(next);
      current = next;
      return true;
    } catch (IOException | IllegalArgumentException e) {
      writable = false;
      warn(
          "Cannot save "
              + path
              + ": "
              + e.getMessage()
              + ". File preserved; repair and reload first.");
      return false;
    }
  }

  private void write(ModConfig config) throws IOException {
    Files.createDirectories(path.toAbsolutePath().getParent());
    Path staging = Files.createTempFile(path.toAbsolutePath().getParent(), "vrtorch-", ".tmp");
    try {
      Files.writeString(staging, JSON.toJson(config) + System.lineSeparator());
      try {
        Files.move(
            staging, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(staging, path, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(staging);
    }
  }

  private void warn(String message) {
    if (!message.equals(lastWarning)) {
      warning.accept(message);
      lastWarning = message;
    }
  }
}
