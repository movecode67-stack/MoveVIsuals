package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.ServerTickRate;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;

@Environment(EnvType.CLIENT)
public final class HudReadout extends HudModule {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private static final Identifier SERVER_ICON = WifiVisualsClient.id("dynamic/hud_server");
   private static final float FONT = 7.4F;
   private static final float ICON_WIDTH = 14.0F;
   private static final float SERVER_TEXT_HEIGHT = 12.0F;
   private static final float ICON_GAP = 4.0F;
   private final HudReadout.Kind kind;
   public final BoolSetting icon;
   public final NumberSetting iconSize;
   public final ModeSetting iconPosition;
   private byte[] favicon;
   private boolean iconLoaded;
   private String shown = "";

   public HudReadout(HudReadout.Kind kind) {
      super(kind.moduleId, kind.icon, 0, 6.0F, 31 + kind.ordinal() * 21);
      if (kind != HudReadout.Kind.SERVER) {
         this.usePanelStyle();
      }

      this.kind = kind;
      this.icon = this.add(new BoolSetting("icon", kind != HudReadout.Kind.SERVER).section("wifi.section.content"));
      this.iconSize = kind == HudReadout.Kind.SERVER ? this.add(new NumberSetting("icon_size", 10.0, 6.0, 18.0, 1.0)).visibleIf(this.icon::on) : null;
      this.iconPosition = kind == HudReadout.Kind.SERVER
         ? this.add(new ModeSetting("icon_position", "server_icon_left", "server_icon_left", "server_icon_right", "server_icon_above", "server_icon_below"))
            .visibleIf(this.icon::on)
         : null;
   }

   public static int latency() {
      if (mc.getNetworkHandler() != null && mc.player != null) {
         PlayerListEntry player = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
         if (player != null) {
            return player.getLatency();
         }
      }

      return mc.isInSingleplayer() ? 0 : -1;
   }

   public static String time() {
      return LocalTime.now().format(TIME);
   }

   public static String serverAddress() {
      ServerInfo info = currentServer();
      if (info != null && info.address != null && !info.address.isBlank()) {
         return info.address.strip();
      } else if (mc.isInSingleplayer()) {
         return Lang.get("wifi.hud.singleplayer");
      } else {
         ClientPlayNetworkHandler handler = mc.getNetworkHandler();
         if (handler != null && handler.getConnection().getAddress() instanceof InetSocketAddress address) {
            String host = address.getAddress() == null ? address.getHostString() : address.getAddress().getHostAddress();
            return address.getPort() == 25565 ? host : (host.contains(":") ? "[" + host + "]" : host) + ":" + address.getPort();
         } else {
            return Lang.get("wifi.hud.multiplayer");
         }
      }
   }

   private static ServerInfo currentServer() {
      ServerInfo entry = mc.getCurrentServerEntry();
      ClientPlayNetworkHandler handler = mc.getNetworkHandler();
      return entry != null ? entry : (handler == null ? null : handler.getServerInfo());
   }

   public static String value(HudReadout.Kind kind, boolean editor) {
      return switch (kind) {
         case PING -> {
            int ping = latency();
            yield ping < 0 ? (editor ? "32 ms" : "— ms") : ping + " ms";
         }
         case FPS -> mc.getCurrentFps() + " FPS";
         case TPS -> {
            float tps = ServerTickRate.estimate(mc.world);
            if (!Float.isFinite(tps)) {
               yield editor ? "20.0 TPS" : "— TPS";
            } else {
               int tenths = Math.round(tps * 10.0F);
               yield tenths / 10 + "." + tenths % 10 + " TPS";
            }
         }
         case NICK -> mc.getSession().getUsername();
         case TIME -> time();
         case SERVER -> editor && currentServer() == null && mc.getNetworkHandler() == null ? "192.0.2.10:25565" : serverAddress();
      };
   }

   public float contentWidth(String value) {
      if (this.kind != HudReadout.Kind.SERVER) {
         return measure(this.kind, value, this.icon.on());
      } else {
         float text = measure(this.kind, value, false);
         if (!this.icon.on()) {
            return text;
         } else {
            return this.stackedIcon() ? Math.max(text, this.iconSize.f()) : text + this.iconSize.f() + 4.0F;
         }
      }
   }

   public float contentHeight() {
      if (this.kind == HudReadout.Kind.SERVER && this.icon.on()) {
         return this.stackedIcon() ? 16.0F + this.iconSize.f() : Math.max(12.0F, this.iconSize.f());
      } else {
         return 12.0F;
      }
   }

   private boolean stackedIcon() {
      return this.iconPosition.is("server_icon_above") || this.iconPosition.is("server_icon_below");
   }

   public String slot() {
      return this.kind.slot;
   }

   public static float measure(HudReadout.Kind kind, String value, boolean icon) {
      float w = kind == HudReadout.Kind.SERVER ? mc.textRenderer.getWidth(value) : Ui.width(Fonts.BOLD, value, 7.4F);
      return w + (icon ? 14.0F : 0.0F);
   }

