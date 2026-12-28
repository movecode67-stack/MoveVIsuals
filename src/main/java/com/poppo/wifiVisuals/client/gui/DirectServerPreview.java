package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.ServerPing;
import com.poppo.wifiVisuals.client.core.util.Lang;
import java.io.IOException;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.OrderedText;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.gui.screen.world.WorldIcon;
import net.minecraft.client.network.ServerInfo.ServerType;

@Environment(EnvType.CLIENT)
public final class DirectServerPreview implements AutoCloseable {
   public static final int HEIGHT = 36;
   private static final int ICON_SIZE = 32;
   private static final int TEXT_OFFSET = 35;
   private static final int[] PING_LIMITS = new int[]{150, 300, 600, 1000};
   private static final Identifier[] PING = bars("ping_");
   private static final Identifier[] PINGING = bars("pinging_");
   private static final Identifier UNREACHABLE = sprite("unreachable");
   private static final Identifier INCOMPATIBLE = sprite("incompatible");
   private static final long DEBOUNCE_MS = 400L;
   private static final long TIMEOUT_MS = 6000L;
   private static final int MAX_ICON_BYTES = 131072;
   private final MinecraftClient client;
   private final WorldIcon icon;
   private final int width;
   private String address = "";
   private Text status = ScreenTexts.EMPTY;
   private List<OrderedText> motd = List.of();
   private Text players = ScreenTexts.EMPTY;
   private long ping = -1L;
   private boolean incompatible;
   private long startAt;
   private DirectServerPreview.Request request;

   public DirectServerPreview(MinecraftClient client, int width) {
      this.client = client;
      this.width = width;
      this.icon = WorldIcon.forServer(client.getTextureManager(), "move-visuals/direct-connection");
   }

   public void setAddress(String input) {
      String next = input.strip();
      if (!this.address.equals(next)) {
         this.stopRequest();
         this.icon.destroy();
         this.address = next;
         this.players = ScreenTexts.EMPTY;
         this.motd = List.of();
         this.startAt = 0L;
         this.ping = -1L;
         this.incompatible = false;
         if (this.address.isEmpty()) {
            this.status = ScreenTexts.EMPTY;
         } else if (!ServerAddress.isValid(this.address)) {
            this.status = Lang.text("wifi.direct_connect.invalid").formatted(Formatting.field_1061);
         } else {
            this.status = Text.translatable("multiplayer.status.pinging");
            this.startAt = Util.getMeasuringTimeMs() + 400L;
         }
      }
   }

   public void tick() {
      long now = Util.getMeasuringTimeMs();
      if (this.startAt != 0L && now >= this.startAt) {
         this.startAt = 0L;
         DirectServerPreview.Request pending = new DirectServerPreview.Request(this.address, now + 6000L);
         this.request = pending;
         boolean nativeTransport = this.client.options.shouldUseNativeTransport();
         Util.getIoWorkerExecutor().execute(() -> pending.start(nativeTransport));
      }

      if (this.request != null) {
         if (this.request.ready) {
            this.request.pinger.tick();
         }

         if (this.request.completed || this.request.ready && this.request.failed || now >= this.request.deadline) {
            ServerInfo info = this.request.info;
            if (info.label != null && (this.request.completed || info.playerCountLabel != null && !ScreenTexts.EMPTY.equals(info.playerCountLabel))) {
               this.status = null;
               this.motd = this.client.textRenderer.wrapLines(info.label, Math.max(1, this.width - 35));
               this.incompatible = info.protocolVersion != this.request.protocol;
               this.players = (Text)(this.incompatible
                  ? info.version.copy().formatted(Formatting.field_1061)
                  : (info.playerCountLabel == null ? ScreenTexts.EMPTY : info.playerCountLabel));
               this.ping = info.ping;
               byte[] favicon = info.getFavicon();
               if (favicon != null && favicon.length <= 131072) {
                  try {
                     this.icon.load(NativeImage.read(favicon));
                  } catch (IOException | IllegalArgumentException var6) {
                  }
               }
            } else {
               this.status = Text.translatable("multiplayer.status.cannot_connect").formatted(Formatting.field_1061);
            }

            this.stopRequest();
         }
      }
   }

