package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Keys;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.core.util.Spring;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.gui.preview.Previews;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

@Environment(EnvType.CLIENT)
public class ClickGuiScreen extends CompatScreen {
   private static final float W = 560.0F;
   private static final float H = 312.0F;
   private static final float RADIUS = 12.0F;
   private final ConfigProfilesPanel configs = new ConfigProfilesPanel();
   private boolean configsOpen;
   private static final float TOP = 36.0F;
   private static final float SIDE = 158.0F;
   private static final float BANNER = 94.0F;
   private static final float SCREEN_SHARE = 0.58F;
   private static final float ROW_H = 17.0F;
   private static final float FILTER_Y = 41.0F;
   private static final float FILTER_H = 15.0F;
   private static final float FILTER_W = 48.0F;
   private static final float FAVORITE_X = 114.0F;
   private static final float PX = 174.0F;
   private static final float PW = 370.0F;
   private static final float CARD_GAP = 8.0F;
   private static final float CARD_PAD = 9.0F;
   private static final float CARD_HEAD = 18.0F;
   private static final float SEARCH_W = 74.0F;
   private static final float SEARCH_H = 16.0F;
   private static final float WORDMARK = 7.4F;
   private static final float WORDMARK_TRACK = 2.1F;
   private static Category lastCategory = Category.AMBIENCE;
   private static Module lastSelected;
   private Category category = lastCategory;
   private ModuleFilter filter = ModuleFilter.ALL;
   private Module selected;
   private String search = "";
   private final SearchEdit searchEdit = new SearchEdit();
   private boolean searchFocused;
   private Module binding;
   private boolean bindingFromHeader;
   private final Anim open = new Anim(0.0F, 9.0F);
   private boolean closing;
   private final Spring tabX = new Spring(0.0F, 320.0F, 26.0F);
   private final Spring tabW = new Spring(0.0F, 320.0F, 26.0F);
   private boolean tabSnapped;
   private final Anim tabLine = new Anim(1.0F, 12.0F);
   private final Map<Category, Anim> tabHover = new EnumMap(Category.class);
   private final Anim listScroll = new Anim(0.0F, 16.0F);
   private float listScrollTarget;
   private float listMaxScroll;
   private final Anim cardScroll = new Anim(0.0F, 16.0F);
   private float cardScrollTarget;
   private float cardMaxScroll;
   private final Anim contentFade = new Anim(0.0F, 9.0F);
   private final Anim searchFocus = new Anim(0.0F, 14.0F);
   private final Anim headSwitch = new Anim(0.0F, 16.0F);
   private final Anim headHover = new Anim(14.0F);
   private final Anim editorHover = new Anim(14.0F);
   private final Map<Module, ClickGuiScreen.RowAnim> rowAnims = new HashMap();
   private final List<ClickGuiScreen.Group> groups = new ArrayList();
   private SettingRow dragRow;
   private float listTime;
   private float hoverTime;
   private String hoverTip;
   private float cardsTop = 170.0F;
   private float scale = 1.0F;
   private float originX;
   private float originY;
   private final long openedNanos = System.nanoTime();
   private static final long OPEN_CHAR_GRACE_NANOS = 150000000L;

   public ClickGuiScreen() {
      super(Text.literal("MoveVisuals"));
      this.selected = lastSelected;
   }

   private ClickGuiModule cfg() {
      return Wifi.modules().get(ClickGuiModule.class);
   }

   protected void init() {
      List<Module> list = this.visibleModules();
      if (!list.contains(this.selected)) {
         if (!list.isEmpty()) {
            this.select((Module)list.get(0));
         }
      } else {
         this.rebuildGroups();
      }
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
      ClickGuiModule c = this.cfg();
      if (!LivePreview.active()) {
         if (c.blur.on() && this.client != null && this.client.world != null) {
            this.blur(ctx, delta);
         }

         if (c.dim.on()) {
            float a = Easing.outCubic(this.open.get());
            Ui.gradV(ctx, 0.0F, 0.0F, this.width, this.height, 0.0F, Colors.withAlpha(394762, 0.42F * a), Colors.withAlpha(197382, 0.66F * a));
         }
      }
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      int galleryX = mouseX;
      int galleryY = mouseY;
      if (OptionGallery.active()) {
         mouseX = -10000;
         mouseY = -10000;
      }

      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      ClickGuiModule c = this.cfg();
      if (c.style.is("deck")) {
         if (this.client != null) {
            this.client.setScreen(new DeckScreen());
         }
      } else {
         float speed = c.animSpeed.f();
         this.open.setSpeed(9.0F * speed);
         float p = this.open.to(this.closing ? 0.0F : 1.0F);
         if (this.closing && p < 0.02F) {
            this.closeNow();
         } else {
            float fit = Math.min((this.width - 16.0F) / 560.0F, (this.height - 16.0F) / 312.0F);
            this.scale = Math.max(0.35F, Math.min(c.scale.f() * 0.58F * this.width / 560.0F, fit));
            float eased = Easing.outCubic(p);
            float pop = this.closing ? 0.97F + 0.03F * eased : 0.955F + 0.045F * Easing.outBack(p);
            this.originX = (this.width - 560.0F * this.scale) / 2.0F;
            this.originY = (this.height - 312.0F * this.scale) / 2.0F + (1.0F - eased) * 8.0F;
            float mx = (mouseX - this.originX) / this.scale;
            float my = (mouseY - this.originY) / this.scale;
            if (LivePreview.active()) {
               LivePreview.frame(0.5F);
               this.drawLive(ctx);
            } else {
               Ui.push(ctx);
               Ui.translate(ctx, this.width / 2.0F, this.originY + 312.0F * this.scale / 2.0F);
               Ui.scale(ctx, this.scale * pop, this.scale * pop);
               Ui.translate(ctx, -280.0F, -156.0F);
               Ui.pushAlpha(eased);
               this.drawWindow(ctx);
               this.drawTopBar(ctx, mx, my);
               if (this.configsOpen) {
                  this.configs.draw(ctx, 14.0F, 46.0F, 532.0F, 256.0F, mx, my, false);
               } else {
                  this.drawSidebar(ctx, mx, my);
                  this.drawContent(ctx, mx, my);
               }

               this.drawTooltip(ctx, mx, my);
               Ui.popAlpha();
               Ui.pop(ctx);
               OptionGallery.render(ctx, this.width, this.height, galleryX, galleryY);
            }
         }
      }
   }

