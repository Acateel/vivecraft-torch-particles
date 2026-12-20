package dev.vrtorch;

import dev.vrtorch.command.ClientCommands;
import dev.vrtorch.config.ConfigManager;
import dev.vrtorch.config.ModConfig;
import dev.vrtorch.particle.MinecraftParticles;
import dev.vrtorch.particle.TorchParticleEmitter;
import dev.vrtorch.particle.TorchParticleEmitter.Quality;
import dev.vrtorch.vr.VivecraftPoseProvider;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TorchParticlesClient implements ClientModInitializer {
  public static final String MOD_ID = "vivecraft_torch_particles";
  private static final Logger LOG = LoggerFactory.getLogger(MOD_ID);
  private static TorchParticlesClient instance;
  private ConfigManager config;
  private VivecraftPoseProvider poses;
  private TorchParticleEmitter emitter;
  private long tick;
  private Object scheduledWorld;
  private boolean pending;

  public static TorchParticlesClient instance() {
    return instance;
  }

  public ModConfig config() {
    return config.current();
  }

  public boolean configure(ModConfig next) {
    if (!config.save(next)) return false;
    emitter.configure(config.current());
    pending = false;
    return true;
  }

  @Override
  public void onInitializeClient() {
    instance = this;
    var minecraft = Minecraft.getInstance();
    config =
        new ConfigManager(
            FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"), LOG::warn);
    config.reload();
    poses = new VivecraftPoseProvider(minecraft);
    var particles = new MinecraftParticles(minecraft);
    emitter = new TorchParticleEmitter(config.current(), poses, particles, particles);
    ClientTickEvents.END_CLIENT_TICK.register(this::endTick);
    WorldRenderEvents.START.register(
        context -> particles.updateRender(poses, config.current(), allowed(minecraft)));
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
    ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> reset());
    ClientCommands.register(this, LOG);
    LOG.info(
        "Vivecraft Torch Particles ready; fresh post-tick world pose; config {}", config.path());
  }

  private boolean allowed(Minecraft minecraft) {
    return minecraft.level != null
        && minecraft.player != null
        && !minecraft.isPaused()
        && minecraft.screen == null
        && minecraft.player.isAlive()
        && !minecraft.player.isSpectator()
        && config.current().enabled();
  }

  private void endTick(Minecraft minecraft) {
    tick++;
    // Every request belongs to exactly one tick and one ClientLevel instance.
    pending = allowed(minecraft) && poses.isVRActive();
    scheduledWorld = pending ? minecraft.level : null;
    if (!pending) emitter.reset();
  }

  public static void onPoseReady() {
    var self = instance;
    if (self == null || !self.pending) return;
    self.pending = false;
    var minecraft = Minecraft.getInstance();
    if (minecraft.level != self.scheduledWorld || !self.allowed(minecraft)) {
      self.reset();
      return;
    }
    Quality quality =
        switch (minecraft.options.particles().get()) {
          case ALL -> Quality.ALL;
          case DECREASED -> Quality.DECREASED;
          case MINIMAL -> Quality.MINIMAL;
        };
    self.emitter.tick(self.tick, System.nanoTime(), minecraft.level, true, quality);
  }

  private void reset() {
    pending = false;
    scheduledWorld = null;
    emitter.reset();
  }

  public boolean reload() {
    boolean success = config.reload();
    emitter.configure(config.current());
    pending = false;
    return success;
  }

  public boolean toggle() {
    boolean success = config.setEnabled(!config.current().enabled());
    emitter.configure(config.current());
    pending = false;
    return success;
  }

  public boolean debug() {
    boolean success = config.setDebug(!config.current().debug());
    emitter.configure(config.current());
    pending = false;
    return success;
  }

  public String status() {
    var c = config.current();
    var result =
        new StringBuilder("VRTorch: enabled=")
            .append(c.enabled())
            .append(", debug=")
            .append(c.debug())
            .append(", VR=")
            .append(poses.isVRActive())
            .append(", state=")
            .append(emitter.state())
            .append(
                "\n"
                    + "Pose: emission=postTickWorldPose; attached flames=worldRenderPose; last"
                    + " sample: ")
            .append(poses.status())
            .append("\nConfig: ")
            .append(config.path())
            .append("; cap=")
            .append(c.maxParticlesPerSecond())
            .append("/s, ")
            .append(c.maxParticlesPerTick())
            .append("/tick; respectParticles=")
            .append(c.respectVanillaParticleSettings())
            .append("; particleScale=")
            .append(c.particleScale())
            .append("\nRates/s: torch=")
            .append(c.torch().flamePerSecond())
            .append('+')
            .append(c.torch().smokePerSecond())
            .append(" (enabled=")
            .append(c.torch().enabled())
            .append(") soul=")
            .append(c.soulTorch().flamePerSecond())
            .append('+')
            .append(c.soulTorch().smokePerSecond())
            .append(" (enabled=")
            .append(c.soulTorch().enabled())
            .append(") redstone=")
            .append(c.redstoneTorch().dustPerSecond())
            .append(" (enabled=")
            .append(c.redstoneTorch().enabled())
            .append(')')
            .append("\nRequests (vanilla can discard): ")
            .append(emitter.totalRequests());
    for (var hand : TorchParticleEmitter.Hand.values()) {
      result.append("\n").append(hand).append(": ");
      for (var particle : TorchParticleEmitter.Particle.values())
        result.append(particle).append('=').append(emitter.requests(hand, particle)).append(' ');
    }
    return result.toString();
  }
}
