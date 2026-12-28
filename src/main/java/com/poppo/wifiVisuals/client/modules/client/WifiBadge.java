package com.poppo.wifiVisuals.client.modules.client;

import com.google.common.collect.MapMaker;
import com.poppo.wifiVisuals.client.compat.UserMark;
import com.poppo.wifiVisuals.client.core.FlyPlayers;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

@Environment(EnvType.CLIENT)
public final class WifiBadge {
   public static final int FLAG = 128;
   private static final Pattern NICK = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final BadgeSignal SIGNAL = new BadgeSignal();
   private static final Map<UUID, String> NAMES = new ConcurrentHashMap();
   private static final Map<Text, WifiBadge.Mark> SEEN = new MapMaker().weakKeys().makeMap();
   private static volatile int cacheGeneration;
   private static volatile int namesVersion;
   private static final String FLY_GLYPH = "\ue8f7";
   private static volatile boolean sentFlag;
   private static volatile boolean blinking;
   private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

   private WifiBadge() {
   }

   public static boolean broadcasting() {
      return true;
   }

   public static int markOptions(int parts) {
      boolean flag = broadcasting() && !blinking;
      sentFlag = flag;
      return flag ? parts | 128 : parts & -129;
   }

   public static void tick(MinecraftClient client) {
      if (client.world != null) {
         long now = Util.getMeasuringTimeMs();
         blinking = SIGNAL.blinkOff(broadcasting(), now, ThreadLocalRandom.current().nextLong(6000L));

         for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
            if (player != client.player) {
               UUID id = player.getUuid();
               boolean user = SIGNAL.observe(id, (UserMark.modelParts(player) & 128) != 0, now);
               String nick = player.getName().getString();
               if (user && NICK.matcher(nick).matches()) {
                  String lower = nick.toLowerCase(Locale.ROOT);
                  if (!lower.equals(NAMES.put(id, lower))) {
                     namesVersion++;
                  }
               } else if (NAMES.remove(id) != null) {
                  namesVersion++;
               }
            }
         }

         resyncIfChanged();
      }
   }

   public static void clear() {
      SIGNAL.clear();
      blinking = false;
      if (!NAMES.isEmpty()) {
         NAMES.clear();
         namesVersion++;
      }
   }

   private static void resyncIfChanged() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player != null && (broadcasting() && !blinking) != sentFlag) {
         client.options.sendClientSettings();
      }
   }

   public static boolean has(UUID id) {
      if (id == null) {
         return false;
      }

      MinecraftClient client = MinecraftClient.getInstance();
      return client.player != null && id.equals(client.player.getUuid()) ? broadcasting() : SIGNAL.user(id);
   }

   public static Text decorate(Text name, PlayerEntity player) {
      return name == null
         ? name
         : (has(player.getUuid()) ? WifiBadge.Mark.WIFI : (FlyPlayers.has(player.getName().getString()) ? WifiBadge.Mark.FLY : WifiBadge.Mark.NONE))
            .on(name);
   }

   public static Text decorateEntry(Text name, UUID id, String profileName) {
      if (name == null) {
         return name;
      }

      boolean madeUp = profileName == null || !NICK.matcher(profileName).matches();
      return (has(id) ? WifiBadge.Mark.WIFI : (madeUp ? named(name) : (FlyPlayers.has(profileName) ? WifiBadge.Mark.FLY : WifiBadge.Mark.NONE))).on(name);
   }

   private static WifiBadge.Mark named(Text name) {
      MinecraftClient client = MinecraftClient.getInstance();
      String self = broadcasting() && client.getSession() != null ? client.getSession().getUsername() : "";
      int generation = (namesVersion * 31 + FlyPlayers.version()) * 31 + self.hashCode();
      if (generation != cacheGeneration || SEEN.size() > 512) {
         SEEN.clear();
         cacheGeneration = generation;
      }

      WifiBadge.Mark known = (WifiBadge.Mark)SEEN.get(name);
      if (known != null) {
         return known;
      }

      String lower = fold(name.getString());
      WifiBadge.Mark found = lower.length() < 3
         ? WifiBadge.Mark.NONE
         : (
            !containsNick(lower, self) && !containsAny(lower, NAMES.values())
               ? (containsAny(lower, FlyPlayers.nicks()) ? WifiBadge.Mark.FLY : WifiBadge.Mark.NONE)
               : WifiBadge.Mark.WIFI
         );
      SEEN.put(name, found);
      return found;
   }

   private static boolean containsAny(String text, Iterable<String> nicks) {
      for (String nick : nicks) {
         if (containsNick(text, nick)) {
            return true;
         }
      }

      return false;
   }

   static boolean containsNick(String text, String nick) {
      if (nick != null && nick.length() >= 3) {
         String wanted = nick.toLowerCase(Locale.ROOT);

         for (int at = text.indexOf(wanted); at >= 0; at = text.indexOf(wanted, at + 1)) {
            int end = at + wanted.length();
            if ((at == 0 || !nickChar(text.charAt(at - 1))) && (end == text.length() || !nickChar(text.charAt(end)))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   static String fold(String text) {
      StringBuilder out = new StringBuilder(text.length());

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         int small = c > 127 ? "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ".indexOf(c) : -1;
         out.append(small >= 0 ? (char)(97 + small) : Character.toLowerCase(c));
      }

      return out.toString();
   }

   private static boolean nickChar(char c) {
      return c == '_' || c >= '0' && c <= '9' || c >= 'a' && c <= 'z';
   }

   @Environment(EnvType.CLIENT)
   private enum Mark {
      NONE,
      WIFI,
      FLY;

      Text on(Text name) {
         return (Text)(this != NONE && (this != FLY || !name.getString().contains("\ue8f7"))
            ? Text.empty().append(this == WIFI ? UserMark.badge() : UserMark.flyBadge()).append(" ").append(name)
            : name);
      }
   }
}