   public void render(DrawContext context, TextRenderer font, int centerX, int y, int mouseX, int mouseY) {
      if (!this.address.isEmpty()) {
         int x = centerX - this.width / 2;
         int textX = x + 35;
         int iconX = x + this.width - 10;
         int countX = iconX - 5 - font.getWidth(this.players);
         context.fill(x - 4, y - 3, x + this.width + 4, y + 35, 1426721290);
         context.fill(x - 4, y - 3, x + this.width + 4, y - 2, 553648127);
         context.fill(x - 4, y + 34, x + this.width + 4, y + 35, 905969664);
         Gui.texture(context, this.icon.getTextureId(), x, y, 32, 32, -1);
         context.drawTextWithShadow(font, font.trimToWidth(this.address, Math.max(0, countX - textX - 4)), textX, y + 1, -1);
         context.drawTextWithShadow(font, this.players, countX, y + 1, -8355712);
         if (this.status != null) {
            context.drawTextWithShadow(font, this.status, textX, y + 12, -8355712);
         } else {
            for (int i = 0; i < Math.min(this.motd.size(), 2); i++) {
               context.drawTextWithShadow(font, (OrderedText)this.motd.get(i), textX, y + 12 + i * 9, -8355712);
            }
         }

         boolean waiting = this.request != null || this.startAt != 0L;
         int bar = 0;

         while (bar < PING_LIMITS.length && this.ping >= PING_LIMITS[bar]) {
            bar++;
         }

         int cycle = (int)(Util.getMeasuringTimeMs() / 100L % 8L);
         Identifier symbol = this.incompatible
            ? INCOMPATIBLE
            : (waiting ? PINGING[Math.min(cycle, 8 - cycle)] : (this.ping < 0L ? UNREACHABLE : PING[4 - bar]));
         Gui.sprite(context, symbol, iconX, y, 10, 8);
         if (mouseX >= iconX && mouseX < iconX + 10 && mouseY >= y && mouseY < y + 8) {
            Text tooltip = (Text)(this.incompatible
               ? Text.translatable("multiplayer.status.incompatible")
               : (
                  this.status != null
                     ? this.status
                     : (
                        this.ping < 0L
                           ? Text.translatable("multiplayer.status.no_connection")
                           : Text.translatable("multiplayer.status.ping", new Object[]{this.ping})
                     )
               ));
            context.drawTooltip(font, tooltip, mouseX, mouseY);
         }
      }
   }

   private static Identifier[] bars(String type) {
      Identifier[] result = new Identifier[5];

      for (int i = 0; i < result.length; i++) {
         result[i] = sprite(type + (i + 1));
      }

      return result;
   }

   private static Identifier sprite(String name) {
      return Identifier.ofVanilla("server_list/" + name);
   }

   private void stopRequest() {
      if (this.request != null) {
         this.request.stop();
         this.request = null;
      }
   }

   public void close() {
      this.stopRequest();
      this.icon.close();
   }

   @Environment(EnvType.CLIENT)
   private static final class Request {
      private final MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
      private final ServerInfo info;
      private final int protocol;
      private final long deadline;
      private volatile boolean ready;
      private volatile boolean completed;
      private volatile boolean stopped;
      private boolean failed;

      private Request(String address, long deadline) {
         this.info = new ServerInfo(address, address, ServerType.field_45611);
         this.protocol = this.info.protocolVersion;
         this.info.ping = -1L;
         this.deadline = deadline;
      }

      private void start(boolean nativeTransport) {
         if (!this.stopped) {
            try {
               ServerPing.start(this.pinger, this.info, () -> this.completed = true, nativeTransport);
            } catch (IOException | RuntimeException ignored) {
               this.failed = true;
            } finally {
               this.ready = true;
               if (this.stopped) {
                  this.pinger.cancel();
               }
            }
         }
      }

      private void stop() {
         this.stopped = true;
         if (this.ready) {
            this.pinger.cancel();
         }
      }
   }
}
