package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
public final class Scene {
   public static final Scene MAIN = new Scene(false);
   public static final float PREVIEW_VOLUME = 0.6F;
   private static Scene current = MAIN;
   final boolean preview;
   final Fx.Store fx = new Fx.Store();
   final Shapes.Store shapes = new Shapes.Store();
   final Debris.Store debris = new Debris.Store();
   public final CameraFx.Kick kick = new CameraFx.Kick();
   public double floorY;
   private Vec3d camPos = Vec3d.ZERO;
   private final Quaternionf camRot = new Quaternionf();
   private final Matrix4f view = new Matrix4f();
   private double clock;
   private double base;
   private boolean frozen;

   private Scene(boolean preview) {
      this.preview = preview;
   }

   public static Scene create(double floorY) {
      Scene s = new Scene(true);
      s.floorY = floorY;
      s.base = Frame.time();
      return s;
   }

   public static Scene current() {
      return current;
   }

   public static boolean preview() {
      return current.preview;
   }

   public static boolean paused() {
      return current.preview ? current.frozen : MinecraftClient.getInstance().isPaused();
   }

   public static double now() {
      return current.preview ? current.base + current.clock : Frame.time();
   }

   public void advance(double seconds) {
      if (!this.frozen) {
         this.clock += seconds;
      }
   }

   public void freeze(boolean on) {
      this.frozen = on;
   }

   public boolean frozen() {
      return this.frozen;
   }

   public double clockTime() {
      return this.clock;
   }

   public void camera(Vec3d pos, Quaternionf rotation) {
      this.camPos = pos;
      this.camRot.set(rotation);
      this.view.identity().rotate(new Quaternionf(rotation).conjugate());
   }

   public Vec3d cameraPos() {
      return this.camPos;
   }

   public Matrix4f view() {
      return this.view;
   }

   public void run(Runnable r) {
      if (current == this) {
         r.run();
      } else {
         Scene before = current;
         double clockBefore = Frame.clock();
         boolean stillBefore = Frame.still();
         this.swap();
         current = this;
         Frame.clock(this.preview ? this.base + this.clock : Double.NaN, this.preview && this.frozen);
         WorldDraw.cameraOverride(this.camPos, this.camRot);
         PostFx.viewOverride(this.view);

         try {
            r.run();
         } finally {
            PostFx.viewOverride(null);
            WorldDraw.cameraOverride(null, null);
            Frame.clock(clockBefore, stillBefore);
            current = before;
            this.swap();
         }
      }
   }

   private void swap() {
      Fx.swap(this.fx);
      Shapes.swap(this.shapes);
      Debris.swap(this.debris);
   }

   public void clear() {
      this.run(() -> {
         Fx.clear();
         Shapes.clear();
         Debris.clear();
      });
      this.kick.reset();
   }

   public static double floorTop(double y) {
      Scene s = current;
      return y <= s.floorY && y > s.floorY - 6.0 ? s.floorY : Double.NaN;
   }

   public static <T> Scene.Local<T> local(Supplier<T> make) {
      return new Scene.Local<>(make);
   }

   @Environment(EnvType.CLIENT)
   public static final class Local<T> {
      private final Supplier<T> make;
      private T main;
      private final Map<Scene, T> others = new WeakHashMap();

      private Local(Supplier<T> make) {
         this.make = make;
      }

      public T get() {
         Scene s = Scene.current;
         if (!s.preview) {
            if (this.main == null) {
               this.main = (T)this.make.get();
            }

            return this.main;
         } else {
            return (T)this.others.computeIfAbsent(s, k -> this.make.get());
         }
      }
   }
}
