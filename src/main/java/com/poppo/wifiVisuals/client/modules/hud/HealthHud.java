package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.Previewable;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class HealthHud extends HudModule implements Previewable {
   public final BoolSetting hearts = this.add(new BoolSetting("hearts", true).section("wifi.section.content"));
   public final BoolSetting number = this.add(new BoolSetting("number", true));
   public final ModeSetting text = this.add(new ModeSetting("text", "hp", "hp", "hearts_num", "percent")).visibleIf(this.number::on);
   public final BoolSetting showMax = this.add(new BoolSetting("show_max", false)).visibleIf(() -> this.number.on() && !this.text.is("percent"));
   public final ModeSetting side = this.add(new ModeSetting("side", "right", "right", "left")).visibleIf(() -> this.number.on() && this.hearts.on());
   public final ModeSetting numberColor = this.add(new ModeSetting("number_color", "white", "white", "health")).visibleIf(this.number::on);
   public final BoolSetting absorption = this.add(new BoolSetting("absorption", true).section("wifi.section.details"));
   public final BoolSetting blink = this.add(new BoolSetting("blink", true));
   public final BoolSetting shake = this.add(new BoolSetting("shake", true));
   private static final int GOLD = -11702;
   private static final Map<String, Identifier> SPRITES = new HashMap();
   private final HealthHud.State live = new HealthHud.State();
   private final HealthHud.State demo = new HealthHud.State();
   private WeakReference<LivingEntity> lastSubject = new WeakReference(null);

   public HealthHud() {
      this("health_hud", 24.0F);
   }

   protected HealthHud(String id, float y) {
      super(id, "heart", 6, 0.0F, y);
   }

   protected LivingEntity subject() {
      return mc.player;
   }

   @Override
   public boolean shouldRender() {
      return mc.player != null && !mc.player.isSpectator() && this.subject() != null;
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      LivingEntity p = this.subject();
      if (p != null || editor) {
         float hp = p == null ? 14.0F : p.getHealth();
         float max = p == null ? 20.0F : p.getMaxHealth();
         float abs = p == null ? 4.0F : p.getAbsorptionAmount();
         float[] bounds = this.measure(max, abs, this.label(hp, max, abs));
         this.size(bounds[0], bounds[1]);
      }
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      LivingEntity p = this.subject();
      long now = System.currentTimeMillis();
      if (p == null) {
         if (editor) {
            float[] wh = this.render(ctx, this.demo, 14.0F, 20.0F, 4.0F, "", false, false, now);
            this.size(wh[0], wh[1]);
         }
      } else {
         float hp = p.getHealth();
         if (p != this.lastSubject.get()) {
            this.live.health = -1;
            this.live.blinkUntil = 0L;
            this.lastSubject = new WeakReference(p);
         }

         this.live.update(MathHelper.ceil(hp), now);
         boolean hardcore = p instanceof PlayerEntity && mc.world != null && mc.world.method_28104().isHardcore();
         float[] wh = this.render(ctx, this.live, hp, p.getMaxHealth(), p.getAbsorptionAmount(), heartType(p), hardcore, p.hasStatusEffect(StatusEffects.field_5924), now);
         this.size(wh[0], wh[1]);
      }
   }

   private static String heartType(LivingEntity p) {
      if (p.hasStatusEffect(StatusEffects.field_5899)) {
         return "poisoned_";
      } else if (p.hasStatusEffect(StatusEffects.field_5920)) {
         return "withered_";
      } else {
         return p.isFrozen() ? "frozen_" : "";
      }
   }

   @Override
   public float previewHeight(float width) {
      return 70.0F;
   }

   @Override
   public void drawPreview(DrawContext ctx, float x, float y, float w, float h) {
      float t = (float)(Frame.time() % 6.0);
      float hp = t < 1.0F ? 20.0F : (t < 2.2F ? 13.0F : (t < 3.0F ? 7.0F : Math.min(20.0F, 7.0F + (t - 3.0F) * 6.0F)));
      float abs = t > 3.0F && t < 5.4F ? 4.0F : 0.0F;
      long now = System.currentTimeMillis();
      this.demo.update(MathHelper.ceil(hp), now);
      float[] size = this.measure(20.0F, this.absorption.on() ? 4.0F : 0.0F, this.label(20.0F, 20.0F, 4.0F));
      float s = Math.min(3.0F, Math.min((w - 20.0F) / size[0], (h - 10.0F) / size[1]));
      Ui.push(ctx);
      Ui.translate(ctx, x + (w - size[0] * s) / 2.0F, y + (h - size[1] * s) / 2.0F);
      Ui.scale(ctx, s, s);
      this.render(ctx, this.demo, hp, 20.0F, abs, "", false, t > 3.0F && hp < 20.0F, now);
      Ui.pop(ctx);
   }

   private int healthHearts(float max) {
      return Math.max(1, MathHelper.ceil(max / 2.0F));
   }

   private int absorptionHearts(float abs) {
      return this.absorption.on() && abs > 0.0F ? MathHelper.ceil(abs / 2.0F) : 0;
   }

   private static int rowHeight(int rows) {
      return rows <= 1 ? 10 : Math.max(10 - (rows - 2), 3);
   }

   private float[] measure(float max, float abs, String label) {
      int textW = this.number.on() ? mc.textRenderer.getWidth(label) : 0;
      if (!this.hearts.on()) {
         return new float[]{12 + textW, 9.0F};
      }

      int total = this.healthHearts(max) + this.absorptionHearts(abs);
      int rows = MathHelper.ceil(total / 10.0F);
      float heartsW = (Math.min(10, total) - 1) * 8 + 9;
      return new float[]{heartsW + (textW > 0 ? textW + 3 : 0), 9 + (rows - 1) * rowHeight(rows)};
   }

   private float[] render(DrawContext ctx, HealthHud.State st, float hpF, float max, float abs, String type, boolean hardcore, boolean regen, long now) {
      String label = this.label(hpF, max, abs);
      float[] size = this.measure(max, abs, label);
      boolean blinking = this.blink.on() && st.blinking(now);
      int textW = this.number.on() ? mc.textRenderer.getWidth(label) : 0;
      boolean numberLeft = this.number.on() && this.side.is("left") && this.hearts.on();
      int hx = numberLeft ? textW + 3 : 0;
      if (!this.hearts.on()) {
         sprite(ctx, container(hardcore, false), 0, 0);
         sprite(ctx, heart(type, hardcore, hpF < max * 0.5F && hpF > 0.0F, false), 0, 0);
         this.drawNumber(ctx, label, hpF, max, abs, 12, 1);
         return size;
      }

      int health = MathHelper.ceil(hpF);
      int lost = Math.max(st.lost, health);
      int healthHearts = this.healthHearts(max);
      int absHearts = this.absorptionHearts(abs);
      int total = healthHearts + absHearts;
      int rows = MathHelper.ceil(total / 10.0F);
      int rowH = rowHeight(rows);
      int absAmount = MathHelper.ceil(abs);
      int tick = (int)(Frame.time() * 20.0);
      int regenIndex = regen ? tick % MathHelper.ceil(max + 5.0F) : -1;
      boolean low = this.shake.on() && hpF + abs <= 4.0F;

      for (int i = 0; i < total; i++) {
         int x = hx + i % 10 * 8;
         int y = i / 10 * rowH;
         if (low) {
            y += Math.floorMod(tick * 312871 + i * 7919 >> 4, 2);
         }

         if (i == regenIndex) {
            y -= 2;
         }

         sprite(ctx, container(hardcore, blinking), x, y);
         if (i < healthHearts) {
            if (blinking && i * 2 < lost) {
               sprite(ctx, heart(type, hardcore, i * 2 + 1 == lost, true), x, y);
            }

            if (i * 2 < health) {
               sprite(ctx, heart(type, hardcore, i * 2 + 1 == health, false), x, y);
            }
         } else {
            int j = i - healthHearts;
            boolean half = j * 2 + 1 == absAmount;
            sprite(ctx, heart(type.equals("withered_") ? type : "absorbing_", hardcore, half, false), x, y);
         }
      }

      if (this.number.on()) {
         int nx = numberLeft ? 0 : hx + (Math.min(10, total) - 1) * 8 + 9 + 3;
         this.drawNumber(ctx, label, hpF, max, abs, nx, 1);
      }

      return size;
   }

   private void drawNumber(DrawContext ctx, String label, float hp, float max, float abs, int x, int y) {
      String main = label;
      String extra = "";
      int plus = label.indexOf(" +");
      if (plus >= 0) {
         main = label.substring(0, plus);
         extra = label.substring(plus);
      }

      int color = -1;
      if (this.numberColor.is("health")) {
         float f = Math.max(0.0F, Math.min(1.0F, hp / Math.max(1.0F, max)));
         color = f > 0.5F ? Colors.lerp(-8080, -8589174, (f - 0.5F) * 2.0F) : Colors.lerp(-45730, -8080, f * 2.0F);
      }

      ctx.drawTextWithShadow(mc.textRenderer, main, x, y, color);
      if (!extra.isEmpty()) {
         ctx.drawTextWithShadow(mc.textRenderer, extra, x + mc.textRenderer.getWidth(main), y, -11702);
      }
   }

   private String label(float hp, float max, float abs) {
      String s;
      if (this.text.is("percent")) {
         s = Math.round(hp / Math.max(1.0F, max) * 100.0F) + "%";
      } else {
         boolean hearts = this.text.is("hearts_num");
         s = fmt(hearts ? hp / 2.0F : hp);
         if (this.showMax.on()) {
            s = s + "/" + fmt(hearts ? max / 2.0F : max);
         }
      }

      if (this.absorption.on() && abs > 0.05F) {
         s = s + " +" + fmt(this.text.is("hearts_num") ? abs / 2.0F : abs);
      }

      return s;
   }

   private static String fmt(float v) {
      float r = Math.round(v * 2.0F) / 2.0F;
      return Math.abs(r - Math.round(r)) < 0.01F ? String.valueOf(Math.round(r)) : String.format(Locale.ROOT, "%.1f", new Object[]{r});
   }

   private static void sprite(DrawContext ctx, Identifier id, int x, int y) {
      Gui.sprite(ctx, id, x, y, 9, 9);
   }

   private static Identifier heart(String type, boolean hardcore, boolean half, boolean blinking) {
      return sprite(type + (hardcore ? "hardcore_" : "") + (half ? "half" : "full") + (blinking ? "_blinking" : ""));
   }

   private static Identifier container(boolean hardcore, boolean blinking) {
      return sprite("container" + (hardcore ? "_hardcore" : "") + (blinking ? "_blinking" : ""));
   }

   private static Identifier sprite(String name) {
      return (Identifier)SPRITES.computeIfAbsent(name, n -> Identifier.ofVanilla("hud/heart/" + n));
   }

   @Environment(EnvType.CLIENT)
   private static final class State {
      int health = -1;
      int lost;
      long blinkUntil;

      void update(int hp, long now) {
         if (this.health < 0) {
            this.health = this.lost = hp;
         }

         if (hp < this.health) {
            this.lost = Math.max(this.lost, this.health);
            this.blinkUntil = now + 1000L;
         } else if (hp > this.health) {
            this.blinkUntil = now + 500L;
         }

         if (now >= this.blinkUntil) {
            this.lost = hp;
         }

         this.health = hp;
      }

      boolean blinking(long now) {
         return now < this.blinkUntil && (this.blinkUntil - now) / 150L % 2L == 1L;
      }
   }
}
