package dev.vrtorch.vr;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.vrtorch.config.ModConfig.Offset;
import dev.vrtorch.particle.TorchParticleEmitter.Hand;
import dev.vrtorch.particle.TorchParticleEmitter.Kind;
import dev.vrtorch.vr.TorchTipTransform.Point;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import org.vivecraft.api.client.VRClientAPI;
import org.vivecraft.api.client.VRRenderingAPI;
import org.vivecraft.api.client.data.RenderPass;
import org.vivecraft.api.data.VRPose;
import org.vivecraft.client.network.ClientNetworking;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.render.VivecraftItemRendering;

/**
 * All Vivecraft calls are confined here and in the postTick notification mixin. Exact supported
 * implementation: tag 1.21.1-1.3.19, commit 82d30492273c847c5c6f75da6be3f542c34c9c09. Internal
 * grip/model transforms and render world scale require the exact pinned Vivecraft release.
 */
public final class VivecraftPoseProvider implements PoseProvider {
  private final Minecraft minecraft;
  private final PoseStack stack = new PoseStack();
  private VRPose pose;
  private float scale;
  private float partialTick = 1;
  private String status = "not sampled";

  public VivecraftPoseProvider(Minecraft minecraft) {
    this.minecraft = minecraft;
  }

  public boolean isVRActive() {
    return VRClientAPI.instance().isVRActive();
  }

  public String status() {
    return status;
  }

  @Override
  public boolean beginFrame() {
    return beginPose(false);
  }

  public boolean beginRenderFrame() {
    return beginPose(true);
  }

  /** Ignore GUI/mirror/scope passes, which may precede the actual eye passes. */
  public long renderFrameId() {
    if (!isVRActive()) return -1;
    var pass = VRRenderingAPI.instance().getCurrentRenderPass();
    return pass == RenderPass.LEFT || pass == RenderPass.RIGHT
        ? ClientDataHolderVR.getInstance().frameIndex
        : -1;
  }

  private boolean beginPose(boolean render) {
    pose = null;
    var api = VRClientAPI.instance();
    if (!api.isVRInitialized() || !api.isVRActive()) {
      status = "VR inactive";
      return false;
    }
    if (api.isSeated()) {
      status = "seated mode disabled";
      return false;
    }
    var dh = ClientDataHolderVR.getInstance();
    if (dh.vr == null || !dh.vr.isHMDTracking()) {
      status = "HMD not tracked";
      return false;
    }
    if (render && (dh.vrPlayer == null || dh.vrPlayer.vrdata_world_render == null)) return false;
    pose = render ? api.getWorldRenderPose() : api.getPostTickWorldPose();
    scale = render ? dh.vrPlayer.vrdata_world_render.worldScale : api.getWorldScale();
    partialTick = render ? minecraft.getTimer().getGameTimeDeltaPartialTick(true) : 1;
    if (pose == null || pose.isSeated() || !Float.isFinite(scale) || scale <= 0) {
      pose = null;
      status = render ? "invalid render pose" : "invalid post-tick pose";
      return false;
    }
    status =
        render
            ? "worldRenderPose (flame attachment only)"
            : "postTickWorldPose (fresh VRPlayer.postTick tail)";
    return true;
  }

  @Override
  public Point tip(Hand hand, Kind kind, Offset itemOffset, Offset handOffset) {
    if (pose == null || minecraft.player == null || minecraft.level == null) return null;
    var dh = ClientDataHolderVR.getInstance();
    // Index 0 is MAIN, not physically RIGHT: OpenVR reverses pose handles before filling this
    // array.
    // Public VRPose.getHand follows the same logical indexing; never reverse it a second time.
    if (!dh.vr.isControllerTracking(hand.ordinal())) return null;
    var interactionHand = hand == Hand.MAIN ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    var body = pose.getHand(interactionHand);
    if (body == null) return null;
    var origin = body.getPos();
    var rotation = body.getRotation();
    if (origin == null || rotation == null) return null;
    var item = minecraft.player.getItemInHand(interactionHand);
    var model = minecraft.getItemRenderer().getModel(item, minecraft.level, minecraft.player, 0);
    if (model.isCustomRenderer()) return null; // No reliable model-space tip for custom renderers.
    boolean main = hand == Hand.MAIN;
    boolean third =
        ClientNetworking.isThirdPersonItems()
            || (item.has(DataComponents.CUSTOM_MODEL_DATA)
                && ClientNetworking.isThirdPersonItemsCustom());
    boolean left = third && !(main ^ dh.vrSettings.reverseHands);
    var context =
        third
            ? (left
                ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
            : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;

    stack.pushPose();
    try {
      stack.setIdentity();
      if (minecraft.player.swingingArm == interactionHand) {
        var arm =
            main ? minecraft.player.getMainArm() : minecraft.player.getMainArm().getOpposite();
        if (dh.vrSettings.reverseHands) arm = arm.getOpposite();
        TorchTipTransform.applySwing(
            stack.last().pose(),
            minecraft.player.getAttackAnim(partialTick),
            arm == HumanoidArm.RIGHT,
            TorchTipTransform.Swing.valueOf(dh.swingType.name()));
      }
      // Invoke Vivecraft's own grip transforms, including device gunAngle, rather than
      // approximating offsets.
      var type = VivecraftItemRendering.VivecraftItemTransformType.BLOCK_STICK;
      if (third)
        VivecraftItemRendering.applyThirdPersonItemTransforms(
            stack, type, !left, minecraft.player, 0, partialTick, item, interactionHand);
      else
        VivecraftItemRendering.applyFirstPersonItemTransforms(
            stack, type, main, minecraft.player, 0, partialTick, item, interactionHand);
      model.getTransforms().getTransform(context).apply(left, stack);
      // Vanilla ItemRenderer centers [0,1] model coordinates before drawing.
      // Torch/soul sprites start at row 6, redstone at row 5: y=(16-row)/16.
      double tipY = (kind == Kind.REDSTONE_TORCH ? 11.0 : 10.0) / 16;
      stack.translate(0, tipY - .5, 0);
      return TorchTipTransform.toWorld(
          origin.x,
          origin.y,
          origin.z,
          rotation,
          scale,
          stack.last().pose(),
          itemOffset.x() + handOffset.x(),
          itemOffset.y() + handOffset.y(),
          itemOffset.z() + handOffset.z());
    } finally {
      stack.popPose();
    }
  }
}
