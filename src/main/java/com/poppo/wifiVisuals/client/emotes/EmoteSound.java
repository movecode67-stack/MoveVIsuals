package com.poppo.wifiVisuals.client.emotes;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.EmoteMusic;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;

@Environment(EnvType.CLIENT)
final class EmoteSound {
   private static final Map<String, Integer> BUFFERS = new HashMap();
   private static final Map<String, Integer> SOURCES = new HashMap();
   private static boolean broken;

   private EmoteSound() {
   }

   static void invalidate() {
      BUFFERS.clear();
      SOURCES.clear();
      broken = false;
   }

   static void play(String who, EmoteClip clip, double seconds, float volume) {
      if (!broken && ALC10.alcGetCurrentContext() != 0L) {
         Path file = EmoteMusic.file(clip.id);
         if (file != null) {
            float gain = volume * Math.min(1.0F, Mc.masterForOwnSources(MinecraftClient.getInstance()));

            try {
               Integer src = (Integer)SOURCES.get(who);
               if (src == null) {
                  String key = file.getFileName().toString();
                  Integer buf = (Integer)BUFFERS.get(key);
                  if (buf == null) {
                     buf = load(file, clip);
                     BUFFERS.put(key, buf);
                  }

                  if (buf == 0) {
                     return;
                  }

                  AL10.alGetError();
                  src = AL10.alGenSources();
                  if (AL10.alGetError() != 0) {
                     return;
                  }

                  SOURCES.put(who, src);
                  AL10.alSourcei(src, 4105, buf);
                  AL10.alSourcei(src, 4103, 1);
                  AL10.alSourcei(src, 514, 1);
                  AL10.alSource3f(src, 4100, 0.0F, 0.0F, 0.0F);
                  AL10.alSourcef(src, 4129, 0.0F);
                  double at = seconds < clip.intro ? seconds : clip.intro + (seconds - clip.intro) % clip.loop;
                  AL10.alSourcef(src, 4132, (float)Math.max(0.0, at));
                  AL10.alSourcef(src, 4106, gain);
                  AL10.alSourcePlay(src);
                  if (AL10.alGetError() != 0) {
                     throw new IllegalStateException("OpenAL");
                  }
               } else {
                  AL10.alSourcef(src, 4106, gain);
               }
            } catch (Throwable t) {
               broken = true;
               WifiVisualsClient.LOGGER.warn("Emote music is off until the sound engine restarts", t);
            }
         }
      }
   }

   static void stop(String who) {
      Integer src = (Integer)SOURCES.remove(who);
      if (src != null) {
         try {
            if (ALC10.alcGetCurrentContext() == 0L) {
               return;
            }

            AL10.alSourceStop(src);
            AL10.alDeleteSources(src);
         } catch (Throwable var3) {
         }
      }
   }

   static void keepOnly(Set<String> who) {
      for (String k : new ArrayList(SOURCES.keySet())) {
         if (!who.contains(k)) {
            stop(k);
         }
      }
   }

   private static int load(Path file, EmoteClip clip) {
      try {
         byte[] raw = Files.readAllBytes(file);
         ByteBuffer h = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
         if (raw.length >= 48 && h.getInt(0) == 1179208009 && h.getInt(36) == 1635017060 && h.getShort(20) == 1 && h.getShort(34) == 16) {
            int channels = h.getShort(22);
            int rate = h.getInt(24);
            int bytes = Math.min(h.getInt(40), raw.length - 44) / (2 * channels) * 2 * channels;
            if (channels >= 1 && channels <= 2 && rate >= 8000 && rate <= 48000 && bytes > 0) {
               ByteBuffer data = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());

               for (int i = 0; i < bytes; i += 2) {
                  data.putShort(h.getShort(44 + i));
               }

               data.flip();
               AL10.alGetError();
               int buf = AL10.alGenBuffers();
               AL10.alBufferData(buf, channels == 1 ? 4353 : 4355, data, rate);
               if (AL10.alGetError() != 0) {
                  return 0;
               }

               int n = bytes / (2 * channels);
               int from = Math.min(n - 1, Math.round(clip.intro * rate));
               int to = Math.min(n, Math.round((clip.intro + clip.loop) * rate));
               if (AL10.alIsExtensionPresent("AL_SOFT_loop_points") && to > from) {
                  AL11.alBufferiv(buf, 8213, new int[]{from, to});
                  AL10.alGetError();
               }

               return buf;
            } else {
               return 0;
            }
         } else {
            return 0;
         }
      } catch (Exception e) {
         WifiVisualsClient.LOGGER.warn("Could not read emote music {}", file, e);
         return 0;
      }
   }
}
