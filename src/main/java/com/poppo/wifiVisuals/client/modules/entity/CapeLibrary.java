package com.poppo.wifiVisuals.client.modules.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Lang;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.net.ssl.HttpsURLConnection;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Util;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

@Environment(EnvType.CLIENT)
public final class CapeLibrary {
   public static final String VANILLA = "wifi_cape_vanilla";
   public static final String LEGACY = "wifi_cape_local";
   private static final int COMMUNITY_BYTES = 262144;
   private static final int COMMUNITY_FRAMES = 16;
   private static final int COMMUNITY_PIXELS = 131072;
   public static final int MAX_FRAMES = 32;
   public static final int DEFAULT_FRAMETIME = 100;
   public static final int MIN_FRAMETIME = 50;
   public static final int MAX_FRAMETIME = 1000;
   public static final int MAX_WIDTH = 1024;
   public static final int MAX_PIXELS = 2097152;
   public static final String FRAMETIME_KEY = "WiFiVisuals-Frametime";
   private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("move-visuals");
   private static final Path OWN = ROOT.resolve("capes/own");
   private static final Path COMMUNITY = ROOT.resolve("capes/community");
   private static final Path WIFI = ROOT.resolve("capes/wifi");
   private static final Path MINECRAFT = ROOT.resolve("capes/minecraft");
   private static final URI SITE = URI.create("http://off.invalid/");
   private static final URI MOJANG = URI.create("https://textures.minecraft.net/texture/");
   private static final Pattern MINECRAFT_ID = Pattern.compile("minecraft_([a-z0-9_]{1,40})");
   private static final Pattern MOJANG_TEXTURE = Pattern.compile("[0-9a-f]{40,64}");
   private static final List<String> BUILTIN = List.of("vanilla");
   private static final Pattern CUSTOM = Pattern.compile("(?:own|community)_[a-f0-9]{64}");
   private static final Pattern DOWNLOAD = Pattern.compile("/?downloads/community/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_.%-]+\\.png");
   private static final Pattern DECODED = Pattern.compile("/downloads/community/(?:[\\p{L}\\p{N} _.-]+/)*[\\p{L}\\p{N} _.-]+\\.png");
   private static final int PNG_LIMIT = 2097152;
   private static final long PNG_SIGNATURE = -8552249625308161526L;
   private static final ExecutorService NETWORK = Executors.newFixedThreadPool(2, task -> {
      Thread thread = new Thread(task, "MoveVisuals cape gallery");
      thread.setDaemon(true);
      return thread;
   });
   private final Map<String, CapeLibrary.Entry> entries = new LinkedHashMap();
   private final Map<String, CapeLibrary.Cape> textures = new HashMap();
   private final Set<String> pending = new HashSet();
   private final Set<String> failed = new HashSet();
   private List<CapeLibrary.Entry> snapshot;
   private boolean indexed;
   private boolean updating;
   private boolean offline;
   private long refreshed;
   private long asked;
   private int catalogVersion;

   static CapeLibrary.Step step(long millis, int frametime, int frames) {
      long index = Math.floorDiv(millis, frametime);
      float t = (float)(millis - index * frametime) / frametime;
      int a = (int)Math.floorMod(index, frames);
      int b = (a + 1) % frames;
      return t < 0.5F ? new CapeLibrary.Step(a, b, t) : new CapeLibrary.Step(b, a, 1.0F - t);
   }

   public CapeLibrary() {
      for (String id : BUILTIN) {
         String key = "wifi_cape_" + id;
         this.entries.put(key, new CapeLibrary.Entry(key, "", CapeLibrary.Source.BUILTIN, null, null, null, ""));
      }

      this.loadMinecraft();
   }

   public static boolean validId(String id) {
      return id != null
         && (
            id.equals("wifi_cape_local")
               || CUSTOM.matcher(id).matches()
               || MINECRAFT_ID.matcher(id).matches()
               || id.startsWith("wifi_cape_") && BUILTIN.contains(id.substring("wifi_cape_".length()))
         );
   }

