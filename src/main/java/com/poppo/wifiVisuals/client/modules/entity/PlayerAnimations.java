package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class PlayerAnimations extends Module {
   public final BoolSetting noWalk = this.add(new BoolSetting("no_walk", true));
   public final ModeSetting arms = this.add(new ModeSetting("arms", "normal", "normal", "up"));
   public final NumberSetting hitSwing = this.add(new NumberSetting("hit_swing", 1.0, 0.0, 1.5, 0.05)).visibleIf(() -> this.arms.is("up"));
   public final ModeSetting legs = this.add(new ModeSetting("legs", "normal", "normal", "spread", "split", "sit"));
   public final NumberSetting splitAngle = this.add(new NumberSetting("split_angle", 80.0, 10.0, 90.0, 1.0).unit("°")).visibleIf(() -> this.legs.is("split"));
   public final BoolSetting self = this.add(new BoolSetting("self", true).section("wifi.section.targets"));
   public final BoolSetting players = this.add(new BoolSetting("players", true));
   private static final float ARMS_SPREAD = 0.22F;

   public PlayerAnimations() {
      super("player_animations", Category.ENTITY, "move");
   }

   @Override
   public String suffix() {
      return this.arms.is("up") ? this.arms.modeName("up") : (this.legs.is("normal") ? null : this.legs.modeName(this.legs.get()));
   }

   @Override
   public Play preview() {
      return new Plays.Over(Plays.walk(this)) {
         @Override
         public void tick(Stage s, int t) {
            super.tick(s, t);
            if (t % 26 == 20) {
               s.hero().entity.swingHand(Hand.field_5808);
            }
         }
      };
   }

   private static PlayerAnimations active() {
      if (Stage.previewing()) {
         return Stage.previewed() instanceof PlayerAnimations p ? p : null;
      }

      PlayerAnimations p = Wifi.modules() == null ? null : Wifi.modules().get(PlayerAnimations.class);
      return p != null && p.isEnabled() ? p : null;
   }

   private boolean applies(int id) {
      if (Stage.previewing()) {
         return true;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         boolean me = mc.player != null && mc.player.getId() == id;
         if (me && mc.options.getPerspective().isFirstPerson()) {
            return false;
         } else {
            return me ? this.self.on() : this.players.on();
         }
      }
   }

   public static boolean stopsWalk(int id, boolean special) {
      PlayerAnimations m = active();
      return m != null && m.noWalk.on() && !special && m.applies(id);
   }

   public static void pose(
      int id, boolean special, float age, float swing, boolean rightSwings, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg
   ) {
      PlayerAnimations m = active();
      if (m != null && !special && m.applies(id)) {
         if (m.arms.is("up")) {
            armsUp(m, age, swing, rightSwings, rightArm, leftArm);
         }

         switch ((String)m.legs.get()) {
            case "spread":
               rightLeg.pitch = 0.0F;
               rightLeg.yaw = 0.0F;
               rightLeg.roll = 0.3F;
               leftLeg.pitch = 0.0F;
               leftLeg.yaw = 0.0F;
               leftLeg.roll = -0.3F;
               break;
            case "split":
               float a = (float)Math.toRadians(m.splitAngle.f());
               rightLeg.pitch = -a;
               rightLeg.yaw = 0.0F;
               rightLeg.roll = 0.0F;
               leftLeg.pitch = a;
               leftLeg.yaw = 0.0F;
               leftLeg.roll = 0.0F;
               break;
            case "sit":
               rightLeg.pitch = -1.4137167F;
               rightLeg.yaw = (float) (Math.PI / 10);
               rightLeg.roll = 0.07853982F;
               leftLeg.pitch = -1.4137167F;
               leftLeg.yaw = (float) (-Math.PI / 10);
               leftLeg.roll = -0.07853982F;
         }
      }
   }

   private static void armsUp(PlayerAnimations m, float age, float swing, boolean rightSwings, ModelPart rightArm, ModelPart leftArm) {
      float sway = (float)Math.sin(age * 0.067F) * 0.04F;
      rightArm.pitch = (float) -Math.PI + sway;
      rightArm.yaw = 0.0F;
      rightArm.roll = -0.22F - sway * 0.5F;
      leftArm.pitch = (float) -Math.PI - sway;
      leftArm.yaw = 0.0F;
      leftArm.roll = 0.22F + sway * 0.5F;
      if (!(swing <= 0.0F)) {
         float k = (float)Math.sin(Math.sqrt(Math.min(1.0F, swing)) * Math.PI) * m.hitSwing.f();
         ModelPart arm = rightSwings ? rightArm : leftArm;
         ModelPart other = rightSwings ? leftArm : rightArm;
         arm.pitch += 2.15F * k;
         arm.yaw += (rightSwings ? -0.4F : 0.4F) * k;
         arm.roll = arm.roll * (1.0F - Math.min(1.0F, k));
         other.pitch -= 0.3F * k;
      }
   }
}
