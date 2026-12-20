package dev.vrtorch.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.vrtorch.TorchParticlesClient;
import dev.vrtorch.config.TorchConfigScreen;

/** Loaded through Mod Menu's entrypoint only; Mod Menu is optional. */
public final class ModMenuIntegration implements ModMenuApi {
  @Override
  public ConfigScreenFactory<?> getModConfigScreenFactory() {
    return parent -> new TorchConfigScreen(parent, TorchParticlesClient.instance());
  }
}