   private void loadMinecraft() {
      try {
         InputStream input = CapeLibrary.class.getResourceAsStream("/assets/move-visuals/capes/minecraft.json");

         label60: {
            try {
               if (input == null) {
                  break label60;
               }

               for (JsonElement element : JsonParser.parseString(new String(limited(input, 262144), StandardCharsets.UTF_8)).getAsJsonArray()) {
                  if (element instanceof JsonObject item) {
                     this.addMinecraft(string(item, "id"), string(item, "name"), string(item, "texture"));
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

            return;
         }

         if (input != null) {
            input.close();
         }
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.debug("Could not read the Minecraft cape list", e);
      }
   }

   private void addMinecraft(String id, String name, String texture) {
      Matcher slug = MINECRAFT_ID.matcher(id);
      if (slug.matches() && MOJANG_TEXTURE.matcher(texture).matches() && !name.isBlank()) {
         URI download = MOJANG.resolve(texture);
         CapeLibrary.Entry previous = (CapeLibrary.Entry)this.entries.get(id);
         if (previous == null || !download.equals(previous.download)) {
            if (previous != null) {
               this.textures.remove(id);
               this.failed.remove(id);
            }

            Path cached = MINECRAFT.resolve(slug.group(1) + "-" + texture + ".png");
            this.entries
               .put(
                  id,
                  new CapeLibrary.Entry(
                     id, safeName(name), CapeLibrary.Source.MINECRAFT, Files.isRegularFile(cached, new LinkOption[0]) ? cached : null, download, null, "Mojang"
                  )
               );
            this.snapshot = null;
         }
      }
   }

   private static Path cacheFile(CapeLibrary.Entry entry) {
      if (entry.source == CapeLibrary.Source.MINECRAFT) {
         String path = entry.download.getPath();
         return MINECRAFT.resolve(entry.id.substring("minecraft_".length()) + "-" + path.substring(path.lastIndexOf(47) + 1) + ".png");
      } else {
         return (entry.source == CapeLibrary.Source.WIFI ? WIFI : COMMUNITY).resolve(entry.id.substring(10) + "-" + entry.label + ".png");
      }
   }

   public List<CapeLibrary.Entry> entries() {
      this.index();
      if (this.snapshot == null) {
         this.snapshot = List.copyOf(this.entries.values());
      }

      return this.snapshot;
   }

   public boolean updating() {
      return this.updating;
   }

   public boolean offline() {
      return this.offline;
   }

   public boolean failed(String id) {
      return this.failed.contains(id);
   }

   public int catalogVersion() {
      return this.catalogVersion;
   }

   public boolean has(String id) {
      this.index();
      return this.entries.containsKey(id);
   }

   public void refresh() {
      this.refreshed = 0L;
      this.offline = false;
      this.open();
   }

   private void index() {
      if (!this.indexed) {
         this.indexed = true;
         Path legacy = ROOT.resolve("cape.png");
         if (Files.isRegularFile(legacy, new LinkOption[0])) {
            this.entries.put("wifi_cape_local", new CapeLibrary.Entry("wifi_cape_local", "", CapeLibrary.Source.OWN, legacy, null, null, ""));
         }

         this.indexFiles(OWN, CapeLibrary.Source.OWN, "own_");
         this.indexFiles(COMMUNITY, CapeLibrary.Source.COMMUNITY, "community_");
         this.indexFiles(WIFI, CapeLibrary.Source.WIFI, "community_");
      }
   }

   private void indexFiles(Path dir, CapeLibrary.Source source, String prefix) {
      if (Files.isDirectory(dir, new LinkOption[0])) {
         try {
            Stream<Path> files = Files.list(dir);

            try {
               files.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0])).sorted().forEach(path -> {
                  String filename = path.getFileName().toString();
                  if (filename.length() > 69 && filename.charAt(64) == '-' && filename.endsWith(".png")) {
                     String id = prefix + filename.substring(0, 64);
                     if (validId(id)) {
                        this.entries.put(id, new CapeLibrary.Entry(id, filename.substring(65, filename.length() - 4), source, path, null, null, ""));
                     }
                  }
               });
            } catch (Throwable var8) {
               if (files != null) {
                  try {
                     files.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (files != null) {
               files.close();
            }
         } catch (IOException e) {
            WifiVisualsClient.LOGGER.debug("Could not read the cape library directory", e);
         }
      }
   }

   public void open() {
      this.index();
      this.failed.clear();
      long now = System.nanoTime();
      if (!this.updating && (this.offline || this.refreshed == 0L || now - this.refreshed >= 300000000000L)) {
         this.readCatalog();
      }
   }

   public void requestCatalog() {
      this.index();
      long now = System.nanoTime();
      if (!this.updating && (this.asked == 0L || now - this.asked >= 30000000000L)) {
         this.readCatalog();
      }
   }

   private void readCatalog() {
      this.updating = true;
      this.asked = System.nanoTime();
      CompletableFuture.supplyAsync(CapeLibrary::fetchCatalog, NETWORK)
         .thenAcceptAsync(
            list -> {
               this.updating = false;
               this.catalogVersion++;
               this.offline = list == null;
               if (!this.offline) {
                  this.refreshed = System.nanoTime();
                  this.entries
                     .values()
                     .removeIf(
                        e -> (e.source == CapeLibrary.Source.COMMUNITY || e.source == CapeLibrary.Source.WIFI)
                           && e.file == null
                           && !this.pending.contains(e.id)
                     );

                  for (CapeLibrary.Entry entry : list) {
                     if (entry.source == CapeLibrary.Source.MINECRAFT) {
                        this.addMinecraft(entry.id, entry.label, entry.download.getPath().substring(entry.download.getPath().lastIndexOf(47) + 1));
                     } else {
                        CapeLibrary.Entry previous = (CapeLibrary.Entry)this.entries.get(entry.id);
                        this.entries
                           .put(
                              entry.id,
                              new CapeLibrary.Entry(
                                 entry.id, entry.label, entry.source, previous == null ? null : previous.file, entry.download, entry.full, entry.author
                              )
                           );
                     }
                  }

                  this.snapshot = null;
               }
            },
            MinecraftClient.getInstance()
         );
   }

   private static List<CapeLibrary.Entry> fetchCatalog() {
      try {
         byte[] raw = fetch(SITE.resolve("assets/community/catalog.json"), 262144);
         JsonObject root = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8)).getAsJsonObject();
         JsonArray catalog = root.getAsJsonArray("capes");
         if (catalog == null) {
            return null;
         }

         List<CapeLibrary.Entry> result = new ArrayList();

         for (JsonElement element : catalog) {
            if (element instanceof JsonObject item) {
               String name = string(item, "name");
               URI url = sitePng(string(item, "download"));
               if (!name.isBlank() && url != null) {
                  String id = "community_" + hash(url.getPath().getBytes(StandardCharsets.UTF_8));
                  String author = safeAuthor(string(item, "author"));
                  String origin = string(item, "origin");
                  boolean wifi = origin.isEmpty() ? author.equalsIgnoreCase("MoveVisuals") : origin.equals("wifi");
                  result.add(
                     new CapeLibrary.Entry(
                        id, safeName(name), wifi ? CapeLibrary.Source.WIFI : CapeLibrary.Source.COMMUNITY, null, url, sitePng(string(item, "texture")), author
                     )
                  );
                  if (result.size() == 256) {
                     break;
                  }
               }
            }
         }

         JsonElement official = root.get("minecraft");
         if (official != null && official.isJsonArray()) {
            int count = 0;

            for (JsonElement element : official.getAsJsonArray()) {
               if (!(element instanceof JsonObject item) || ++count > 128) {
                  break;
               }

               String id = string(item, "cape");
               String texture = string(item, "texture");
               String name = string(item, "name");
               if (MINECRAFT_ID.matcher(id).matches() && MOJANG_TEXTURE.matcher(texture).matches() && !name.isBlank()) {
                  result.add(new CapeLibrary.Entry(id, safeName(name), CapeLibrary.Source.MINECRAFT, null, MOJANG.resolve(texture), null, "Mojang"));
               }
            }
         }

         return result;
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.debug("Cape catalogue unavailable", e);
         return null;
      }
   }

   private static URI sitePng(String path) {
      if (!path.isEmpty() && DOWNLOAD.matcher(path).matches()) {
         URI url;
         try {
            url = SITE.resolve(path);
         } catch (IllegalArgumentException malformedPath) {
            return null;
         }

         String decoded = url.getPath();
         return decoded != null && DECODED.matcher(decoded).matches() && !decoded.contains("/../") && !decoded.contains("/./") ? url : null;
      } else {
         return null;
      }
   }

   private static String string(JsonObject item, String key) {
      JsonElement value = item.get(key);
      return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : "";
   }

   private static byte[] fetch(URI url, int limit) throws IOException {
      HttpsURLConnection http = (HttpsURLConnection)url.toURL().openConnection();

      byte[] var4;
      try {
         http.setInstanceFollowRedirects(false);
         http.setConnectTimeout(5000);
         http.setReadTimeout(5000);
         if (http.getResponseCode() != 200) {
            throw new IOException("Cape service unavailable");
         }

         InputStream input = http.getInputStream();

         try {
            var4 = limited(input, limit);
         } catch (Throwable var11) {
            if (input != null) {
               try {
                  input.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (input != null) {
            input.close();
         }
      } finally {
         http.disconnect();
      }

      return var4;
   }

   private static byte[] limited(InputStream input, int limit) throws IOException {
      byte[] bytes = input.readNBytes(limit + 1);
      if (bytes.length > limit) {
         throw new IOException("Cape file too large");
      } else {
         return bytes;
      }
   }

   private static byte[] readPng(Path path) throws IOException {
      InputStream input = Files.newInputStream(path, new OpenOption[0]);

      byte[] var2;
      try {
         var2 = limited(input, 2097152);
      } catch (Throwable var5) {
         if (input != null) {
            try {
               input.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (input != null) {
         input.close();
      }

      return var2;
   }

   static boolean capeSize(int width, int height) {
      if (width >= 64 && width <= 1024 && Integer.bitCount(width) == 1 && height > 0) {
         int frame = width / 2;
         return height % frame == 0 && height / frame <= 32 && (long)width * height <= 2097152L;
      } else {
         return false;
      }
   }

   private static CapeLibrary.Decoded decode(byte[] bytes) throws IOException {
      if (bytes.length < 33) {
         throw new IOException("Missing PNG header");
      }

      ByteBuffer header = ByteBuffer.wrap(bytes);
      if (header.getLong() == -8552249625308161526L && header.getInt() == 13 && header.getInt() == 1229472850) {
         int width = header.getInt();
         int height = header.getInt();
         if (!capeSize(width, height)) {
            throw new IOException("Expected a 64 x 32 cape PNG, HD up to 1024 x 512, or frames of one of them stacked");
         }

         int frameHeight = width / 2;
         int count = height / frameHeight;
         NativeImage strip = NativeImage.read(new ByteArrayInputStream(bytes));
         if (strip.getWidth() != width || strip.getHeight() != height) {
            strip.close();
            throw new IOException("Unexpected cape size");
         }

         if (count == 1) {
            return new CapeLibrary.Decoded(new NativeImage[]{strip}, 100, width);
         }

         NativeImage[] frames = new NativeImage[count];

         try {
            for (int i = 0; i < count; i++) {
               frames[i] = new NativeImage(width, frameHeight, true);
               strip.copyRect(frames[i], 0, frameHeight * i, 0, 0, width, frameHeight, false, false);
            }
         } catch (RuntimeException e) {
            new CapeLibrary.Decoded(frames, 0, width).close();
            throw e;
         } finally {
            strip.close();
         }

         return new CapeLibrary.Decoded(frames, frametime(bytes), width);
      } else {
         throw new IOException("Not a PNG");
      }
   }

   public static String communityProblem(byte[] png) {
      if (png.length > 262144) {
         return "file_too_large";
      } else if (png.length < 33) {
         return "not_png";
      } else {
         ByteBuffer header = ByteBuffer.wrap(png);
         if (header.getLong() == -8552249625308161526L && header.getInt() == 13 && header.getInt() == 1229472850) {
            int width = header.getInt();
            int height = header.getInt();
            return (width == 64 || width == 128 || width == 256 || width == 512)
                  && height > 0
                  && height % (width / 2) == 0
                  && height / (width / 2) <= 16
                  && (long)width * height <= 131072L
               ? null
               : "wrong_size";
         } else {
            return "not_png";
         }
      }
   }

   public static int frametime(byte[] png) {
      int at = 8;

      while (at + 12 <= png.length) {
         int length = ByteBuffer.wrap(png, at, 4).getInt();
         if (length < 0 || length > png.length - at - 12) {
            break;
         }

         String type = new String(png, at + 4, 4, StandardCharsets.ISO_8859_1);
         if (type.equals("IEND")) {
            break;
         }

         if (type.equals("tEXt")) {
            int start = at + 8;
            int end = start + length;
            int zero = start;

            while (zero < end && png[zero] != 0) {
               zero++;
            }

            if (zero < end && new String(png, start, zero - start, StandardCharsets.ISO_8859_1).equals("WiFiVisuals-Frametime")) {
               String value = new String(png, zero + 1, end - zero - 1, StandardCharsets.ISO_8859_1).strip();
               if (value.matches("[0-9]{1,5}")) {
                  return Math.clamp(Integer.parseInt(value), 50, 1000);
               }
            }
         }

         at += 12 + length;
      }

      return 100;
   }

   private static String hash(byte[] bytes) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
      } catch (NoSuchAlgorithmException e) {
         throw new AssertionError(e);
      }
   }

   private static String safeAuthor(String author) {
      String clean = author.replaceAll("[^\\p{L}\\p{N} _.-]", "").strip();
      return clean.substring(0, Math.min(40, clean.length()));
   }

   private static String safeName(String name) {
      String clean = name.replaceAll("[^\\p{L}\\p{N} _.-]", "").strip();
      return clean.isBlank() ? "Cape" : clean.substring(0, Math.min(60, clean.length()));
   }

   private static Path save(Path dir, String digest, String name, byte[] png) throws IOException {
      return write(dir.resolve(digest + "-" + name + ".png"), png);
   }

   private static Path write(Path file, byte[] png) throws IOException {
      Path dir = file.getParent();
      Files.createDirectories(dir, new FileAttribute[0]);
      Path temp = Files.createTempFile(dir, "import-", ".tmp", new FileAttribute[0]);

      try {
         Files.write(temp, png, new OpenOption[0]);

         try {
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         }
      } finally {
         Files.deleteIfExists(temp);
      }

      return file;
   }

   public CapeLibrary.Entry importFile(Path path) throws IOException {
      return this.importPng(readPng(path), path.getFileName().toString().replaceFirst("(?i)\\.png$", ""));
   }

   public CapeLibrary.Entry importPng(byte[] png, String label) throws IOException {
      this.index();
      if (png.length > 2097152) {
         throw new IOException("Cape file too large");
      }

      String digest = hash(png);
      String id = "own_" + digest;
      CapeLibrary.Entry existing = (CapeLibrary.Entry)this.entries.get(id);
      if (existing != null && this.texture(id) != null) {
         return existing;
      }

      String name = safeName(label);
      CapeLibrary.Decoded decoded = decode(png);

      Path file;
      try {
         file = save(OWN, digest, name, png);
      } catch (IOException e) {
         decoded.close();
         throw e;
      }

      this.register(id, decoded);
      CapeLibrary.Entry entry = new CapeLibrary.Entry(id, name, CapeLibrary.Source.OWN, file, null, null, "");
      this.entries.put(id, entry);
      this.snapshot = null;
      return entry;
   }

   public byte[] ownPng(CapeLibrary.Entry entry) {
      if (entry != null && entry.source == CapeLibrary.Source.OWN && entry.file != null) {
         try {
            return readPng(entry.file);
         } catch (IOException | RuntimeException e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private void register(String id, CapeLibrary.Decoded decoded) {
      Identifier[] ids = new Identifier[decoded.frames.length];
      int done = 0;

      try {
         for (int i = 0; i < ids.length; i++) {
            ids[i] = WifiVisualsClient.id("capes/" + id + (ids.length == 1 ? "" : "/" + i));
            if (decoded.width > 64) {
               Mc.registerLinearTexture(ids[i], decoded.frames[i], "MoveVisuals HD cape");
            } else {
               Mc.registerCapeTexture(ids[i], decoded.frames[i]);
            }

            done = i + 1;
         }
      } catch (RuntimeException e) {
         for (int i = done; i < decoded.frames.length; i++) {
            decoded.frames[i].close();
         }

         throw e;
      }

      this.textures.put(id, new CapeLibrary.Cape(ids, Math.clamp(decoded.frametime, 50, 1000)));
      this.failed.remove(id);
   }

   public CapeLibrary.Blend blend(String id) {
      CapeLibrary.Cape cape = (CapeLibrary.Cape)this.textures.get(id);
      if (cape != null) {
         return cape.blend(Util.getMeasuringTimeMs());
      }

      Identifier texture = this.texture(id);
      return texture == null ? null : new CapeLibrary.Blend(texture, null, 0.0F);
   }

   public boolean animated(String id) {
      CapeLibrary.Cape cape = (CapeLibrary.Cape)this.textures.get(id);
      return cape != null && cape.frames.length > 1;
   }

   public Identifier texture(String id) {
      if (id.equals("wifi_cape_vanilla")) {
         ClientPlayerEntity player = MinecraftClient.getInstance().player;
         return player == null ? null : CustomCapes.originalCape(player);
      }

      CapeLibrary.Cape cape = (CapeLibrary.Cape)this.textures.get(id);
      if (cape != null) {
         return cape.at(Util.getMeasuringTimeMs());
      }

      this.index();
      CapeLibrary.Entry entry = (CapeLibrary.Entry)this.entries.get(id);
      if (entry != null && !this.failed.contains(id) && !this.pending.contains(id)) {
         if (entry.file != null) {
            try {
               CapeLibrary.Decoded decoded = decode(readPng(entry.file));
               if (decoded.frames.length != 1 || decoded.width != 64 || entry.full == null) {
                  this.register(id, decoded);
                  return ((CapeLibrary.Cape)this.textures.get(id)).at(Util.getMeasuringTimeMs());
               }

               decoded.close();
            } catch (IOException | RuntimeException ex) {
               if (entry.download == null) {
                  this.failed.add(id);
                  return null;
               }
            }
         }

         if (entry.download != null) {
            URI source = entry.full != null ? entry.full : entry.download;
            this.pending.add(id);
            CompletableFuture.supplyAsync(() -> {
               try {
                  return fetch(source, 2097152);
               } catch (IOException | RuntimeException ex) {
                  return null;
               }
            }, NETWORK).thenAcceptAsync(png -> {
               this.pending.remove(id);
               if (png == null) {
                  this.failed.add(id);
               } else {
                  try {
                     CapeLibrary.Decoded decoded = decode(png);

                     Path file;
                     try {
                        file = write(cacheFile(entry), png);
                     } catch (IOException ex) {
                        decoded.close();
                        throw ex;
                     }

                     this.register(id, decoded);
                     CapeLibrary.Entry now = (CapeLibrary.Entry)this.entries.getOrDefault(id, entry);
                     this.entries.put(id, new CapeLibrary.Entry(id, now.label, now.source, file, now.download, now.full, now.author));
                     this.snapshot = null;
                  } catch (IOException | RuntimeException ex) {
                     this.failed.add(id);
                  }
               }
            }, MinecraftClient.getInstance());
         }

         return null;
      } else {
         return null;
      }
   }

   @Environment(EnvType.CLIENT)
   public record Blend(Identifier base, Identifier next, float alpha) {
   }

   @Environment(EnvType.CLIENT)
   private record Cape(Identifier[] frames, int frametime) {
      Identifier at(long millis) {
         return this.frames.length == 1 ? this.frames[0] : this.frames[(int)(millis / this.frametime % this.frames.length)];
      }

      CapeLibrary.Blend blend(long millis) {
         if (this.frames.length == 1) {
            return new CapeLibrary.Blend(this.frames[0], null, 0.0F);
         }

         CapeLibrary.Step step = CapeLibrary.step(millis, this.frametime, this.frames.length);
         return new CapeLibrary.Blend(this.frames[step.base()], this.frames[step.next()], step.alpha());
      }
   }

   @Environment(EnvType.CLIENT)
   private record Decoded(NativeImage[] frames, int frametime, int width) {
      void close() {
         for (NativeImage frame : this.frames) {
            if (frame != null) {
               frame.close();
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record Entry(String id, String label, CapeLibrary.Source source, Path file, URI download, URI full, String author) {
      public String name() {
         return this.id.startsWith("wifi_cape_") ? Lang.get("wifi.mode." + this.id) : this.label;
      }

      public boolean shared() {
         return this.source == CapeLibrary.Source.MINECRAFT || this.source == CapeLibrary.Source.WIFI || this.source == CapeLibrary.Source.COMMUNITY;
      }
   }

   @Environment(EnvType.CLIENT)
   public enum Source {
      BUILTIN,
      MINECRAFT,
      WIFI,
      COMMUNITY,
      OWN;
   }

   @Environment(EnvType.CLIENT)
   record Step(int base, int next, float alpha) {
   }
}