   private void drawWindow(DrawContext ctx) {
      Ui.shadow(ctx, 0.0F, 12.0F, 560.0F, 312.0F, 12.0F, 34.0F, -1275068416);
      Ui.gradV(ctx, 0.0F, 0.0F, 560.0F, 312.0F, 12.0F, -150073837, -100005362);
      Ui.shadow(ctx, 218.0F, -30.0F, 282.0F, 40.0F, 20.0F, 60.0F, 181259725);
      Ui.stroke(ctx, 0.0F, 0.0F, 560.0F, 312.0F, 12.0F, 1.0F, 402653183);
      Ui.gradH(ctx, 12.0F, 0.0F, 268.0F, 1.0F, 0.5F, 16777215, 352321535);
      Ui.gradH(ctx, 280.0F, 0.0F, 268.0F, 1.0F, 0.5F, 352321535, 16777215);
      Ui.rect(ctx, 1.0F, 36.0F, 558.0F, 1.0F, 0.0F, 218103807);
      if (!this.configsOpen) {
         Ui.rect(ctx, 158.0F, 37.0F, 1.0F, 274.0F, 0.0F, 218103807);
      }
   }

   private float tabsStart() {
      float tag = MenuStyle.versionTagWidth();
      return 18.0F + MenuStyle.capsWidth(Fonts.DISPLAY, "wifi", 7.4F, 2.1F) + (tag > 0.0F ? 7.0F + tag + 20.0F : 30.0F);
   }

   private float searchX() {
      return this.profilesX() - 54.0F - 74.0F;
   }

   private float editorX() {
      return 500.0F;
   }

   private float profilesX() {
      return this.editorX() - 25.0F;
   }

   private float[][] tabLayout() {
      Category[] cats = Category.values();
      float[][] out = new float[cats.length][2];
      float total = 0.0F;

      for (int i = 0; i < cats.length; i++) {
         out[i][1] = 13.0F + Ui.width(Fonts.REGULAR, cats[i].displayName(), 6.8F);
         total += out[i][1];
      }

      float room = this.searchX() - 14.0F - this.tabsStart();
      float gap = Math.max(8.0F, Math.min(19.0F, (room - total) / Math.max(1, cats.length - 1)));
      float x = this.tabsStart();

      for (float[] t : out) {
         t[0] = x;
         x += t[1] + gap;
      }

      return out;
   }

   private void drawTopBar(DrawContext ctx, float mx, float my) {
      float var4 = 18.0F;
      MenuStyle.caps(ctx, Fonts.DISPLAY, "wifi", 18.0F, var4, 7.4F, 2.1F, MenuStyle.windowAccent());
      float var5 = 18.0F + MenuStyle.capsWidth(Fonts.DISPLAY, "wifi", 7.4F, 2.1F) + 7.0F;
      float var6 = MenuStyle.versionTagWidth();
      boolean var7 = var6 > 0.0F && Ui.hover(mx, my, var5, var4 - 4.5F, var6, 9.0F);
      MenuStyle.versionTag(ctx, var5, var4, MenuStyle.windowAccent(), var7);
      if (var7) {
         this.hoverTip = MenuStyle.versionTip();
      }

      Category[] var8 = Category.values();
      float[][] var9 = this.tabLayout();

      for (int var10 = 0; var10 < var8.length; var10++) {
         Category var11 = var8[var10];
         float var12 = var9[var10][0];
         float var13 = var9[var10][1];
         boolean var14 = !this.configsOpen && this.search.isEmpty() && var11 == this.category;
         boolean var15 = Ui.hover(mx, my, var12 - 5.0F, 6.0F, var13 + 10.0F, 24.0F);
         float var16 = ((Anim)this.tabHover.computeIfAbsent(var11, k -> new Anim(14.0F))).to(var15 && !var14 ? 1.0F : 0.0F);
         int var17 = var14 ? -921103 : Colors.lerp(-9342607, -5987164, var16);
         Ui.icon(ctx, var11.icon, var12, var4 - 4.0F, 8.0F, var17);
         Ui.textMid(ctx, Fonts.REGULAR, var11.displayName(), var12 + 13.0F, var4, 6.8F, var17);
      }

      int var26 = this.category.ordinal();
      float var27 = var9[var26][1] * 0.62F;
      float var28 = var9[var26][0] + (var9[var26][1] - var27) / 2.0F;
      if (!this.tabSnapped) {
         this.tabX.snap(var28);
         this.tabW.snap(var27);
         this.tabSnapped = true;
      }

      float var29 = this.tabX.to(var28);
      float var30 = this.tabW.to(var27);
      float var31 = this.tabLine.to(!this.configsOpen && this.search.isEmpty() ? 1.0F : 0.0F);
      if (var31 > 0.01F) {
         Ui.pushAlpha(var31);
         Ui.shadow(ctx, var29, 32.6F, var30, 1.4F, 0.7F, 5.0F, 1438827202);
         Ui.rect(ctx, var29, 32.6F, var30, 1.4F, 0.7F, -1118482);
         Ui.popAlpha();
      }

      float var32 = this.searchX();
      float var33 = var4 - 8.0F;
      LanguageSwitch.draw(ctx, this.profilesX() - 49.0F, var33, 42.0F, 16.0F, mx, my);
      float var18 = this.searchFocus.to(this.searchFocused ? 1.0F : 0.0F);
      Ui.rect(ctx, var32, var33, 74.0F, 16.0F, 5.5F, Colors.lerp(201326591, 335544319, var18));
      Ui.stroke(ctx, var32, var33, 74.0F, 16.0F, 5.5F, 1.0F, Colors.lerp(150994943, Colors.withAlpha(MenuStyle.windowAccent(), 0.35F), var18));
      Ui.icon(ctx, "search", var32 + 6.5F, var4 - 3.5F, 7.0F, Colors.lerp(-9342607, MenuStyle.windowAccent(), var18));
      if (this.search.isEmpty()) {
         float var19 = this.searchFocused ? 0.0F : Ui.width(Fonts.BOLD, "Ctrl F", 5.0F) + 8.0F;
         String var20 = Ui.ellipsize(Fonts.REGULAR, Lang.get("wifi.ui.search"), 6.4F, 50.0F - var19);
         Ui.textMid(ctx, Fonts.REGULAR, var20, var32 + 18.0F, var4, 6.4F, -9342607);
         if (!this.searchFocused) {
            Ui.textRight(ctx, Fonts.BOLD, "Ctrl F", var32 + 74.0F - 6.0F, var4, 5.0F, -11513776);
         }
      } else {
         String var34 = Ui.ellipsize(Fonts.REGULAR, this.search, 6.6F, 42.0F);
         this.searchEdit.highlight(ctx, var34, var32 + 18.0F, var4, 6.6F);
         float var36 = Ui.textMid(ctx, Fonts.REGULAR, var34, var32 + 18.0F, var4, 6.6F, -921103);
         if (this.searchFocused && !this.searchEdit.selected() && Frame.time() % 1.0 < 0.55) {
            Ui.rect(ctx, var32 + 19.0F + var36, var4 - 4.0F, 0.8F, 8.0F, 0.0F, MenuStyle.windowAccent());
         }

         boolean var21 = Ui.hover(mx, my, var32 + 74.0F - 14.0F, var33, 14.0F, 16.0F);
         Ui.icon(ctx, "close", var32 + 74.0F - 11.0F, var4 - 2.5F, 5.0F, var21 ? -921103 : -9342607);
      }

      if (this.searchFocused && this.search.isEmpty() && Frame.time() % 1.0 < 0.55) {
         Ui.rect(ctx, var32 + 18.0F, var4 - 4.0F, 0.8F, 8.0F, 0.0F, MenuStyle.windowAccent());
      }

      float var35 = this.editorX();
      float var37 = var4 - 10.0F;
      boolean var38 = Ui.hover(mx, my, var35, var37, 20.0F, 20.0F);
      float var22 = this.editorHover.to(var38 ? 1.0F : 0.0F);
      Ui.rect(ctx, var35, var37, 20.0F, 20.0F, 6.0F, Colors.lerp(201326591, 335544319, var22));
      Ui.icon(ctx, "layers", var35 + 6.0F, var37 + 6.0F, 8.0F, Colors.lerp(-9342607, -921103, var22));
      if (var38) {
         this.hoverTip = Lang.get("wifi.ui.hud_editor");
      }

      float var25 = 530.0F;
      MenuStyle.logo(ctx, var25 - 2.0F, var4 - 9.0F, 18.0F);
   }

