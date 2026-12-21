package dev.vrtorch.config;

import dev.vrtorch.TorchParticlesClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Vanilla widgets only. All changes remain in the draft until a successful Save. */
public final class TorchConfigScreen extends Screen {
  private final Screen parent;
  private final TorchParticlesClient mod;
  private final ConfigDraft draft;
  private final List<NumberSetting> numbers = new ArrayList<>();
  private SettingsList list;
  private Component error;

  public TorchConfigScreen(Screen parent, TorchParticlesClient mod) {
    super(text("title"));
    this.parent = parent;
    this.mod = mod;
    draft = new ConfigDraft(mod.config());
  }

  private static Component text(String key, Object... args) {
    return Component.translatable("vrtorch.config." + key, args);
  }

  @Override
  protected void init() {
    double scroll = list == null ? 0 : list.getScrollAmount();
    numbers.clear();
    list = new SettingsList();
    addRenderableWidget(list);
    header("general");
    toggle("enabled", "enabled");
    number("particleScale", "scale", .1, 2, false);
    toggle("respectVanillaParticleSettings", "respect");
    number("maxParticlesPerSecond", "capSecond", 0, 40, true);
    number("maxParticlesPerTick", "capTick", 0, 2, true);
    number("spawnJitter", "jitter", 0, .01, false);
    toggle("debug", "debug");
    effect("torch", false);
    effect("soulTorch", false);
    effect("redstoneTorch", true);
    header("mainHandOffset");
    offset("mainHandOffset");
    header("offHandOffset");
    offset("offHandOffset");
    list.setScrollAmount(scroll);
    int w = Math.min(150, (width - 36) / 3), gap = 6, start = (width - (w * 3 + gap * 2)) / 2;
    addRenderableWidget(
        Button.builder(
                text("reset"),
                button -> {
                  draft.reset();
                  error = null;
                  rebuildWidgets();
                })
            .bounds(start, height - 27, w, 20)
            .tooltip(Tooltip.create(text("reset.tooltip")))
            .build());
    addRenderableWidget(
        Button.builder(text("cancel"), button -> onClose())
            .bounds(start + w + gap, height - 27, w, 20)
            .tooltip(Tooltip.create(text("cancel.tooltip")))
            .build());
    addRenderableWidget(
        Button.builder(text("save"), button -> save())
            .bounds(start + (w + gap) * 2, height - 27, w, 20)
            .tooltip(Tooltip.create(text("save.tooltip")))
            .build());
  }

  private void effect(String path, boolean redstone) {
    header(path);
    toggle(path + ".enabled", "effectEnabled");
    if (redstone) number(path + ".dustPerSecond", "dust", 0, 20, false);
    else {
      number(path + ".flamePerSecond", "flame", 0, 20, false);
      number(path + ".smokePerSecond", "smoke", 0, 20, false);
    }
    offset(path + ".localTipOffset");
  }

  private void offset(String path) {
    for (String axis : new String[] {"x", "y", "z"})
      number(path + "." + axis, "offset." + axis, -1, 1, false);
  }

  private void header(String key) {
    list.add(new SettingRow(text(key), null, true));
  }

  private void toggle(String path, String key) {
    var button =
        Button.builder(
                onOff(draft.toggle(path)),
                b -> {
                  draft.setToggle(path, !draft.toggle(path));
                  b.setMessage(onOff(draft.toggle(path)));
                })
            .bounds(0, 0, list.controlWidth(), 20)
            .tooltip(Tooltip.create(text(key + ".tooltip")))
            .build();
    list.add(new SettingRow(text(key), button, false));
  }

  private static Component onOff(boolean enabled) {
    return Component.translatable(enabled ? "options.on" : "options.off");
  }

  private void number(String path, String key, double min, double max, boolean integer) {
    var box = new EditBox(font, 0, 0, list.controlWidth(), 20, text(key));
    box.setMaxLength(24);
    box.setValue(draft.number(path));
    box.setResponder(value -> draft.setNumber(path, value));
    box.setTooltip(
        Tooltip.create(text(key + ".tooltip").copy().append("\n").append(text("range", min, max))));
    list.add(new SettingRow(text(key), box, false));
    numbers.add(new NumberSetting(path, text(key), min, max, integer));
  }

  private void save() {
    for (var setting : numbers) {
      try {
        double value = Double.parseDouble(draft.number(setting.path).trim().replace(',', '.'));
        if (!Double.isFinite(value)
            || value < setting.min
            || value > setting.max
            || (setting.integer && value != Math.rint(value))) throw new NumberFormatException();
      } catch (NumberFormatException e) {
        error = text("invalid", setting.label, setting.min, setting.max);
        return;
      }
    }
    try {
      if (mod.configure(draft.build())) onClose();
      else error = text("saveFailed");
    } catch (IllegalArgumentException e) {
      error = text("invalidConfig");
    }
  }

  @Override
  public void onClose() {
    minecraft.setScreen(parent);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
    renderBackground(graphics, mouseX, mouseY, delta);
    super.render(graphics, mouseX, mouseY, delta);
    graphics.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);
    graphics.drawCenteredString(font, text("hint"), width / 2, 25, 0xA7BBC8);
    if (error != null)
      graphics.drawCenteredString(
          font,
          font.plainSubstrByWidth(error.getString(), width - 20),
          width / 2,
          height - 42,
          0xFF7777);
  }

  private record NumberSetting(
      String path, Component label, double min, double max, boolean integer) {}

  private final class SettingsList extends ContainerObjectSelectionList<SettingRow> {
    SettingsList() {
      super(
          TorchConfigScreen.this.minecraft,
          TorchConfigScreen.this.width,
          Math.max(50, TorchConfigScreen.this.height - 94),
          42,
          28);
    }

    void add(SettingRow row) {
      addEntry(row);
    }

    @Override
    public int getRowWidth() {
      return Math.min(600, TorchConfigScreen.this.width - 32);
    }

    int controlWidth() {
      return Math.min(170, getRowWidth() * 2 / 5);
    }

    @Override
    protected int getScrollbarPosition() {
      return width / 2 + getRowWidth() / 2 + 5;
    }
  }

  private final class SettingRow extends ContainerObjectSelectionList.Entry<SettingRow> {
    private final Component label;
    private final AbstractWidget widget;
    private final boolean header;

    SettingRow(Component label, AbstractWidget widget, boolean header) {
      this.label = label;
      this.widget = widget;
      this.header = header;
    }

    @Override
    public void render(
        GuiGraphics graphics,
        int index,
        int y,
        int x,
        int rowWidth,
        int rowHeight,
        int mouseX,
        int mouseY,
        boolean hovering,
        float delta) {
      if (header) graphics.drawString(font, label, x, y + 7, 0x67DAD1);
      else {
        int controlWidth = list.controlWidth();
        graphics.drawWordWrap(font, label, x, y + 3, rowWidth - controlWidth - 12, 0xFFFFFF);
        widget.setX(x + rowWidth - controlWidth);
        widget.setY(y + 2);
        widget.render(graphics, mouseX, mouseY, delta);
      }
    }

    @Override
    public List<? extends GuiEventListener> children() {
      return widget == null ? List.of() : List.of(widget);
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
      return widget == null ? List.of() : List.of(widget);
    }
  }
}
