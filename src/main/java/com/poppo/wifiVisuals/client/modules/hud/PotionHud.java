package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.entry.RegistryEntry;

@Environment(EnvType.CLIENT)
public class PotionHud extends HudModule {
   public final BoolSetting hideVanilla = this.add(new BoolSetting("hide_vanilla", true).section("wifi.section.content"));
   public final BoolSetting meters = this.add(new BoolSetting("meters", true));
   private static final String[] ROMAN = new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
   private static final float ROW = 27.0F;
   private static final float GAP = 3.0F;
   private static final float PAD = 4.0F;
   private static final List<StatusEffectInstance> DEMO = List.of(
      new StatusEffectInstance(StatusEffects.field_5904, 1650, 1), new StatusEffectInstance(StatusEffects.field_5924, 680), new StatusEffectInstance(StatusEffects.field_5899, 140)
   );
   private final Map<RegistryEntry<StatusEffect>, PotionHud.Duration> durations = new HashMap();
   private WeakReference<PlayerEntity> owner = new WeakReference(null);
   private List<StatusEffectInstance> shown = List.of();

   public PotionHud() {
      super("potion_hud", "potion", 1, 6.0F, 121.0F);
      this.usePanelStyle();
   }

   @Override
   public boolean shouldRender() {
      return mc.player != null && !mc.player.getStatusEffects().isEmpty();
   }

   @Override
   public void onTick() {
      PlayerEntity player = mc.player;
      if (player != this.owner.get()) {
         this.owner = new WeakReference(player);
         this.durations.clear();
      }

      if (player != null) {
         this.durations.keySet().removeIf(type -> !player.hasStatusEffect(type));

         for (StatusEffectInstance effect : player.getStatusEffects()) {
            int ticks = effect.getDuration();
            PotionHud.Duration old = (PotionHud.Duration)this.durations.get(effect.getEffectType());
            int peak = old != null && old.amplifier() == effect.getAmplifier() && ticks <= old.last() + 2 ? Math.max(old.peak(), ticks) : ticks;
            this.durations.put(effect.getEffectType(), new PotionHud.Duration(ticks, peak, effect.getAmplifier()));
         }
      }
   }

   @Override
   public void onDisable() {
      this.owner.clear();
      this.durations.clear();
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      this.shown = !this.shouldRender()
         ? (editor ? DEMO : List.of())
         : mc.player
            .getStatusEffects()
            .stream()
            .sorted(
               Comparator.comparingInt(effectx -> effectx.isInfinite() ? Integer.MAX_VALUE : effectx.getDuration())
                  .thenComparing(effectx -> ((StatusEffect)effectx.getEffectType().comp_349()).getTranslationKey())
            )
            .toList();
      float w = 132.0F;

      for (StatusEffectInstance effect : this.shown) {
         w = Math.max(w, Math.min(196.0F, Ui.width(Fonts.BOLD, name(effect), 7.4F) + 87.0F));
      }

      this.size(w, 8.0F + 27.0F * this.shown.size() + 3.0F * Math.max(0, this.shown.size() - 1));
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      if (!this.shown.isEmpty()) {
         Glass.panel(ctx, 0.0F, 0.0F, this.width, this.height, 10.0F);

         for (int i = 0; i < this.shown.size(); i++) {
            StatusEffectInstance effect = (StatusEffectInstance)this.shown.get(i);
            float y = 4.0F + i * 30.0F;
            this.drawRow(ctx, effect, y, this.width - 8.0F, this.shown == DEMO);
         }
      }
   }

