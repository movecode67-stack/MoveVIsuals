package com.poppo.wifiVisuals.client.wardrobe;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.CapeSync;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.block.AbstractSkullBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.model.ModelPart;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class CosmeticDraw {
   private static final float FAR = 40.0F;
   private static final Map<Integer, CosmeticDraw.Wings> WINGS = new HashMap();
   private static final Map<Map<String, String>, CosmeticModel[]> READY = new IdentityHashMap();

   private CosmeticDraw() {
   }

   private static boolean put(CosmeticDraw.Sink sink, CosmeticModel m, List<CosmeticDraw.Shape> shapes, float time, int light) {
      MeshQueue.Item item = sink.key() != null && MeshQueue.on() ? MeshQueue.add(sink.key(), m, light) : null;
      if (item == null) {
         sink.draw(m.layer(), vc -> {
            for (CosmeticDraw.Shape s : shapes) {
               s.model.draw(vc, CosmeticModel.PARTS[s.part], s.at, time, light);
            }
         });
         return false;
      }

      for (int i = 0; i < shapes.size(); i++) {
         ((CosmeticDraw.Shape)shapes.get(i)).model.pose(item.bones, ((CosmeticDraw.Shape)shapes.get(i)).part, ((CosmeticDraw.Shape)shapes.get(i)).at, time);
      }

      return true;
   }

   public static Map<String, String> outfit(PlayerEntity p) {
      Stage stage = Stage.current();
      if (stage != null) {
         return stage.outfit(p);
      } else if (p == MinecraftClient.getInstance().player) {
         return Cosmetics.shown() ? Wardrobe.worn() : null;
      } else {
         return Cosmetics.othersOutfit(p) ? CapeSync.outfitOf(p) : null;
      }
   }

   public static PlayerEntity wearer(int id) {
      Stage stage = Stage.current();
      if (stage != null) {
         PlayerEntity p = stage.hero() != null ? stage.hero().entity : null;
         return p != null && p.getId() == id ? p : null;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.player.getId() == id) {
            return mc.player;
         } else {
            return mc.world != null && mc.world.getEntityById(id) instanceof PlayerEntity p ? p : null;
         }
      }
   }

   private static CosmeticModel[] models(Map<String, String> outfit) {
      boolean mine = outfit == Wardrobe.worn() || Stage.current() != null;
      CosmeticModel[] m = mine ? null : (CosmeticModel[])READY.get(outfit);
      if (m != null) {
         return m;
      }

      m = new CosmeticModel[Wardrobe.SLOTS.length];

      for (int i = 0; i < m.length; i++) {
         m[i] = CosmeticModel.of((String)outfit.get(Wardrobe.SLOTS[i]));
      }

      if (!mine) {
         if (READY.size() > 200) {
            READY.clear();
         }

         READY.put(outfit, m);
      }

      return m;
   }

   public static void body(CosmeticDraw.Sink sink, MatrixStack matrices, int light, PlayerEntity p, BipedEntityModel<?> body) {
      Map<String, String> outfit = outfit(p);
      if (outfit != null && !outfit.isEmpty() && !p.isInvisible() && !p.isSpectator()) {
         Matrix4f here = matrices.peek().getPositionMatrix();
         if (!(here.m30() * here.m30() + here.m31() * here.m31() + here.m32() * here.m32() > 1600.0F)
            || Stage.current() != null
            || p == MinecraftClient.getInstance().player) {
            pieces(sink, matrices, light, outfit, body, p.getEquippedStack(EquipmentSlot.field_6174).isOf(Items.field_8833), p);
         }
      }
   }

   public static void posed(CosmeticDraw.Sink sink, CosmeticDraw.Bones bones, int light, PlayerEntity p) {
      Map<String, String> outfit = outfit(p);
      if (outfit != null && !outfit.isEmpty()) {
         float time = (float)(Frame.time() % 4800.0);
         boolean elytra = p.getEquippedStack(EquipmentSlot.field_6174).isOf(Items.field_8833);
         CosmeticModel waiting = null;
         CosmeticModel[] all = models(outfit);

         for (int n = 0; n < all.length; n++) {
            CosmeticModel m = all[n];
            String slot = Wardrobe.SLOTS[n];
            if (m != null && !slot.equals("balonik") && !slot.equals("slad") && (!slot.equals("skrzydla") && !slot.equals("bron") || !elytra)) {
               List<CosmeticDraw.Shape> shapes = new ArrayList(4);
               String[] var10004 = new String[1];

               var10004[0] = switch (m.type) {
                  case "hat", "crown", "face" -> "head";
                  case "wings", "shoulder_pet", "weapon" -> "body";
                  default -> null;
               };
               posed(shapes, m, 0, bones, var10004);
               if (slot.equals("twarz")) {
                  for (CosmeticDraw.Shape s : shapes) {
                     s.at.translate(0.0F, Wardrobe.lift(outfit), 0.0F);
                  }
               }

               posed(shapes, m, 1, bones, "left_hand", "left_forearm", "left_arm");
               posed(shapes, m, 2, bones, "right_hand", "right_forearm", "right_arm");
               posed(shapes, m, 3, bones, "left_foot", "left_shin", "left_leg");
               posed(shapes, m, 4, bones, "right_foot", "right_shin", "right_leg");
               if (m.has(5) || m.has(6)) {
                  float flap = (float)Math.toRadians(flap(p));
                  Matrix4f back = bones.at("body");

                  for (int s = -1; s <= 1 && back != null; s += 2) {
                     int part = s > 0 ? 6 : 5;
                     if (m.has(part)) {
                        shapes.add(
                           new CosmeticDraw.Shape(
                              m,
                              part,
                              new Matrix4f(back)
                                 .translate(-8.0F, 0.0F, -8.0F)
                                 .translate(8.0F + s, 27.2F, 6.0F - Math.max(0.0F, flap - 0.37F) * 4.0F)
                                 .rotateY(s * flap)
                                 .translate(-8.0F - s, -27.2F, -6.0F)
                           )
                        );
                     }
                  }
               }

               if (!shapes.isEmpty() && put(sink, m, shapes, time, light)) {
                  waiting = m;
               }
            }
         }

         if (waiting != null) {
            sink.flush(waiting.layer());
         }
      }
   }

   private static void posed(List<CosmeticDraw.Shape> shapes, CosmeticModel m, int part, CosmeticDraw.Bones bones, String... chain) {
      if (m.has(part)) {
         Matrix4f at = null;

         for (int i = 0; i < chain.length && at == null; i++) {
            at = bones.at(chain[i]);
         }

         if (at != null) {
            shapes.add(new CosmeticDraw.Shape(m, part, at.translate(-8.0F, 0.0F, -8.0F)));
         }
      }
   }

   private static void pieces(
      CosmeticDraw.Sink sink, MatrixStack matrices, int light, Map<String, String> outfit, BipedEntityModel<?> body, boolean elytra, PlayerEntity p
   ) {
      float time = (float)(Frame.time() % 4800.0);
      ItemStack worn = p == null ? ItemStack.EMPTY : p.getEquippedStack(EquipmentSlot.field_6169);
      boolean helmet = !worn.isEmpty() && (!Mc.isHelmet(worn) || !Cosmetics.hidesHelmet(p.getId()));
      boolean plate = p != null && !elytra && !p.getEquippedStack(EquipmentSlot.field_6174).isEmpty();
      float skull = worn.getItem() instanceof BlockItem b && b.getBlock() instanceof AbstractSkullBlock ? 28.75F : 28.0F;
      CosmeticModel waiting = null;
      CosmeticModel[] all = models(outfit);

      for (int n = 0; n < all.length; n++) {
         CosmeticModel m = all[n];
         if (m != null) {
            String slot = Wardrobe.SLOTS[n];
            if (!slot.equals("balonik") && !slot.equals("slad") && (!slot.equals("skrzydla") && !slot.equals("bron") || !elytra)) {
               List<CosmeticDraw.Shape> shapes = new ArrayList(4);

               ModelPart host = switch (m.type) {
                  case "hat", "crown", "face" -> body.head;
                  case "wings", "shoulder_pet", "weapon" -> body.body;
                  default -> null;
               };
               float back = !plate || !m.type.equals("wings") && !m.type.equals("weapon") ? 0.0F : -1.05F;
               float up = plate && m.type.equals("shoulder_pet") ? 1.05F : 0.0F;
               if (m.has(0)) {
                  Matrix4f at = on(matrices, host, 0.0F, 0.0F).translate(0.0F, up, back);
                  if (helmet && host == body.head) {
                     at.translate(8.0F, skull, 8.0F).scale(1.28F).translate(-8.0F, -28.0F, -8.0F);
                  }

                  shapes.add(new CosmeticDraw.Shape(m, 0, at.translate(0.0F, slot.equals("twarz") ? Wardrobe.lift(outfit) : 0.0F, 0.0F)));
               }

               add(shapes, m, 1, matrices, body.leftArm, 5.0F, 2.0F);
               add(shapes, m, 2, matrices, body.rightArm, -5.0F, 2.0F);
               add(shapes, m, 3, matrices, body.leftLeg, 2.0F, 12.0F);
               add(shapes, m, 4, matrices, body.rightLeg, -2.0F, 12.0F);
               if (m.has(5) || m.has(6)) {
                  float flap = (float)Math.toRadians(p != null ? flap(p) : 8.0 + (0.5 - 0.5 * Math.cos(time * 1.6)) * 14.0);

                  for (int s = -1; s <= 1; s += 2) {
                     int part = s > 0 ? 6 : 5;
                     if (m.has(part)) {
                        shapes.add(
                           new CosmeticDraw.Shape(
                              m,
                              part,
                              on(matrices, body.body, 0.0F, 0.0F)
                                 .translate(0.0F, 0.0F, back)
                                 .translate(8.0F + s, 27.2F, 6.0F - Math.max(0.0F, flap - 0.37F) * 4.0F)
                                 .rotateY(s * flap)
                                 .translate(-8.0F - s, -27.2F, -6.0F)
                           )
                        );
                     }
                  }
               }

               if (put(sink, m, shapes, time, light)) {
                  waiting = m;
               }
            }
         }
      }

      if (waiting != null) {
         sink.flush(waiting.layer());
      }
   }

   public static void hand(CosmeticDraw.Sink sink, MatrixStack matrices, int light, ModelPart arm, boolean right) {
      if (Stage.current() == null && Cosmetics.shown()) {
         CosmeticModel m = CosmeticModel.of((String)Wardrobe.worn().get("rekawice"));
         String part = right ? "ARM_R" : "ARM_L";
         if (m != null && m.has(part)) {
            Matrix4f at = on(matrices, arm, right ? -5.0F : 5.0F, 2.0F);
            float time = (float)(Frame.time() % 4800.0);
            sink.draw(m.layer(), vc -> m.draw(vc, part, at, time, light));
         }
      }
   }

   private static void add(List<CosmeticDraw.Shape> shapes, CosmeticModel m, int part, MatrixStack matrices, ModelPart host, float x, float y) {
      if (m.has(part)) {
         shapes.add(new CosmeticDraw.Shape(m, part, on(matrices, host, x, y)));
      }
   }

   private static Matrix4f on(MatrixStack matrices, ModelPart host, float x, float y) {
      Matrix4f m;
      if (host == null) {
         m = new Matrix4f(matrices.peek().getPositionMatrix());
      } else {
         matrices.push();
         Mc.applyPart(host, matrices);
         m = new Matrix4f(matrices.peek().getPositionMatrix());
         matrices.pop();
      }

      return m.scale(0.0625F, -0.0625F, -0.0625F).translate(-8.0F - x, -24.0F + y, -8.0F);
   }

   private static float flap(PlayerEntity p) {
      if (WINGS.size() > 32) {
         WINGS.clear();
      }

      CosmeticDraw.Wings w = (CosmeticDraw.Wings)WINGS.computeIfAbsent(p.getId(), kx -> new CosmeticDraw.Wings());
      double now = Frame.time();
      float dt = (float)Math.max(0.0, Math.min(0.1, now - w.last));
      w.last = now;
      double dx = p.getX() - Mc.lastX(p);
      double dz = p.getZ() - Mc.lastZ(p);
      double dy = p.getY() - Mc.lastY(p);
      float run = (float)Math.min(1.0, Math.sqrt(dx * dx + dz * dz) / 0.26);
      boolean falling = !p.isOnGround() && dy < -0.08 && !p.isTouchingWater();
      float open = 8.0F;
      float beat = falling ? 10.0F : 14.0F + 22.0F * run;
      float speed = falling ? 5.0F : (!p.isOnGround() && dy > 0.02 ? 8.0F : 1.6F + 5.2F * run);
      float k = 1.0F - (float)Math.exp(-dt * 6.0F);
      w.open = w.open + (open - w.open) * k;
      w.beat = w.beat + (beat - w.beat) * k;
      w.speed = w.speed + (speed - w.speed) * k;
      w.phase = (w.phase + dt * w.speed) % (Math.PI * 2);
      return w.open + (0.5F - 0.5F * (float)Math.cos(w.phase)) * w.beat;
   }

   @Environment(EnvType.CLIENT)
   public interface Bones {
      Matrix4f at(String var1);
   }

   @Environment(EnvType.CLIENT)
   private record Shape(CosmeticModel model, int part, Matrix4f at) {
   }

   @Environment(EnvType.CLIENT)
   public interface Sink {
      void draw(RenderLayer var1, Consumer<VertexConsumer> var2);

      default Object key() {
         return null;
      }

      default void flush(RenderLayer any) {
         MeshQueue.flush(this.key());
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Wings {
      double last;
      double phase;
      float open = 8.0F;
      float beat = 14.0F;
      float speed = 1.6F;
   }
}
