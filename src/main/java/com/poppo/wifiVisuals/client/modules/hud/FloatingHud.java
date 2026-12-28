package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Spring;
import com.poppo.wifiVisuals.client.hud.CooldownTracker;
import com.poppo.wifiVisuals.client.hud.CoverArt;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudClicks;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.lyrics.LyricsProvider;
import com.poppo.wifiVisuals.client.lyrics.MediaWatcher;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.TextFx;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Window;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class FloatingHud extends HudModule {
   public final BoolSetting clock = this.add(new BoolSetting("clock", true).section("wifi.section.content"));
   public final BoolSetting music = this.add(new BoolSetting("music", true));
   public final BoolSetting lyrics = this.add(new BoolSetting("lyrics", true));
   public final BoolSetting bars = this.add(new BoolSetting("bars", true));
   public final BoolSetting potions = this.add(new BoolSetting("potions", true));
   public final BoolSetting cooldowns = this.add(new BoolSetting("cooldowns", true));
   public final BoolSetting health = this.add(new BoolSetting("health", false));
   public final BoolSetting armor = this.add(new BoolSetting("armor", false));
   public final BoolSetting coords = this.add(new BoolSetting("coords", false));
   public final BoolSetting ping = this.add(new BoolSetting("ping", false));
   public final BoolSetting fps = this.add(new BoolSetting("fps", false));
   public final BoolSetting tps = this.add(new BoolSetting("tps", false));
   public final BoolSetting nick = this.add(new BoolSetting("nick", false));
   public final BoolSetting server = this.add(new BoolSetting("server", false));
   public final ModeSetting source = this.add(new ModeSetting("source", "any_player", "spotify", "any_player"));
   private static final float H = 20.0F;
   private static final float PAD = 8.0F;
   private static final float GAP = 9.0F;
   private static final List<String> ORDER = List.of(
      new String[]{"clock", "music", "bars", "lyrics", "health", "potions", "cooldowns", "armor", "coords", "ping", "fps", "tps", "nick", "server"}
   );
   private static final Map<String, String> DOCK = Map.of(
      "potion_hud", "potions", "cooldowns", "cooldowns", "media_card", "music", "health_hud", "health", "armor_hud", "armor", "info_hud", "coords"
   );
   private static final Map<String, String> DOCKED_IDS = dockedIds();
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.field_6169, EquipmentSlot.field_6174, EquipmentSlot.field_6172, EquipmentSlot.field_6166};
   private static final float LYRIC_MAX = 210.0F;
   private static final float LYRIC_SIZE = 7.0F;
   private static final float LYRIC_MIN_ONE_ROW = 6.1F;
   private static final float LYRIC_TWO_ROWS = 5.6F;
   private static final float LYRIC_MIN_TWO_ROWS = 4.8F;
   private final Map<String, FloatingHud.PartState> states = new LinkedHashMap();
   private final FloatingHud.Row<StatusEffectInstance> effectRow = new FloatingHud.Row<>();
   private final FloatingHud.Row<CooldownTracker.Entry> cooldownRow = new FloatingHud.Row<>();
   private final FloatingHud.Row<FloatingHud.Gear> gearRow = new FloatingHud.Row<>();
   private final FloatingHud.Roll clockRoll = new FloatingHud.Roll();
   private final FloatingHud.Roll hpRoll = new FloatingHud.Roll();
   private final FloatingHud.Roll absorbRoll = new FloatingHud.Roll();
   private final FloatingHud.Roll coordRoll = new FloatingHud.Roll();
   private final MediaWatcher media = MediaWatcher.shared();
   private final float[] barLevel = new float[4];
   private FloatingHud.LyricLayout line = FloatingHud.LyricLayout.EMPTY;
   private FloatingHud.LyricLayout lastLine = FloatingHud.LyricLayout.EMPTY;
   private double lineAt = -10.0;
   private int lineIdx = -1;
   private String lineTrack;
   private MediaWatcher.Track heldTrack;
   private double heldAt = -10.0;
   private String trackTitle = "";
   private String trackArtist = "";
   private String fittedTitle = "";
   private String fittedArtist = "";
   private float titleWidth;
   private float songWidth;
   private MediaCard dockMedia;
   private MediaWatcher.Track dockTrack;
   private int lastHp = -1;
   private float hurt;
   private double lastFrame = -1.0;
   private float dt;
   private String dropKey;
   private String pulledKey;
   private String hoverKey;
   private boolean inviting;
   private boolean pulledOut;
   private final Anim invite = new Anim(0.0F, 8.0F);
   private final Anim dropGlow = new Anim(0.0F, 12.0F);
   private boolean mediaClickable;
   private float mediaX;
   private float mediaY;

   private static Map<String, String> dockedIds() {
      Map<String, String> ids = new HashMap();
      DOCK.forEach((id, slot) -> ids.put(slot, id));

      for (HudReadout.Kind kind : HudReadout.Kind.values()) {
         ids.put(kind.slot, kind.moduleId);
      }

      return Map.copyOf(ids);
   }

   private static Spring presence() {
      return new Spring(0.0F, 170.0F, 2.0F * (float)Math.sqrt(170.0));
   }

   private static Spring springy(float v, float stiffness) {
      return new Spring(v, stiffness, 1.6F * (float)Math.sqrt(stiffness));
   }

   private static float clamp(float v) {
      return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
   }

   private static float ease(float dt, float rate) {
      return 1.0F - (float)Math.exp(-rate * dt);
   }

   public FloatingHud() {
      super("floating_hud", "layers", 4, 0.0F, 5.0F);
      this.usePanelStyle();
   }

   @Override
   public void onTick() {
      if (this.music.on() || this.lyrics.on() || this.bars.on()) {
         this.media.keepRunning();
      }
   }

   public static FloatingHud get() {
      return Wifi.modules() == null ? null : Wifi.modules().get(FloatingHud.class);
   }

   public static String partFor(HudModule m) {
      if (m instanceof HudReadout readout) {
         return readout.slot();
      } else {
         return m == null ? null : (String)DOCK.get(m.id);
      }
   }

   public static boolean holds(HudModule m) {
      if (m != null && m.docked()) {
         String key = partFor(m);
         FloatingHud f = get();
         return key != null && f != null && f != m && f.isEnabled() && f.setting(key).on();
      } else {
         return false;
      }
   }

   public BoolSetting setting(String key) {
      return switch (key) {
         case "clock" -> this.clock;
         case "music" -> this.music;
         case "lyrics" -> this.lyrics;
         case "bars" -> this.bars;
         case "potions" -> this.potions;
         case "cooldowns" -> this.cooldowns;
         case "health" -> this.health;
         case "armor" -> this.armor;
         case "coords" -> this.coords;
         case "ping" -> this.ping;
         case "fps" -> this.fps;
         case "tps" -> this.tps;
         case "nick" -> this.nick;
         case "server" -> this.server;
         default -> throw new IllegalArgumentException(key);
      };
   }

   public void dock(HudModule m) {
      String key = partFor(m);
      if (key != null && m != this) {
         this.setting(key).set(true);
         m.setDocked(true);
         Wifi.markDirty();
      }
   }

   public void undock(HudModule m) {
      String key = partFor(m);
      if (key != null) {
         m.setDocked(false);
         this.setting(key).set(false);
         Wifi.markDirty();
      }
   }

   public HudModule heldBy(String key) {
      if (key != null && Wifi.modules() != null && this.isEnabled() && this.setting(key).on()) {
         String id = (String)DOCKED_IDS.get(key);
         return id != null && Wifi.modules().byId(id) instanceof HudModule h && h.isEnabled() && h.docked() ? h : null;
      } else {
         return null;
      }
   }

   public boolean over(double mx, double my, float sw, float sh, float margin) {
      return Ui.hover(mx, my, this.screenX(sw) - margin, this.screenY(sh) - margin, this.scaledWidth() + margin * 2.0F, this.scaledHeight() + margin * 2.0F);
   }

   public String partAt(double mx, double my, float sw, float sh) {
      float s = this.scale.f();
      float ox = this.screenX(sw);
      float oy = this.screenY(sh);
      if (!(my < oy) && !(my > oy + this.height * s)) {
         for (String key : ORDER) {
            FloatingHud.PartState st = (FloatingHud.PartState)this.states.get(key);
            if (st != null && !(st.in.target() < 0.5F)) {
               float x0 = ox + (st.x - 4.5F) * s;
               float x1 = ox + (st.x + st.slot + 4.5F) * s;
               if (mx >= x0 && mx < x1) {
                  return key;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public float[] partBounds(String key, float sw, float sh) {
      FloatingHud.PartState st = (FloatingHud.PartState)this.states.get(key);
      float s = this.scale.f();
      float ox = this.screenX(sw);
      float oy = this.screenY(sh);
      return st == null ? new float[]{ox, oy, this.scaledWidth(), this.scaledHeight()} : new float[]{ox + st.x * s, oy, st.slot * s, this.height * s};
   }

   public void editorState(String drop, boolean inviting, String pulled, boolean out, String hover) {
      this.dropKey = drop;
      this.inviting = inviting;
      this.pulledKey = pulled;
      this.pulledOut = out;
      this.hoverKey = hover;
   }

   private float frameDt() {
      double now = Frame.time();
      float d = this.lastFrame < 0.0 ? 0.0F : (float)Math.min(0.1, Math.max(0.0, now - this.lastFrame));
      this.lastFrame = now;
      return d;
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      this.dt = this.frameDt();
      if (!editor) {
         this.editorState(null, false, null, false, null);
      }

      List<FloatingHud.Part> parts = this.parts(tickDelta, editor);
      Map<String, FloatingHud.Part> wanted = new HashMap();

      for (FloatingHud.Part p : parts) {
         wanted.put(p.key(), p);
      }

      float total = 16.0F;
      float before = 0.0F;

      for (String key : ORDER) {
         FloatingHud.Part p = (FloatingHud.Part)wanted.get(key);
         FloatingHud.PartState s = (FloatingHud.PartState)this.states.get(key);
         if (s != null || p != null) {
            if (s == null) {
               s = new FloatingHud.PartState();
               if (!this.setting(key).on()) {
                  s.real.snap(0.0F);
               }

               this.states.put(key, s);
            }

            if (p != null) {
               s.drawer = p.drawer();
               if (s.w == null) {
                  s.w = !key.equals("lyrics") && !key.equals("music")
                     ? springy(p.width(), 210.0F)
                     : new Spring(p.width(), 190.0F, 2.0F * (float)Math.sqrt(190.0));
               }

               s.w.target(p.width());
            }

            s.in.target(p != null ? 1.0F : 0.0F);
            s.in.update(this.dt);
            s.w.update(this.dt);
            float e = clamp(s.in.get());
            if (p == null && e < 0.004F) {
               this.states.remove(key);
            } else {
               total += Math.max(0.0F, s.w.get()) * e + 9.0F * e * Math.min(1.0F, before);
               before += e;
            }
         }
      }

      HudReadout server = wanted.containsKey("server") ? this.serverReadout(editor) : null;
      float islandH = server == null ? 20.0F : Math.max(20.0F, server.contentHeight() + 4.0F);
      float w = Math.max(islandH, total);
      float placedX = this.screenX(ctx.getScaledWindowWidth());
      float placedY = this.screenY(ctx.getScaledWindowHeight());
      this.size(w, islandH);
      Ui.push(ctx);
      Ui.translate(ctx, (this.screenX(ctx.getScaledWindowWidth()) - placedX) / this.scale.f(), (this.screenY(ctx.getScaledWindowHeight()) - placedY) / this.scale.f());
      int a0 = Theme.accent(0.0F);
      this.invite.target(editor && this.inviting ? 1.0F : 0.0F);
      this.dropGlow.target(editor && this.dropKey != null ? 1.0F : 0.0F);
      float inv = this.invite.update(this.dt);
      float dg = this.dropGlow.update(this.dt);
      float pulse = 0.65F + 0.35F * (float)Math.sin(Frame.time() * 4.0);
      if (inv > 0.01F || dg > 0.01F) {
         Ui.shadow(ctx, 0.0F, 0.0F, w, islandH, islandH / 2.0F, 8.0F + 6.0F * dg, Colors.withAlpha(a0, 0.22F * inv * pulse + 0.4F * dg));
      }

      Glass.panel(ctx, 0.0F, 0.0F, w, islandH, islandH / 2.0F, !HudClicks.active());
      if (inv > 0.01F || dg > 0.01F) {
         Ui.stroke(ctx, 0.0F, 0.0F, w, islandH, islandH / 2.0F, 1.0F, Colors.withAlpha(a0, 0.35F * inv * pulse * (1.0F - dg) + 0.75F * dg));
      }

      float x = 8.0F;
      before = 0.0F;

      for (String key : ORDER) {
         FloatingHud.PartState s = (FloatingHud.PartState)this.states.get(key);
         if (s != null && s.drawer != null) {
            float e = clamp(s.in.get());
            float g = 9.0F * e * Math.min(1.0F, before);
            if (g > 0.01F) {
               Ui.rect(ctx, x + g * 0.5F - 0.4F, 6.0F, 0.8F, islandH - 12.0F, 0.4F, Colors.withAlpha(16777215, 0.1F * e * Math.min(1.0F, before)));
               x += g;
            }

            float full = Math.max(0.0F, s.w.get());
            float slot = full * e;
            s.x = x;
            s.slot = slot;
            s.highlight.target(editor && key.equals(this.hoverKey) ? 1.0F : 0.0F);
            s.drop.target(editor && key.equals(this.dropKey) ? 1.0F : 0.0F);
            float hl = s.highlight.update(this.dt);
            float dp = s.drop.update(this.dt);
            if (hl > 0.01F) {
               Ui.rect(ctx, x - 4.0F, 3.0F, slot + 8.0F, islandH - 6.0F, (islandH - 6.0F) / 2.0F, Colors.withAlpha(16777215, 0.08F * hl));
            }

            if (dp > 0.01F) {
               Ui.rect(ctx, x - 4.0F, 3.0F, slot + 8.0F, islandH - 6.0F, (islandH - 6.0F) / 2.0F, Colors.withAlpha(a0, 0.16F * dp));
               Ui.stroke(ctx, x - 4.0F, 3.0F, slot + 8.0F, islandH - 6.0F, (islandH - 6.0F) / 2.0F, 0.8F, Colors.withAlpha(a0, 0.6F * dp));
            }

            float k = Easing.smooth((e - 0.4F) / 0.6F);
            s.real.target(this.setting(key).on() ? 1.0F : 0.0F);
            float real = s.real.update(this.dt);
            if (k > 0.003F) {
               Ui.push(ctx);
               Ui.translate(ctx, x + slot / 2.0F, islandH / 2.0F);
               Ui.scale(ctx, 0.75F + 0.25F * Easing.outCubic(e));
               Ui.pushAlpha(k * (0.6F + 0.4F * real));
               s.drawer.draw(ctx, -full / 2.0F, 0.0F, full, k);
               Ui.popAlpha();
               Ui.pop(ctx);
            }

            x += slot;
            before += e;
         }
      }

      this.drawMediaFlyout(ctx, editor, w);
      Ui.pop(ctx);
   }

   private void drawMediaFlyout(DrawContext ctx, boolean editor, float islandWidth) {
      boolean wasOpen = this.mediaClickable;
      this.mediaClickable = false;
      if (!editor && HudClicks.active() && this.dockTrack != null) {
         FloatingHud.PartState state = (FloatingHud.PartState)this.states.get("music");
         if (state != null && !(state.in.get() < 0.4F)) {
            MediaCard card = this.dockMedia;
            float s = this.scale.f();
            float sw = ctx.getScaledWindowWidth();
            float sh = ctx.getScaledWindowHeight();
            float ox = this.screenX(sw);
            float oy = this.screenY(sh);
            float w = card.dockWidth();
            float h = card.dockHeight();
            float left = Math.min(Math.max(3.0F, ox + state.x * s + (state.slot - w) * s * 0.5F), Math.max(3.0F, sw - w * s - 3.0F));
            float top = oy + (this.height + 4.0F) * s;
            if (top + h * s > sh - 3.0F && oy - (h + 4.0F) * s >= 3.0F) {
               top = oy - (h + 4.0F) * s;
            }

            float lower = Math.max(oy + this.height * s, top + h * s);
            float upper = Math.min(oy, top);
            double mx = Mc.mouseX();
            double my = Mc.mouseY();
            boolean overSlot = Ui.hover(
               mx, my, ox + Math.max(0.0F, state.x - 2.0F) * s, oy, Math.min(islandWidth - state.x, state.slot + 4.0F) * s, this.height * s
            );
            boolean overFlyout = wasOpen && Ui.hover(mx, my, left, upper, w * s, lower - upper);
            if (overSlot || overFlyout) {
               this.mediaX = left;
               this.mediaY = top;
               this.mediaClickable = true;
               Ui.push(ctx);
               Ui.translate(ctx, (left - ox) / s, (top - oy) / s);
               card.drawDocked(ctx, this.dockTrack, new float[]{(float)((mx - left) / s), (float)((my - top) / s)});
               Ui.pop(ctx);
            }
         }
      }
   }

   public boolean clickMedia(double mx, double my) {
      if (this.isEnabled() && this.mediaClickable && this.heldBy("music") instanceof MediaCard card) {
         float var11 = this.scale.f();
         if (Ui.hover(mx, my, this.mediaX, this.mediaY, card.dockWidth() * var11, card.dockHeight() * var11)) {
            return card.click((float)((mx - this.mediaX) / var11), (float)((my - this.mediaY) / var11));
         }

         if (!card.compactSlot()) {
            return false;
         }

         Window window = mc.getWindow();
         float sw = window.getScaledWidth();
         float sh = window.getScaledHeight();
         FloatingHud.PartState slot = (FloatingHud.PartState)this.states.get("music");
         return slot != null && Ui.hover(mx, my, this.screenX(sw) + slot.x * var11, this.screenY(sh), slot.slot * var11, this.height * var11)
            ? card.clickDockedSlot((float)((mx - this.screenX(sw)) / var11 - slot.x))
            : false;
      } else {
         return false;
      }
   }

   private boolean shows(String key, BoolSetting s, boolean editor) {
      return editor && this.pulledOut && key.equals(this.pulledKey) ? false : s.on() || editor && key.equals(this.dropKey);
   }

   private HudReadout serverReadout(boolean editor) {
      if (this.heldBy("server") instanceof HudReadout widget) {
         return widget;
      } else {
         return editor
               && "server".equals(this.dropKey)
               && Wifi.modules() != null
               && Wifi.modules().byId(HudReadout.Kind.SERVER.moduleId) instanceof HudReadout widget
            ? widget
            : null;
      }
   }

   private List<FloatingHud.Part> parts(float td, boolean editor) {
      List<FloatingHud.Part> out = new ArrayList();

      for (HudReadout.Kind kind : HudReadout.Kind.values()) {
         if (this.shows(kind.slot, this.setting(kind.slot), editor)) {
            String value = HudReadout.value(kind, editor);
            HudReadout docked = kind == HudReadout.Kind.SERVER ? this.serverReadout(editor) : (this.heldBy(kind.slot) instanceof HudReadout h ? h : null);
            if (docked == null && kind == HudReadout.Kind.TIME) {
               out.add(new FloatingHud.Part(kind.slot, 12.0F + rollWidth(Fonts.BOLD, value, 7.0F), (ctx, x, cy, w, k) -> {
                  Ui.icon(ctx, "clock", x, cy - 4.5F, 9.0F, Theme.accent(0.0F));
                  roll(ctx, Fonts.BOLD, this.clockRoll, value, x + 12.0F, cy, 7.0F, -1184275);
               }));
            } else {
               float width = docked == null ? HudReadout.measure(kind, value, true) : docked.contentWidth(value);
               out.add(new FloatingHud.Part(kind.slot, width, (ctx, x, cy, w, k) -> {
                  Ui.pushScissor(ctx, x - 1.0F, cy - this.height / 2.0F, w + 2.0F, this.height);
                  if (docked != null) {
                     docked.drawContent(ctx, value, x, cy);
                  } else {
                     HudReadout.drawValue(ctx, kind, value, x, cy, true);
                  }

                  Ui.popScissor(ctx);
               }));
            }
         }
      }

      MediaCard card;
      MediaCard var53 = card = this.heldBy("music") instanceof MediaCard m ? m : null;
      MediaWatcher.Track track = card == null ? this.media.current(this.source.is("spotify")) : card.track();
      double nowT = Frame.time();
      if (track != null) {
         this.heldTrack = track;
         this.heldAt = nowT;
      } else if (this.heldTrack != null && nowT - this.heldAt < 2.0) {
         track = this.heldTrack;
      } else {
         this.heldTrack = null;
      }

      boolean showMusic = this.shows("music", this.music, editor);
      this.dockMedia = showMusic ? card : null;
      this.dockTrack = this.dockMedia == null ? null : track;
      if (showMusic && (track != null || editor)) {
         CoverArt.update(track);
         MediaWatcher.Track displayed = track;
         if (card != null && card.compactSlot()) {
            out.add(new FloatingHud.Part("music", card.compactSlotWidth(displayed), (ctx, x, cy, w, k) -> {
               Ui.pushScissor(ctx, x, cy - 10.0F, w, 20.0F);
               card.drawDockedSlot(ctx, displayed, x, cy);
               Ui.popScissor(ctx);
            }));
         } else {
            String title = track != null ? track.title().strip() : "Song title";
            String artist = track != null ? track.artist().strip() : "Artist";
            if (!title.equals(this.trackTitle) || !artist.equals(this.trackArtist)) {
               this.trackTitle = title;
               this.trackArtist = artist;
               this.fittedTitle = Ui.ellipsize(Fonts.BOLD, title, 6.8F, 118.0F);
               this.titleWidth = Ui.width(Fonts.BOLD, this.fittedTitle, 6.8F);
               this.fittedArtist = !artist.isEmpty() && !(this.titleWidth > 104.0F)
                  ? Ui.ellipsize(Fonts.REGULAR, "  " + artist, 6.2F, 118.0F - this.titleWidth).stripTrailing()
                  : "";
               this.songWidth = 17.0F + this.titleWidth + Ui.width(Fonts.REGULAR, this.fittedArtist, 6.2F);
            }

            out.add(
               new FloatingHud.Part(
                  "music", this.songWidth, (ctx, x, cy, w, k) -> this.drawMusic(ctx, x, cy, w, displayed != null && !displayed.art().isEmpty())
               )
            );
         }
      }

      boolean playing = track != null && track.playing();
      if (this.shows("bars", this.bars, editor) && (playing || editor)) {
         out.add(new FloatingHud.Part("bars", 11.0F, (ctx, x, cy, w, k) -> this.drawBars(ctx, x, cy, playing || editor)));
      }

      if (this.shows("lyrics", this.lyrics, editor) && track != null) {
         LyricsProvider.Lyrics l = LyricsProvider.shared().get(track);
         String now = "";
         if (!track.key().equals(this.lineTrack)) {
            this.lineTrack = track.key();
            this.lineIdx = -1;
         }

         if (!l.lines().isEmpty()) {
            long pos = track.positionNow();
            int idx = l.indexAt(pos);
            if (idx < this.lineIdx && this.lineIdx < l.lines().size() && ((LyricsProvider.Line)l.lines().get(this.lineIdx)).timeMs() - pos < 1500L) {
               idx = this.lineIdx;
            }

            this.lineIdx = idx;
            if (idx >= 0 && idx < l.lines().size()) {
               now = ((LyricsProvider.Line)l.lines().get(idx)).text().trim();
            }
         }

         if (!now.equals(this.line.text())) {
            this.lastLine = this.line;
            this.line = FloatingHud.LyricLayout.of(now);
            this.lineAt = Frame.time();
         }

         if (!this.line.text().isEmpty()) {
            FloatingHud.LyricLayout cur = this.line;
            FloatingHud.LyricLayout prev = this.lastLine;
            out.add(new FloatingHud.Part("lyrics", cur.width(), (ctx, x, cy, w, k) -> this.drawLyric(ctx, x, cy, w, cur, prev)));
         }
      } else if (this.shows("lyrics", this.lyrics, editor) && editor) {
         FloatingHud.LyricLayout demo = FloatingHud.LyricLayout.of("The line being sung");
         out.add(new FloatingHud.Part("lyrics", demo.width(), (ctx, x, cy, w, k) -> this.drawLyric(ctx, x, cy, w, demo, FloatingHud.LyricLayout.EMPTY)));
      }

      PlayerEntity player = mc.player;
      if (this.shows("health", this.health, editor) && player != null) {
         int hp = MathHelper.ceil(player.getHealth());
         int abs = MathHelper.ceil(player.getAbsorptionAmount());
         if (this.lastHp >= 0 && hp < this.lastHp) {
            this.hurt = 1.0F;
         }

         this.lastHp = hp;
         this.hurt = this.hurt * (1.0F - ease(this.dt, 5.0F));
         String hpText = String.valueOf(hp);
         String absText = abs > 0 ? "+" + abs : "";
         float hw = 12.0F + rollWidth(Fonts.BOLD, hpText, 7.0F) + (abs > 0 ? 3.0F + rollWidth(Fonts.BOLD, absText, 6.2F) : 0.0F);
         boolean low = hp <= 6;
         out.add(new FloatingHud.Part("health", hw, (ctx, x, cy, w, k) -> this.drawHealth(ctx, x, cy, hpText, absText, low)));
      }

      if (this.shows("potions", this.potions, editor) && player != null) {
         List<StatusEffectInstance> effects = new ArrayList(player.getStatusEffects());
         effects.sort(Comparator.comparingInt(StatusEffectInstance::getDuration).reversed());
         if (effects.size() > 5) {
            effects = new ArrayList(effects.subList(0, 5));
         }

         float pw = this.effectRow.layout(effects, StatusEffectInstance::getEffectType, e -> 13.0F + rollWidth(Fonts.REGULAR, time(e), 5.8F), 6.0F, this.dt);
         boolean demo = effects.isEmpty() && editor && this.effectRow.cells.isEmpty();
         if (!effects.isEmpty()) {
            out.add(new FloatingHud.Part("potions", pw, (ctx, x, cy, w, k) -> this.drawPotions(ctx, x, cy)));
         } else if (demo) {
            out.add(new FloatingHud.Part("potions", 12.0F + rollWidth(Fonts.REGULAR, "1:30", 5.8F), (ctx, x, cy, w, k) -> {
               Ui.icon(ctx, "potion", x, cy - 4.5F, 9.0F, Theme.accent(0.0F));
               Ui.textMid(ctx, Fonts.REGULAR, "1:30", x + 12.0F, cy, 5.8F, -4342339);
            }));
         }
      }

      if (this.shows("cooldowns", this.cooldowns, editor) && player != null) {
         List<CooldownTracker.Entry> cds = CooldownTracker.active(td);
         if (cds.isEmpty() && editor) {
            cds = List.of(new CooldownTracker.Entry(new ItemStack(Items.field_8634), null, 0.6F, 9.6F));
         }

         boolean names;
         boolean var54 = names = this.heldBy("cooldowns") instanceof CooldownsHud c && c.fullNames.on();
         float cw = this.cooldownRow
            .layout(
               cds,
               e -> e.group() != null ? e.group() : e.stack().getItem(),
               e -> 15.0F + cooldownNameRoom(e, names) + rollWidth(Fonts.REGULAR, CooldownTracker.format(e.remaining()), 5.8F),
               6.0F,
               this.dt
            );
         if (!cds.isEmpty()) {
            out.add(new FloatingHud.Part("cooldowns", cw, (ctx, x, cy, w, k) -> this.drawCooldowns(ctx, x, cy, k, names)));
         }
      }

      if (this.shows("armor", this.armor, editor) && player != null) {
         List<FloatingHud.Gear> gear = new ArrayList();
         ArmorHud ah = Wifi.modules().get(ArmorHud.class);
         if (ah == null || ah.hand.on()) {
            gear.add(new FloatingHud.Gear("mainhand", player.getMainHandStack()));
            gear.add(new FloatingHud.Gear("offhand", player.getEquippedStack(EquipmentSlot.field_6171)));
         }

         for (EquipmentSlot s : ARMOR) {
            gear.add(new FloatingHud.Gear(s.getName(), player.getEquippedStack(s)));
         }

         gear.removeIf(g -> g.stack().isEmpty());
         if (gear.isEmpty() && editor) {
            gear.add(new FloatingHud.Gear("head", new ItemStack(Items.field_8805)));
            gear.add(new FloatingHud.Gear("chest", new ItemStack(Items.field_8058)));
         }

         float gw = this.gearRow.layout(gear, g -> List.of(g.slot(), g.stack().getItem()), g -> 12.0, 3.0F, this.dt);
         if (!gear.isEmpty()) {
            out.add(new FloatingHud.Part("armor", gw, (ctx, x, cy, w, k) -> this.drawArmor(ctx, x, cy, k)));
         }
      }

      if (this.shows("coords", this.coords, editor) && player != null) {
         String c = String.format(
            Locale.ROOT,
            "%d  %d  %d",
            new Object[]{
               MathHelper.floor(player.getX()), MathHelper.floor(player.getY()), MathHelper.floor(player.getZ())
            }
         );
         out.add(new FloatingHud.Part("coords", 11.0F + rollWidth(Fonts.BOLD, c, 6.8F), (ctx, x, cy, w, k) -> {
            Ui.icon(ctx, "pin", x, cy - 4.0F, 8.0F, Theme.accent(0.2F));
            roll(ctx, Fonts.BOLD, this.coordRoll, c, x + 11.0F, cy, 6.8F, -1184275);
         }));
      }

      return out;
   }

   private void drawMusic(DrawContext ctx, float x, float cy, float w, boolean cover) {
      if (cover && CoverArt.has()) {
         CoverArt.draw(ctx, x, cy - 6.5F, 13.0F, Ui.alpha());
      } else {
         Ui.rect4(ctx, x, cy - 6.5F, 13.0F, 13.0F, 3.5F, Theme.accent(0.0F), Theme.accent(0.3F), Theme.accent(0.6F), Theme.accent(0.9F));
         Ui.icon(ctx, "music", x + 3.0F, cy - 3.5F, 7.0F, -285212673);
      }

      Ui.pushScissor(ctx, x + 16.0F, cy - 10.0F, Math.max(0.0F, w - 16.0F), 20.0F);
      Ui.textMid(ctx, Fonts.BOLD, this.fittedTitle, x + 17.0F, cy, 6.8F, -1184275);
      Ui.textMid(ctx, Fonts.REGULAR, this.fittedArtist, x + 17.0F + this.titleWidth, cy, 6.2F, -6842473);
      Ui.popScissor(ctx);
   }

   private void drawBars(DrawContext ctx, float x, float cy, boolean playing) {
      double t = Frame.time();
      float k = ease(this.dt, 14.0F);

      for (int i = 0; i < this.barLevel.length; i++) {
         float target = playing ? 0.35F + 0.65F * (float)Math.abs(Math.sin(t * (5.1 + i * 1.7) + i * 1.3) * Math.sin(t * (2.3 + i * 0.6) + i)) : 0.15F;
         this.barLevel[i] = this.barLevel[i] + (target - this.barLevel[i]) * k;
         float bh = 9.0F * this.barLevel[i];
         Ui.rect(ctx, x + i * 2.9F, cy - bh / 2.0F, 1.7F, bh, 0.85F, Theme.accent(i / 4.0F));
      }
   }

   private void drawLyric(DrawContext ctx, float x, float cy, float w, FloatingHud.LyricLayout cur, FloatingHud.LyricLayout prev) {
      float t = (float)(Frame.time() - this.lineAt);
      float mid = x + w / 2.0F;
      if (prev.rows().length > 0 && t < 1.2F) {
         lyricRows(ctx, prev, mid, cy, w, t, false);
      }

      lyricRows(ctx, cur, mid, cy, w, t - 0.06F, true);
   }

   private static void lyricRows(DrawContext ctx, FloatingHud.LyricLayout l, float mid, float cy, float room, float t, boolean in) {
      int n = l.rows().length;
      if (n != 0) {
         float fit = l.width() > 0.01F ? Math.min(1.0F, Math.max(0.0F, room) / l.width()) : 1.0F;
         float size = l.size() * fit;
         if (!(size < 0.5F)) {
            int c0 = -1184275;
            int c1 = Colors.mixWhite(Theme.accent(0.4F), 0.5F);
            float step = size * 1.2F;
            float y = cy - step * (n - 1) / 2.0F;
            int letters = 0;

            for (String row : l.rows()) {
               letters += row.length();
            }

            float st = TextFx.stagger(letters);
            int first = 0;

            for (String row : l.rows()) {
               float rw = Ui.width(Fonts.BOLD, row, size);
               if (in) {
                  TextFx.in(ctx, Fonts.BOLD, row, mid - rw / 2.0F, y, size, c0, c1, t, first, st);
               } else {
                  TextFx.out(ctx, Fonts.BOLD, row, mid - rw / 2.0F, y, size, c0, c1, t, first, st * 0.5F);
               }

               first += row.length();
               y += step;
            }
         }
      }
   }

   private void drawHealth(DrawContext ctx, float x, float cy, String hp, String abs, boolean low) {
      float beat = low ? (float)Math.pow(Math.max(0.0, Math.sin(Frame.time() * 5.0)), 6.0) * 0.18F : 0.0F;
      Ui.push(ctx);
      Ui.translate(ctx, x + 4.5F, cy);
      Ui.scale(ctx, 1.0F + 0.35F * this.hurt + beat);
      Ui.icon(ctx, "heart", -4.5F, -4.5F, 9.0F, Colors.lerp(-44176, -1, this.hurt * 0.6F));
      Ui.pop(ctx);
      float tw = roll(ctx, Fonts.BOLD, this.hpRoll, hp, x + 12.0F, cy, 7.0F, -1184275);
      if (!abs.isEmpty()) {
         roll(ctx, Fonts.BOLD, this.absorbRoll, abs, x + 12.0F + tw + 3.0F, cy, 6.2F, -11413);
      }
   }

   private void drawPotions(DrawContext ctx, float x, float cy) {
      for (FloatingHud.Row<StatusEffectInstance>.Cell c : this.effectRow.cells.values()) {
         float e = clamp(c.in.get());
         if (!(e < 0.004F)) {
            StatusEffectInstance inst = (StatusEffectInstance)c.item;
            float ex = x + c.x.get();
            Ui.pushAlpha(Easing.smooth(e));
            Ui.push(ctx);
            Ui.translate(ctx, ex + 5.0F, cy);
            Ui.scale(ctx, 0.625F * (0.5F + 0.5F * Easing.outBack(e)));
            Ui.translate(ctx, -8.0F, -8.0F);
            Gui.effectIcon(ctx, inst.getEffectType(), 0, 0, 16, Colors.withAlpha(16777215, Ui.alpha()));
            Ui.pop(ctx);
            boolean low = !inst.isInfinite() && inst.getDuration() < 100;
            int tc = low ? Colors.lerp(-4342339, -38015, 0.5F + 0.5F * (float)Math.sin(Frame.time() * 7.0)) : -4342339;
            roll(ctx, Fonts.REGULAR, c.text, time(inst), ex + 13.0F, cy, 5.8F, tc);
            Ui.popAlpha();
         }
      }
   }

   private static float cooldownNameRoom(CooldownTracker.Entry entry, boolean names) {
      return names ? 4.0F + Math.min(96.0F, CooldownsHud.nameWidth(entry.stack().getName())) : 0.0F;
   }

   private void drawCooldowns(DrawContext ctx, float x, float cy, float k, boolean names) {
      for (FloatingHud.Row<CooldownTracker.Entry>.Cell c : this.cooldownRow.cells.values()) {
         float e = clamp(c.in.get());
         if (!(e < 0.004F)) {
            CooldownTracker.Entry entry = (CooldownTracker.Entry)c.item;
            float ex = x + c.x.get();
            Ui.pushAlpha(Easing.smooth(e));
            item(ctx, entry.stack(), ex + 7.0F, cy, 0.69F * Easing.outBack(e) * k);
            Ui.ring(ctx, ex + 7.0F, cy, 7.2F, 0.9F, Colors.withAlpha(16777215, 0.1F));
            Ui.arc(ctx, ex + 7.0F, cy, 7.2F, 0.9F, -0.25F, Math.max(0.001F, entry.progress()), Theme.accent(0.0F));
            float room = cooldownNameRoom(entry, names);
            if (names) {
               CooldownsHud.drawName(ctx, entry.stack().getName(), ex + 16.0F, cy, room - 4.0F, true);
            }

            roll(ctx, Fonts.REGULAR, c.text, CooldownTracker.format(entry.remaining()), ex + 15.0F + room, cy, 5.8F, -4342339);
            Ui.popAlpha();
         }
      }
   }

   private void drawArmor(DrawContext ctx, float x, float cy, float k) {
      for (FloatingHud.Row<FloatingHud.Gear>.Cell c : this.gearRow.cells.values()) {
         float e = clamp(c.in.get());
         if (!(e < 0.004F)) {
            ItemStack st = ((FloatingHud.Gear)c.item).stack();
            float ex = x + c.x.get();
            item(ctx, st, ex + 6.0F, cy - 1.3F, 0.69F * Easing.outBack(e) * k);
            if (st.isDamageable() && st.getMaxDamage() > 0) {
               float f = 1.0F - (float)st.getDamage() / st.getMaxDamage();
               c.bar = c.bar < 0.0F ? f : c.bar + (f - c.bar) * ease(this.dt, 10.0F);
               float b = clamp(c.bar);
               int col = b > 0.5F ? Colors.lerp(-11413, -10755189, (b - 0.5F) * 2.0F) : Colors.lerp(-44176, -11413, b * 2.0F);
               Ui.pushAlpha(Easing.smooth(e));
               Ui.rect(ctx, ex + 1.5F, cy + 6.2F, 9.0F, 1.2F, 0.6F, 587202559);
               Ui.rect(ctx, ex + 1.5F, cy + 6.2F, 9.0F * b, 1.2F, 0.6F, col);
               Ui.popAlpha();
            }
         }
      }
   }

   private static void item(DrawContext ctx, ItemStack stack, float cx, float cy, float scale) {
      if (!(scale < 0.02F)) {
         Ui.push(ctx);
         Ui.translate(ctx, cx, cy);
         Ui.scale(ctx, scale);
         Ui.translate(ctx, -8.0F, -8.0F);
         ctx.drawItem(stack, 0, 0);
         Ui.pop(ctx);
      }
   }

   private static String time(StatusEffectInstance e) {
      if (e.isInfinite()) {
         return "∞";
      }

      int s = e.getDuration() / 20;
      return s / 60 + ":" + String.format("%02d", new Object[]{s % 60});
   }

   private static float charW(SdfFont f, char c, float size) {
      return Ui.width(f, Character.isDigit(c) ? "0" : String.valueOf(c), size);
   }

   private static float rollWidth(SdfFont f, String s, float size) {
      float w = 0.0F;

      for (int i = 0; i < s.length(); i++) {
         w += charW(f, s.charAt(i), size);
      }

      return w;
   }

   private static void glyph(DrawContext ctx, SdfFont f, char c, float cellX, float cy, float size, int color) {
      String g = String.valueOf(c);
      Ui.textMid(ctx, f, g, cellX + (charW(f, c, size) - Ui.width(f, g, size)) / 2.0F, cy, size, color);
   }

   private static void chars(DrawContext ctx, SdfFont f, String s, float x, float cy, float size, int color) {
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         glyph(ctx, f, c, x, cy, size, color);
         x += charW(f, c, size);
      }
   }

   private static float roll(DrawContext ctx, SdfFont f, FloatingHud.Roll r, String s, float x, float cy, float size, int color) {
      r.set(s);
      float k = r.k();
      float lift = size * 0.8F;
      if (!(k >= 1.0F) && !r.prev.equals(s)) {
         if (r.prev.length() != s.length()) {
            Ui.pushAlpha(1.0F - k);
            chars(ctx, f, r.prev, x, cy - lift * k, size, color);
            Ui.popAlpha();
            Ui.pushAlpha(k);
            chars(ctx, f, s, x, cy + lift * (1.0F - k), size, color);
            Ui.popAlpha();
         } else {
            float cx = x;

            for (int i = 0; i < s.length(); i++) {
               char c = s.charAt(i);
               char o = r.prev.charAt(i);
               if (c == o) {
                  glyph(ctx, f, c, cx, cy, size, color);
               } else {
                  Ui.pushAlpha(1.0F - k);
                  glyph(ctx, f, o, cx, cy - lift * k, size, color);
                  Ui.popAlpha();
                  Ui.pushAlpha(k);
                  glyph(ctx, f, c, cx, cy + lift * (1.0F - k), size, color);
                  Ui.popAlpha();
               }

               cx += charW(f, c, size);
            }
         }
      } else {
         chars(ctx, f, s, x, cy, size, color);
      }

      return rollWidth(f, s, size);
   }

   @Environment(EnvType.CLIENT)
   private interface Drawer {
      void draw(DrawContext var1, float var2, float var3, float var4, float var5);
   }

   @Environment(EnvType.CLIENT)
   private record Gear(String slot, ItemStack stack) {
   }

   @Environment(EnvType.CLIENT)
   private record LyricLayout(String text, String[] rows, float size, float width) {
      static final FloatingHud.LyricLayout EMPTY = new FloatingHud.LyricLayout("", new String[0], 7.0F, 0.0F);

      static FloatingHud.LyricLayout of(String text) {
         if (text.isEmpty()) {
            return EMPTY;
         }

         float w = Ui.width(Fonts.BOLD, text, 7.0F);
         if (w <= 210.0F) {
            return new FloatingHud.LyricLayout(text, new String[]{text}, 7.0F, w);
         }

         float size = 1470.0F / w;
         String[] words = text.split("\\s+");
         if (!(size >= 6.1F) && words.length >= 2) {
            String top = text;
            String bottom = "";
            float best = Float.MAX_VALUE;

            for (int i = 1; i < words.length; i++) {
               String a = String.join(" ", (CharSequence[])Arrays.copyOfRange(words, 0, i));
               String b = String.join(" ", (CharSequence[])Arrays.copyOfRange(words, i, words.length));
               float m = Math.max(Ui.width(Fonts.BOLD, a, 1.0F), Ui.width(Fonts.BOLD, b, 1.0F));
               if (m < best) {
                  best = m;
                  top = a;
                  bottom = b;
               }
            }

            size = Math.max(4.8F, Math.min(5.6F, 210.0F / Math.max(0.001F, best)));
            top = Ui.ellipsize(Fonts.BOLD, top, size, 210.0F);
            bottom = Ui.ellipsize(Fonts.BOLD, bottom, size, 210.0F);
            float rw = Math.max(Ui.width(Fonts.BOLD, top, size), Ui.width(Fonts.BOLD, bottom, size));
            return new FloatingHud.LyricLayout(text, new String[]{top, bottom}, size, Math.min(210.0F, rw));
         } else {
            size = Math.max(size, 6.1F);
            String row = Ui.ellipsize(Fonts.BOLD, text, size, 210.0F);
            return new FloatingHud.LyricLayout(text, new String[]{row}, size, Math.min(210.0F, Ui.width(Fonts.BOLD, row, size)));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Part(String key, float width, FloatingHud.Drawer drawer) {
   }

   @Environment(EnvType.CLIENT)
   private static final class PartState {
      final Spring in = FloatingHud.presence();
      Spring w;
      final Anim highlight = new Anim(0.0F, 14.0F);
      final Anim drop = new Anim(0.0F, 12.0F);
      final Anim real = new Anim(1.0F, 10.0F);
      FloatingHud.Drawer drawer;
      float x;
      float slot;
   }

   @Environment(EnvType.CLIENT)
   private static final class Roll {
      String cur = "";
      String prev = "";
      double at = -10.0;
      double last = -10.0;
      float dur = 0.3F;

      void set(String s) {
         if (!s.equals(this.cur)) {
            double now = Frame.time();
            this.dur = (float)Math.max(0.07, Math.min(0.3, (now - this.last) * 0.7));
            this.last = now;
            this.prev = this.cur.isEmpty() ? s : this.cur;
            this.cur = s;
            this.at = now;
         }
      }

      float k() {
         return Easing.outCubic((float)Math.min(1.0, (Frame.time() - this.at) / this.dur));
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Row<T> {
      final Map<Object, FloatingHud.Row<T>.Cell> cells = new LinkedHashMap();

      float layout(List<T> items, Function<T, Object> key, ToDoubleFunction<T> width, float gap, float dt) {
         for (FloatingHud.Row<T>.Cell c : this.cells.values()) {
            c.live = false;
         }

         float x = 0.0F;

         for (T it : items) {
            Object k = key.apply(it);
            FloatingHud.Row<T>.Cell c = (FloatingHud.Row.Cell)this.cells.get(k);
            if (c == null) {
               c = new FloatingHud.Row.Cell();
               c.x.snap(x);
               this.cells.put(k, c);
            }

            c.item = it;
            c.live = true;
            c.w = (float)width.applyAsDouble(it);
            c.x.target(x);
            x += c.w + gap;
         }

         Iterator<FloatingHud.Row<T>.Cell> i = this.cells.values().iterator();

         while (i.hasNext()) {
            FloatingHud.Row<T>.Cell c = (FloatingHud.Row.Cell)i.next();
            c.in.target(c.live ? 1.0F : 0.0F);
            c.in.update(dt);
            c.x.update(dt);
            if (!c.live && c.in.get() < 0.004F) {
               i.remove();
            }
         }

         return items.isEmpty() ? 0.0F : x - gap;
      }

      @Environment(EnvType.CLIENT)
      final class Cell {
         final Spring in = FloatingHud.presence();
         final Spring x = FloatingHud.springy(0.0F, 230.0F);
         final FloatingHud.Roll text = new FloatingHud.Roll();
         float bar = -1.0F;
         T item;
         float w;
         boolean live;
      }
   }
}
