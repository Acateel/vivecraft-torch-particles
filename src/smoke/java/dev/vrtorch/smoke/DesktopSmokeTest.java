package dev.vrtorch.smoke;

import com.mojang.brigadier.CommandDispatcher;
import dev.vrtorch.config.ModConfig;
import dev.vrtorch.mixin.LevelRendererAccessor;
import dev.vrtorch.vr.VivecraftPoseProvider;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;
import org.vivecraft.api.client.VRClientAPI;
import org.vivecraft.client_vr.gameplay.VRPlayer;

/**
 * Real Fabric client and command registration, no VR simulation. Never packaged in the release jar.
 */
public final class DesktopSmokeTest implements ClientModInitializer {
  private int ticks;
  private boolean done;
  private ModMenuSmoke menuTest;

  @Override
  public void onInitializeClient() {
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (menuTest != null) {
            try {
              if (menuTest.tick()) {
                LoggerFactory.getLogger("vrtorch_smoke")
                    .info(
                        "VRTORCH_MODMENU_SMOKE_PASS: factory, render, icon, scrolling, resize,"
                            + " invalid input, cancel, save, reset, tooltips, 12 languages");
                menuTest = null;
                client.stop();
              }
            } catch (Exception e) {
              throw new IllegalStateException("VRTORCH_MODMENU_SMOKE_FAILED", e);
            }
            return;
          }
          if (done || ++ticks < 40 || client.getOverlay() != null) return;
          done = true;
          try {
            verify(client);
            LoggerFactory.getLogger("vrtorch_smoke")
                .info(
                    "VRTORCH_SMOKE_PASS: resources loaded, VR inactive, adapter disabled, mixin"
                        + " applied, client commands execute, config roundtrip, zero emission");
            if (FabricLoader.getInstance().isModLoaded("modmenu"))
              menuTest = new ModMenuSmoke(client);
            else client.stop();
          } catch (Exception e) {
            throw new IllegalStateException("VRTORCH_SMOKE_FAILED", e);
          }
        });
  }

  private static void require(boolean value, String message) {
    if (!value) throw new IllegalStateException(message);
  }

  private static void verify(Minecraft client) throws Exception {
    ParticleAttachmentSmoke.verify();
    LoggerFactory.getLogger("vrtorch_smoke")
        .info(
            "VRTORCH_ATTACHMENT_SMOKE_PASS: real particle positions, interpolation, bounding box,"
                + " smoke unchanged, cleanup");
    require(!VRClientAPI.instance().isVRActive(), "Smoke test requires desktop mode");
    require(
        !new VivecraftPoseProvider(client).beginFrame(), "Desktop adapter must reject emission");
    var particleSetting = client.options.particles();
    var previous = particleSetting.get();
    try {
      particleSetting.set(ParticleStatus.MINIMAL);
      require(
          ((LevelRendererAccessor) client.levelRenderer)
                  .vrtorch$createParticle(ParticleTypes.FLAME, false, 0, 0, 0, 0, .01, 0)
              == null,
          "Vanilla Minimal filter was bypassed");
    } finally {
      particleSetting.set(previous);
    }
    require(
        Arrays.stream(VRPlayer.class.getDeclaredMethods())
            .anyMatch(m -> m.getName().contains("vrtorch$onPoseReady")),
        "Required postTick Mixin was not applied to the real Vivecraft class");
    var path = FabricLoader.getInstance().getConfigDir().resolve("vivecraft_torch_particles.json");
    var before = ModConfig.parse(Files.readString(path));
    var feedback = new ArrayList<String>();
    var source =
        (FabricClientCommandSource)
            Proxy.newProxyInstance(
                DesktopSmokeTest.class.getClassLoader(),
                new Class<?>[] {FabricClientCommandSource.class},
                (proxy, method, args) ->
                    switch (method.getName()) {
                      case "sendFeedback" -> {
                        feedback.add(((Component) args[0]).getString());
                        yield null;
                      }
                      case "sendError" ->
                          throw new IllegalStateException("Command error: " + args[0]);
                      case "getClient" -> client;
                      case "getPlayer", "getWorld" -> null;
                      case "toString" -> "DesktopSmokeCommandSource";
                      default -> throw new UnsupportedOperationException(method.getName());
                    });
    var dispatcher = new CommandDispatcher<FabricClientCommandSource>();
    // Current callbacks in this profile register literals and do not read registryAccess.
    ClientCommandRegistrationCallback.EVENT.invoker().register(dispatcher, null);
    require(dispatcher.getRoot().getChild("vrtorch") != null, "Missing client command root");
    for (var command :
        new String[] {
          "vrtorch status",
          "vrtorch toggle",
          "vrtorch toggle",
          "vrtorch debug",
          "vrtorch debug",
          "vrtorch reload",
          "vrtorch"
        }) require(dispatcher.execute(command, source) == 1, "Command failed: " + command);
    require(
        before.equals(ModConfig.parse(Files.readString(path))),
        "Commands did not restore original config");
    require(
        feedback.stream().anyMatch(s -> s.contains("VR=false")),
        "Status did not report desktop VR state");
    require(
        feedback.stream().anyMatch(s -> s.contains("Requests (vanilla can discard): 0")),
        "Unexpected desktop emission");
  }
}
