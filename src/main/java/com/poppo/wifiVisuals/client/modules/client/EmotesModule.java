package com.poppo.wifiVisuals.client.modules.client;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.EmoteMusic;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Keys;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.emotes.EmoteClip;
import com.poppo.wifiVisuals.client.emotes.EmoteWheel;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.gui.WardrobeScreen;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.entity.Entity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class EmotesModule extends Module {
   public static final KeyBinding KEY = KeyBindingHelper.registerKeyBinding(Mc.keyBinding("key.move-visuals.emotes", 66));
   public static final int WHEEL = 8;
   private static final String NONE = "none";
   private static final String[] FIRST = new String[]{
      "take_the_l", "orange_justice", "maybach_bounce", "chicken_jockey", "six_seven", "aura_farming", "ninja_style", "blue_bands"
   };
   public final ActionSetting open = this.add(new ActionSetting("open_emotes", WardrobeScreen::emotes));
   public final BoolSetting view = this.add(new BoolSetting("view", true));
   public final BoolSetting others = this.add(new BoolSetting("others", true));
   public final NumberSetting volume = this.add(new NumberSetting("volume", 60.0, 0.0, 100.0, 5.0).unit("%"));
   public final BoolSetting ownSound = this.add(new BoolSetting("own_sound", true)).visibleIf(() -> this.volume.d() > 0.0);
   public final BoolSetting othersSound = this.add(new BoolSetting("others_sound", true)).visibleIf(() -> this.volume.d() > 0.0 && this.others.on());
   private final EmotesModule.Place[] places = new EmotesModule.Place[8];
   private static String shown = FIRST[0];
   private static long shownAt = System.nanoTime();

   public EmotesModule() {
      super("emotes", Category.ENTITY, "sparkle");
      this.alwaysOn();

      for (int i = 0; i < 8; i++) {
         this.places[i] = this.add(new EmotesModule.Place(i));
      }
   }

   public List<EmoteClip.Info> wheel() {
      List<EmoteClip.Info> out = new ArrayList();

      for (EmotesModule.Place p : this.places) {
         out.add(EmoteClip.info(p.get()));
      }

      return out;
   }

   public int place(String id) {
      for (int i = 0; i < 8; i++) {
         if (this.places[i].is(id)) {
            return i;
         }
      }

      return -1;
   }

   public int free() {
      return this.place("none");
   }

   public void put(int i, String id) {
      int was = id == null ? -1 : this.place(id);
      if (was >= 0) {
         this.places[was].set(this.places[i].get());
      }

      this.places[i].set(id == null ? "none" : id);
   }

   @Override
   public boolean bindable() {
      return true;
   }

   @Override
   public int key() {
      Key bound = KeyBindingHelper.getBoundKeyOf(KEY);
      return bound.getCategory() == Type.field_1668 ? bound.getCode() : -1;
   }

   @Override
   public String keyName() {
      if (KEY.isUnbound()) {
         return null;
      }

      int key = this.key();
      return key > 0 ? Keys.name(key) : KEY.getBoundKeyLocalizedText().getString();
   }

   @Override
   public void setKey(int key) {
      bind(key > 0 ? Type.field_1668.createFromCode(key) : InputUtil.UNKNOWN_KEY);
   }

   public static void bind(Key key) {
      KEY.setBoundKey(key);
      KeyBinding.updateKeysByCode();
      mc.options.write();
   }

   @Override
   public void loadKey(int key) {
   }

   @Override
   public void onTick() {
      while (KEY.wasPressed()) {
         if (mc.currentScreen == null) {
            mc.setScreen(new EmoteWheel());
         }
      }
   }

   @Override
   public void onAttack(Entity target) {
      Emotes.stop();
   }

   @Override
   public void renderWorld(float tickDelta) {
      Emotes.render(tickDelta);
   }

   public static void show(String id) {
      if (id != null && !id.equals(shown)) {
         shown = id;
         shownAt = System.nanoTime();
      }
   }

   public static String shown() {
      return shown;
   }

   public static void hover(String id) {
      show(id);
      Emotes.hear(id, shownAt);
   }

   public void prepare() {
      if (this.volume.d() > 0.0 && this.ownSound.on()) {
         EmoteMusic.prepare(this.wheel().stream().filter(Objects::nonNull).map(EmoteClip.Info::id).toList());
      }
   }

   @Override
   public Play preview() {
      return new Play() {
         private int turn;

         @Override
         public void start(Stage s) {
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.hero().at(0.0, 0.0, 0.0).face(0.0F);
            s.hero().visible = false;
            if (!s.clear()) {
               s.focus(0.0, 1.1, 0.0, 5.4F);
            }
         }

         @Override
         public void tick(Stage s, int t) {
            if (!s.clear() && t % 70 == 0) {
               List<EmoteClip.Info> all = new ArrayList(EmotesModule.this.wheel());
               all.removeIf(Objects::isNull);
               if (!all.isEmpty()) {
                  EmotesModule.show(((EmoteClip.Info)all.get(this.turn++ % all.size())).id());
               }
            }
         }

         @Override
         public void frame(Stage s, float partial) {
            Emotes.preview(s.hero().entity, EmotesModule.shown, (System.nanoTime() - EmotesModule.shownAt) / 1.0E9, s.clear() ? 0.0F : 18.0F, partial);
         }
      };
   }

   @Environment(EnvType.CLIENT)
   private static final class Place extends ModeSetting {
      Place(int i) {
         super("wheel_" + (i + 1), EmotesModule.FIRST[i], ids());
         this.visibleIf(() -> false);
      }

      private static List<String> ids() {
         List<String> out = new ArrayList(List.of("none"));

         for (EmoteClip.Info e : EmoteClip.list()) {
            out.add(e.id());
         }

         return List.copyOf(out);
      }

      @Override
      public String displayName() {
         return Lang.get("wifi.module.emotes") + " " + this.id.substring(this.id.length() - 1);
      }

      @Override
      public String modeName(String mode) {
         EmoteClip.Info e = EmoteClip.info(mode);
         return e == null ? "-" : e.name();
      }
   }
}
