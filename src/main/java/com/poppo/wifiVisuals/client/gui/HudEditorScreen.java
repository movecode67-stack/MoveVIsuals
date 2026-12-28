package com.poppo.wifiVisuals.client.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Keys;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.hud.HudManager;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.hud.FloatingHud;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public class HudEditorScreen extends CompatScreen {
   private static final float SNAP = 4.0F;
   private static final float M = 8.0F;
   private static final float DOCK_W = 150.0F;
   private static final float ROW_H = 26.0F;
   private static final float HEAD_H = 40.0F;
   private static final float FOOT_H = 44.0F;
   private static final float DRAWER_W = 222.0F;
   private static final float ISLAND_MARGIN = 6.0F;
   private static final Path PREFS = FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("hud-editor.json");
   private static float dockX = Float.NaN;
   private static float dockY = Float.NaN;
   private static boolean dockRight;
   private static boolean dockSet;
   private static boolean dockHidden;
   private static boolean prefsLoaded;
   private final Screen parent;
   private final Anim open = new Anim(0.0F, 9.0F);
   private final Map<String, Anim> anims = new HashMap();
   private float mx;
   private float my;
   private HudModule selected;
   private HudModule pressed;
   private HudModule dragging;
   private float pressX;
   private float pressY;
   private float grabX;
   private float grabY;
   private boolean grabCentered;
   private JsonObject dragStart;
   private float guideX = Float.NaN;
   private float guideY = Float.NaN;
   private HudModule rowPress;
   private boolean rowWasOn;
   private boolean rowOut;
   private boolean headPress;
   private boolean headMoved;
   private float headGrabX;
   private float headGrabY;
   private float headPressX;
   private float headPressY;
   private HudModule pulling;
   private JsonObject pullStart;
   private final Anim sink = new Anim(0.0F, 12.0F);
   private final Anim lift = new Anim(0.0F, 12.0F);
   private String lastPartLabel = "";
   private float[] lastPartBounds;
   private final Anim partLabel = new Anim(0.0F, 12.0F);
   private final Anim dropLabel = new Anim(0.0F, 12.0F);
   private boolean sideChosen;
   private final Anim hide = new Anim(0.0F, 14.0F);
   private float listX;
   private float listY;
   private float listW = 150.0F;
   private float listH;
   private float listScroll;
   private float listScrollTarget;
   private float listTop;
   private float listBottom;
   private boolean listShown;
   private final List<HudModule> rowOrder = new ArrayList();
   private Module drawer;
   private Module drawerShown;
   private final Anim drawerOpen = new Anim(0.0F, 14.0F);
   private final Anim drawerHeight = new Anim(180.0F, 14.0F);
   private final List<HudEditorScreen.Group> groups = new ArrayList();
   private float drawerX;
   private float drawerY;
   private float drawerW = 222.0F;
   private float drawerH;
   private float bodyTop;
   private float bodyBottom;
   private float bodyScroll;
   private float bodyScrollTarget;
   private float natural = 180.0F;
   private float[] drawerBox;
   private float[] hintBox;
   private DeckRows.Row dragRow;
   private boolean listening;
   private String tip;
   private long tipSince;
   private String tipKey;
   private final float[] dClose = new float[4];
   private final float[] dEnabled = new float[4];
   private final float[] dKey = new float[4];
   private final float[] dReset = new float[4];
   private final float[] dResetPos = new float[4];
   private static final String[][] HINTS = new String[][]{
      {"wifi.ui.hint_drag_key", "wifi.ui.hint_drag"},
      {"wifi.ui.hint_wheel_key", "wifi.ui.hint_wheel"},
      {"wifi.ui.hint_rmb_key", "wifi.ui.hint_rmb"},
      {"wifi.ui.hint_mmb_key", "wifi.ui.hint_mmb"},
      {"wifi.ui.hint_del_key", "wifi.ui.hint_del"}
   };

   private static void loadPrefs() {
      if (!prefsLoaded) {
         prefsLoaded = true;

         try {
            if (!Files.exists(PREFS, new LinkOption[0])) {
               return;
            }

            JsonObject o = JsonParser.parseString(Files.readString(PREFS, StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("dockX") && o.has("dockY")) {
               dockX = o.get("dockX").getAsFloat();
               dockY = o.get("dockY").getAsFloat();
            }

            if (o.has("dockRight")) {
               dockRight = o.get("dockRight").getAsBoolean();
            }

            if (o.has("dockSet")) {
               dockSet = o.get("dockSet").getAsBoolean();
            }

            if (o.has("dockHidden")) {
               dockHidden = o.get("dockHidden").getAsBoolean();
            }
         } catch (Exception e) {
            WifiVisualsClient.LOGGER.debug("Could not read the HUD editor settings", e);
         }
      }
   }

   private static void savePrefs() {
      try {
         JsonObject o = new JsonObject();
         if (!Float.isNaN(dockX)) {
            o.addProperty("dockX", dockX);
            o.addProperty("dockY", dockY);
         }

         o.addProperty("dockRight", dockRight);
         o.addProperty("dockSet", dockSet);
         o.addProperty("dockHidden", dockHidden);
         Files.createDirectories(PREFS.getParent(), new FileAttribute[0]);
         Files.writeString(PREFS, o.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
      } catch (Exception e) {
         WifiVisualsClient.LOGGER.debug("Could not save the HUD editor settings", e);
      }
   }

   public HudEditorScreen(Screen parent) {
      super(Text.literal("HUD"));
      this.parent = parent;
      loadPrefs();
   }

   public boolean shouldPause() {
      return false;
   }

   private List<HudModule> elements() {
      List<HudModule> out = new ArrayList();

      for (Module m : Wifi.modules().all()) {
         if (m instanceof HudModule h && h.isEnabled() && !FloatingHud.holds(h)) {
            out.add(h);
         }
      }

      return out;
   }

   private static List<HudModule> sorted() {
      List<HudModule> out = new ArrayList();

      for (Module m : Wifi.modules().all()) {
         if (m instanceof HudModule h) {
            out.add(h);
         }
      }

      out.sort(Comparator.comparing(Module::displayName, String.CASE_INSENSITIVE_ORDER));
      return out;
   }

   private static FloatingHud island() {
      FloatingHud f = FloatingHud.get();
      return f != null && f.isEnabled() ? f : null;
   }

   private float anim(String id, boolean on) {
      return ((Anim)this.anims.computeIfAbsent(id, k -> new Anim(0.0F, 14.0F))).to(on ? 1.0F : 0.0F);
   }

   private float x(HudModule h) {
      return h.screenX(this.width);
   }

   private float y(HudModule h) {
      return h.screenY(this.height);
   }

   private static boolean in(float[] r, double x, double y) {
      return r != null && x >= r[0] && x < r[2] && y >= r[1] && y < r[3];
   }

   private static float[] box(float[] r, float x, float y, float w, float h) {
      r[0] = x;
      r[1] = y;
      r[2] = x + w;
      r[3] = y + h;
      return r;
   }

   private boolean overList(double x, double y) {
      return this.listShown && x >= this.listX && x < this.listX + this.listW && y >= this.listY && y < this.listY + this.listH;
   }

   private boolean overDockButton(double x, double y) {
      return !this.listShown && x >= this.listX && x < this.listX + 90.0F && y >= this.listY && y < this.listY + 20.0F;
   }

   private boolean overUi(double x, double y) {
      return this.overList(x, y) || this.overDockButton(x, y) || in(this.drawerBox, x, y) || in(this.hintBox, x, y);
   }

   private HudModule elementAt(double x, double y) {
      if (this.overUi(x, y)) {
         return null;
      }

      List<HudModule> list = this.elements();

      for (int i = list.size() - 1; i >= 0; i--) {
         HudModule h = (HudModule)list.get(i);
         if (Ui.hover(x, y, this.x(h) - 2.0F, this.y(h) - 2.0F, h.scaledWidth() + 4.0F, h.scaledHeight() + 4.0F)) {
            return h;
         }
      }

      return null;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      this.mx = mouseX;
      this.my = mouseY;
      float e = Easing.outCubic(this.open.to(1.0F));
      if (this.selected != null && !this.selected.isEnabled()) {
         this.selected = null;
      }

      this.drawBackdrop(ctx, e);
      float td = this.client != null ? Mc.tickDelta() : 0.0F;
      int a0 = Theme.accent(0.0F);
      FloatingHud island = island();
      String dockKey = this.dragging != null && island != null && this.dragging != island ? FloatingHud.partFor(this.dragging) : null;
      String pullKey = this.pulling != null ? FloatingHud.partFor(this.pulling) : null;
      boolean overIsland = island != null && (dockKey != null || pullKey != null) && island.over(this.mx, this.my, this.width, this.height, 6.0F);
      String hoverKey = null;
      if (island != null && this.dragging == null && this.pulling == null && !this.overUi(this.mx, this.my)) {
         String k = island.partAt(this.mx, this.my, this.width, this.height);
         if (k != null && island.heldBy(k) != null) {
            hoverKey = k;
         }
      }

      if (island != null) {
         island.editorState(dockKey != null && overIsland ? dockKey : null, dockKey != null, pullKey, pullKey != null && !overIsland, hoverKey);
      }

      float sk = Easing.smooth(this.sink.to(dockKey != null && overIsland ? 1.0F : 0.0F));
      float lk = Easing.smooth(this.lift.to(pullKey != null && !overIsland ? 1.0F : 0.0F));
      HudModule hovered = this.dragging == null && this.pulling == null && this.rowPress == null && !this.headPress && hoverKey == null
         ? this.elementAt(this.mx, this.my)
         : null;
      List<HudModule> tags = new ArrayList();
      List<Float> tagA = new ArrayList();

      for (HudModule h : this.elements()) {
         boolean drag = h == this.dragging;
         if (drag && sk > 0.001F) {
            Ui.push(ctx);
            Ui.translate(ctx, this.mx, this.my);
            Ui.scale(ctx, 1.0F - 0.35F * sk);
            Ui.translate(ctx, -this.mx, -this.my);
            Ui.pushAlpha(1.0F - 0.7F * sk);
            HudManager.drawElement(ctx, h, td, this.width, this.height, true);
            Ui.popAlpha();
            Ui.pop(ctx);
         } else {
            HudManager.drawElement(ctx, h, td, this.width, this.height, true);
         }

         boolean sel = h == this.selected || drag;
         float hv = this.anim("el:" + h.id, h == hovered || sel);
         float sv = this.anim("el:" + h.id + ":s", sel);
         float bx = this.x(h) - 2.0F;
         float by = this.y(h) - 2.0F;
         float bw = h.scaledWidth() + 4.0F;
         float bh = h.scaledHeight() + 4.0F;
         Ui.pushAlpha(drag ? 1.0F - sk : 1.0F);
         if (hv > 0.01F) {
            Ui.rect(ctx, bx, by, bw, bh, 3.0F, Colors.withAlpha(a0, 0.06F * hv + 0.05F * sv));
         }

         if (sv > 0.01F) {
            Ui.stroke(ctx, bx, by, bw, bh, 3.0F, 0.6F, Colors.withAlpha(a0, 0.7F * sv));
         }

         brackets(ctx, bx, by, bw, bh, Math.min(6.0F, Math.min(bw, bh) / 3.0F), Colors.lerp(1728053247, a0, hv));
         Ui.popAlpha();
         if (hv > 0.01F && this.pulling == null) {
            tags.add(h);
            tagA.add(hv * (drag ? 1.0F - sk : 1.0F));
         }
      }

      if (this.pulling != null) {
         float w = this.pulling.scaledWidth();
         float hh = this.pulling.scaledHeight();
         float px = Math.max(0.0F, Math.min(this.width - w, this.mx - w / 2.0F));
         float py = Math.max(0.0F, Math.min(this.height - hh, this.my - hh / 2.0F));
         this.pulling.setScreenPos(px, py, this.width, this.height);
         if (lk > 0.01F) {
            float cx = px + w / 2.0F;
            float cy = py + hh / 2.0F;
            Ui.push(ctx);
            Ui.translate(ctx, cx, cy);
            Ui.scale(ctx, 0.6F + 0.4F * lk);
            Ui.translate(ctx, -cx, -cy);
            Ui.pushAlpha(lk);
            HudManager.drawElement(ctx, this.pulling, td, this.width, this.height, true);
            brackets(ctx, px - 2.0F, py - 2.0F, w + 4.0F, hh + 4.0F, 6.0F, a0);
            Ui.popAlpha();
            Ui.pop(ctx);
         }
      }

      for (int i = 0; i < tags.size(); i++) {
         this.tag(ctx, (HudModule)tags.get(i), (Float)tagA.get(i));
      }

      if (island != null) {
         if (hoverKey != null) {
            this.lastPartLabel = island.heldBy(hoverKey).displayName() + "  ·  " + Lang.get("wifi.ui.hud_pull_out");
            this.lastPartBounds = island.partBounds(hoverKey, this.width, this.height);
         }

         float pl = this.partLabel.to(hoverKey != null ? 1.0F : 0.0F);
         if (pl > 0.01F && this.lastPartBounds != null) {
            this.plainTag(ctx, this.lastPartLabel, this.lastPartBounds[0], this.lastPartBounds[1], this.lastPartBounds[3], pl);
         }

         float dl = this.dropLabel.to(dockKey != null && overIsland ? 1.0F : 0.0F);
         if (dl > 0.01F) {
            this.plainTag(ctx, Lang.get("wifi.ui.hud_drop_in"), island.screenX(this.width), island.screenY(this.height), island.scaledHeight(), dl);
         }
      }

      if (this.dragging != null) {
         int gc = Colors.withAlpha(a0, 0.9F * (1.0F - sk));
         if (!Float.isNaN(this.guideX)) {
            for (float yy = 0.0F; yy < this.height; yy += 7.0F) {
               Ui.rect(ctx, this.guideX - 0.4F, yy, 0.8F, 4.0F, 0.0F, gc);
            }
         }

         if (!Float.isNaN(this.guideY)) {
            for (float xx = 0.0F; xx < this.width; xx += 7.0F) {
               Ui.rect(ctx, xx, this.guideY - 0.4F, 4.0F, 0.8F, 0.0F, gc);
            }
         }
      }

      Ui.pushAlpha(e);
      this.dockAndDrawer(ctx);
      this.hints(ctx);
      Ui.popAlpha();
      this.tooltip(ctx);
   }

   private void drawBackdrop(DrawContext ctx, float e) {
      Ui.rect(ctx, 0.0F, 0.0F, this.width, this.height, 0.0F, Colors.withAlpha(329226, 0.3F * e));
      Ui.pushAlpha(e);

      for (int i = 1; i * 16 < this.width; i++) {
         Ui.rect(ctx, i * 16 - 0.3F, 0.0F, 0.6F, this.height, 0.0F, i % 4 == 0 ? 268435455 : 134217727);
      }

      for (int i = 1; i * 16 < this.height; i++) {
         Ui.rect(ctx, 0.0F, i * 16 - 0.3F, this.width, 0.6F, 0.0F, i % 4 == 0 ? 268435455 : 134217727);
      }

      Ui.gradV(ctx, 0.0F, 0.0F, this.width, 48.0F, 0.0F, 1342177280, 0);
      Ui.gradV(ctx, 0.0F, this.height - 48, this.width, 48.0F, 0.0F, 0, 1342177280);
      Ui.rect(ctx, this.width / 2.0F - 0.4F, this.height / 2.0F - 6.0F, 0.8F, 12.0F, 0.0F, 1107296255);
      Ui.rect(ctx, this.width / 2.0F - 6.0F, this.height / 2.0F - 0.4F, 12.0F, 0.8F, 0.0F, 1107296255);
      Ui.popAlpha();
   }

   private static void brackets(DrawContext ctx, float x, float y, float w, float h, float len, int col) {
      float t = 0.8F;
      Ui.rect(ctx, x, y, len, t, 0.0F, col);
      Ui.rect(ctx, x, y + t, t, len - t, 0.0F, col);
      Ui.rect(ctx, x + w - len, y, len, t, 0.0F, col);
      Ui.rect(ctx, x + w - t, y + t, t, len - t, 0.0F, col);
      Ui.rect(ctx, x, y + h - t, len, t, 0.0F, col);
      Ui.rect(ctx, x, y + h - len, t, len - t, 0.0F, col);
      Ui.rect(ctx, x + w - len, y + h - t, len, t, 0.0F, col);
      Ui.rect(ctx, x + w - t, y + h - len, t, len - t, 0.0F, col);
   }

   private void tag(DrawContext ctx, HudModule h, float a) {
      String name = h.displayName();
      String info = this.dragging == h ? Math.round(this.x(h)) + ", " + Math.round(this.y(h)) : Math.round(h.scale.f() * 100.0F) + "%";
      float tw = Ui.width(Fonts.BOLD, name, 6.2F);
      float iw = Ui.width(Fonts.REGULAR, info, 6.2F);
      float pw = 12.0F + tw + 5.0F + iw + 6.0F;
      float ph = 11.0F;
      float px = Math.max(2.0F, Math.min(this.width - pw - 2.0F, this.x(h) - 2.0F));
      float py = this.y(h) - 2.0F - ph - 3.0F;
      if (py < 2.0F) {
         py = this.y(h) + h.scaledHeight() + 5.0F;
      }

      Ui.pushAlpha(a);
      Ui.rect(ctx, px, py, pw, ph, 3.5F, -267514350);
      Ui.stroke(ctx, px, py, pw, ph, 3.5F, 0.6F, Colors.withAlpha(Theme.accent(0.0F), 0.5F));
      Ui.circle(ctx, px + 6.5F, py + ph / 2.0F, 1.8F, Theme.accent(0.0F));
      Ui.textMid(ctx, Fonts.BOLD, name, px + 11.0F, py + ph / 2.0F, 6.2F, -723723);
      Ui.textMid(ctx, Fonts.REGULAR, info, px + 11.0F + tw + 5.0F, py + ph / 2.0F, 6.2F, -7368817);
      Ui.popAlpha();
   }

   private void plainTag(DrawContext ctx, String text, float x, float y, float h, float a) {
      float pw = Ui.width(Fonts.BOLD, text, 6.2F) + 17.0F;
      float ph = 11.0F;
      float px = Math.max(2.0F, Math.min(this.width - pw - 2.0F, x - 2.0F));
      float py = y - 2.0F - ph - 3.0F;
      if (py < 2.0F) {
         py = y + h + 5.0F;
      }

      Ui.pushAlpha(a);
      Ui.rect(ctx, px, py, pw, ph, 3.5F, -267514350);
      Ui.stroke(ctx, px, py, pw, ph, 3.5F, 0.6F, Colors.withAlpha(Theme.accent(0.0F), 0.5F));
      Ui.circle(ctx, px + 6.5F, py + ph / 2.0F, 1.8F, Theme.accent(0.0F));
      Ui.textMid(ctx, Fonts.BOLD, text, px + 11.0F, py + ph / 2.0F, 6.2F, -723723);
      Ui.popAlpha();
   }

   private float covered(boolean right) {
      float x1 = right ? this.width - 8.0F - 150.0F - 4.0F : 0.0F;
      float x2 = right ? this.width : 162.0F;
      float y2 = Math.min(this.height, 338.0F);
      float sum = 0.0F;

      for (HudModule h : this.elements()) {
         float ox = Math.max(0.0F, Math.min(x2, this.x(h) + h.scaledWidth()) - Math.max(x1, this.x(h)));
         float oy = Math.max(0.0F, Math.min(y2, this.y(h) + h.scaledHeight()) - Math.max(0.0F, this.y(h)));
         sum += ox * oy;
      }

      return sum;
   }

   private void dockAndDrawer(DrawContext ctx) {
      if (!this.sideChosen) {
         this.sideChosen = true;
         if (!dockSet && Float.isNaN(dockX)) {
            dockRight = this.covered(false) > this.covered(true);
         }
      }

      float he = Easing.inOutCubic(this.hide.to(dockHidden ? 1.0F : 0.0F));
      List<HudModule> mods = sorted();
      this.listH = Math.max(110.0F, Math.min(this.height - 16.0F, 40.0F + mods.size() * 26.0F + 4.0F + 44.0F));
      float baseX = Float.isNaN(dockX) ? (dockRight ? this.width - 8.0F - 150.0F : 8.0F) : dockX;
      float baseY = Float.isNaN(dockX) ? 8.0F : dockY;
      baseX = Math.max(2.0F, Math.min(this.width - 150.0F - 2.0F, baseX));
      baseY = Math.max(2.0F, Math.min(this.height - this.listH - 2.0F, baseY));
      boolean right = baseX + 75.0F > this.width / 2.0F;
      this.listX = baseX + (right ? 1 : -1) * 24 * he;
      this.listY = baseY;
      this.listShown = this.hide.get() < 0.5F;
      this.drawerBox = null;
      float k = this.drawerOpen.to(this.drawer != null ? 1.0F : 0.0F);
      if (this.drawer != null) {
         this.drawerShown = this.drawer;
      }

      if (this.drawer == null && k < 0.005F) {
         this.drawerShown = null;
      }

      if (this.drawerShown != null && k > 0.005F) {
         float so = Easing.inOutCubic(k);
         this.drawerW = 222.0F;
         this.drawerH = this.drawerHeight.to(Math.max(180.0F, Math.min(this.height - 16.0F, this.natural)));
         float inner = right ? this.listX - 8.0F - this.drawerW : this.listX + 150.0F + 8.0F;
         float edge = right ? this.width - 8.0F - this.drawerW : 8.0F;
         this.drawerX = inner + (edge - inner) * he + (right ? 1 : -1) * (1.0F - so) * 30.0F;
         this.drawerY = Math.max(8.0F, Math.min(this.height - 8.0F - this.drawerH, baseY));
         Ui.pushAlpha(Math.min(1.0F, k * 1.5F) * (this.dragging != null ? 0.35F : 1.0F));
         this.drawDrawer(ctx, this.drawerShown, this.drawerX, this.drawerY, this.drawerW, this.drawerH);
         Ui.popAlpha();
         this.drawerBox = new float[]{this.drawerX, this.drawerY, this.drawerX + this.drawerW, this.drawerY + this.drawerH};
      }

      if (he > 0.01F) {
         this.dockButton(ctx, mods, right, he);
      }

      if (he < 0.99F) {
         Ui.pushAlpha(1.0F - he);
         this.dock(ctx, mods, right);
         Ui.popAlpha();
      }
   }

   private static void window(DrawContext ctx, float x, float y, float w, float h, float r) {
      DeckStyle.glass(ctx, x, y, w, h, r, 0.95F * Math.max(0.6F, Theme.glassOpacity()) + 0.05F, 1.0F);
   }

   private static void emblem(DrawContext ctx, float cx, float cy, float s) {
      Ui.shadow(ctx, cx - s / 2.0F, cy - s / 2.0F, s, s, s * 0.3F, 4.0F, Colors.withAlpha(Theme.accent(0.0F), 0.35F));
      Ui.rect4(ctx, cx - s / 2.0F, cy - s / 2.0F, s, s, s * 0.3F, Theme.accent(0.0F), Theme.accent(0.25F), Theme.accent(0.5F), Theme.accent(0.25F));
      Ui.icon(ctx, "layers", cx - s * 0.3F, cy - s * 0.3F, s * 0.6F, -15263977);
   }

   private void dock(DrawContext ctx, List<HudModule> mods, boolean right) {
      float x = this.listX;
      float y = this.listY;
      float dw = this.listW;
      float dh = this.listH;
      window(ctx, x, y, dw, dh, 12.0F);
      float hhv = this.anim("dock:head", this.listShown && Ui.hover(this.mx, this.my, x, y, dw - 50.0F, 40.0F) || this.headPress && this.headMoved);
      if (hhv > 0.01F) {
         Ui.rect(ctx, x + 3.0F, y + 3.0F, dw - 6.0F, 34.0F, 9.0F, Colors.withAlpha(16777215, 0.035F * hhv));
      }

      emblem(ctx, x + 18.0F, y + 20.0F, 15.0F);
      Ui.textMid(ctx, Fonts.BOLD, Lang.get("wifi.ui.hud_title"), x + 31.0F, y + 16.0F, 8.6F, -723723);
      long shown = mods.stream().filter(Module::isEnabled).count();
      Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.ui.hud_shown", shown, mods.size()), x + 31.0F, y + 26.0F, 6.0F, -7368817);
      float bx = x + dw - 20.0F;
      this.headButton(ctx, "dock:fold", bx, y + 13.0F, "eye_off");
      this.headButton(ctx, "dock:side", bx - 15.0F, y + 13.0F, right ? "chevron_left" : "chevron_right");
      Ui.rect(ctx, x + 10.0F, y + 40.0F - 1.0F, dw - 20.0F, 0.6F, 0.0F, 335544319);
      this.listTop = y + 40.0F + 3.0F;
      this.listBottom = y + dh - 44.0F;
      float lh = this.listBottom - this.listTop;
      float content = mods.size() * 26.0F + 2.0F;
      float maxScroll = Math.max(0.0F, content - lh);
      this.listScrollTarget = Math.max(0.0F, Math.min(maxScroll, this.listScrollTarget));
      this.listScroll = this.listScroll + (this.listScrollTarget - this.listScroll) * Math.min(1.0F, Frame.delta() * 16.0F);
      this.rowOrder.clear();
      Ui.pushScissor(ctx, x, this.listTop, dw, lh);
      float ry = this.listTop - this.listScroll;

      for (HudModule m : mods) {
         this.rowOrder.add(m);
         if (ry + 26.0F >= this.listTop && ry <= this.listBottom) {
            this.row(ctx, m, x + 5.0F, ry, dw - 10.0F);
         }

         ry += 26.0F;
      }

      Ui.popScissor(ctx);
      if (maxScroll > 0.5F) {
         float track = lh - 4.0F;
         float thumb = Math.max(14.0F, track * lh / content);
         Ui.rect(ctx, x + dw - 5.0F, this.listTop + 2.0F + (track - thumb) * (this.listScroll / maxScroll), 2.2F, thumb, 1.1F, 822083583);
      }

      float fy = y + dh - 44.0F;
      Ui.rect(ctx, x + 10.0F, fy, dw - 20.0F, 0.6F, 0.0F, 335544319);
      Ui.textCenter(
         ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, Lang.get("wifi.ui.hud_dock_hint"), 5.6F, dw - 16.0F), x + dw / 2.0F, fy + 9.0F, 5.6F, -10592674
      );
      float half = (dw - 20.0F - 5.0F) / 2.0F;
      this.button(ctx, "dock:reset", "refresh", Lang.get("wifi.ui.hud_reset"), x + 10.0F, fy + 17.0F, half, 18.0F, false);
      this.button(ctx, "dock:done", "check", Lang.get("wifi.ui.done"), x + 15.0F + half, fy + 17.0F, half, 18.0F, true);
      if (this.dragging != null) {
         float dv = this.anim("dock:drop", this.overList(this.mx, this.my));
         Ui.rect(ctx, x + 3.0F, y + 3.0F, dw - 6.0F, dh - 6.0F, 10.0F, Colors.withAlpha(16733040, 0.05F + 0.14F * dv));
         Ui.stroke(ctx, x + 3.0F, y + 3.0F, dw - 6.0F, dh - 6.0F, 10.0F, 0.75F, Colors.withAlpha(16733040, 0.25F + 0.6F * dv));
         if (dv > 0.01F && dh > 40.0F) {
            Ui.pushAlpha(dv);
            Ui.rect(ctx, x + dw / 2.0F - 44.0F, y + dh / 2.0F - 16.0F, 88.0F, 32.0F, 8.0F, -267251182);
            Ui.icon(ctx, "close", x + dw / 2.0F - 5.0F, y + dh / 2.0F - 12.0F, 10.0F, -44176);
            Ui.textCenter(ctx, Fonts.BOLD, Lang.get("wifi.ui.hud_drop_hide"), x + dw / 2.0F, y + dh / 2.0F + 7.0F, 6.4F, -723723);
            Ui.popAlpha();
         }
      }
   }

   private void dockButton(DrawContext ctx, List<HudModule> mods, boolean right, float he) {
      long shown = mods.stream().filter(Module::isEnabled).count();
      String label = Lang.get("wifi.ui.hud_title") + "  " + shown + "/" + mods.size();
      float bw = 30.0F + Ui.width(Fonts.BOLD, label, 6.6F);
      float bh = 20.0F;
      float bx = Math.max(2.0F, Math.min(this.width - bw - 2.0F, right ? this.listX + 150.0F - bw : this.listX));
      float by = this.listY;
      float hv = this.anim("dock:open", Ui.hover(this.mx, this.my, bx, by, bw, bh));
      Ui.pushAlpha(he);
      window(ctx, bx, by, bw, bh, 7.0F);
      if (hv > 0.01F) {
         Ui.rect(ctx, bx, by, bw, bh, 7.0F, Colors.withAlpha(16777215, 0.06F * hv));
      }

      emblem(ctx, bx + 11.0F, by + bh / 2.0F, 11.0F);
      Ui.textMid(ctx, Fonts.BOLD, label, bx + 21.0F, by + bh / 2.0F, 6.6F, -2829096);
      Ui.popAlpha();
   }

   private void headButton(DrawContext ctx, String id, float x, float y, String icon) {
      float hv = this.anim(id, this.listShown && Ui.hover(this.mx, this.my, x, y, 14.0F, 14.0F));
      if (hv > 0.01F) {
         Ui.rect(ctx, x, y, 14.0F, 14.0F, 4.0F, Colors.withAlpha(16777215, 0.08F * hv));
      }

      int col = Colors.lerp(-7368817, -723723, hv);
      if (icon.equals("eye_off")) {
         Ui.icon(ctx, "eye", x + 2.5F, y + 2.5F, 9.0F, col);
         Ui.line(ctx, x + 3.0F, y + 11.0F, x + 11.0F, y + 3.0F, 1.0F, col);
      } else {
         Ui.icon(ctx, icon, x + 2.5F, y + 2.5F, 9.0F, col);
      }
   }

   private void button(DrawContext ctx, String id, String icon, String label, float x, float y, float bw, float bh, boolean primary) {
      float hv = this.anim(id, Ui.hover(this.mx, this.my, x, y, bw, bh));
      int fg;
      if (primary) {
         if (hv > 0.01F) {
            Ui.shadow(ctx, x, y, bw, bh, 6.0F, 7.0F, Colors.withAlpha(Theme.accent(0.0F), 0.4F * hv));
         }

         Ui.gradH(ctx, x, y, bw, bh, 6.0F, Colors.mixWhite(Theme.accent(0.0F), 0.12F * hv), Colors.mixWhite(Theme.accent(0.5F), 0.12F * hv));
         fg = -15263977;
      } else {
         Ui.rect(ctx, x, y, bw, bh, 6.0F, Colors.lerp(251658239, 469762047, hv));
         Ui.stroke(ctx, x, y, bw, bh, 6.0F, 0.6F, 369098751);
         fg = Colors.lerp(-2829096, -723723, hv);
      }

      float cw = 12.0F + Ui.width(Fonts.BOLD, label, 6.6F);
      float cx = x + (bw - cw) / 2.0F;
      Ui.icon(ctx, icon, cx, y + (bh - 8.0F) / 2.0F, 8.0F, fg);
      Ui.textMid(ctx, Fonts.BOLD, label, cx + 12.0F, y + bh / 2.0F, 6.6F, fg);
   }

   private static String where(HudModule m) {
      return Lang.get(switch (m.anchor()) {
         case 0 -> "wifi.ui.where_top_left";
         case 1 -> "wifi.ui.where_top_right";
         case 2 -> "wifi.ui.where_bottom_left";
         case 3 -> "wifi.ui.where_bottom_right";
         case 4 -> "wifi.ui.where_top";
         case 5 -> "wifi.ui.where_bottom";
         default -> "wifi.ui.where_center";
      });
   }

   private void row(DrawContext ctx, HudModule m, float x, float y, float rw) {
      String id = "row:" + m.id;
      boolean inList = this.my >= this.listTop && this.my < this.listBottom;
      boolean hover = this.listShown && inList && Ui.hover(this.mx, this.my, x, y + 1.0F, rw, 24.0F);
      float hv = this.anim(id, hover);
      boolean on = m.isEnabled();
      float ot = this.anim(id + ":on", on);
      boolean isOpen = this.drawer == m;
      float opv = this.anim(id + ":open", isOpen);
      if (hv > 0.01F || opv > 0.01F) {
         Ui.rect(ctx, x, y + 1.0F, rw, 24.0F, 7.0F, Colors.withAlpha(16777215, 0.045F * hv + 0.05F * opv));
      }

      if (opv > 0.01F) {
         Ui.rect(ctx, x + 1.0F, y + 7.0F, 2.0F, 12.0F, 1.0F, Colors.withAlpha(Theme.accent(0.0F), opv));
      }

      float tx = x + 6.0F;
      float ty = y + 4.0F;
      Ui.rect(ctx, tx, ty, 18.0F, 18.0F, 5.0F, 301989887);
      if (ot > 0.01F) {
         Ui.pushAlpha(ot);
         Ui.gradH(ctx, tx, ty, 18.0F, 18.0F, 5.0F, Theme.accent(0.0F), Theme.accent(0.5F));
         Ui.popAlpha();
      }

      if (ot < 0.99F) {
         Ui.stroke(ctx, tx, ty, 18.0F, 18.0F, 5.0F, 0.6F, Colors.withAlpha(16777215, 0.08F * (1.0F - ot)));
      }

      float is = 10.0F * (1.0F + 0.1F * hv);
      Ui.icon(ctx, m.icon, tx + 9.0F - is / 2.0F, ty + 9.0F - is / 2.0F, is, Colors.lerp(-10592674, -15263977, ot));
      float nx = tx + 25.0F;
      boolean inIsland = FloatingHud.holds(m);
      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         Ui.ellipsize(Fonts.REGULAR, m.displayName(), 7.0F, rw - (nx - x) - 24.0F),
         nx,
         y + 9.0F,
         7.0F,
         Colors.lerp(-7368817, -723723, Math.max(ot, hv * 0.4F))
      );
      String sub = !on
         ? Lang.get("wifi.ui.hud_hidden_row")
         : (inIsland ? Lang.get("wifi.module.floating_hud") : where(m) + "  ·  " + Math.round(m.scale.f() * 100.0F) + "%");
      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, sub, 5.6F, rw - (nx - x) - 24.0F), nx, y + 18.0F, 5.6F, on ? -7368817 : -10592674);
      float sv = Math.max(hv, opv);
      if (sv > 0.01F) {
         float bx = x + rw - 21.0F;
         float by = y + 5.0F;
         boolean sh = this.listShown && inList && Ui.hover(this.mx, this.my, bx, by, 16.0F, 16.0F);
         Ui.pushAlpha(sv);
         if (sh || isOpen) {
            Ui.rect(ctx, bx, by, 16.0F, 16.0F, 5.0F, isOpen ? Colors.withAlpha(Theme.accent(0.0F), 0.22F) : 369098751);
         }

         Ui.icon(ctx, "gear", bx + 3.5F, by + 3.5F, 9.0F, isOpen ? Theme.accent(0.5F) : (sh ? -723723 : -7368817));
         Ui.popAlpha();
      }
   }

   private HudModule rowAt(double x, double y) {
      if (this.listShown && !(y < this.listTop) && !(y >= this.listBottom) && !(x < this.listX + 5.0F) && !(x >= this.listX + this.listW - 5.0F)) {
         int i = (int)Math.floor((y - this.listTop + this.listScroll) / 26.0);
         return i >= 0 && i < this.rowOrder.size() ? (HudModule)this.rowOrder.get(i) : null;
      } else {
         return null;
      }
   }

   private void openSettings(Module m) {
      if (this.drawer == m) {
         this.drawer = null;
         ClickGuiScreen.click(false);
      } else {
         this.drawer = m;
         if (m instanceof HudModule h && h.isEnabled()) {
            this.selected = h;
         }

         this.bodyScroll = this.bodyScrollTarget = 0.0F;
         this.listening = false;
         this.groups.clear();
         HudEditorScreen.Group g = null;

         for (Setting<?> st : m.settings()) {
            if (g == null || st.section() != null) {
               g = new HudEditorScreen.Group(st.section() != null ? Lang.get(st.section()) : Lang.get("wifi.ui.main"));
               this.groups.add(g);
            }

            DeckRows.Row row = DeckRows.of(st);
            if (row != null) {
               g.rows.add(row);
            }
         }

         this.groups.removeIf(grx -> grx.rows.isEmpty());

         for (HudEditorScreen.Group gr : this.groups) {
            boolean any = false;

            for (DeckRows.Row r : gr.rows) {
               any |= r.visible();
            }

            gr.show.snap(any ? 1.0F : 0.0F);
         }

         ClickGuiScreen.click(true);
      }
   }

   private void closeDrawer() {
      if (this.drawer != null) {
         this.drawer = null;
         this.listening = false;
         ClickGuiScreen.click(false);
      }
   }

   private void drawDrawer(DrawContext ctx, Module m, float x, float y, float w, float h) {
      window(ctx, x, y, w, h, 14.0F);
      float tx = x + 16.0F;
      Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, m.displayName(), 9.0F, w - 60.0F), tx, y + 22.0F, 9.0F, -723723);
      box(this.dClose, x + w - 32.0F, y + 12.0F, 20.0F, 20.0F);
      float chv = this.anim("drawer:close", in(this.dClose, this.mx, this.my));
      if (chv > 0.01F) {
         Ui.rect(ctx, x + w - 32.0F, y + 12.0F, 20.0F, 20.0F, 6.0F, Colors.withAlpha(16777215, 0.08F * chv));
      }

      Ui.push(ctx);
      Ui.translate(ctx, x + w - 22.0F, y + 22.0F);
      Ui.rotate(ctx, (float)Math.toRadians(90.0F * Easing.inOutCubic(chv)));
      Ui.icon(ctx, "close", -4.5F, -4.5F, 9.0F, Colors.lerp(-7368817, -723723, chv));
      Ui.pop(ctx);
      float dy = y + 36.0F;
      List<String> lines = Ui.wrap(Fonts.REGULAR, m.description(), 6.2F, w - 32.0F);

      for (int i = 0; i < Math.min(2, lines.size()); i++) {
         String l = (String)lines.get(i);
         if (i == 1 && lines.size() > 2) {
            l = Ui.ellipsize(Fonts.REGULAR, l + " " + (String)lines.get(2), 6.2F, w - 32.0F);
         }

         Ui.textMid(ctx, Fonts.REGULAR, l, tx, dy, 6.2F, -7368817);
         dy += 9.0F;
      }

      float top = dy + 4.0F;
      Ui.rect(ctx, x + 16.0F, top, w - 32.0F, 0.6F, 0.0F, 335544319);
      top += 6.0F;
      float footH = 34.0F;
      this.bodyTop = top;
      this.bodyBottom = y + h - footH;
      float bodyH = this.bodyBottom - this.bodyTop;
      this.bodyScroll = this.bodyScroll + (this.bodyScrollTarget - this.bodyScroll) * Math.min(1.0F, Frame.delta() * 16.0F);
      Ui.pushScissor(ctx, x, this.bodyTop, w, bodyH);
      boolean inBody = Ui.hover(this.mx, this.my, x, this.bodyTop, w, bodyH);
      boolean allowHover = inBody && this.dragRow == null;
      float rx = x + 16.0F;
      float rw = w - 32.0F;
      float ry = this.bodyTop + 2.0F - this.bodyScroll;
      if (!m.isAlwaysOn()) {
         box(this.dEnabled, rx - 4.0F, ry, rw + 8.0F, 22.0F);
         float ehv = this.anim("drawer:en:h", allowHover && in(this.dEnabled, this.mx, this.my));
         if (ehv > 0.01F) {
            Ui.rect(ctx, rx - 4.0F, ry, rw + 8.0F, 22.0F, 6.0F, Colors.withAlpha(16777215, 0.04F * ehv));
         }

         Ui.textMid(ctx, Fonts.REGULAR, Lang.get(m instanceof HudModule ? "wifi.ui.drawer_shown" : "wifi.ui.enabled"), rx, ry + 11.0F, 6.8F, -723723);
         float kk = this.anim("drawer:en", m.isEnabled());
         DeckStyle.toggle(ctx, rx + rw - 22.0F, ry + 5.5F, 22.0F, 11.0F, kk, ehv);
         ry += 24.0F;
         box(this.dKey, rx - 4.0F, ry, rw + 8.0F, 22.0F);
         float khv = this.anim("drawer:key:h", allowHover && in(this.dKey, this.mx, this.my));
         if (khv > 0.01F) {
            Ui.rect(ctx, rx - 4.0F, ry, rw + 8.0F, 22.0F, 6.0F, Colors.withAlpha(16777215, 0.04F * khv));
         }

         Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.ui.key"), rx, ry + 11.0F, 6.8F, -2829096);
         String key = this.listening ? Lang.get("wifi.ui.press_key") : (m.key() > 0 ? Keys.name(m.key()) : Lang.get("wifi.ui.none"));
         float kw = Math.max(34.0F, Ui.width(Fonts.BOLD, key, 6.0F) + 22.0F);
         float kx = rx + rw - kw;
         if (this.listening) {
            float pulse = 0.55F + 0.45F * (float)Math.sin(Frame.time() * 6.0);
            Ui.shadow(ctx, kx, ry + 4.0F, kw, 14.0F, 5.0F, 6.0F, Colors.withAlpha(Theme.accent(0.0F), 0.45F * pulse));
            Ui.rect(ctx, kx, ry + 4.0F, kw, 14.0F, 5.0F, Colors.withAlpha(Theme.accent(0.0F), 0.2F));
            Ui.stroke(ctx, kx, ry + 4.0F, kw, 14.0F, 5.0F, 0.8F, Theme.accent(0.0F));
         } else {
            DeckStyle.chip(ctx, kx, ry + 4.0F, kw, 14.0F, khv);
         }

         Ui.icon(ctx, "keyboard", kx + 5.0F, ry + 7.0F, 8.0F, -10592674);
         Ui.textCenter(ctx, Fonts.BOLD, key, kx + 8.0F + (kw - 8.0F) / 2.0F, ry + 11.0F, 6.0F, m.key() <= 0 && !this.listening ? -10592674 : -723723);
         ry += 24.0F;
         if (!this.groups.isEmpty()) {
            Ui.rect(ctx, rx, ry + 3.0F, rw, 0.6F, 0.0F, 268435455);
            ry += 9.0F;
         }
      } else {
         box(this.dEnabled, 0.0F, 0.0F, 0.0F, 0.0F);
         box(this.dKey, 0.0F, 0.0F, 0.0F, 0.0F);
      }

      String hoverTip = null;

      for (HudEditorScreen.Group g : this.groups) {
         boolean any = false;
         float body = 0.0F;

         for (DeckRows.Row r : g.rows) {
            any |= r.visible();
            float rv = Easing.smooth(r.reveal.to(r.visible() ? 1.0F : 0.0F));
            float rh = r.height(rw);
            if (!Float.isFinite(rh)) {
               rh = 17.0F;
            }

            body += rh * rv;
         }

         float gv = Easing.smooth(g.show.to(any ? 1.0F : 0.0F));
         if (!(gv < 0.01F)) {
            if (this.groups.size() > 1) {
               Ui.pushAlpha(gv);
               Ui.rect(ctx, rx, ry + 5.5F, 2.0F, 5.0F, 1.0F, Colors.withAlpha(Theme.accent(0.0F), 0.9F));
               MenuStyle.caps(ctx, g.title, rx + 6.0F, ry + 8.0F, 4.6F, 1.2F, -8026747);
               Ui.popAlpha();
               ry += 16.0F * gv;
            }

            for (DeckRows.Row r : g.rows) {
               float rv = Easing.smooth(r.reveal.get());
               if (!(rv < 0.01F)) {
                  float full = r.height(rw);
                  if (!Float.isFinite(full)) {
                     full = 17.0F;
                  }

                  float rh = full * rv;
                  r.layout(rx, ry, rw);
                  if (ry + rh > this.bodyTop - 4.0F && ry < this.bodyBottom + 4.0F) {
                     Ui.pushScissor(ctx, x + 1.0F, ry, w - 2.0F, rh);
                     Ui.pushAlpha(rv);
                     r.render(ctx, this.mx, this.my, allowHover || r.isDragging());
                     Ui.popAlpha();
                     Ui.popScissor(ctx);
                     String t = allowHover ? r.tooltip(this.mx, this.my) : null;
                     if (t != null) {
                        hoverTip = t;
                     }
                  }

                  ry += rh;
               }
            }

            ry += 4.0F;
         }
      }

      if (this.groups.isEmpty() && m.isAlwaysOn()) {
         Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.ui.no_settings"), rx, ry + 10.0F, 6.2F, -10592674);
         ry += 20.0F;
      }

      Ui.popScissor(ctx);
      float content = ry + this.bodyScroll - this.bodyTop + 4.0F;
      this.natural = this.bodyTop - y + content + footH + 2.0F;
      float maxScroll = Math.max(0.0F, content - bodyH);
      this.bodyScrollTarget = Math.max(0.0F, Math.min(maxScroll, this.bodyScrollTarget));
      if (maxScroll > 0.5F) {
         float track = bodyH - 4.0F;
         float thumb = Math.max(14.0F, track * bodyH / content);
         Ui.rect(ctx, x + w - 7.0F, this.bodyTop + 2.0F + (track - thumb) * Easing.clamp01(this.bodyScroll / maxScroll), 2.2F, thumb, 1.1F, 822083583);
         if (this.bodyScroll < maxScroll - 1.0F) {
            Ui.gradV(ctx, x + 1.0F, this.bodyBottom - 12.0F, w - 2.0F, 12.0F, 0.0F, Colors.withAlpha(921102, 0.0F), Colors.withAlpha(921102, 0.95F));
         }
      }

      this.tipFor(hoverTip);
      float fy = y + h - footH;
      Ui.rect(ctx, x + 16.0F, fy, w - 32.0F, 0.6F, 0.0F, 335544319);
      float bx = x + 16.0F;
      if (!this.groups.isEmpty()) {
         float bw = ghostW("refresh", Lang.get("wifi.ui.reset_settings"));
         this.ghost(ctx, "drawer:reset", "refresh", Lang.get("wifi.ui.reset_settings"), bx, fy + 9.0F, bw);
         box(this.dReset, bx, fy + 9.0F, bw, 17.0F);
         bx += bw + 6.0F;
      } else {
         box(this.dReset, 0.0F, 0.0F, 0.0F, 0.0F);
      }

      if (m instanceof HudModule) {
         float bw = ghostW("move", Lang.get("wifi.ui.reset_pos"));
         this.ghost(ctx, "drawer:pos", "move", Lang.get("wifi.ui.reset_pos"), bx, fy + 9.0F, bw);
         box(this.dResetPos, bx, fy + 9.0F, bw, 17.0F);
      } else {
         box(this.dResetPos, 0.0F, 0.0F, 0.0F, 0.0F);
      }
   }

   private static float ghostW(String icon, String label) {
      return 21.0F + Ui.width(Fonts.BOLD, label, 6.4F) + 8.0F;
   }

   private void ghost(DrawContext ctx, String id, String icon, String label, float x, float y, float w) {
      float hv = this.anim(id, Ui.hover(this.mx, this.my, x, y, w, 17.0F));
      int a0 = Theme.accent(0.0F);
      Ui.rect(ctx, x, y, w, 17.0F, 6.0F, Colors.withAlpha(16777215, 0.04F + 0.05F * hv));
      Ui.stroke(ctx, x, y, w, 17.0F, 6.0F, 0.7F, Colors.withAlpha(a0, 0.3F + 0.4F * hv));
      int fg = Colors.lerp(Colors.mixWhite(a0, 0.35F), -1, hv);
      Ui.icon(ctx, icon, x + 8.0F, y + 4.0F, 9.0F, fg);
      Ui.textMid(ctx, Fonts.BOLD, label, x + 21.0F, y + 8.5F, 6.4F, fg);
   }

   private void tipFor(String t) {
      if (t == null || !t.equals(this.tipKey)) {
         this.tipKey = t;
         this.tipSince = System.currentTimeMillis();
      }

      this.tip = t != null && System.currentTimeMillis() - this.tipSince > 450L ? t : null;
   }

   private void tooltip(DrawContext ctx) {
      if (this.tip != null && !this.tip.isBlank()) {
         List<String> lines = Ui.wrap(Fonts.REGULAR, this.tip, 6.2F, 150.0F);
         float w = 0.0F;

         for (String l : lines) {
            w = Math.max(w, Ui.width(Fonts.REGULAR, l, 6.2F));
         }

         w += 14.0F;
         float h = lines.size() * 9 + 8;
         float x = Math.min(this.width - w - 4.0F, this.mx + 10.0F);
         float y = Math.min(this.height - h - 4.0F, this.my + 10.0F);
         Ui.shadow(ctx, x, y + 2.0F, w, h, 6.0F, 8.0F, 1879048192);
         Ui.rect(ctx, x, y, w, h, 6.0F, -200142318);
         Ui.stroke(ctx, x, y, w, h, 6.0F, 0.7F, Colors.withAlpha(Theme.accent(0.0F), 0.4F));
         float ly = y + 8.5F;

         for (String l : lines) {
            Ui.textMid(ctx, Fonts.REGULAR, l, x + 7.0F, ly, 6.2F, -2829096);
            ly += 9.0F;
         }
      }
   }

   private void hints(DrawContext ctx) {
      float bh = 18.0F;
      float pad = 7.0F;
      float bw = pad;

      for (String[] hn : HINTS) {
         bw += Ui.width(Fonts.BOLD, Lang.get(hn[0]), 5.0F) + 6.0F + 4.0F + Ui.width(Fonts.REGULAR, Lang.get(hn[1]), 6.2F) + 10.0F;
      }

      bw += pad - 10.0F;
      float by = 10.0F;
      List<float[]> blocks = new ArrayList();
      blocks.add(
         this.listShown
            ? new float[]{this.listX, this.listY, this.listX + this.listW, this.listY + this.listH}
            : new float[]{this.listX, this.listY, this.listX + 90.0F, this.listY + 20.0F}
      );
      if (this.drawerBox != null) {
         blocks.add(this.drawerBox);
      }

      float bx = this.freeX(blocks, bw, by, bh);
      float av = ((Anim)this.anims.computeIfAbsent("hints:a", k -> new Anim(1.0F, 10.0F))).to(this.dragging != null ? 0.25F : 1.0F);
      Ui.pushAlpha(av);
      window(ctx, bx, by, bw, bh, 7.0F);
      float x = bx + pad;

      for (String[] hn : HINTS) {
         String key = Lang.get(hn[0]);
         String what = Lang.get(hn[1]);
         float kw = Ui.width(Fonts.BOLD, key, 5.0F) + 6.0F;
         Ui.rect(ctx, x, by + 4.0F, kw, 10.0F, 2.5F, 402653183);
         Ui.rect(ctx, x + 1.0F, by + 13.0F, kw - 2.0F, 1.0F, 0.0F, 805306368);
         Ui.textCenter(ctx, Fonts.BOLD, key, x + kw / 2.0F, by + 9.0F, 5.0F, -2829096);
         x += kw + 4.0F;
         Ui.textMid(ctx, Fonts.REGULAR, what, x, by + bh / 2.0F, 6.2F, -7368817);
         x += Ui.width(Fonts.REGULAR, what, 6.2F) + 10.0F;
      }

      Ui.popAlpha();
      this.hintBox = new float[]{bx, by, bx + bw, by + bh};
   }

   private float freeX(List<float[]> blocks, float bw, float y, float bh) {
      float center = this.width / 2.0F - bw / 2.0F;
      List<Float> cands = new ArrayList();
      cands.add(center);

      for (float[] b : blocks) {
         cands.add(b[2] + 8.0F);
         cands.add(b[0] - 8.0F - bw);
      }

      float best = center;
      float bestD = Float.MAX_VALUE;

      for (float x : cands) {
         if (!(x < 8.0F) && !(x + bw > this.width - 8)) {
            boolean hit = false;

            for (float[] b : blocks) {
               if (x < b[2] && x + bw > b[0] && y < b[3] && y + bh > b[1]) {
                  hit = true;
                  break;
               }
            }

            if (!hit && Math.abs(x - center) < bestD) {
               bestD = Math.abs(x - center);
               best = x;
            }
         }
      }

      return best;
   }

   private void drag(HudModule m, float mouseX, float mouseY) {
      float bw = m.scaledWidth();
      float bh = m.scaledHeight();
      float x = mouseX - this.grabX;
      float y = mouseY - this.grabY;
      this.guideX = Float.NaN;
      this.guideY = Float.NaN;
      float m0 = 4.0F;
      float[] xs = new float[]{m0, this.width / 2.0F - bw / 2.0F, this.width - m0 - bw};
      float[] gxs = new float[]{m0, this.width / 2.0F, this.width - m0};

      for (int i = 0; i < 3; i++) {
         if (Math.abs(x - xs[i]) < 4.0F) {
            x = xs[i];
            this.guideX = gxs[i];
            break;
         }
      }

      float[] ys = new float[]{m0, this.height / 2.0F - bh / 2.0F, this.height - m0 - bh};
      float[] gys = new float[]{m0, this.height / 2.0F, this.height - m0};

      for (int i = 0; i < 3; i++) {
         if (Math.abs(y - ys[i]) < 4.0F) {
            y = ys[i];
            this.guideY = gys[i];
            break;
         }
      }

      for (HudModule o : this.elements()) {
         if (o != m) {
            float ox = this.x(o);
            float oy = this.y(o);
            float ow = o.scaledWidth();
            float oh = o.scaledHeight();
            if (Float.isNaN(this.guideX)) {
               if (Math.abs(x - ox) < 4.0F) {
                  x = ox;
                  this.guideX = ox;
               } else if (Math.abs(x + bw - (ox + ow)) < 4.0F) {
                  x = ox + ow - bw;
                  this.guideX = ox + ow;
               }
            }

            if (Float.isNaN(this.guideY)) {
               if (Math.abs(y - (oy + oh + 2.0F)) < 4.0F) {
                  y = oy + oh + 2.0F;
                  this.guideY = y;
               } else if (Math.abs(y + bh + 2.0F - oy) < 4.0F) {
                  y = oy - bh - 2.0F;
                  this.guideY = oy;
               }
            }
         }
      }

      x = Math.max(0.0F, Math.min(this.width - bw, x));
      y = Math.max(0.0F, Math.min(this.height - bh, y));
      m.setScreenPos(x, y, this.width, this.height);
   }

   private void select(HudModule m) {
      this.selected = m;
      if (this.drawer != null && this.drawer != m) {
         this.openSettings(m);
      } else {
         ClickGuiScreen.click(true);
      }
   }

   private void hideElement(HudModule m) {
      m.setEnabled(false, false);
      if (this.selected == m) {
         this.selected = null;
      }

      ClickGuiScreen.toggled(false);
      Wifi.markDirty();
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      this.mx = (float)x;
      this.my = (float)y;
      if (this.listening) {
         this.listening = false;
         return true;
      }

      if (in(this.drawerBox, x, y) && this.drawer != null) {
         if (button == 0 && in(this.dClose, x, y)) {
            this.closeDrawer();
         } else if (button == 0 && in(this.dEnabled, x, y) && y >= this.bodyTop && y < this.bodyBottom) {
            this.drawer.setEnabled(!this.drawer.isEnabled(), false);
            ClickGuiScreen.toggled(this.drawer.isEnabled());
            Wifi.markDirty();
         } else if (button == 0 && in(this.dKey, x, y) && y >= this.bodyTop && y < this.bodyBottom) {
            this.listening = true;
            ClickGuiScreen.click(true);
         } else if (button == 0 && in(this.dReset, x, y)) {
            for (Setting<?> s : this.drawer.settings()) {
               s.reset();
            }

            Wifi.markDirty();
            ClickGuiScreen.click(false);
         } else if (button == 0 && in(this.dResetPos, x, y) && this.drawer instanceof HudModule h) {
            h.resetLayout();
            Wifi.markDirty();
            ClickGuiScreen.click(false);
         } else if (y >= this.bodyTop && y < this.bodyBottom) {
            for (HudEditorScreen.Group g : this.groups) {
               if (!(g.show.get() < 0.5F)) {
                  for (DeckRows.Row r : g.rows) {
                     if (r.visible() && !(r.reveal.get() < 0.5F) && r.mouseClicked((float)x, (float)y, button)) {
                        if (r.isDragging()) {
                           this.dragRow = r;
                        }

                        Wifi.markDirty();
                        return true;
                     }
                  }
               }
            }
         }

         return true;
      } else {
         if (this.overDockButton(x, y)) {
            dockHidden = false;
            savePrefs();
            ClickGuiScreen.click(true);
            return true;
         }

         if (this.overList(x, y)) {
            float bx = this.listX + this.listW - 20.0F;
            if (button == 0 && Ui.hover(x, y, bx, this.listY + 13.0F, 14.0F, 14.0F)) {
               dockHidden = true;
               savePrefs();
               ClickGuiScreen.click(false);
               return true;
            }

            if (button == 0 && Ui.hover(x, y, bx - 15.0F, this.listY + 13.0F, 14.0F, 14.0F)) {
               boolean atSide = Float.isNaN(dockX);
               dockRight = atSide ? !dockRight : this.listX + 75.0F > this.width / 2.0F;
               dockY = Float.NaN;
               dockX = Float.NaN;
               dockSet = true;
               savePrefs();
               ClickGuiScreen.click(true);
               return true;
            }

            if (button == 0 && y < this.listY + 40.0F) {
               this.headPress = true;
               this.headMoved = false;
               this.headPressX = (float)x;
               this.headPressY = (float)y;
               this.headGrabX = (float)x - this.listX;
               this.headGrabY = (float)y - this.listY;
               return true;
            }

            float fy = this.listY + this.listH - 44.0F;
            float half = (this.listW - 20.0F - 5.0F) / 2.0F;
            if (button == 0 && Ui.hover(x, y, this.listX + 10.0F, fy + 17.0F, half, 18.0F)) {
               for (HudModule h : sorted()) {
                  h.resetLayout();
               }

               Wifi.markDirty();
               ClickGuiScreen.click(false);
               return true;
            } else {
               if (button == 0 && Ui.hover(x, y, this.listX + 15.0F + half, fy + 17.0F, half, 18.0F)) {
                  ClickGuiScreen.click(true);
                  this.close();
                  return true;
               }

               HudModule m = this.rowAt(x, y);
               if (m != null) {
                  float rx = this.listX + 5.0F;
                  float rw = this.listW - 10.0F;
                  if (button != 1 && (button != 0 || !(x >= rx + rw - 21.0F) || !(x < rx + rw - 5.0F))) {
                     if (button == 0) {
                        this.rowPress = m;
                        this.rowWasOn = m.isEnabled();
                        this.rowOut = false;
                        this.grabCentered = true;
                     }
                  } else {
                     this.openSettings(m);
                  }
               }

               return true;
            }
         } else {
            FloatingHud island = island();
            if (island != null && (button == 0 || button == 1)) {
               String key = island.partAt(x, y, this.width, this.height);
               HudModule held = key != null ? island.heldBy(key) : null;
               if (held != null) {
                  if (button == 1) {
                     island.undock(held);
                  } else {
                     this.pulling = held;
                     this.pullStart = held.writeLayout();
                     this.lift.snap(0.0F);
                  }

                  return true;
               }
            }

            HudModule h = this.elementAt(x, y);
            if (h != null) {
               if (button == 1) {
                  this.openSettings(h);
               } else if (button == 2) {
                  h.resetLayout();
                  Wifi.markDirty();
                  ClickGuiScreen.click(false);
               } else if (button == 0) {
                  this.pressed = h;
                  this.pressX = (float)x;
                  this.pressY = (float)y;
                  this.grabX = (float)x - this.x(h);
                  this.grabY = (float)y - this.y(h);
                  this.grabCentered = false;
               }

               return true;
            } else {
               if (button == 0) {
                  this.selected = null;
               }

               return false;
            }
         }
      }
   }

   @Override
   protected boolean onMouseDrag(double x, double y, int button, double dx, double dy) {
      this.mx = (float)x;
      this.my = (float)y;
      if (this.dragRow == null) {
         if (this.headPress) {
            if (!this.headMoved && Math.abs(x - this.headPressX) < 3.0 && Math.abs(y - this.headPressY) < 3.0) {
               return true;
            }

            this.headMoved = true;
            dockX = (float)Math.max(2.0, Math.min(this.width - 150.0F - 2.0F, x - this.headGrabX));
            dockY = (float)Math.max(2.0, Math.min(this.height - this.listH - 2.0F, y - this.headGrabY));
            dockSet = true;
            return true;
         } else {
            if (this.rowPress != null) {
               if (!this.rowOut && this.overList(x, y)) {
                  return true;
               }

               if (!this.rowOut) {
                  this.rowOut = true;
                  HudModule m = this.rowPress;
                  FloatingHud island = island();
                  if (island != null && FloatingHud.holds(m)) {
                     island.undock(m);
                  }

                  if (!m.isEnabled()) {
                     m.setEnabled(true, false);
                     ClickGuiScreen.toggled(true);
                  }

                  this.dragging = m;
                  this.dragStart = m.writeLayout();
                  this.sink.snap(0.0F);
               }
            } else if (this.pressed != null && this.dragging == null) {
               if (Math.abs(x - this.pressX) < 2.5 && Math.abs(y - this.pressY) < 2.5) {
                  return true;
               }

               this.dragging = this.pressed;
               this.dragStart = this.pressed.writeLayout();
               this.sink.snap(0.0F);
            }

            if (this.pulling != null) {
               return true;
            }

            if (this.dragging == null) {
               return false;
            }

            if (this.grabCentered) {
               this.grabX = this.dragging.scaledWidth() / 2.0F;
               this.grabY = this.dragging.scaledHeight() / 2.0F;
               this.grabCentered = false;
            }

            this.drag(this.dragging, (float)x, (float)y);
            return true;
         }
      } else {
         this.dragRow.mouseDragged((float)x, (float)y, Mc.isKeyDown(340) || Mc.isKeyDown(344));
         Wifi.markDirty();
         return true;
      }
   }

   @Override
   protected boolean onMouseUp(double x, double y, int button) {
      if (this.dragRow != null) {
         this.dragRow.mouseReleased();
         this.dragRow = null;
         Wifi.markDirty();
         return true;
      }

      if (this.headPress) {
         this.headPress = false;
         if (this.headMoved) {
            savePrefs();
         }

         return true;
      } else {
         FloatingHud island = island();
         if (this.pulling != null) {
            if (island != null && !island.over(x, y, this.width, this.height, 6.0F)) {
               island.undock(this.pulling);
            } else if (this.pullStart != null) {
               this.pulling.readLayout(this.pullStart);
            }

            this.pulling = null;
            this.pullStart = null;
         }

         if (this.rowPress != null) {
            HudModule m = this.rowPress;
            this.rowPress = null;
            if (!this.rowOut) {
               m.setEnabled(!this.rowWasOn, false);
               ClickGuiScreen.toggled(m.isEnabled());
               if (m.isEnabled()) {
                  this.selected = m;
               } else if (this.selected == m) {
                  this.selected = null;
               }

               Wifi.markDirty();
            } else if (this.overList(x, y)) {
               if (this.dragStart != null) {
                  m.readLayout(this.dragStart);
               }

               this.hideElement(m);
            } else {
               this.selected = m;
               this.dockInto(island, m, x, y);
            }
         } else if (this.pressed != null) {
            HudModule m = this.pressed;
            if (this.dragging == null) {
               this.select(m);
            } else if (this.overList(x, y)) {
               if (this.dragStart != null) {
                  m.readLayout(this.dragStart);
               }

               this.hideElement(m);
            } else {
               this.dockInto(island, m, x, y);
            }
         }

         if (this.dragging != null) {
            Wifi.markDirty();
         }

         this.pressed = null;
         this.dragging = null;
         this.dragStart = null;
         this.guideX = this.guideY = Float.NaN;
         return false;
      }
   }

   private void dockInto(FloatingHud island, HudModule m, double x, double y) {
      if (island != null && m != island && FloatingHud.partFor(m) != null && island.over(x, y, this.width, this.height, 6.0F)) {
         if (this.dragStart != null) {
            m.readLayout(this.dragStart);
         }

         island.dock(m);
      }
   }

   public boolean mouseScrolled(double x, double y, double horizontalAmount, double verticalAmount) {
      if (!in(this.drawerBox, x, y)) {
         if (this.overList(x, y)) {
            this.listScrollTarget -= (float)verticalAmount * 26.0F;
            return true;
         } else if (this.overUi(x, y)) {
            return true;
         } else {
            HudModule h = this.elementAt(x, y);
            if (h != null) {
               h.scale.set(h.scale.get() + (verticalAmount > 0.0 ? 0.05 : -0.05));
               Wifi.markDirty();
               return true;
            } else {
               return super.mouseScrolled(x, y, horizontalAmount, verticalAmount);
            }
         }
      } else {
         if (y >= this.bodyTop && y < this.bodyBottom) {
            for (HudEditorScreen.Group g : this.groups) {
               for (DeckRows.Row r : g.rows) {
                  if (r.visible() && r.reveal.get() > 0.5F && r.mouseScrolled((float)x, (float)y, verticalAmount)) {
                     Wifi.markDirty();
                     return true;
                  }
               }
            }

            this.bodyScrollTarget -= (float)verticalAmount * 22.0F;
         }

         return true;
      }
   }

   @Override
   protected boolean onKey(int key, int scancode, int modifiers) {
      if (this.listening && this.drawer != null) {
         if (key == 256) {
            this.listening = false;
         } else {
            this.drawer.setKey(key != 259 && key != 261 ? key : -1);
            this.listening = false;
            Wifi.markDirty();
            ClickGuiScreen.click(true);
         }

         return true;
      } else {
         if ((key == 261 || key == 259) && this.selected != null) {
            this.hideElement(this.selected);
            return true;
         }

         if (key == 256) {
            if (this.drawer != null) {
               this.closeDrawer();
            } else {
               this.close();
            }

            return true;
         } else {
            return false;
         }
      }
   }

   public void close() {
      if (this.pulling != null && this.pullStart != null) {
         this.pulling.readLayout(this.pullStart);
      }

      this.pulling = null;
      FloatingHud island = FloatingHud.get();
      if (island != null) {
         island.editorState(null, false, null, false, null);
      }

      savePrefs();
      Wifi.saveNow();
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Group {
      final String title;
      final List<DeckRows.Row> rows = new ArrayList();
      final Anim show = new Anim(1.0F, 13.0F);

      Group(String title) {
         this.title = title;
      }
   }
}