   private List<Module> visibleModules() {
      List<Module> out = new ArrayList();
      String q = this.search.toLowerCase(Locale.ROOT);

      for (Module module : this.search.isEmpty() && this.filter != ModuleFilter.FAVORITED ? Wifi.modules().in(this.category) : Wifi.modules().all()) {
         if (this.filter.accepts(module) && (q.isEmpty() || matches(module, q))) {
            out.add(module);
         }
      }

      return out;
   }

   private static boolean matches(Module m, String q) {
      if (m.displayName().toLowerCase(Locale.ROOT).contains(q)) {
         return true;
      }

      if (m.id.replace('_', ' ').contains(q)) {
         return true;
      }

      if (m.description().toLowerCase(Locale.ROOT).contains(q)) {
         return true;
      }

      for (Setting<?> s : m.settings()) {
         if (s.displayName().toLowerCase(Locale.ROOT).contains(q)) {
            return true;
         }
      }

      return false;
   }

   private float listTop() {
      return 63.0F;
   }

   private void drawSidebar(DrawContext ctx, float mx, float my) {
      List<Module> mods = this.visibleModules();
      float top = this.listTop();
      float bottom = 304.0F;

      for (ModuleFilter candidate : ModuleFilter.values()) {
         float x = 7.0F + candidate.ordinal() * 48.0F;
         boolean active = candidate == this.filter;
         boolean hovered = Ui.hover(mx, my, x, 41.0F, 46.0F, 15.0F);
         Ui.rect(ctx, x, 41.0F, 46.0F, 15.0F, 4.0F, active ? Colors.withAlpha(Theme.accent(0.0F), 0.22F) : (hovered ? 335544319 : 201326591));
         String label = Ui.ellipsize(Fonts.BOLD, candidate.label(), 5.5F, 43.0F);
         Ui.textCenter(ctx, Fonts.BOLD, label, x + 23.0F, 48.5F, 5.5F, active ? Theme.accent(0.0F) : (hovered ? -921103 : -5987164));
      }

      float viewH = bottom - top;
      float contentH = mods.size() * 17.0F;
      this.listMaxScroll = Math.max(0.0F, contentH - viewH);
      this.listScrollTarget = clampScroll(this.listScrollTarget, this.listMaxScroll);
      if (!Float.isFinite(this.listScroll.get())) {
         this.listScroll.snap(this.listScrollTarget);
      }

      float scroll = this.listScroll.to(this.listScrollTarget);
      this.listTime = this.listTime + Frame.delta() * this.cfg().animSpeed.f();
      Ui.pushScissor(ctx, 1.0F, top - 2.0F, 156.0F, viewH + 2.0F);
      boolean inView = Ui.hover(mx, my, 0.0F, top, 158.0F, viewH) && this.dragRow == null;

      for (int i = 0; i < mods.size(); i++) {
         float ry = top + i * 17.0F - scroll;
         if (!(ry > bottom) && !(ry + 17.0F < top)) {
            float enter = Easing.outCubic((this.listTime - i * 0.03F) * 5.0F);
            if (!(enter <= 0.001F)) {
               Module mod = (Module)mods.get(i);
               Ui.pushAlpha(enter);
               Ui.push(ctx);
               Ui.translate(ctx, (1.0F - enter) * -8.0F, 0.0F);
               this.drawSideRow(ctx, mod, ry, mx, inView && Ui.hover(mx, my, 6.0F, ry, 146.0F, 16.0F));
               Ui.pop(ctx);
               Ui.popAlpha();
            }
         }
      }

      Ui.popScissor(ctx);
      if (mods.isEmpty()) {
         Ui.icon(ctx, "search", 71.0F, top + 40.0F, 16.0F, -11513776);
         String key = this.filter == ModuleFilter.FAVORITED && this.search.isEmpty() ? "wifi.ui.no_favorites" : "wifi.ui.no_results";
         Ui.textCenter(ctx, Fonts.REGULAR, Lang.get(key), 79.0F, top + 68.0F, 6.6F, -9342607);
      }

      if (scroll > 1.0F) {
         Ui.gradV(ctx, 1.0F, top - 2.0F, 156.0F, 10.0F, 0.0F, -267580142, 855314);
      }

      if (contentH - scroll > viewH + 1.0F) {
         Ui.gradV(ctx, 1.0F, bottom - 12.0F, 156.0F, 12.0F, 0.0F, 657934, -183891442);
      }
   }

