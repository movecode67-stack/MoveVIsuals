package com.poppo.wifiVisuals.client.core.util;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.mixin.SourceInvoker;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.sound.SoundCategory;
import net.minecraft.client.sound.Source;
import net.minecraft.client.sound.OggAudioStream;
import net.minecraft.client.sound.StaticSound;

@Environment(EnvType.CLIENT)
public final class CustomSounds {
   private static final int VOICES = 6;
   private static final long MAX_BYTES = 8388608L;
   private static final Map<String, CustomSounds.Loaded> CACHE = new HashMap();
   private static final Map<Identifier, CustomSounds.Loaded> RESOURCES = new HashMap();
   public static final float MAX_BOOST = 3.0F;
   private static final Source[] SOURCES = new Source[6];
   private static int next;
   private static List<String> files = List.of();
   private static long lastScan;
   private static boolean readmeWritten;
   private static boolean broken;

   private CustomSounds() {
   }

   public static Path folder() {
      return FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("sounds");
   }

   public static List<String> files() {
      long now = System.currentTimeMillis();
      if (now - lastScan < 1000L) {
         return files;
      }

      lastScan = now;
      Path dir = ensureFolder();
      List<String> found = new ArrayList();
      if (dir != null) {
         try {
            Stream<Path> stream = Files.list(dir);

            try {
               stream.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0])).forEach(p -> {
                  String name = p.getFileName().toString();
                  String lower = name.toLowerCase(Locale.ROOT);
                  if (lower.endsWith(".ogg") || lower.endsWith(".wav")) {
                     found.add(name);
                  }
               });
            } catch (Throwable var8) {
               if (stream != null) {
                  try {
                     stream.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (stream != null) {
               stream.close();
            }
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.warn("Could not list {}", dir, e);
         }
      }

      found.sort(String.CASE_INSENSITIVE_ORDER);
      if (!found.equals(files)) {
         files = List.copyOf(found);
      }

      return files;
   }

   private static Path ensureFolder() {
      Path dir = folder();

      try {
         Files.createDirectories(dir, new FileAttribute[0]);
         if (!readmeWritten) {
            readmeWritten = true;
            Path readme = dir.resolve("README.txt");
            if (!Files.exists(readme, new LinkOption[0])) {
               Files.writeString(
                  readme,
                  "MoveVisuals - your own sounds\n\nPut .ogg (Vorbis) or .wav (PCM) files into this folder.\nIn the menu open Hit Sounds, set \"Sound\" (or \"Crit sound\") to \"Custom\" and pick the file.\nNew files show up within a second, no restart needed. Short sounds work best.\n\nMoveVisuals - wlasne dzwieki\n\nWrzuc tutaj pliki .ogg (Vorbis) albo .wav (PCM).\nW menu otworz Hit Sounds, ustaw \"Dzwiek\" (albo \"Dzwiek crita\") na \"Wlasny\" i wybierz plik.\nNowe pliki pojawiaja sie po sekundzie, bez restartu. Najlepiej dzialaja krotkie dzwieki.\n",
                  StandardCharsets.UTF_8,
                  new OpenOption[0]
               );
            }
         }

         return dir;
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.warn("Could not create {}", dir, e);
         return null;
      }
   }

   public static void openFolder() {
      Path dir = ensureFolder();
      if (dir != null) {
         try {
            Util.getOperatingSystem().open(dir);
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.warn("Could not open {}", dir, e);
         }
      }
   }

   public static void invalidate() {
      CACHE.clear();
      RESOURCES.clear();
      Arrays.fill(SOURCES, null);
      broken = false;
      Emotes.soundEngineStopped();
   }

   public static boolean play(String fileName, float pitch, float volume) {
      if (fileName != null && !fileName.isEmpty() && !broken) {
         try {
            CustomSounds.Loaded l = load(fileName);
            return l == null ? false : start(l, pitch, volume);
         } catch (Throwable t) {
            return disable(t);
         }
      } else {
         return false;
      }
   }

   public static boolean playResource(Identifier file, float pitch, float volume) {
      if (broken) {
         return false;
      }

      try {
         CustomSounds.Loaded l = (CustomSounds.Loaded)RESOURCES.get(file);
         if (l == null) {
            l = new CustomSounds.Loaded(readResource(file), 0L);
            RESOURCES.put(file, l);
         }

         return l.pcm == null ? false : start(l, pitch, volume);
      } catch (Throwable t) {
         return disable(t);
      }
   }

   private static boolean start(CustomSounds.Loaded l, float pitch, float volume) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (Scene.preview()) {
         if (Stage.muted()) {
            return true;
         }

         volume *= 0.6F;
      }

