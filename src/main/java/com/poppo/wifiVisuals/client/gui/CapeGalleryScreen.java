package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.CapeSync;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.entity.CapeLibrary;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

@Environment(EnvType.CLIENT)
public final class CapeGalleryScreen extends CompatScreen {
   private static final float W = 640.0F;
   private static final float H = 376.0F;
   private static final float PAD = 14.0F;
   private static final float TOP = 60.0F;
   private static final float STAGE_W = 214.0F;
   private static final float STAGE_H = 226.0F;
   private static final float GRID = 244.0F;
   private static final float GRID_W = 382.0F;
   private static final float TAB_H = 24.0F;
   private static final float GRID_TOP = 94.0F;
   private static final float GRID_H = 252.0F;
   private static final int COLUMNS = 4;
   private static final float GAP = 8.0F;
   private static final float TILE_W = 89.5F;
   private static final float TILE_H = 98.0F;
   private static final float SEARCH_W = 176.0F;
   private static final float SEARCH_H = 22.0F;
   private static final int MINECRAFT_GREEN = -10301074;
   private static final int COMMUNITY_VIOLET = -1315861;
   private static final int OWN_AMBER = -19372;
   private static final CapeLibrary.Entry ADD = new CapeLibrary.Entry("+add", "", CapeLibrary.Source.OWN, null, null, null, "");
   private final Screen parent;
   private final Capes capes;
   private final Module owner;
   private CapeGalleryScreen.Tab tab = CapeGalleryScreen.Tab.ALL;
   private CapeLibrary.Entry preview;
   private Stage stage;
   private List<CapeLibrary.Entry> visible = List.of();
   private final Map<CapeGalleryScreen.Tab, Integer> counts = new EnumMap(CapeGalleryScreen.Tab.class);
   private List<CapeLibrary.Entry> lastEntries;
   private CapeGalleryScreen.Tab lastTab;
   private String lastSearch;
   private String search = "";
   private final SearchEdit searchEdit = new SearchEdit(24);
   private boolean searchFocused;
   private boolean rotating;
   private boolean picking;
   private float scale = 1.0F;
   private float left;
   private float top;
   private float scroll;
   private float maxScroll;
   private float rotation;
   private final Anim scrollAnim = new Anim(0.0F, 18.0F);
   private final Anim tabAnim = new Anim(0.0F, 16.0F);
   private final Anim searchGlow = new Anim(0.0F, 14.0F);
   private final Map<String, Anim> hover = new HashMap();
   private String error = "";
   private String notice = "";
   private boolean sending;

   private CapeGalleryScreen(Screen parent, Capes capes, Module owner) {
      super(Lang.text("wifi.capes.gallery"));
      this.parent = parent;
      this.capes = capes;
      this.owner = owner;
      capes.owner(owner);
      capes.library.open();
      this.refresh();
      this.select(
         (CapeLibrary.Entry)this.visible
            .stream()
            .filter(e -> capes.texture.is(e.id()))
            .findFirst()
            .orElse((CapeLibrary.Entry)this.visible.stream().filter(e -> !special(e)).findFirst().orElse(null))
      );
   }

