package dev.vrtorch.command;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import dev.vrtorch.TorchParticlesClient;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

public final class ClientCommands {
  private ClientCommands() {}

  public static void register(TorchParticlesClient mod, Logger logger) {
    ClientCommandRegistrationCallback.EVENT.register(
        (dispatcher, registryAccess) -> {
          if (dispatcher.getRoot().getChild("vrtorch") != null) {
            logger.warn(
                "Client command /vrtorch already registered; refusing to replace another mod's"
                    + " command");
            return;
          }
          dispatcher.register(
              literal("vrtorch")
                  .executes(c -> status(mod, c.getSource()))
                  .then(literal("status").executes(c -> status(mod, c.getSource())))
                  .then(
                      literal("reload")
                          .executes(c -> reply(c.getSource(), mod.reload(), "Config reloaded.")))
                  .then(
                      literal("toggle")
                          .executes(
                              c -> {
                                if (!mod.toggle()) return reply(c.getSource(), false, "");
                                return status(mod, c.getSource());
                              }))
                  .then(
                      literal("debug")
                          .executes(
                              c -> {
                                if (!mod.debug()) return reply(c.getSource(), false, "");
                                return status(mod, c.getSource());
                              })));
        });
  }

  private static int status(TorchParticlesClient mod, FabricClientCommandSource source) {
    source.sendFeedback(Component.literal(mod.status()));
    return 1;
  }

  private static int reply(FabricClientCommandSource source, boolean success, String message) {
    if (success) source.sendFeedback(Component.literal(message));
    else
      source.sendError(
          Component.literal(
              "VRTorch: config could not be loaded/saved. Existing file preserved. Check"
                  + " latest.log, repair JSON and /vrtorch reload."));
    return success ? 1 : 0;
  }
}