   private void drawRow(DrawContext ctx, StatusEffectInstance inst, float y, float w, boolean demo) {
      RegistryEntry<StatusEffect> type = inst.getEffectType();
      StatusEffect effect = (StatusEffect)type.comp_349();
      int tint = Colors.mixWhite(Colors.rgb(effect.getColor()), 0.2F);
      boolean harmful = effect.getCategory() == StatusEffectCategory.field_18272;
      boolean urgent = !inst.isInfinite() && inst.getDuration() <= 200;
      if (urgent) {
         tint = Colors.lerp(tint, -39300, harmful ? 0.72F : 0.42F);
      }

      Ui.rect4(ctx, 4.0F, y, w, 27.0F, 6.5F, Colors.withAlpha(tint, 0.17F), 288041771, 338307626, 439299887);
      Ui.stroke(ctx, 4.0F, y, w, 27.0F, 6.5F, 0.55F, Colors.withAlpha(tint, urgent ? 0.31F : 0.14F));
      Ui.rect(ctx, 7.0F, y + 3.0F, 21.0F, 21.0F, 5.5F, Colors.withAlpha(tint, 0.19F));
      Ui.stroke(ctx, 7.0F, y + 3.0F, 21.0F, 21.0F, 5.5F, 0.55F, Colors.withAlpha(tint, 0.26F));
      Gui.effectIcon(ctx, type, 10, Math.round(y + 6.0F), 15, -1);
      float tx = 34.0F;
      int level = inst.getAmplifier() + 1;
      String rank = level <= 1 ? "" : (level <= ROMAN.length ? ROMAN[level - 1] : Integer.toString(level));
      float rankW = rank.isEmpty() ? 0.0F : Math.max(11.0F, Ui.width(Fonts.BOLD, rank, 5.6F) + 5.0F);
      float right = 4.0F + w - 5.0F;
      String left = inst.isInfinite() ? "∞" : time(inst.getDuration());
      float timeWidth = Math.max(27.0F, Ui.width(Fonts.BOLD, left, 6.6F) + 8.0F);
      float timeX = right - timeWidth;
      float cy = y + (this.meters.on() ? 10.4F : 13.5F);
      Ui.rect(ctx, timeX, cy - 5.5F, timeWidth, 11.0F, 4.0F, urgent ? Colors.withAlpha(tint, 0.2F) : 1075320856);
      Ui.textCenter(ctx, Fonts.BOLD, left, timeX + timeWidth * 0.5F, cy, 6.6F, urgent ? Colors.mixWhite(tint, 0.32F) : -1184275);
      String label = Ui.ellipsize(Fonts.BOLD, name(inst), 7.4F, timeX - tx - 6.0F - rankW);
      Ui.textMid(ctx, Fonts.BOLD, label, tx, cy, 7.4F, -1184275);
      if (!rank.isEmpty()) {
         float rx = tx + Ui.width(Fonts.BOLD, label, 7.4F) + 3.0F;
         Ui.rect(ctx, rx, cy - 4.3F, rankW, 8.6F, 2.5F, Colors.withAlpha(tint, 0.22F));
         Ui.textCenter(ctx, Fonts.BOLD, rank, rx + rankW / 2.0F, cy, 5.6F, Colors.mixWhite(tint, 0.38F));
      }

      if (this.meters.on()) {
         float length = right - tx;
         float fraction = this.remaining(inst, demo);
         float by = y + 20.1F;
         Ui.rect(ctx, tx, by, length, 2.25F, 1.1F, 712998783);
         if (fraction > 0.0F) {
            Ui.gradH(ctx, tx, by, length * fraction, 2.25F, 1.1F, Colors.brightness(tint, 0.67F), Colors.mixWhite(tint, 0.25F));
         }
      }
   }

   private float remaining(StatusEffectInstance effect, boolean demo) {
      if (effect.isInfinite()) {
         return 1.0F;
      }

      int ticks = effect.getDuration();
      PotionHud.Duration duration = (PotionHud.Duration)this.durations.get(effect.getEffectType());
      int peak = demo ? 2000 : (duration == null ? ticks : duration.peak());
      return Math.max(0.0F, Math.min(1.0F, (float)ticks / Math.max(1, peak)));
   }

   private static String name(StatusEffectInstance effect) {
      return ((StatusEffect)effect.getEffectType().comp_349()).getName().getString();
   }

   private static String time(int ticks) {
      int seconds = Math.max(0, (int)((ticks + 19L) / 20L));
      return String.format(Locale.ROOT, "%d:%02d", new Object[]{seconds / 60, seconds % 60});
   }

   @Environment(EnvType.CLIENT)
   private record Duration(int last, int peak, int amplifier) {
   }
}
