package dev.vrtorch.smoke;

import com.google.gson.JsonParser;
import com.terraformersmc.modmenu.ModMenu;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.vrtorch.TorchParticlesClient;
import dev.vrtorch.config.ModConfig;
import dev.vrtorch.config.TorchConfigScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Real Mod Menu and vanilla UI, never included in the shipped mod. */
final class ModMenuSmoke {
  private final Minecraft client;
  private final TorchParticlesClient mod = TorchParticlesClient.instance();
  private final ModConfig before = mod.config();
  private final Screen parent;
  private int ticks;

  ModMenuSmoke(Minecraft client) {
    this.client = client;
    parent = ModMenuApi.createModsScreen(client.screen);
    open();
  }

  private void open() {
    var screen = ModMenu.getConfigScreen(TorchParticlesClient.MOD_ID, parent);
    require(screen instanceof TorchConfigScreen, "Missing Mod Menu factory");
    client.setScreen(screen);
  }

  boolean tick() throws Exception {
    if (++ticks < 12) return false;
    verifyTranslations();
    for (var widget : widgets(client.screen)) {
      if (widget instanceof EditBox || widget instanceof Button) {
        var control = (AbstractWidget) widget;
        require(control.getTooltip() != null, "Missing tooltip: " + control.getMessage());
        require(
            !control.getTooltip().toCharSequence(client).isEmpty(),
            "Empty tooltip: " + control.getMessage());
      }
    }
    require(
        client
            .getResourceManager()
            .getResource(
                ResourceLocation.fromNamespaceAndPath(TorchParticlesClient.MOD_ID, "icon.png"))
            .isPresent(),
        "Missing icon resource");
    var folder = Path.of("screenshots");
    Files.createDirectories(folder);
    try (var screenshot = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
      screenshot.writeToFile(folder.resolve("vrtorch-config.png"));
    }
    var screen = client.screen;
    EditBox scale = field("scale");
    scale.setValue("0.25");
    screen.resize(client, screen.width, screen.height);
    require(field("scale").getValue().equals("0.25"), "Resize lost draft edits");
    var list =
        widgets(client.screen).stream()
            .filter(w -> w instanceof AbstractSelectionList<?>)
            .findFirst()
            .orElseThrow();
    ((AbstractSelectionList<?>) list).setScrollAmount(150);
    require(((AbstractSelectionList<?>) list).getScrollAmount() > 0, "Settings cannot scroll");
    field("scale").setValue("-1");
    press("save");
    require(client.screen == screen && mod.config().equals(before), "Invalid input was saved");
    field("scale").setValue("0.25");
    press("cancel");
    require(client.screen == parent && mod.config().equals(before), "Cancel applied draft edits");
    open();
    field("scale").setValue("0.25");
    press("save");
    require(client.screen == parent && mod.config().particleScale() == .25, "Save failed");
    var path = FabricLoader.getInstance().getConfigDir().resolve("vivecraft_torch_particles.json");
    require(ModConfig.parse(Files.readString(path)).equals(mod.config()), "Save did not persist");
    open();
    press("reset");
    require(field("scale").getValue().equals("0.5"), "Reset did not update draft");
    require(
        field("capSecond").getValue().equals("8"), "Reset did not restore the new default budget");
    require(mod.config().particleScale() == .25, "Reset applied before Save");
    press("cancel");
    require(mod.configure(before), "Could not restore smoke configuration");
    require(ModConfig.parse(Files.readString(path)).equals(before), "Smoke did not restore config");
    return true;
  }

  private void verifyTranslations() throws Exception {
    for (String locale :
        new String[] {
          "en_us", "ru_ru", "de_de", "fr_fr", "es_es", "pt_br", "zh_cn", "zh_tw", "ja_jp",
          "ko_kr", "it_it", "pl_pl"
        }) {
      var language = ClientLanguage.loadFrom(client.getResourceManager(), List.of(locale), false);
      var id =
          ResourceLocation.fromNamespaceAndPath(
              TorchParticlesClient.MOD_ID, "lang/" + locale + ".json");
      try (var reader = client.getResourceManager().getResourceOrThrow(id).openAsReader()) {
        for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
          require(
              language
                  .getOrDefault(entry.getKey(), "<missing>")
                  .equals(entry.getValue().getAsString()),
              "Minecraft did not load translation: " + locale + ": " + entry.getKey());
        }
      }
    }
  }

  private EditBox field(String key) {
    String title = Component.translatable("vrtorch.config." + key).getString();
    return widgets(client.screen).stream()
        .filter(w -> w instanceof EditBox e && e.getMessage().getString().equals(title))
        .map(w -> (EditBox) w)
        .findFirst()
        .orElseThrow();
  }

  private void press(String key) {
    String title = Component.translatable("vrtorch.config." + key).getString();
    widgets(client.screen).stream()
        .filter(w -> w instanceof Button b && b.getMessage().getString().equals(title))
        .map(w -> (Button) w)
        .findFirst()
        .orElseThrow()
        .onPress();
  }

  private static List<GuiEventListener> widgets(GuiEventListener root) {
    var result = new ArrayList<GuiEventListener>();
    result.add(root);
    if (root instanceof ContainerEventHandler container)
      for (var child : container.children()) result.addAll(widgets(child));
    return result;
  }

  private static void require(boolean value, String message) {
    if (!value) throw new IllegalStateException(message);
  }
}
