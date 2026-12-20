package dev.vrtorch.mixin;

import dev.vrtorch.TorchParticlesClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.vivecraft.client_vr.gameplay.VRPlayer;

/**
 * Vivecraft publishes post-tick poses AFTER Fabric's END_CLIENT_TICK. No rendering hooks,
 * modifications, packets or per-eye callbacks.
 */
@Mixin(value = VRPlayer.class, remap = false)
public abstract class VRPlayerMixin {
  @Inject(method = "postTick()V", at = @At("TAIL"), remap = false)
  private void vrtorch$onPoseReady(CallbackInfo ci) {
    TorchParticlesClient.onPoseReady();
  }
}