   public void drawContent(DrawContext ctx, String value, float x, float cy) {
      if (this.kind == HudReadout.Kind.SERVER && this.icon.on()) {
         this.updateIcon();
         int s = this.iconSize.i();
         float textWidth = measure(this.kind, value, false);
         float textX = x;
         float textY = cy;
         float iconX = x;
         float iconY = cy - s * 0.5F;
         if (this.stackedIcon()) {
            float w = Math.max(s, textWidth);
            textX += (w - textWidth) / 2.0F;
            iconX += (w - s) / 2.0F;
            float top = cy - this.contentHeight() / 2.0F;
            boolean above = this.iconPosition.is("server_icon_above");
            iconY = above ? top : top + 12.0F + 4.0F;
            textY = top + 6.0F + (above ? s + 4.0F : 0.0F);
         } else if (this.iconPosition.is("server_icon_right")) {
            iconX += textWidth + 4.0F;
         } else {
            textX += s + 4.0F;
         }

         if (this.iconLoaded) {
            Gui.texture(ctx, SERVER_ICON, Math.round(iconX), Math.round(iconY), s, s, (int)(Ui.alpha() * 255.0F) << 24 | 16777215);
         } else {
            Ui.icon(ctx, this.kind.icon, iconX, iconY, s, Theme.accent(0.1F));
         }

         drawValue(ctx, this.kind, value, textX, textY, false);
      } else {
         drawValue(ctx, this.kind, value, x, cy, this.icon.on());
      }
   }

   public static void drawValue(DrawContext ctx, HudReadout.Kind kind, String value, float x, float cy, boolean icon) {
      if (icon) {
         Ui.icon(ctx, kind.icon, x, cy - 4.5F, 9.0F, Theme.accent(0.1F));
         x += 14.0F;
      }

      if (kind == HudReadout.Kind.SERVER) {
         int a = Math.round(Ui.alpha() * 255.0F);
         if (a >= 5) {
            ctx.drawTextWithShadow(mc.textRenderer, value, Math.round(x), Math.round(cy - 4.0F), a << 24 | 16777215);
         }
      } else {
         Ui.textMid(ctx, Fonts.BOLD, value, x, cy, 7.4F, -1184275);
      }
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      this.shown = value(this.kind, editor);
      float w = this.contentWidth(this.shown);
      this.size(w + (this.kind == HudReadout.Kind.SERVER ? 0.0F : 14.0F), this.kind == HudReadout.Kind.SERVER ? this.contentHeight() + 2.0F : 18.0F);
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      if (this.kind == HudReadout.Kind.SERVER) {
         this.drawContent(ctx, this.shown, 0.0F, this.height * 0.5F);
      } else {
         Glass.panel(ctx, 0.0F, 0.0F, this.width, this.height, 7.0F);
         this.drawContent(ctx, this.shown, 7.0F, 9.0F);
      }
   }

   @Override
   public void onTick() {
      if (this.kind == HudReadout.Kind.SERVER && (!this.icon.on() || currentServer() == null)) {
         this.clearIcon();
      }
   }

   @Override
   public void onDisable() {
      if (this.kind == HudReadout.Kind.SERVER) {
         this.clearIcon();
      }
   }

   private void updateIcon() {
      ServerInfo entry = currentServer();
      byte[] data = entry == null ? null : entry.getFavicon();
      if (!Arrays.equals(data, this.favicon)) {
         this.clearIcon();
         this.favicon = data == null ? null : (byte[])data.clone();
         if (data != null && data.length <= 65536) {
            NativeImage image = null;

            try {
               if (ServerInfo.validateFavicon(data) == null) {
                  return;
               }

               image = NativeImage.read(data);
               if (image.getWidth() != 64 || image.getHeight() != 64) {
                  image.close();
                  return;
               }

               Mc.registerLinearTexture(SERVER_ICON, image, "HUD server icon");
               this.iconLoaded = true;
            } catch (IOException | RuntimeException ignored) {
               if (image != null) {
                  image.close();
               }
            }
         }
      }
   }

   private void clearIcon() {
      if (this.iconLoaded) {
         mc.getTextureManager().destroyTexture(SERVER_ICON);
      }

      this.favicon = null;
      this.iconLoaded = false;
   }

   @Environment(EnvType.CLIENT)
   public enum Kind {
      PING("hud_ping", "ping", "wifi"),
      FPS("hud_fps", "fps", "monitor"),
      TPS("hud_tps", "tps", "gauge"),
      NICK("hud_nick", "nick", "user"),
      TIME("hud_time", "clock", "clock"),
      SERVER("server_ip", "server", "cloud");

      public final String moduleId;
      public final String slot;
      public final String icon;

      Kind(String moduleId, String slot, String icon) {
         this.moduleId = moduleId;
         this.slot = slot;
         this.icon = icon;
      }
   }
}
