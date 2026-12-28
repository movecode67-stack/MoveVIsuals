package com.poppo.wifiVisuals.client.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class LyricsProvider {
   private static final LyricsProvider SHARED = new LyricsProvider();
   private static final String BASE = "https://lrclib.net/api/";
   private static final String AGENT = "wifi-Visuals/1.0 (Minecraft Fabric mod)";
   private static final int MAX_REPLY = 2097152;
   private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:[.:]\\d{1,3})?)]");
   private static final Pattern WORD_STAMP = Pattern.compile("<(\\d{1,3}):(\\d{1,2}(?:[.:]\\d{1,3})?)>");
   private static final Pattern TEMPO = Pattern.compile("(?i)sped[ -]?up|speed[ -]?up|nightcore|slowed");
   private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).followRedirects(Redirect.NORMAL).build();
   private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "wifi-lyrics");
      t.setDaemon(true);
      return t;
   });
   private final Map<String, LyricsProvider.Lyrics> cache = new ConcurrentHashMap();
   private final Set<String> pending = ConcurrentHashMap.newKeySet();
   private final Map<String, Long> failed = new ConcurrentHashMap();
   private static final long RETRY_MS = 60000L;
   private long lastRequest;
   private static final String NOISE = "feat|ft\\.|featuring|with |remaster|version|edit|live|official|video|audio|lyric|visuali[sz]er|clip|teledysk|oficjal|prod\\.|prod |\\bmv\\b|\\bhd\\b|\\bhq\\b|4k|explicit|tekst|napisy|from ";

   public static LyricsProvider shared() {
      return SHARED;
   }

   public LyricsProvider.Lyrics get(MediaWatcher.Track t) {
      String key = t.key();
      LyricsProvider.Lyrics l = (LyricsProvider.Lyrics)this.cache.get(key);
      if (l != null) {
         return l;
      }

      Long failedAt = (Long)this.failed.get(key);
      if (failedAt != null && System.currentTimeMillis() - failedAt < 60000L) {
         return LyricsProvider.Lyrics.NONE;
      }

      if (this.pending.add(key)) {
         this.executor
            .execute(
               () -> {
                  try {
                     this.cache.put(key, this.load(t));
                     this.failed.remove(key);
                  } catch (Exception e) {
                     WifiVisualsClient.LOGGER
                        .warn("Lyrics for {} - {} could not be loaded (trying again in a minute): {}", new Object[]{t.artist(), t.title(), e.toString()});
                     this.failed.put(key, System.currentTimeMillis());
                  } finally {
                     this.pending.remove(key);
                  }
               }
            );
      }

      return LyricsProvider.Lyrics.LOADING;
   }

   private LyricsProvider.Lyrics load(MediaWatcher.Track t) throws Exception {
      String title = t.title();
      long durMs = t.durMs();
      long sec = Math.round(durMs / 1000.0);
      boolean tempo = TEMPO.matcher(title + " " + t.artist()).find();
      Exception failure = null;
      LyricsProvider.Lyrics best = null;

      try {
         best = from(
            this.getJson(
               "https://lrclib.net/api/get?artist_name="
                  + enc(t.artist())
                  + "&track_name="
                  + enc(title)
                  + (t.album().isBlank() ? "" : "&album_name=" + enc(t.album()))
                  + (sec > 0L ? "&duration=" + sec : "")
            ),
            durMs
         );
         if (best != null && best.state() == LyricsProvider.State.SYNCED) {
            return best;
         }
      } catch (IOException e) {
         failure = e;
      }

      for (LyricsProvider.Search q : searches(t)) {
         LyricsProvider.Lyrics pick;
         try {
            pick = pick(this.getArray(q.url()), durMs, q.title(), q.artist(), tempo);
         } catch (IOException e) {
            failure = e;
            continue;
         }

         if (pick != null) {
            if (pick.state() == LyricsProvider.State.SYNCED) {
               return pick;
            }

            if (best == null) {
               best = pick;
            }
         }
      }

      if (best != null) {
         return best;
      } else if (failure != null) {
         throw failure;
      } else {
         return LyricsProvider.Lyrics.NONE;
      }
   }

   private static List<LyricsProvider.Search> searches(MediaWatcher.Track t) {
      LinkedHashMap<String, LyricsProvider.Search> out = new LinkedHashMap();
      String title = t.title();
      String clean = cleanTitle(title);
      String first = firstArtist(t.artist());
      String artist = cleanArtist(t.artist());
      String[] split = splitTitle(clean);
      String splitArtist = split == null ? null : cleanArtist(split[0]);
      String splitTitle = split == null ? null : cleanTitle(split[1]);
      by(out, title, first);
      by(out, clean, first);
      if (split != null) {
         by(out, splitTitle, splitArtist);
         by(out, splitTitle, artist);
      }

      by(out, clean, artist);
      if (split != null) {
         words(out, splitArtist + " " + splitTitle, splitTitle, splitArtist);
      }

      if (!artist.isEmpty()) {
         words(out, artist + " " + clean, clean, artist);
      }

      if (t.durMs() > 0L) {
         words(out, split != null ? splitTitle : clean, split != null ? splitTitle : clean, "");
      }

      return new ArrayList(out.values());
   }

   private static void by(Map<String, LyricsProvider.Search> out, String title, String artist) {
      if (!title.isBlank() && !artist.isBlank()) {
         String url = "https://lrclib.net/api/search?track_name=" + enc(title) + "&artist_name=" + enc(artist);
         out.putIfAbsent(url, new LyricsProvider.Search(url, title, null));
      }
   }

   private static void words(Map<String, LyricsProvider.Search> out, String query, String title, String artist) {
      if (!title.isBlank()) {
         String url = "https://lrclib.net/api/search?q=" + enc(query.trim());
         out.putIfAbsent(url, new LyricsProvider.Search(url, title, artist));
      }
   }

   private static LyricsProvider.Lyrics pick(JsonArray results, long durMs, String title, String artist, boolean tempo) {
      if (results == null) {
         return null;
      }

      String wanted = norm(cleanTitle(title));
      JsonObject synced = null;
      JsonObject plain = null;
      double syncedOff = Double.MAX_VALUE;

      for (JsonElement e : results) {
         if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (similar(norm(cleanTitle(text(o, "trackName"))), wanted)) {
               double off = durMs > 0L && o.has("duration") && !o.get("duration").isJsonNull()
                  ? Math.abs(o.get("duration").getAsDouble() * 1000.0 - durMs)
                  : 0.0;
               if (artist == null
                  || (artist.isEmpty() ? durMs > 0L && !tempo && !(off > Math.max(5000.0, durMs * 0.05)) : similar(norm(text(o, "artistName")), norm(artist)))) {
                  if (has(o, "syncedLyrics")) {
                     if (off < syncedOff) {
                        synced = o;
                        syncedOff = off;
                     }
                  } else if (has(o, "plainLyrics") && plain == null && off < Math.max(4000.0, durMs * 0.04)) {
                     plain = o;
                  }
               }
            }
         }
      }

      if (synced != null) {
         return from(synced, durMs, tempo ? stretch(synced, durMs) : 1.0);
      } else {
         return plain == null ? null : from(plain, durMs);
      }
   }

   private static double stretch(JsonObject o, long durMs) {
      if (durMs > 0L && o.has("duration") && !o.get("duration").isJsonNull()) {
         double found = o.get("duration").getAsDouble() * 1000.0;
         double k = found > 0.0 ? durMs / found : 1.0;
         return k >= 0.5 && k <= 2.0 ? k : 1.0;
      } else {
         return 1.0;
      }
   }

   private static String text(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
   }

   static String norm(String s) {
      String n = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Form.NFD).replaceAll("\\p{M}+", "").replace("'", "").replace("’", "");
      return n.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
   }

   static boolean similar(String a, String b) {
      if (!a.isEmpty() && !b.isEmpty()) {
         if (!a.equals(b) && !(" " + a + " ").contains(" " + b + " ") && !(" " + b + " ").contains(" " + a + " ")) {
            Set<String> wa = new HashSet(List.of(a.split(" ")));
            Set<String> wb = new HashSet(List.of(b.split(" ")));
            Set<String> small = wa.size() <= wb.size() ? wa : wb;
            Set<String> large = small == wa ? wb : wa;
            int common = 0;

            for (String w : small) {
               if (large.contains(w)) {
                  common++;
               }
            }

            return common * 3 >= small.size() * 2 && common > 0;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static LyricsProvider.Lyrics from(JsonObject o, long durMs) {
      return from(o, durMs, 1.0);
   }

   private static LyricsProvider.Lyrics from(JsonObject o, long durMs, double stretch) {
      if (o == null) {
         return null;
      }

      if (o.has("instrumental") && !o.get("instrumental").isJsonNull() && o.get("instrumental").getAsBoolean()) {
         return LyricsProvider.Lyrics.NONE;
      }

      if (has(o, "syncedLyrics")) {
         List<LyricsProvider.Line> lines = parseLrc(o.get("syncedLyrics").getAsString());
         if (stretch != 1.0) {
            lines = stretched(lines, stretch);
         }

         if (!lines.isEmpty()) {
            return new LyricsProvider.Lyrics(LyricsProvider.State.SYNCED, lines);
         }
      }

      if (has(o, "plainLyrics")) {
         List<LyricsProvider.Line> lines = estimate(o.get("plainLyrics").getAsString(), durMs);
         if (!lines.isEmpty()) {
            return new LyricsProvider.Lyrics(LyricsProvider.State.ESTIMATED, lines);
         }
      }

      return null;
   }

   private static List<LyricsProvider.Line> stretched(List<LyricsProvider.Line> lines, double k) {
      List<LyricsProvider.Line> out = new ArrayList(lines.size());

      for (LyricsProvider.Line l : lines) {
         long[] words = null;
         if (l.wordMs() != null) {
            words = new long[l.wordMs().length];

            for (int i = 0; i < words.length; i++) {
               words[i] = Math.round(l.wordMs()[i] * k);
            }
         }

         out.add(new LyricsProvider.Line(Math.round(l.timeMs() * k), l.text(), words));
      }

      return out;
   }

   private static boolean has(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() && !o.get(k).getAsString().isBlank();
   }

   private JsonObject getJson(String url) throws Exception {
      String body = this.request(url);
      if (body == null) {
         return null;
      }

      JsonElement e = JsonParser.parseString(body);
      return e.isJsonObject() ? e.getAsJsonObject() : null;
   }

   private JsonArray getArray(String url) throws Exception {
      String body = this.request(url);
      if (body == null) {
         return null;
      }

      JsonElement e = JsonParser.parseString(body);
      return e.isJsonArray() ? e.getAsJsonArray() : null;
   }

   private String request(String url) throws Exception {
      long wait = this.lastRequest + 250L - System.currentTimeMillis();
      if (wait > 0L) {
         Thread.sleep(wait);
      }

      this.lastRequest = System.currentTimeMillis();
      HttpRequest req = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(10L))
         .header("User-Agent", "wifi-Visuals/1.0 (Minecraft Fabric mod)")
         .GET()
         .build();
      HttpResponse<InputStream> res = this.http.send(req, BodyHandlers.ofInputStream());
      InputStream in = (InputStream)res.body();

      Object var11;
      label56: {
         String var8;
         try {
            if (res.statusCode() == 404) {
               var11 = null;
               break label56;
            }

            if (res.statusCode() != 200) {
               throw new IOException("lrclib.net answered " + res.statusCode());
            }

            byte[] bytes = in.readNBytes(2097153);
            if (bytes.length > 2097152) {
               throw new IOException("Lyrics reply is too large");
            }

            var8 = new String(bytes, StandardCharsets.UTF_8);
         } catch (Throwable var10) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (in != null) {
            in.close();
         }

         return var8;
      }

      if (in != null) {
         in.close();
      }

      return (String)var11;
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   static String firstArtist(String artist) {
      String a = artist.split(",| & | x | feat\\.? | ft\\.? ")[0].trim();
      return a.isEmpty() ? artist : a;
   }

   static String cleanArtist(String artist) {
      String a = firstArtist(artist)
         .replaceAll("(?i)\\s*-\\s*topic$", "")
         .replaceAll("(?i)\\s*vevo$", "")
         .replaceAll("(?i)\\s+(official( channel| music)?|music)$", "")
         .trim();
      return a.isEmpty() ? artist.trim() : a;
   }

   static String cleanTitle(String title) {
      String t = title.replaceAll(
         "(?i)\\s*[(\\[【][^)\\]】]*(feat|ft\\.|featuring|with |remaster|version|edit|live|official|video|audio|lyric|visuali[sz]er|clip|teledysk|oficjal|prod\\.|prod |\\bmv\\b|\\bhd\\b|\\bhq\\b|4k|explicit|tekst|napisy|from )[^)\\]】]*[)\\]】]",
         ""
      );
      t = t.replaceAll(
         "(?i)\\s+[-–—]\\s+(\\d{4}\\s+)?(re-?master(ed)?\\b|live( at| in| from|$)|mono$|stereo$|(radio|single|album|extended|clean|explicit) (edit|version|mix)|(\\d{4} )?version$|official|4k|hd$|lyrics?$|from [\"'“„]|from the ).*$",
         ""
      );
      t = t.replaceAll("(?i)\\s+(feat\\.?|ft\\.|featuring)\\s+.*$", "");
      t = t.replaceAll("\\s+\\|.*$", "").replaceAll("\\s{2,}", " ");
      return t.trim().isEmpty() ? title.trim() : t.trim();
   }

   static String[] splitTitle(String title) {
      Matcher m = Pattern.compile("^(.+?)\\s+[-–—]\\s+(.+)$").matcher(title);
      return m.matches() ? new String[]{m.group(1).trim(), m.group(2).trim()} : null;
   }

   static List<LyricsProvider.Line> parseLrc(String lrc) {
      List<LyricsProvider.Line> out = new ArrayList();

      for (String raw : lrc.split("\\r?\\n")) {
         Matcher m = STAMP.matcher(raw);
         List<Long> times = new ArrayList();

         int end;
         for (end = 0; m.find() && m.start() == end; end = m.end()) {
            long min = Long.parseLong(m.group(1));
            double s = Double.parseDouble(m.group(2).replace(':', '.'));
            times.add(min * 60000L + Math.round(s * 1000.0));
         }

         if (!times.isEmpty()) {
            String body = raw.substring(end);
            String text = WORD_STAMP.matcher(body).replaceAll("").trim();
            long[] words = times.size() == 1 ? wordTimes(body, text) : null;

            for (long t : times) {
               out.add(new LyricsProvider.Line(t, text, words));
            }
         }
      }

      out.sort((a, b) -> Long.compare(a.timeMs(), b.timeMs()));
      return out;
   }

   static long[] wordTimes(String body, String text) {
      if (!text.isEmpty() && WORD_STAMP.matcher(body).find()) {
         String[] words = text.split("\\s+");
         long[] out = new long[words.length];
         Arrays.fill(out, -1L);
         long pending = -1L;
         int wi = 0;

         for (String token : body.trim().split("\\s+")) {
            if (!token.isEmpty()) {
               Matcher m = WORD_STAMP.matcher(token);
               long before = -1L;
               long after = -1L;
               int firstText = -1;
               StringBuilder plain = new StringBuilder();

               int last;
               for (last = 0; m.find(); last = m.end()) {
                  String chunk = token.substring(last, m.start());
                  if (!chunk.isEmpty() && firstText < 0) {
                     firstText = plain.length();
                  }

                  plain.append(chunk);
                  long ms = Long.parseLong(m.group(1)) * 60000L + Math.round(Double.parseDouble(m.group(2).replace(':', '.')) * 1000.0);
                  if (plain.length() == 0) {
                     before = ms;
                  } else {
                     after = ms;
                  }
               }

               plain.append(token.substring(last));
               if (plain.length() == 0) {
                  if (before >= 0L) {
                     pending = before;
                  }
               } else {
                  if (wi >= out.length) {
                     return null;
                  }

                  out[wi++] = before >= 0L ? before : pending;
                  pending = after;
               }
            }
         }

         if (wi != out.length) {
            return null;
         }

         int known = 0;

         for (long t : out) {
            if (t >= 0L) {
               known++;
            }
         }

         if (known == 0) {
            return null;
         }

         for (int i = 0; i < out.length; i++) {
            if (out[i] < 0L) {
               int a = i - 1;
               int b = i + 1;

               while (b < out.length && out[b] < 0L) {
                  b++;
               }

               long ta = a >= 0 ? out[a] : -1L;
               long tb = b < out.length ? out[b] : -1L;
               if (ta >= 0L && tb >= 0L) {
                  out[i] = ta + (tb - ta) * (i - a) / (b - a);
               } else {
                  out[i] = ta >= 0L ? ta + 250L * (i - a) : Math.max(0L, tb - 250L * (b - i));
               }
            }
         }

         return out;
      } else {
         return null;
      }
   }

   static List<LyricsProvider.Line> estimate(String plain, long durMs) {
      String[] raw = plain.split("\\r?\\n");
      List<String> rows = new ArrayList();

      for (String r : raw) {
         rows.add(r.trim());
      }

      while (!rows.isEmpty() && ((String)rows.get(0)).isEmpty()) {
         rows.remove(0);
      }

      while (!rows.isEmpty() && ((String)rows.get(rows.size() - 1)).isEmpty()) {
         rows.remove(rows.size() - 1);
      }

      if (rows.isEmpty()) {
         return List.of();
      }

      long dur = durMs > 0L ? durMs : 180000L;
      double intro = Math.max(3000.0, Math.min(14000.0, dur * 0.06));
      double outro = dur * 0.05;
      double total = 0.0;

      for (String r : rows) {
         total += weight(r);
      }

      double span = Math.max(1000.0, dur - intro - outro);
      double t = intro;
      List<LyricsProvider.Line> out = new ArrayList();

      for (String r : rows) {
         out.add(new LyricsProvider.Line(Math.round(t), r));
         t += weight(r) / total * span;
      }

      return out;
   }

   private static double weight(String row) {
      return row.isEmpty() ? 1.6 : 1.0 + row.length() * 0.045;
   }

   @Environment(EnvType.CLIENT)
   public record Line(long timeMs, String text, long[] wordMs) {
      public Line(long timeMs, String text) {
         this(timeMs, text, null);
      }
   }

   @Environment(EnvType.CLIENT)
   public record Lyrics(LyricsProvider.State state, List<LyricsProvider.Line> lines) {
      static final LyricsProvider.Lyrics LOADING = new LyricsProvider.Lyrics(LyricsProvider.State.LOADING, List.of());
      static final LyricsProvider.Lyrics NONE = new LyricsProvider.Lyrics(LyricsProvider.State.NONE, List.of());

      public int indexAt(long posMs) {
         int lo = 0;
         int hi = this.lines.size() - 1;
         int found = -1;

         while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (((LyricsProvider.Line)this.lines.get(mid)).timeMs() <= posMs) {
               found = mid;
               lo = mid + 1;
            } else {
               hi = mid - 1;
            }
         }

         return found;
      }
   }

   @Environment(EnvType.CLIENT)
   private record Search(String url, String title, String artist) {
   }

   @Environment(EnvType.CLIENT)
   public enum State {
      LOADING,
      SYNCED,
      ESTIMATED,
      NONE;
   }
}
