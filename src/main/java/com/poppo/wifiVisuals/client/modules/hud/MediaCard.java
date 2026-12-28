package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.hud.CoverArt;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudClicks;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.lyrics.MediaWatcher;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class MediaCard extends HudModule implements HudClicks.Clickable {
   private static final float DOCK_TITLE_SIZE = 6.8F;
   private static final float DOCK_TITLE_MAX = 80.0F;
   private static final float DOCK_MINI_MAX = 90.0F;
   private static final float DOCK_TITLE_LEAD = 12.0F;
   private static final float DOCK_MINI_LEAD = 18.0F;
   private static final float DOCK_CONTROLS_WIDTH = 54.0F;
   public final ModeSetting source = this.add(new ModeSetting("source", "any_player", "spotify", "any_player").section("wifi.section.content"));
   public final BoolSetting compact = this.add(new BoolSetting("compact", false));
   public final BoolSetting compactWhenIdle = this.add(new BoolSetting("compact_when_idle", false)).visibleIf(() -> !this.compact.on());
   public final ModeSetting compactLayout = this.add(
         new ModeSetting("compact_layout", "media_mini", "media_mini", "media_cover", "media_controls", "media_title")
      )
      .visibleIf(() -> this.compact.on() || this.compactWhenIdle.on());
   public final BoolSetting progress = this.add(new BoolSetting("progress", true));
   public final BoolSetting bars = this.add(new BoolSetting("bars", true));
   private static final float FULL_WIDTH = 197.0F;
   private final MediaWatcher media = MediaWatcher.shared();
   private final float[] buttonX = new float[3];
   private final float[] buttonR = new float[3];
   private final MediaCard.FittedText fullTitle = new MediaCard.FittedText();
   private final MediaCard.FittedText fullArtist = new MediaCard.FittedText();
   private final MediaCard.FittedText miniTitle = new MediaCard.FittedText();
   private final MediaCard.FittedText dockTitle = new MediaCard.FittedText();
   private float buttonY;
   private boolean small;

   public MediaCard() {
      super("media_card", "music", 1, 6.0F, 40.0F);
      this.usePanelStyle();
   }

   @Override
   public void onTick() {
      this.media.keepRunning();
   }

   MediaWatcher.Track track() {
      return this.media.current(this.source.is("spotify"));
   }

   @Override
   public boolean shouldRender() {
      return this.track() != null;
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      float[] mouse = !editor && HudClicks.active() && this.compactWhenIdle.on() ? HudClicks.mouse(this) : null;
      boolean over = mouse != null && Ui.hover(mouse[0], mouse[1], 0.0F, 0.0F, this.width, this.height);
      this.small = this.compact.on() || this.compactWhenIdle.on() && !over;
      this.size(this.small ? this.compactWidth() : 197.0F, this.small ? this.compactHeight() : this.dockHeight());
   }

   @Override
   public void draw(DrawContext ctx, float delta, boolean editor) {
      MediaWatcher.Track track = this.track();
      if (track != null || editor) {
         CoverArt.update(track);
         float[] mouse = !editor && HudClicks.active() ? HudClicks.mouse(this) : null;
         if (this.small) {
            this.drawCompact(ctx, track, mouse);
         } else {
            this.drawExpanded(ctx, track, mouse);
         }
      }
   }

   boolean compactSlot() {
      return this.compact.on() || this.compactWhenIdle.on();
   }

   float dockWidth() {
      return 197.0F;
   }

   float dockHeight() {
      return this.progress.on() ? 74.0F : 61.0F;
   }

   float compactSlotWidth(MediaWatcher.Track track) {
      return switch ((String)this.compactLayout.get()) {
         case "media_cover" -> 15.0F;
         case "media_controls" -> 54.0F;
         case "media_title" -> 12.0F + this.dockTextWidth(track, 80.0F);
         default -> 18.0F + this.dockTextWidth(track, 90.0F);
      };
   }

   private float dockTextWidth(MediaWatcher.Track track, float limit) {
      this.fitDockTitle(track, limit);
      return this.dockTitle.measuredWidth(Fonts.BOLD);
   }

   private String fitDockTitle(MediaWatcher.Track track, float limit) {
      return this.dockTitle.fit(Fonts.BOLD, title(track).strip(), 6.8F, limit);
   }

   void drawDockedSlot(DrawContext ctx, MediaWatcher.Track track, float x, float cy) {
      switch ((String)this.compactLayout.get()) {
         case "media_cover":
            cover(ctx, track, x, cy - 7.0F, 14.0F, 4.0F);
            break;
         case "media_controls":
            Ui.icon(ctx, "prev", x + 5.0F, cy - 4.0F, 8.0F, -4342339);
            Ui.icon(ctx, playing(track) ? "pause" : "play", x + 22.5F, cy - 4.5F, 9.0F, Theme.accent(0.0F));
            Ui.icon(ctx, "next", x + 41.0F, cy - 4.0F, 8.0F, -4342339);
            break;
         default:
            boolean mini = this.compactLayout.is("media_mini");
            if (mini) {
               cover(ctx, track, x, cy - 7.0F, 14.0F, 4.0F);
            } else {
               Ui.icon(ctx, "music", x, cy - 4.5F, 9.0F, Theme.accent(0.0F));
            }

            float lead = mini ? 18.0F : 12.0F;
            Ui.textMid(ctx, Fonts.BOLD, this.fitDockTitle(track, mini ? 90.0F : 80.0F), x + lead, cy, 6.8F, -1184275);
      }
   }

   boolean clickDockedSlot(float x) {
      return this.compactLayout.is("media_controls") && !(x < 0.0F) && !(x >= 54.0F) && this.track() != null ? this.transport((int)(x / 18.0F)) : false;
   }

   void drawDocked(DrawContext ctx, MediaWatcher.Track track, float[] mouse) {
      this.drawExpanded(ctx, track, mouse);
   }

   private float compactWidth() {
      return switch ((String)this.compactLayout.get()) {
         case "media_cover" -> 34.0F;
         case "media_controls" -> 82.0F;
         case "media_title" -> 119.0F;
         default -> 132.0F;
      };
   }

   private float compactHeight() {
      return switch ((String)this.compactLayout.get()) {
         case "media_cover" -> 34.0F;
         case "media_controls", "media_title" -> 22.0F;
         default -> 31.0F;
      };
   }

   private void drawCompact(DrawContext ctx, MediaWatcher.Track track, float[] mouse) {
      Arrays.fill(this.buttonR, 0.0F);
      float w = this.compactWidth();
      float h = this.compactHeight();
      this.panel(ctx, w, h, 7.5F);
      switch ((String)this.compactLayout.get()) {
         case "media_cover":
            cover(ctx, track, 4.0F, 4.0F, 26.0F, 5.5F);
            Ui.circle(ctx, 27.0F, 27.0F, 2.2F, playing(track) ? Theme.accent(0.25F) : -6842473);
            break;
         case "media_controls":
            this.controls(ctx, track, w * 0.5F, h * 0.5F, 23.0F, mouse);
            break;
         case "media_title":
            Ui.icon(ctx, "music", 7.0F, 6.5F, 9.0F, Theme.accent(0.0F));
            Ui.textMid(ctx, Fonts.BOLD, this.miniTitle.fit(Fonts.BOLD, title(track), 7.4F, w - 28.0F), 21.0F, h * 0.5F, 7.4F, -1184275);
            break;
         default:
            cover(ctx, track, 5.0F, 5.0F, 21.0F, 5.0F);
            Ui.textMid(ctx, Fonts.BOLD, this.miniTitle.fit(Fonts.BOLD, title(track), 7.8F, w - 61.0F), 32.0F, 11.5F, 7.8F, -1184275);
            Ui.textMid(ctx, Fonts.REGULAR, this.fullArtist.fit(Fonts.REGULAR, artist(track), 6.0F, w - 61.0F), 32.0F, 21.0F, 6.0F, -6842473);
            this.buttonY = h / 2.0F;
            this.button(ctx, 1, w - 13.5F, 6.8F, playing(track) ? "pause" : "play", track == null ? null : mouse);
      }
   }

   private void drawExpanded(DrawContext ctx, MediaWatcher.Track track, float[] mouse) {
      Arrays.fill(this.buttonR, 0.0F);
      float w = 197.0F;
      float h = this.dockHeight();
      this.panel(ctx, w, h, 10.0F);
      cover(ctx, track, 8.0F, 8.0F, 39.0F, 6.5F);
      float room = w - 66.0F - (this.bars.on() ? 14.0F : 0.0F);
      Ui.textMid(ctx, Fonts.BOLD, this.fullTitle.fit(Fonts.BOLD, title(track), 9.3F, room), 57.0F, 18.0F, 9.3F, -1184275);
      Ui.textMid(ctx, Fonts.REGULAR, this.fullArtist.fit(Fonts.REGULAR, artist(track), 6.8F, w - 66.0F), 57.0F, 32.0F, 6.8F, -6842473);
      if (this.bars.on()) {
         double time = System.nanoTime() * 1.0E-9;

         for (int i = 0; i < 3; i++) {
            float length = playing(track) ? 2.0F + 4.0F * (float)Math.abs(Math.sin(time * (5.0F + i) + i * 2.0F)) : 2.0F;
            Ui.rect(ctx, w - 16.0F + i * 3, 18.0F - length / 2.0F, 1.6F, length, 0.8F, Theme.accent(i / 3.0F));
         }
      }

      this.controls(ctx, track, 122.0F, h - (this.progress.on() ? 25.0F : 12.0F), 20.0F, mouse);
      if (this.progress.on()) {
         drawProgress(ctx, track, w, h);
      }
   }

   private void panel(DrawContext ctx, float w, float h, float radius) {
      if (this.liquidGlass()) {
         Glass.panel(ctx, 0.0F, 0.0F, w, h, radius, true, true);
      } else {
         float opacity = Theme.glassOpacity();
         int tint = Colors.lerp(-14803426, Theme.accent(0.1F), 0.09F);
         Ui.gradV(ctx, 0.0F, 0.0F, w, h, radius, Colors.withAlpha(tint, 0.91F * opacity), Colors.withAlpha(986895, 0.95F * opacity));
         Ui.stroke(ctx, 0.0F, 0.0F, w, h, radius, 0.65F, Colors.withAlpha(13290186, 0.19F));
      }
   }

   private static void cover(DrawContext ctx, MediaWatcher.Track track, float x, float y, float size, float radius) {
      if (track != null && !track.art().isEmpty() && CoverArt.has()) {
         CoverArt.draw(ctx, x, y, size, Ui.alpha());
      } else {
         Ui.gradH(ctx, x, y, size, size, radius, Theme.accent(0.08F), Theme.accent(0.58F));
         Ui.icon(ctx, "music", x + size * 0.28F, y + size * 0.28F, size * 0.44F, -1);
      }
   }

   private void controls(DrawContext ctx, MediaWatcher.Track track, float mid, float y, float step, float[] mouse) {
      this.buttonY = y;
      if (track == null) {
         mouse = null;
      }

      this.button(ctx, 0, mid - step, 6.0F, "prev", mouse);
      this.button(ctx, 1, mid, 7.6F, playing(track) ? "pause" : "play", mouse);
      this.button(ctx, 2, mid + step, 6.0F, "next", mouse);
   }

   private void button(DrawContext ctx, int i, float x, float r, String icon, float[] mouse) {
      this.buttonX[i] = x;
      this.buttonR[i] = mouse == null ? 0.0F : r + 1.7F;
      boolean hover = mouse != null && Ui.hover(mouse[0], mouse[1], x - r - 1.7F, this.buttonY - r - 1.7F, 2.0F * (r + 1.7F), 2.0F * (r + 1.7F));
      if (i == 1) {
         Ui.circle(ctx, x, this.buttonY, r, hover ? Colors.mixWhite(Theme.accent(0.0F), 0.22F) : Theme.accent(0.0F));
      } else if (hover) {
         Ui.circle(ctx, x, this.buttonY, r, 687865855);
      }

      Ui.icon(ctx, icon, x - 4.0F, this.buttonY - 4.0F, 8.0F, i != 1 && !hover ? -4342339 : -1);
   }

   private static void drawProgress(DrawContext ctx, MediaWatcher.Track track, float w, float h) {
      boolean timed = track != null && track.durMs() > 0L;
      long position = timed ? track.positionNow() : 0L;
      float y = h - 8.0F;
      float x = 30.0F;
      float length = w - 60.0F;
      Ui.rect(ctx, x, y - 1.1F, length, 2.2F, 1.1F, 637534207);
      if (timed && position > 0L) {
         float fill = length * Math.min(1.0F, (float)position / (float)track.durMs());
         Ui.gradH(ctx, x, y - 1.1F, fill, 2.2F, 1.1F, Theme.accent(0.0F), Theme.accent(0.5F));
      }

      Ui.textMid(ctx, Fonts.REGULAR, time(position), 8.0F, y, 5.8F, -4342339);
      Ui.textRight(ctx, Fonts.REGULAR, timed ? time(track.durMs()) : "—", w - 8.0F, y, 5.8F, -6842473);
   }

   @Override
   public boolean click(float x, float y) {
      if (this.track() == null) {
         return false;
      }

      for (int i = 0; i < 3; i++) {
         float r = this.buttonR[i];
         if (r > 0.0F && Math.abs(x - this.buttonX[i]) < r && Math.abs(y - this.buttonY) < r) {
            return this.transport(i);
         }
      }

      return false;
   }

   private boolean transport(int button) {
      switch (button) {
         case 0:
            this.media.previous();
            break;
         case 1:
            this.media.togglePlay();
            break;
         case 2:
            this.media.next();
            break;
         default:
            return false;
      }

      return true;
   }

   private static String title(MediaWatcher.Track track) {
      return track == null ? Lang.get("wifi.hud.track_title") : track.title();
   }

   private static String artist(MediaWatcher.Track track) {
      return track == null ? Lang.get("wifi.hud.track_artist") : track.artist();
   }

   private static boolean playing(MediaWatcher.Track track) {
      return track == null || track.playing();
   }

   private static String time(long ms) {
      long s = Math.max(0L, ms / 1000L);
      long seconds = s % 60L;
      return s / 60L + ":" + (seconds < 10L ? "0" : "") + seconds;
   }

   @Environment(EnvType.CLIENT)
   private static final class FittedText {
      private String input;
      private String fitted;
      private float width;
      private float size;
      private float measured = -1.0F;

      String fit(SdfFont font, String text, float fontSize, float room) {
         if (!text.equals(this.input) || this.width != room || this.size != fontSize) {
            this.input = text;
            this.width = room;
            this.size = fontSize;
            this.fitted = Ui.ellipsize(font, text, this.size, this.width);
            this.measured = -1.0F;
         }

         return this.fitted;
      }

      float measuredWidth(SdfFont font) {
         if (this.measured < 0.0F) {
            this.measured = Ui.width(font, this.fitted, this.size);
         }

         return Math.min(this.width, this.measured);
      }
   }
}