      float master = mc.options.getSoundVolume(SoundCategory.field_15250);
      if (!(volume <= 0.0F) && !(master <= 0.0F)) {
         StaticSound sound = at(l, volume);
         if (sound == null) {
            return false;
         }

         float gain = Math.min(1.0F, volume) * Math.min(1.0F, Mc.masterForOwnSources(mc));

         for (int attempt = 0; attempt < 2; attempt++) {
            int k = voice();
            if (k < 0) {
               return false;
            }

            Source source = SOURCES[k];
            source.stop();
            source.setBuffer(sound);
            source.setLooping(false);
            source.setRelative(true);
            source.disableAttenuation();
            source.setPosition(Vec3d.ZERO);
            source.setPitch(Math.max(0.25F, Math.min(4.0F, pitch)));
            source.setVolume(gain);
            source.play();
            if (source.isPlaying()) {
               return true;
            }

            forget(k);

            for (StaticSound old : l.byGain.values()) {
               try {
                  old.close();
               } catch (Throwable var13) {
               }
            }

            l.byGain.clear();
            sound = at(l, volume);
            if (sound == null) {
               return false;
            }
         }

         broken = true;
         WifiVisualsClient.LOGGER.warn("The mod's own audio sources stay silent here; its sounds are played through the game until the sound engine restarts");
         return false;
      } else {
         return true;
      }
   }

   private static boolean disable(Throwable t) {
      broken = true;
      WifiVisualsClient.LOGGER.warn("Custom sounds disabled until the sound engine restarts", t);
      return false;
   }

   private static StaticSound at(CustomSounds.Loaded l, float volume) {
      if (l.pcm == null) {
         return null;
      }

      int tenths = volume <= 1.0F ? 10 : Math.round(Math.min(3.0F, volume) * 10.0F);
      StaticSound s = (StaticSound)l.byGain.get(tenths);
      if (s == null) {
         ByteBuffer data = tenths == 10 ? l.pcm.data().duplicate() : louder(l.pcm, tenths / 10.0F);
         s = new StaticSound(data, l.pcm.format());
         l.byGain.put(tenths, s);
      }

      return s;
   }

   private static ByteBuffer louder(CustomSounds.Pcm pcm, float gain) {
      ByteOrder order = pcm.format().isBigEndian() ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN;
      ByteBuffer in = pcm.data().duplicate().order(order);
      in.rewind();
      int n = in.remaining() / 2;
      ByteBuffer out = ByteBuffer.allocateDirect(n * 2).order(order);
      float knee = 0.6F;

      for (int i = 0; i < n; i++) {
         float x = in.getShort(i * 2) / 32768.0F * gain;
         float a = Math.abs(x);
         if (a > 0.6F) {
            float over = (a - 0.6F) / 0.39999998F;
            a = 0.6F + 0.39999998F * (float)Math.tanh(over);
            x = Math.copySign(a, x);
         }

         out.putShort((short)Math.round(Math.max(-1.0F, Math.min(1.0F, x)) * 32767.0F));
      }

      out.flip();
      return out;
   }

   private static int voice() {
      for (int i = 0; i < 6; i++) {
         int k = (next + i) % 6;
         if (SOURCES[k] == null) {
            SOURCES[k] = SourceInvoker.wifi$create();
         }

         if (SOURCES[k] == null) {
            return -1;
         }

         if (SOURCES[k].isStopped()) {
            next = (k + 1) % 6;
            return k;
         }
      }

      int k = next;
      next = (next + 1) % 6;
      return k;
   }

   private static void forget(int k) {
      Source s = SOURCES[k];
      SOURCES[k] = null;
      if (s != null) {
         try {
            s.close();
         } catch (Throwable var3) {
         }
      }
   }

   private static CustomSounds.Loaded load(String fileName) {
      Path path = folder().resolve(fileName).normalize();
      if (path.startsWith(folder()) && Files.isRegularFile(path, new LinkOption[0])) {
         try {
            long modified = Files.getLastModifiedTime(path, new LinkOption[0]).toMillis();
            CustomSounds.Loaded cached = (CustomSounds.Loaded)CACHE.get(fileName);
            if (cached != null && cached.modified == modified) {
               return cached.pcm == null ? null : cached;
            } else if (Files.size(path) > 8388608L) {
               WifiVisualsClient.LOGGER.warn("Sound {} is too large (max 8 MB)", fileName);
               CACHE.put(fileName, new CustomSounds.Loaded(null, modified));
               return null;
            } else {
               CustomSounds.Pcm pcm = fileName.toLowerCase(Locale.ROOT).endsWith(".wav") ? readWav(path) : readOgg(path);
               CustomSounds.Loaded l = new CustomSounds.Loaded(pcm, modified);
               CACHE.put(fileName, l);
               return l;
            }
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.warn("Could not read sound {}", fileName, e);
            CACHE.put(fileName, new CustomSounds.Loaded(null, -1L));
            return null;
         }
      } else {
         return null;
      }
   }

   private static CustomSounds.Pcm readResource(Identifier file) {
      Optional<Resource> res = MinecraftClient.getInstance().getResourceManager().getResource(file);
      if (res.isEmpty()) {
         return null;
      }

      try {
         InputStream in = new BufferedInputStream(((Resource)res.get()).getInputStream());

         CustomSounds.Pcm var4;
         try {
            OggAudioStream stream = new OggAudioStream(in);

            try {
               var4 = new CustomSounds.Pcm(stream.readAll(), stream.getFormat());
            } catch (Throwable var8) {
               try {
                  stream.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }

               throw var8;
            }

            stream.close();
         } catch (Throwable var9) {
            try {
               in.close();
            } catch (Throwable var6) {
               var9.addSuppressed(var6);
            }

            throw var9;
         }

         in.close();
         return var4;
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.warn("Could not read sound {}", file, e);
         return null;
      }
   }

   private static CustomSounds.Pcm readOgg(Path path) throws IOException {
      InputStream in = new BufferedInputStream(Files.newInputStream(path, new OpenOption[0]));

      CustomSounds.Pcm var3;
      try {
         OggAudioStream stream = new OggAudioStream(in);

         try {
            var3 = new CustomSounds.Pcm(stream.readAll(), stream.getFormat());
         } catch (Throwable var7) {
            try {
               stream.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         stream.close();
      } catch (Throwable var8) {
         try {
            in.close();
         } catch (Throwable var5) {
            var8.addSuppressed(var5);
         }

         throw var8;
      }

      in.close();
      return var3;
   }

   private static CustomSounds.Pcm readWav(Path path) throws IOException {
      ByteBuffer in = ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN);
      if (in.remaining() >= 12 && in.getInt(0) == 1179011410 && in.getInt(8) == 1163280727) {
         int format = 0;
         int channels = 0;
         int rate = 0;
         int bits = 0;
         int pos = 12;

         while (pos + 8 <= in.limit()) {
            int id = in.getInt(pos);
            int size = in.getInt(pos + 4);
            int body = pos + 8;
            if (size < 0 || body + size > in.limit()) {
               size = in.limit() - body;
            }

            if (id == 544501094 && size >= 16) {
               format = in.getShort(body) & '\uffff';
               channels = in.getShort(body + 2) & '\uffff';
               rate = in.getInt(body + 4);
               bits = in.getShort(body + 14) & '\uffff';
               if (format == 65534 && size >= 26) {
                  format = in.getShort(body + 24) & '\uffff';
               }
            } else if (id == 1635017060) {
               if (channels >= 1 && channels <= 2 && rate >= 4000 && (format == 1 || format == 3)) {
                  int bytes = bits / 8;
                  if (bytes >= 1 && bytes <= 4 && (format != 3 || bytes == 4)) {
                     int samples = size / bytes;
                     ByteBuffer out = ByteBuffer.allocateDirect(samples * 2).order(ByteOrder.nativeOrder());

                     for (int i = 0; i < samples; i++) {
                        int o = body + i * bytes;
                        int v;
                        if (format == 3) {
                           v = Math.round(Math.max(-1.0F, Math.min(1.0F, in.getFloat(o))) * 32767.0F);
                        } else if (bytes == 1) {
                           v = (in.get(o) & 255) - 128 << 8;
                        } else if (bytes == 2) {
                           v = in.getShort(o);
                        } else if (bytes == 3) {
                           v = in.get(o + 2) << 8 | in.get(o + 1) & 255;
                        } else {
                           v = in.getInt(o) >> 16;
                        }

                        out.putShort((short)v);
                     }

                     out.flip();
                     return new CustomSounds.Pcm(out, new AudioFormat(rate, 16, channels, true, ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN));
                  }

                  throw new IOException("unsupported WAV bit depth " + bits);
               }

               throw new IOException("unsupported WAV format (use PCM, mono or stereo)");
            }

            pos = body + size + (size & 1);
         }

         throw new IOException("WAV file without audio data");
      } else {
         throw new IOException("not a WAV file");
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Loaded {
      final CustomSounds.Pcm pcm;
      final long modified;
      final Map<Integer, StaticSound> byGain = new HashMap();

      Loaded(CustomSounds.Pcm pcm, long modified) {
         this.pcm = pcm;
         this.modified = modified;
      }
   }

   @Environment(EnvType.CLIENT)
   private record Pcm(ByteBuffer data, AudioFormat format) {
   }
}
