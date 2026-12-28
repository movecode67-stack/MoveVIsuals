package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class Trails extends Module {
   public final ModeSetting style = this.add(
      (new ModeSetting("style", TrailStyle.SILK.id, (String[])Arrays.stream(TrailStyle.VALUES).map(choice -> choice.id).toArray(String[]::new)) {
         @Override
         protected String sanitize(String value) {
            return super.sanitize(switch (value == null ? "" : value) {
               case "trail_body_helix", "trail_body_mantle", "trail_phase" -> TrailStyle.BODY_RIBBON.id;
               case "trail_body_pulse", "trail_prism" -> TrailStyle.HOLO_PANELS.id;
               case "trail_arcs" -> TrailStyle.COMET_WAKE.id;
               case "trail_smoke", "trail_comet", "trail_ember", "trail_dust", "petal_rift" -> TrailStyle.EMBERS.id;
               case "trail_circuit", "trail_dashed", "trail_race", "ion_treads" -> TrailStyle.GLASS_STEPS.id;
               case "trail_ripples", "trail_pulse", "echo_discs" -> TrailStyle.WAKE.id;
               case "trail_ice", "prism_wake" -> TrailStyle.FROST.id;
               default -> value == null ? "" : value;
            });
         }
      }).section("wifi.section.content")
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -10954753, true).section("wifi.section.colors"));
   public final BoolSetting rgb = this.add(new BoolSetting("rgb", false));
   public final NumberSetting length = this.add(new NumberSetting("length", 1.0, 0.3, 3.0, 0.05).unit("s"));
   public final NumberSetting width = this.add(new NumberSetting("width", 1.0, 0.3, 3.0, 0.05).visibleIf(() -> !this.style.is(TrailStyle.AFTERIMAGE.id)));
   public final NumberSetting spacing = this.add(
      new NumberSetting("echo_spacing", TrailStyle.AFTERIMAGE.step, 0.38, 1.5, 0.01).unit("m").visibleIf(() -> this.style.is(TrailStyle.AFTERIMAGE.id))
   );
   public final BoolSetting self = this.add(new BoolSetting("self", true));
   public final BoolSetting others = this.add(new BoolSetting("others", false));
   private static final int MAX_MARKS = 112;
   private final Scene.Local<Trails.History> history = Scene.local(Trails.History::new);

   public Trails() {
      super("trails", Category.ENTITY, "trail");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public void onDisable() {
      this.history.get().tracks.clear();
   }

   @Override
   public Play preview() {
      Play walk = Plays.walk(this);
      return this.selected().ground ? walk : new Plays.Over(walk) {
         @Override
         public void start(Stage stage) {
            super.start(stage);
            this.frame(stage);
         }

         @Override
         public void tick(Stage stage, int tick) {
            super.tick(stage, tick);
            this.frame(stage);
         }

         private void frame(Stage stage) {
            Stage.Actor hero = stage.hero();
            stage.focus(hero.x * 0.3, 1.23 + hero.y * 0.33, 0.3, 5.2F);
         }
      };
   }

   private TrailStyle selected() {
      return TrailStyle.VALUES[this.style.index()];
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity me = Stage.self();
      if (mc.world != null && me != null) {
         TrailStyle choice = this.selected();
         Trails.History scene = this.history.get();
         if (mc.world != scene.world.get() || choice != scene.style) {
            scene.world = new WeakReference(mc.world);
            scene.style = choice;
            scene.tracks.clear();
         }

         double now = Scene.now();
         double life = this.length.d();
         boolean firstPerson = Stage.firstPerson();
         boolean stage = Stage.previewing();

         for (Entity entity : Stage.entities()) {
            if (entity instanceof PlayerEntity player) {
               boolean local = player == me;
               boolean previewActor = stage || LivePreview.isDummy(player);
               int id = player.getId();
               if (player.isAlive()
                  && !(me.squaredDistanceTo(player) > 4096.0)
                  && (previewActor || (local ? this.self.on() : this.others.on() && !player.isInvisible()))) {
                  Trails.Track path = (Trails.Track)scene.tracks.get(id);
                  if (path == null || !path.owner.equals(player.getUuid())) {
                     path = new Trails.Track(player.getUuid());
                     scene.tracks.put(id, path);
                  }

                  path.expire(now, life);
                  this.sample(path, player, choice, tickDelta, now, previewActor, local);
                  if ((!firstPerson || !local || choice.ground) && (!path.marks.isEmpty() || !path.echoes.isEmpty())) {
                     Trails.Track renderPath = path;
                     if (choice == TrailStyle.AFTERIMAGE) {
                        Shapes.frame((ctx, age, progress, dt) -> {
                           for (TrailAfterimage echo : renderPath.echoes) {
                              echo.draw(ctx, now, life, this.pigment(echo.distance(), now));
                           }
                        });
                     } else {
                        Shapes.frame(
                           (ctx, age, progress, dt) -> choice.draw(ctx, renderPath, now, life, this.width.f(), firstPerson && local, d -> this.pigment(d, now))
                        );
                     }
                  }
               } else {
                  scene.tracks.remove(id);
               }
            }
         }

         scene.tracks.values().removeIf(track -> now - track.lastFrame > Math.max(0.45, life));
      }
   }

   private void sample(Trails.Track path, PlayerEntity player, TrailStyle style, float delta, double now, boolean preview, boolean local) {
      Vec3d feet = player.getLerpedPos(delta);
      double step = style == TrailStyle.AFTERIMAGE ? this.spacing.d() : style.step;
      Vec3d motion = path.feet == null ? Vec3d.ZERO : feet.subtract(path.feet);
      double travel = Math.hypot(motion.x, motion.z);
      boolean cut = path.feet == null || now < path.lastFrame || now - path.lastFrame > 0.4 || travel > 4.0 || Math.abs(motion.y) > 1.75;
      if (cut) {
         path.reset(step);
         path.ground = Double.NaN;
      }

      if (Scene.preview()) {
         path.ground = Scene.current().floorY;
      } else if (player.isOnGround()) {
         path.ground = player.getY();
      }

      Vec3d anchor;
      if (style.ground) {
         double rise = style != TrailStyle.FOOT_RIBBON && style != TrailStyle.FOOTPRINTS ? 0.14 : 0.0;
         anchor = Double.isFinite(path.ground) ? new Vec3d(feet.x, Math.min(feet.y, path.ground + rise) + 0.043, feet.z) : null;
      } else if (style != TrailStyle.BODY_RIBBON && style.back == null) {
         anchor = feet.add(0.0, player.getHeight() * 0.48, 0.0);
      } else {
         double yaw = Math.toRadians(MathHelper.lerpAngleDegrees(delta, Mc.lastBodyYaw(player), player.bodyYaw));
         double back = (player.isInSneakingPose() ? 0.29 : 0.15) * player.getScale();
         anchor = feet.add(Math.sin(yaw) * back, player.getHeight() * 0.6, -Math.cos(yaw) * back);
      }

      if (!cut && travel > 1.0E-4 && anchor != null && path.anchor != null) {
         double end = path.distance + travel;
         if (style == TrailStyle.AFTERIMAGE && end >= path.next) {
            TrailAfterimage echo = TrailAfterimage.capture(player, feet, delta, now, end, preview);
            if (echo != null) {
               path.echoes.addLast(echo);
               int limit = !local && !preview ? 5 : 8;
               if (path.echoes.size() > limit) {
                  path.echoes.removeFirst();
               }
            }

            path.next = end + step;
         } else if (style != TrailStyle.AFTERIMAGE) {
            Vec3d side = new Vec3d(-motion.z / travel, 0.0, motion.x / travel);
            if (style.ribbon() || style.back == BackTrail.AURORA || style.back == BackTrail.CONSTELLATION) {
               if (path.marks.isEmpty()) {
                  Trails.Mark start = path.tip != null ? path.tip : new Trails.Mark(path.anchor, side, path.lastFrame, path.distance, path.index++);
                  path.marks.addLast(start);
               }

               path.tip = new Trails.Mark(anchor, side, now, end, path.index);
            }

            for (; path.next <= end; path.next += step) {
               double fraction = (path.next - path.distance) / travel;
               path.marks
                  .addLast(
                     new Trails.Mark(
                        path.anchor.lerp(anchor, fraction), side, path.lastFrame + (now - path.lastFrame) * fraction, path.next, path.index++
                     )
                  );
               if (path.marks.size() > 112) {
                  path.marks.removeFirst();
               }
            }
         }

         path.distance = end;
      }

      path.feet = feet;
      path.anchor = anchor;
      path.lastFrame = now;
   }

   private int pigment(double distance, double now) {
      float shift = (float)(distance * 0.095 + (this.rgb.on() ? now * 0.11 : 0.0));
      shift -= (float)Math.floor(shift);
      return this.rgb.on() ? Colors.hsv(shift, 0.79F, 1.0F, 255) : this.color.color(shift);
   }

   @Environment(EnvType.CLIENT)
   private static final class History {
      final Map<Integer, Trails.Track> tracks = new HashMap();
      WeakReference<Object> world = new WeakReference(null);
      TrailStyle style;
   }

   @Environment(EnvType.CLIENT)
   record Mark(Vec3d position, Vec3d side, double born, double distance, int index) {
      Vec3d point(double across, double up, double forward) {
         return this.position
            .add(this.side.x * across + this.side.z * forward, up, this.side.z * across - this.side.x * forward);
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Track {
      private final UUID owner;
      final ArrayDeque<Trails.Mark> marks = new ArrayDeque();
      final ArrayDeque<TrailAfterimage> echoes = new ArrayDeque();
      Trails.Mark tip;
      Vec3d feet;
      Vec3d anchor;
      double lastFrame;
      double distance;
      double next;
      double ground = Double.NaN;
      int index;

      Track(UUID owner) {
         this.owner = owner;
      }

      void expire(double now, double life) {
         while (!this.marks.isEmpty() && now - ((Trails.Mark)this.marks.peekFirst()).born() >= life) {
            this.marks.removeFirst();
         }

         while (!this.echoes.isEmpty() && now - ((TrailAfterimage)this.echoes.peekFirst()).born() >= life) {
            this.echoes.removeFirst();
         }

         if (this.tip != null && now - this.tip.born() >= life) {
            this.tip = null;
         }
      }

      void reset(double step) {
         this.marks.clear();
         this.echoes.clear();
         this.tip = null;
         this.distance = 0.0;
         this.next = step;
         this.index = 0;
      }
   }
}