   public static CapeGalleryScreen open(Capes capes, Module owner) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.currentScreen instanceof CapeGalleryScreen existing) {
         return existing;
      } else {
         CapeGalleryScreen screen = new CapeGalleryScreen(client.currentScreen, capes, owner);
         client.setScreen(screen);
         return screen;
      }
   }

   private static String tr(String id) {
      return Lang.get("wifi.capes." + id);
   }

   private static boolean special(CapeLibrary.Entry e) {
      return e == ADD;
   }

   private static int sourceColor(CapeLibrary.Entry e) {
      return switch (e.source()) {
         case BUILTIN, MINECRAFT -> -10301074;
         case WIFI -> Theme.accent(0.0F);
         case COMMUNITY -> -1315861;
         case OWN -> -19372;
      };
   }

   private static String sourceLabel(CapeLibrary.Entry e) {
      return tr("source." + e.source().name().toLowerCase(Locale.ROOT));
   }

   private static int order(CapeLibrary.Entry e) {
      return switch (e.source()) {
         case BUILTIN -> 3;
         case MINECRAFT -> 4;
         case WIFI -> 1;
         case COMMUNITY -> 2;
         case OWN -> 0;
      };
   }

   private void refresh() {
      List<CapeLibrary.Entry> entries = this.capes.library.entries();
      if (entries != this.lastEntries || this.tab != this.lastTab || !this.search.equals(this.lastSearch)) {
         this.lastEntries = entries;
         this.lastTab = this.tab;
         this.lastSearch = this.search;
         String query = this.search.strip().toLowerCase(Locale.ROOT);
         List<CapeLibrary.Entry> sorted = new ArrayList(entries);
         sorted.sort((a, b) -> Integer.compare(order(a), order(b)));

         for (CapeGalleryScreen.Tab t : CapeGalleryScreen.Tab.values()) {
            this.counts.put(t, (int)sorted.stream().filter(t::holds).count());
         }

         List<CapeLibrary.Entry> shown = new ArrayList();
         if (this.tab == CapeGalleryScreen.Tab.ALL && query.isEmpty()) {
            shown.add(ADD);
         }

         for (CapeLibrary.Entry e : sorted) {
            if (this.tab.holds(e)
               && (query.isEmpty() || e.name().toLowerCase(Locale.ROOT).contains(query) || e.author().toLowerCase(Locale.ROOT).contains(query))) {
               shown.add(e);
            }
         }

         this.visible = shown;
         this.maxScroll = Math.max(0.0F, (this.visible.size() + 4 - 1) / 4 * 106.0F - 8.0F - 252.0F);
         this.scroll = Math.clamp(this.scroll, 0.0F, this.maxScroll);
      }
   }

   private void select(CapeLibrary.Entry entry) {
      if (entry == ADD) {
         this.pickFiles();
      } else {
         if (this.stage != null) {
            this.stage.release();
         }

         if (this.preview != entry) {
            this.notice = "";
         }

         this.preview = entry;
         this.stage = entry == null ? null : Stage.option(this.capes.texture, entry.id());
         if (this.stage != null) {
            this.stage.orbit(this.rotation);
         }
      }
   }

   private void tab(CapeGalleryScreen.Tab next) {
      this.tab = next;
      this.error = "";
      this.scroll = 0.0F;
      this.refresh();
      if (this.visible.stream().noneMatch(e -> this.preview != null && e.id().equals(this.preview.id()))) {
         this.select((CapeLibrary.Entry)this.visible.stream().filter(e -> !special(e)).findFirst().orElse(null));
      }
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      this.scale = Math.min(1.7F, Math.min(this.width / 654.0F, this.height / 390.0F));
      this.left = (this.width - 640.0F * this.scale) / 2.0F;
      this.top = (this.height - 376.0F * this.scale) / 2.0F;
      float mx = (mouseX - this.left) / this.scale;
      float my = (mouseY - this.top) / this.scale;
      this.refresh();
      if (this.preview == null) {
         this.visible.stream().filter(e -> !special(e)).findFirst().ifPresent(this::select);
      }

      Ui.push(ctx);
      Ui.translate(ctx, this.left, this.top);
      Ui.scale(ctx, this.scale, this.scale);
      Ui.shadow(ctx, 0.0F, 4.0F, 640.0F, 376.0F, 14.0F, 24.0F, -1342177280);
      Ui.gradV(ctx, 0.0F, 0.0F, 640.0F, 376.0F, 14.0F, -14737633, -15790321);
      Ui.pushScissor(ctx, 0.0F, 0.0F, 640.0F, 376.0F);
      Ui.circleGlow(ctx, 70.0F, -10.0F, 60.0F, 140.0F, Colors.withAlpha(Theme.accent(0.0F), 0.16F));
      Ui.circleGlow(ctx, 600.0F, 386.0F, 40.0F, 160.0F, Colors.withAlpha(-1315861, 0.08F));
      Ui.popScissor(ctx);
      Ui.stroke(ctx, 0.0F, 0.0F, 640.0F, 376.0F, 14.0F, 1.0F, 385875967);
      boolean backHover = Ui.hover(mx, my, 14.0F, 16.0F, 26.0F, 26.0F);
      Ui.rect(ctx, 14.0F, 16.0F, 26.0F, 26.0F, 8.0F, backHover ? 452984831 : 268435455);
      Ui.icon(ctx, "chevron_left", 23.0F, 25.0F, 8.0F, -723724);
      Ui.textMid(ctx, Fonts.DISPLAY, tr("gallery"), 50.0F, 24.0F, 14.0F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.capes.for", this.owner.displayName()), 50.0F, 36.5F, 6.4F, -8026747);
      this.drawSearch(ctx, mx, my);
      Ui.rect(ctx, 14.0F, 50.0F, 612.0F, 1.0F, 0.0F, 385875967);
      this.drawPreview(ctx, mx, my);
      this.drawTabs(ctx, mx, my);
      this.drawTiles(ctx, mx, my);
      boolean sendHover = this.canSend() && Ui.hover(mx, my, 204.0F, 338.0F, 24.0F, 24.0F);
      String foot = !this.error.isEmpty()
         ? this.error
         : (
            !this.notice.isEmpty()
               ? this.notice
               : (this.sending ? tr("submitting") : (sendHover ? tr("submit_hint") : (this.picking ? tr("picking") : tr("drop"))))
         );
      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         Ui.ellipsize(Fonts.REGULAR, foot, 6.4F, 382.0F),
         244.0F,
         361.0F,
         6.4F,
         !this.error.isEmpty() ? -21871 : (!this.notice.isEmpty() ? -7347291 : -8026747)
      );
      Ui.pop(ctx);
   }

   private void drawSearch(DrawContext ctx, float mx, float my) {
      float x = 450.0F;
      float y = 18.0F;
      float glow = this.searchGlow.to(this.searchFocused ? 1.0F : 0.0F);
      boolean hovered = Ui.hover(mx, my, x, y, 176.0F, 22.0F);
      Ui.rect(ctx, x, y, 176.0F, 22.0F, 8.0F, !hovered && !this.searchFocused ? 268435455 : 452984831);
      Ui.stroke(ctx, x, y, 176.0F, 22.0F, 8.0F, 1.0F, Colors.lerp(385875967, Colors.withAlpha(Theme.accent(0.0F), 0.7F), glow));
      float cy = y + 11.0F;
      Ui.icon(ctx, "search", x + 8.0F, cy - 4.0F, 8.0F, Colors.lerp(-8026747, Theme.accent(0.0F), glow));
      if (this.search.isEmpty()) {
         Ui.textMid(ctx, Fonts.REGULAR, tr("search"), x + 21.0F, cy, 6.6F, -8026747);
      } else {
         String shown = Ui.ellipsize(Fonts.REGULAR, this.search, 6.8F, 134.0F);
         this.searchEdit.highlight(ctx, shown, x + 21.0F, cy, 6.8F);
         Ui.textMid(ctx, Fonts.REGULAR, shown, x + 21.0F, cy, 6.8F, -723724);
         Ui.icon(ctx, "close", x + 176.0F - 15.0F, cy - 3.5F, 7.0F, Ui.hover(mx, my, x + 176.0F - 20.0F, y, 20.0F, 22.0F) ? -723724 : -8026747);
      }

      if (this.searchFocused && !this.searchEdit.selected() && Frame.time() % 1.0 < 0.55) {
         float caret = x
            + 21.0F
            + (this.search.isEmpty() ? 0.0F : Ui.width(Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, this.search, 6.8F, 134.0F), 6.8F) + 1.0F);
         Ui.rect(ctx, caret, cy - 4.5F, 1.0F, 9.0F, 0.0F, Theme.accent(0.0F));
      }
   }

   private void drawPreview(DrawContext ctx, float mx, float my) {
      int tint = this.preview == null ? Theme.accent(0.0F) : sourceColor(this.preview);
      Ui.gradV(ctx, 14.0F, 60.0F, 214.0F, 226.0F, 12.0F, -13948117, -15592942);
      Ui.pushScissor(ctx, 14.0F, 60.0F, 214.0F, 226.0F);
      Ui.circleGlow(ctx, 121.0F, 52.0F, 42.0F, 120.0F, Colors.withAlpha(tint, 0.22F));
      Ui.shadow(ctx, 75.0F, 252.0F, 92.0F, 10.0F, 5.0F, 14.0F, -1879048192);
      Ui.popScissor(ctx);
      Identifier tex = this.preview == null ? null : this.capes.library.texture(this.preview.id());
      boolean ready = this.preview != null && (tex != null || this.preview.id().equals("wifi_cape_vanilla"));
      boolean live = ready && Stage.available() && this.stage != null && !this.stage.failed() && this.stage.update(this.capes);
      if (live) {
         StageView.draw(ctx, this.stage, 15.0F, 61.0F, 212.0F, 224.0F);
      } else if (tex != null) {
         swatch(ctx, tex, 81.0F, 96.0F, 80, 128, -1);
      } else if (this.preview != null && !ready) {
         float spin = (float)(Frame.time() * 2.2 % 1.0);
         Ui.arc(ctx, 121.0F, 173.0F, 13.0F, 2.2F, spin, 0.3F, Colors.withAlpha(tint, 0.9F));
      } else {
         Ui.icon(ctx, "user", 108.0F, 160.0F, 26.0F, -8026747);
      }

      Ui.stroke(ctx, 14.0F, 60.0F, 214.0F, 226.0F, 12.0F, 1.0F, 385875967);
      if (live) {
         Ui.textCenter(ctx, Fonts.REGULAR, tr("rotate"), 121.0F, 275.0F, 5.8F, -8026747);
      }

      if (this.preview != null) {
         float y = 298.0F;
         Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, this.preview.name(), 10.5F, 214.0F), 14.0F, y, 10.5F, -723724);
         String chip = sourceLabel(this.preview);
         float chipW = Ui.width(Fonts.BOLD, chip, 5.8F) + 16.0F;
         Ui.rect(ctx, 14.0F, y + 9.0F, chipW, 12.0F, 6.0F, Colors.withAlpha(tint, 0.16F));
         Ui.circle(ctx, 20.5F, y + 15.0F, 2.2F, tint);
         Ui.textMid(ctx, Fonts.BOLD, chip, 25.0F, y + 15.0F, 5.8F, Colors.lerp(tint, -723724, 0.35F));
         String detail = !ready
            ? tr(this.capes.library.failed(this.preview.id()) ? "unavailable" : "loading")
            : (!this.preview.author().isEmpty() && this.preview.source() != CapeLibrary.Source.WIFI ? Lang.get("wifi.capes.by", this.preview.author()) : "");
         if (!detail.isEmpty()) {
            Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, detail, 6.2F, 214.0F - chipW - 6.0F), 14.0F + chipW + 6.0F, y + 15.0F, 6.2F, -4473925);
         }

         String seen = this.preview.shared() ? "visible_all" : (this.preview.source() == CapeLibrary.Source.BUILTIN ? "visible_account" : "visible_you");
         Ui.icon(ctx, this.preview.shared() ? "wifi" : (this.preview.source() == CapeLibrary.Source.BUILTIN ? "user" : "eye"), 14.0F, y + 25.0F, 7.0F, -8026747);
         Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, tr(seen), 6.2F, 203.0F), 25.0F, y + 28.5F, 6.2F, -8026747);
         boolean equipped = this.owner.isEnabled() && this.capes.texture.is(this.preview.id());
         float by = 338.0F;
         boolean send = this.canSend();
         float bw = send ? 184.0F : 214.0F;
         if (send) {
            this.drawSendButton(ctx, mx, my, 204.0F, by);
         }

         boolean hover = ready && !equipped && Ui.hover(mx, my, 14.0F, by, bw, 24.0F);
         if (ready && !equipped) {
            Ui.shadow(ctx, 14.0F, by + 2.0F, bw, 24.0F, 8.0F, 10.0F, Colors.withAlpha(Theme.accent(0.0F), hover ? 0.45F : 0.25F));
            Ui.gradV(ctx, 14.0F, by, bw, 24.0F, 8.0F, DeckStyle.accent(0.0F, hover ? 1.0F : 0.92F), DeckStyle.accent(0.5F, hover ? 0.95F : 0.82F));
            Ui.shine(ctx, 14.0F, by, bw, 24.0F, 8.0F, (float)(Frame.time() * 0.35 % 1.6) - 0.3F, 0.12F, 0.35F, 587202559);
         } else {
            Ui.rect(ctx, 14.0F, by, bw, 24.0F, 8.0F, 268435455);
         }

         String label = tr(equipped ? "equipped" : "equip");
         float labelW = Ui.width(Fonts.BOLD, label, 7.4F) + (equipped ? 11 : 0);
         float lx = 14.0F + (bw - labelW) / 2.0F;
         if (equipped) {
            Ui.icon(ctx, "check", lx, by + 8.0F, 8.0F, Theme.accent(0.0F));
         }

         Ui.textMid(ctx, Fonts.BOLD, label, lx + (equipped ? 11 : 0), by + 12.0F, 7.4F, ready && !equipped ? -15856114 : -4473925);
      }
   }

   private boolean canSend() {
      return this.preview != null && this.preview.source() == CapeLibrary.Source.OWN && this.preview.file() != null && !special(this.preview);
   }

   private void drawSendButton(DrawContext ctx, float mx, float my, float x, float y) {
      boolean hovered = !this.sending && Ui.hover(mx, my, x, y, 24.0F, 24.0F);
      float a = ((Anim)this.hover.computeIfAbsent("+send", k -> new Anim(0.0F, 16.0F))).to(hovered ? 1.0F : 0.0F);
      Ui.rect(ctx, x, y, 24.0F, 24.0F, 8.0F, Colors.lerp(Colors.withAlpha(-1315861, 0.16F), Colors.withAlpha(-1315861, 0.3F), a));
      Ui.stroke(ctx, x, y, 24.0F, 24.0F, 8.0F, 1.0F, Colors.withAlpha(-1315861, 0.4F + 0.4F * a));
      if (this.sending) {
         float spin = (float)(Frame.time() * 2.2 % 1.0);
         Ui.arc(ctx, x + 12.0F, y + 12.0F, 5.0F, 1.4F, spin, 0.3F, -1315861);
      } else {
         Ui.icon(ctx, "cloud", x + 7.0F, y + 7.0F, 10.0F, Colors.lerp(Colors.lerp(-1315861, -723724, 0.3F), -723724, a));
      }
   }

   private void sendPreview() {
      if (!this.sending && this.canSend()) {
         byte[] png = this.capes.library.ownPng(this.preview);
         this.error = "";
         this.notice = "";
         String problem = png == null ? "invalid_file" : CapeLibrary.communityProblem(png);
         if (problem != null) {
            this.error = new CapeSync.Submitted(null, problem).message();
         } else {
            this.sending = true;
            CapeSync.submit(this.preview.name(), png, CapeLibrary.frametime(png), result -> {
               this.sending = false;
               if (result.ok()) {
                  this.notice = tr("submitted");
                  this.capes.equipWebsiteCape(result.cape());
               } else {
                  this.error = result.message();
               }
            });
         }
      }
   }

   private void drawTabs(DrawContext ctx, float mx, float my) {
      float tabW = 382.0F / CapeGalleryScreen.Tab.values().length;
      Ui.rect(ctx, 244.0F, 60.0F, 382.0F, 24.0F, 9.0F, 1073741824);
      Ui.stroke(ctx, 244.0F, 60.0F, 382.0F, 24.0F, 9.0F, 1.0F, 385875967);
      float x = this.tabAnim.to(this.tab.ordinal() * tabW);
      Ui.gradV(ctx, 244.0F + x + 2.0F, 62.0F, tabW - 4.0F, 20.0F, 7.0F, DeckStyle.accent(0.0F, 0.26F), DeckStyle.accent(0.5F, 0.14F));
      Ui.stroke(ctx, 244.0F + x + 2.0F, 62.0F, tabW - 4.0F, 20.0F, 7.0F, 1.0F, DeckStyle.accent(0.0F, 0.4F));

      for (CapeGalleryScreen.Tab t : CapeGalleryScreen.Tab.values()) {
         float tx = 244.0F + t.ordinal() * tabW;
         boolean selected = t == this.tab;
         boolean hovered = !selected && Ui.hover(mx, my, tx, 60.0F, tabW, 24.0F);
         String label = t.label();
         String count = String.valueOf(this.counts.getOrDefault(t, 0));
         float lw = Ui.width(Fonts.BOLD, label, 7.0F);
         float cw = Ui.width(Fonts.REGULAR, count, 6.0F) + 8.0F;
         float start = tx + (tabW - lw - cw - 4.0F) / 2.0F;
         Ui.textMid(ctx, Fonts.BOLD, label, start, 72.0F, 7.0F, selected ? -723724 : (hovered ? -723724 : -4473925));
         Ui.rect(ctx, start + lw + 4.0F, 67.0F, cw, 10.0F, 5.0F, selected ? DeckStyle.accent(0.0F, 0.3F) : 268435455);
         Ui.textCenter(ctx, Fonts.REGULAR, count, start + lw + 4.0F + cw / 2.0F, 72.0F, 6.0F, selected ? -723724 : -8026747);
      }
   }

   private void drawTiles(DrawContext ctx, float mx, float my) {
      float sc = this.scrollAnim.to(this.scroll);
      Ui.pushScissor(ctx, 242.0F, 94.0F, 386.0F, 252.0F);
      boolean inGrid = Ui.hover(mx, my, 244.0F, 94.0F, 382.0F, 252.0F);

      for (int i = 0; i < this.visible.size(); i++) {
         float x = 244.0F + i % 4 * 97.5F;
         float y = 94.0F + i / 4 * 106.0F - sc;
         if (!(y + 98.0F <= 94.0F) && !(y >= 346.0F)) {
            CapeLibrary.Entry entry = (CapeLibrary.Entry)this.visible.get(i);
            boolean hovered = inGrid && Ui.hover(mx, my, x, y, 89.5F, 98.0F);
            float h = ((Anim)this.hover.computeIfAbsent(entry.id(), k -> new Anim(0.0F, 16.0F))).to(hovered ? 1.0F : 0.0F);
            if (entry == ADD) {
               this.drawAddTile(ctx, x, y - h * 1.5F, h);
            } else {
               this.drawTile(ctx, entry, x, y - h * 1.5F, h);
            }
         }
      }

      if (this.visible.isEmpty()) {
         String hint = !this.search.isBlank()
            ? "no_results"
            : (
               this.tab == CapeGalleryScreen.Tab.WIFI
                  ? "empty_wifi"
                  : (this.capes.library.updating() ? "loading" : (this.capes.library.offline() ? "unavailable" : "empty_community"))
            );
         Ui.icon(ctx, this.search.isBlank() ? "layers" : "search", 425.0F, 196.0F, 20.0F, -8026747);
         Ui.textCenter(ctx, Fonts.REGULAR, tr(hint), 435.0F, 228.0F, 7.0F, -4473925);
      }

      Ui.popScissor(ctx);
      if (this.maxScroll > 0.0F) {
         float bar = 63504.0F / (252.0F + this.maxScroll);
         Ui.rect(ctx, 631.0F, 94.0F + (252.0F - bar) * sc / this.maxScroll, 2.5F, bar, 1.2F, Colors.withAlpha(-8026747, 0.8F));
      }
   }

   private void drawTile(DrawContext ctx, CapeLibrary.Entry entry, float x, float y, float h) {
      int tint = sourceColor(entry);
      boolean picked = this.preview != null && this.preview.id().equals(entry.id());
      boolean worn = this.owner.isEnabled() && this.capes.texture.is(entry.id());
      if (h > 0.01F) {
         Ui.shadow(ctx, x, y + 3.0F, 89.5F, 98.0F, 9.0F, 12.0F, Colors.withAlpha(-16777216, 0.35F * h));
      }

      Ui.rect(ctx, x, y, 89.5F, 98.0F, 9.0F, Colors.lerp(-15000805, -14474461, h));
      Ui.gradV(ctx, x, y, 89.5F, 64.0F, 9.0F, Colors.withAlpha(tint, 0.16F + 0.08F * h), Colors.withAlpha(tint, 0.0F));
      CapeLibrary.Blend blend = this.capes.library.blend(entry.id());
      float sw = 30.0F + 2.0F * h;
      float sh = 48.0F + 3.2F * h;
      float sx = x + (89.5F - sw) / 2.0F;
      float sy = y + 9.0F - h;
      if (blend != null) {
         Ui.shadow(ctx, sx, sy + 3.0F, sw, sh, 2.0F, 7.0F, 1879048192);
         swatch(ctx, blend.base(), sx, sy, Math.round(sw), Math.round(sh), -1);
         if (blend.next() != null && blend.alpha() > 0.004F) {
            swatch(ctx, blend.next(), sx, sy, Math.round(sw), Math.round(sh), Math.round(blend.alpha() * 255.0F) << 24 | 16777215);
         }
      } else if (this.capes.library.failed(entry.id())) {
         Ui.icon(ctx, "close", x + 44.75F - 7.0F, y + 26.0F, 14.0F, -8026747);
      } else if (entry.id().equals("wifi_cape_vanilla")) {
         Ui.icon(ctx, "user", x + 44.75F - 9.0F, y + 24.0F, 18.0F, -8026747);
      } else {
         float spin = (float)(Frame.time() * 2.2 % 1.0);
         Ui.arc(ctx, x + 44.75F, y + 33.0F, 8.0F, 1.6F, spin, 0.3F, Colors.withAlpha(tint, 0.8F));
      }

      Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, entry.name(), 6.6F, 77.5F), x + 6.0F, y + 98.0F - 21.0F, 6.6F, -723724);
      String sub = entry.source() == CapeLibrary.Source.COMMUNITY && !entry.author().isEmpty() ? entry.author() : sourceLabel(entry);
      Ui.circle(ctx, x + 8.0F, y + 98.0F - 10.0F, 1.8F, tint);
      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, sub, 5.6F, 69.5F), x + 12.5F, y + 98.0F - 10.0F, 5.6F, -8026747);
      if (this.capes.library.animated(entry.id())) {
         float bw = Ui.width(Fonts.BOLD, "ANIM", 4.8F) + 7.0F;
         Ui.rect(ctx, x + 5.0F, y + 5.0F, bw, 9.0F, 4.5F, -1879048192);
         Ui.textCenter(ctx, Fonts.BOLD, "ANIM", x + 5.0F + bw / 2.0F, y + 9.5F, 4.8F, -723724);
      }

      if (worn) {
         Ui.circle(ctx, x + 89.5F - 10.0F, y + 10.0F, 6.0F, Theme.accent(0.0F));
         Ui.icon(ctx, "check", x + 89.5F - 13.5F, y + 6.5F, 7.0F, -15856114);
      }

      if (picked) {
         Ui.stroke(ctx, x, y, 89.5F, 98.0F, 9.0F, 1.4F, Theme.accent(0.0F));
         Ui.innerGlow(ctx, x, y, 89.5F, 98.0F, 9.0F, 6.0F, Colors.withAlpha(Theme.accent(0.0F), 0.25F));
      } else {
         Ui.stroke(ctx, x, y, 89.5F, 98.0F, 9.0F, 1.0F, Colors.lerp(385875967, 822083583, h));
      }
   }

   private void drawAddTile(DrawContext ctx, float x, float y, float h) {
      Ui.rect(ctx, x, y, 89.5F, 98.0F, 9.0F, Colors.lerp(184549375, 352321535, h));
      Ui.stroke(ctx, x, y, 89.5F, 98.0F, 9.0F, 1.0F, Colors.lerp(654311423, Colors.withAlpha(-19372, 0.7F), h));
      float cx = x + 44.75F;
      float cy = y + 36.0F;
      Ui.circleGlow(ctx, cx, cy, 10.0F, 14.0F, Colors.withAlpha(-19372, 0.12F + 0.15F * h));
      Ui.circle(ctx, cx, cy, 11.0F, Colors.lerp(587202559, Colors.withAlpha(-19372, 0.9F), h));
      Ui.icon(ctx, "plus", cx - 5.0F, cy - 5.0F, 10.0F, h > 0.5F ? -15856114 : -723724);
      Ui.textCenter(ctx, Fonts.BOLD, tr("add"), cx, y + 98.0F - 26.0F, 7.0F, -723724);
      Ui.textCenter(ctx, Fonts.REGULAR, tr("add_hint"), cx, y + 98.0F - 14.0F, 5.6F, -8026747);
   }

   static void swatch(DrawContext ctx, Identifier image, float x, float y, int w, int h, int argb) {
      Gui.region(ctx, image, Math.round(x), Math.round(y), w, h, 1.0F, 1.0F, 10, 16, 64, 32, argb);
   }

   private void pickFiles() {
      if (!this.picking) {
         this.picking = true;
         this.error = "";
         MinecraftClient client = MinecraftClient.getInstance();
         Thread thread = new Thread(() -> {
            String chosen = null;

            try {
               MemoryStack stack = MemoryStack.stackPush();

               try {
                  PointerBuffer filters = stack.mallocPointer(1);
                  filters.put(stack.UTF8("*.png")).flip();
                  chosen = TinyFileDialogs.tinyfd_openFileDialog(tr("add"), null, filters, "PNG", true);
               } catch (Throwable var7) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable var6) {
                        var7.addSuppressed(var6);
                     }
                  }

                  throw var7;
               }

               if (stack != null) {
                  stack.close();
               }
            } catch (Throwable var8) {
            }

            String result = chosen;
            client.execute(() -> {
               this.picking = false;
               if (result != null && !result.isBlank()) {
                  List<Path> files = new ArrayList();

                  for (String part : result.split("\\|")) {
                     if (!part.isBlank()) {
                        files.add(Path.of(part, new String[0]));
                     }
                  }

                  if (client.currentScreen == this) {
                     this.importFiles(files);
                  }
               }
            });
         }, "MoveVisuals cape picker");
         thread.setDaemon(true);
         thread.start();
      }
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      if (button != 0) {
         return false;
      }

      float mx = (float)(x - this.left) / this.scale;
      float my = (float)(y - this.top) / this.scale;
      float sx = 450.0F;
      if (Ui.hover(mx, my, sx, 18.0F, 176.0F, 22.0F)) {
         if (!this.search.isEmpty() && Ui.hover(mx, my, sx + 176.0F - 20.0F, 18.0F, 20.0F, 22.0F)) {
            this.search = "";
         }

         this.searchFocused = true;
         this.searchEdit.deselect();
         return true;
      } else {
         this.searchFocused = false;
         if (Ui.hover(mx, my, 14.0F, 16.0F, 26.0F, 26.0F)) {
            this.close();
            return true;
         }

         if (Ui.hover(mx, my, 244.0F, 60.0F, 382.0F, 24.0F)) {
            this.tab(
               CapeGalleryScreen.Tab.values()[Math.min(
                  CapeGalleryScreen.Tab.values().length - 1, (int)((mx - 244.0F) / (382.0F / CapeGalleryScreen.Tab.values().length))
               )]
            );
            return true;
         }

         if (this.canSend() && Ui.hover(mx, my, 204.0F, 338.0F, 24.0F, 24.0F)) {
            this.sendPreview();
            return true;
         }

         if (Ui.hover(mx, my, 14.0F, 338.0F, this.canSend() ? 184.0F : 214.0F, 24.0F) && this.preview != null) {
            this.capes.equip(this.preview.id(), this.owner);
            return true;
         }

         if (Ui.hover(mx, my, 244.0F, 94.0F, 382.0F, 252.0F)) {
            float rx = mx - 244.0F;
            float ry = my - 94.0F + this.scroll;
            int index = (int)(ry / 106.0F) * 4 + (int)(rx / 97.5F);
            if (rx % 97.5F < 89.5F && ry % 106.0F < 98.0F && index < this.visible.size()) {
               this.select((CapeLibrary.Entry)this.visible.get(index));
            }

            return true;
         } else {
            this.rotating = this.stage != null && Ui.hover(mx, my, 14.0F, 60.0F, 214.0F, 226.0F);
            return this.rotating;
         }
      }
   }

   @Override
   protected boolean onMouseDrag(double mx, double my, int button, double dx, double dy) {
      if (this.rotating && this.stage != null && button == 0) {
         float angle = (float)dx / this.scale * 0.8F;
         this.rotation = (this.rotation + angle) % 360.0F;
         this.stage.orbit(angle);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onMouseUp(double mx, double my, int button) {
      this.rotating = false;
      return true;
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      if (Double.isFinite(vertical) && Ui.hover((float)(x - this.left) / this.scale, (float)(y - this.top) / this.scale, 244.0F, 94.0F, 382.0F, 252.0F)) {
         this.scroll = Math.clamp(this.scroll - (float)vertical * 26.0F, 0.0F, this.maxScroll);
      }

      return true;
   }

   @Override
   protected boolean onKey(int key, int code, int mods) {
      if (this.searchFocused) {
         if (key != 256 && key != 257) {
            return this.searchEdit.handle(key, ctrl(mods), this.search, value -> {
               this.search = value;
               this.scroll = 0.0F;
            });
         }

         this.searchFocused = false;
         return true;
      } else if (key == 256) {
         this.close();
         return true;
      } else if (ctrl(mods) && key == 70) {
         this.searchFocused = true;
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onChar(String text) {
      if (!this.searchFocused) {
         return false;
      }

      this.searchEdit.insert(this.search, text, value -> {
         this.search = value;
         this.scroll = 0.0F;
      });
      return true;
   }

   @Override
   protected void onDropFiles(List<Path> files) {
      this.importFiles(files);
   }

   public void importFiles(List<Path> files) {
      CapeLibrary.Entry last = null;
      int rejected = 0;

      for (Path file : files) {
         try {
            last = this.capes.library.importFile(file);
         } catch (IOException | RuntimeException e) {
            rejected++;
         }
      }

      if (last != null) {
         this.search = "";
         this.tab(CapeGalleryScreen.Tab.ALL);
         this.select(last);
         this.scroll = Math.min(this.maxScroll, this.visible.indexOf(last) / 4 * 106.0F);
      }

      this.error = rejected == 0 ? "" : Lang.get("wifi.website.invalid_image");
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }

   public void removed() {
      if (this.stage != null) {
         this.stage.release();
      }

      super.removed();
   }

   @Environment(EnvType.CLIENT)
   private enum Tab {
      ALL,
      MINECRAFT,
      COMMUNITY,
      WIFI;

      boolean holds(CapeLibrary.Entry e) {
         return switch (this) {
            case ALL -> true;
            case MINECRAFT -> e.source() == CapeLibrary.Source.BUILTIN || e.source() == CapeLibrary.Source.MINECRAFT;
            case COMMUNITY -> e.source() == CapeLibrary.Source.COMMUNITY;
            case WIFI -> e.source() == CapeLibrary.Source.WIFI;
         };
      }

      String label() {
         return CapeGalleryScreen.tr(this.name().toLowerCase(Locale.ROOT));
      }
   }
}
