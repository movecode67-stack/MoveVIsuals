package com.poppo.wifiVisuals.client.modules.ambience;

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
import com.poppo.wifiVisuals.client.gui.Previewable;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.time.LocalTime;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Ambience extends Module implements Previewable {
   private static Ambience instance;
   public final ModeSetting time = this.add(new ModeSetting("time", "custom", "vanilla", "custom", "cycle", "real").section("wifi.section.time"));
   public final NumberSetting timeOfDay = (this.add(new NumberSetting("time_of_day", 13000.0, 0.0, 23999.0, 50.0) {
      @Override
      public String format() {
         return Ambience.formatTime((long)this.d());
      }
   })).visibleIf(() -> this.mode("custom"));
   public final NumberSetting cycleSpeed = this.add(new NumberSetting("cycle_speed", 20.0, 1.0, 200.0, 1.0).unit("x")).visibleIf(() -> this.mode("cycle"));
   public final ModeSetting weather = this.add(new ModeSetting("weather", "vanilla", "vanilla", "clear", "rain", "thunder").section("wifi.section.weather"));
   public final BoolSetting skyTint = this.add(new BoolSetting("sky_tint", true).section("wifi.section.colors"));
   public final ColorSetting skyColor = this.add(new ColorSetting("sky_color", -9470465, true)).visibleIf(() -> this.skyTint.on());
   public final NumberSetting skyStrength = this.add(new NumberSetting("sky_strength", 0.45, 0.0, 1.0, 0.01)).visibleIf(() -> this.skyTint.on());
   private double cycleTime = -1.0;
   private double cycleStamp = -1.0;
   private float weatherBlend = -1.0F;
   private double weatherStamp = -1.0;
   private final float[] bar = new float[4];
   private final float[][] quick = new float[4][4];
   private final float[][] weatherBtn = new float[4][4];
   private static final long[] QUICK_TIMES = new long[]{23000L, 6000L, 12000L, 18000L};
   private static final String[] QUICK_KEYS = new String[]{"wifi.ui.time.dawn", "wifi.ui.time.noon", "wifi.ui.time.dusk", "wifi.ui.time.midnight"};
   private static final String[] WEATHERS = new String[]{"vanilla", "clear", "rain", "thunder"};
   private static final String[] WEATHER_ICONS = new String[]{"refresh", "sun", "rain", "bolt"};

   public Ambience() {
      super("ambience", Category.AMBIENCE, "clock");
      instance = this;
   }

   private boolean mode(String m) {
      return this.time.is(m);
   }

   public static Ambience get() {
      return instance;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   @Override
   public String suffix() {
      if (this.time.is("custom")) {
         return formatTime((long)this.timeOfDay.d());
      } else if (this.time.is("real")) {
         return formatTime(realTime());
      } else {
         return this.time.is("cycle") ? Lang.get("wifi.mode.cycle") : null;
      }
   }

   private static String formatTime(long t) {
      t = Math.floorMod(t, 24000L);
      long hours = (t / 1000L + 6L) % 24L;
      long minutes = t % 1000L * 60L / 1000L;
      return String.format("%02d:%02d", new Object[]{hours, minutes});
   }

   private static long realTime() {
      LocalTime now = LocalTime.now();
      double hours = now.getHour() + now.getMinute() / 60.0 + now.getSecond() / 3600.0;
      return Math.floorMod(Math.round((hours - 6.0) * 1000.0), 24000L);
   }

   public long timeOverride(long vanilla) {
      if (this.time.is("custom")) {
         return (long)this.timeOfDay.d();
      }

      if (this.time.is("real")) {
         return realTime();
      }

      if (this.time.is("cycle")) {
         double now = Frame.time();
         if (this.cycleTime < 0.0) {
            this.cycleTime = vanilla;
            this.cycleStamp = now;
         }

         this.cycleTime = this.cycleTime + Math.max(0.0, now - this.cycleStamp) * 20.0 * this.cycleSpeed.d();
         this.cycleStamp = now;
         return (long)this.cycleTime;
      } else {
         this.cycleTime = -1.0;
         return vanilla;
      }
   }

   public float rainOverride(float vanilla) {
      if (this.weather.is("vanilla")) {
         this.weatherBlend = -1.0F;
         return vanilla;
      }

      float target = this.weather.is("clear") ? 0.0F : 1.0F;
      double now = Frame.time();
      if (this.weatherBlend < 0.0F) {
         this.weatherBlend = vanilla;
         this.weatherStamp = now;
      }

      float dt = (float)Math.max(0.0, Math.min(0.25, now - this.weatherStamp));
      this.weatherStamp = now;
      this.weatherBlend = this.weatherBlend + (target - this.weatherBlend) * Math.min(1.0F, dt * 0.8F);
      return this.weatherBlend;
   }

   public float thunderOverride(float vanilla) {
      if (this.weather.is("vanilla")) {
         return vanilla;
      } else {
         return this.weather.is("thunder") ? Math.max(0.0F, this.weatherBlend) : 0.0F;
      }
   }

   public int tintSky(int vanilla) {
      return !this.skyTint.on() ? vanilla : Colors.lerp(vanilla, this.skyColor.color(0.2F) | 0xFF000000, this.skyStrength.f());
   }

   @Override
   public float previewHeight(float width) {
      return 124.0F;
   }

   private long shownTime() {
      long world = mc.world != null ? mc.world.getTimeOfDay() : 6000L;

      long t = switch ((String)this.time.get()) {
         case "custom" -> (long)this.timeOfDay.d();
         case "real" -> realTime();
         case "cycle" -> this.cycleTime >= 0.0 ? (long)this.cycleTime : (long)(Frame.time() * 20.0 * this.cycleSpeed.d());
         default -> world;
      };
      return Math.floorMod(t, 24000L);
   }

   private float shownRain() {
      return switch ((String)this.weather.get()) {
         case "clear" -> 0.0F;
         case "rain", "thunder" -> 1.0F;
         default -> mc.world != null ? mc.world.getRainGradient(1.0F) : 0.0F;
      };
   }

   private boolean shownThunder() {
      return this.weather.is("thunder") ? true : this.weather.is("vanilla") && mc.world != null && mc.world.getThunderGradient(1.0F) > 0.5F;
   }

   @Override
   public void drawPreview(DrawContext ctx, float x, float y, float w, float h) {
      double now = Frame.time();
      long t = this.shownTime();
      float rain = this.shownRain();
      boolean thunder = this.shownThunder();
      float barH = 26.0F;
      float sh = h - barH - 4.0F;
      double ang = t / 24000.0 * Math.PI * 2.0;
      float elev = (float)Math.sin(ang);
      float day = Easing.smooth(Easing.clamp01((elev + 0.18F) / 0.42F));
      float twilight = (float)Math.exp(-(elev / 0.22F) * (elev / 0.22F));
      int top = Colors.lerp(-16513521, -12881960, day);
      int bottom = Colors.lerp(-15788496, -6502667, day);
      bottom = Colors.lerp(bottom, -30132, twilight * 0.75F);
      top = Colors.lerp(top, -10863478, twilight * 0.35F);
      if (this.skyTint.on()) {
         int tint = this.skyColor.color(0.2F) | 0xFF000000;
         top = Colors.lerp(top, tint, this.skyStrength.f() * 0.6F * (0.3F + 0.7F * day));
         bottom = Colors.lerp(bottom, tint, this.skyStrength.f() * 0.35F * (0.3F + 0.7F * day));
      }

      int grey = Colors.lerp(-15328734, -9735296, day);
      top = Colors.lerp(top, grey, rain * 0.75F);
      bottom = Colors.lerp(bottom, Colors.brightness(grey, 1.25F), rain * 0.7F);
      Ui.pushScissor(ctx, x, y, w, sh);
      Ui.gradV(ctx, x, y, w, sh, 0.0F, top, bottom);
      float starA = (1.0F - day) * (1.0F - rain);
      if (starA > 0.02F) {
         for (int i = 0; i < 46; i++) {
            float sx = x + hash(i, 1) * w;
            float sy = y + hash(i, 2) * sh * 0.75F;
            float tw = 0.55F + 0.45F * (float)Math.sin(now * (1.5 + hash(i, 3) * 2.0) + i);
            float r = 0.35F + hash(i, 4) * 0.55F;
            Ui.circle(ctx, sx, sy, r, Colors.withAlpha(16777215, starA * tw * 0.9F));
         }
      }

      float cx = x + w / 2.0F;
      float horizon = y + sh - 14.0F;
      float rx = w * 0.42F;
      float ry = sh - 22.0F;
      float sunX = cx - (float)Math.cos(ang) * rx;
      float sunY = horizon - (float)Math.sin(ang) * ry;
      float moonX = cx + (float)Math.cos(ang) * rx;
      float moonY = horizon + (float)Math.sin(ang) * ry;

      for (int i = 0; i <= 24; i++) {
         double a = i / 24.0 * Math.PI;
         Ui.circle(ctx, cx - (float)Math.cos(a) * rx, horizon - (float)Math.sin(a) * ry, 0.45F, 587202559);
      }

      float clouded = 1.0F - rain * 0.7F;
      if (sunY < horizon + 6.0F) {
         int sunC = Colors.lerp(-5720, -26036, twilight);
         Ui.circleGlow(ctx, sunX, sunY, 6.0F, 26.0F, Colors.withAlpha(sunC, 0.35F * clouded));
         Ui.circle(ctx, sunX, sunY, 5.5F, Colors.withAlpha(sunC, clouded));
      }

      if (moonY < horizon + 6.0F) {
         Ui.circleGlow(ctx, moonX, moonY, 4.0F, 16.0F, Colors.withAlpha(-3153665, 0.25F * clouded));
         Ui.circle(ctx, moonX, moonY, 4.5F, Colors.withAlpha(-1380097, clouded));
         Ui.circle(ctx, moonX + 1.8F, moonY - 1.2F, 3.9F, Colors.withAlpha(Colors.lerp(top, bottom, 0.4F), clouded));
      }

      int clouds = 4 + Math.round(rain * 5.0F);

      for (int i = 0; i < clouds; i++) {
         float speed = 3.0F + hash(i, 7) * 4.0F;
         float cxw = (float)((hash(i, 5) * (w + 60.0F) + now * speed) % (w + 60.0F)) - 30.0F;
         float cyw = y + 8.0F + hash(i, 6) * sh * 0.45F;
         float s = 6.0F + hash(i, 8) * 7.0F;
         int cc = Colors.lerp(Colors.lerp(-14012088, -722945, day), Colors.lerp(-15065561, -7695972, day), rain);
         float ca = (0.55F + 0.35F * rain) * (!(rain > 0.3F) && i >= 4 ? 0.0F : 1.0F);

         for (int k = 0; k < 3; k++) {
            Ui.circle(ctx, x + cxw + k * s * 0.8F, cyw + (k == 1 ? -s * 0.35F : 0.0F), s * (k == 1 ? 0.75F : 0.55F), Colors.withAlpha(cc, ca));
         }
      }

      int hillFar = Colors.lerp(-16051680, -11629995, day * (1.0F - rain * 0.4F));
      int hillNear = Colors.lerp(-16315628, -12947392, day * (1.0F - rain * 0.4F));
      Ui.circle(ctx, x + w * 0.2F, horizon + 52.0F, 60.0F, hillFar);
      Ui.circle(ctx, x + w * 0.78F, horizon + 58.0F, 68.0F, hillFar);
      Ui.circle(ctx, x + w * 0.5F, horizon + 78.0F, 84.0F, hillNear);
      if (rain > 0.05F) {
         int drops = Math.round(70.0F * rain);

         for (int i = 0; i < drops; i++) {
            float fall = (float)((hash(i, 11) + now * (1.4 + hash(i, 12) * 0.6)) % 1.0);
            float dx = x + hash(i, 13) * (w + 20.0F) - 10.0F + fall * 6.0F;
            float dy = y + fall * (sh + 10.0F) - 8.0F;
            Ui.line(ctx, dx, dy, dx + 1.6F, dy + 6.0F, 0.6F, Colors.withAlpha(-3153675, 0.55F * rain));
         }
      }

      if (thunder) {
         double slot = Math.floor(now / 2.6);
         float since = (float)(now - slot * 2.6);
         if (hash((int)slot, 21) > 0.35F && since < 0.35F) {
            float flash = 1.0F - since / 0.35F;
            Ui.rect(ctx, x, y, w, sh, 0.0F, Colors.withAlpha(-1, 0.35F * flash));
            float bx = x + w * (0.2F + hash((int)slot, 22) * 0.6F);
            float by = y;

            for (int k = 0; k < 6; k++) {
               float nx = bx + (hash((int)slot * 7 + k, 23) - 0.5F) * 14.0F;
               float ny = by + sh * 0.13F;
               Ui.line(ctx, bx, by, nx, ny, 1.4F, Colors.withAlpha(-1446145, flash));
               bx = nx;
               by = ny;
            }
         }
      }

      Ui.textMid(ctx, Fonts.BOLD, formatTime(t), x + 8.0F, y + 12.0F, 11.0F, -1);

      String how = switch ((String)this.time.get()) {
         case "custom" -> Lang.get("wifi.ui.time.custom");
         case "cycle" -> Lang.get("wifi.mode.cycle") + " · " + this.cycleSpeed.format();
         case "real" -> Lang.get("wifi.ui.time.real");
         default -> Lang.get("wifi.ui.time.game");
      };
      Ui.textMid(ctx, Fonts.REGULAR, how, x + 8.0F, y + 24.0F, 5.6F, -855638017);
      float qx = x + w - 6.0F;

      for (int i = QUICK_TIMES.length - 1; i >= 0; i--) {
         String label = Lang.get(QUICK_KEYS[i]);
         float qw = Ui.width(Fonts.BOLD, label, 5.4F) + 9.0F;
         qx -= qw;
         boolean on = this.time.is("custom") && Math.abs(this.timeOfDay.d() - QUICK_TIMES[i]) < 1.0;
         Ui.rect(ctx, qx, y + 5.0F, qw, 11.0F, 5.5F, on ? -419430401 : 1712330276);
         Ui.textCenter(ctx, Fonts.BOLD, label, qx + qw / 2.0F, y + 10.5F, 5.4F, on ? -15722972 : -1);
         this.quick[i][0] = qx;
         this.quick[i][1] = y + 5.0F;
         this.quick[i][2] = qw;
         this.quick[i][3] = 11.0F;
         qx -= 3.0F;
      }

      Ui.popScissor(ctx);
      float by = y + sh + 4.0F;
      float bh = barH;
      float bw = w - 68.0F - 10.0F;
      float bx = x;
      Ui.rect(ctx, bx, by, bw, bh, 6.0F, 1073741824);
      float tx = bx + 6.0F;
      float tw = bw - 12.0F;
      float ty = by + 7.0F;
      float th = 6.0F;
      int[] stops = new int[]{-16117724, -16117724, -26020, -8407310, -8407310, -30132, -16117724, -16117724};
      float[] at = new float[]{0.0F, 0.2F, 0.26F, 0.33F, 0.7F, 0.77F, 0.83F, 1.0F};

      for (int i = 0; i < stops.length - 1; i++) {
         float x0 = tx + tw * at[i];
         float x1 = tx + tw * at[i + 1];
         Ui.gradH(ctx, x0, ty, x1 - x0, th, 0.0F, stops[i], stops[i + 1]);
      }

      Ui.stroke(ctx, tx, ty, tw, th, 2.0F, 1.0F, 822083583);

      for (int hr = 0; hr <= 24; hr += 6) {
         float hx = tx + tw * hr / 24.0F;
         Ui.rect(ctx, hx - 0.3F, ty + th + 1.0F, 0.6F, 2.0F, 0.0F, 1627389951);
         Ui.textCenter(ctx, Fonts.REGULAR, hr % 24 + ":00", Math.max(tx + 6.0F, Math.min(tx + tw - 6.0F, hx)), ty + th + 7.0F, 4.4F, -1711276033);
      }

      float hour = ((float)t / 1000.0F + 6.0F) % 24.0F;
      float mx = tx + tw * hour / 24.0F;
      Ui.circleGlow(ctx, mx, ty + th / 2.0F, 3.0F, 6.0F, 1728053247);
      Ui.circle(ctx, mx, ty + th / 2.0F, 3.2F, -1);
      this.bar[0] = tx;
      this.bar[1] = by;
      this.bar[2] = tw;
      this.bar[3] = bh;
      float wx = bx + bw + 6.0F;

      for (int i = 0; i < WEATHERS.length; i++) {
         boolean on = this.weather.is(WEATHERS[i]);
         float ex = wx + i * 17.0F;
         Ui.rect(ctx, ex, by + 4.0F, 15.0F, 18.0F, 5.0F, on ? -419430401 : 1073741824);
         Ui.icon(ctx, WEATHER_ICONS[i], ex + 3.5F, by + 9.0F, 8.0F, on ? -15722972 : -855638017);
         this.weatherBtn[i][0] = ex;
         this.weatherBtn[i][1] = by + 4.0F;
         this.weatherBtn[i][2] = 15.0F;
         this.weatherBtn[i][3] = 18.0F;
      }
   }

   @Override
   public boolean mouseClicked(float mx, float my) {
      if (inside(this.bar, mx, my, 2.0F)) {
         float k = Easing.clamp01((mx - this.bar[0]) / Math.max(1.0F, this.bar[2]));
         long ticks = Math.floorMod(Math.round(k * 24000.0F) + 18000L, 24000L);
         this.timeOfDay.set((double)(Math.round(ticks / 50.0) * 50L));
         this.time.set("custom");
         return true;
      }

      for (int i = 0; i < this.quick.length; i++) {
         if (inside(this.quick[i], mx, my, 1.0F)) {
            this.timeOfDay.set((double)QUICK_TIMES[i]);
            this.time.set("custom");
            return true;
         }
      }

      for (int i = 0; i < this.weatherBtn.length; i++) {
         if (inside(this.weatherBtn[i], mx, my, 1.0F)) {
            this.weather.set(WEATHERS[i]);
            return true;
         }
      }

      return false;
   }

   private static boolean inside(float[] r, float mx, float my, float pad) {
      return r[2] > 0.0F && mx >= r[0] - pad && mx <= r[0] + r[2] + pad && my >= r[1] - pad && my <= r[1] + r[3] + pad;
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
}
