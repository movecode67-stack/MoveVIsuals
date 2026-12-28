package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.util.Frame;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class SwingMotion {
   private static final float MIX = 0.26F;
   private static final double COMBO_PAUSE = 1.6;
   private static final int NONE = Integer.MIN_VALUE;
   private LivingEntity owner;
   private int start = Integer.MIN_VALUE;
   private int game = Integer.MIN_VALUE;
   private int length = 1;
   private int move;
   private boolean fresh;
   private double lastSwing = -100.0;
   private final Vector3f at = new Vector3f();
   private final Vector3f fromAt = new Vector3f();
   private final Vector3f handAt = new Vector3f();
   private final Quaternionf turn = new Quaternionf();
   private final Quaternionf fromTurn = new Quaternionf();
   private final Quaternionf handTurn = new Quaternionf();
   private final Vector3f shoulder = new Vector3f();
   private final Vector3f palm = new Vector3f();
   private final Vector3f fromShoulder = new Vector3f();
   private final Vector3f fromPalm = new Vector3f();
   private final Vector3f handShoulder = new Vector3f();
   private final Vector3f handPalm = new Vector3f();
   private boolean drawn;
   private boolean mixing;
   private boolean free;
   private boolean armed;
   private boolean fromArmed;
   private Vector3f handle = new Vector3f();

   public float progress(LivingEntity e, Hand hand, float tickDelta, int duration, boolean steady) {
      this.fresh = false;
      if (e != this.owner) {
         this.owner = e;
         this.start = this.game = Integer.MIN_VALUE;
         this.drawn = false;
      }

      boolean swinging = e.handSwinging && (e.preferredHand == null ? Hand.field_5808 : e.preferredHand) == hand;
      int begun = e.age - e.handSwingTicks;
      if (swinging && begun != this.game) {
         boolean running = this.start != Integer.MIN_VALUE && e.age - this.start + tickDelta < this.length * 0.94F;
         if (!steady || !running) {
            this.start = steady ? e.age : begun;
            this.game = begun;
            this.length = Math.max(1, duration);
            this.fresh = true;
            double now = Frame.time();
            this.move = now - this.lastSwing < 1.6 && now >= this.lastSwing ? this.move + 1 : 0;
            this.lastSwing = now;
         }
      }

      if (this.start == Integer.MIN_VALUE) {
         return 0.0F;
      }

      float p = (e.age - this.start + tickDelta) / this.length;
      if (!(p >= 1.0F) && !(p < -1.5F)) {
         return Math.max(0.0F, p);
      }

      this.start = Integer.MIN_VALUE;
      return 0.0F;
   }

   public void pose(SwingAnimations module, String style, boolean blade, Vector3f handle, float p) {
      this.handle = handle;
      if (this.fresh && this.drawn) {
         this.fromAt.set(this.at);
         this.fromTurn.set(this.turn);
         this.fromShoulder.set(this.shoulder);
         this.fromPalm.set(this.palm);
         this.fromArmed = this.armed;
         this.mixing = true;
      }

      SwingStyles.Style s = blade ? SwingStyles.of(style) : null;
      this.free = false;
      this.armed = s != null && !s.floats();
      if (s != null) {
         this.styled(s, p, module.strength.f(), module.ownHold.on(), this.at, this.turn, this.shoulder, this.palm);
         if (s.letsGo() && p > s.freeFrom() && p < s.freeTo()) {
            this.letGo(s, p, module);
         }
      } else {
         MatrixStack m = new MatrixStack();
         if (style.equals("custom_swing")) {
            module.customPose(m, 1, p, module.strength.f());
         } else {
            soft(m, p, module.strength.f());
         }

         Matrix4f mat = m.peek().getPositionMatrix();
         mat.transformPosition(this.at.set(handle));
         mat.getUnnormalizedRotation(this.turn);
      }

      if (this.mixing) {
         float k = p / 0.26F;
         if (!(k >= 1.0F) && (!this.fresh || !(this.fromAt.distance(this.at) < 0.004F) || !(Math.abs(this.fromTurn.dot(this.turn)) > 0.9998F))) {
            k = k * k * (3.0F - 2.0F * k);
            this.fromAt.lerp(this.at, k, this.at);
            this.fromTurn.slerp(this.turn, k, this.turn);
            if (this.armed && this.fromArmed) {
               this.fromShoulder.lerp(this.shoulder, k, this.shoulder);
               this.fromPalm.lerp(this.palm, k, this.palm);
            }
         } else {
            this.mixing = false;
         }
      }

      this.fresh = false;
      this.drawn = true;
   }

   public void forget() {
      this.drawn = false;
      this.mixing = false;
   }

   private void styled(SwingStyles.Style s, float t, float strength, boolean ownHold, Vector3f at, Quaternionf turn, Vector3f shoulder, Vector3f palm) {
      float[] pose = SwingStyles.at(s, this.move, t, strength, ownHold);
      if (s.floats()) {
         SwingStyles.placeAlone(pose, at, turn);
         at.add(turn.transform(new Vector3f(0.0F, (0.18F - s.pivot()) * HandArm.LENGTH, 0.0F)));
      } else {
         SwingStyles.place(pose, at, turn, shoulder, palm);
      }

      at.sub(0.56F, -0.52F, -0.72F);
      shoulder.sub(0.56F, -0.52F, -0.72F);
      turn.rotateX((float)Math.toRadians(-20.0));
   }

   private void letGo(SwingStyles.Style s, float p, SwingAnimations module) {
      float u = (p - s.freeFrom()) / (s.freeTo() - s.freeFrom());
      float k = u * u * (3.0F - 2.0F * u);
      Vector3f end = new Vector3f();
      Vector3f endShoulder = new Vector3f();
      this.styled(s, s.freeTo(), module.strength.f(), module.ownHold.on(), end, this.handTurn, endShoulder, this.handPalm);
      this.styled(s, s.freeFrom(), module.strength.f(), module.ownHold.on(), this.handAt, this.handTurn, this.handShoulder, this.handPalm);
      this.handShoulder.lerp(endShoulder, k);
      Vector3f var10000 = this.handAt.lerp(end, k);
      var10000.y = var10000.y - 0.12F * (float)Math.sin(Math.PI * u);
      this.free = true;
   }

   private static void soft(MatrixStack m, float p, float s) {
      float w = p < 0.32F ? (float)Math.sin(p / 0.32F * Math.PI / 2.0) : 1.0F - smooth((p - 0.32F) / 0.68F);
      w *= s;
      m.translate(-0.12F * w, 0.05F * w, -0.14F * w);
      SwingAnimations.turn(m, -30.0F * w, 6.0F * w, 9.0F * w);
   }

   private static float smooth(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   public void item(MatrixStack m, int side) {
      this.apply(m, this.at, this.turn, side);
   }

   private void apply(MatrixStack m, Vector3f at, Quaternionf turn, int side) {
      m.translate(side * at.x, at.y, at.z);
      m.multiply(side < 0 ? new Quaternionf(turn.x, -turn.y, -turn.z, turn.w) : new Quaternionf(turn));
      m.translate(-side * this.handle.x, -this.handle.y, -this.handle.z);
   }

   public Vector3f[] arm() {
      if (!this.armed) {
         return null;
      }

      Quaternionf back = new Quaternionf(this.free ? this.handTurn : this.turn).conjugate();
      return new Vector3f[]{
         back.transform(new Vector3f(this.free ? this.handShoulder : this.shoulder).sub(this.free ? this.handAt : this.at)),
         back.transform(new Vector3f(this.free ? this.handPalm : this.palm))
      };
   }

   public Matrix4f hand(int side) {
      if (!this.free) {
         return null;
      }

      MatrixStack a = new MatrixStack();
      MatrixStack b = new MatrixStack();
      this.apply(a, this.at, this.turn, side);
      this.apply(b, this.handAt, this.handTurn, side);
      return new Matrix4f(a.peek().getPositionMatrix()).invert().mul(b.peek().getPositionMatrix());
   }
}
