package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class DamageNumbers extends Module {
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 2.0, 0.05));
   public final ModeSetting font = this.add(new ModeSetting("font", "inter", "inter", "poppins", "serif", "italic", "minecraft"));
   public final BoolSetting heals = this.add(new BoolSetting("heals", true));
   public final BoolSetting onlyMine = this.add(new BoolSetting("only_mine", false));
   public final ColorSetting low = this.add(new ColorSetting("low", -1).section("wifi.section.colors"));
   public final ColorSetting yellow = this.add(new ColorSetting("yellow", -8367));
   public final ColorSetting orange = this.add(new ColorSetting("orange", -27080));
   public final ColorSetting high = this.add(new ColorSetting("high", -48565));
   public final NumberSetting yellowAt = this.add(new NumberSetting("yellow_at", 3.0, 0.1, 40.0, 0.1).section("wifi.section.details"));
   public final NumberSetting orangeAt = this.add(new NumberSetting("orange_at", 6.0, 0.1, 40.0, 0.1));
   public final NumberSetting redAt = this.add(new NumberSetting("red_at", 10.0, 0.1, 40.0, 0.1));
   private final Scene.Local<Map<Integer, Float>> healthMaps = Scene.local(HashMap::new);
   private final Scene.Local<List<DamageNumbers.Num>> numLists = Scene.local(ArrayList::new);
   private final Random random = new Random();
   private long lastAttack;
   private static final Map<Object, WorldDraw.Batch> BATCHES = new HashMap();

   public DamageNumbers() {
      super("damage_numbers", Category.ENTITY, "numbers");
   }

   @Override
   public void onDisable() {
      this.healthMaps.get().clear();
      this.numLists.get().clear();
   }

   @Override
   public Play preview() {
      return Plays.hitsTicking(this);
   }

   @Override
   public void onAttack(Entity target) {
      this.lastAttack = System.currentTimeMillis();
   }

   private SdfFont font() {
      SdfFont f = switch ((String)this.font.get()) {
         case "poppins" -> Fonts.POPPINS;
         case "serif" -> Fonts.SERIF;
         case "italic" -> Fonts.ITALIC;
         case "minecraft" -> Fonts.minecraft();
         default -> Fonts.DISPLAY;
      };
      return f != null ? f : Fonts.DISPLAY;
   }

   @Override
   public void onTick() {
      if (this.font.is("minecraft")) {
         Fonts.minecraft();
      }

      PlayerEntity me = Stage.self();
      if (mc.world != null && me != null) {
         Map<Integer, Float> health = this.healthMaps.get();
         Map<Integer, Float> seen = new HashMap();

         for (Entity e : Stage.entities()) {
            if (e instanceof LivingEntity l && !(me.squaredDistanceTo(e) > 1024.0)) {
               float hp = l.getHealth() + l.getAbsorptionAmount();
               Float prev = (Float)health.get(e.getId());
               seen.put(e.getId(), hp);
               if (prev != null) {
                  float diff = hp - prev;
                  if (!(Math.abs(diff) < 0.05F)
                     && (!(diff > 0.0F) || this.heals.on())
                     && (!(diff < 0.0F) || !this.onlyMine.on() || System.currentTimeMillis() - this.lastAttack <= 600L)
                     && (e != me || !Stage.firstPerson())) {
                     this.spawn(l, diff);
                  }
               }
            }
         }

         health.clear();
         health.putAll(seen);
      }
   }

   private void spawn(LivingEntity e, float diff) {
      DamageNumbers.Num n = new DamageNumbers.Num();
      n.x = e.getX() + (this.random.nextDouble() - 0.5) * e.getWidth();
      n.y = e.getY() + e.getHeight() * 0.85;
      n.z = e.getZ() + (this.random.nextDouble() - 0.5) * e.getWidth();
      n.vx = (this.random.nextFloat() - 0.5F) * 0.8F;
      n.vy = 1.6F + this.random.nextFloat() * 0.6F;
      n.vz = (this.random.nextFloat() - 0.5F) * 0.8F;
      float amount = Math.abs(diff);
      n.text = (diff > 0.0F ? "+" : "")
         + (
            !(amount >= 10.0F) && !(Math.abs(amount - Math.round(amount)) < 0.05F)
               ? String.format(Locale.ROOT, "%.1f", new Object[]{amount})
               : String.valueOf(Math.round(amount))
         );
      n.color = diff > 0.0F ? -10755189 : this.damageColor(amount);
      n.scale = 0.75F + Math.min(0.6F, amount / 14.0F);
      List<DamageNumbers.Num> nums = this.numLists.get();
      nums.add(n);
      if (nums.size() > 80) {
         nums.remove(0);
      }
   }

   int damageColor(float amount) {
      float yellowMin = this.yellowAt.f();
      float orangeMin = Math.max(yellowMin, this.orangeAt.f());
      float redMin = Math.max(orangeMin, this.redAt.f());
      if (amount >= redMin) {
         return this.high.color();
      } else if (amount >= orangeMin) {
         return this.orange.color();
      } else {
         return amount >= yellowMin ? this.yellow.color() : this.low.color();
      }
   }

   @Override
   public void renderAfterPost(float tickDelta) {
      List<DamageNumbers.Num> nums = this.numLists.get();
      if (!nums.isEmpty()) {
         float dt = Scene.paused() ? 0.0F : Frame.delta();
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         Vector3f right = WorldDraw.right();
         Vector3f up = WorldDraw.up();
         SdfFont font = this.font();
         RenderLayer layer = WorldPipelines.sdfPlainLayer(font.texture());
         WorldDraw.Batch batch = (WorldDraw.Batch)BATCHES.get(layer);
         if (batch == null) {
            batch = new WorldDraw.Batch(layer, 32768);
            BATCHES.put(layer, batch);
         }

         VertexConsumer vc = batch.begin();
         float baseSize = 0.42F * this.size.f() * (font.name().equals("minecraft") ? 1.15F : 1.0F);
         Iterator<DamageNumbers.Num> it = nums.iterator();

         while (it.hasNext()) {
            DamageNumbers.Num n = (DamageNumbers.Num)it.next();
            n.life += dt;
            if (n.life > 1.1F) {
               it.remove();
            } else {
               n.vy -= 3.2F * dt;
               float drag = (float)Math.pow(0.9, dt * 20.0F);
               n.vx *= drag;
               n.vz *= drag;
               n.x = n.x + n.vx * dt;
               n.y = n.y + n.vy * dt;
               n.z = n.z + n.vz * dt;
               float pop = n.life < 0.18F ? Easing.outBack(n.life / 0.18F) : 1.0F;
               float fade = n.life > 0.75F ? 1.0F - (n.life - 0.75F) / 0.35F : 1.0F;
               float s = baseSize * n.scale * pop;
               float rx = (float)(n.x - cam.x);
               float ry = (float)(n.y - cam.y);
               float rz = (float)(n.z - cam.z);
               float dist = (float)Math.sqrt(rx * rx + ry * ry + rz * rz);
               s *= Math.max(1.0F, dist / 9.0F);
               int col = Colors.fade(n.color, fade);
               text(vc, font, n.text, rx, ry, rz, s, right, up, col);
            }
         }

         batch.draw();
      }
   }

   private static void text(VertexConsumer vc, SdfFont font, String s, float x, float y, float z, float size, Vector3f right, Vector3f up, int color) {
      float w = font.width(s, size);
      float cap = font.cap() * size;
      float pen = -w / 2.0F;
      char prev = 0;

      for (int i = 0; i < s.length(); i++) {
         char ch = s.charAt(i);
         if (prev != 0) {
            pen += font.kern(prev, ch) * size;
         }

         SdfFont.Glyph g = font.glyph(ch);
         if (g.visible()) {
            float gx0 = pen + g.pl() * size;
            float gx1 = gx0 + g.pw() * size;
            float gy1 = g.pt() * size - cap / 2.0F;
            float gy0 = gy1 - g.ph() * size;
            corner(vc, x, y, z, right, up, gx0, gy0, g.u0(), g.v1(), color);
            corner(vc, x, y, z, right, up, gx0, gy1, g.u0(), g.v0(), color);
            corner(vc, x, y, z, right, up, gx1, gy1, g.u1(), g.v0(), color);
            corner(vc, x, y, z, right, up, gx1, gy0, g.u1(), g.v1(), color);
         }

         pen += g.adv() * size;
         prev = ch;
      }
   }

   private static void corner(VertexConsumer vc, float x, float y, float z, Vector3f right, Vector3f up, float lx, float ly, float u, float v, int color) {
      vc.vertex(x + right.x * lx + up.x * ly, y + right.y * lx + up.y * ly, z + right.z * lx + up.z * ly).texture(u, v).color(color);
   }

   @Environment(EnvType.CLIENT)
   private static final class Num {
      double x;
      double y;
      double z;
      float vx;
      float vy;
      float vz;
      String text;
      int color;
      float life;
      float scale;
   }
}
