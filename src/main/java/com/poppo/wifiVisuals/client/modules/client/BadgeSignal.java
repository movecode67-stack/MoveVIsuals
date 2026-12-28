package com.poppo.wifiVisuals.client.modules.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class BadgeSignal {
   static final long OFF = 1500L;
   static final long EVERY = 18000L;
   static final long SPREAD = 6000L;
   static final long FIRST = 3000L;
   static final long MIN_OFF = 500L;
   static final long MAX_OFF = 4500L;
   static final int MAX_PLAYERS = 4096;
   private final Map<UUID, BadgeSignal.Seen> players = new ConcurrentHashMap();
   private long nextBlink;
   private long blinkEnd;
   private boolean blinking;

   boolean blinkOff(boolean marking, long now, long jitter) {
      if (!marking) {
         this.restart();
         return false;
      }

      if (this.nextBlink == 0L) {
         this.nextBlink = now + 3000L;
      }

      if (this.blinking) {
         if (now >= this.blinkEnd) {
            this.blinking = false;
            this.nextBlink = now + 18000L + jitter;
         }
      } else if (now >= this.nextBlink) {
         this.blinking = true;
         this.blinkEnd = now + 1500L;
      }

      return this.blinking;
   }

   void restart() {
      this.blinking = false;
      this.nextBlink = 0L;
   }

   boolean observe(UUID id, boolean on, long now) {
      BadgeSignal.Seen seen = (BadgeSignal.Seen)this.players.get(id);
      if (seen == null) {
         if (this.players.size() >= 4096) {
            return false;
         }

         seen = new BadgeSignal.Seen();
         seen.on = on;
         seen.offSince = on ? -1L : now;
         this.players.put(id, seen);
         return false;
      } else {
         if (seen.on && !on) {
            seen.offSince = now;
         } else if (!seen.on && on) {
            long off = seen.offSince < 0L ? -1L : now - seen.offSince;
            if (off >= 500L && off <= 4500L) {
               seen.user = true;
            }

            seen.offSince = -1L;
         } else if (!on && seen.user && seen.offSince >= 0L && now - seen.offSince > 4500L) {
            seen.user = false;
         }

         seen.on = on;
         return seen.user;
      }
   }

   boolean user(UUID id) {
      BadgeSignal.Seen seen = id == null ? null : (BadgeSignal.Seen)this.players.get(id);
      return seen != null && seen.user;
   }

   void clear() {
      this.players.clear();
      this.restart();
   }

   @Environment(EnvType.CLIENT)
   private static final class Seen {
      boolean on;
      boolean user;
      long offSince = -1L;
   }
}
