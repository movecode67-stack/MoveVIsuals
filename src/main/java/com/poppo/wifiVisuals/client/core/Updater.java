package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ProcessBuilder.Redirect;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.ModOrigin.Kind;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class Updater {
   private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEAAFoZLX8qPpTop3JNDIog+aZVia24Tgi5zsewVIu/lhQ=";
   private static final boolean AUTO = Boolean.parseBoolean(System.getProperty("wifivisuals.autoupdate", "true"));
   static final String BUILD_FILE = "META-INF/move-visuals-build.txt";
   private static final String HELPER = "com/poppo/wifiVisuals/updater/SwapHelper";
   private static final Pattern BUILD = Pattern.compile("[0-9]{14}");
   private static final Pattern FILE = Pattern.compile("wifi-Visuals-[0-9][0-9.]{0,15}\\+mc1\\.21\\.[0-9]{1,2}\\.jar");
   private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");
   private static final Pattern SIGNATURE = Pattern.compile("[A-Za-z0-9+/]{86}==");
   private static final Pattern VERSION = Pattern.compile("[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}");
   private static final Pattern MOD_ID = Pattern.compile("\"id\"\\s*:\\s*\"move-visuals\"");
   private static final long FIRST_CHECK = 10000L;
   private static final long CHECK_EVERY = 1800000L;
   private static final long RETRY = 300000L;
   private static final long FRESH = 300000L;
   private static final long MAX_JAR = 67108864L;
   private static final int MAX_REPLY = 4096;
   private static boolean started;
   private static boolean checking;
   private static boolean downloading;
   private static boolean stopped;
   private static long nextCheck;
   private static long nextDownload;
   private static long answeredAt;
   private static Path ownJar;
   private static long ownBuild;
   private static String edition = "";
   private static volatile long latestBuild;
   private static volatile long requiredBuild;
   private static volatile long stagedBuild;
   private static volatile String latestVersion;
   private static volatile String stagedVersion;
   private static String ownVersion;
   private static long personalBuild;

   private Updater() {
   }

   public static long ownBuild() {
      return ownBuild;
   }

   public static String ownVersion() {
      if (ownVersion == null) {
         String version = (String)FabricLoader.getInstance()
            .getModContainer("move-visuals")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
            .orElse("");
         int plus = version.indexOf(43);
         ownVersion = plus >= 0 ? version.substring(0, plus) : version;
      }

      return ownVersion;
   }

   public static String latestVersion() {
      return latestBuild > 0L ? latestVersion : null;
   }

   public static String installingVersion() {
      return installing() ? stagedVersion : null;
   }

   public static boolean outdated() {
      return ownBuild > 0L && latestBuild > ownBuild;
   }

   public static boolean upToDate() {
      return ownBuild > 0L && latestBuild > 0L && latestBuild <= ownBuild;
   }

   public static boolean installing() {
      return ownBuild > 0L && stagedBuild > ownBuild;
   }

   public static long answeredAt() {
      return answeredAt;
   }

   static void require(long build, long now) {
      if (ownBuild != 0L && BUILD.matcher(Long.toString(build)).matches() && build > ownBuild && build > personalBuild) {
         personalBuild = build;
         if (!checking) {
            nextCheck = Math.min(nextCheck, now);
         }
      }
   }

   public static void refresh(long now) {
      if (ownBuild > 0L && !checking && now - answeredAt > 300000L) {
         nextCheck = Math.min(nextCheck, now);
      }
   }

   static void tick(MinecraftClient client, long now) {
      if (!stopped) {
         if (!started) {
            started = true;
            start();
            nextCheck = now + 10000L;
         }

         if (ownBuild != 0L && !checking && now >= nextCheck) {
            checking = true;
            nextCheck = now + 1800000L;
            WebsiteConnection.get("v1/update", 4096)
               .exceptionally(error -> WebsiteConnection.Reply.failed())
               .thenAcceptAsync(reply -> answered(client, reply), client);
         }
      }
   }

   private static void start() {
      Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer("move-visuals");
      if (!mod.isEmpty()) {
         try {
            Optional<Path> info = ((ModContainer)mod.get()).findPath("META-INF/move-visuals-build.txt");
            if (info.isEmpty()) {
               return;
            }

            Map<String, String> fields = fields(Files.readString((Path)info.get(), StandardCharsets.US_ASCII));
            String build = (String)fields.getOrDefault("build", "");
            if (!BUILD.matcher(build).matches()) {
               return;
            }

            edition = (String)fields.getOrDefault("minecraft", "");
            ModOrigin origin = ((ModContainer)mod.get()).getOrigin();
            if (origin.getKind() == Kind.PATH && origin.getPaths().size() == 1) {
               Path path = ((Path)origin.getPaths().get(0)).toAbsolutePath();
               if (Files.isRegularFile(path, new LinkOption[0]) && path.getFileName().toString().endsWith(".jar")) {
                  ownJar = path;
               }
            }

            ownBuild = Long.parseLong(build);
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("Could not read the build of MoveVisuals", "META-INF/move-visuals-build.txt", e);
            return;
         }

         if (ownJar != null) {
            Path staged = sibling(".update");
            Path signature = sibling(".update.sig");
            if (Files.exists(staged, new LinkOption[0])) {
               long build = 0L;

               try {
                  build = genuine(staged, Files.readString(signature, StandardCharsets.US_ASCII).strip());
               } catch (IOException | GeneralSecurityException | RuntimeException e) {
                  WifiVisualsClient.LOGGER.debug("Discarding a waiting update", staged, e);
               }

               if (build > ownBuild) {
                  stagedBuild = build;
               } else {
                  deleteQuietly(staged);
                  deleteQuietly(signature);
               }
            }
         }
      }
   }

   private static void answered(MinecraftClient client, WebsiteConnection.Reply reply) {
      checking = false;
      long now = Util.getMeasuringTimeMs();
      if (reply.status() != 200) {
         nextCheck = now + Math.max(300000L, reply.retryAfter());
      } else {
         answeredAt = now;
         JsonObject body = reply.body();
         Updater.Release release = body.get("editions") instanceof JsonObject editions && editions.get(edition) instanceof JsonObject entry
            ? release(entry)
            : null;
         long required = Math.max(build(body.get("required")), personalBuild);
         latestBuild = release == null ? 0L : release.build();
         latestVersion = release == null ? null : release.version();
         requiredBuild = required;
         if (release != null
            && AUTO
            && ownJar != null
            && required > ownBuild
            && release.build() >= required
            && release.build() > stagedBuild
            && release.signature() != null
            && !downloading
            && now >= nextDownload) {
            download(client, release);
         }
      }
   }

   private static Updater.Release release(JsonObject entry) {
      long build = build(entry.get("build"));
      long size = entry.get("size") instanceof JsonPrimitive value && value.isNumber() ? value.getAsLong() : 0L;
      String file = string(entry, "file");
      String sha256 = string(entry, "sha256");
      String signature = string(entry, "signature");
      if (build != 0L && size > 0L && size <= 67108864L && FILE.matcher(file).matches() && SHA256.matcher(sha256).matches()) {
         String version = string(entry, "version");
         return new Updater.Release(
            build, file, size, sha256, SIGNATURE.matcher(signature).matches() ? signature : null, VERSION.matcher(version).matches() ? version : null
         );
      } else {
         return null;
      }
   }

   private static void download(MinecraftClient client, Updater.Release release) {
      downloading = true;
      CompletableFuture.supplyAsync(() -> fetch(release), WebsiteConnection.NETWORK).exceptionally(error -> false).thenAcceptAsync(ok -> {
         downloading = false;
         if (ok) {
            stagedBuild = release.build();
            stagedVersion = release.version();
         } else {
            nextDownload = Util.getMeasuringTimeMs() + 300000L;
         }
      }, client);
   }

   private static boolean fetch(Updater.Release release) {
      Path part = sibling(".update.part");

      boolean var31;
      try {
         HttpRequest request = HttpRequest.newBuilder(URI.create("http://off.invalid/downloads/" + release.file()))
            .timeout(Duration.ofMinutes(5L))
            .header("User-Agent", "WiFiVisuals")
            .GET()
            .build();
         HttpResponse<InputStream> response = WebsiteConnection.http().send(request, BodyHandlers.ofInputStream());
         InputStream input = (InputStream)response.body();

         label241: {
            label255: {
               boolean var30;
               label256: {
                  boolean var11;
                  try {
                     if (response.statusCode() != 200) {
                        var30 = false;
                        break label256;
                     }

                     MessageDigest digest = MessageDigest.getInstance("SHA-256");
                     long total = 0L;
                     OutputStream output = Files.newOutputStream(part, new OpenOption[0]);

                     label245: {
                        try {
                           byte[] buffer = new byte[65536];

                           int read;
                           while ((read = input.read(buffer)) > 0) {
                              total += read;
                              if (total > release.size()) {
                                 var11 = false;
                                 break label245;
                              }

                              digest.update(buffer, 0, read);
                              output.write(buffer, 0, read);
                           }
                        } catch (Throwable var24) {
                           if (output != null) {
                              try {
                                 output.close();
                              } catch (Throwable var22) {
                                 var24.addSuppressed(var22);
                              }
                           }

                           throw var24;
                        }

                        if (output != null) {
                           output.close();
                        }

                        if (total == release.size() && HexFormat.of().formatHex(digest.digest()).equals(release.sha256())) {
                           break label255;
                        }

                        var31 = false;
                        break label241;
                     }

                     if (output != null) {
                        output.close();
                     }
                  } catch (Throwable var25) {
                     if (input != null) {
                        try {
                           input.close();
                        } catch (Throwable var21) {
                           var25.addSuppressed(var21);
                        }
                     }

                     throw var25;
                  }

                  if (input != null) {
                     input.close();
                  }

                  return var11;
               }

               if (input != null) {
                  input.close();
               }

               return var30;
            }

            if (input != null) {
               input.close();
            }

            if (genuine(part, release.signature()) != release.build()) {
               return false;
            }

            Files.writeString(sibling(".update.sig"), release.signature() + "\n", StandardCharsets.US_ASCII, new OpenOption[0]);
            Path staged = sibling(".update");

            try {
               Files.move(part, staged, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(part, staged, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            }

            return true;
         }

         if (input != null) {
            input.close();
         }
      } catch (IOException | GeneralSecurityException | RuntimeException e) {
         WifiVisualsClient.LOGGER.debug("The MoveVisuals update could not be downloaded", release.file(), e);
         return false;
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
         return false;
      } finally {
         deleteQuietly(part);
      }

      return var31;
   }

   static long genuine(Path jar, String signature) throws IOException, GeneralSecurityException {
      if (signature != null && SIGNATURE.matcher(signature).matches()) {
         Signature verifier = Signature.getInstance("Ed25519");
         verifier.initVerify(
            KeyFactory.getInstance("Ed25519")
               .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode("MCowBQYDK2VwAyEAAFoZLX8qPpTop3JNDIog+aZVia24Tgi5zsewVIu/lhQ=")))
         );
         InputStream input = Files.newInputStream(jar, new OpenOption[0]);

         try {
            byte[] buffer = new byte[65536];

            int read;
            while ((read = input.read(buffer)) > 0) {
               verifier.update(buffer, 0, read);
            }
         } catch (Throwable var20) {
            if (input != null) {
               try {
                  input.close();
               } catch (Throwable var16) {
                  var20.addSuppressed(var16);
               }
            }

            throw var20;
         }

         if (input != null) {
            input.close();
         }

         if (!verifier.verify(Base64.getDecoder().decode(signature))) {
            return 0L;
         }

         ZipFile zip = new ZipFile(jar.toFile());

         long var24;
         label119: {
            long found;
            label118: {
               long var11;
               try {
                  ZipEntry info = zip.getEntry("META-INF/move-visuals-build.txt");
                  ZipEntry metadata = zip.getEntry("fabric.mod.json");
                  if (info == null || metadata == null || info.getSize() > 1024L || metadata.getSize() > 65536L) {
                     var24 = 0L;
                     break label119;
                  }

                  InputStream inputx = zip.getInputStream(info);

                  try {
                     fields = fields(new String(inputx.readNBytes(1024), StandardCharsets.US_ASCII));
                  } catch (Throwable var18) {
                     if (inputx != null) {
                        try {
                           inputx.close();
                        } catch (Throwable var15) {
                           var18.addSuppressed(var15);
                        }
                     }

                     throw var18;
                  }

                  if (inputx != null) {
                     inputx.close();
                  }

                  InputStream inputxx = zip.getInputStream(metadata);

                  try {
                     mod = new String(inputxx.readNBytes(65536), StandardCharsets.UTF_8);
                  } catch (Throwable var17) {
                     if (inputxx != null) {
                        try {
                           inputxx.close();
                        } catch (Throwable var14) {
                           var17.addSuppressed(var14);
                        }
                     }

                     throw var17;
                  }

                  if (inputxx != null) {
                     inputxx.close();
                  }

                  String build = (String)fields.getOrDefault("build", "");
                  if (!BUILD.matcher(build).matches() || !edition.equals(fields.get("minecraft")) || !MOD_ID.matcher(mod).find()) {
                     found = 0L;
                     break label118;
                  }

                  found = Long.parseLong(build);
                  var11 = found > ownBuild ? found : 0L;
               } catch (Throwable var19) {
                  try {
                     zip.close();
                  } catch (Throwable var13) {
                     var19.addSuppressed(var13);
                  }

                  throw var19;
               }

               zip.close();
               return var11;
            }

            zip.close();
            return found;
         }

         zip.close();
         return var24;
      } else {
         return 0L;
      }
   }

   static void stop() {
      stopped = true;
      if (installing() && ownJar != null) {
         Path staged = sibling(".update");
         if (Files.isRegularFile(staged, new LinkOption[0])) {
            try {
               Path folder = FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("updater");
               Path helper = folder.resolve("com/poppo/wifiVisuals/updater/SwapHelper.class");
               Files.createDirectories(helper.getParent(), new FileAttribute[0]);
               ZipFile zip = new ZipFile(ownJar.toFile());

               label96: {
                  try {
                     ZipEntry entry = zip.getEntry("com/poppo/wifiVisuals/updater/SwapHelper.class");
                     if (entry == null) {
                        break label96;
                     }

                     InputStream input = zip.getInputStream(entry);

                     try {
                        Files.write(helper, input.readAllBytes(), new OpenOption[0]);
                     } catch (Throwable var10) {
                        if (input != null) {
                           try {
                              input.close();
                           } catch (Throwable var9) {
                              var10.addSuppressed(var9);
                           }
                        }

                        throw var10;
                     }

                     if (input != null) {
                        input.close();
                     }
                  } catch (Throwable var11) {
                     try {
                        zip.close();
                     } catch (Throwable var8) {
                        var11.addSuppressed(var8);
                     }

                     throw var11;
                  }

                  zip.close();
                  boolean var13 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
                  Path bin = Path.of(System.getProperty("java.home"), new String[]{"bin"});
                  Path java = bin.resolve(var13 ? "javaw.exe" : "java");
                  if (!Files.isRegularFile(java, new LinkOption[0])) {
                     java = bin.resolve(var13 ? "java.exe" : "java");
                  }

                  new ProcessBuilder(
                        new String[]{
                           java.toString(),
                           "-Xmx32m",
                           "-cp",
                           folder.toString(),
                           "com/poppo/wifiVisuals/updater/SwapHelper".replace('/', '.'),
                           Long.toString(ProcessHandle.current().pid()),
                           ownJar.toString(),
                           staged.toString(),
                           sibling(".update.sig").toString()
                        }
                     )
                     .redirectOutput(Redirect.DISCARD)
                     .redirectError(Redirect.DISCARD)
                     .start();
                  return;
               }

               zip.close();
            } catch (IOException | RuntimeException e) {
               WifiVisualsClient.LOGGER.debug("The MoveVisuals update could not be put in place", staged, e);
            }
         }
      }
   }

   private static Path sibling(String suffix) {
      return ownJar.resolveSibling(ownJar.getFileName().toString() + suffix);
   }

   private static Map<String, String> fields(String text) {
      Map<String, String> fields = new HashMap();

      for (String line : text.split("\n")) {
         int equals = line.indexOf(61);
         if (equals > 0) {
            fields.put(line.substring(0, equals).strip(), line.substring(equals + 1).strip());
         }
      }

      return fields;
   }

   private static long build(JsonElement value) {
      if (value instanceof JsonPrimitive number && number.isNumber()) {
         long build = number.getAsLong();
         return BUILD.matcher(Long.toString(build)).matches() ? build : 0L;
      } else {
         return 0L;
      }
   }

   private static String string(JsonObject object, String name) {
      return object.get(name) instanceof JsonPrimitive text && text.isString() ? text.getAsString() : "";
   }

   private static void deleteQuietly(Path path) {
      try {
         Files.deleteIfExists(path);
      } catch (IOException e) {
         WifiVisualsClient.LOGGER.debug("Could not delete", path, e);
      }
   }

   @Environment(EnvType.CLIENT)
   record Release(long build, String file, long size, String sha256, String signature, String version) {
   }
}
