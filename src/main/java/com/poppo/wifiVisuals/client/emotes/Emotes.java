package com.poppo.wifiVisuals.client.emotes;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.EmoteSync;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.EmotesModule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.option.Perspective;

@Environment(EnvType.CLIENT)
public final class Emotes {
   private static Emotes.Dance self;
   private static boolean stillClicking;
   private static Perspective before;
   private static final Map<String, Emotes.Dance> OTHERS = new HashMap();
   private static final Map<String, Emotes.Dance> ENDED = new HashMap();
   private static final float HEAR = 24.0F;
   private static final int LOUD = 2;
   private static String heard;
   private static long heardFrom;
   private static long heardAt;

   private Emotes() {
   }

   private static MinecraftClient mc() {
      return MinecraftClient.getInstance();
   }

   private static EmotesModule module() {
      EmotesModule m = Wifi.modules() == null ? null : Wifi.modules().get(EmotesModule.class);
      return m != null && m.isEnabled() ? m : null;
   }

   private static String key(PlayerEntity p) {
      return p.getName().getString().toLowerCase(Locale.ROOT);
   }

   public static boolean selfDancing() {
      return self != null;
   }

   public static String selfId() {
      return self == null ? null : self.clip.id;
   }

   public static long selfMs() {
      return self == null ? 0L : (long)(self.seconds() * 1000.0);
   }

   public static long selfStart() {
      return self == null ? 0L : self.start;
   }

   public static float selfYaw() {
      return self == null ? 0.0F : self.yaw;
   }

   public static boolean ready() {
      PlayerEntity p = mc().player;
      return p != null && module() != null && calm(p) && p.isOnGround();
   }

   private static boolean calm(PlayerEntity p) {
      return p.isAlive()
         && !p.isSpectator()
         && !p.hasVehicle()
         && !Mc.isGliding(p)
         && !p.isSleeping()
         && !p.isTouchingWater()
         && p.getPose() != EntityPose.field_18079
         && p.hurtTime == 0
         && !p.isUsingItem();
   }

   public static void start(String id) {
      EmoteClip c = EmoteClip.of(id);
      EmotesModule m = module();
      if (c != null && m != null && ready()) {
         boolean first = self == null;
         self = new Emotes.Dance(c, 0L, mc().player.getYaw(), mc().player);
         EmoteSound.stop("");
         stillClicking = true;
         if (first && m.view.on()) {
            before = mc().options.getPerspective();
            mc().options.setPerspective(Perspective.field_26666);
         }
      }
   }

   public static void stop() {
      if (self != null) {
         self = null;
         EmoteSound.stop("");
         if (before != null && mc().options.getPerspective() == Perspective.field_26666) {
            mc().options.setPerspective(before);
         }

         before = null;
      }
   }

   public static void remote(PlayerEntity p, String id, long ms, float yaw) {
      String k = key(p);
      EmoteClip c = EmoteClip.of(id);
      if (c == null) {
         OTHERS.remove(k);
      } else {
         Emotes.Dance d = (Emotes.Dance)OTHERS.get(k);
         if (!same(d, c, ms) && !same((Emotes.Dance)ENDED.get(k), c, ms)) {
            if (calm(p)) {
               EmoteSound.stop(k);
               OTHERS.put(k, new Emotes.Dance(c, ms, yaw, p));
            }
         }
      }
   }

   private static boolean same(Emotes.Dance d, EmoteClip c, long ms) {
      return d != null && d.clip == c && Math.abs(d.seconds() * 1000.0 - ms) < 2000.0;
   }

   public static boolean othersDancing() {
      return !OTHERS.isEmpty();
   }

   private static PlayerEntity find(String k) {
      if (mc().world == null) {
         return null;
      }

      for (PlayerEntity p : mc().world.getPlayers()) {
         if (key(p).equals(k)) {
            return p;
         }
      }

      return null;
   }

   private static Emotes.Dance of(PlayerEntity p) {
      return p == mc().player ? self : (Emotes.Dance)OTHERS.get(key(p));
   }

   public static boolean doing(PlayerEntity p) {
      return (self != null || !OTHERS.isEmpty()) && Stage.current() == null && (of(p) != null || inTheWay(p));
   }

   public static boolean hides(Entity e) {
      if ((self != null || !OTHERS.isEmpty()) && Stage.current() == null && module() != null) {
         return inTheWay(e) ? true : e instanceof PlayerEntity p && of(p) != null && Mc.skinTexture(p) != null;
      } else {
         return false;
      }
   }

   private static boolean inTheWay(Entity e) {
      return self != null
         && e != mc().player
         && !mc().options.getPerspective().isFirstPerson()
         && e.getBoundingBox().expand(0.4).contains(Mc.camPos(mc().gameRenderer.getCamera()));
   }