   private void drawSideRow(DrawContext ctx, Module mod, float ry, float mx, boolean hovered) {
      ClickGuiScreen.RowAnim ra = (ClickGuiScreen.RowAnim)this.rowAnims.computeIfAbsent(mod, k -> new ClickGuiScreen.RowAnim(k.isEnabled()));
      boolean on = mod.isEnabled();
      float hv = ra.hover.to(hovered ? 1.0F : 0.0F);
      float tg = ra.toggle.to(on ? 1.0F : 0.0F);
      float sl = ra.select.to(mod == this.selected ? 1.0F : 0.0F);
      float rx = 6.0F;
      float rw = 146.0F;
      float rh = 16.0F;
      float cy = ry + rh / 2.0F;
      if (sl > 0.01F) {
         Ui.rect(ctx, rx, ry, rw, rh, 5.0F, Colors.withAlpha(16777215, 0.055F * sl));
      }

      if (hv > 0.01F) {
         Ui.rect(ctx, rx, ry, rw, rh, 5.0F, Colors.withAlpha(16777215, 0.03F * hv));
      }

      if (tg > 0.01F && !mod.isAlwaysOn()) {
         Ui.rect(ctx, 2.4F, cy - 3.6F, 1.6F, 7.2F, 0.8F, Colors.withAlpha(MenuStyle.windowAccent(), tg));
         Ui.shadow(ctx, 2.4F, cy - 3.6F, 1.6F, 7.2F, 0.8F, 4.0F, Colors.withAlpha(MenuStyle.windowAccent(), 0.35F * tg));
      }

      float lit = mod.isAlwaysOn() ? 0.75F : Math.max(tg, hv * 0.55F);
      Ui.icon(ctx, mod.icon, 12.0F, cy - 4.0F, 8.0F, Colors.lerp(-10987432, -1579033, lit));
      float right = rx + rw - 3.0F;
      float nameMax = rw - 46.0F;
      if (!mod.isAlwaysOn()) {
         MenuStyle.toggle(ctx, right - 16.0F, cy - 4.0F, 16.0F, 8.0F, tg, hv * 0.6F);
         right -= 21.0F;
      } else {
         Ui.icon(ctx, "gear", right - 7.0F, cy - 3.5F, 7.0F, -11513776);
         right -= 12.0F;
      }

      boolean favoriteHover = hovered && mx >= 112.0F && mx < 124.0F;
      Ui.icon(ctx, "star", 114.0F, cy - 3.5F, 7.0F, mod.isFavorite() ? Theme.accent(0.0F) : (favoriteHover ? -921103 : -11513776));
      right = 111.0F;
      nameMax -= 15.0F;
      boolean bindingThis = this.binding == mod && !this.bindingFromHeader;
      if (bindingThis) {
         float bw = MenuStyle.caps(ctx, "...", right - MenuStyle.capsWidth("...", 4.6F, 0.6F), cy, 4.6F, 0.6F, MenuStyle.windowAccent());
         nameMax -= bw;
      } else if (mod.key() > 0 && !mod.isAlwaysOn()) {
         String key = Keys.name(mod.key());
         float kw = MenuStyle.capsWidth(key, 4.4F, 0.5F);
         MenuStyle.caps(ctx, key, right - kw, cy, 4.4F, 0.5F, -9342607);
         nameMax -= kw + 4.0F;
      }

      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         Ui.ellipsize(Fonts.REGULAR, mod.displayName(), 6.8F, Math.max(20.0F, nameMax)),
         25.0F,
         cy,
         6.8F,
         Colors.lerp(-9408400, -921103, lit)
      );
   }

   private void drawContent(DrawContext ctx, float mx, float my) {
      if (this.selected == null) {
         Ui.icon(ctx, "info", 350.0F, 146.0F, 18.0F, -11513776);
         Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.pick_module"), 359.0F, 178.0F, 6.8F, -9342607);
      } else {
         Module mod = this.selected;
         float fade = Easing.outCubic(this.contentFade.to(1.0F));
         Ui.pushAlpha(fade);
         Ui.push(ctx);
         Ui.translate(ctx, 0.0F, (1.0F - fade) * 6.0F);
         this.drawBanner(ctx, mod);
         if (mod.category == Category.ENTITY) {
            PlayerPreviewScreen.entry(ctx, 450.0F, 40.0F, 94.0F, 15.0F, Ui.hover(mx, my, 450.0F, 40.0F, 94.0F, 15.0F));
         } else {
            String pv = Lang.get("wifi.ui.preview");
            float pvx = 544.0F - MenuStyle.capsWidth(pv, 4.6F, 1.2F);
            Ui.circle(ctx, pvx - 5.0F, 47.0F, 1.3F, MenuStyle.windowAccentDim());
            MenuStyle.caps(ctx, pv, pvx, 47.0F, 4.6F, 1.2F, MenuStyle.windowAccentDim());
         }

         float headY = this.drawHeader(ctx, mod, mx, my);
         Ui.pop(ctx);
         this.drawCards(ctx, mx, my, headY + (1.0F - fade) * 6.0F);
         Ui.popAlpha();
      }
   }

   private void drawBanner(DrawContext ctx, Module mod) {
      float bx = 159.0F;
      float by = 37.0F;
      float bw = 400.0F;
      float cx = 359.0F;
      float cy = 83.0F;
      double t = Frame.time();
      Ui.pushScissor(ctx, bx, by, bw, 94.0F);
      Ui.shadow(ctx, 198.0F, cy - 1.0F, 322.0F, 2.0F, 1.0F, 18.0F, 265145805);
      Ui.gradH(ctx, 166.0F, cy - 0.35F, 193.0F, 0.7F, 0.0F, 16777215, 318767103);
      Ui.gradH(ctx, cx, cy - 0.35F, 193.0F, 0.7F, 0.0F, 318767103, 16777215);
      Previewable preview = Previews.of(mod);
      if (preview != null && !this.closing && !OptionGallery.active()) {
         preview.drawPreview(ctx, 172.0F, 55.0F, 374.0F, 61.0F);
      } else {
         float breathe = 0.5F + 0.5F * (float)Math.sin(t * 1.3);
         Ui.circleGlow(ctx, cx, cy, 12.0F, 18.0F, Colors.withAlpha(12500670, 0.1F + 0.05F * breathe));
         float[] radii = new float[]{16.0F, 27.0F, 38.0F};

         for (int i = 0; i < radii.length; i++) {
            Ui.ring(ctx, cx, cy, radii[i], 0.7F, Colors.withAlpha(16777215, 0.1F - i * 0.026F));
         }

         Ui.arc(ctx, cx, cy, 27.0F, 0.9F, (float)(t * 0.07 % 1.0), 0.16F, Colors.withAlpha(MenuStyle.windowAccent(), 0.42F));
         Ui.arc(ctx, cx, cy, 38.0F, 0.8F, (float)(0.5 - t * 0.045 % 1.0), 0.11F, Colors.withAlpha(MenuStyle.windowAccent(), 0.26F));
         Ui.arc(ctx, cx, cy, 16.0F, 0.8F, (float)(0.25 + t * 0.11 % 1.0), 0.2F, Colors.withAlpha(MenuStyle.windowAccent(), 0.3F));
         Ui.iconGlow(ctx, mod.icon, cx - 9.0F, cy - 9.0F, 18.0F, -723724, 1153614530);
      }

      Ui.gradV(ctx, bx, 100.0F, bw, 30.0F, 0.0F, 789521, -401863663);
      Ui.popScissor(ctx);
   }

   private float drawHeader(DrawContext ctx, Module mod, float mx, float my) {
      float hy = 124.0F;
      boolean on = mod.isEnabled();
      float swW = 21.0F;
      float swH = 10.5F;
      float swX = 544.0F - swW;
      float right = 544.0F;
      if (!mod.isAlwaysOn()) {
         boolean hs = Ui.hover(mx, my, swX - 2.0F, hy - 8.0F, swW + 4.0F, 16.0F);
         MenuStyle.toggle(ctx, swX, hy - swH / 2.0F, swW, swH, this.headSwitch.to(on ? 1.0F : 0.0F), this.headHover.to(hs ? 1.0F : 0.0F));
         right = swX - 9.0F;
      }

      float keyLeft = right;
      if (mod.bindable()) {
         boolean bindingThis = this.binding == mod && this.bindingFromHeader;
         String keyName = mod.keyName();
         String key = bindingThis ? "..." : (keyName != null ? keyName : Lang.get("wifi.ui.none"));
         float kw = Math.max(20.0F, Ui.width(Fonts.BOLD, key, 5.8F) + 12.0F);
         float kx = right - kw;
         boolean hk = Ui.hover(mx, my, kx, hy - 6.0F, kw, 12.0F);
         Ui.rect(ctx, kx, hy - 6.0F, kw, 12.0F, 4.0F, bindingThis ? Colors.withAlpha(MenuStyle.windowAccent(), 0.16F) : (hk ? 335544319 : 201326591));
         Ui.textCenter(ctx, Fonts.BOLD, key, kx + kw / 2.0F, hy, 5.8F, bindingThis ? MenuStyle.windowAccent() : -5987164);
         if (hk) {
            this.hoverTip = Lang.get(mod.isAlwaysOn() ? "wifi.ui.menu_key.tip" : "wifi.ui.bind_tip");
         }

         String kl = Lang.get("wifi.ui.key");
         float klw = MenuStyle.capsWidth(kl, 4.5F, 1.1F);
         MenuStyle.caps(ctx, kl, kx - 7.0F - klw, hy, 4.5F, 1.1F, -9342607);
         keyLeft = kx - 7.0F - klw;
      }

      Ui.icon(ctx, mod.icon, 174.0F, hy - 6.0F, 12.0F, -1447447);
      float tx = 193.0F;
      String title = Ui.ellipsize(Fonts.DISPLAY, mod.displayName(), 12.5F, keyLeft - tx - 10.0F);
      Ui.textMid(ctx, Fonts.DISPLAY, title, tx, hy, 12.5F, -921103);
      List<String> lines = Ui.wrap(Fonts.REGULAR, mod.description(), 6.1F, 544.0F - tx);
      int n = Math.min(2, lines.size());

      for (int i = 0; i < n; i++) {
         String line = (String)lines.get(i);
         if (i == 1 && lines.size() > 2) {
            line = Ui.ellipsize(Fonts.REGULAR, line + " " + (String)lines.get(2), 6.1F, 544.0F - tx);
         }

         Ui.text(ctx, Fonts.REGULAR, line, tx, hy + 15.0F + i * 8.5F, 6.1F, -9342607);
      }

      this.cardsTop = hy + 15.0F + Math.max(1, n) * 8.5F + 9.0F;
      return this.cardsTop;
   }

   private void drawCards(DrawContext ctx, float mx, float my, float top) {
      float bottom = 303.0F;
      float viewH = bottom - top;
      float contentH = this.layoutCards();
      this.cardMaxScroll = Math.max(0.0F, contentH - viewH);
      this.cardScrollTarget = clampScroll(this.cardScrollTarget, this.cardMaxScroll);
      if (!Float.isFinite(this.cardScroll.get())) {
         this.cardScroll.snap(this.cardScrollTarget);
      }

      float scroll = this.cardScroll.to(this.cardScrollTarget);
      boolean allowHover = Ui.hover(mx, my, 158.0F, top, 402.0F, viewH) && this.dragRow == null;
      Ui.pushScissor(ctx, 159.0F, top - 3.0F, 400.0F, viewH + 3.0F);

      for (ClickGuiScreen.Group g : this.groups) {
         if (!(g.h <= 0.0F)) {
            float gy = top + g.y - scroll;
            if (!(gy > bottom + 2.0F) && !(gy + g.h < top - 2.0F)) {
               Ui.rect(ctx, g.x, gy, g.w, g.h, 8.0F, 134217727);
               Ui.stroke(ctx, g.x, gy, g.w, g.h, 8.0F, 1.0F, 167772159);
               MenuStyle.caps(ctx, g.title, g.x + 9.0F + 1.0F, gy + 10.0F, 4.6F, 1.2F, -9342607);
               float ry = gy + 18.0F;
               float inner = g.w - 18.0F;

               for (SettingRow r : g.rows) {
                  if (r.visible()) {
                     float h = r.height(inner);
                     if (!Float.isFinite(h)) {
                        h = 16.0F;
                     }

                     r.layout(g.x + 9.0F, ry, inner);
                     if (ry + h > top - 4.0F && ry < bottom + 4.0F) {
                        r.render(ctx, mx, my, allowHover || r.isDragging());
                        String tip = allowHover ? r.tooltip(mx, my) : null;
                        if (tip != null) {
                           this.hoverTip = tip;
                        }
                     }

                     ry += h;
                  }
               }
            }
         }
      }

      Ui.popScissor(ctx);
      if (this.groups.isEmpty() || contentH <= 0.0F) {
         Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.no_settings"), 359.0F, top + 26.0F, 6.6F, -9342607);
      }

      if (scroll > 1.0F) {
         Ui.gradV(ctx, 159.0F, top - 3.0F, 400.0F, 10.0F, 0.0F, -99939568, Colors.withAlpha(-99939568, 0));
      }

      if (contentH - scroll > viewH + 1.0F) {
         Ui.gradV(ctx, 159.0F, bottom - 12.0F, 400.0F, 12.0F, 0.0F, Colors.withAlpha(-100005362, 0), -100005362);
      }
   }

   private float layoutCards() {
      float colW = 181.0F;
      float[] colY = new float[]{0.0F, 0.0F};

      for (ClickGuiScreen.Group g : this.groups) {
         if (!g.visible()) {
            g.h = 0.0F;
         } else {
            int col = g.column;
            g.w = colW;
            g.x = 174.0F + col * (colW + 8.0F);
            g.y = colY[col];
            g.h = g.height(colW - 18.0F);
            colY[col] += g.h + 8.0F;
         }
      }

      return Math.max(0.0F, Math.max(colY[0], colY[1]) - 8.0F);
   }

   private void drawTooltip(DrawContext ctx, float mx, float my) {
      String tip = this.hoverTip;
      this.hoverTip = null;
      if (tip != null && this.cfg().tooltips.on() && this.dragRow == null) {
         this.hoverTime = this.hoverTime + Frame.delta();
         float a = Easing.outCubic((this.hoverTime - 0.35F) * 5.0F);
         if (!(a <= 0.0F)) {
            List<String> lines = Ui.wrap(Fonts.REGULAR, tip, 6.2F, 150.0F);
            float tw = 0.0F;

            for (String l : lines) {
               tw = Math.max(tw, Ui.width(Fonts.REGULAR, l, 6.2F));
            }

            float bw = tw + 14.0F;
            float bh = lines.size() * 8.5F + 8.0F;
            float tx = Math.min(mx + 10.0F, 560.0F - bw - 4.0F);
            float ty = Math.min(my + 12.0F, 312.0F - bh - 4.0F);
            Ui.pushAlpha(a);
            Ui.shadow(ctx, tx, ty + 2.0F, bw, bh, 6.0F, 10.0F, -1728053248);
            Ui.rect(ctx, tx, ty, bw, bh, 6.0F, -183365102);
            Ui.stroke(ctx, tx, ty, bw, bh, 6.0F, 1.0F, 402653183);

            for (int i = 0; i < lines.size(); i++) {
               Ui.text(ctx, Fonts.REGULAR, (String)lines.get(i), tx + 7.0F, ty + 10.0F + i * 8.5F, 6.2F, -5987164);
            }

            Ui.popAlpha();
         }
      } else {
         this.hoverTime = 0.0F;
      }
   }

   private void select(Module m) {
      if (this.selected != m) {
         Stage.releaseCard();
         this.selected = m;
         lastSelected = m;
         this.cardScrollTarget = 0.0F;
         this.cardScroll.snap(0.0F);
         this.contentFade.snap(0.0F);
         if (m != null) {
            this.headSwitch.snap(m.isEnabled() ? 1.0F : 0.0F);
         }

         this.rebuildGroups();
      }
   }

   private void rebuildGroups() {
      this.groups.clear();
      if (this.selected != null) {
         ClickGuiScreen.Group g = null;

         for (Setting<?> s : this.selected.settings()) {
            if (g == null || s.section() != null) {
               g = new ClickGuiScreen.Group(s.section() != null ? Lang.get(s.section()) : Lang.get("wifi.ui.main"));
               this.groups.add(g);
            }

            SettingRow row = null;
            if (s instanceof ActionSetting a) {
               row = new DeckRows.Action(a);
            } else if (s instanceof BoolSetting b) {
               row = new SettingRows.Bool(b);
            } else if (s instanceof NumberSetting n) {
               row = new SettingRows.Number(n);
            } else if (s instanceof ModeSetting md) {
               row = new SettingRows.Mode(md);
            } else if (s instanceof ColorSetting c) {
               row = new SettingRows.Color(c);
            }

            if (row != null) {
               g.rows.add(row);
            }
         }

         float colW = 181.0F;
         float inner = colW - 18.0F;
         float[] colY = new float[]{0.0F, 0.0F};

         for (ClickGuiScreen.Group gr : this.groups) {
            if (!gr.rows.isEmpty()) {
               float h = gr.height(inner);
               gr.column = colY[1] + 0.5F < colY[0] ? 1 : 0;
               colY[gr.column] = colY[gr.column] + (h + 8.0F);
            }
         }

         this.groups.removeIf(grx -> grx.rows.isEmpty());
      }
   }

   private void openConfigs() {
   }

   @Override
   protected void onDropFiles(List<Path> paths) {
   }

   private void setCategory(Category c) {
      this.configsOpen = false;
      if (this.category != c || !this.search.isEmpty() || this.filter == ModuleFilter.FAVORITED) {
         if (this.filter == ModuleFilter.FAVORITED) {
            this.filter = ModuleFilter.ALL;
         }

         this.category = c;
         lastCategory = c;
         this.setSearch("");
      }
   }

   private void setSearch(String value) {
      this.search = value;
      this.searchEdit.deselect();
      this.listScrollTarget = 0.0F;
      this.listScroll.snap(0.0F);
      this.listTime = 0.0F;
      List<Module> mods = this.visibleModules();
      if (!mods.contains(this.selected)) {
         this.select(mods.isEmpty() ? null : (Module)mods.get(0));
      }
   }

   static void click(boolean up) {
      MinecraftClient mc = MinecraftClient.getInstance();
      ClickGuiModule c = Wifi.modules().get(ClickGuiModule.class);
      if (c != null && c.sounds.on()) {
         mc.getSoundManager().play(Mc.uiSound((SoundEvent)SoundEvents.field_15015.comp_349(), up ? 1.25F : 1.05F, 0.3F));
      }
   }

   static void toggled(boolean on) {
      click(on);
      ClickGuiModule c = Wifi.modules().get(ClickGuiModule.class);
      if (c != null && c.sounds.on()) {
         Sounds.playLoud("ui.whoosh_on", on ? 1.15F : 0.8F, on ? 0.55F : 0.4F);
      }
   }

   public static void whoosh() {
      ClickGuiModule c = Wifi.modules() == null ? null : Wifi.modules().get(ClickGuiModule.class);
      if (c != null && c.sounds.on()) {
         Sounds.playLoud("ui.whoosh", 1.0F, 0.6F);
      }
   }

   private float localX(double mouseX) {
      return (float)((mouseX - this.originX) / this.scale);
   }

   private float localY(double mouseY) {
      return (float)((mouseY - this.originY) / this.scale);
   }

   @Override
   protected boolean onMouseDown(double mouseX, double mouseY, int button) {
      if (this.closing) {
         return true;
      }

      if (OptionGallery.active()) {
         return OptionGallery.mouseClicked(mouseX, mouseY, button);
      }

      if (LivePreview.active()) {
         LivePreview.stop();
         click(false);
         return true;
      }

      float var6 = this.localX(mouseX);
      float var7 = this.localY(mouseY);
      this.searchEdit.deselect();
      if (this.configsOpen && var7 >= 36.0F) {
         return this.configs.click(var6, var7, button);
      }

      if (button == 0 && this.selected != null && this.selected.category == Category.ENTITY && Ui.hover(var6, var7, 450.0F, 40.0F, 94.0F, 15.0F)) {
         PlayerPreviewScreen.open(this, this.selected);
         return true;
      }

      if (this.selected != null) {
         Previewable var8 = Previews.of(this.selected);
         if (var8 != null && var8.mouseClicked(var6, var7)) {
            click(true);
            return true;
         }
      }

      if (this.selected != null
         && Previews.clickable(this.selected)
         && Previews.of(this.selected) != null
         && Ui.hover(var6, var7, 172.0F, 55.0F, 374.0F, 61.0F)) {
         Previews.toggleLive(this.selected);
         click(true);
         return true;
      }

      if (this.binding != null) {
         this.binding = null;
         return true;
      }

      float var18 = 18.0F;
      if (button == 0 && Ui.hover(var6, var7, this.profilesX() - 49.0F, var18 - 8.0F, 42.0F, 16.0F)) {
         Lang.choose(var6 < this.profilesX() - 28.0F);
         this.rebuildGroups();
         this.tabSnapped = false;
         return true;
      }

      float var9 = this.searchX();
      if (Ui.hover(var6, var7, var9, var18 - 8.0F, 74.0F, 16.0F)) {
         this.configsOpen = false;
         if (!this.search.isEmpty() && Ui.hover(var6, var7, var9 + 74.0F - 14.0F, var18 - 8.0F, 14.0F, 16.0F)) {
            this.setSearch("");
         }

         this.searchFocused = true;
         return true;
      } else {
         this.searchFocused = false;
         if (Ui.hover(var6, var7, this.editorX(), var18 - 10.0F, 20.0F, 20.0F)) {
            click(true);
            if (this.client != null) {
               this.client.setScreen(new HudEditorScreen(this));
            }

            return true;
         } else if (var7 < 36.0F) {
            Category[] var20 = Category.values();
            float[][] var22 = this.tabLayout();

            for (int var24 = 0; var24 < var20.length; var24++) {
               if (Ui.hover(var6, var7, var22[var24][0] - 5.0F, 6.0F, var22[var24][1] + 10.0F, 24.0F)) {
                  this.setCategory(var20[var24]);
                  click(true);
                  return true;
               }
            }

            return true;
         } else if (var6 < 158.0F) {
            if (button == 0 && Ui.hover(var6, var7, 7.0F, 41.0F, 144.0F, 15.0F)) {
               this.filter = ModuleFilter.values()[(int)((var6 - 7.0F) / 48.0F)];
               this.setSearch(this.search);
               click(true);
               return true;
            }

            if (var7 < this.listTop()) {
               return true;
            }

            List var19 = this.visibleModules();
            float var21 = this.listTop();
            float var23 = this.listScroll.get();

            for (int var25 = 0; var25 < var19.size(); var25++) {
               float var27 = var21 + var25 * 17.0F - var23;
               if (!(var27 + 17.0F < var21) && Ui.hover(var6, var7, 6.0F, var27, 146.0F, 16.0F)) {
                  Module var29 = (Module)var19.get(var25);
                  boolean var31 = var6 > 130.0F;
                  if (button == 0 && var6 >= 112.0F && var6 < 124.0F) {
                     var29.toggleFavorite();
                     if (this.filter == ModuleFilter.FAVORITED) {
                        this.setSearch(this.search);
                     }

                     click(var29.isFavorite());
                  } else if (button == 0 && var31 && !var29.isAlwaysOn()) {
                     var29.toggle();
                     toggled(var29.isEnabled());
                  } else if (button == 0) {
                     this.select(var29);
                     click(true);
                  } else if (button == 1 && !var29.isAlwaysOn()) {
                     var29.toggle();
                     toggled(var29.isEnabled());
                  } else if (button == 2 && !var29.isAlwaysOn()) {
                     this.binding = var29;
                     this.bindingFromHeader = false;
                  }

                  return true;
               }
            }

            return true;
         } else {
            if (this.selected != null) {
               float var10 = 124.0F;
               float var11 = 21.0F;
               float var12 = 544.0F - var11;
               float var13 = 544.0F;
               if (!this.selected.isAlwaysOn()) {
                  if (Ui.hover(var6, var7, var12 - 2.0F, var10 - 8.0F, var11 + 4.0F, 16.0F)) {
                     this.selected.toggle();
                     toggled(this.selected.isEnabled());
                     return true;
                  }

                  var13 = var12 - 9.0F;
               }

               if (this.selected.bindable()) {
                  String var14 = this.selected.keyName();
                  String var15 = var14 != null ? var14 : Lang.get("wifi.ui.none");
                  float var16 = Math.max(20.0F, Ui.width(Fonts.BOLD, var15, 5.8F) + 12.0F);
                  if (Ui.hover(var6, var7, var13 - var16, var10 - 6.0F, var16, 12.0F)) {
                     this.binding = this.selected;
                     this.bindingFromHeader = true;
                     click(true);
                     return true;
                  }
               }

               if (var7 > this.cardsTop - 3.0F && var7 < 303.0F) {
                  for (ClickGuiScreen.Group var28 : this.groups) {
                     if (!(var28.h <= 0.0F)) {
                        for (SettingRow var17 : var28.rows) {
                           if (var17.visible() && var17.mouseClicked(var6, var7, button)) {
                              if (var17.isDragging()) {
                                 this.dragRow = var17;
                              }

                              return true;
                           }
                        }
                     }
                  }
               }
            }

            return false;
         }
      }
   }

   @Override
   protected boolean onMouseDrag(double mouseX, double mouseY, int button, double offsetX, double offsetY) {
      if (this.dragRow != null) {
         this.dragRow.mouseDragged(this.localX(mouseX), this.localY(mouseY), hasShift());
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onMouseUp(double mouseX, double mouseY, int button) {
      if (this.dragRow != null) {
         this.dragRow.mouseReleased();
         this.dragRow = null;
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (OptionGallery.active()) {
         return OptionGallery.mouseScrolled(verticalAmount);
      } else {
         float mx = this.localX(mouseX);
         float my = this.localY(mouseY);
         if (!Double.isFinite(verticalAmount)) {
            return true;
         } else if (this.configsOpen && my >= 36.0F) {
            return this.configs.scroll(mx, my, verticalAmount);
         } else if (my < 36.0F && Ui.hover(mx, my, this.tabsStart() - 8.0F, 0.0F, this.searchX() - this.tabsStart(), 36.0F) && this.search.isEmpty()) {
            int next = Math.floorMod(this.category.ordinal() + (verticalAmount < 0.0 ? 1 : -1), Category.values().length);
            this.setCategory(Category.values()[next]);
            return true;
         } else if (Ui.hover(mx, my, 0.0F, 36.0F, 158.0F, 276.0F)) {
            this.listScrollTarget = clampScroll(this.listScrollTarget, this.listMaxScroll);
            this.listScrollTarget = clampScroll(this.listScrollTarget - (float)verticalAmount * 28.0F, this.listMaxScroll);
            return true;
         } else if (Ui.hover(mx, my, 158.0F, 36.0F, 402.0F, 276.0F)) {
            this.cardScrollTarget = clampScroll(this.cardScrollTarget, this.cardMaxScroll);
            this.cardScrollTarget = clampScroll(this.cardScrollTarget - (float)verticalAmount * 26.0F, this.cardMaxScroll);
            return true;
         } else {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
         }
      }
   }

   private static float clampScroll(float v, float max) {
      return Float.isFinite(v) && Float.isFinite(max) ? Math.max(0.0F, Math.min(v, max)) : 0.0F;
   }

   private static boolean hasShift() {
      return Mc.isKeyDown(340) || Mc.isKeyDown(344);
   }

   @Override
   protected boolean onKey(int key, int scancode, int modifiers) {
      if (OptionGallery.active()) {
         return OptionGallery.keyPressed(key, ctrl(modifiers));
      }

      if (this.configsOpen) {
         if (key == 256) {
            if (this.configs.cancelCreate()) {
               return true;
            }

            this.configsOpen = false;
            return true;
         } else if (ctrl(modifiers) && key == 70) {
            this.configsOpen = false;
            this.searchFocused = true;
            return true;
         } else if (!this.configs.editing() && ClickGuiModule.matchesKey(key, scancode)) {
            this.close();
            return true;
         } else {
            return this.configs.key(key, ctrl(modifiers));
         }
      } else {
         if (LivePreview.active() && key == 256) {
            LivePreview.stop();
            return true;
         }

         if (this.binding != null) {
            if (key == 256) {
               this.binding = null;
            } else if (key != 259 && key != 261) {
               this.binding.setKey(key);
               this.binding = null;
               click(true);
            } else {
               this.binding.setKey(-1);
               this.binding = null;
            }

            return true;
         } else {
            if (ctrl(modifiers) && key == 70) {
               this.searchFocused = true;
               return true;
            }

            if (this.searchFocused) {
               if (this.searchEdit.handle(key, ctrl(modifiers), this.search, this::setSearch)) {
                  return true;
               }

               if (key == 256) {
                  if (!this.search.isEmpty()) {
                     this.setSearch("");
                  } else {
                     this.searchFocused = false;
                  }

                  return true;
               }

               if (key == 257 || key == 335) {
                  List<Module> mods = this.visibleModules();
                  if (!mods.isEmpty()) {
                     this.select((Module)mods.get(0));
                  }

                  return true;
               }
            }

            if (ClickGuiModule.matchesKey(key, scancode) && !this.searchFocused) {
               this.close();
               return true;
            } else {
               return false;
            }
         }
      }
   }

   @Override
   protected boolean onChar(String text) {
      if (this.configsOpen) {
         return this.configs.type(text);
      }

      if (this.binding != null) {
         return true;
      }

      if (System.nanoTime() - this.openedNanos < 150000000L) {
         return true;
      }

      if (OptionGallery.active()) {
         return OptionGallery.charTyped(text);
      }

      String s = text;
      if (s != null && !s.isEmpty()) {
         if (!this.searchFocused) {
            if (s.isBlank()) {
               return false;
            }

            this.searchFocused = true;
         }

         this.searchEdit.insert(this.search, s, this::setSearch);
         return true;
      } else {
         return false;
      }
   }

   public void close() {
      LivePreview.stop();
      OptionGallery.close();
      Stage.releaseCard();
      if (!this.closing) {
         this.closing = true;
         this.searchFocused = false;
         Wifi.saveNow();
      } else {
         this.closeNow();
      }
   }

   private void drawLive(DrawContext ctx) {
      Module m = LivePreview.module();
      if (m != null) {
         String title = Lang.get("wifi.ui.live.playing") + "  ·  " + m.displayName();
         String hint = Lang.get("wifi.ui.live.back");
         float tw = Math.max(Ui.width(Fonts.BOLD, title, 8.0F), Ui.width(Fonts.REGULAR, hint, 6.0F));
         float w = tw + 38.0F;
         float h = 32.0F;
         float x = (this.width - w) / 2.0F;
         float y = 12.0F;
         Ui.shadow(ctx, x, y, w, h, 11.0F, 14.0F, 1610612736);
         Ui.gradV(ctx, x, y, w, h, 11.0F, Colors.withAlpha(1710618, 0.88F), Colors.withAlpha(986895, 0.92F));
         Ui.stroke(ctx, x, y, w, h, 11.0F, 1.0F, 1358908766);
         float pulse = 0.6F + 0.4F * (float)Math.sin(Frame.time() * 6.0);
         Ui.circleGlow(ctx, x + 14.0F, y + h / 2.0F, 2.6F, 5.0F, Colors.withAlpha(16731486, 0.6F * pulse));
         Ui.circle(ctx, x + 14.0F, y + h / 2.0F, 2.8F, -45730);
         Ui.text(ctx, Fonts.BOLD, title, x + 25.0F, y + 14.0F, 8.0F, -723724);
         Ui.text(ctx, Fonts.REGULAR, hint, x + 25.0F, y + 24.5F, 6.0F, -8026747);
      }
   }

   private void closeNow() {
      if (this.client != null) {
         this.client.setScreen(null);
      }
   }

   public void removed() {
      LivePreview.stop();
      OptionGallery.close();
      Stage.releaseCard();
      Wifi.saveNow();
      super.removed();
   }

   @Environment(EnvType.CLIENT)
   private static final class Group {
      final String title;
      final List<SettingRow> rows = new ArrayList();
      int column;
      float x;
      float y;
      float w;
      float h;

      Group(String title) {
         this.title = title;
      }

      boolean visible() {
         for (SettingRow r : this.rows) {
            if (r.visible()) {
               return true;
            }
         }

         return false;
      }

      float height(float inner) {
         float h = 18.0F;

         for (SettingRow r : this.rows) {
            if (r.visible()) {
               float rh = r.height(inner);
               h += Float.isFinite(rh) ? rh : 16.0F;
            }
         }

         return h + 6.0F;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class RowAnim {
      final Anim hover = new Anim(14.0F);
      final Anim toggle;
      final Anim select = new Anim(12.0F);

      RowAnim(boolean on) {
         this.toggle = new Anim(on ? 1.0F : 0.0F, 14.0F);
      }
   }
}
