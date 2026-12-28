package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.lyrics.LyricsProvider;
import com.poppo.wifiVisuals.client.lyrics.MediaWatcher;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.block.PaneBlock;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class Lyrics3D extends Module {
   public final ModeSetting source = this.add(new ModeSetting("source", "spotify", "spotify", "any_player"));
   public final ModeSetting font = this.add(new ModeSetting("font", "inter", "inter", "poppins", "serif", "italic", "minecraft"));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.4, 2.5, 0.05));
   public final NumberSetting chunkWords = this.add(new NumberSetting("chunk_words", 0.0, 0.0, 10.0, 1.0));
   public final ModeSetting animation = this.add(
      new ModeSetting("animation", "rise", "soft", "rise", "pop", "fall", "wave", "typewriter", "karaoke", "spin", "zoom", "scramble", "glow_in")
   );
   public final ModeSetting letterOrder = this.add(new ModeSetting("letter_order", "as_sung", "as_sung", "from_start", "from_end"))
      .visibleIf(() -> !this.animation.is("soft") && !this.animation.is("typewriter") && !this.animation.is("karaoke"));
   public final ModeSetting exit = this.add(
      new ModeSetting(
         "exit", "scatter", "scatter", "fade", "float_up", "dissolve", "wind", "tumble", "backspace", "implode", "glitch", "recede", "burn", "rain", "spiral"
      )
   );
   public final NumberSetting offset = this.add(new NumberSetting("offset", 0.0, -3000.0, 3000.0, 50.0).unit(" ms"));
   public final ModeSetting colorStyle = this.add(
      new ModeSetting("color_style", "highlight", "solid", "gradient", "highlight", "shimmer", "rainbow", "aurora", "fire", "ice", "neon", "sunset")
         .section("wifi.section.colors")
   );
   public final ColorSetting color = this.add(
      new ColorSetting("color", -2303745, false).visibleIf(() -> !this.colorStyle.is("rainbow") && !this.paletteStyle())
   );
   public final ColorSetting color2 = this.add(
      new ColorSetting("color2", -28714, false).visibleIf(() -> !this.colorStyle.is("solid") && !this.colorStyle.is("rainbow") && !this.paletteStyle())
   );
   public final ColorSetting color3 = this.add(new ColorSetting("color3", -7354113, false).visibleIf(() -> this.colorStyle.is("highlight")));
   public final BoolSetting glow = this.add(new BoolSetting("glow", true));
   public final ModeSetting depthStyle = this.add(new ModeSetting("depth_style", "extruded", "flat", "extruded", "shadow").section("wifi.section.depth"));
   public final NumberSetting depth = this.add(new NumberSetting("depth", 0.22, 0.06, 0.6, 0.02)).visibleIf(() -> this.depthStyle.is("extruded"));
   public final ModeSetting depthDirection = this.add(new ModeSetting("depth_direction", "down_right", "down_right", "down", "down_left", "back"))
      .visibleIf(() -> !this.depthStyle.is("flat"));
   public final BoolSetting customSideColor = this.add(new BoolSetting("side_color_custom", false)).visibleIf(() -> !this.depthStyle.is("flat"));
   public final ColorSetting sideColor = this.add(new ColorSetting("side_color", -12965266, false))
      .visibleIf(() -> !this.depthStyle.is("flat") && this.customSideColor.on());
   public final BoolSetting reflection = this.add(new BoolSetting("reflection", false));
   public final ModeSetting facing = this.add(new ModeSetting("facing", "face_you", "face_you", "with_view", "upright").section("wifi.section.placement"));
   public final BoolSetting followView = this.add(new BoolSetting("follow_view", true));
   public final BoolSetting followAlways = this.add(new BoolSetting("follow_always", false)).visibleIf(() -> this.followView.on());
   public final NumberSetting followSpeed = this.add(new NumberSetting("follow_speed", 1.0, 0.2, 3.0, 0.1)).visibleIf(() -> this.followView.on());
   public final NumberSetting distance = this.add(new NumberSetting("distance", 11.0, 4.0, 24.0, 0.5));
   public final NumberSetting spread = this.add(new NumberSetting("spread", 30.0, 0.0, 70.0, 1.0));
   public final NumberSetting height = this.add(new NumberSetting("height", 12.0, 0.0, 30.0, 1.0).unit("°"));
   public final BoolSetting more = this.add(new BoolSetting("more", false).section("wifi.section.details"));
   public final ModeSetting reveal = this.add(
      new ModeSetting("reveal", "word_by_word", "word_by_word", "whole_line").visibleIf(() -> this.more.on() && !this.timedOnly())
   );
   public final NumberSetting maxLines = this.add(new NumberSetting("max_lines", 3.0, 1.0, 6.0, 1.0)).visibleIf(() -> this.more.on());
   public final NumberSetting rows = this.add(new NumberSetting("rows", 2.0, 1.0, 3.0, 1.0)).visibleIf(() -> this.more.on());
   public final NumberSetting verticalSpread = this.add(new NumberSetting("vertical_spread", 100.0, 0.0, 100.0, 5.0).unit("%")).visibleIf(() -> this.more.on());
   public final NumberSetting linger = this.add(new NumberSetting("linger", 1.6, 0.3, 5.0, 0.1).unit("s")).visibleIf(() -> this.more.on());
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 1.0, 0.1, 1.0, 0.05)).visibleIf(() -> this.more.on());
   public final ModeSetting accentEffect = this.add(
         new ModeSetting("accent_effect", "none", "none", "glow", "pulse", "wave", "shake", "pop", "shine", "rainbow")
      )
      .visibleIf(() -> this.more.on());
   public final NumberSetting accentSize = this.add(new NumberSetting("accent_size", 100.0, 100.0, 170.0, 5.0).unit("%")).visibleIf(() -> this.more.on());
   public final NumberSetting highlightShare = this.add(
      new NumberSetting("highlight_share", 35.0, 10.0, 80.0, 5.0)
         .unit("%")
         .visibleIf(() -> this.more.on() && (this.colorStyle.is("highlight") || !this.accentEffect.is("none") || this.accentSize.d() > 100.5))
   );
   public final NumberSetting follow = this.add(new NumberSetting("follow", 0.0, 0.0, 1.0, 0.05)).visibleIf(() -> this.more.on() && !this.followView.on());
   public final BoolSetting runAhead = this.add(new BoolSetting("run_ahead", true)).visibleIf(() -> this.more.on());
   public final BoolSetting tilt = this.add(new BoolSetting("tilt", true)).visibleIf(() -> this.more.on());
   public final BoolSetting drift = this.add(new BoolSetting("drift", true)).visibleIf(() -> this.more.on());
   public final BoolSetting sparkles = this.add(new BoolSetting("sparkles", true)).visibleIf(() -> this.more.on());
   public final BoolSetting nowPlaying = this.add(new BoolSetting("now_playing", true)).visibleIf(() -> this.more.on());
   public final BoolSetting stayVisible = this.add(new BoolSetting("stay_visible", true)).visibleIf(() -> this.more.on());
   public final BoolSetting behindPlayers = this.add(new BoolSetting("behind_players", true)).visibleIf(() -> this.more.on());
   public final BoolSetting throughWalls = this.add(new BoolSetting("through_walls", false)).visibleIf(() -> this.more.on());
   private static final float BASE_EM = 0.4F;
   private static final double LEAVE = 0.9;
   private static final float DIM = 0.34F;
   private static final int SOFT = 0;
   private static final int RISE = 1;
   private static final int POP = 2;
   private static final int FALL = 3;
   private static final int WAVE = 4;
   private static final int TYPE = 5;
   private static final int KARAOKE = 6;
   private static final int SPIN = 7;
   private static final int ZOOM = 8;
   private static final int SCRAMBLE = 9;
   private static final int GLOW_IN = 10;
   private static final int SOLID = 0;
   private static final int GRADIENT = 1;
   private static final int HIGHLIGHT = 2;
   private static final int SHIMMER = 3;
   private static final int RAINBOW = 4;
   private static final int AURORA = 5;
   private static final int FIRE = 6;
   private static final int ICE = 7;
   private static final int NEON = 8;
   private static final int SUNSET = 9;
   private static final int SCATTER = 0;
   private static final int FADE = 1;
   private static final int FLOAT_UP = 2;
   private static final int DISSOLVE = 3;
   private static final int WIND = 4;
   private static final int TUMBLE = 5;
   private static final int BACKSPACE = 6;
   private static final int IMPLODE = 7;
   private static final int GLITCH = 8;
   private static final int RECEDE = 9;
   private static final int BURN = 10;
   private static final int RAIN = 11;
   private static final int SPIRAL = 12;
   private static final int A_NONE = 0;
   private static final int A_GLOW = 1;
   private static final int A_PULSE = 2;
   private static final int A_WAVE = 3;
   private static final int A_SHAKE = 4;
   private static final int A_POP = 5;
   private static final int A_SHINE = 6;
   private static final int A_RAINBOW = 7;
   private final float[] ex = new float[8];
   private static final String SCRAMBLE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#$%&@*+?";
   private VertexConsumer solidVc;
   private static float squeeze = 1.0F;
   private static float uShift;
   private boolean dustNow;
   private final MediaWatcher media = MediaWatcher.shared();
   private final LyricsProvider provider = LyricsProvider.shared();
   private final List<Lyrics3D.Floating> live = new ArrayList();
   private final List<Lyrics3D.Pending> pending = new ArrayList();
   private static final double LEAD = 0.12;
   private static final double SUNG_CPS = 13.0;
   private final Random random = new Random();
   private static final Map<String, WorldDraw.Batch> BATCHES = new HashMap();
   private static final List<Lyrics3D.Kept> KEPT = new ArrayList();
   private static int keptUsed;
   private static Lyrics3D.Kept keeping;
   private String trackKey;
   private int lastIndex = -1;
   private double pausedAt = -1.0;
   private Vec3d lastEye;
   private double lastEyeTime;
   private Vec3d velocity = Vec3d.ZERO;
   private double clockPos = -1.0;
   private double clockAt;
   private String clockKey;
   private final Scene.Local<Lyrics3D.Demo> demo = Scene.local(Lyrics3D.Demo::new);
   private boolean onStage;
   private static final double DEMO_GAP = 1.1;
   private static final double DEMO_STAY = 3.2;
   private static final double[][] DEMO_SPOTS = new double[][]{{-1.25, 2.45, -0.3}, {1.05, 1.9, 0.15}, {-0.35, 1.3, 0.55}};

   public Lyrics3D() {
      super("lyrics_3d", Category.AMBIENCE, "wave");
   }

   @Override
   public String suffix() {
      return this.status();
   }

   @Override
   public void onDisable() {
      this.live.clear();
      this.pending.clear();
      this.trackKey = null;
      this.lastIndex = -1;
   }

   @Override
   public void onTick() {
      this.media.keepRunning();
   }

   private String status() {
      if (!MediaWatcher.supported()) {
         return Lang.get("wifi.lyrics.windows_only");
      }

      MediaWatcher.Track t = this.media.current(this.source.is("spotify"));
      if (t == null && this.media.problem() != null) {
         return Lang.get("wifi.lyrics.no_player");
      }

      if (t == null) {
         return Lang.get("wifi.lyrics.nothing");
      }

      if (!t.playing()) {
         return Lang.get("wifi.lyrics.paused");
      }

      return switch (this.provider.get(t).state()) {
         case LOADING -> Lang.get("wifi.lyrics.loading");
         case SYNCED -> Lang.get("wifi.lyrics.synced");
         case ESTIMATED -> Lang.get("wifi.lyrics.estimated");
         case NONE -> Lang.get("wifi.lyrics.none");
      };
   }

   private SdfFont font() {
      SdfFont f = switch ((String)this.font.get()) {
         case "poppins" -> Fonts.POPPINS;
         case "serif" -> Fonts.SERIF;
         case "italic" -> Fonts.ITALIC;
         case "minecraft" -> Fonts.minecraft();
         default -> Fonts.DISPLAY;
      };
      return f != null ? f : Fonts.DISPLAY;
   }

   private int anim() {
      return switch ((String)this.animation.get()) {
         case "soft" -> 0;
         case "pop" -> 2;
         case "fall" -> 3;
         case "wave" -> 4;
         case "typewriter" -> 5;
         case "karaoke" -> 6;
         case "spin" -> 7;
         case "zoom" -> 8;
         case "scramble" -> 9;
         case "glow_in" -> 10;
         default -> 1;
      };
   }

   private int style() {
      return switch ((String)this.colorStyle.get()) {
         case "solid" -> 0;
         case "gradient" -> 1;
         case "shimmer" -> 3;
         case "rainbow" -> 4;
         case "aurora" -> 5;
         case "fire" -> 6;
         case "ice" -> 7;
         case "neon" -> 8;
         case "sunset" -> 9;
         default -> 2;
      };
   }

   private int exitStyle() {
      return switch ((String)this.exit.get()) {
         case "fade" -> 1;
         case "float_up" -> 2;
         case "dissolve" -> 3;
         case "wind" -> 4;
         case "tumble" -> 5;
         case "backspace" -> 6;
         case "implode" -> 7;
         case "glitch" -> 8;
         case "recede" -> 9;
         case "burn" -> 10;
         case "rain" -> 11;
         case "spiral" -> 12;
         default -> 0;
      };
   }

   private static double leaveTime(int exitStyle) {
      return switch (exitStyle) {
         case 3, 5, 11 -> 1.3;
         case 4 -> 1.2;
         case 6 -> 0.65;
         default -> 0.9;
         case 8 -> 0.8;
         case 9 -> 1.1;
         case 10 -> 1.4;
         case 12 -> 1.2;
      };
   }

   private int accentFx() {
      return switch ((String)this.accentEffect.get()) {
         case "glow" -> 1;
         case "pulse" -> 2;
         case "wave" -> 3;
         case "shake" -> 4;
         case "pop" -> 5;
         case "shine" -> 6;
         case "rainbow" -> 7;
         default -> 0;
      };
   }

   private boolean paletteStyle() {
      return this.colorStyle.is("aurora") || this.colorStyle.is("fire") || this.colorStyle.is("ice") || this.colorStyle.is("sunset");
   }

   private boolean timedOnly() {
      return this.animation.is("typewriter") || this.animation.is("karaoke");
   }

   @Override
   public void renderAfterPost(float tickDelta) {
      if (this.throughWalls.on() && !this.early()) {
         this.frame();
      } else {
         this.drawKept();
      }
   }

   @Override
   public void renderBeforeTranslucent(float tickDelta) {
      if (!this.throughWalls.on()) {
         this.frame();
      }
   }

   public static void beforeEntities() {
      keptUsed = 0;
      Lyrics3D l = Wifi.modules() == null ? null : Wifi.modules().get(Lyrics3D.class);
      if (l != null && l.isEnabled() && l.early()) {
         l.frame();
      }
   }

   private void drawKept() {
      try {
         for (int i = 0; i < keptUsed; i++) {
            Lyrics3D.Kept k = (Lyrics3D.Kept)KEPT.get(i);
            if (k.n != 0) {
               SdfFont font = k.font;
               WorldDraw.Batch b = (WorldDraw.Batch)BATCHES.computeIfAbsent(
                  font.name() + "#fill", key -> new WorldDraw.Batch(WorldPipelines.lyricsFillLayer(font.texture()), 32768)
               );
               VertexConsumer vc = b.begin();

               for (int j = 0; j < k.n; j++) {
                  int o = j * 5;
                  vc.vertex(k.v[o], k.v[o + 1], k.v[o + 2]).texture(k.v[o + 3], k.v[o + 4]).color(k.c[j]);
               }

               b.draw();
            }
         }
      } finally {
         keptUsed = 0;
      }
   }

   private boolean early() {
      return this.throughWalls.on() && this.behindPlayers.on();
   }

   private long songPosition(MediaWatcher.Track t, double now) {
      double measured = t.positionNow() + this.offset.d();
      if (!(this.clockPos < 0.0) && t.key().equals(this.clockKey) && !(now < this.clockAt)) {
         double dt = now - this.clockAt;
         double predicted = this.clockPos + dt * 1000.0;
         double err = measured - predicted;
         if (Math.abs(err) > 1500.0) {
            predicted = measured;
         } else {
            predicted += err * Math.min(1.0, dt * 2.5);
            predicted = Math.max(predicted, this.clockPos);
         }

         this.clockPos = predicted;
         this.clockAt = now;
         return Math.round(predicted);
      } else {
         this.clockPos = measured;
         this.clockAt = now;
         this.clockKey = t.key();
         return Math.round(measured);
      }
   }

   private void frame() {
      if (mc.player != null && mc.gameRenderer != null) {
         double now = Frame.time();
         this.trackMotion(now);
         MediaWatcher.Track t = this.media.current(this.source.is("spotify"));
         boolean playing = t != null && t.playing();
         if (t != null && !t.key().equals(this.trackKey)) {
            this.trackKey = t.key();
            this.lastIndex = -1;
            this.fadeAll(now, 0.5);
            this.pending.clear();
            if (playing && this.nowPlaying.on()) {
               this.spawnTitle(t, now);
            }
         }

         if (playing) {
            this.pausedAt = -1.0;
            LyricsProvider.Lyrics lyrics = this.provider.get(t);
            if (!lyrics.lines().isEmpty()) {
               this.follow(lyrics, this.songPosition(t, now), now);
            }

            for (int i = 0; i < this.pending.size(); i++) {
               Lyrics3D.Pending pc = (Lyrics3D.Pending)this.pending.get(i);
               if (!(pc.start() - 0.12 > now)) {
                  this.pending.remove(i--);
                  if (now - pc.start() < pc.dur()) {
                     this.spawnLine(pc.text(), pc.start(), pc.dur(), now, pc.wordStarts());
                  }
               }
            }
         } else {
            if (this.pausedAt < 0.0) {
               this.pausedAt = now;
            }

            this.clockPos = -1.0;
            if (now - this.pausedAt > 1.5) {
               this.fadeAll(now, leaveTime(this.exitStyle()));
               this.pending.clear();
            }
         }

         this.draw(now);
      }
   }

   private void follow(LyricsProvider.Lyrics lyrics, long pos, double now) {
      int idx = lyrics.indexAt(pos);
      if (idx != this.lastIndex) {
         boolean jumped = this.lastIndex >= 0 && (idx < this.lastIndex || idx > this.lastIndex + 4);
         if (jumped) {
            this.fadeAll(now, 0.4);
         }

         this.lastIndex = idx;
         if (idx >= 0) {
            LyricsProvider.Line line = (LyricsProvider.Line)lyrics.lines().get(idx);
            long next = idx + 1 < lyrics.lines().size() ? ((LyricsProvider.Line)lyrics.lines().get(idx + 1)).timeMs() : line.timeMs() + 5000L;
            double dur = Math.max(0.6, Math.min(12.0, (next - line.timeMs()) / 1000.0));
            double late = (pos - line.timeMs()) / 1000.0;
            if (line.text().isBlank()) {
               this.fadeAll(now, this.linger.d());
            } else if (!(late >= dur)) {
               double start = now - Math.max(0.0, late);
               int per = this.chunkWords.i();
               String[] words = line.text().trim().split("\\s+");
               double[] sung = null;
               if (line.wordMs() != null && line.wordMs().length == words.length) {
                  sung = new double[words.length];

                  for (int i = 0; i < words.length; i++) {
                     sung[i] = start + (line.wordMs()[i] - line.timeMs()) / 1000.0;
                  }
               }

               this.pending.clear();
               if (per > 0 && words.length > per) {
                  int chars = 0;

                  for (String w : words) {
                     chars += w.length() + 1;
                  }

                  double window = Math.min(dur * 0.85, Math.max(0.4, chars / 13.0));
                  List<double[]> times = new ArrayList();
                  List<double[]> pieceWords = new ArrayList();
                  List<String> texts = new ArrayList();
                  int acc = 0;

                  for (int i = 0; i < words.length; i += per) {
                     StringBuilder sb = new StringBuilder();

                     for (int k = i; k < Math.min(words.length, i + per); k++) {
                        sb.append(k > i ? " " : "").append(words[k]);
                     }

                     texts.add(sb.toString());
                     times.add(new double[]{sung != null ? sung[i] : start + window * acc / chars});
                     pieceWords.add(sung != null ? Arrays.copyOfRange(sung, i, Math.min(words.length, i + per)) : null);

                     for (int k = i; k < Math.min(words.length, i + per); k++) {
                        acc += words[k].length() + 1;
                     }
                  }

                  for (int i = 0; i < texts.size(); i++) {
                     double t0 = ((double[])times.get(i))[0];
                     double t1 = i + 1 < texts.size() ? ((double[])times.get(i + 1))[0] : start + dur;
                     double pieceDur = Math.max(0.5, t1 - t0);
                     if (t0 - 0.12 <= now) {
                        if (now - t0 < pieceDur) {
                           this.spawnLine((String)texts.get(i), t0, pieceDur, now, (double[])pieceWords.get(i));
                        }
                     } else {
                        this.pending.add(new Lyrics3D.Pending((String)texts.get(i), t0, pieceDur, (double[])pieceWords.get(i)));
                     }
                  }
               } else {
                  this.spawnLine(line.text(), start, dur, now, sung);
               }
            }
         }
      }
   }

   private void trackMotion(double now) {
      Vec3d eye = Mc.camPos();
      if (this.lastEye != null && now > this.lastEyeTime) {
         double dt = now - this.lastEyeTime;
         Vec3d v = eye.subtract(this.lastEye).multiply(1.0 / dt);
         if (v.length() > 60.0) {
            v = Vec3d.ZERO;
         }

         this.velocity = this.velocity.lerp(v, 1.0 - Math.exp(-dt * 4.0));
      }

      this.lastEye = eye;
      this.lastEyeTime = now;
   }

   private float emFor(double dist) {
      return 0.4F * this.size.f() * (float)(dist / 7.0);
   }

   private void fadeAll(double now, double within) {
      if (within <= 0.5) {
         this.pending.clear();
      }

      for (Lyrics3D.Floating f : this.live) {
         this.dieBy(f, now, within);
      }
   }

   private void dieBy(Lyrics3D.Floating f, double now, double within) {
      f.dieAt = Math.min(f.dieAt, now + Math.max(within, leaveTime(this.exitStyle())));
   }

   private void spawnLine(String text, double start, double dur, double now, double[] sung) {
      String[] words = text.trim().split("\\s+");
      Lyrics3D.Floating f = new Lyrics3D.Floating();
      f.font = this.faceFor(text);
      f.words = words;
      float wide = Math.min(this.rows.i() <= 1 ? 40.0F : 11.0F, f.font.width(text.trim(), 1.0F));
      this.place(f, false, Math.toDegrees(Math.atan(0.5 * wide * 0.4F * this.size.f() / 7.0)));
      float em = this.emFor(f.dist);
      f.em = new float[words.length];
      Arrays.fill(f.em, em);
      this.pickAccents(f);
      float accentScale = this.accentSize.f() / 100.0F;

      for (int i = 0; i < words.length; i++) {
         if (f.accent[i]) {
            f.em[i] = f.em[i] * accentScale;
         }
      }

      layout(f, 11.0F * em, this.rows.i());
      this.fit(f);
      bounds(f);
      f.start = new double[words.length];
      int chars = 0;

      for (String w : words) {
         chars += w.length() + 1;
      }

      double window = Math.max(0.15, Math.min(dur * 0.8, chars / 13.0));
      boolean atOnce = this.reveal.is("whole_line") && !this.timedOnly();
      boolean exact = sung != null && sung.length == words.length;
      int acc = 0;

      for (int i = 0; i < words.length; i++) {
         double at = exact ? sung[i] : start + window * acc / chars;
         f.start[i] = (atOnce ? start : at) - 0.12;
         acc += words[i].length() + 1;
      }

      f.born = start - 0.12;
      f.dieAt = start + dur + this.linger.d();

      for (Lyrics3D.Floating o : this.live) {
         this.dieBy(o, now, this.linger.d());
      }

      this.live.add(f);
      int alive = 0;

      for (int i = this.live.size() - 1; i >= 0; i--) {
         Lyrics3D.Floating o = (Lyrics3D.Floating)this.live.get(i);
         if (o.dieAt - now > leaveTime(this.exitStyle()) * 0.5) {
            if (++alive > this.maxLines.i()) {
               this.dieBy(o, now, 0.5);
            }
         }
      }
   }

   private void spawnTitle(MediaWatcher.Track t, double now) {
      String[] title = t.title().trim().split("\\s+");
      String[] artist = t.artist().isBlank() ? new String[0] : t.artist().trim().split("\\s+");
      Lyrics3D.Floating f = new Lyrics3D.Floating();
      f.font = this.faceFor(t.title() + t.artist());
      f.title = true;
      f.words = new String[title.length + artist.length];
      this.place(f, true, 0.0);
      float em = this.emFor(f.dist);
      f.em = new float[f.words.length];
      f.accent = new boolean[f.words.length];

      for (int i = 0; i < title.length; i++) {
         f.words[i] = title[i];
         f.em[i] = em * 1.25F;
      }

      for (int i = 0; i < artist.length; i++) {
         f.words[title.length + i] = artist[i];
         f.em[title.length + i] = em * 0.72F;
         f.accent[title.length + i] = true;
      }

      layoutRows(f, new int[]{title.length, artist.length});
      this.fit(f);
      bounds(f);
      f.start = new double[f.words.length];

      for (int i = 0; i < f.words.length; i++) {
         f.start[i] = now + (i < title.length ? i * 0.08 : 0.5 + (i - title.length) * 0.06);
      }

      f.born = now;
      f.dieAt = now + 4.2;
      this.live.add(f);
   }

   private void pickAccents(Lyrics3D.Floating f) {
      int n = f.words.length;
      f.accent = new boolean[n];
      int share = this.highlightShare.i();
      int longest = -1;
      int longestLen = 0;
      int shortest = 0;
      int shortestLen = Integer.MAX_VALUE;
      int picked = 0;

      for (int i = 0; i < n; i++) {
         int letters = 0;

         for (int k = 0; k < f.words[i].length(); k++) {
            if (Character.isLetter(f.words[i].charAt(k))) {
               letters++;
            }
         }

         if (letters > longestLen) {
            longestLen = letters;
            longest = i;
         }

         if (letters < shortestLen) {
            shortestLen = letters;
            shortest = i;
         }

         if (letters >= 4) {
            int h = f.words[i].toLowerCase(Locale.ROOT).hashCode() * -1640531535;
            if ((h >>> 8) % 100 < share) {
               f.accent[i] = true;
               picked++;
            }
         }
      }

      if (picked == 0 && longest >= 0 && n > 1) {
         f.accent[longest] = true;
      }

      if (picked == n && n > 1) {
         f.accent[shortest] = false;
      }
   }

   private SdfFont faceFor(String text) {
      SdfFont chosen = this.font();
      int miss = missing(chosen, text);
      if (miss == 0) {
         return chosen;
      }

      SdfFont best = chosen;

      for (SdfFont other : new SdfFont[]{Fonts.DISPLAY, Fonts.minecraft()}) {
         if (other != null && other != chosen) {
            int m = missing(other, text);
            if (m < miss) {
               miss = m;
               best = other;
            }
         }
      }

      return best;
   }

   private static int missing(SdfFont face, String text) {
      int miss = 0;

      for (int i = 0; i < text.length(); i++) {
         char ch = text.charAt(i);
         if (!Character.isWhitespace(ch) && !face.has(ch)) {
            miss++;
         }
      }

      return miss;
   }

   private void place(Lyrics3D.Floating f, boolean title, double halfWidth) {
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d eye = Mc.camPos(camera);
      float yaw = camera.getYaw();
      float elev = -camera.getPitch();
      float sp = this.spread.f();
      double reach = this.distance.d();
      double bestScore = -1.0E9;
      double bestYaw = sp * 0.5;
      double bestElev = 4.0;

      for (int i = 0; i < (title ? 1 : 22); i++) {
         double dy = title ? 0.0 : (this.random.nextDouble() * 2.0 - 1.0) * sp;
         double vs = this.verticalSpread.d() / 100.0;
         double de = (title ? 6.0 : ((this.random.nextDouble() * 2.0 - 1.0) * sp * 0.3 + sp * 0.05) * vs) + this.height.d();
         if (title || !(sp > 8.0F) || !(Math.abs(dy) < sp * 0.22) || !(Math.abs(de) < 7.0) || !(this.verticalSpread.d() > 30.0)) {
            Vec3d d = direction(yaw + dy, elev + de);
            double open = title ? reach : this.openAir(eye, yaw + dy, elev + de, halfWidth, reach);
            double apart = 45.0;

            for (Lyrics3D.Floating o : this.live) {
               if (!(o.dieAt - Frame.time() < 0.9)) {
                  apart = Math.min(apart, Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, d.dotProduct(o.dir))))));
               }
            }

            double score = apart + 90.0 * open / reach + this.random.nextDouble() * 3.0;
            if (score > bestScore) {
               bestScore = score;
               bestYaw = dy;
               bestElev = de;
            }
         }
      }

      f.dir = direction(yaw + bestYaw, elev + bestElev);
      f.relYaw = (float)bestYaw;
      f.relElev = (float)(elev + bestElev - this.viewElev(elev));
      Vec3d flat = new Vec3d(this.velocity.x, 0.0, this.velocity.z);
      double speed = flat.length();
      double far = this.runAhead.on() ? 1.0 + Math.min(1.0, speed / 6.0) * 0.5 : 1.0;
      double want = reach * far * (title ? 1.05 : 0.85 + this.random.nextDouble() * 0.3);
      double open = title ? this.clearDistance(eye, f.dir, want) : this.openAir(eye, yaw + bestYaw, elev + bestElev, halfWidth, want);
      f.dist = Math.max(3.0, Math.min(want, open - 1.0));
      f.anchor = eye.add(f.dir.multiply(f.dist));
      if (this.runAhead.on() && speed > 1.0) {
         f.anchor = f.anchor.add(flat.multiply(1.6));
      }

      f.spawnEye = eye;
      f.turn = this.tilt.on() && !title ? (float)Math.toRadians((this.random.nextFloat() * 2.0F - 1.0F) * 16.0F) : 0.0F;
      f.roll = this.tilt.on() && !title ? (float)Math.toRadians((this.random.nextFloat() * 2.0F - 1.0F) * 6.0F) : 0.0F;
      orient(f, f.dir);
      float pick = this.random.nextFloat();
      f.color = this.color.color(pick);
      f.color2 = this.color2.color(1.0F - pick);
      f.color3 = this.color3.color(pick);
      f.seed = this.random.nextFloat() * 100.0F;
      int n = f.words.length;
      f.scatterX = new float[n];
      f.scatterY = new float[n];
      f.scatterZ = new float[n];
      f.sparked = new boolean[n];

      for (int i = 0; i < n; i++) {
         f.scatterX[i] = this.random.nextFloat() * 2.0F - 1.0F;
         f.scatterY[i] = (this.random.nextFloat() * 2.0F - 1.0F) * 0.6F;
         f.scatterZ[i] = this.random.nextFloat() * 2.0F - 1.0F;
      }
   }

   private double openAir(Vec3d eye, double yawDeg, double elevDeg, double halfWidth, double max) {
      double open = this.clearDistance(eye, direction(yawDeg, elevDeg), max);
      if (halfWidth > 1.0) {
         open = Math.min(open, this.clearDistance(eye, direction(yawDeg - halfWidth, elevDeg), max));
         open = Math.min(open, this.clearDistance(eye, direction(yawDeg + halfWidth, elevDeg), max));
      }

      return open;
   }

   private void fit(Lyrics3D.Floating f) {
      if (mc.world != null) {
         Vec3d eye = f.spawnEye;
         Vec3d shift = f.anchor.subtract(eye.add(f.dir.multiply(f.dist)));

         for (int tries = 0; tries < 9 && !this.clear(f, eye); tries++) {
            if (shift.lengthSquared() > 1.0E-6) {
               shift = Vec3d.ZERO;
            } else {
               double nd = Math.max(2.2, f.dist * 0.8);
               if (nd >= f.dist - 0.001) {
                  break;
               }

               float q = (float)(nd / f.dist);

               for (int i = 0; i < f.words.length; i++) {
                  f.em[i] = f.em[i] * q;
                  f.x[i] = f.x[i] * q;
                  f.y[i] = f.y[i] * q;
               }

               f.dist = nd;
            }

            f.anchor = eye.add(f.dir.multiply(f.dist)).add(shift);
         }
      }
   }

   private static void bounds(Lyrics3D.Floating f) {
      float xMin = Float.MAX_VALUE;
      float xMax = -Float.MAX_VALUE;
      float yMin = Float.MAX_VALUE;
      float yMax = -Float.MAX_VALUE;

      for (int i = 0; i < f.words.length; i++) {
         float hw = f.font.width(f.words[i], f.em[i]) * 0.5F + f.em[i] * 0.15F;
         xMin = Math.min(xMin, f.x[i] - hw);
         xMax = Math.max(xMax, f.x[i] + hw);
         yMin = Math.min(yMin, f.y[i] - f.em[i] * 0.6F);
         yMax = Math.max(yMax, f.y[i] + f.em[i] * 0.65F);
      }

      f.xMin = xMin;
      f.xMax = xMax;
      f.yMin = yMin;
      f.yMax = yMax;
   }

   private boolean clear(Lyrics3D.Floating f, Vec3d eye) {
      bounds(f);
      double rise = this.drift.on() ? 0.4 : 0.0;

      for (int gx = 0; gx <= 4; gx++) {
         for (int gy = 0; gy <= 2; gy++) {
            float lx = f.xMin + (f.xMax - f.xMin) * gx / 4.0F;
            float ly = f.yMin + (f.yMax - f.yMin) * gy / 2.0F;
            Vec3d p = f.anchor.add(f.right.x * lx + f.up.x * ly, f.right.y * lx + f.up.y * ly, f.right.z * lx + f.up.z * ly);
            if (this.solid(p) || this.solid(p.add(0.0, rise * 0.5, 0.0)) || this.solid(p.add(0.0, rise, 0.0))) {
               return false;
            }

            if (gx % 2 == 0 && gy != 1 || gx == 2 && gy == 1) {
               double d = p.distanceTo(eye);
               if (this.clearDistance(eye, p.subtract(eye).multiply(1.0 / Math.max(d, 1.0E-4)), d) < d - 0.25) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private boolean solid(Vec3d p) {
      BlockPos bp = BlockPos.ofFloored(p);
      BlockState state = mc.world.getBlockState(bp);
      return !state.isAir() && !seeThrough(state) && !state.getCollisionShape(mc.world, bp).isEmpty();
   }

   private double clearDistance(Vec3d eye, Vec3d dir, double max) {
      if (mc.world != null && mc.player != null) {
         Vec3d end = eye.add(dir.multiply(max));
         Vec3d from = eye;

         for (int tries = 0; tries < 8; tries++) {
            BlockHitResult hit = mc.world.raycast(new RaycastContext(from, end, ShapeType.field_23142, FluidHandling.field_1348, mc.player));
            if (hit.getType() == Type.field_1333) {
               return max;
            }

            BlockPos bp = hit.getBlockPos();
            if (!seeThrough(mc.world.getBlockState(bp))) {
               return hit.getPos().distanceTo(eye);
            }

            Vec3d h = hit.getPos();
            double out = Double.MAX_VALUE;
            if (Math.abs(dir.x) > 1.0E-6) {
               out = Math.min(out, ((dir.x > 0.0 ? bp.getX() + 1 : bp.getX()) - h.x) / dir.x);
            }

            if (Math.abs(dir.y) > 1.0E-6) {
               out = Math.min(out, ((dir.y > 0.0 ? bp.getY() + 1 : bp.getY()) - h.y) / dir.y);
            }

            if (Math.abs(dir.z) > 1.0E-6) {
               out = Math.min(out, ((dir.z > 0.0 ? bp.getZ() + 1 : bp.getZ()) - h.z) / dir.z);
            }

            if (!(out < Double.MAX_VALUE)) {
               return max;
            }

            from = h.add(dir.multiply(Math.max(0.0, out) + 0.01));
            if (from.distanceTo(eye) >= max) {
               return max;
            }
         }

         return max;
      } else {
         return max;
      }
   }

   private static boolean seeThrough(BlockState state) {
      return state.isIn(BlockTags.field_15490) || state.getBlock() instanceof PaneBlock || state.isOf(Blocks.field_10295);
   }

   private float sight(Lyrics3D.Floating f, double bx, double by, double bz, Vec3d cam) {
      if (mc.world == null) {
         return 1.0F;
      }

      float q = 1.0F;

      for (int gx = 0; gx <= 2; gx++) {
         for (int gy = 0; gy <= 2; gy++) {
            float lx = f.xMin + (f.xMax - f.xMin) * gx / 2.0F;
            float ly = f.yMin + (f.yMax - f.yMin) * gy / 2.0F;
            double px = bx + f.right.x * lx + f.up.x * ly - cam.x;
            double py = by + f.right.y * lx + f.up.y * ly - cam.y;
            double pz = bz + f.right.z * lx + f.up.z * ly - cam.z;
            double d = Math.sqrt(px * px + py * py + pz * pz);
            if (!(d < 0.05)) {
               double free = this.clearDistance(cam, new Vec3d(px / d, py / d, pz / d), d + 0.35);
               if (free < d + 0.3) {
                  q = Math.min(q, (float)((free - 0.45) / d));
               }
            }
         }
      }

      double centre = Math.sqrt(
         (bx - cam.x) * (bx - cam.x) + (by - cam.y) * (by - cam.y) + (bz - cam.z) * (bz - cam.z)
      );
      float closest = (float)Math.min(1.0, 1.1 / Math.max(centre, 0.001));
      return Math.max(closest, q);
   }

   private static void faceYou(Lyrics3D.Floating f, Vec3d toLine, boolean withView) {
      double len = toLine.length();
      if (!(len < 1.0E-4)) {
         Vector3f target;
         if (withView) {
            Vector3f fw = WorldDraw.forward();
            target = new Vector3f(-fw.x, -fw.y, -fw.z);
         } else {
            target = new Vector3f((float)(-toLine.x / len), (float)(-toLine.y / len), (float)(-toLine.z / len));
         }

         if (f.faceN == null) {
            f.faceN = new Vector3f(target);
         } else {
            float k = 1.0F - (float)Math.exp(-Frame.delta() * 7.0F);
            f.faceN.lerp(target, k);
            if (f.faceN.lengthSquared() < 1.0E-6F) {
               f.faceN.set(target);
            }

            f.faceN.normalize();
         }

         Vector3f n = new Vector3f(f.faceN);
         Vector3f camUp = WorldDraw.up();
         float k = camUp.x * n.x + camUp.y * n.y + camUp.z * n.z;
         Vector3f up = new Vector3f(camUp.x - n.x * k, camUp.y - n.y * k, camUp.z - n.z * k);
         if (up.lengthSquared() < 1.0E-6F) {
            up.set(0.0F, 1.0F, 0.0F);
         }

         up.normalize();
         Vector3f right = new Vector3f(up).cross(n);
         float t = f.turn * 0.7F;
         float ct = (float)Math.cos(t);
         float st = (float)Math.sin(t);
         Vector3f r1 = new Vector3f(right).mul(ct).sub(new Vector3f(n).mul(st));
         float cr = (float)Math.cos(f.roll);
         float sr = (float)Math.sin(f.roll);
         f.right = new Vector3f(r1).mul(cr).add(new Vector3f(up).mul(sr));
         f.up = new Vector3f(up).mul(cr).sub(new Vector3f(r1).mul(sr));
         f.normal = new Vector3f(f.right).cross(f.up);
      }
   }

   private static void orient(Lyrics3D.Floating f, Vec3d toLine) {
      double hl = Math.hypot(toLine.x, toLine.z);
      float hx = hl > 1.0E-4 ? (float)(toLine.x / hl) : 0.0F;
      float hz = hl > 1.0E-4 ? (float)(toLine.z / hl) : 1.0F;
      float c = (float)Math.cos(f.turn);
      float sn = (float)Math.sin(f.turn);
      Vector3f right = new Vector3f(-hz * c + hx * sn, 0.0F, hz * sn + hx * c);
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      float cr = (float)Math.cos(f.roll);
      float sr = (float)Math.sin(f.roll);
      f.right = new Vector3f(right).mul(cr).add(new Vector3f(up).mul(sr));
      f.up = new Vector3f(up).mul(cr).sub(new Vector3f(right).mul(sr));
      f.normal = new Vector3f(f.right).cross(f.up);
   }

   private static Vec3d direction(double yawDeg, double elevDeg) {
      elevDeg = Math.max(-86.0, Math.min(86.0, elevDeg));
      double y = Math.toRadians(yawDeg);
      double e = Math.toRadians(elevDeg);
      return new Vec3d(-Math.sin(y) * Math.cos(e), Math.sin(e), Math.cos(y) * Math.cos(e));
   }

   private static void layout(Lyrics3D.Floating f, float maxW, int maxRows) {
      int n = f.words.length;
      float space = f.font.width(" ", f.em[0]);
      float total = -space;

      for (int i = 0; i < n; i++) {
         total += f.font.width(f.words[i], f.em[i]) + space;
      }

      int rows = Math.max(1, Math.min(maxRows, (int)Math.ceil(total / maxW - 0.15F)));
      rows = Math.min(rows, n);
      int[] counts = new int[rows];
      float target = total / rows;
      float run = 0.0F;
      int row = 0;

      for (int i = 0; i < n; i++) {
         float w = f.font.width(f.words[i], f.em[i]) + space;
         if (row < rows - 1 && run > 0.0F && run + w * 0.5F > target) {
            row++;
            run = 0.0F;
         }

         counts[row]++;
         run += w;
      }

      layoutRows(f, counts);
   }

   private static void layoutRows(Lyrics3D.Floating f, int[] counts) {
      int n = f.words.length;
      f.x = new float[n];
      f.y = new float[n];
      float[] rowH = new float[counts.length];
      float totalH = 0.0F;
      int idx = 0;

      for (int r = 0; r < counts.length; r++) {
         float h = 0.0F;

         for (int k = 0; k < counts[r]; k++) {
            h = Math.max(h, f.em[idx + k]);
         }

         rowH[r] = h * 1.25F;
         if (counts[r] > 0) {
            totalH += rowH[r];
         }

         idx += counts[r];
      }

      float yTop = totalH / 2.0F;
      idx = 0;

      for (int r = 0; r < counts.length; r++) {
         if (counts[r] != 0) {
            float space = f.font.width(" ", f.em[idx]);
            float w = -space;

            for (int k = 0; k < counts[r]; k++) {
               w += f.font.width(f.words[idx + k], f.em[idx + k]) + space;
            }

            float pen = -w / 2.0F;
            float cy = yTop - rowH[r] / 2.0F;

            for (int k = 0; k < counts[r]; k++) {
               float ww = f.font.width(f.words[idx + k], f.em[idx + k]);
               f.x[idx + k] = pen + ww / 2.0F;
               f.y[idx + k] = cy;
               pen += ww + space;
            }

            yTop -= rowH[r];
            idx += counts[r];
         }
      }
   }

   private static int tint(int style, int base, int second, int third, float seed, boolean accent, float u, double now) {
      switch (style) {
         case 1: {
            float t = u + 0.22F * (float)Math.sin(now * 0.7 + seed);
            return Colors.lerp(base, second, Easing.smooth(Easing.clamp01(t)));
         }
         case 2: {
            if (!accent) {
               return base;
            }

            float w = 0.5F + 0.5F * (float)Math.sin(u * 15.0 - now * 2.8 + seed);
            int c = Colors.lerp(second, third, Easing.smooth(w));
            float sheen = (float)Math.pow(0.5 + 0.5 * Math.sin(u * 5.0 - now * 1.9 + seed * 2.0), 10.0);
            return Colors.mixWhite(c, sheen * 0.4F);
         }
         case 3:
            float pos = (float)((now * 0.32 + seed * 0.37) % 1.0) * 1.7F - 0.35F;
            float d = (u - pos) / 0.17F;
            float band = (float)Math.exp(-d * d);
            return Colors.mixWhite(Colors.lerp(base, second, band), band * 0.35F);
         case 4:
            return Colors.hsv(u * 0.45F + (float)(now * 0.1 % 1.0) + seed * 0.13F, 0.5F, 1.0F, 255);
         case 5: {
            float t = (float)((u * 0.8 + now * 0.12 + seed * 0.1) % 1.0);
            if (t < 0.0F) {
               t++;
            }

            int c = palette(t, -10682448, -11544321, -6132737);
            return accent ? Colors.mixWhite(c, 0.25F) : c;
         }
         case 6: {
            float fl = 0.5F + 0.5F * (float)(Math.sin(now * 7.0 + u * 9.0 + seed) * 0.6 + Math.sin(now * 11.3 - u * 5.0) * 0.4);
            int c = Colors.lerp(-46574, -14003, Easing.clamp01(fl));
            return accent ? Colors.lerp(c, -3400, 0.6F) : c;
         }
         case 7: {
            float w = 0.5F + 0.5F * (float)Math.sin(u * 5.0 - now * 1.3 + seed);
            int c = Colors.lerp(-3541505, -9455617, w);
            float glint = (float)Math.pow(0.5 + 0.5 * Math.sin(now * 2.2 + u * 14.0 + seed * 3.0), 30.0);
            return Colors.mixWhite(accent ? Colors.lerp(c, -6301441, 0.5F) : c, glint * 0.8F);
         }
         case 8: {
            int sec = (int)Math.floor(now * 9.0);
            boolean flick = hash((int)(seed * 1000.0F), sec) < 0.04F;
            float buzz = 0.9F + 0.1F * (float)Math.sin(now * 60.0);
            int c = accent ? second : base;
            return Colors.brightness(c, flick ? 0.35F : buzz);
         }
         case 9: {
            float t = Easing.clamp01(u * 0.85F + 0.15F * (float)Math.sin(now * 0.4 + seed));
            int c = t < 0.5F ? Colors.lerp(-15765, -36960, t * 2.0F) : Colors.lerp(-36960, -7705601, (t - 0.5F) * 2.0F);
            return accent ? Colors.mixWhite(c, 0.3F) : c;
         }
         default:
            return base;
      }
   }

   private static int palette(float t, int a, int b, int c) {
      float x = t * 3.0F;
      if (x < 1.0F) {
         return Colors.lerp(a, b, Easing.smooth(x));
      } else {
         return x < 2.0F ? Colors.lerp(b, c, Easing.smooth(x - 1.0F)) : Colors.lerp(c, a, Easing.smooth(x - 2.0F));
      }
   }

   private static WorldDraw.Batch batchFor(SdfFont font, boolean xray, boolean sharp) {
      return (WorldDraw.Batch)BATCHES.computeIfAbsent(
         font.name() + (xray ? "#xray" : "") + (sharp ? "#sharp" : ""),
         k -> new WorldDraw.Batch(WorldPipelines.lyricsLayer(font.texture(), xray, sharp), 32768)
      );
   }

   private float viewElev(float elev) {
      float most = this.facing.is("face_you") ? 80.0F : 40.0F;
      return Math.max(-most, Math.min(most, elev));
   }

   private void followView(Lyrics3D.Floating f, Vec3d cam, float dt) {
      if (!(dt <= 0.0F)) {
         Camera camera = mc.gameRenderer.getCamera();
         float yaw = camera.getYaw();
         float elev = -camera.getPitch();
         double targetYaw = yaw + f.relYaw;
         double targetElev = Math.max(-86.0, Math.min(86.0, this.viewElev(elev) + f.relElev));
         Vec3d cur = f.anchor.subtract(cam);
         double dist = Math.max(0.5, cur.length());
         double curYaw = Math.toDegrees(Math.atan2(-cur.x, cur.z));
         double curElev = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, cur.y / dist))));
         double dYaw = MathHelper.wrapDegrees(targetYaw - curYaw);
         double dElev = targetElev - curElev;
         double off = Math.sqrt(dYaw * dYaw + dElev * dElev);
         double zone = 34.0 + this.spread.d() * 0.5;
         if (off > zone || dist > f.dist * 1.7 || dist < f.dist * 0.45 || this.followAlways.on()) {
            f.moving = true;
         }

         if (f.moving) {
            float k = 1.0F - (float)Math.exp(-dt * 1.6F * this.followSpeed.f());
            double nYaw = curYaw + dYaw * k;
            double nElev = curElev + dElev * k;
            double nDist = dist + (f.dist - dist) * k;
            f.anchor = cam.add(direction(nYaw, nElev).multiply(nDist));
            if (off < 3.0 && Math.abs(dist - f.dist) < 0.25 && !this.followAlways.on()) {
               f.moving = false;
            }
         }
      }
   }

   private void draw(double now) {
      this.draw(this.live, now);
   }

   private void draw(List<Lyrics3D.Floating> live, double now) {
      live.removeIf(f -> now > f.dieAt);
      if (!live.isEmpty()) {
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         Lyrics3D.SelfView self = this.onStage ? null : Lyrics3D.SelfView.capture(cam);
         boolean xray = this.throughWalls.on() && !this.onStage;
         boolean keep = !this.onStage && (!xray || this.early());

         for (int i = 0; i < live.size(); i++) {
            SdfFont face = ((Lyrics3D.Floating)live.get(i)).font;
            boolean seen = false;

            for (int j = 0; j < i && !seen; j++) {
               seen = ((Lyrics3D.Floating)live.get(j)).font == face;
            }

            if (!seen) {
               WorldDraw.Batch b = batchFor(face, xray, !this.glow.on());
               WorldDraw.Batch sb = this.depthStyle.is("flat")
                  ? null
                  : (WorldDraw.Batch)BATCHES.computeIfAbsent(
                     face.name() + "#fill", key -> new WorldDraw.Batch(WorldPipelines.lyricsFillLayer(face.texture()), 32768)
                  );
               this.solidVc = sb != null ? sb.begin() : null;
               VertexConsumer vc = b.begin();
               keeping = keep ? kept(face) : null;

               try {
                  for (int j = i; j < live.size(); j++) {
                     if (((Lyrics3D.Floating)live.get(j)).font == face) {
                        this.drawLine(vc, (Lyrics3D.Floating)live.get(j), now, cam, xray, self);
                     }
                  }
               } finally {
                  keeping = null;
                  this.solidVc = null;
                  squeeze = 1.0F;
                  uShift = 0.0F;
               }

               if (sb != null) {
                  sb.draw();
               }

               b.draw();
            }
         }
      }
   }

   private static Lyrics3D.Kept kept(SdfFont font) {
      if (keptUsed == KEPT.size()) {
         KEPT.add(new Lyrics3D.Kept());
      }

      Lyrics3D.Kept k = (Lyrics3D.Kept)KEPT.get(keptUsed++);
      k.font = font;
      k.n = 0;
      return k;
   }

   private void drawLine(VertexConsumer vc, Lyrics3D.Floating f, double now, Vec3d cam, boolean xray, Lyrics3D.SelfView self) {
      boolean paused = mc.isPaused();
      float fol = this.follow.f();
      int anim = this.anim();
      int style = this.style();
      int exitStyle = this.exitStyle();
      int accentFx = f.title ? 0 : this.accentFx();
      if (f.title && anim == 6) {
         anim = 1;
      }

      float age = (float)(now - f.born);
      float lp = 1.0F - (float)Math.max(0.0, Math.min(1.0, (f.dieAt - now) / leaveTime(exitStyle)));
      float leave = Easing.smooth(lp);
      double bx;
      double by;
      double bz;
      if (this.onStage) {
         bx = f.anchor.x;
         by = f.anchor.y;
         bz = f.anchor.z;
      } else if (this.followView.on()) {
         if (!paused) {
            this.followView(f, cam, Frame.delta());
         }

         bx = f.anchor.x;
         by = f.anchor.y;
         bz = f.anchor.z;
         orient(f, new Vec3d(bx - cam.x, by - cam.y, bz - cam.z));
      } else {
         bx = f.anchor.x + (cam.x - f.spawnEye.x) * fol;
         by = f.anchor.y + (cam.y - f.spawnEye.y) * fol * 0.7;
         bz = f.anchor.z + (cam.z - f.spawnEye.z) * fol;
         if (fol > 0.0F) {
            orient(f, new Vec3d(bx - cam.x, by - cam.y, bz - cam.z));
         }
      }

      if (!this.facing.is("upright")) {
         faceYou(f, new Vec3d(bx - cam.x, by - cam.y, bz - cam.z), this.facing.is("with_view"));
      }

      if (this.drift.on()) {
         float sway = (float)Math.sin(age * 0.35F + f.seed) * 0.06F;
         by += Math.max(0.0F, age) * 0.045F;
         bx += f.right.x * sway;
         bz += f.right.z * sway;
      }

      if (self != null) {
         Vector3f clear = self.clearance(f, bx - cam.x, by - cam.y, bz - cam.z);
         bx += clear.x;
         by += clear.y;
         bz += clear.z;
      } else {
         f.selfX = f.selfY = 0.0;
      }

      boolean blocks = this.stayVisible.on() && !xray && !this.onStage;
      boolean players = this.behindPlayers.on() && !xray && !this.onStage;
      if (!blocks && !players) {
         f.pull = f.pullTarget = 1.0F;
      } else {
         if (now >= f.nextCheck) {
            float q = blocks ? this.sight(f, bx, by, bz, cam) : 1.0F;
            float back = players ? this.behindPlayers(f, bx, by, bz, cam) : 0.0F;
            f.behind = back > q;
            f.pullTarget = Math.max(q, back);
            f.nextCheck = now + (players ? 0.05 : 0.09) + f.seed % 1.0F * 0.04;
            if (f.pull < 0.0F) {
               f.pull = f.pullTarget;
            }
         }

         float rate = !f.behind && !(f.pullTarget < f.pull) ? 3.0F : 16.0F;
         f.pull = f.pull + (f.pullTarget - f.pull) * (1.0F - (float)Math.exp(-Frame.delta() * rate));
      }

      float pull = f.pull;
      double rx = (bx - cam.x) * pull;
      double ry = (by - cam.y) * pull;
      double rz = (bz - cam.z) * pull;
      float near = (float)Math.min(1.0, Math.sqrt(rx * rx + ry * ry + rz * rz) / 1.2);
      float lineIn = Easing.outCubic(Math.min(1.0F, Math.max(0.0F, age) / 0.4F));
      float lineW = Math.max(1.0E-4F, f.xMax - f.xMin);
      float cap = f.font.cap();
      Vector3f R = f.right;
      Vector3f U = f.up;
      Vector3f N = f.normal;
      if (exitStyle == 7 && lp > 0.8F && !f.burst) {
         f.burst = true;
         if (!paused) {
            float mx = (f.xMin + f.xMax) * 0.5F * pull;
            float my = (f.yMin + f.yMax) * 0.5F * pull;
            this.burst(
               cam.x + rx + R.x * mx + U.x * my,
               cam.y + ry + R.y * mx + U.y * my,
               cam.z + rz + R.z * mx + U.z * my,
               f.em[0] * pull,
               f.color,
               f.color2
            );
         }
      }

      if ((exitStyle == 3 || exitStyle == 10) && f.dusted == null) {
         f.dusted = new boolean[f.words.length][];
      }

      int order = anim != 0 && anim != 5 && anim != 6 ? (this.letterOrder.is("from_start") ? 1 : (this.letterOrder.is("from_end") ? 2 : 0)) : 0;
      int letters = 0;

      for (String w : f.words) {
         letters += w.length();
      }

      float lineStep = Math.min(0.06F, 1.3F / Math.max(1, letters));
      int letterBase = 0;

      for (int i = 0; i < f.words.length; i++) {
         double since = now - (order != 0 ? f.start[0] : f.start[i]);
         int wordBase = letterBase;
         letterBase += f.words[i].length();
         if ((!(since <= 0.0) || anim == 6) && (anim != 6 || !(age <= 0.0F))) {
            String word = f.words[i];
            int n = word.length();
            float em = f.em[i];
            boolean accent = accentFx != 0 && f.accent[i];
            if ((exitStyle == 3 || exitStyle == 10) && f.dusted[i] == null) {
               f.dusted[i] = new boolean[n];
            }

            double gap = i + 1 < f.words.length ? f.start[i + 1] - f.start[i] : 0.45;

            float step = switch (anim) {
               case 0 -> 0.0F;
               case 5, 6 -> (float)Math.max(0.012, Math.min(0.09, gap / Math.max(1, n)));
               default -> Math.min(0.035F, 0.24F / Math.max(1, n));
            };
            if (!f.sparked[i] && since > 0.0) {
               f.sparked[i] = true;
               if (this.sparkles.on() && !paused && since < 0.5) {
                  float sx = f.x[i] * pull;
                  float sy = f.y[i] * pull;
                  float u = (f.x[i] - f.xMin) / lineW;
                  int sc = tint(style, f.color, f.color2, f.color3, f.seed, f.accent[i], u, now);
                  double wx = cam.x + rx + R.x * sx + U.x * sy;
                  double wy = cam.y + ry + R.y * sx + U.y * sy;
                  double wz = cam.z + rz + R.z * sx + U.z * sy;
                  this.sparkle(wx, wy, wz, em * pull, sc);
                  if (accent && accentFx == 5) {
                     this.sparkle(wx, wy, wz, em * pull, sc);
                     this.sparkle(wx, wy, wz, em * pull, sc);
                  }
               }
            }

            float pen = -f.font.width(word, 1.0F) / 2.0F;
            char prev = 0;

            for (int k = 0; k < n; k++) {
               char ch = word.charAt(k);
               if (prev != 0) {
                  pen += f.font.kern(prev, ch);
               }

               SdfFont.Glyph g = f.font.glyph(ch);
               prev = ch;
               if (!g.visible()) {
                  pen += g.adv();
               } else {
                  float mid = pen + g.adv() * 0.5F;
                  float gx0 = pen + g.pl() - mid;
                  float gx1 = gx0 + g.pw();
                  float gy1 = g.pt() - cap / 2.0F;
                  float gy0 = gy1 - g.ph();
                  pen += g.adv();
                  float t = order == 0 ? (float)(since - k * step) : (float)(since - (order == 1 ? wordBase + k : letters - 1 - (wordBase + k)) * lineStep);
                  float oy = 0.0F;
                  float scale = 1.0F;
                  float rot = 0.0F;
                  float spin = 0.0F;
                  float zoom = 0.0F;
                  float animWhite = 0.0F;
                  float animHalo = 0.0F;
                  char scrambleChar = 0;
                  boolean lit = t > 0.0F;
                  float a;
                  switch (anim) {
                     case 0:
                        a = Easing.outCubic(Math.min(1.0F, Math.max(0.0F, t) / 0.35F));
                        oy = -(1.0F - a) * 0.35F;
                        scale = 0.8F + 0.2F * a;
                        break;
                     case 1:
                     case 4:
                     default: {
                        float p = Easing.clamp01(t / 0.45F);
                        a = Easing.clamp01(p * 2.5F);
                        oy = -(1.0F - Easing.outBack(p)) * 0.75F;
                        scale = 0.9F + 0.1F * Easing.outCubic(p);
                        break;
                     }
                     case 2: {
                        float p = Easing.clamp01(t / 0.4F);
                        a = Easing.clamp01(p * 3.0F);
                        scale = Math.max(0.0F, Easing.outBack(p));
                        break;
                     }
                     case 3: {
                        float p = Easing.clamp01(t / 0.6F);
                        a = Easing.clamp01(p * 4.0F);
                        oy = (1.0F - bounce(p)) * 1.2F;
                        rot = (1.0F - p) * (1.0F - p) * 0.5F * ((k & 1) == 0 ? 1.0F : -1.0F);
                        break;
                     }
                     case 5:
                        a = lit ? 1.0F : 0.0F;
                        scale = 1.0F + 0.25F * Math.max(0.0F, 1.0F - Math.max(0.0F, t) / 0.12F);
                        break;
                     case 6:
                        float on = Easing.smooth(Easing.clamp01(t / 0.22F));
                        float hop = lit ? (float)Math.sin(Math.PI * Easing.clamp01(t / 0.5F)) : 0.0F;
                        a = lineIn * (0.34F + 0.65999997F * on);
                        oy = -(1.0F - lineIn) * 0.3F + 0.1F * hop;
                        scale = 1.0F + 0.08F * hop;
                        break;
                     case 7: {
                        float p = Easing.clamp01(t / 0.75F);
                        a = Easing.clamp01(p * 3.0F);
                        spin = (1.0F - Easing.outCubic(p)) * (float) Math.PI * 4.0F;
                        oy = -(1.0F - Easing.outCubic(p)) * 0.25F;
                        break;
                     }
                     case 8: {
                        float p = Easing.clamp01(t / 0.55F);
                        float e = Easing.outCubic(p);
                        a = Easing.clamp01(p * 2.2F);
                        zoom = (1.0F - e) * 7.0F;
                        scale = 1.0F + (1.0F - e) * 1.4F;
                        rot = (1.0F - e) * 0.6F * ((k & 1) == 0 ? 1.0F : -1.0F);
                        break;
                     }
                     case 9:
                        a = Easing.clamp01(t / 0.12F);
                        float settleAt = 0.5F;
                        if (t < settleAt) {
                           int q = (int)Math.floor((now + k * 0.013) * 22.0);
                           scrambleChar = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#$%&@*+?"
                              .charAt((int)(hash(i * 131 + k * 17 + (int)(f.seed * 97.0F), q) * "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#$%&@*+?".length()));
                           animWhite = 0.15F;
                        } else {
                           animWhite = 0.8F * Math.max(0.0F, 1.0F - (t - settleAt) / 0.3F);
                           scale = 1.0F + 0.12F * Math.max(0.0F, 1.0F - (t - settleAt) / 0.2F);
                        }
                        break;
                     case 10: {
                        float p = Easing.clamp01(t / 0.65F);
                        a = Easing.smooth(p);
                        scale = 1.4F - 0.4F * Easing.outCubic(p);
                        animWhite = (1.0F - p) * 0.9F;
                        animHalo = (1.0F - p) * 0.7F;
                     }
                  }

                  if (!(a <= 0.003F) && !(scale <= 0.001F)) {
                     float lineX = f.x[i] + mid * em;
                     if (anim == 4) {
                        oy += 0.09F * a * (float)Math.sin(now * 2.4 - lineX / em * 0.9 + f.seed);
                     }

                     float u = (lineX - f.xMin) / lineW;
                     float ax = 0.0F;
                     float white = animWhite;
                     float halo = animHalo;
                     boolean rainbow = false;
                     if (accent) {
                        float lu = (k + 0.5F) / n;
                        switch (accentFx) {
                           case 1:
                              halo = 0.3F + 0.12F * (float)Math.sin(now * 3.0 + i + f.seed);
                              break;
                           case 2:
                              float beat = (float)Math.pow(0.5 + 0.5 * Math.sin(now * 6.0 + f.seed * 3.0 + i), 4.0);
                              scale *= 1.0F + 0.14F * beat;
                              white += 0.25F * beat;
                              break;
                           case 3:
                              oy += 0.16F * (float)Math.sin(now * 5.5 - k * 0.75 + f.seed + i);
                              break;
                           case 4:
                              int q = (int)(now * 30.0);
                              int h = i * 53 + k * 7 + (int)(f.seed * 100.0F);
                              ax += (hash(h, q) - 0.5F) * 0.12F;
                              oy += (hash(h + 17, q) - 0.5F) * 0.12F;
                              rot += (hash(h + 29, q) - 0.5F) * 0.14F;
                              break;
                           case 5:
                              if (lit) {
                                 float pk = Easing.clamp01(t / 0.5F);
                                 scale *= 1.0F + 0.45F * (float)Math.sin(Math.PI * pk) * (1.0F - 0.4F * pk);
                                 white += 0.6F * (1.0F - pk);
                              }
                              break;
                           case 6:
                              float sweep = (float)((now * 0.55 + f.seed * 0.17 + i * 0.21) % 1.8) - 0.4F;
                              float d = (lu - sweep) / 0.22F;
                              white += 0.85F * (float)Math.exp(-d * d);
                              break;
                           case 7:
                              rainbow = true;
                        }
                     }

                     this.dustNow = false;
                     this.exitLetter(exitStyle, f, i, k, u, lineX, em, leave, lp, now);
                     float alpha = a * near * this.opacity.f() * this.ex[5];
                     float ox = this.ex[0] + ax;
                     float oz = this.ex[2];
                     oy += this.ex[1];
                     scale *= this.ex[3];
                     rot += this.ex[4];
                     white += this.ex[6];
                     if (!(alpha <= 0.003F) && !(scale <= 0.001F)) {
                        float half = g.pw() * 0.5F * em / lineW;
                        float uMid = u + (gx0 + gx1) * 0.5F * em / lineW;
                        int cl;
                        int cr;
                        if (rainbow) {
                           float hue = (float)(now * 0.35 % 1.0) + f.seed * 0.13F + i * 0.17F;
                           cl = Colors.hsv(hue + (uMid - half) * 1.6F, 0.55F, 1.0F, 255);
                           cr = Colors.hsv(hue + (uMid + half) * 1.6F, 0.55F, 1.0F, 255);
                        } else {
                           cl = tint(style, f.color, f.color2, f.color3, f.seed, f.accent[i], uMid - half, now);
                           cr = tint(style, f.color, f.color2, f.color3, f.seed, f.accent[i], uMid + half, now);
                        }

                        if (lit) {
                           float settle = Easing.smooth(Math.min(1.0F, t / 0.9F));
                           cl = Colors.lerp(-1, cl, settle);
                           cr = Colors.lerp(-1, cr, settle);
                        }

                        if (this.ex[7] > 0.004F) {
                           float b = this.ex[7];
                           int hot = -34273;
                           int ash = -15069688;
                           int to = b < 0.5F ? hot : Colors.lerp(hot, ash, (b - 0.5F) * 2.0F);
                           float m = Math.min(1.0F, b * 2.0F);
                           cl = Colors.lerp(cl, to, m);
                           cr = Colors.lerp(cr, to, m);
                        }

                        if (white > 0.004F) {
                           float w = Math.min(1.0F, white);
                           cl = Colors.mixWhite(cl, w);
                           cr = Colors.mixWhite(cr, w);
                        }

                        int bl = Colors.fade(cl, alpha);
                        int br = Colors.fade(cr, alpha);
                        int tl = Colors.fade(Colors.mixWhite(cl, 0.22F), alpha);
                        int tr = Colors.fade(Colors.mixWhite(cr, 0.22F), alpha);
                        float s = em * scale * pull;
                        float cx = (f.x[i] + (mid + ox) * em) * pull;
                        float cy = (f.y[i] + oy * em) * pull;
                        float cz = (oz + zoom) * em * pull;
                        SdfFont.Glyph dg = g;
                        float dx0 = gx0;
                        float dx1 = gx1;
                        float dy0 = gy0;
                        float dy1 = gy1;
                        if (scrambleChar != 0) {
                           SdfFont.Glyph sg = f.font.glyph(scrambleChar);
                           if (sg.visible()) {
                              dg = sg;
                              dx0 = sg.pl() - sg.adv() * 0.5F;
                              dx1 = dx0 + sg.pw();
                              dy1 = sg.pt() - cap / 2.0F;
                              dy0 = dy1 - sg.ph();
                           }
                        }

                        float turnX = (float)Math.cos(spin);
                        if (turnX < 0.0F) {
                           cl = Colors.brightness(cl, 0.7F);
                           cr = Colors.brightness(cr, 0.7F);
                           bl = Colors.fade(cl, alpha);
                           br = Colors.fade(cr, alpha);
                           tl = Colors.fade(Colors.mixWhite(cl, 0.22F), alpha);
                           tr = Colors.fade(Colors.mixWhite(cr, 0.22F), alpha);
                        }

                        squeeze = Math.max(0.04F, Math.abs(turnX));
                        float px = (float)rx + R.x * cx + U.x * cy + N.x * cz;
                        float py = (float)ry + R.y * cx + U.y * cy + N.y * cz;
                        float pz = (float)rz + R.z * cx + U.z * cy + N.z * cz;
                        if (halo > 0.004F) {
                           int hc = Colors.fade(Colors.mixWhite(cl, 0.3F), alpha * halo);
                           Lyrics3D.Kept was = keeping;
                           keeping = null;
                           letter(vc, px, py, pz, R, U, dg, dx0, dx1, dy0, dy1, s * 1.45F, rot, hc, hc, hc, hc);
                           keeping = was;
                        }

                        if (this.solidVc != null) {
                           this.solid(f, px, py, pz, R, U, N, dg, dx0, dx1, dy0, dy1, s, rot, Colors.lerp(cl, cr, 0.5F), alpha, em * pull);
                        }

                        letter(vc, px, py, pz, R, U, dg, dx0, dx1, dy0, dy1, s, rot, bl, tl, tr, br);
                        if (this.reflection.on() && !f.title) {
                           float base = (f.yMin - 0.12F * em) * pull;
                           float my = 2.0F * base - cy;
                           float qx = (float)rx + R.x * cx + U.x * my + N.x * cz;
                           float qy = (float)ry + R.y * cx + U.y * my + N.y * cz;
                           float qz = (float)rz + R.z * cx + U.z * my + N.z * cz;
                           int near0 = Colors.fade(cl, alpha * 0.3F);
                           int near1 = Colors.fade(cr, alpha * 0.3F);
                           int far0 = Colors.fade(cl, alpha * 0.03F);
                           int far1 = Colors.fade(cr, alpha * 0.03F);
                           Lyrics3D.Kept was = keeping;
                           keeping = null;
                           letter(vc, qx, qy, qz, R, U, dg, dx0, dx1, -dy0, -dy1, s, -rot, near0, far0, far1, near1);
                           keeping = was;
                        }

                        squeeze = 1.0F;
                        if (this.dustNow && this.sparkles.on() && !paused) {
                           this.dust(cam.x + px, cam.y + py, cam.z + pz, em * pull, Colors.lerp(cl, cr, 0.5F));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void solid(
      Lyrics3D.Floating f,
      float px,
      float py,
      float pz,
      Vector3f R,
      Vector3f U,
      Vector3f N,
      SdfFont.Glyph g,
      float gx0,
      float gx1,
      float gy0,
      float gy1,
      float s,
      float rot,
      int c,
      float alpha,
      float emPull
   ) {
      Lyrics3D.Kept was = keeping;
      keeping = null;
      uShift = 2.0F;

      try {
         float dx = 0.7F;
         float dy = -0.7F;
         switch ((String)this.depthDirection.get()) {
            case "down":
               dx = 0.0F;
               dy = -1.0F;
               break;
            case "down_left":
               dx = -0.7F;
               dy = -0.7F;
               break;
            case "back":
               dx = 0.0F;
               dy = 0.0F;
         }

         boolean own = this.customSideColor.on();
         int side = own ? this.sideColor.color(0.5F) : c;
         if (!this.depthStyle.is("shadow")) {
            float total = emPull * this.depth.f();
            int layers = Math.max(4, Math.min(14, Math.round(this.depth.f() * 36.0F)));
            float sideK = 0.55F;

            for (int l = layers; l >= 1; l--) {
               float o = total * l / layers;
               float k = (float)l / layers;
               int dc = own ? Colors.lerp(side, -16316402, 0.1F + 0.35F * k) : Colors.lerp(c, -16316402, 0.45F + 0.4F * k);
               int col = Colors.fade(dc, alpha);
               float ox = (R.x * dx + U.x * dy) * o * sideK;
               float oy = (R.y * dx + U.y * dy) * o * sideK;
               float oz = (R.z * dx + U.z * dy) * o * sideK;
               letter(this.solidVc, px - N.x * o + ox, py - N.y * o + oy, pz - N.z * o + oz, R, U, g, gx0, gx1, gy0, gy1, s, rot, col, col, col, col);
            }

            return;
         }

         int shadow = own ? side : -16447990;
         boolean straight = dx == 0.0F && dy == 0.0F;
         float ox = straight ? 0.7F : dx;
         float oy = straight ? -0.85F : dy * 1.2F;

         for (int j = 0; j < 3; j++) {
            float o = emPull * (0.06F + j * 0.02F);
            float sx = px + R.x * o * ox + U.x * o * oy - N.x * emPull * 0.05F;
            float sy = py + R.y * o * ox + U.y * o * oy - N.y * emPull * 0.05F;
            float sz = pz + R.z * o * ox + U.z * o * oy - N.z * emPull * 0.05F;
            int sc = Colors.fade(shadow, alpha * ((own ? 0.6F : 0.32F) - j * 0.08F));
            letter(this.solidVc, sx, sy, sz, R, U, g, gx0, gx1, gy0, gy1, s * (1.0F + j * 0.03F), rot, sc, sc, sc, sc);
         }
      } finally {
         uShift = 0.0F;
         keeping = was;
      }
   }

   private static void letter(
      VertexConsumer vc,
      float px,
      float py,
      float pz,
      Vector3f R,
      Vector3f U,
      SdfFont.Glyph g,
      float gx0,
      float gx1,
      float gy0,
      float gy1,
      float s,
      float rot,
      int bl,
      int tl,
      int tr,
      int br
   ) {
      gx0 *= squeeze;
      gx1 *= squeeze;
      float cos = (float)Math.cos(rot) * s;
      float sin = (float)Math.sin(rot) * s;
      corner(vc, px, py, pz, R, U, gx0 * cos - gy0 * sin, gx0 * sin + gy0 * cos, g.u0(), g.v1(), bl);
      corner(vc, px, py, pz, R, U, gx0 * cos - gy1 * sin, gx0 * sin + gy1 * cos, g.u0(), g.v0(), tl);
      corner(vc, px, py, pz, R, U, gx1 * cos - gy1 * sin, gx1 * sin + gy1 * cos, g.u1(), g.v0(), tr);
      corner(vc, px, py, pz, R, U, gx1 * cos - gy0 * sin, gx1 * sin + gy0 * cos, g.u1(), g.v1(), br);
   }

   private void exitLetter(int exitStyle, Lyrics3D.Floating f, int i, int k, float u, float lineX, float em, float leave, float lp, double now) {
      float[] e = this.ex;
      e[0] = 0.0F;
      e[1] = 0.0F;
      e[2] = 0.0F;
      e[3] = 1.0F;
      e[4] = 0.0F;
      e[5] = 1.0F;
      e[6] = 0.0F;
      e[7] = 0.0F;
      if (!(lp <= 0.0F)) {
         int h = i * 977 + k * 31 + (int)(f.seed * 1000.0F);
         float r1 = hash(h, 1);
         float r2 = hash(h, 2);
         float r3 = hash(h, 3);
         switch (exitStyle) {
            case 1:
               e[3] = 1.0F - leave * 0.08F;
               e[5] = 1.0F - lp;
               break;
            case 2: {
               float lk = Easing.clamp01(leave * 1.7F - u * 0.7F);
               e[1] = lk * lk * 1.3F;
               e[4] = lk * 0.25F * f.scatterX[i];
               e[5] = 1.0F - lk;
               break;
            }
            case 3: {
               float lk = Easing.clamp01((lp - r1 * 0.55F) / 0.45F);
               float sm = Easing.smooth(lk);
               e[0] = (r2 - 0.5F) * lk * 0.7F;
               e[1] = lk * (0.35F + r3 * 0.4F);
               e[3] = 1.0F - 0.45F * sm;
               e[5] = 1.0F - sm;
               e[6] = 0.6F * (float)Math.sin(Math.PI * Math.min(1.0F, lk * 2.0F));
               if (lk > 0.15F && f.dusted != null && f.dusted[i] != null && k < f.dusted[i].length && !f.dusted[i][k]) {
                  f.dusted[i][k] = true;
                  this.dustNow = true;
               }
               break;
            }
            case 4: {
               float lk = Easing.clamp01(lp * 1.8F - u * 0.8F);
               float g = lk * lk;
               e[0] = g * (5.0F + r1 * 5.0F);
               e[1] = g * (1.2F + r2 * 2.2F) - (float)Math.sin(Math.PI * Math.min(1.0F, lk * 2.5F)) * 0.15F;
               e[2] = g * (r3 - 0.5F) * 4.0F;
               e[4] = g * (2.0F + r1 * 4.0F) * (r2 < 0.5F ? -1.0F : 1.0F);
               e[3] = 1.0F - 0.25F * lk;
               e[5] = 1.0F - Easing.smooth(Easing.clamp01(lk * 1.4F - 0.3F));
               break;
            }
            case 5: {
               float lk = Easing.clamp01((lp - r1 * 0.4F) / 0.6F);
               e[0] = (r2 - 0.5F) * lk * 1.4F;
               e[1] = -lk * lk * 5.0F + (float)Math.sin(Math.PI * Math.min(1.0F, lk * 4.0F)) * 0.12F;
               e[2] = (r3 - 0.5F) * lk * 1.5F;
               e[4] = lk * lk * (r3 - 0.5F) * 6.0F;
               e[5] = 1.0F - Easing.smooth(Easing.clamp01((lk - 0.5F) / 0.5F));
               break;
            }
            case 6: {
               float lk = Easing.clamp01((lp - (1.0F - u) * 0.85F) / 0.1F);
               e[3] = 1.0F - 0.5F * lk;
               e[5] = 1.0F - lk;
               e[6] = 3.2F * lk * (1.0F - lk);
               break;
            }
            case 7: {
               float mx = (f.xMin + f.xMax) * 0.5F;
               float my = (f.yMin + f.yMax) * 0.5F;
               float dx = (lineX - mx) / em;
               float dy = (f.y[i] - my) / em;
               float g = lp < 0.25F ? -0.12F * (float)Math.sin(Math.PI * lp / 0.25) : (float)Math.pow((lp - 0.25F) / 0.75F, 2.2);
               float gp = Math.max(0.0F, g);
               e[0] = -dx * g;
               e[1] = -dy * g;
               e[3] = 1.0F - 0.85F * gp;
               e[4] = gp * (r1 - 0.5F) * 3.0F;
               e[5] = 1.0F - Easing.smooth(Easing.clamp01((lp - 0.7F) / 0.3F));
               e[6] = gp * 0.6F;
               break;
            }
            case 8:
               int q = (int)(now * 24.0);
               if (hash(h + 5, q) < 0.35F + 0.3F * lp) {
                  e[0] = (hash(h + 7, q) - 0.5F) * lp * 1.6F;
                  e[1] = (hash(h + 11, q) - 0.5F) * lp * 0.6F;
               }

               if (hash(i * 7 + 3, q / 2) < lp * 0.5F) {
                  e[0] += (hash(i * 7 + 5, q / 2) - 0.5F) * 1.2F * lp;
               }

               boolean off = hash(h + 13, q) < lp * 0.85F;
               e[5] = off ? 0.0F : 1.0F - Easing.smooth(Easing.clamp01((lp - 0.75F) / 0.25F));
               e[6] = hash(h + 17, q) < 0.25F * lp ? 0.9F : 0.0F;
               e[3] = hash(h + 19, q) < 0.15F ? 1.0F + 0.25F * lp : 1.0F;
               break;
            case 9: {
               float lk = Easing.clamp01(lp * 1.35F - u * 0.35F);
               float g = lk * lk;
               e[2] = -g * 16.0F;
               e[1] = g * 1.2F;
               e[5] = 1.0F - Easing.smooth(lk);
               break;
            }
            case 10: {
               float lk = Easing.clamp01(lp * 1.6F - u * 0.6F);
               e[7] = lk;
               e[1] = lk * lk * (0.3F + r2 * 0.3F);
               e[4] = lk * (r1 - 0.5F) * 0.5F;
               e[3] = 1.0F - 0.2F * lk;
               e[5] = 1.0F - Easing.smooth(Easing.clamp01((lk - 0.6F) / 0.4F));
               if (lk > 0.35F && f.dusted != null && f.dusted[i] != null && k < f.dusted[i].length && !f.dusted[i][k]) {
                  f.dusted[i][k] = true;
                  this.dustNow = true;
               }
               break;
            }
            case 11: {
               float lk = Easing.clamp01((lp - r1 * 0.5F) / 0.5F);
               e[1] = -lk * lk * 7.0F;
               e[0] = (r2 - 0.5F) * lk * 0.4F;
               e[4] = lk * (r3 - 0.5F) * 1.6F;
               e[3] = 1.0F - 0.15F * lk;
               e[5] = 1.0F - Easing.smooth(Easing.clamp01((lk - 0.45F) / 0.55F));
               break;
            }
            case 12: {
               float mx = (f.xMin + f.xMax) * 0.5F;
               float my = (f.yMin + f.yMax) * 0.5F;
               float dx = (lineX - mx) / em;
               float dy = (f.y[i] - my) / em;
               float ang = lp * lp * 7.0F;
               float shrink = 1.0F - Easing.smooth(lp) * 0.9F;
               float cs = (float)Math.cos(ang);
               float sn = (float)Math.sin(ang);
               float nx = (dx * cs - dy * sn) * shrink;
               float ny = (dx * sn + dy * cs) * shrink;
               e[0] = nx - dx;
               e[1] = ny - dy;
               e[2] = lp * lp * 2.0F;
               e[4] = ang;
               e[3] = 1.0F - 0.5F * lp;
               e[5] = 1.0F - Easing.smooth(Easing.clamp01((lp - 0.55F) / 0.45F));
               e[6] = lp * 0.4F;
               break;
            }
            default:
               e[0] = f.scatterX[i] * leave * 1.6F;
               e[1] = (f.scatterY[i] + 0.8F) * leave;
               e[2] = f.scatterZ[i] * leave * 2.0F;
               e[3] = 1.0F + leave * 0.15F;
               e[5] = 1.0F - lp;
         }
      }
   }

   private static float hash(int a, int b) {
      int h = a * 668265261 ^ b * 374761393;
      h ^= h >>> 15;
      h *= -2048144789;
      h ^= h >>> 13;
      h *= -1028477387;
      h ^= h >>> 16;
      return (h >>> 8) / 1.6777216E7F;
   }

   private float behindPlayers(Lyrics3D.Floating f, double bx, double by, double bz, Vec3d cam) {
      if (mc.world != null && mc.options != null) {
         double cx = bx - cam.x;
         double cy = by - cam.y;
         double cz = bz - cam.z;
         double dc = Math.sqrt(cx * cx + cy * cy + cz * cz);
         if (dc < 0.5) {
            return 0.0F;
         }

         Vector3f R = f.right;
         Vector3f U = f.up;
         Vector3f N = f.normal;
         double nc = N.x * cx + N.y * cy + N.z * cz;
         double depth = (f.xMax - f.xMin) * 0.5 * Math.abs(Math.sin(f.turn)) + 0.15;
         boolean firstPerson = mc.options.getPerspective().isFirstPerson();
         float need = 0.0F;

         for (PlayerEntity p : mc.world.getPlayers()) {
            if ((p != mc.player || !firstPerson && mc.getCameraEntity() != p) && !p.isSpectator() && !p.isInvisible()) {
               Box b = p.getBoundingBox();
               double px = (b.minX + b.maxX) * 0.5 - cam.x;
               double py = (b.minY + b.maxY) * 0.5 - cam.y;
               double pz = (b.minZ + b.maxZ) * 0.5 - cam.z;
               double dp = Math.sqrt(px * px + py * py + pz * pz);
               if (!(dp < 0.3) && !(dp > 48.0)) {
                  double nd = (N.x * px + N.y * py + N.z * pz) / dp;
                  if (!(Math.abs(nd) < 0.001)) {
                     double t = nc / nd;
                     if (!(t <= 0.0)) {
                        double qx = px / dp * t - cx;
                        double qy = py / dp * t - cy;
                        double qz = pz / dp * t - cz;
                        double lx = R.x * qx + R.y * qy + R.z * qz;
                        double ly = U.x * qx + U.y * qy + U.z * qz;
                        double k = t / dp;
                        double hw = ((b.maxX - b.minX) * 0.5 + 0.35) * k;
                        double hh = ((b.maxY - b.minY) * 0.5 + 0.45) * k;
                        if (!(lx < f.xMin - hw) && !(lx > f.xMax + hw) && !(ly < f.yMin - hh) && !(ly > f.yMax + hh)) {
                           double far = dp + (b.maxX - b.minX) * 0.5 + 0.5;
                           need = Math.max(need, (float)(far / Math.max(0.5, dc - depth)));
                        }
                     }
                  }
               }
            }
         }

         return need;
      } else {
         return 0.0F;
      }
   }

   private static void corner(VertexConsumer vc, float x, float y, float z, Vector3f right, Vector3f up, float lx, float ly, float u, float v, int color) {
      float wx = x + right.x * lx + up.x * ly;
      float wy = y + right.y * lx + up.y * ly;
      float wz = z + right.z * lx + up.z * ly;
      vc.vertex(wx, wy, wz).texture(u + uShift, v).color(color);
      if (keeping != null) {
         keeping.add(wx, wy, wz, u, v, color);
      }
   }

   private static float bounce(float t) {
      float n = 7.5625F;
      float d = 2.75F;
      if (t < 1.0F / d) {
         return n * t * t;
      } else if (t < 2.0F / d) {
         float var5;
         return n * (var5 = t - 1.5F / d) * var5 + 0.75F;
      } else {
         float var3;
         float var4;
         return t < 2.5F / d ? n * (var3 = t - 2.25F / d) * var3 + 0.9375F : n * (var4 = t - 2.625F / d) * var4 + 0.984375F;
      }
   }

   private void sparkle(double x, double y, double z, float em, int color) {
      for (int k = 0; k < 2; k++) {
         Fx.spawn()
            .at(x + (this.random.nextFloat() - 0.5F) * em, y + (this.random.nextFloat() - 0.3F) * em * 0.6F, z + (this.random.nextFloat() - 0.5F) * em)
            .vel((this.random.nextFloat() - 0.5F) * 0.1F, 0.12F + this.random.nextFloat() * 0.12F, (this.random.nextFloat() - 0.5F) * 0.1F)
            .sprite(Sprite.GLOW)
            .size(0.06F * em / 0.56F, 0.0F)
            .life(0.6F + this.random.nextFloat() * 0.5F)
            .color(Colors.fade(Colors.mixWhite(color, 0.4F), 0.85F))
            .fade(0.0F, 1.0F)
            .drag(1.0F);
      }
   }

   private void dust(double x, double y, double z, float em, int color) {
      for (int k = 0; k < 3; k++) {
         Fx.spawn()
            .at(
               x + (this.random.nextFloat() - 0.5F) * em * 0.5F,
               y + (this.random.nextFloat() - 0.5F) * em * 0.5F,
               z + (this.random.nextFloat() - 0.5F) * em * 0.5F
            )
            .vel((this.random.nextFloat() - 0.5F) * 0.5F, 0.15F + this.random.nextFloat() * 0.35F, (this.random.nextFloat() - 0.5F) * 0.5F)
            .sprite(k == 0 ? Sprite.GLOW : Sprite.DOT)
            .size(0.05F * em / 0.56F, 0.0F)
            .life(0.7F + this.random.nextFloat() * 0.7F)
            .color(Colors.fade(Colors.mixWhite(color, 0.35F), 0.9F))
            .fade(0.0F, 1.0F)
            .drag(0.94F);
      }
   }

   private void burst(double x, double y, double z, float em, int color, int color2) {
      for (int k = 0; k < 16; k++) {
         double a = k / 16.0 * Math.PI * 2.0 + this.random.nextFloat() * 0.3;
         float sp = 1.2F + this.random.nextFloat() * 1.4F;
         Fx.spawn()
            .at(x, y, z)
            .vel(Math.cos(a) * sp, Math.sin(a) * sp * 0.8 + 0.2, (this.random.nextFloat() - 0.5F) * sp * 0.6F)
            .sprite(Sprite.GLOW)
            .size(0.07F * em / 0.56F, 0.0F)
            .life(0.45F + this.random.nextFloat() * 0.35F)
            .color(Colors.fade(Colors.mixWhite((k & 1) == 0 ? color : color2, 0.4F), 0.95F))
            .fade(0.0F, 1.0F)
            .drag(0.86F);
      }

      Fx.spawn()
         .at(x, y, z)
         .sprite(Sprite.RING)
         .size(0.05F * em / 0.56F, 0.9F * em / 0.56F)
         .life(0.35F)
         .color(Colors.fade(Colors.mixWhite(color, 0.6F), 0.8F))
         .fade(0.0F, 1.0F);
   }

   @Override
   public Play preview() {
      return new Play() {
         @Override
         public void start(Stage s) {
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.hero().visible = false;
            s.hero().at(0.0, -40.0, 0.0);
            s.focus(-0.1, 1.85, 0.1, 5.2F);
            Lyrics3D.Demo d = Lyrics3D.this.demo.get();
            d.lines.clear();
            d.start = -1.0;
            d.spawned = 0;
         }

         @Override
         public void tick(Stage s, int t) {
         }

         @Override
         public void frame(Stage s, float partial) {
            Lyrics3D.this.stageFrame();
         }

         @Override
         public void overlay(Stage s, DrawContext ctx, float x, float y, float w, float h) {
            if (!s.gallery()) {
               Ui.text(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, Lyrics3D.this.nowPlayingText(), 5.2F, w - 8.0F), x + 4.0F, y + h - 3.0F, 5.2F, -4671796);
            }
         }
      };
   }

   private void stageFrame() {
      Lyrics3D.Demo d = this.demo.get();
      double now = Scene.now();
      if (d.start < 0.0 || now < d.start) {
         d.start = now;
      }

      double t = now - d.start;
      String[] texts = new String[]{Lang.get("wifi.lyrics.demo1"), Lang.get("wifi.lyrics.demo2"), Lang.get("wifi.lyrics.demo3")};
      if (d.spawned < texts.length && t >= 0.25 + d.spawned * 1.1) {
         this.demoLine(d, d.spawned, texts[d.spawned], d.start + 0.25 + d.spawned * 1.1);
         d.spawned++;
      }

      double cycle = 0.25 + (texts.length - 1) * 1.1 + 3.2 + leaveTime(this.exitStyle()) + 0.5;
      if (t > cycle) {
         d.lines.clear();
         d.start = now;
         d.spawned = 0;
      }

      this.onStage = true;

      try {
         this.draw(d.lines, now);
      } finally {
         this.onStage = false;
      }
   }

   private void demoLine(Lyrics3D.Demo d, int k, String text, double born) {
      String[] words = text.trim().split("\\s+");
      Lyrics3D.Floating f = new Lyrics3D.Floating();
      f.font = this.faceFor(text);
      f.words = words;
      double[] spot = DEMO_SPOTS[k % DEMO_SPOTS.length];
      Vec3d cam = WorldDraw.camera();
      f.anchor = new Vec3d(0.5 + spot[0], 3200.0 + spot[1], 0.5 + spot[2]);
      Vec3d to = f.anchor.subtract(cam);
      f.dist = Math.max(1.0, to.length());
      f.dir = to.multiply(1.0 / f.dist);
      f.spawnEye = cam;
      f.turn = this.tilt.on() ? (float)Math.toRadians((k == 1 ? -1 : 1) * 12) : 0.0F;
      f.roll = this.tilt.on() ? (float)Math.toRadians((k - 1) * 3) : 0.0F;
      orient(f, f.dir);
      f.color = this.color.color(k / 2.0F);
      f.color2 = this.color2.color(1.0F - k / 2.0F);
      f.color3 = this.color3.color(k / 2.0F);
      f.seed = k * 17.3F + 4.1F;
      int n = words.length;
      f.scatterX = new float[n];
      f.scatterY = new float[n];
      f.scatterZ = new float[n];
      f.sparked = new boolean[n];

      for (int i = 0; i < n; i++) {
         f.scatterX[i] = hash(k * 31 + i, 1) * 2.0F - 1.0F;
         f.scatterY[i] = (hash(k * 31 + i, 2) * 2.0F - 1.0F) * 0.6F;
         f.scatterZ[i] = hash(k * 31 + i, 3) * 2.0F - 1.0F;
      }

      float em = 0.24F * this.size.f();
      f.em = new float[n];
      Arrays.fill(f.em, em);
      this.pickAccents(f);
      float accentScale = this.accentSize.f() / 100.0F;

      for (int i = 0; i < n; i++) {
         if (f.accent[i]) {
            f.em[i] = f.em[i] * accentScale;
         }
      }

      layout(f, 11.0F * em, this.rows.i());
      bounds(f);
      f.start = new double[n];
      int chars = 0;

      for (String w : words) {
         chars += w.length() + 1;
      }

      boolean atOnce = this.reveal.is("whole_line") && !this.timedOnly();
      int acc = 0;

      for (int i = 0; i < n; i++) {
         f.start[i] = atOnce ? born : born + 1.0 * acc / chars;
         acc += words[i].length() + 1;
      }

      f.born = born;
      f.dieAt = born + 3.2 + (2 - k) * 1.1;
      f.pull = f.pullTarget = 1.0F;
      d.lines.add(f);
   }

   private String nowPlayingText() {
      MediaWatcher.Track t = this.media.current(this.source.is("spotify"));
      String s = this.status();
      return t == null ? s : (t.artist().isBlank() ? "" : t.artist() + " - ") + t.title() + "  ·  " + s;
   }

   @Environment(EnvType.CLIENT)
   private static final class Demo {
      final List<Lyrics3D.Floating> lines = new ArrayList();
      double start = -1.0;
      int spawned;
   }

   @Environment(EnvType.CLIENT)
   private static final class Floating {
      SdfFont font;
      String[] words;
      float[] x;
      float[] y;
      float[] em;
      float[] scatterX;
      float[] scatterY;
      float[] scatterZ;
      double[] start;
      boolean[] sparked;
      boolean[] accent;
      boolean title;
      double born;
      double dieAt;
      Vec3d anchor;
      Vec3d dir;
      Vec3d spawnEye;
      Vector3f right;
      Vector3f up;
      Vector3f normal;
      float turn;
      float roll;
      double dist;
      int color;
      int color2;
      int color3;
      float seed;
      float xMin;
      float xMax;
      float yMin;
      float yMax;
      float pull = -1.0F;
      float pullTarget = 1.0F;
      double nextCheck;
      float relYaw;
      float relElev;
      boolean moving;
      boolean behind;
      double selfX;
      double selfY;
      Vector3f faceN;
      boolean[][] dusted;
      boolean burst;
   }

   @Environment(EnvType.CLIENT)
   private static final class Kept {
      SdfFont font;
      float[] v = new float[1280];
      int[] c = new int[256];
      int n;

      void add(float x, float y, float z, float u, float w, int color) {
         if (this.n == this.c.length) {
            this.v = Arrays.copyOf(this.v, this.v.length * 2);
            this.c = Arrays.copyOf(this.c, this.c.length * 2);
         }

         int o = this.n * 5;
         this.v[o] = x;
         this.v[o + 1] = y;
         this.v[o + 2] = z;
         this.v[o + 3] = u;
         this.v[o + 4] = w;
         this.c[this.n++] = color;
      }
   }

   @Environment(EnvType.CLIENT)
   private record Pending(String text, double start, double dur, double[] wordStarts) {
   }

   @Environment(EnvType.CLIENT)
   private record SelfView(Matrix4f view, Matrix4f inverse, Lyrics3D.ViewBounds body, double width, double height) {
      static Lyrics3D.SelfView capture(Vec3d cam) {
         PlayerEntity p = Lyrics3D.mc.player;
         if (p != null
            && p == Lyrics3D.mc.getCameraEntity()
            && !Lyrics3D.mc.options.getPerspective().isFirstPerson()
            && !p.isInvisible()
            && !p.isSpectator()
            && PostFx.hasMatrices()) {
            Vec3d shift = p.getLerpedPos(Mc.tickDelta()).subtract(p.getX(), p.getY(), p.getZ()).subtract(cam);
            Box box = p.getBoundingBox().offset(shift).expand(0.24, 0.16, 0.24);
            Matrix4f view = PostFx.view();
            Lyrics3D.ViewBounds body = new Lyrics3D.ViewBounds();

            for (int i = 0; i < 8; i++) {
               body.include(
                  view,
                  (i & 1) == 0 ? box.minX : box.maxX,
                  (i & 2) == 0 ? box.minY : box.maxY,
                  (i & 4) == 0 ? box.minZ : box.maxZ
               );
            }

            if (body.far < 0.15) {
               return null;
            }

            Matrix4f projection = PostFx.projection();
            return new Lyrics3D.SelfView(view, view.invert(new Matrix4f()), body, 0.96 / projection.m00(), 0.94 / projection.m11());
         } else {
            return null;
         }
      }

      Vector3f clearance(Lyrics3D.Floating f, double x, double y, double z) {
         double decay = Math.exp(-Frame.delta() * 7.0);
         f.selfX *= decay;
         f.selfY *= decay;
         Vector3f offset = this.inverse.transformDirection((float)f.selfX, (float)f.selfY, 0.0F, new Vector3f());
         Lyrics3D.ViewBounds line = new Lyrics3D.ViewBounds();
         double pad = (f.yMax - f.yMin) * 0.22;

         for (int i = 0; i < 4; i++) {
            double lx = (i & 1) == 0 ? f.xMin - pad : f.xMax + pad;
            double ly = (i & 2) == 0 ? f.yMin - pad : f.yMax + pad;
            line.include(
               this.view, x + offset.x + f.right.x * lx + f.up.x * ly, y + offset.y + f.right.y * lx + f.up.y * ly, z + offset.z + f.right.z * lx + f.up.z * ly
            );
         }

         double gap = 0.025;
         if (!(line.far < 0.15)
            && !(line.left >= this.body.right + gap)
            && !(line.right <= this.body.left - gap)
            && !(line.bottom >= this.body.top + gap)
            && !(line.top <= this.body.bottom - gap)) {
            double up = (this.body.top + gap - line.bottom) * line.far;
            double down = (this.body.bottom - gap - line.top) * line.far;
            double left = (this.body.left - gap - line.right) * line.far;
            double right = (this.body.right + gap - line.left) * line.far;
            boolean roomAbove = line.top + up / line.near < this.height;
            boolean roomLeft = line.left + left / line.near > -this.width;
            boolean roomRight = line.right + right / line.near < this.width;
            double side = !roomLeft || roomRight && !(-left < right) ? right : left;
            if (!roomLeft && !roomRight || roomAbove && !(Math.abs(side) < up * 0.6)) {
               boolean roomBelow = line.bottom + down / line.near > -this.height;
               f.selfY += !roomAbove && roomBelow ? down : up;
            } else {
               f.selfX += side;
            }

            return this.inverse.transformDirection((float)f.selfX, (float)f.selfY, 0.0F, offset);
         } else {
            return offset;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class ViewBounds {
      double left = Double.POSITIVE_INFINITY;
      double bottom = Double.POSITIVE_INFINITY;
      double right = Double.NEGATIVE_INFINITY;
      double top = Double.NEGATIVE_INFINITY;
      double near = Double.POSITIVE_INFINITY;
      double far;

      void include(Matrix4f view, double x, double y, double z) {
         Vector3f point = view.transformPosition((float)x, (float)y, (float)z, new Vector3f());
         this.far = Math.max(this.far, -point.z);
         double depth = Math.max(0.15, -point.z);
         this.near = Math.min(this.near, depth);
         this.left = Math.min(this.left, point.x / depth);
         this.right = Math.max(this.right, point.x / depth);
         this.bottom = Math.min(this.bottom, point.y / depth);
         this.top = Math.max(this.top, point.y / depth);
      }
   }
}
