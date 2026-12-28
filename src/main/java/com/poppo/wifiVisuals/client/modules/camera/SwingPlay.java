package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.compat.HandDraw;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.util.Arm;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.network.ClientPlayerEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class SwingPlay implements Play {
   public static float scrub = Float.NaN;
   private final SwingAnimations module;
   private final SwingMotion motion = new SwingMotion();
   private int next = 7;

   SwingPlay(SwingAnimations module) {
      this.module = module;
   }

   @Override
   public void start(Stage s) {
      s.eyes(true);
      s.hero().at(0.0, 0.0, 1.25).face(180.0F).pitch = 9.0F;
      s.foe().at(0.0, 0.0, -1.55).face(0.0F);
   }

   @Override
   public void tick(Stage s, int t) {
      if (Float.isNaN(scrub) && t >= this.next) {
         s.hit(null);
         this.next = t + this.module.ticks(6, true) + 9;
      }
   }

   public static Vector3f customTip(SwingAnimations module, float p) {
      MatrixStack m = new MatrixStack();
      m.translate(0.56F, -0.52F, -0.72F);
      ViewModel.apply(m, Arm.field_6183);
      module.customPose(m, 1, p, module.strength.f());
      return m.peek().getPositionMatrix().transformPosition(HandArm.point(0.92F, 0.92F, 0.68F, 1.13F, 3.2F, 1.13F));
   }

   private static ItemStack stack() {
      ItemStack own = MinecraftClient.getInstance().player == null ? ItemStack.EMPTY : MinecraftClient.getInstance().player.getMainHandStack();
      return HandArm.blade(own) ? own : new ItemStack(Items.field_8802);
   }

   @Override
   public Play.InHand inHand(Stage s, float partial) {
      ItemStack stack = stack();
      Vector3f handle = HandArm.handle(stack, false);
      String style = this.module.style.get();
      float p = Float.isNaN(scrub) ? this.motion.progress(s.hero().entity, Hand.field_5808, partial, this.module.ticks(6, true), false) : scrub;
      MatrixStack m = new MatrixStack();
      m.translate(0.56F, -0.52F, -0.72F);
      ViewModel.apply(m, Arm.field_6183);
      Matrix4f free = null;
      Vector3f[] from = null;
      if (style.equals("vanilla")) {
         SwingAnimations.vanilla(m, p);
      } else {
         this.motion.pose(this.module, style, true, handle, p);
         this.motion.item(m, 1);
         free = this.motion.hand(1);
         from = this.motion.arm();
      }

      Matrix4f item = new Matrix4f(m.peek().getPositionMatrix());
      Matrix4f arm = null;
      ClientPlayerEntity me = MinecraftClient.getInstance().player;
      if (this.module.showsArm() && me != null) {
         Matrix4f at = free == null ? item : new Matrix4f(item).mul(free);
         arm = HandArm.arm(at, handle, true, from, true, HandDraw.slim(me), HandDraw.pivotY(me));
      }

      return new Play.InHand(stack, item, arm);
   }

   @Override
   public void overlay(Stage s, DrawContext ctx, float x, float y, float w, float h) {
      float cx = x + w / 2.0F;
      float cy = y + h / 2.0F;
      Ui.rect(ctx, cx - 3.0F, cy - 0.35F, 6.0F, 0.7F, 0.0F, -1325400065);
      Ui.rect(ctx, cx - 0.35F, cy - 3.0F, 0.7F, 6.0F, 0.0F, -1325400065);
   }
}
