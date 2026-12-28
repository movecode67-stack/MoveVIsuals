package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.FileDialogs;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.camera.SwingAnimations;
import com.poppo.wifiVisuals.client.modules.camera.SwingPlay;
import com.poppo.wifiVisuals.client.modules.camera.SwingPresets;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class SwingEditorScreen extends CompatScreen {
   private static final float W = 680.0F;
   private static final float H = 396.0F;
   private static final float PAD = 14.0F;
   private static final float TOP = 60.0F;
   private static final float LX = 14.0F;
   private static final float LW = 150.0F;
   private static final float MX = 176.0F;
   private static final float MW = 300.0F;
   private static final float RX = 488.0F;
   private static final float RW = 178.0F;
   private static final float BOTTOM = 382.0F;
   private static final float PREV_H = 174.0F;
   private static final float TIME_H = 14.0F;
   private static final float CURVE_Y = 262.0F;
   private static final float CURVE_H = 120.0F;
   private static final float ROW = 22.0F;
   private static final float CURVE_LO = -0.3F;
   private static final float CURVE_HI = 1.3F;
   private static final int[] AXIS_COLORS = new int[]{-34182, -9116774, -1052689};
   private static final float[][] CURVES = new float[][]{
      {0.0F, 0.0F, 1.0F, 1.0F}, {0.42F, 0.0F, 0.58F, 1.0F}, {0.1F, 0.8F, 0.25F, 1.0F}, {0.35F, 1.6F, 0.6F, 1.0F}
   };
   private static final String[] CURVE_NAMES = new String[]{"linear", "smooth", "snappy", "bouncy"};
   private final Screen parent;
   private final SwingAnimations module;
   private List<SwingPresets.Preset> presets = List.of();
   private String selected = "";
   private boolean edited;
   private String confirmDelete = "";
   private String name = "";
   private final SearchEdit nameEdit = new SearchEdit(32);
   private boolean nameFocused;
   private int poseTab = 1;
   private int partTab = 2;
   private final Stage stage;
   private boolean playing = true;
   private float scrubP;
   private int holdPose = -1;
   private double holdUntil;
   private float scale = 1.0F;
   private float left;
   private float top;
   private float listScroll;
   private float listMax;
   private final Anim listAnim = new Anim(0.0F, 18.0F);
   private final Anim poseAnim = new Anim(1.0F, 16.0F);
   private final Anim partAnim = new Anim(2.0F, 16.0F);
   private final Map<String, Anim> hover = new HashMap();
   private final List<SwingEditorScreen.Hit> hits = new ArrayList();
   private SwingEditorScreen.Hit dragging;
   private String notice = "";
   private String error = "";
   private double noticeAt;
   private float lastDragX;

   public SwingEditorScreen(Screen parent, SwingAnimations module) {
      super(Lang.text("wifi.swing_editor.title"));
      this.parent = parent;
      this.module = module;
      this.stage = Stage.option(module.style, "custom_swing");
      this.reloadPresets();
   }

   private static String tr(String id, Object... args) {
      return Lang.get("wifi.swing_editor." + id, args);
   }

   private void reloadPresets() {
      this.presets = SwingPresets.list();
      this.listMax = Math.max(0.0F, this.presets.size() * 22.0F - listHeight());
      this.listScroll = Math.min(this.listScroll, this.listMax);
   }

   private static float listHeight() {
      return 250.0F;
   }

   private void say(String text, boolean bad) {
      this.notice = bad ? "" : text;
      this.error = bad ? text : "";
      this.noticeAt = Frame.time();
   }

   private void changed() {
      this.edited = true;
      this.confirmDelete = "";
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      this.scale = Math.min(1.7F, Math.min(this.width / 694.0F, this.height / 410.0F));
      this.left = (this.width - 680.0F * this.scale) / 2.0F;
      this.top = (this.height - 396.0F * this.scale) / 2.0F;
      float mx = (mouseX - this.left) / this.scale;
      float my = (mouseY - this.top) / this.scale;
      this.hits.clear();
      Ui.push(ctx);
      Ui.translate(ctx, this.left, this.top);
      Ui.scale(ctx, this.scale, this.scale);
      Ui.shadow(ctx, 0.0F, 4.0F, 680.0F, 396.0F, 14.0F, 24.0F, -1342177280);
      Ui.gradV(ctx, 0.0F, 0.0F, 680.0F, 396.0F, 14.0F, -14737633, -15790321);
      Ui.pushScissor(ctx, 0.0F, 0.0F, 680.0F, 396.0F);
      Ui.circleGlow(ctx, 326.0F, 40.0F, 70.0F, 160.0F, Colors.withAlpha(Theme.accent(0.0F), 0.13F));
      Ui.circleGlow(ctx, 650.0F, 416.0F, 40.0F, 150.0F, Colors.withAlpha(Theme.accent(0.5F), 0.08F));
      Ui.popScissor(ctx);
      Ui.stroke(ctx, 0.0F, 0.0F, 680.0F, 396.0F, 14.0F, 1.0F, 385875967);
      this.drawHeader(ctx, mx, my);
      this.drawPresets(ctx, mx, my);
      float p = this.drawPreview(ctx, mx, my);
      this.drawCurve(ctx, mx, my, p);
      this.drawShared(ctx, mx, my);
      this.drawPose(ctx, mx, my);
      Ui.pop(ctx);
   }

   private void drawHeader(DrawContext ctx, float mx, float my) {
      SwingEditorScreen.Hit back = this.hit(14.0F, 16.0F, 26.0F, 26.0F);
      back.click = this::close;
      Ui.rect(ctx, 14.0F, 16.0F, 26.0F, 26.0F, 8.0F, back.over(mx, my) ? 452984831 : 268435455);
      Ui.icon(ctx, "chevron_left", 23.0F, 25.0F, 8.0F, -723724);
      Ui.textMid(ctx, Fonts.DISPLAY, tr("title"), 50.0F, 24.0F, 14.0F, -723724);
      String sub = tr("subtitle");
      boolean showNote = !this.notice.isEmpty() || !this.error.isEmpty();
      if (showNote && Frame.time() - this.noticeAt > 4.0) {
         this.notice = this.error = "";
         showNote = false;
      }

      if (showNote) {
         sub = this.error.isEmpty() ? this.notice : this.error;
      }

      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         Ui.ellipsize(Fonts.REGULAR, sub, 6.4F, 330.0F),
         50.0F,
         36.5F,
         6.4F,
         !this.error.isEmpty() ? -21871 : (!this.notice.isEmpty() ? -7347291 : -8026747)
      );
      float x = 666.0F;
      x = this.button(ctx, mx, my, x, 17.0F, tr("done"), "check", true, this::close) - 6.0F;
      x = this.button(ctx, mx, my, x, 17.0F, tr("reset"), "refresh", false, () -> {
         this.module.resetCustom();
         this.selected = "";
         this.edited = false;
         this.say(tr("reset_done"), false);
      }) - 6.0F;
      if (!this.module.isEnabled()) {
         String off = tr("module_off");
         float w = Ui.width(Fonts.REGULAR, off, 6.2F) + 18.0F;
         SwingEditorScreen.Hit h = this.hit(x - w, 17.0F, w, 24.0F);
         h.click = () -> this.module.setEnabled(true);
         Ui.rect(ctx, x - w, 17.0F, w, 24.0F, 8.0F, h.over(mx, my) ? 872395860 : 536851540);
         Ui.circle(ctx, x - w + 8.0F, 29.0F, 2.2F, -19372);
         Ui.textMid(ctx, Fonts.REGULAR, off, x - w + 13.0F, 29.0F, 6.2F, -10592);
      }

      Ui.rect(ctx, 14.0F, 50.0F, 652.0F, 1.0F, 0.0F, 385875967);
   }

   private float button(DrawContext ctx, float mx, float my, float right, float y, String label, String icon, boolean primary, Runnable action) {
      float w = Ui.width(Fonts.BOLD, label, 6.6F) + (icon == null ? 16 : 27);
      float x = right - w;
      SwingEditorScreen.Hit h = this.hit(x, y, w, 24.0F);
      h.click = action;
      float hv = this.anim("btn" + label).to(h.over(mx, my) ? 1.0F : 0.0F);
      if (primary) {
         Ui.shadow(ctx, x, y + 1.0F, w, 24.0F, 8.0F, 8.0F, DeckStyle.accent(0.0F, 0.25F + 0.2F * hv));
         Ui.gradH(ctx, x, y, w, 24.0F, 8.0F, Theme.accent(0.0F), Theme.accent(0.35F));
         if (hv > 0.01F) {
            Ui.rect(ctx, x, y, w, 24.0F, 8.0F, DeckStyle.white(0.12F * hv));
         }
      } else {
         Ui.rect(ctx, x, y, w, 24.0F, 8.0F, Colors.lerp(268435455, 452984831, hv));
         Ui.stroke(ctx, x, y, w, 24.0F, 8.0F, 1.0F, 385875967);
      }

      int color = primary ? -15856114 : Colors.lerp(-4473925, -723724, hv);
      float tx = x + 8.0F;
      if (icon != null) {
         Ui.icon(ctx, icon, tx, y + 8.0F, 8.0F, color);
         tx += 11.0F;
      }

      Ui.textMid(ctx, Fonts.BOLD, label, tx, y + 12.0F, 6.6F, color);
      return x;
   }

   private void drawPresets(DrawContext ctx, float mx, float my) {
      MenuStyle.caps(ctx, tr("presets"), 16.0F, 65.0F, 4.8F, 1.2F, -8026747);
      Ui.textRight(ctx, Fonts.REGULAR, String.valueOf(this.presets.size()), 162.0F, 65.0F, 5.8F, -8026747);
      float ly = 74.0F;
      float lh = listHeight() + 4.0F;
      Ui.rect(ctx, 14.0F, ly, 150.0F, lh, 10.0F, DeckStyle.white(0.025F));
      Ui.stroke(ctx, 14.0F, ly, 150.0F, lh, 10.0F, 1.0F, 385875967);
      SwingEditorScreen.Hit area = this.hit(14.0F, ly, 150.0F, lh);
      area.wheel = amount -> this.listScroll = Math.clamp(this.listScroll - (float)amount * 26.0F, 0.0F, this.listMax);
      float sc = this.listAnim.to(this.listScroll);
      Ui.pushScissor(ctx, 14.0F, ly + 2.0F, 150.0F, lh - 4.0F);

      for (int i = 0; i < this.presets.size(); i++) {
         SwingPresets.Preset preset = (SwingPresets.Preset)this.presets.get(i);
         float y = ly + 2.0F + i * 22.0F - sc;
         if (!(y + 22.0F < ly) && !(y > ly + lh)) {
            float rx = 17.0F;
            float rw = 144.0F;
            SwingEditorScreen.Hit row = this.hit(rx, Math.max(y, ly), rw, Math.min(y + 22.0F, ly + lh) - Math.max(y, ly));
            boolean over = row.over(mx, my);
            row.click = () -> this.load(preset);
            float hv = this.anim("p" + preset.id()).to(over ? 1.0F : 0.0F);
            boolean sel = preset.id().equals(this.selected);
            if (sel) {
               Ui.gradH(ctx, rx, y + 1.0F, rw, 20.0F, 7.0F, DeckStyle.accent(0.0F, 0.24F), DeckStyle.accent(0.4F, 0.08F));
               Ui.rect(ctx, rx, y + 5.0F, 2.0F, 12.0F, 1.0F, Theme.accent(0.0F));
            } else if (hv > 0.01F) {
               Ui.rect(ctx, rx, y + 1.0F, rw, 20.0F, 7.0F, DeckStyle.white(0.05F * hv));
            }

            float tx = rx + 9.0F;
            Ui.icon(ctx, preset.builtIn() ? "sword" : "user", tx, y + 11.0F - 3.5F, 7.0F, sel ? Theme.accent(0.0F) : Colors.lerp(-8026747, -4473925, hv));
            tx += 12.0F;
            float room = rw - (tx - rx) - (preset.builtIn() ? 30 : 18);
            String label = preset.name() + (sel && this.edited ? " •" : "");
            Ui.textMid(
               ctx,
               sel ? Fonts.BOLD : Fonts.REGULAR,
               Ui.ellipsize(Fonts.REGULAR, label, 6.6F, room),
               tx,
               y + 11.0F,
               6.6F,
               sel ? -723724 : Colors.lerp(-4473925, -723724, hv)
            );
            if (preset.builtIn()) {
               String tag = "Move";
               float tw = Ui.width(Fonts.BOLD, tag, 4.8F) + 8.0F;
               Ui.rect(ctx, rx + rw - tw - 5.0F, y + 11.0F - 5.0F, tw, 10.0F, 5.0F, DeckStyle.accent(0.0F, 0.14F));
               Ui.textCenter(ctx, Fonts.BOLD, tag, rx + rw - tw / 2.0F - 5.0F, y + 11.0F, 4.8F, Theme.accent(0.0F));
            } else if (over || this.confirmDelete.equals(preset.id())) {
               boolean confirm = this.confirmDelete.equals(preset.id());
               float bx = rx + rw - 17.0F;
               float by = y + 11.0F - 7.0F;
               SwingEditorScreen.Hit del = this.hit(bx, by, 14.0F, 14.0F);
               del.click = () -> {
                  if (!this.confirmDelete.equals(preset.id())) {
                     this.confirmDelete = preset.id();
                     this.say(tr("delete_confirm", preset.name()), true);
                  } else {
                     this.confirmDelete = "";
                     if (SwingPresets.delete(preset)) {
                        if (this.selected.equals(preset.id())) {
                           this.selected = "";
                        }

                        this.say(tr("deleted", preset.name()), false);
                     }

                     this.reloadPresets();
                  }
               };
               boolean dh = del.over(mx, my);
               Ui.circle(ctx, bx + 7.0F, by + 7.0F, 7.0F, confirm ? -855680406 : (dh ? 1090476650 : DeckStyle.white(0.06F)));
               Ui.icon(ctx, "close", bx + 4.0F, by + 4.0F, 6.0F, confirm ? -723724 : (dh ? -25948 : -8026747));
            }
         }
      }

      Ui.popScissor(ctx);
      if (this.listMax > 0.0F) {
         float barH = Math.max(16.0F, lh * lh / (lh + this.listMax));
         float barY = ly + (lh - barH) * (sc / this.listMax);
         Ui.rect(ctx, 161.0F, barY, 2.0F, barH, 1.0F, DeckStyle.accent(0.0F, 0.5F));
      }

      float fy = 336.0F;
      SwingEditorScreen.Hit field = this.hit(14.0F, fy, 150.0F, 20.0F);
      field.click = () -> {
         this.nameFocused = true;
         this.nameEdit.deselect();
      };
      Ui.rect(ctx, 14.0F, fy, 150.0F, 20.0F, 7.0F, !this.nameFocused && !field.over(mx, my) ? 268435455 : 452984831);
      Ui.stroke(ctx, 14.0F, fy, 150.0F, 20.0F, 7.0F, 1.0F, this.nameFocused ? DeckStyle.accent(0.0F, 0.6F) : 385875967);
      Ui.icon(ctx, "nametag", 21.0F, fy + 6.5F, 7.0F, this.nameFocused ? Theme.accent(0.0F) : -8026747);
      if (this.name.isEmpty()) {
         Ui.textMid(ctx, Fonts.REGULAR, tr("name_hint"), 33.0F, fy + 10.0F, 6.4F, -8026747);
      } else {
         String shown = Ui.ellipsize(Fonts.REGULAR, this.name, 6.6F, 124.0F);
         this.nameEdit.highlight(ctx, shown, 33.0F, fy + 10.0F, 6.6F);
         Ui.textMid(ctx, Fonts.REGULAR, shown, 33.0F, fy + 10.0F, 6.6F, -723724);
      }

      if (this.nameFocused && !this.nameEdit.selected() && Frame.time() % 1.0 < 0.55) {
         float caret = 33.0F + (this.name.isEmpty() ? 0.0F : Ui.width(Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, this.name, 6.6F, 124.0F), 6.6F) + 1.0F);
         Ui.rect(ctx, caret, fy + 5.5F, 1.0F, 9.0F, 0.0F, Theme.accent(0.0F));
      }

      float by = 360.0F;
      float gap = 4.0F;
      float w1 = (150.0F - 2.0F * gap) * 0.4F;
      float w2 = (150.0F - 2.0F * gap) * 0.34F;
      float w3 = 150.0F - 2.0F * gap - w1 - w2;
      this.smallButton(ctx, mx, my, 14.0F, by, w1, tr("save"), "plus", true, this::save);
      this.smallButton(ctx, mx, my, 14.0F + w1 + gap, by, w2, tr("import"), "list", false, this::chooseFile);
      this.smallButton(ctx, mx, my, 14.0F + w1 + w2 + 2.0F * gap, by, w3, tr("folder"), null, false, this::openFolder);
   }

   private void smallButton(DrawContext ctx, float mx, float my, float x, float y, float w, String label, String icon, boolean primary, Runnable action) {
      SwingEditorScreen.Hit h = this.hit(x, y, w, 22.0F);
      h.click = action;
      float hv = this.anim("sb" + label).to(h.over(mx, my) ? 1.0F : 0.0F);
      if (primary) {
         Ui.gradH(ctx, x, y, w, 22.0F, 7.0F, Theme.accent(0.0F), Theme.accent(0.35F));
         if (hv > 0.01F) {
            Ui.rect(ctx, x, y, w, 22.0F, 7.0F, DeckStyle.white(0.12F * hv));
         }
      } else {
         Ui.rect(ctx, x, y, w, 22.0F, 7.0F, Colors.lerp(268435455, 452984831, hv));
         Ui.stroke(ctx, x, y, w, 22.0F, 7.0F, 1.0F, 385875967);
      }

      int color = primary ? -15856114 : Colors.lerp(-4473925, -723724, hv);
      float tw = Ui.width(Fonts.BOLD, label, 6.2F) + (icon == null ? 0 : 10);
      float tx = x + (w - tw) / 2.0F;
      if (icon != null) {
         Ui.icon(ctx, icon, tx, y + 7.5F, 7.0F, color);
         tx += 10.0F;
      }

      Ui.textMid(ctx, Fonts.BOLD, label, tx, y + 11.0F, 6.2F, color);
   }

   private void load(SwingPresets.Preset preset) {
      this.confirmDelete = "";
      if (!this.module.importCustom(preset.data())) {
         this.say(tr("invalid"), true);
      } else {
         if (!this.module.style.is("custom_swing")) {
            this.module.style.set("custom_swing");
         }

         this.selected = preset.id();
         this.edited = false;
         this.name = preset.builtIn() ? "" : preset.name();
         this.say(tr("loaded", preset.name()), false);
      }
   }

   private void save() {
      this.nameFocused = false;
      String clean = SwingPresets.cleanName(this.name);
      if (clean.isEmpty()) {
         this.nameFocused = true;
         this.say(tr("name_needed"), true);
      } else {
         try {
            SwingPresets.Preset saved = SwingPresets.save(clean, this.module.exportCustom());
            this.reloadPresets();
            this.selected = saved.id();
            this.edited = false;
            this.name = saved.name();
            this.say(tr("saved", saved.name()), false);
            int at = 0;

            for (int i = 0; i < this.presets.size(); i++) {
               if (((SwingPresets.Preset)this.presets.get(i)).id().equals(saved.id())) {
                  at = i;
               }
            }

            this.listScroll = Math.clamp(at * 22.0F - listHeight() / 2.0F, 0.0F, this.listMax);
         } catch (IOException | RuntimeException e) {
            this.say(tr("save_failed"), true);
         }
      }
   }

   private void chooseFile() {
      FileDialogs.openJson(tr("import_title"), path -> this.importFiles(List.of(path)));
   }

   private void importFiles(List<Path> files) {
      SwingPresets.Preset last = null;
      int bad = 0;

      for (Path file : files) {
         try {
            last = SwingPresets.importFile(file);
         } catch (IOException | RuntimeException e) {
            bad++;
         }
      }

      this.reloadPresets();
      if (last != null) {
         for (SwingPresets.Preset preset : this.presets) {
            if (preset.id().equals(last.id())) {
               this.load(preset);
            }
         }
      }

      if (bad > 0) {
         this.say(tr("invalid"), true);
      }
   }

   private void openFolder() {
      Path folder = SwingPresets.folder();

      try {
         Files.createDirectories(folder, new FileAttribute[0]);
         Util.getOperatingSystem().open(folder);
      } catch (IOException | RuntimeException e) {
         this.say(tr("folder_failed"), true);
      }
   }

   @Override
   protected void onDropFiles(List<Path> paths) {
      this.importFiles(paths);
   }

   private float progress() {
      if (this.holdPose >= 0 && Frame.time() < this.holdUntil) {
         return this.holdPose == 0 ? 0.0F : (this.module.swingBack.on() ? 0.5F : 1.0F);
      } else {
         this.holdPose = -1;
         if (this.playing && (this.dragging == null || !(this.dragging.drag instanceof SwingEditorScreen.TimeDrag))) {
            float p = this.module.previewLoop();
            this.scrubP = p;
            return p;
         } else {
            return this.scrubP;
         }
      }
   }

   private void hold(int pose) {
      this.holdPose = pose;
      this.holdUntil = Frame.time() + 0.9;
   }

   private void drawPath(DrawContext ctx, float x, float y, float w, float h) {
      float zoom = h / 2.0F / (float)Math.tan(Math.toRadians(this.stage.fov(w / h)) / 2.0);
      float[] last = null;

      for (int k = 0; k <= 48; k++) {
         Vector3f tip = SwingPlay.customTip(this.module, k / 48.0F);
         float[] now = tip.z > -0.1F ? null : new float[]{x + w / 2.0F + tip.x / -tip.z * zoom, y + h / 2.0F - tip.y / -tip.z * zoom};
         if (last != null && now != null && k % 2 == 0) {
            Ui.line(ctx, last[0], last[1], now[0], now[1], 1.2F, DeckStyle.accent(0.3F, 0.45F));
         }

         last = now;
      }
   }

   private float drawPreview(DrawContext ctx, float mx, float my) {
      float x = 176.0F;
      float y = 60.0F;
      float w = 300.0F;
      float h = 174.0F;
      Ui.gradV(ctx, x, y, w, h, 12.0F, -13948117, -15592942);
      Ui.pushScissor(ctx, x, y, w, h);
      float p = this.progress();
      SwingPlay.scrub = p;
      if (Stage.available() && this.stage.update(this.module)) {
         StageView.draw(ctx, this.stage, x, y, w, h);
         this.drawPath(ctx, x, y, w, h);
      } else {
         Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.stage.none"), x + w / 2.0F, y + h / 2.0F, 5.6F, -8026747);
      }

      Ui.popScissor(ctx);
      Ui.stroke(ctx, x, y, w, h, 12.0F, 1.0F, 385875967);
      MenuStyle.caps(ctx, tr("preview"), x + 12.0F, y + 13.0F, 4.8F, 1.2F, -8026747);
      String state = this.holdPose == 0 ? tr("pose_from") : (this.holdPose == 1 ? tr("pose_to") : null);
      if (state != null) {
         Ui.textMid(ctx, Fonts.BOLD, state, x + 12.0F, y + 25.0F, 6.2F, Theme.accent(0.0F));
      }

      float bx = x + w - 30.0F;
      float by = y + 8.0F;
      SwingEditorScreen.Hit play = this.hit(bx, by, 22.0F, 22.0F);
      play.click = () -> this.playing = !this.playing;
      boolean ph = play.over(mx, my);
      Ui.circle(ctx, bx + 11.0F, by + 11.0F, 11.0F, ph ? 452984831 : DeckStyle.white(0.07F));
      Ui.icon(ctx, this.playing ? "pause" : "play", bx + 6.5F, by + 6.5F, 9.0F, ph ? -723724 : -4473925);
      float ty = y + h + 6.0F;
      float tx = x + 10.0F;
      float tw = w - 20.0F;
      SwingEditorScreen.Hit time = this.hit(tx - 4.0F, ty - 4.0F, tw + 8.0F, 22.0F);
      time.key = "time";
      time.drag = new SwingEditorScreen.TimeDrag(tx, tw);
      Ui.rect(ctx, tx, ty + 7.0F - 2.0F, tw, 4.0F, 2.0F, -14079703);
      Ui.gradH(ctx, tx, ty + 7.0F - 2.0F, Math.max(4.0F, tw * p), 4.0F, 2.0F, Theme.accent(0.0F), Theme.accent(0.4F));
      float toAt = this.module.swingBack.on() ? 0.5F : 1.0F;
      Ui.rect(ctx, tx + tw * toAt - 0.5F, ty + 1.0F, 1.0F, 12.0F, 0.0F, DeckStyle.white(0.35F));
      Ui.textMid(ctx, Fonts.REGULAR, tr("pose_to"), Math.min(tx + tw * toAt + 3.0F, tx + tw - 16.0F), ty + 2.0F, 4.6F, -8026747);
      float kx = tx + tw * p;
      Ui.circleGlow(ctx, kx, ty + 7.0F, 4.0F, 6.0F, DeckStyle.accent(0.0F, 0.5F));
      Ui.circle(ctx, kx, ty + 7.0F, 4.0F, -723724);
      return p;
   }

   private void drawCurve(DrawContext ctx, float mx, float my, float p) {
      float x = 176.0F;
      float y = 262.0F;
      float w = 300.0F;
      float h = 120.0F;
      card(ctx, x, y, w, h);
      MenuStyle.caps(ctx, tr("curve"), x + 12.0F, y + 12.0F, 4.8F, 1.2F, -8026747);
      float cx = x + w - 10.0F;

      for (int k = CURVES.length - 1; k >= 0; k--) {
         float[] preset = CURVES[k];
         String label = tr("curve." + CURVE_NAMES[k]);
         float cw = Ui.width(Fonts.REGULAR, label, 5.6F) + 12.0F;
         cx -= cw;
         SwingEditorScreen.Hit chip = this.hit(cx, y + 5.0F, cw, 14.0F);
         chip.click = () -> {
            for (int i = 0; i < 4; i++) {
               this.module.curve[i].set((double)preset[i]);
            }

            this.changed();
         };
         boolean on = this.curveIs(preset);
         boolean over = chip.over(mx, my);
         Ui.rect(ctx, cx, y + 5.0F, cw, 14.0F, 7.0F, on ? DeckStyle.accent(0.0F, 0.22F) : (over ? 452984831 : 268435455));
         if (on) {
            Ui.stroke(ctx, cx, y + 5.0F, cw, 14.0F, 7.0F, 1.0F, DeckStyle.accent(0.0F, 0.55F));
         }

         Ui.textCenter(ctx, Fonts.REGULAR, label, cx + cw / 2.0F, y + 12.0F, 5.6F, on ? -723724 : (over ? -4473925 : -8026747));
         cx -= 4.0F;
      }

      float gx = x + 12.0F;
      float gy = y + 24.0F;
      float gw = w - 24.0F;
      float gh = h - 32.0F;
      Ui.rect(ctx, gx, gy, gw, gh, 6.0F, DeckStyle.white(0.02F));

      for (int k = 1; k < 4; k++) {
         Ui.rect(ctx, gx + k * gw / 4.0F, gy, 1.0F, gh, 0.0F, DeckStyle.white(0.03F));
      }

      float y0 = curveY(0.0F, gy, gh);
      float y1 = curveY(1.0F, gy, gh);
      Ui.rect(ctx, gx, y0, gw, 1.0F, 0.0F, DeckStyle.white(0.08F));
      Ui.rect(ctx, gx, y1, gw, 1.0F, 0.0F, DeckStyle.white(0.08F));
      Ui.textMid(ctx, Fonts.REGULAR, tr("pose_from"), gx + 3.0F, y0 + 5.0F, 4.6F, -8026747);
      Ui.textMid(ctx, Fonts.REGULAR, tr("pose_to"), gx + 3.0F, y1 - 5.0F, 4.6F, -8026747);
      float x1 = this.module.curve[0].f();
      float c1 = this.module.curve[1].f();
      float x2 = this.module.curve[2].f();
      float c2 = this.module.curve[3].f();
      float ax = gx;
      float ay = y0;
      float bx = gx + gw;
      float by = y1;
      float h1x = gx + x1 * gw;
      float h1y = curveY(c1, gy, gh);
      float h2x = gx + x2 * gw;
      float h2y = curveY(c2, gy, gh);
      Ui.pushScissor(ctx, gx, gy, gw, gh);
      Ui.line(ctx, ax, ay, h1x, h1y, 1.0F, DeckStyle.white(0.25F));
      Ui.line(ctx, bx, by, h2x, h2y, 1.0F, DeckStyle.white(0.25F));
      float[] last = null;

      for (int k = 0; k <= 48; k++) {
         float t = k / 48.0F;
         float px = gx + SwingAnimations.bezier(t, x1, x2) * gw;
         float py = curveY(SwingAnimations.bezier(t, c1, c2), gy, gh);
         if (last != null) {
            Ui.lineGrad(ctx, last[0], last[1], px, py, 2.0F, Theme.accent((k - 1) / 48.0F * 0.5F), Theme.accent(t * 0.5F));
         }

         last = new float[]{px, py};
      }

      float u = this.module.swingBack.on() ? 1.0F - Math.abs(1.0F - 2.0F * p) : p;
      float ux = gx + u * gw;
      float uy = curveY(SwingAnimations.cubicBezier(u, x1, c1, x2, c2), gy, gh);
      Ui.rect(ctx, ux - 0.5F, gy, 1.0F, gh, 0.0F, DeckStyle.accent(0.0F, 0.25F));
      Ui.circleGlow(ctx, ux, uy, 3.5F, 6.0F, DeckStyle.accent(0.0F, 0.6F));
      Ui.circle(ctx, ux, uy, 3.0F, -723724);
      Ui.popScissor(ctx);
      Ui.circle(ctx, ax, ay, 2.5F, DeckStyle.white(0.5F));
      Ui.circle(ctx, bx, by, 2.5F, DeckStyle.white(0.5F));
      this.handle(ctx, mx, my, 0, h1x, h1y, gx, gy, gw, gh);
      this.handle(ctx, mx, my, 2, h2x, h2y, gx, gy, gw, gh);
      String css = String.format(Locale.ROOT, "%.2f, %.2f, %.2f, %.2f", new Object[]{x1, c1, x2, c2});
      Ui.textRight(ctx, Fonts.REGULAR, css, gx + gw - 4.0F, gy + gh - 6.0F, 4.8F, -8026747);
   }

   private static float curveY(float value, float gy, float gh) {
      return gy + gh - (value - -0.3F) / 1.5999999F * gh;
   }

   private boolean curveIs(float[] preset) {
      for (int i = 0; i < 4; i++) {
         if (Math.abs(this.module.curve[i].f() - preset[i]) > 0.005F) {
            return false;
         }
      }

      return true;
   }

   private void handle(DrawContext ctx, float mx, float my, int first, float hx, float hy, float gx, float gy, float gw, float gh) {
      float cy = Math.clamp(hy, gy, gy + gh);
      SwingEditorScreen.Hit h = this.hit(hx - 7.0F, cy - 7.0F, 14.0F, 14.0F);
      h.key = "handle" + first;
      NumberSetting sx = this.module.curve[first];
      NumberSetting sy = this.module.curve[first + 1];
      h.drag = (x, y, start) -> {
         sx.set(Math.round(Math.clamp((x - gx) / gw, 0.0F, 1.0F) * 100.0F) / 100.0);
         float v = -0.3F + (gy + gh - y) / gh * 1.5999999F;
         sy.set(Math.round(Math.clamp(v, -0.3F, 1.3F) * 100.0F) / 100.0);
         this.changed();
      };
      h.reset = () -> {
         sx.reset();
         sy.reset();
         this.changed();
      };
      boolean active = this.dragged(h.key) || h.over(mx, my);
      float hv = this.anim("handle" + first).to(active ? 1.0F : 0.0F);
      Ui.circleGlow(ctx, hx, cy, 4.0F + hv * 2.0F, 8.0F, DeckStyle.accent(0.0F, 0.35F + 0.3F * hv));
      Ui.circle(ctx, hx, cy, 4.5F + hv, Theme.accent(first == 0 ? 0.0F : 0.5F));
      Ui.circle(ctx, hx, cy, 2.0F, -15856114);
   }

   private void drawShared(DrawContext ctx, float mx, float my) {
      float x = 488.0F;
      float y = 60.0F;
      float w = 178.0F;
      float rh = 19.0F;
      float h = 22.0F + 6.0F * rh + 6.0F;
      card(ctx, x, y, w, h);
      MenuStyle.caps(ctx, tr("shared"), x + 12.0F, y + 12.0F, 4.8F, 1.2F, -8026747);
      float ry = y + 22.0F;
      this.toggle(ctx, mx, my, x, ry, w, tr("swing_back"), this.module.swingBack);
      ry += rh;
      this.slider(ctx, mx, my, x + 12.0F, ry, w - 24.0F, rh, tr("speed"), -1, this.module.speed, "%.2f×", -1);
      ry += rh;
      this.slider(ctx, mx, my, x + 12.0F, ry, w - 24.0F, rh, tr("strength"), -1, this.module.strength, "%.2f×", -1);
      ry += rh;
      this.toggle(ctx, mx, my, x, ry, w, tr("no_equip_main"), this.module.noEquipMain);
      ry += rh;
      this.toggle(ctx, mx, my, x, ry, w, tr("no_equip_off"), this.module.noEquipOff);
      ry += rh;
      this.toggle(ctx, mx, my, x, ry, w, tr("no_sway"), this.module.noSway);
   }

   private void toggle(DrawContext ctx, float mx, float my, float x, float y, float w, String label, BoolSetting setting) {
      SwingEditorScreen.Hit h = this.hit(x + 4.0F, y, w - 8.0F, 19.0F);
      h.click = () -> {
         setting.set(!setting.on());
         if (setting == this.module.swingBack) {
            this.changed();
         }
      };
      boolean over = h.over(mx, my);
      float on = this.anim("t" + setting.id).to(setting.on() ? 1.0F : 0.0F);
      if (over) {
         Ui.rect(ctx, x + 4.0F, y + 1.0F, w - 8.0F, 17.0F, 6.0F, DeckStyle.white(0.04F));
      }

      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         Ui.ellipsize(Fonts.REGULAR, label, 6.4F, w - 50.0F),
         x + 12.0F,
         y + 9.5F,
         6.4F,
         Colors.lerp(-4473925, -723724, Math.max(on * 0.6F, over ? 1.0F : 0.0F))
      );
      float sw = 20.0F;
      float sh = 11.0F;
      float sx = x + w - 12.0F - sw;
      float sy = y + 4.0F;
      Ui.rect(ctx, sx, sy, sw, sh, sh / 2.0F, Colors.lerp(-14079703, Theme.accent(0.0F), on));
      Ui.circle(ctx, sx + sh / 2.0F + (sw - sh) * on, sy + sh / 2.0F, sh / 2.0F - 1.5F, Colors.lerp(-4473925, -1, on));
   }

   private void slider(
      DrawContext ctx, float mx, float my, float x, float y, float w, float rh, String label, int labelColor, NumberSetting setting, String format, int pose
   ) {
      float labelW = pose >= 0 ? 12.0F : 54.0F;
      float valueW = 34.0F;
      float tx = x + labelW;
      float tw = w - labelW - valueW;
      float cy = y + rh / 2.0F;
      double min = setting.min;
      double max = setting.max;
      SwingEditorScreen.Hit h = this.hit(x, y, w, rh);
      h.key = "s" + setting.id;
      h.drag = (px, py, first) -> {
         double valuex;
         if (first) {
            valuex = min + (max - min) * Math.clamp((px - tx) / tw, 0.0F, 1.0F);
         } else {
            double fine = GLFW.glfwGetKey(this.client.getWindow().getHandle(), 340) == 1 ? 0.15 : 1.0;
            valuex = setting.get() + (px - this.lastDragX) / tw * (max - min) * fine;
         }

         this.lastDragX = px;
         setting.set(Math.clamp(valuex, min, max));
         if (pose >= 0) {
            this.hold(pose);
            this.changed();
         }
      };
      h.wheel = amount -> {
         boolean shift = GLFW.glfwGetKey(this.client.getWindow().getHandle(), 340) == 1;
         setting.set(Math.clamp(setting.get() + Math.signum(amount) * setting.step * (shift ? 10 : 1), min, max));
         if (pose >= 0) {
            this.hold(pose);
            this.changed();
         }
      };
      h.reset = () -> {
         setting.reset();
         if (pose >= 0) {
            this.hold(pose);
            this.changed();
         }
      };
      boolean active = this.dragged(h.key);
      float hv = this.anim("s" + setting.id).to(!active && !h.over(mx, my) ? 0.0F : 1.0F);
      if (pose >= 0) {
         Ui.textMid(ctx, Fonts.BOLD, label, x, cy, 6.6F, labelColor);
      } else {
         Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, label, 6.4F, labelW - 4.0F), x, cy, 6.4F, Colors.lerp(-4473925, -723724, hv));
      }

      float t = (float)((setting.get() - min) / (max - min));
      Ui.rect(ctx, tx, cy - 2.0F, tw, 4.0F, 2.0F, -14079703);
      if (min < 0.0 && max > 0.0) {
         float zero = (float)(-min / (max - min));
         float a = Math.min(zero, t);
         float b = Math.max(zero, t);
         Ui.gradH(ctx, tx + tw * a, cy - 2.0F, Math.max(2.0F, tw * (b - a)), 4.0F, 2.0F, Colors.withAlpha(labelColor, 0.55F), labelColor);
         Ui.rect(ctx, tx + tw * zero - 0.5F, cy - 4.0F, 1.0F, 8.0F, 0.0F, DeckStyle.white(0.25F));
      } else {
         Ui.gradH(ctx, tx, cy - 2.0F, Math.max(4.0F, tw * t), 4.0F, 2.0F, Theme.accent(0.0F), Theme.accent(0.4F));
      }

      float kx = tx + tw * t;
      if (hv > 0.01F) {
         Ui.circleGlow(ctx, kx, cy, 4.0F, 5.0F, Colors.withAlpha(pose >= 0 ? labelColor : Theme.accent(0.0F), 0.45F * hv));
      }

      Ui.circle(ctx, kx, cy, 3.6F + hv * 0.6F, -723724);
      String value = format.endsWith("°") ? Math.round(setting.get()) + "°" : String.format(Locale.ROOT, format, new Object[]{setting.get()});
      Ui.textRight(ctx, Fonts.BOLD, value, x + w, cy, 6.2F, Colors.lerp(-4473925, -723724, hv));
   }

   private void drawPose(DrawContext ctx, float mx, float my) {
      float x = 488.0F;
      float y = 210.0F;
      float w = 178.0F;
      float h = 382.0F - y;
      card(ctx, x, y, w, h);
      float sy = y + 8.0F;
      this.poseTab = this.segmented(
         ctx, mx, my, x + 8.0F, sy, w - 16.0F, 20.0F, new String[]{tr("pose_from"), tr("pose_to")}, this.poseTab, this.poseAnim, "pose"
      );
      sy += 26.0F;
      this.partTab = this.segmented(
         ctx, mx, my, x + 8.0F, sy, w - 16.0F, 18.0F, new String[]{tr("anchor"), tr("offset"), tr("rotation")}, this.partTab, this.partAnim, "part"
      );
      sy += 22.0F;
      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         Ui.ellipsize(Fonts.REGULAR, tr(SwingAnimations.PARTS[this.partTab] + "_hint"), 5.6F, w - 24.0F),
         x + 12.0F,
         sy + 5.0F,
         5.6F,
         -8026747
      );
      sy += 12.0F;
      NumberSetting[][] pose = this.poseTab == 0 ? this.module.from : this.module.to;
      String format = this.partTab == 2 ? "%d°" : "%.2f";

      for (int axis = 0; axis < 3; axis++) {
         this.slider(
            ctx,
            mx,
            my,
            x + 12.0F,
            sy,
            w - 24.0F,
            22.0F,
            SwingAnimations.AXES[axis].toUpperCase(Locale.ROOT),
            AXIS_COLORS[axis],
            pose[this.partTab][axis],
            format,
            this.poseTab
         );
         sy += 22.0F;
      }

      float by = Math.min(sy + 6.0F, 356.0F);
      float bw = (w - 24.0F - 6.0F) / 2.0F;
      int other = 1 - this.poseTab;
      this.smallButton(ctx, mx, my, x + 12.0F, by, bw, tr(other == 0 ? "copy_from" : "copy_to"), null, false, () -> {
         NumberSetting[][] source = other == 0 ? this.module.from : this.module.to;

         for (int axis = 0; axis < 3; axis++) {
            pose[this.partTab][axis].set(source[this.partTab][axis].get());
         }

         this.hold(this.poseTab);
         this.changed();
      });
      this.smallButton(ctx, mx, my, x + 12.0F + bw + 6.0F, by, bw, tr("zero"), null, false, () -> {
         for (int axis = 0; axis < 3; axis++) {
            pose[this.partTab][axis].reset();
         }

         this.hold(this.poseTab);
         this.changed();
      });
   }

   private int segmented(DrawContext ctx, float mx, float my, float x, float y, float w, float h, String[] labels, int current, Anim slide, String key) {
      Ui.rect(ctx, x, y, w, h, h / 2.0F, DeckStyle.white(0.05F));
      float cw = w / labels.length;
      float at = slide.to(current);
      Ui.shadow(ctx, x + at * cw + 2.0F, y + 2.0F, cw - 4.0F, h - 4.0F, (h - 4.0F) / 2.0F, 6.0F, DeckStyle.accent(0.0F, 0.3F));
      Ui.gradH(ctx, x + at * cw + 2.0F, y + 2.0F, cw - 4.0F, h - 4.0F, (h - 4.0F) / 2.0F, Theme.accent(0.0F), Theme.accent(0.35F));
      int picked = current;

      for (int i = 0; i < labels.length; i++) {
         int index = i;
         SwingEditorScreen.Hit tab = this.hit(x + i * cw, y, cw, h);
         tab.click = () -> {
            if (key.equals("pose")) {
               this.poseTab = index;
               this.hold(index);
            } else {
               this.partTab = index;
            }
         };
         boolean on = i == current;
         Ui.textCenter(
            ctx,
            on ? Fonts.BOLD : Fonts.REGULAR,
            Ui.ellipsize(Fonts.REGULAR, labels[i], 6.2F, cw - 6.0F),
            x + i * cw + cw / 2.0F,
            y + h / 2.0F,
            6.2F,
            on ? -15856114 : (tab.over(mx, my) ? -723724 : -4473925)
         );
      }

      return picked;
   }

   private static void card(DrawContext ctx, float x, float y, float w, float h) {
      Ui.gradV(ctx, x, y, w, h, 12.0F, -14540254, -15329770);
      Ui.stroke(ctx, x, y, w, h, 12.0F, 1.0F, 385875967);
   }

   private SwingEditorScreen.Hit hit(float x, float y, float w, float h) {
      SwingEditorScreen.Hit hit = new SwingEditorScreen.Hit(x, y, w, h);
      this.hits.add(hit);
      return hit;
   }

   private boolean dragged(String key) {
      return this.dragging != null && this.dragging.key.equals(key);
   }

   private Anim anim(String key) {
      return (Anim)this.hover.computeIfAbsent(key, k -> new Anim(0.0F, 16.0F));
   }

   private SwingEditorScreen.Hit at(float mx, float my) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         SwingEditorScreen.Hit hit = (SwingEditorScreen.Hit)this.hits.get(i);
         if (hit.over(mx, my) && (hit.click != null || hit.drag != null || hit.reset != null)) {
            return hit;
         }
      }

      return null;
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      float mx = (float)(x - this.left) / this.scale;
      float my = (float)(y - this.top) / this.scale;
      this.nameFocused = false;
      SwingEditorScreen.Hit hit = this.at(mx, my);
      if (hit == null) {
         this.confirmDelete = "";
         return true;
      }

      if (button == 1 && hit.reset != null) {
         hit.reset.run();
         ClickGuiScreen.click(false);
         return true;
      }

      if (button != 0) {
         return true;
      }

      if (hit.drag != null) {
         this.dragging = hit;
         hit.drag.to(mx, my, true);
         return true;
      }

      if (hit.click != null) {
         ClickGuiScreen.click(true);
         hit.click.run();
      }

      return true;
   }

   @Override
   protected boolean onMouseDrag(double x, double y, int button, double dx, double dy) {
      if (this.dragging != null && button == 0) {
         this.dragging.drag.to((float)(x - this.left) / this.scale, (float)(y - this.top) / this.scale, false);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onMouseUp(double x, double y, int button) {
      this.dragging = null;
      return true;
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      if (Double.isFinite(vertical) && vertical != 0.0) {
         float mx = (float)(x - this.left) / this.scale;
         float my = (float)(y - this.top) / this.scale;

         for (int i = this.hits.size() - 1; i >= 0; i--) {
            SwingEditorScreen.Hit hit = (SwingEditorScreen.Hit)this.hits.get(i);
            if (hit.wheel != null && hit.over(mx, my)) {
               hit.wheel.by(vertical);
               return true;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   @Override
   protected boolean onKey(int key, int code, int mods) {
      if (this.nameFocused) {
         if (key == 256) {
            this.nameFocused = false;
            return true;
         }

         if (key != 257 && key != 335) {
            return this.nameEdit.handle(key, ctrl(mods), this.name, value -> this.name = value);
         }

         this.save();
         return true;
      } else if (key == 256) {
         this.close();
         return true;
      } else if (key == 32) {
         this.playing = !this.playing;
         return true;
      } else if (ctrl(mods) && key == 83) {
         this.save();
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onChar(String text) {
      if (!this.nameFocused) {
         return false;
      }

      this.nameEdit.insert(this.name, text, value -> this.name = value);
      return true;
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }

   public void removed() {
      SwingPlay.scrub = Float.NaN;
      this.stage.release();
      super.removed();
   }

   @Environment(EnvType.CLIENT)
   private interface Drag {
      void to(float var1, float var2, boolean var3);
   }

   @Environment(EnvType.CLIENT)
   private static final class Hit {
      final float x;
      final float y;
      final float w;
      final float h;
      String key = "";
      Runnable click;
      Runnable reset;
      SwingEditorScreen.Drag drag;
      SwingEditorScreen.Wheel wheel;

      Hit(float x, float y, float w, float h) {
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
      }

      boolean over(float mx, float my) {
         return Ui.hover(mx, my, this.x, this.y, this.w, this.h);
      }
   }

   @Environment(EnvType.CLIENT)
   private final class TimeDrag implements SwingEditorScreen.Drag {
      private final float x;
      private final float w;

      TimeDrag(float x, float w) {
         this.x = x;
         this.w = w;
      }

      @Override
      public void to(float mx, float my, boolean first) {
         SwingEditorScreen.this.playing = false;
         SwingEditorScreen.this.holdPose = -1;
         SwingEditorScreen.this.scrubP = Math.clamp((mx - this.x) / this.w, 0.0F, 1.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   private interface Wheel {
      void by(double var1);
   }
}
