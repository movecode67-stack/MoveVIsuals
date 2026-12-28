package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.config.ConfigProfiles;
import com.poppo.wifiVisuals.client.core.config.StartConfig;
import com.poppo.wifiVisuals.client.core.util.FileDialogs;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
final class ConfigProfilesPanel {
   private static final String LABEL = "wifi.ui.profiles.";
   private static final float CARD_W = 138.0F;
   private static final float CARD_H = 106.0F;
   private static final float GAP = 10.0F;
   private static final float CARD_PITCH = 116.0F;
   private static final float TOOLS_GAP = 18.0F;
   private static final float SAVE_H = 103.0F;
   private static final float ICON = 26.0F;
   private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault());
   private static final ConfigProfilesPanel.Profile NO_PROFILE = new ConfigProfilesPanel.Profile(null, null);
   private static final ConfigProfiles.Origin NONE = ConfigProfiles.origin(null, 0L, 0);
   private final ConfigProfiles profiles = Wifi.profiles();
   private final Map<ConfigProfilesPanel.Profile, ConfigProfiles.Origin> origins = new HashMap();
   private ConfigProfiles.Origin saveServer = NONE;
   private final SearchEdit editor = new SearchEdit(48);
   private final List<ConfigProfilesPanel.Hit> hits = new ArrayList();
   private List<ConfigProfilesPanel.Profile> entries = List.of();
   private ConfigProfilesPanel.Profile selected = NO_PROFILE;
   private ConfigProfilesPanel.Profile applied;
   private String name = "";
   private String status = "";
   private boolean creating;
   private boolean focused;
   private double appliedUntil;
   private int first;
   private int columns = 1;
   private int visibleRows = 1;
   private float listX;
   private float listY;
   private float listW;
   private float listH;

   void open() {
      this.cancelCreate();
      this.status = "";
      this.refresh();
   }

   private void blur() {
      this.focused = false;
      this.editor.deselect();
   }

   boolean editing() {
      return this.focused;
   }

   void draw(DrawContext ctx, float x, float y, float w, float h, float mx, float my, boolean deck) {
      this.hits.clear();
      float toolsW = Math.clamp(w * 0.26F, 164.0F, 220.0F);
      float availableGrid = w - toolsW - 18.0F;
      float minCard = deck ? 138.0F : 108.0F;
      this.columns = Math.max(1, (int)((availableGrid + 10.0F) / (minCard + 10.0F)));
      float cardW = Math.min(138.0F, (availableGrid - (this.columns - 1) * 10.0F) / this.columns);
      float top = y + (deck ? 8.0F : 0.0F);
      float bodyY = top + 38.0F;
      float bodyH = y + h - bodyY - 8.0F;
      this.listX = x;
      this.listY = bodyY;
      this.listW = availableGrid;
      this.listH = bodyH;
      this.visibleRows = Math.max(1, (int)((bodyH + 10.0F) / 116.0F));
      this.clampScroll();
      Ui.iconGlow(ctx, "list", x, top + 4.0F, 16.0F, Theme.accent(0.0F), DeckStyle.accent(0.0F, 0.35F));
      String heading = Lang.get("wifi.ui.profiles");
      float headingW = Ui.textMid(ctx, Fonts.DISPLAY, heading, x + 23.0F, top + 12.0F, 17.0F, -723724);
      String count = Integer.toString(this.entries.size());
      float countW = Math.max(14.0F, Ui.width(Fonts.BOLD, count, 6.4F) + 9.0F);
      Ui.rect(ctx, x + 30.0F + headingW, top + 6.5F, countW, 11.0F, 5.5F, DeckStyle.accent(0.0F, 0.16F));
      Ui.textCenter(ctx, Fonts.BOLD, count, x + 30.0F + headingW + countW / 2.0F, top + 12.0F, 6.4F, Theme.accent(0.0F));
      if (StartPickScreen.available()) {
         float px = x + 40.0F + headingW + countW;
         this.button(
            ctx,
            "layers",
            Lang.get("wifi.start.reopen"),
            px,
            top + 2.0F,
            Math.min(110.0F, x + availableGrid - 48.0F - px),
            mx,
            my,
            true,
            false,
            () -> MinecraftClient.getInstance().setScreen(new StartPickScreen(true))
         );
      }

      float sx = x + w - toolsW;
      float folderW = (toolsW - 7.0F) * 0.46F;
      float newW = toolsW - folderW - 7.0F;
      this.button(
         ctx,
         this.creating ? "close" : "plus",
         Lang.get("wifi.ui.profiles." + (this.creating ? "cancel" : "new")),
         sx,
         top + 2.0F,
         newW,
         mx,
         my,
         true,
         !this.creating,
         this::toggleCreate
      );
      this.button(ctx, "layers", Lang.get("wifi.ui.profiles.folder"), sx + newW + 7.0F, top + 2.0F, folderW, mx, my, true, false, this::folder);
      Ui.gradH(ctx, x, top + 29.0F, w, 1.0F, 0.5F, DeckStyle.accent(0.0F, 0.35F), 385875967);
      if (this.rowCount() > this.visibleRows) {
         float end = x + availableGrid;
         this.button(ctx, "tri_up", "", end - 42.0F, top + 2.0F, 19.0F, mx, my, this.first > 0, false, () -> this.scroll(-1));
         this.button(ctx, "tri_down", "", end - 19.0F, top + 2.0F, 19.0F, mx, my, this.first + this.visibleRows < this.rowCount(), false, () -> this.scroll(1));
      }

      for (int i = this.first * this.columns; i < Math.min(this.entries.size(), (this.first + this.visibleRows) * this.columns); i++) {
         float cx = x + i % this.columns * (cardW + 10.0F);
         float cy = bodyY + (i / this.columns - this.first) * 116.0F;
         this.drawProfile(ctx, (ConfigProfilesPanel.Profile)this.entries.get(i), cx, cy, cardW, mx, my);
      }

      float importY = bodyY;
      if (this.creating) {
         this.drawSave(ctx, sx, bodyY, toolsW, mx, my, deck);
         importY += 113.0F;
      }

      float dropH = this.creating ? 54.0F : 106.0F;
      this.drawImport(ctx, sx, importY, toolsW, dropH, mx, my);
      if (!this.status.isEmpty()) {
         String message = Ui.ellipsize(Fonts.REGULAR, this.status, 8.0F, toolsW - 4.0F);
         Ui.textMid(ctx, Fonts.REGULAR, message, sx + 2.0F, importY + dropH + 10.0F, 8.0F, -21601);
      }
   }

   private void drawProfile(DrawContext ctx, ConfigProfilesPanel.Profile profile, float x, float y, float w, float mx, float my) {
      boolean chosen = profile.equals(this.selected);
      boolean loaded = profile.equals(this.applied) && Frame.time() < this.appliedUntil;
      boolean hover = Ui.hover(mx, my, x, y, w, 106.0F);
      float active = chosen ? 0.63F : 0.0F;
      DeckStyle.tileBackdrop(ctx, x, y, w, 106.0F, 11.0F, hover ? 1.0F : 0.0F, active, 0.0F);
      Ui.stroke(ctx, x, y, w, 106.0F, 11.0F, 1.0F, chosen ? DeckStyle.accent(0.12F, 0.55F) : DeckStyle.white(hover ? 0.18F : 0.09F));
      ConfigProfiles.Origin origin = (ConfigProfiles.Origin)this.origins.getOrDefault(profile, NONE);
      drawIcon(ctx, profile, origin, x + 10.0F, y + 10.0F, active);
      float ix = x + 10.0F + 26.0F + 8.0F;
      float iw = x + w - 10.0F - ix;
      String name;
      String detail;
      if (profile.start() != null) {
         name = Lang.get("wifi.ui.profiles.builtin");
         detail = Lang.get("wifi.start." + profile.start().id + ".short");
      } else if (profile.auto()) {
         name = Lang.get("wifi.ui.profiles.auto_kind");
         detail = Lang.get("wifi.ui.profiles.auto_hint");
      } else if (origin.onServer()) {
         name = origin.server().isEmpty() ? origin.address() : origin.server();
         detail = origin.server().isEmpty() ? "" : origin.address();
      } else {
         name = Lang.get("wifi.ui.profiles.no_server");
         detail = "";
      }

      boolean known = profile.start() != null || profile.auto() || origin.onServer();
      float nameY = detail.isEmpty() ? y + 23.0F : y + 18.5F;
      Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, name, 7.6F, iw), ix, nameY, 7.6F, known ? -723724 : -8026747);
      if (!detail.isEmpty()) {
         Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, detail, 6.6F, iw), ix, y + 29.0F, 6.6F, -8026747);
      }

      Ui.rect(ctx, x + 10.0F, y + 42.0F, w - 20.0F, 1.0F, 0.5F, DeckStyle.white(0.06F));
      String title = Ui.ellipsize(Fonts.BOLD, profile.title(), 11.0F, w - 20.0F);
      Ui.textMid(ctx, Fonts.BOLD, title, x + 10.0F, y + 54.0F, 11.0F, -723724);
      String facts = modules(origin.enabled());
      if (origin.created() > 0L) {
         facts = facts + "  ·  " + DATE.format(Instant.ofEpochMilli(origin.created()));
      }

      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, facts, 7.0F, w - 20.0F), x + 10.0F, y + 67.0F, 7.0F, -4473925);
      this.hits.add(new ConfigProfilesPanel.Hit(x, y, w, 106.0F, () -> this.selected = profile));
      if (loaded) {
         Ui.icon(ctx, "check", x + 12.0F, y + 85.0F, 9.0F, Theme.accent(0.0F));
         Ui.textMid(ctx, Fonts.BOLD, Lang.get("wifi.ui.profiles.loaded"), x + 27.0F, y + 90.0F, 8.0F, -4473925);
      } else if (chosen || hover) {
         this.button(ctx, "check", Lang.get("wifi.ui.profiles.apply"), x + 10.0F, y + 78.0F, w - 20.0F, mx, my, true, chosen, () -> this.apply(profile));
      }
   }

   private static void drawIcon(DrawContext ctx, ConfigProfilesPanel.Profile profile, ConfigProfiles.Origin origin, float x, float y, float active) {
      if (profile.start() != null) {
         Ui.profileLandscape(ctx, x, y, 26.0F, 26.0F, StartPickScreen.scene(profile.start().id), Util.getMeasuringTimeMs());
      } else {
         Identifier texture = ProfileIcons.texture(origin.iconKey(), origin.icon());
         if (texture == null) {
            String icon = profile.auto() ? "clock" : (origin.onServer() ? "signal" : "layers");
            DeckStyle.tileIcon(ctx, x, y, icon, -4473925, active);
         } else {
            if (active > 0.01F) {
               Ui.shadow(ctx, x, y, 26.0F, 26.0F, 7.0F, 7.0F, DeckStyle.accent(0.0F, 0.45F * active));
            }

            Ui.rect(ctx, x, y, 26.0F, 26.0F, 7.0F, DeckStyle.black(0.35F));
            ProfileIcons.draw(ctx, texture, x + 2.0F, y + 2.0F, 22.0F);
            Ui.stroke(ctx, x, y, 26.0F, 26.0F, 7.0F, 1.0F, active > 0.01F ? DeckStyle.accent(0.0F, 0.2F + 0.4F * active) : DeckStyle.white(0.1F));
         }
      }
   }

   private static String modules(int count) {
      int tens = count % 100;
      int ones = count % 10;
      String form = count == 1 ? "one" : (ones < 2 || ones > 4 || tens >= 12 && tens <= 14 ? "many" : "few");
      return Lang.get("wifi.ui.profiles.modules." + form, count);
   }

   private void drawImport(DrawContext ctx, float x, float y, float w, float h, float mx, float my) {
      boolean hover = Ui.hover(mx, my, x, y, w, h);
      DeckStyle.tileBackdrop(ctx, x, y, w, h, 11.0F, hover ? 1.0F : 0.0F, hover ? 0.4F : 0.15F, 0.0F);
      Ui.stroke(ctx, x, y, w, h, 11.0F, 1.0F, DeckStyle.accent(0.0F, hover ? 0.55F : 0.22F));
      this.hits.add(new ConfigProfilesPanel.Hit(x, y, w, h, this::chooseFile));
      float cy = h >= 80.0F ? y + 32.0F : y + h * 0.5F;
      DeckStyle.tileIcon(ctx, x + 13.0F, cy - 13.0F, "cloud", -4473925, 0.58F);
      if (h < 80.0F) {
         this.button(ctx, "list", Lang.get("wifi.ui.profiles.load"), x + 49.0F, cy - 10.0F, w - 62.0F, mx, my, true, true, this::chooseFile);
      } else {
         String title = Ui.ellipsize(Fonts.BOLD, Lang.get("wifi.ui.profiles.drop_short"), 10.6F, w - 62.0F);
         Ui.textMid(ctx, Fonts.BOLD, title, x + 49.0F, cy - 6.0F, 10.6F, -723724);
         String hint = Ui.ellipsize(Fonts.REGULAR, Lang.get("wifi.ui.profiles.drop_anywhere"), 7.8F, w - 62.0F);
         Ui.textMid(ctx, Fonts.REGULAR, hint, x + 49.0F, cy + 10.0F, 7.8F, -4473925);
         this.button(ctx, "list", Lang.get("wifi.ui.profiles.load"), x + 13.0F, y + h - 32.0F, w - 26.0F, mx, my, true, true, this::chooseFile);
      }
   }

   private void drawSave(DrawContext ctx, float x, float y, float w, float mx, float my, boolean deck) {
      surface(ctx, x, y, w, 103.0F, 11.0F, deck);
      float px = x + 10.0F;
      float pw = w - 20.0F;
      Ui.textMid(ctx, Fonts.BOLD, Lang.get("wifi.ui.profiles.current"), px, y + 17.0F, 9.0F, -723724);
      Identifier texture = ProfileIcons.texture(this.saveServer.iconKey(), this.saveServer.icon());
      if (texture != null) {
         ProfileIcons.draw(ctx, texture, px, y + 26.0F, 10.0F);
      } else {
         Ui.icon(ctx, this.saveServer.onServer() ? "signal" : "layers", px + 1.0F, y + 27.0F, 8.0F, -8026747);
      }

      String server = this.saveServer.server().isEmpty() ? this.saveServer.address() : this.saveServer.server();
      String where = this.saveServer.onServer() ? Lang.get("wifi.ui.profiles.saved_on", server) : Lang.get("wifi.ui.profiles.saved_off");
      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, where, 7.0F, pw - 14.0F), px + 14.0F, y + 31.0F, 7.0F, -4473925);
      float fy = y + 42.0F;
      Ui.rect(ctx, px, fy, pw, 23.0F, 6.0F, 268435455);
      Ui.stroke(ctx, px, fy, pw, 23.0F, 6.0F, 1.0F, this.focused ? DeckStyle.accent(0.0F, 0.55F) : 385875967);
      String text = this.name.isEmpty() ? Lang.get("wifi.ui.profiles.name") : this.name;
      text = Ui.ellipsize(Fonts.REGULAR, text, 8.0F, pw - 18.0F);
      if (this.focused && !this.name.isEmpty()) {
         this.editor.highlight(ctx, text, px + 8.0F, fy + 11.5F, 8.0F);
      }

      float ink = Ui.textMid(ctx, Fonts.REGULAR, text, px + 8.0F, fy + 11.5F, 8.0F, this.name.isEmpty() ? -4473925 : -723724);
      if (this.focused && !this.editor.selected() && Frame.time() % 1.0 < 0.55) {
         Ui.rect(ctx, px + 9.0F + (this.name.isEmpty() ? 0.0F : ink), fy + 7.0F, 0.8F, 9.0F, 0.0F, Theme.accent(0.0F));
      }

      this.hits.add(new ConfigProfilesPanel.Hit(px, fy, pw, 23.0F, () -> this.focused = true));
      this.button(ctx, "check", Lang.get("wifi.ui.profiles.save"), px, y + 73.0F, pw, mx, my, ConfigProfiles.validName(this.name.strip()), true, this::save);
   }

   private static void surface(DrawContext ctx, float x, float y, float w, float h, float radius, boolean deck) {
      if (deck) {
         DeckStyle.glass(ctx, x, y, w, h, radius, 0.93F, 0.3F);
      } else {
         Ui.gradV(ctx, x, y, w, h, radius, -150073837, -100005362);
         Ui.stroke(ctx, x, y, w, h, radius, 1.0F, 402653183);
      }
   }

   private void button(
      DrawContext ctx, String icon, String label, float x, float y, float w, float mx, float my, boolean enabled, boolean primary, Runnable action
   ) {
      boolean hover = enabled && Ui.hover(mx, my, x, y, w, 20.0F);
      boolean filled = primary && enabled;
      if (filled) {
         Ui.gradH(ctx, x, y, w, 20.0F, 6.0F, DeckStyle.accent(0.0F, hover ? 1.0F : 0.9F), Theme.accent(0.38F));
      } else {
         Ui.rect(ctx, x, y, w, 20.0F, 6.0F, hover ? 452984831 : 268435455);
      }

      Ui.stroke(ctx, x, y, w, 20.0F, 6.0F, 1.0F, 385875967);
      int color = filled ? -15856114 : (enabled ? -723724 : -8026747);
      float textSize = 8.2F;
      String text = Ui.ellipsize(Fonts.BOLD, label, textSize, w - 19.0F);
      float tw = text.isEmpty() ? 0.0F : Ui.width(Fonts.BOLD, text, textSize) + 6.0F;
      float left = x + (w - tw - 8.0F) * 0.5F;
      Ui.icon(ctx, icon, left, y + 6.0F, 8.0F, color);
      if (!text.isEmpty()) {
         Ui.textMid(ctx, Fonts.BOLD, text, left + 14.0F, y + 10.0F, textSize, color);
      }

      if (enabled) {
         this.hits.add(new ConfigProfilesPanel.Hit(x, y, w, 20.0F, action));
      }
   }

   boolean click(float x, float y, int button) {
      this.blur();
      if (button != 0) {
         return false;
      }

      for (int i = this.hits.size() - 1; i >= 0; i--) {
         ConfigProfilesPanel.Hit hit = (ConfigProfilesPanel.Hit)this.hits.get(i);
         if (Ui.hover(x, y, hit.x(), hit.y(), hit.w(), hit.h())) {
            hit.action().run();
            ClickGuiScreen.click(true);
            return true;
         }
      }

      return false;
   }

   boolean scroll(float x, float y, double amount) {
      if (!Ui.hover(x, y, this.listX, this.listY, this.listW, this.listH)) {
         return false;
      }

      if (amount != 0.0) {
         this.scroll(amount < 0.0 ? 1 : -1);
      }

      return true;
   }

   boolean key(int key, boolean ctrl) {
      if (!this.focused) {
         return false;
      }

      if (key != 257 && key != 335) {
         return this.editor.handle(key, ctrl, this.name, value -> this.name = value);
      }

      if (ConfigProfiles.validName(this.name.strip())) {
         this.save();
      }

      return true;
   }

   boolean type(String text) {
      if (!this.focused) {
         return false;
      }

      this.editor.insert(this.name, text, value -> this.name = value);
      return true;
   }

   private int rowCount() {
      return (this.entries.size() + this.columns - 1) / this.columns;
   }

   private void clampScroll() {
      this.first = Math.clamp(this.first, 0, Math.max(0, this.rowCount() - this.visibleRows));
   }

   private void scroll(int by) {
      this.first += by;
      this.clampScroll();
   }

   private void refresh() {
      this.origins.clear();

      try {
         List<ConfigProfilesPanel.Profile> available = new ArrayList(this.starts());
         List<Path> files = this.profiles.list();

         for (Path file : files) {
            if (ConfigProfiles.isAuto(file)) {
               available.add(new ConfigProfilesPanel.Profile(file));
            }
         }

         for (Path file : files) {
            if (!ConfigProfiles.isAuto(file)) {
               available.add(new ConfigProfilesPanel.Profile(file));
            }
         }

         this.entries = available;
      } catch (IOException e) {
         this.entries = this.starts();
         this.report("error");
      }

      if (!this.entries.contains(this.selected)) {
         this.selected = this.entries.isEmpty() ? NO_PROFILE : (ConfigProfilesPanel.Profile)this.entries.getFirst();
      }

      Set<String> icons = new HashSet();
      icons.add(this.saveServer.iconKey());

      for (ConfigProfilesPanel.Profile profile : this.entries) {
         ConfigProfiles.Origin origin = profile.start() != null ? this.profiles.origin(profile.start()) : this.profiles.origin(profile.file());
         this.origins.put(profile, origin);
         icons.add(origin.iconKey());
      }

      ProfileIcons.keepOnly(icons);
   }

   private List<ConfigProfilesPanel.Profile> starts() {
      List<ConfigProfilesPanel.Profile> list = new ArrayList();

      for (StartConfig start : this.profiles.starts()) {
         list.add(new ConfigProfilesPanel.Profile(start));
      }

      return list;
   }

   private void revealSelection() {
      int row = this.entries.indexOf(this.selected) / this.columns;
      if (row < this.first || row >= this.first + this.visibleRows) {
         this.first = row;
      }

      this.clampScroll();
   }

   private void toggleCreate() {
      if (!this.cancelCreate()) {
         this.status = "";
         this.creating = true;
         this.focused = true;
         this.saveServer = ConfigProfiles.origin(ConfigProfiles.currentServer(), 0L, 0);
      }
   }

   boolean cancelCreate() {
      if (!this.creating) {
         return false;
      }

      this.creating = false;
      this.name = "";
      this.blur();
      return true;
   }

   private void save() {
      try {
         this.selected = new ConfigProfilesPanel.Profile(this.profiles.save(this.name));
         this.cancelCreate();
         this.status = "";
         this.refresh();
         this.revealSelection();
      } catch (IOException | RuntimeException e) {
         this.report("error");
      }
   }

   private void apply(ConfigProfilesPanel.Profile profile) {
      try {
         if (profile.start() != null) {
            this.profiles.apply(profile.start(), true);
         } else {
            this.profiles.apply(profile.file());
         }

         this.selected = profile;
         this.applied = profile;
         this.appliedUntil = Frame.time() + 2.2;
         this.status = "";
         this.refresh();
      } catch (IOException | RuntimeException e) {
         this.report("error");
      }
   }

   private void folder() {
      try {
         Util.getOperatingSystem().open(this.profiles.folder());
      } catch (IOException e) {
         this.report("error");
      }
   }

   private void chooseFile() {
      FileDialogs.openJson(Lang.get("wifi.ui.profiles.load_title"), this::load);
   }

   private void load(Path path) {
      try {
         ConfigProfilesPanel.Profile profile = new ConfigProfilesPanel.Profile(this.profiles.importFile(path));
         this.apply(profile);
         this.refresh();
         this.selected = profile;
         this.revealSelection();
         if (this.applied == profile) {
            this.report("loaded_file", profile.title());
         }
      } catch (IOException | RuntimeException e) {
         this.report("unsupported");
      }
   }

   void drop(List<Path> paths) {
      int imported = 0;

      for (Path path : paths) {
         try {
            this.selected = new ConfigProfilesPanel.Profile(this.profiles.importFile(path));
            imported++;
         } catch (IOException | RuntimeException var6) {
         }
      }

      this.status = "";
      this.refresh();
      this.revealSelection();
      if (imported == 0) {
         this.report("unsupported");
      } else if (imported < paths.size()) {
         this.report("partial", imported, paths.size() - imported);
      }
   }

   private void report(String key, Object... args) {
      this.status = Lang.get("wifi.ui.profiles." + key, args);
   }

   @Environment(EnvType.CLIENT)
   private record Hit(float x, float y, float w, float h, Runnable action) {
   }

   @Environment(EnvType.CLIENT)
   private record Profile(Path file, StartConfig start) {
      Profile(Path file) {
         this(file, null);
      }

      Profile(StartConfig start) {
         this(null, start);
      }

      boolean auto() {
         return this.file != null && ConfigProfiles.isAuto(this.file);
      }

      String title() {
         if (this.start != null) {
            return Lang.get("wifi.start." + this.start.id);
         }

         if (this.file == null) {
            return "";
         }

         if (this.auto()) {
            return Lang.get("wifi.ui.profiles.auto");
         }

         String name = ConfigProfiles.name(this.file);
         return name.equalsIgnoreCase("Default") ? this.file.getFileName().toString() : name;
      }
   }
}
