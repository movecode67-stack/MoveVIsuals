package com.poppo.wifiVisuals.client.wardrobe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.util.Lang;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public final class Wardrobe {
   public static final String WINGS = "skrzydla";
   public static final String HEAD = "glowa";
   public static final String FACE = "twarz";
   public static final String PET = "pet";
   public static final String GLOVES = "rekawice";
   public static final String SLIPPERS = "kapcie";
   public static final String AURA = "aura";
   public static final String BALLOON = "balonik";
   public static final String BACK = "bron";
   public static final String TRAIL = "slad";
   public static final String[] SLOTS = new String[]{"skrzydla", "glowa", "twarz", "pet", "rekawice", "kapcie", "aura", "balonik", "bron", "slad"};
   public static final String HEIGHT = "wysokosc";
   public static final int MOST = 16;
   public static final int MAX_OUTFITS = 24;
   public static final int MAX_NAME = 24;
   public static final int MAX_CODE = 320;
   private static final String WHOLE_FACE = "maska_kitsune";
   private static final Pattern ID = Pattern.compile("[a-z0-9_]{2,40}");
   private static final Pattern QUARTERS = Pattern.compile("y_m?[0-9]{1,2}");
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("wardrobe.json");
   private static final Map<String, Wardrobe.Item> ITEMS = new LinkedHashMap();
   private static final Map<String, String> worn = new LinkedHashMap();
   private static final List<Wardrobe.Outfit> outfits = new ArrayList();
   private static String kept;

   private Wardrobe() {
   }

   public static Wardrobe.Item item(String id) {
      return id == null ? null : (Wardrobe.Item)ITEMS.get(id);
   }

   public static List<Wardrobe.Item> in(String slot) {
      return ITEMS.values().stream().filter(i -> i.slot.equals(slot)).toList();
   }

   public static Map<String, String> worn() {
      return worn;
   }

   public static boolean wears(String slot) {
      return worn.containsKey(slot);
   }

   public static List<Wardrobe.Outfit> outfits() {
      return outfits;
   }

   public static void wear(String slot, String id) {
      if (slot.equals("twarz")) {
         if (id == null) {
            kept = (String)worn.remove("wysokosc");
         } else if (kept != null && worn.get("twarz") == null) {
            worn.put("wysokosc", kept);
         }
      }

      if (id == null) {
         worn.remove(slot);
      } else {
         worn.put(slot, id);
         if (slot.equals("skrzydla")) {
            worn.remove("bron");
         } else if (slot.equals("bron")) {
            worn.remove("skrzydla");
         }
      }

      save();
   }

   public static boolean adjustable(String id) {
      return id != null && !id.equals("maska_kitsune");
   }

   public static float lift(Map<String, String> outfit) {
      String v = (String)outfit.get("wysokosc");
      return v != null && adjustable((String)outfit.get("twarz")) ? quarters(v) / 4.0F : 0.0F;
   }

   private static int quarters(String v) {
      if (v != null && QUARTERS.matcher(v).matches()) {
         boolean down = v.charAt(2) == 'm';
         int n = Integer.parseInt(v.substring(down ? 3 : 2));
         return Math.max(-16, Math.min(16, down ? -n : n));
      } else {
         return 0;
      }
   }

   public static void lift(int quarters, boolean save) {
      int n = Math.max(-16, Math.min(16, quarters));
      if (n == 0) {
         worn.remove("wysokosc");
      } else {
         worn.put("wysokosc", n < 0 ? "y_m" + -n : "y_" + n);
      }

      if (save) {
         save();
      }
   }

   public static int count(Map<String, String> outfit) {
      return outfit.size() - (outfit.containsKey("wysokosc") ? 1 : 0);
   }

   public static void wearAll(Map<String, String> next) {
      Map<String, String> copy = new LinkedHashMap(next);
      worn.clear();
      worn.putAll(copy);
      save();
   }

   public static boolean keep(String name, Map<String, String> what) {
      if (outfits.size() < 24 && !what.isEmpty()) {
         outfits.add(new Wardrobe.Outfit(name, what));
         save();
         return true;
      } else {
         return false;
      }
   }

   public static void rename(Wardrobe.Outfit o, String name) {
      o.name = name;
      save();
   }

   public static void delete(Wardrobe.Outfit o) {
      outfits.remove(o);
      save();
   }

   public static Wardrobe.Outfit next(Map<String, String> now) {
      if (outfits.isEmpty()) {
         return null;
      }

      int at = -1;

      for (int i = 0; i < outfits.size(); i++) {
         if (((Wardrobe.Outfit)outfits.get(i)).worn.equals(now)) {
            at = i;
         }
      }

      return (Wardrobe.Outfit)outfits.get((at + 1) % outfits.size());
   }

   public static String code(Map<String, String> outfit) {
      StringBuilder out = new StringBuilder();

      for (String slot : SLOTS) {
         Wardrobe.Item i = item((String)outfit.get(slot));
         if (i != null) {
            out.append(out.isEmpty() ? "" : ",").append(i.id);
         }
      }

      if (outfit.get("wysokosc") != null && item((String)outfit.get("twarz")) != null) {
         out.append(',').append((String)outfit.get("wysokosc"));
      }

      return out.length() > 320 ? "" : out.toString();
   }

   public static Map<String, String> parse(String code) {
      if (code != null && !code.isEmpty() && code.length() <= 320) {
         Map<String, String> out = new LinkedHashMap();
         String height = null;

         for (String id : code.split(",", SLOTS.length + 2)) {
            Wardrobe.Item i = item(id);
            if (i != null) {
               out.putIfAbsent(i.slot, id);
            } else if (quarters(id) != 0) {
               height = id;
            }
         }

         if (height != null && out.containsKey("twarz")) {
            out.put("wysokosc", height);
         }

         return out.isEmpty() ? Map.of() : out;
      } else {
         return Map.of();
      }
   }

   public static Map<String, String> known(JsonElement from) {
      Map<String, String> out = read(from);
      out.entrySet().removeIf(e -> {
         Wardrobe.Item i = ((String)e.getKey()).equals("wysokosc") ? null : item((String)e.getValue());
         return !((String)e.getKey()).equals("wysokosc") && (i == null || !i.slot.equals(e.getKey()));
      });
      if (!out.containsKey("twarz")) {
         out.remove("wysokosc");
      }

      return out.isEmpty() ? Map.of() : out;
   }

   private static void load() {
      try {
         if (!Files.isRegularFile(FILE, new LinkOption[0])) {
            return;
         }

         if (Files.size(FILE) > 262144L) {
            throw new IOException("Too large");
         }

         JsonObject o = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
         worn.putAll(read(o.get("worn")));
         JsonElement var2 = o.get("outfits");
         if (var2 instanceof JsonArray) {
            for (JsonElement e : (JsonArray)var2) {
               if (e instanceof JsonObject z && outfits.size() < 24) {
                  String name = z.get("name") instanceof JsonPrimitive p ? p.getAsString() : "";
                  outfits.add(new Wardrobe.Outfit(name.length() > 24 ? name.substring(0, 24) : name, read(z.get("worn"))));
               }
            }
         }
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.warn("Could not read the worn cosmetics", e);
      }
   }

   private static Map<String, String> read(JsonElement from) {
      Map<String, String> out = new LinkedHashMap();
      if (from instanceof JsonObject o) {
         for (String slot : SLOTS) {
            if (o.get(slot) instanceof JsonPrimitive p && p.isString() && ID.matcher(p.getAsString()).matches()) {
               out.put(slot, p.getAsString());
            }
         }

         if (out.containsKey("twarz") && o.get("wysokosc") instanceof JsonPrimitive p && p.isString() && quarters(p.getAsString()) != 0) {
            out.put("wysokosc", p.getAsString());
         }

         return out;
      } else {
         return out;
      }
   }

   private static JsonObject write(Map<String, String> from) {
      JsonObject o = new JsonObject();

      for (String slot : SLOTS) {
         if (from.get(slot) != null) {
            o.addProperty(slot, (String)from.get(slot));
         }
      }

      if (from.get("twarz") != null && from.get("wysokosc") != null) {
         o.addProperty("wysokosc", (String)from.get("wysokosc"));
      }

      return o;
   }

   private static void save() {
      JsonObject o = new JsonObject();
      o.add("worn", write(worn));
      JsonArray sets = new JsonArray();

      for (Wardrobe.Outfit s : outfits) {
         JsonObject z = new JsonObject();
         z.addProperty("name", s.name);
         z.add("worn", write(s.worn));
         sets.add(z);
      }

      o.add("outfits", sets);
      Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");

      try {
         Files.createDirectories(FILE.getParent(), new FileAttribute[0]);
         Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8, new OpenOption[0]);

         try {
            Files.move(tmp, FILE, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, FILE, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         }
      } catch (IOException e) {
         WifiVisualsClient.LOGGER.error("Could not save the worn cosmetics", e);
      }
   }

   static {
      try {
         InputStream in = Wardrobe.class.getResourceAsStream("/assets/move-visuals/kosmetyki/lista.json");

         try {
            if (in == null) {
               throw new IOException("Missing list");
            }

            for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
               JsonObject o = e.getAsJsonObject();
               String id = o.get("id").getAsString();
               ITEMS.put(id, new Wardrobe.Item(id, o.get("kat").getAsString(), o.get("nazwa").getAsString()));
            }
         } catch (Throwable var6) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (in != null) {
            in.close();
         }
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.error("Could not read the list of cosmetics", e);
      }

      load();
   }

   @Environment(EnvType.CLIENT)
   public record Item(String id, String slot, String polish) {
      public String name() {
         return Lang.getOr("wifi.cosmetic." + this.id, this.polish);
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Outfit {
      public String name;
      public final Map<String, String> worn;

      public Outfit(String name, Map<String, String> worn) {
         this.name = name;
         this.worn = new LinkedHashMap(worn);
      }
   }
}
