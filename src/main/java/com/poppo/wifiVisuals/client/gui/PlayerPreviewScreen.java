package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public final class PlayerPreviewScreen extends CompatScreen {
   private static final float WIDTH = 680.0F;
   private static final float HEIGHT = 389.0F;
   private static final float VIEW_X = 16.0F;
   private static final float VIEW_Y = 94.0F;
   private static final float VIEW_W = 409.0F;
   private static final float VIEW_H = 250.0F;
   private static final float SETTINGS_X = 439.0F;
   private static final float SETTINGS_W = 225.0F;
   private static final float LIST_TOP = 114.0F;
   private static final float LIST_END = 370.0F;
   private static final float MODULE_ROW = 23.0F;
   private static final int PANEL = -15329770;
   private static final int BORDER = 452984831;
   private final Screen parent;
   private final Stage stage = Stage.playerPreview();
   private final List<Module> modules = List.copyOf(Wifi.modules().in(Category.ENTITY));
   private final List<DeckRows.Row> rows = new ArrayList();
   private final List<DeckRows.Row> visibleRows = new ArrayList();
   private Module module;
   private DeckRows.Row draggingRow;
   private boolean opponent;
   private boolean paused;
   private boolean sound;
   private boolean pickingModule;
   private boolean draggingView;
   private boolean galleryOpen;
   private float x;
   private float y;
   private float scale = 1.0F;
   private float scroll;
   private float scrollMax;

   private PlayerPreviewScreen(Screen parent, Module module) {
      super(Lang.text("wifi.ui.player_preview"));
      this.parent = parent;
      Play play = module.preview();
      this.opponent = play != null && play.targetsOpponent();
      this.stage.opponent(this.opponent);
      this.select(module);
   }

   static void open(Screen parent, Module module) {
      ClickGuiScreen.click(true);
      MinecraftClient.getInstance().setScreen(new PlayerPreviewScreen(parent, module));
   }

   static void entry(DrawContext ctx, float x, float y, float w, float h, boolean hovered) {
      Ui.rect(ctx, x, y, w, h, 6.0F, hovered ? DeckStyle.accent(0.0F, 0.19F) : 318767103);
      Ui.stroke(ctx, x, y, w, h, 6.0F, 1.0F, hovered ? DeckStyle.accent(0.0F, 0.69F) : 452984831);
      float size = Math.min(10.0F, h * 0.5F);
      Ui.icon(ctx, "user", x + 7.0F, y + (h - size) / 2.0F, size, Theme.accent(0.0F));
      Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, Lang.get("wifi.ui.player_preview"), 6.4F, w - 34.0F), x + 21.0F, y + h / 2.0F, 6.4F, -723724);
      Ui.icon(ctx, "chevron_right", x + w - 12.0F, y + (h - 6.0F) / 2.0F, 6.0F, -4473925);
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
      ClickGuiModule menu = Wifi.modules().get(ClickGuiModule.class);
      if (menu.blur.on() && this.client != null && this.client.world != null) {
         this.blur(ctx, delta);
      }

      if (menu.dim.on()) {
         Ui.gradV(ctx, 0.0F, 0.0F, this.width, this.height, 0.0F, -2012607990, -838400249);
      }
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      this.scale = Math.min(1.45F, Math.min(this.width / 706.0F, this.height / 413.0F));
      this.x = (this.width - 680.0F * this.scale) / 2.0F;
      this.y = (this.height - 389.0F * this.scale) / 2.0F;
      this.galleryOpen = OptionGallery.active();
      float mx = this.galleryOpen ? -1.0F : (mouseX - this.x) / this.scale;
      float my = this.galleryOpen ? -1.0F : (mouseY - this.y) / this.scale;
      Ui.push(ctx);
      Ui.translate(ctx, this.x, this.y);
      Ui.scale(ctx, this.scale, this.scale);
      Ui.shadow(ctx, 0.0F, 5.0F, 680.0F, 389.0F, 15.0F, 17.0F, -1493172224);
      Ui.gradV(ctx, 0.0F, 0.0F, 680.0F, 389.0F, 15.0F, -14540254, -15724528);
      Ui.stroke(ctx, 0.0F, 0.0F, 680.0F, 389.0F, 15.0F, 1.0F, 452984831);
      Ui.gradH(ctx, 16.0F, 54.0F, 648.0F, 1.0F, 0.5F, DeckStyle.accent(0.0F, 0.55F), 184549375);
      labelButton(ctx, 16.0F, 15.0F, 74.0F, 24.0F, Lang.get("wifi.ui.preview_back"), "chevron_left", mx, my, false);
      Ui.icon(ctx, "user", 104.0F, 20.0F, 14.0F, Theme.accent(0.0F));
      Ui.textMid(ctx, Fonts.DISPLAY, Lang.get("wifi.ui.player_preview"), 125.0F, 27.0F, 14.0F, -723724);
      this.drawStage(ctx, mx, my);
      this.drawSettings(ctx, mx, my);
      Ui.pop(ctx);
      OptionGallery.render(ctx, this.width, this.height, mouseX, mouseY);
   }

   private void drawStage(DrawContext ctx, float mx, float my) {
      labelButton(ctx, 16.0F, 64.0F, 76.0F, 22.0F, Lang.get("wifi.ui.preview_me"), "user", mx, my, !this.opponent);
      labelButton(ctx, 98.0F, 64.0F, 106.0F, 22.0F, Lang.get("wifi.ui.preview_enemy"), "target", mx, my, this.opponent);
      float right = 425.0F;
      iconButton(ctx, right - 77.0F, 64.0F, "refresh", mx, my, false);
      iconButton(ctx, right - 51.0F, 64.0F, this.paused ? "play" : "pause", mx, my, this.paused);
      iconButton(ctx, right - 25.0F, 64.0F, "music", mx, my, this.sound);
      Ui.gradV(ctx, 16.0F, 94.0F, 409.0F, 250.0F, 8.0F, -14540254, -15790321);
      Ui.pushScissor(ctx, 17.0F, 95.0F, 407.0F, 248.0F);
      if (!this.galleryOpen && this.stage.update(this.module)) {
         StageView.draw(ctx, this.stage, 17.0F, 95.0F, 407.0F, 248.0F);
         this.stage.drawOverlay(ctx, 16.0F, 94.0F, 409.0F, 250.0F);
         float fade = this.stage.fade();
         if (fade > 0.01F) {
            Ui.rect(ctx, 16.0F, 94.0F, 409.0F, 250.0F, 0.0F, Colors.withAlpha(-15987700, fade));
         }
      } else if (!this.galleryOpen) {
         String hint = Lang.get(this.stage.failed() ? "wifi.ui.preview_unavailable" : "wifi.ui.stage.none");
         Ui.textCenter(ctx, Fonts.REGULAR, hint, 220.5F, 219.0F, 8.0F, -4473925);
      }

      Ui.popScissor(ctx);
      Ui.stroke(ctx, 16.0F, 94.0F, 409.0F, 250.0F, 7.0F, 1.0F, 452984831);
      Ui.icon(ctx, "move", 17.0F, 356.0F, 9.0F, -4473925);
      String hint = Lang.get("wifi.ui.preview_orbit");
      if (Ui.hover(mx, my, right - 77.0F, 64.0F, 22.0F, 22.0F)) {
         hint = Lang.get("wifi.ui.preview_replay");
      } else if (Ui.hover(mx, my, right - 51.0F, 64.0F, 22.0F, 22.0F)) {
         hint = Lang.get(this.paused ? "wifi.ui.preview_play" : "wifi.ui.preview_pause");
      } else if (Ui.hover(mx, my, right - 25.0F, 64.0F, 22.0F, 22.0F)) {
         hint = Lang.get(this.sound ? "wifi.ui.preview_mute" : "wifi.ui.preview_sound");
      }

      Ui.textMid(ctx, Fonts.REGULAR, hint, 31.0F, 360.5F, 6.6F, -4473925);
   }

   private void drawSettings(DrawContext ctx, float mx, float my) {
      Ui.rect(ctx, 439.0F, 65.0F, 225.0F, 310.0F, 9.0F, -15329770);
      Ui.stroke(ctx, 439.0F, 65.0F, 225.0F, 310.0F, 9.0F, 1.0F, 452984831);
      Ui.textMid(ctx, Fonts.BOLD, Lang.get("wifi.ui.preview_effect"), 450.0F, 75.0F, 6.5F, -4473925);
      labelButton(
         ctx, 447.0F, 83.0F, 209.0F, 23.0F, this.module.displayName(), this.pickingModule ? "chevron_left" : this.module.icon, mx, my, this.pickingModule
      );
      if (!this.pickingModule) {
         Ui.icon(ctx, "chevron_down", 642.0F, 92.0F, 7.0F, -4473925);
      }

      float listHeight = 256.0F;
      float ry = 114.0F - this.scroll;
      this.visibleRows.clear();
      Ui.pushScissor(ctx, 441.0F, 114.0F, 221.0F, listHeight);
      if (this.pickingModule) {
         for (Module candidate : this.modules) {
            if (ry + 23.0F > 114.0F && ry < 370.0F) {
               labelButton(ctx, 447.0F, ry, 209.0F, 20.0F, candidate.displayName(), candidate.icon, mx, my, candidate == this.module);
            }

            ry += 23.0F;
         }
      } else {
         boolean hoverAllowed = Ui.hover(mx, my, 439.0F, 114.0F, 225.0F, listHeight) && this.draggingRow == null;

         for (DeckRows.Row row : this.rows) {
            if (row.visible()) {
               float rw = 197.0F;
               float h = row.height(rw);
               if (row.setting.section() != null) {
                  if (ry + 14.0F > 114.0F && ry < 370.0F) {
                     Ui.textMid(ctx, Fonts.BOLD, Lang.get(row.setting.section()), 453.0F, ry + 7.0F, 5.6F, Theme.accent(0.1F));
                  }

                  ry += 14.0F;
               }

               row.layout(453.0F, ry, rw);
               if (ry + h > 114.0F && ry < 370.0F) {
                  this.visibleRows.add(row);
                  row.render(ctx, mx, my, hoverAllowed || row == this.draggingRow);
               }

               ry += h + 2.0F;
            }
         }

         if (this.visibleRows.isEmpty() && this.scroll == 0.0F) {
            Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.no_settings"), 551.5F, 130.0F, 6.5F, -4473925);
         }
      }

      Ui.popScissor(ctx);
      float contentHeight = ry + this.scroll - 114.0F;
      this.scrollMax = Math.max(0.0F, contentHeight - listHeight);
      this.scroll = Math.min(this.scroll, this.scrollMax);
      if (this.scrollMax > 0.0F) {
         float h = Math.max(12.0F, listHeight * listHeight / contentHeight);
         Ui.rect(ctx, 660.0F, 114.0F + (listHeight - h) * this.scroll / this.scrollMax, 1.5F, h, 0.75F, DeckStyle.accent(0.0F, 0.55F));
      }
   }

   private static void iconButton(DrawContext ctx, float x, float y, String icon, float mx, float my, boolean active) {
      boolean hovered = Ui.hover(mx, my, x, y, 22.0F, 22.0F);
      buttonBackground(ctx, x, y, 22.0F, 22.0F, active, hovered);
      Ui.icon(ctx, icon, x + 6.0F, y + 6.0F, 10.0F, active ? Theme.accent(0.0F) : (hovered ? -723724 : -4473925));
   }

   private static void labelButton(DrawContext ctx, float x, float y, float w, float h, String label, String icon, float mx, float my, boolean active) {
      boolean hovered = Ui.hover(mx, my, x, y, w, h);
      buttonBackground(ctx, x, y, w, h, active, hovered);
      Ui.icon(ctx, icon, x + 7.0F, y + (h - 9.0F) / 2.0F, 9.0F, active ? Theme.accent(0.0F) : -4473925);
      Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, label, 7.0F, w - 35.0F), x + 21.0F, y + h / 2.0F, 7.0F, -723724);
   }

   private static void buttonBackground(DrawContext ctx, float x, float y, float w, float h, boolean active, boolean hovered) {
      Ui.rect(ctx, x, y, w, h, 6.0F, active ? DeckStyle.accent(0.0F, 0.18F) : (hovered ? 452984831 : 268435455));
      Ui.stroke(ctx, x, y, w, h, 6.0F, 1.0F, active ? DeckStyle.accent(0.0F, 0.55F) : 452984831);
   }

   private void select(Module selected) {
      this.module = selected;
      this.rows.clear();

      for (Setting<?> setting : this.module.settings()) {
         DeckRows.Row row = DeckRows.of(setting);
         if (row != null) {
            this.rows.add(row);
         }
      }

      this.pickingModule = false;
      this.scroll = 0.0F;
      this.visibleRows.clear();
   }

   @Override
   protected boolean onMouseDown(double mouseX, double mouseY, int button) {
      if (OptionGallery.active()) {
         return OptionGallery.mouseClicked(mouseX, mouseY, button);
      }

      float mx = this.localX(mouseX);
      float my = this.localY(mouseY);
      if (!Ui.hover(mx, my, 439.0F, 114.0F, 225.0F, 256.0F)) {
         if (button != 0) {
            return false;
         }

         float right = 425.0F;
         if (Ui.hover(mx, my, 16.0F, 15.0F, 74.0F, 24.0F)) {
            this.close();
         } else if (Ui.hover(mx, my, 16.0F, 64.0F, 76.0F, 22.0F)) {
            this.setOpponent(false);
         } else if (Ui.hover(mx, my, 98.0F, 64.0F, 106.0F, 22.0F)) {
            this.setOpponent(true);
         } else if (Ui.hover(mx, my, right - 77.0F, 64.0F, 22.0F, 22.0F)) {
            this.replay();
         } else if (Ui.hover(mx, my, right - 51.0F, 64.0F, 22.0F, 22.0F)) {
            this.stage.paused(this.paused = !this.paused);
         } else if (Ui.hover(mx, my, right - 25.0F, 64.0F, 22.0F, 22.0F)) {
            this.stage.sound(this.sound = !this.sound);
         } else if (Ui.hover(mx, my, 447.0F, 83.0F, 209.0F, 23.0F)) {
            this.pickingModule = !this.pickingModule;
            this.scroll = 0.0F;
         } else if (Ui.hover(mx, my, 16.0F, 94.0F, 409.0F, 250.0F)) {
            this.draggingView = true;
         }

         return true;
      } else {
         if (this.pickingModule && button == 0) {
            int index = (int)((my - 114.0F + this.scroll) / 23.0F);
            if (index < this.modules.size()) {
               this.select((Module)this.modules.get(index));
            }
         } else if (!this.pickingModule) {
            for (DeckRows.Row row : this.visibleRows) {
               if (row.visible() && row.mouseClicked(mx, my, button)) {
                  if (row.isDragging()) {
                     this.draggingRow = row;
                  }
                  break;
               }
            }
         }

         return true;
      }
   }

   private void setOpponent(boolean enemy) {
      if (this.opponent != enemy) {
         this.opponent = enemy;
         this.stage.opponent(enemy);
         ClickGuiScreen.click(true);
      }
   }

   private void replay() {
      this.stage.paused(this.paused = false);
      this.stage.replay();
   }

   private float localX(double pixel) {
      return (float)((pixel - this.x) / this.scale);
   }

   private float localY(double pixel) {
      return (float)((pixel - this.y) / this.scale);
   }

   @Override
   protected boolean onMouseDrag(double mouseX, double mouseY, int button, double dx, double dy) {
      if (this.draggingRow != null) {
         this.draggingRow.mouseDragged(this.localX(mouseX), this.localY(mouseY), false);
         return true;
      } else if (this.draggingView) {
         this.stage.orbit((float)(dx / this.scale * 0.62F));
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onMouseUp(double mouseX, double mouseY, int button) {
      if (this.draggingRow != null) {
         this.draggingRow.mouseReleased();
      }

      this.draggingRow = null;
      this.draggingView = false;
      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (!Double.isFinite(verticalAmount)) {
         return true;
      }

      if (OptionGallery.active()) {
         return OptionGallery.mouseScrolled(verticalAmount);
      }

      float mx = this.localX(mouseX);
      float my = this.localY(mouseY);
      if (Ui.hover(mx, my, 439.0F, 114.0F, 225.0F, 256.0F)) {
         this.scroll = Math.clamp(this.scroll - (float)verticalAmount * 28.0F, 0.0F, this.scrollMax);
      } else if (Ui.hover(mx, my, 16.0F, 94.0F, 409.0F, 250.0F)) {
         this.stage.zoom((float)Math.pow(0.9, Math.clamp(verticalAmount, -8.0, 8.0)));
      }

      return true;
   }

   @Override
   protected boolean onKey(int key, int scancode, int modifiers) {
      if (OptionGallery.active()) {
         return OptionGallery.keyPressed(key, ctrl(modifiers));
      }

      if (key == 256) {
         if (this.pickingModule) {
            this.pickingModule = false;
            this.scroll = 0.0F;
         } else {
            this.close();
         }

         return true;
      } else if (key == 32) {
         this.stage.paused(this.paused = !this.paused);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onChar(String text) {
      return OptionGallery.active() && OptionGallery.charTyped(text);
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }

   public void removed() {
      OptionGallery.close();
      this.stage.release();
      super.removed();
   }
}
