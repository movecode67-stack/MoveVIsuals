package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.PinnedServers;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.network.ServerInfo.ResourcePackPolicy;
import net.minecraft.client.network.ServerInfo.ServerType;

@Environment(EnvType.CLIENT)
public final class PinnedServerList extends ServerList {
   private static final String OFFICIAL_ADDRESS_SHA256 = "da287e54ea4f41779214bb22a9f66509f20a73b8c775212fa498cf2207805c9f";
   public static final String OFFICIAL_ADDRESS = loadVerifiedAddress();
   private static final String OFFICIAL_NAME = "Wificraft";
   private final PinnedServerList.BuiltInServer pinned = new PinnedServerList.BuiltInServer();
   private List<PinnedServers.Pinned> website = List.of();

   public PinnedServerList(MinecraftClient client) {
      super(client);
   }

   public boolean isPinned(ServerInfo info) {
      return info == this.pinned || info instanceof PinnedServers.Pinned;
   }

   public static boolean isBuiltIn(ServerInfo info) {
      return info instanceof PinnedServerList.BuiltInServer;
   }

   private static String loadVerifiedAddress() {
      try {
         label49: {
            InputStream input = PinnedServerList.class.getResourceAsStream("/META-INF/wificraft-pin-address.txt");

            String var4;
            label44: {
               try {
                  if (input != null) {
                     byte[] resource = input.readNBytes(65);
                     if (resource.length <= 64) {
                        String address = new String(resource, StandardCharsets.UTF_8).strip();
                        byte[] actual = MessageDigest.getInstance("SHA-256").digest(address.getBytes(StandardCharsets.UTF_8));
                        if (HexFormat.of().formatHex(actual).equals("da287e54ea4f41779214bb22a9f66509f20a73b8c775212fa498cf2207805c9f")) {
                           var4 = address;
                           break label44;
                        }
                     }
                  }
               } catch (Throwable var6) {
                  if (input != null) {
                     try {
                        input.close();
                     } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                     }
                  }

                  throw var6;
               }

               if (input != null) {
                  input.close();
               }
               break label49;
            }

            if (input != null) {
               input.close();
            }

            return var4;
         }
      } catch (IOException | NoSuchAlgorithmException e) {
         WifiVisualsClient.LOGGER.debug("Unable to read or verify the official Wificraft address", e);
      }

      WifiVisualsClient.LOGGER.warn("The official Wificraft address failed its integrity check");
      return "";
   }

   public static void restoreOfficialIdentity(ServerInfo info) {
      if (isBuiltIn(info)) {
         info.name = "Wificraft";
         info.address = OFFICIAL_ADDRESS;
      }
   }

   public void loadFile() {
      super.loadFile();
      this.website = PinnedServers.activePins();
   }

   public int fixedRows() {
      return 1 + this.website.size();
   }

   public ServerInfo get(int index) {
      if (index == 0) {
         restoreOfficialIdentity(this.pinned);
         return this.pinned;
      } else {
         return index < this.fixedRows() ? (ServerInfo)this.website.get(index - 1) : super.get(index - this.fixedRows());
      }
   }

   public int size() {
      return this.fixedRows() + super.size();
   }

   public void add(ServerInfo info, boolean hidden) {
      if (!isBuiltIn(info) && !this.isPinned(info)) {
         super.add(info, hidden);
      }
   }

   public void remove(ServerInfo info) {
      if (!isBuiltIn(info) && !this.isPinned(info)) {
         super.remove(info);
      }
   }

   public void set(int index, ServerInfo info) {
      if (index >= this.fixedRows() && !isBuiltIn(info) && !this.isPinned(info)) {
         super.set(index - this.fixedRows(), info);
      }
   }

   public void swapEntries(int a, int b) {
      int offset = this.fixedRows();
      if (a >= offset && b >= offset) {
         ServerInfo first = this.get(a);
         ServerInfo second = this.get(b);
         super.set(a - offset, second);
         super.set(b - offset, first);
         this.saveFile();
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class BuiltInServer extends ServerInfo {
      private BuiltInServer() {
         super("Wificraft", PinnedServerList.OFFICIAL_ADDRESS, ServerType.field_45611);
      }

      public ResourcePackPolicy getResourcePackPolicy() {
         return ResourcePackPolicy.ENABLED;
      }
   }
}
