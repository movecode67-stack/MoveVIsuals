package com.poppo.wifiVisuals.client.modules.client;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.CapeSync;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.cosmetics.BalloonDesign;
import com.poppo.wifiVisuals.client.cosmetics.BalloonRig;
import com.poppo.wifiVisuals.client.cosmetics.HatDesign;
import com.poppo.wifiVisuals.client.cosmetics.HatRig;
import com.poppo.wifiVisuals.client.cosmetics.Look;
import com.poppo.wifiVisuals.client.cosmetics.OldWardrobe;
import com.poppo.wifiVisuals.client.cosmetics.WingDesigns;
import com.poppo.wifiVisuals.client.cosmetics.WingRig;
import com.poppo.wifiVisuals.client.gui.WardrobeScreen;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.hud.Notifications;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.modules.entity.Wings;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticBalloon;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticDraw;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticTrail;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public class Cosmetics extends Module {
   public static final String ID = "cosmetics";
   private static Cosmetics instance;
   public static final KeyBinding NEXT_OUTFIT = KeyBindingHelper.registerKeyBinding(Mc.keyBinding("key.move-visuals.next_outfit", -1));
   private static final String[] FIRST = new String[]{"skrzydla", "glowa", "balonik"};
   public static boolean walking;
   private static boolean worldPass;
   public final ActionSetting open = this.add(new ActionSetting("open_wardrobe", WardrobeScreen::open));
   public final BoolSetting show = this.add(new BoolSetting("show", true));
   public final BoolSetting others = this.add(new BoolSetting("others", true));
   public final NumberSetting othersNear = this.add(new NumberSetting("others_near", 15.0, 1.0, 40.0, 1.0)).visibleIf(this.others::on);
   public final BoolSetting hat = this.add(new BoolSetting("hat", false).section("wifi.section.hat"));
   public final ModeSetting hatStyle = this.add(new ModeSetting("hat_style", HatDesign.WAYFARER.id, HatDesign.ids()));
   public final ModeSetting hatMode = this.add(new ModeSetting("hat_mode", "hat_replace", "hat_replace", "hat_add"))
      .visibleIf(() -> this.hat.on() || Wardrobe.wears("glowa"));
   public final BoolSetting hatAnimations = this.add(new BoolSetting("hat_animations", true));
   public final BoolSetting hatCustomColors = this.add(new BoolSetting("hat_custom_colors", false));
   public final ColorSetting hatColor = this.add(new ColorSetting("hat_color", -14408668)).visibleIf(this.hatCustomColors::on);
   public final ColorSetting bandColor = this.add(new ColorSetting("band_color", -2051502)).visibleIf(this.hatCustomColors::on);
   public final BoolSetting balloon = this.add(new BoolSetting("balloon", false).section("wifi.section.balloon"));
   public final ModeSetting balloonStyle = this.add(new ModeSetting("balloon_style", BalloonDesign.FOIL_STAR.id, BalloonDesign.ids()));
   public final BoolSetting balloonHideFirstPerson = this.add(new BoolSetting("balloon_hide_first_person", false));
   public final BoolSetting balloonCustomColor = this.add(new BoolSetting("balloon_custom_color", false));
   public final ColorSetting balloonColor = this.add(new ColorSetting("balloon_color", -1562566)).visibleIf(this.balloonCustomColor::on);
   private final WingRig wings = new WingRig();
   private final WingRig.Params wingParams = new WingRig.Params();
   private final BalloonRig balloons = new BalloonRig();
   private static WorldDraw.Batch solids;
   private static WorldDraw.Batch sprites;
   private final CosmeticBalloon balloonOnString = new CosmeticBalloon();
   private final Map<Integer, CosmeticBalloon> otherBalloons = new HashMap();
   private static final Set<Integer> NEAREST = new HashSet();
   private static long sortedAt;
   private boolean started;
   private boolean hadHat;
   private boolean hadBalloon;
   private boolean hadWings;

   public Cosmetics() {
      super("cosmetics", Category.CLIENT, "hat");
      this.alwaysOn();
      instance = this;
   }

   private static Cosmetics get() {
      if (instance == null) {
         instance = Wifi.modules() != null ? Wifi.modules().get(Cosmetics.class) : null;
      }

      return instance;
   }

   @Override
   public Play preview() {
      return new Play() {
         private boolean hats;
         private boolean balloonCard;

         @Override
         public void start(Stage s) {
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            if (s.clear()) {
               s.hero().at(0.0, 0.0, 0.0).face(0.0F);
            } else {
               s.hero().at(0.0, 0.0, 0.0).face(12.0F);
               s.hero().entity.equipStack(EquipmentSlot.field_6173, ItemStack.EMPTY);
               this.hats = s.showsOption(Cosmetics.this.hatStyle) || s.showsOption(Cosmetics.this.hatMode);
               this.balloonCard = s.showsOption(Cosmetics.this.balloonStyle);
               if (this.balloonCard) {
                  s.skyOnly(true);
                  s.focus(0.0, 1.59, 0.0, 1.43F);
               } else if (this.hats) {
                  if (s.showsOption(Cosmetics.this.hatMode) && Cosmetics.this.hatMode.is("hat_add")) {
                     s.hero().entity.equipStack(EquipmentSlot.field_6169, new ItemStack(Items.field_8805));
                  }

                  s.focus(0.0, 1.81, 0.0, 1.64F);
               } else {
                  s.focus(0.32, 1.95, 0.0, 5.02F);
               }
            }
         }

         @Override
         public void tick(Stage s, int t) {
            if (s.clear()) {
               s.hero().stride(Cosmetics.walking ? 0.12 : 0.0);
            } else {
               s.hero().yaw = 13.0F + 36.0F * (float)Math.sin(t * 0.045);
            }
         }

         @Override
         public void frame(Stage s, float partial) {
            if (!s.clear()) {
               if (!this.balloonCard) {
                  Cosmetics.this.drawCosmetics(partial, this.hats);
               } else {
                  WorldDraw.beginFrame();
                  if (Cosmetics.solids == null) {
                     Cosmetics.initBatches();
                  }

                  BalloonDesign design = BalloonDesign.at(Cosmetics.this.balloonStyle.index());
                  BalloonRig.sample(
                     Cosmetics.solids.begin(),
                     Cosmetics.sprites.begin(),
                     WorldDraw.camera(),
                     design,
                     Cosmetics.this.balloonCustomColor.on() ? Cosmetics.this.balloonColor.color() : design.body,
                     Scene.current().clockTime()
                  );
                  BalloonDesign.flush();
                  Cosmetics.solids.draw();
                  Cosmetics.sprites.draw();
               }
            } else {
               Cosmetics.this.renderWorld(partial);
               Map<String, String> outfit = s.outfit(s.hero().entity);
               String trail = outfit == null ? null : (String)outfit.get("slad");
               if (Cosmetics.walking && trail != null) {
                  CosmeticTrail.preview(trail, 0.5, 3200.0, 0.5);
               }

               if (s.dressedByModules()) {
                  Wings own = Wifi.modules().get(Wings.class);
                  if (own != null && own.isEnabled() && !Wardrobe.wears("skrzydla")) {
                     own.renderWorld(partial);
                  }

                  Capes cape = Wifi.modules().get(Capes.class);
                  if (cape != null && cape.isEnabled()) {
                     cape.renderWorld(partial);
                  }
               }
            }
         }
      };
   }

   public static boolean othersOn() {
      Cosmetics c = get();
      return c != null && c.others.on();
   }

   public static boolean shown() {
      Cosmetics c = get();
      return c != null && c.show.on();
   }

   public static boolean othersOutfit(PlayerEntity p) {
      Cosmetics c = get();
      if (c != null && c.others.on()) {
         long now = System.nanoTime();
         if (now - sortedAt > 250000000L && mc.world != null && mc.player != null) {
            sortedAt = now;

            @Environment(EnvType.CLIENT)
            record Far(int id, double distance) {
            }

            List<Far> all = new ArrayList();

            for (PlayerEntity o : mc.world.getPlayers()) {
               if (o != mc.player && CapeSync.outfitOf(o) != null) {
                  all.add(new Far(o.getId(), Math.sqrt(o.squaredDistanceTo(mc.player)) - (NEAREST.contains(o.getId()) ? 2 : 0)));
               }
            }

            all.sort(Comparator.comparingDouble(Far::distance));
            NEAREST.clear();

            for (int i = 0; i < all.size() && i < c.othersNear.i(); i++) {
               NEAREST.add(((Far)all.get(i)).id);
            }
         }

         return NEAREST.contains(p.getId());
      } else {
         return false;
      }
   }

   public static ModeSetting style(String slot) {
      return switch (slot) {
         case "skrzydla" -> Wifi.modules().get(Wings.class).style;
         case "glowa" -> get().hatStyle;
         case "balonik" -> get().balloonStyle;
         default -> null;
      };
   }

   public static boolean firstKindOn(String slot) {
      if (Wardrobe.wears(slot)) {
         return false;
      }

      return switch (slot) {
         case "skrzydla" -> Wifi.modules().<Wings>get(Wings.class).isEnabled() && !Wardrobe.wears("bron");
         case "glowa" -> get().hat.on();
         case "balonik" -> get().balloon.on();
         default -> false;
      };
   }

   public static Map<String, String> all() {
      Map<String, String> all = new LinkedHashMap(Wardrobe.worn());

      for (String slot : FIRST) {
         if (firstKindOn(slot)) {
            all.put(slot, style(slot).get());
         }
      }

      return all;
   }

   public static void wear(String slot, String id) {
      Wardrobe.wear(slot, id);
      if (id != null) {
         switchFirstKind(slot.equals("bron") ? "skrzydla" : slot, false);
      }
   }

   public static void wearFirstKind(String slot, String style) {
      if (style != null) {
         style(slot).set(style);
         Wardrobe.wear(slot, null);
         if (slot.equals("skrzydla")) {
            Wardrobe.wear("bron", null);
         }
      }

      switchFirstKind(slot, style != null);
   }

   public static void wearAll(Map<String, String> outfit) {
      Map<String, String> own = new LinkedHashMap();
      outfit.forEach((slotx, idx) -> {
         if (slotx.equals("wysokosc") || Wardrobe.item(idx) != null) {
            own.put(slotx, idx);
         }
      });
      Wardrobe.wearAll(own);

      for (String slot : FIRST) {
         String id = (String)outfit.get(slot);
         boolean on = id != null && style(slot).modes.contains(id);
         if (on) {
            style(slot).set(id);
         }

         switchFirstKind(slot, on);
      }
   }

   private static void switchFirstKind(String slot, boolean on) {
      switch (slot) {
         case "glowa":
            get().hat.set(on);
            break;
         case "balonik":
            get().balloon.set(on);
            break;
         case "skrzydla":
            Wifi.modules().<Wings>get(Wings.class).setEnabled(on, false);
      }
   }

   @Override
   public void onTick() {
      Wings w = Wifi.modules().get(Wings.class);
      boolean h = this.hat.on();
      boolean b = this.balloon.on();
      boolean g = w != null && w.isEnabled();
      if (this.started) {
         if (h && !this.hadHat && Wardrobe.wears("glowa")) {
            Wardrobe.wear("glowa", null);
         }

         if (b && !this.hadBalloon && Wardrobe.wears("balonik")) {
            Wardrobe.wear("balonik", null);
         }

         if (g && !this.hadWings) {
            if (Wardrobe.wears("skrzydla")) {
               Wardrobe.wear("skrzydla", null);
            }

            if (Wardrobe.wears("bron")) {
               Wardrobe.wear("bron", null);
            }
         }
      }

      this.started = true;
      this.hadHat = h;
      this.hadBalloon = b;
      this.hadWings = g;

      while (NEXT_OUTFIT.wasPressed()) {
         Wardrobe.Outfit next = Wardrobe.next(all());
         if (next != null) {
            wearAll(next.worn);
            Notifications.push(this.displayName(), next.name, this.icon, true);
         }
      }
   }

   public static Look ownLook() {
      Cosmetics c = get();
      if (c == null) {
         return Look.NOTHING;
      }

      Wings w = Wifi.modules().get(Wings.class);
      boolean wingsOn = w != null && w.isEnabled() && !Wardrobe.wears("skrzydla");
      int hatMode = !c.hatShown() ? 0 : (c.hatMode.is("hat_add") ? 2 : 1);
      HatDesign hat = HatDesign.at(c.hatStyle.index());
      BalloonDesign balloon = BalloonDesign.at(c.balloonStyle.index());
      return new Look(
         wingsOn ? OldWardrobe.wingNumber(w.style.get(), w.style.index()) : -1,
         wingsOn ? w.bodyColor(true) : 0,
         wingsOn ? w.accentColor() : 0,
         hatMode,
         c.hatCustomColors.on() ? c.hatColor.color() : hat.body,
         c.hatCustomColors.on() ? c.bandColor.color() : hat.trim,
         c.balloonShown(),
         c.balloonCustomColor.on() ? c.balloonColor.color() : balloon.body,
         c.hatStyle.index(),
         c.balloonStyle.index(),
         0,
         0,
         0,
         0
      );
   }

   private boolean hatShown() {
      return this.hat.on() && this.show.on() && !Wardrobe.wears("glowa");
   }

   private boolean balloonShown() {
      return this.balloon.on() && this.show.on() && !Wardrobe.wears("balonik");
   }

   public static void worldPass(boolean on) {
      worldPass = on;
   }

   public static boolean hidesHelmet(int entityId) {
      Cosmetics c = get();
      if (c != null && mc.world != null && mc.player != null) {
         PlayerEntity wearer = CosmeticDraw.wearer(entityId);
         Map<String, String> outfit = wearer == null ? null : CosmeticDraw.outfit(wearer);
         if (outfit != null && Wardrobe.item((String)outfit.get("glowa")) != null) {
            return !c.hatMode.is("hat_add");
         } else if (!worldPass) {
            return false;
         } else if (entityId == mc.player.getId()) {
            return c.hatShown() && !c.hatMode.is("hat_add");
         } else if (!c.others.on()) {
            return false;
         } else if (mc.world.getEntityById(entityId) instanceof PlayerEntity p && !(p.squaredDistanceTo(mc.player) > 4096.0)) {
            Look look = CapeSync.lookOf(p);
            return look != null && look.hat() == 1;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public void onDisable() {
      this.wings.clear();
      this.balloons.clear();
   }

   private void wardrobeBalloons(PlayerEntity me, float tickDelta, boolean previewing) {
      Map<String, String> outfit = Stage.firstPerson() ? null : CosmeticDraw.outfit(me);
      String id = outfit == null ? null : (String)outfit.get("balonik");
      if (id == null) {
         this.balloonOnString.forget();
      } else {
         this.balloonOnString.draw(me, id, tickDelta);
      }

      if (!previewing && this.others.on()) {
         Set<Integer> seen = new HashSet();

         for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != me && !(p.squaredDistanceTo(me) > 2304.0)) {
               Map<String, String> worn = CosmeticDraw.outfit(p);
               String theirs = worn == null ? null : (String)worn.get("balonik");
               if (theirs != null) {
                  seen.add(p.getId());
                  ((CosmeticBalloon)this.otherBalloons.computeIfAbsent(p.getId(), k -> new CosmeticBalloon())).draw(p, theirs, tickDelta);
               }
            }
         }

         this.otherBalloons.keySet().retainAll(seen);
         CosmeticBalloon.drawAll();
      } else {
         if (!previewing) {
            this.otherBalloons.clear();
         }

         CosmeticBalloon.drawAll();
      }
   }

   @Override
   public void renderWorld(float tickDelta) {
      this.drawCosmetics(tickDelta, false);
   }

   private static void initBatches() {
      solids = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 262144);
      sprites = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 8192);
   }

   private void drawCosmetics(float tickDelta, boolean hatsOnly) {
      PlayerEntity me = Stage.self();
      if (me != null && mc.world != null) {
         boolean previewing = Stage.previewing();
         Stage stage = Stage.current();
         boolean showroom = stage != null && stage.clear();
         boolean modules = !showroom || stage.dressedByModules();
         this.wardrobeBalloons(me, tickDelta, previewing);
         boolean card = previewing && !showroom && Stage.previewed() == this;
         boolean showHat = this.hatShown() && modules || card;
         boolean showBalloon = !hatsOnly
            && (this.balloonShown() && modules || card)
            && (previewing || !this.balloonHideFirstPerson.on() || !Stage.firstPerson());
         boolean showOthers = this.others.on() && !previewing;
         Map<String, String> saved = showroom && !modules ? stage.outfit(me) : Map.of();
         int savedHat = saved == null ? -1 : this.hatStyle.modes.indexOf(saved.getOrDefault("glowa", ""));
         int savedBalloon = saved == null ? -1 : this.balloonStyle.modes.indexOf(saved.getOrDefault("balonik", ""));
         int savedWings = saved == null ? -1 : style("skrzydla").modes.indexOf(saved.getOrDefault("skrzydla", ""));
         if (showHat || showBalloon || showOthers || savedHat >= 0 || savedBalloon >= 0 || savedWings >= 0) {
            WorldDraw.beginFrame();
            Vec3d cam = WorldDraw.camera();
            if (solids == null) {
               initBatches();
            }

            VertexConsumer solid = solids.begin();
            VertexConsumer sprite = sprites.begin();
            float dt = Scene.paused() ? 0.0F : Math.min(0.05F, Frame.delta());
            double now = Scene.now();
            this.wings.begin();
            this.balloons.begin();
            if (showHat && !Stage.firstPerson()) {
               HatDesign design = HatDesign.at(this.hatStyle.index());
               HatRig.draw(
                  me,
                  tickDelta,
                  cam,
                  design,
                  this.hatCustomColors.on() ? this.hatColor.color() : design.body,
                  this.hatCustomColors.on() ? this.bandColor.color() : design.trim,
                  this.hatMode.is("hat_add"),
                  this.hatAnimations.on()
               );
            }

            if (showBalloon) {
               BalloonDesign design = BalloonDesign.at(this.balloonStyle.index());
               this.balloons.draw(solid, sprite, me, tickDelta, dt, now, cam, design, this.balloonCustomColor.on() ? this.balloonColor.color() : design.body);
            }

            if (savedHat >= 0) {
               HatDesign design = HatDesign.at(savedHat);
               HatRig.draw(me, tickDelta, cam, design, design.body, design.trim, false, this.hatAnimations.on());
            }

            if (savedBalloon >= 0) {
               BalloonDesign design = BalloonDesign.at(savedBalloon);
               this.balloons.draw(solid, sprite, me, tickDelta, dt, now, cam, design, design.body);
            }

            if (savedWings >= 0) {
               this.wingParams.style = OldWardrobe.wingNumber((String)style("skrzydla").modes.get(savedWings), savedWings);
               boolean mesh = this.wingParams.style < 6;
               this.wingParams.body = mesh ? WingDesigns.PALETTES[this.wingParams.style][1] | 0xFF000000 : -1;
               this.wingParams.accent = mesh ? WingDesigns.PALETTES[this.wingParams.style][2] | 0xFF000000 : -1;
               this.wings.draw(me, this.wingParams, tickDelta, dt, now, cam, solid, sprite);
            }

            if (showOthers) {
               for (PlayerEntity p : mc.world.getPlayers()) {
                  if (p != me && !(p.squaredDistanceTo(me) > 4096.0)) {
                     Look look = CapeSync.lookOf(p);
                     if (look != null) {
                        if (look.wings() != -1) {
                           this.wingParams.style = look.wings();
                           this.wingParams.body = look.wingBody();
                           this.wingParams.accent = look.wingAccent();
                           this.wings.draw(p, this.wingParams, tickDelta, dt, now, cam, solid, sprite);
                        }

                        if (look.hat() != 0) {
                           HatRig.draw(
                              p, tickDelta, cam, HatDesign.at(look.hatModel()), look.hatFelt(), look.hatBand(), look.hat() == 2, this.hatAnimations.on()
                           );
                        }

                        if (look.balloon()) {
                           this.balloons.draw(solid, sprite, p, tickDelta, dt, now, cam, BalloonDesign.at(look.balloonModel()), look.balloonColor());
                        }
                     }
                  }
               }
            }

            this.wings.end();
            this.balloons.end();
            HatDesign.flush();
            BalloonDesign.flush();
            solids.draw();
            sprites.draw();
         }
      }
   }
}
