package dev.vrtorch.vr;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

class TorchTipTransformTest {
  private static void point(TorchTipTransform.Point p, double x, double y, double z) {
    assertNotNull(p);
    assertEquals(x, p.x(), 1e-6);
    assertEquals(y, p.y(), 1e-6);
    assertEquals(z, p.z(), 1e-6);
  }

  @Test
  void worldOriginIsNeverScaledTwice() {
    for (double s : new double[] {0.5, 1, 2}) {
      point(
          TorchTipTransform.toWorld(
              100,
              64,
              -30,
              new Quaternionf(),
              s,
              new Matrix4f().translation(0, 0.25f, -0.5f),
              0,
              0,
              0),
          100,
          64 + s * .25,
          -30 - s * .5);
    }
  }

  @Test
  void fullControllerRotationIncludesRoll() {
    point(
        TorchTipTransform.toWorld(
            0,
            0,
            0,
            new Quaternionf().rotateX((float) Math.PI / 2),
            1,
            new Matrix4f().translation(0, 1, 0),
            0,
            0,
            0),
        0,
        0,
        1);
    point(
        TorchTipTransform.toWorld(
            0,
            0,
            0,
            new Quaternionf().rotateY((float) Math.PI),
            1,
            new Matrix4f().translation(0, 0, -1),
            0,
            0,
            0),
        0,
        0,
        1);
    point(
        TorchTipTransform.toWorld(
            0,
            0,
            0,
            new Quaternionf().rotateZ((float) Math.PI / 2),
            1,
            new Matrix4f().translation(0, 1, 0),
            0,
            0,
            0),
        -1,
        0,
        0);
  }

  @Test
  void calibrationUsesHandAxesAndWorldScaleOnce() {
    point(
        TorchTipTransform.toWorld(
            10,
            20,
            30,
            new Quaternionf().rotateZ((float) Math.PI / 2),
            2,
            new Matrix4f().translation(0, .25f, 0),
            .1,
            0,
            0),
        9.5,
        20.2,
        30);
  }

  @Test
  void mirroredItemTransformPreservesHandedness() {
    var m = new Matrix4f().scaling(-1, 1, 1).translate(.2f, .3f, 0);
    point(TorchTipTransform.toWorld(0, 0, 0, new Quaternionf(), 1, m, 0, 0, 0), -.2, .3, 0);
  }

  @Test
  void invalidInputsAreRejected() {
    assertNull(
        TorchTipTransform.toWorld(Double.NaN, 0, 0, new Quaternionf(), 1, new Matrix4f(), 0, 0, 0));
    assertNull(
        TorchTipTransform.toWorld(
            0, 0, 0, new Quaternionf(), Double.POSITIVE_INFINITY, new Matrix4f(), 0, 0, 0));
    assertNull(
        TorchTipTransform.toWorld(
            0, 0, 0, new Quaternionf(0, 0, 0, 0), 1, new Matrix4f(), 0, 0, 0));
    assertNull(
        TorchTipTransform.toWorld(
            0, 0, 0, new Quaternionf(), 1, new Matrix4f().m30(Float.NaN), 0, 0, 0));
    assertNull(TorchTipTransform.toWorld(0, 0, 0, new Quaternionf(), 0, new Matrix4f(), 0, 0, 0));
  }

  @Test
  void syntheticInteractSwingMirrorsWithThePhysicalArm() {
    var right = new Matrix4f().translation(0, 0, 0);
    TorchTipTransform.applySwing(right, 1f / 6, true, TorchTipTransform.Swing.INTERACT);
    right.translate(0, 1, 0);
    point(
        TorchTipTransform.toWorld(0, 0, 0, new Quaternionf(), 1, right, 0, 0, 0),
        Math.sqrt(.5),
        Math.sqrt(.5),
        0);
    var left = new Matrix4f();
    TorchTipTransform.applySwing(left, 1f / 6, false, TorchTipTransform.Swing.INTERACT);
    left.translate(0, 1, 0);
    point(
        TorchTipTransform.toWorld(0, 0, 0, new Quaternionf(), 1, left, 0, 0, 0),
        -Math.sqrt(.5),
        Math.sqrt(.5),
        0);
  }
}