   public static void tick() {
      MinecraftClient mc = mc();
      EmotesModule m = module();
      if (mc.player != null && mc.world != null && m != null) {
         if (self != null) {
            GameOptions o = mc.options;
            boolean hits = o.attackKey.isPressed() || o.useKey.isPressed();
            if (!hits) {
               stillClicking = false;
            }

            boolean moves = mc.currentScreen == null
               && (
                  o.forwardKey.isPressed()
                     || o.backKey.isPressed()
                     || o.leftKey.isPressed()
                     || o.rightKey.isPressed()
                     || o.jumpKey.isPressed()
                     || o.sneakKey.isPressed()
                     || hits && !stillClicking
               );
            if (moves || !calm(mc.player) || away(self, mc.player, 0.6)) {
               stop();
            }
         }

         for (String k : new ArrayList(OTHERS.keySet())) {
            PlayerEntity p = find(k);
            if (p == null || !m.others.on() || !calm(p) || away((Emotes.Dance)OTHERS.get(k), p, 0.6)) {
               ENDED.put(k, (Emotes.Dance)OTHERS.remove(k));
            }
         }

         sounds(m);
      } else {
         clear();
         sounds(m);
      }
   }

   public static void hear(String id, long from) {
      heard = id;
      heardFrom = from;
      heardAt = System.nanoTime();
   }

   private static void sounds(EmotesModule m) {
      MinecraftClient mc = mc();
      Set<String> on = new HashSet();
      float volume = m == null ? 0.0F : m.volume.f() / 100.0F;
      float now = mc.isPaused() ? 0.0F : volume;
      if (volume > 0.0F && m.ownSound.on()) {
         if (self != null) {
            on.add("");
            EmoteSound.play("", self.clip, self.seconds(), now);
         } else if (heard != null && System.nanoTime() - heardAt < 200000000L && EmoteClip.of(heard) != null) {
            String k = "menu:" + heard;
            on.add(k);
            EmoteSound.play(k, EmoteClip.of(heard), (System.nanoTime() - heardFrom) / 1.0E9, volume);
         }
      }

      if (volume > 0.0F && m.othersSound.on() && !OTHERS.isEmpty() && mc.player != null) {
         @Environment(EnvType.CLIENT)
         record Near(String who, Emotes.Dance dance, float far) {
         }

         List<Near> near = new ArrayList();
         OTHERS.forEach((kx, d) -> {
            PlayerEntity p = find(kx);
            float far = p == null ? 24.0F : (float)Math.sqrt(p.squaredDistanceTo(mc.player));
            if (far < 24.0F) {
               near.add(new Near(kx, d, far));
            }
         });
         near.sort((a, b) -> Float.compare(a.far, b.far));

         for (Near n : near.subList(0, Math.min(2, near.size()))) {
            float k = 1.0F - n.far / 24.0F;
            on.add(n.who);
            EmoteSound.play(n.who, n.dance.clip, n.dance.seconds(), now * k * k * (self != null ? 0.35F : 1.0F));
         }
      }

      EmoteSound.keepOnly(on);
   }

   public static void soundEngineStopped() {
      EmoteSound.invalidate();
   }

   private static boolean away(Emotes.Dance d, PlayerEntity p, double far) {
      double dx = p.getX() - d.at.x;
      double dy = p.getY() - d.at.y;
      double dz = p.getZ() - d.at.z;
      return dx * dx + dy * dy + dz * dz > far * far;
   }

   public static void render(float tickDelta) {
      MinecraftClient mc = mc();
      if ((self != null || !OTHERS.isEmpty()) && Stage.current() == null && mc.world != null && module() != null) {
         for (PlayerEntity p : new ArrayList(mc.world.getPlayers())) {
            Emotes.Dance d = of(p);
            if (d != null && (p != mc.player || !mc.options.getPerspective().isFirstPerson()) && !inTheWay(p)) {
               EmoteDraw.draw(p, d.clip, d.seconds(), d.yaw, tickDelta, p != mc.player);
            }
         }
      }
   }

   public static void preview(PlayerEntity p, String id, double seconds, float yaw, float tickDelta) {
      EmoteClip c = EmoteClip.of(id);
      if (c != null) {
         EmoteDraw.draw(p, c, seconds, yaw, tickDelta, false);
      }
   }

   private static void clear() {
      if (self != null || !OTHERS.isEmpty() || !ENDED.isEmpty()) {
         stop();
         OTHERS.clear();
         ENDED.clear();
         EmoteDraw.forget();
         EmoteSync.forget();
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Dance {
      final EmoteClip clip;
      final long start;
      final float yaw;
      final Vec3d at;

      Dance(EmoteClip clip, long ms, float yaw, PlayerEntity p) {
         this.clip = clip;
         this.start = System.nanoTime() - ms * 1000000L;
         this.yaw = yaw;
         this.at = new Vec3d(p.getX(), p.getY(), p.getZ());
      }

      double seconds() {
         return (System.nanoTime() - this.start) / 1.0E9;
      }
   }
}
