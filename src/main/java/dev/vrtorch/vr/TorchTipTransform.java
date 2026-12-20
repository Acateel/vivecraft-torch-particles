package dev.vrtorch.vr;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;

public final class TorchTipTransform {
  private TorchTipTransform() {}

  public record Point(double x, double y, double z) {}

  public enum Swing {
    ATTACK,
    INTERACT,
    USE
  }

  /**
   * Matches the optional synthetic arm animation of Vivecraft 1.3.19, before grip/display. Physical
   * wrist motion is already in the controller quaternion and is never mirrored here.
   */
  public static void applySwing(Matrix4f matrix, float progress, boolean rightHand, Swing swing) {
    if (progress <= 0 || !Float.isFinite(progress)) return;
    double p = Math.min(1, progress);
    if (swing == Swing.USE) {
      double movement = Math.sin(Math.PI * (p > .25 ? p / 2 + 1 : p * 2));
      matrix.translate(0, 0, (float) (-.1 * (1 + movement)));
    } else {
      double curve = Math.sin(Math.PI * (p > .5 ? p + 1 : 3 * p));
      if (swing == Swing.INTERACT)
        matrix.rotateZ((float) (curve * (rightHand ? -1 : 1) * Math.PI / 4));
      else matrix.translate(0, 0, .2f).rotateX((float) (curve * Math.PI / 6)).translate(0, 0, -.2f);
    }
  }

  public static Point toWorld(
      double x,
      double y,
      double z,
      Quaternionfc rotation,
      double scale,
      Matrix4fc tipInHand,
      double offsetX,
      double offsetY,
      double offsetZ) {
    if (!Double.isFinite(x)
        || !Double.isFinite(y)
        || !Double.isFinite(z)
        || !Double.isFinite(scale)
        || scale <= 0
        || !tipInHand.isFinite()) return null;
    double qx = rotation.x(), qy = rotation.y(), qz = rotation.z(), qw = rotation.w();
    double length = qx * qx + qy * qy + qz * qz + qw * qw;
    if (!Double.isFinite(length) || Math.abs(length - 1) > .01) return null;
    // tipInHand already includes model centering, display/grip and the local model tip.
    // Calibration is in controller coordinates: +X right, +Y up, -Z forward, in unscaled blocks.
    double vx = (tipInHand.m30() + offsetX) * scale;
    double vy = (tipInHand.m31() + offsetY) * scale;
    double vz = (tipInHand.m32() + offsetZ) * scale;
    double tx = 2 * (qy * vz - qz * vy), ty = 2 * (qz * vx - qx * vz), tz = 2 * (qx * vy - qy * vx);
    double ox = x + vx + qw * tx + qy * tz - qz * ty;
    double oy = y + vy + qw * ty + qz * tx - qx * tz;
    double oz = z + vz + qw * tz + qx * ty - qy * tx;
    return Double.isFinite(ox) && Double.isFinite(oy) && Double.isFinite(oz)
        ? new Point(ox, oy, oz)
        : null;
  }
}
