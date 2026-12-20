package dev.vrtorch.vr;

import dev.vrtorch.config.ModConfig.Offset;
import dev.vrtorch.particle.TorchParticleEmitter.Hand;
import dev.vrtorch.particle.TorchParticleEmitter.Kind;
import dev.vrtorch.vr.TorchTipTransform.Point;

public interface PoseProvider {
  boolean beginFrame();

  Point tip(Hand hand, Kind kind, Offset itemOffset, Offset handOffset);
}
