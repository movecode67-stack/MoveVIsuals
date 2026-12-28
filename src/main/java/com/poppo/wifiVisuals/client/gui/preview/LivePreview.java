package com.poppo.wifiVisuals.client.gui.preview;

import com.mojang.authlib.GameProfile;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.ShieldTracker;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.ambience.Ambience;
import com.poppo.wifiVisuals.client.modules.ambience.AmbientParticles;
import com.poppo.wifiVisuals.client.modules.ambience.Atmosphere;
import com.poppo.wifiVisuals.client.modules.ambience.Aurora;
import com.poppo.wifiVisuals.client.modules.ambience.BetterRain;
import com.poppo.wifiVisuals.client.modules.ambience.CustomSky;
import com.poppo.wifiVisuals.client.modules.ambience.Fog;
import com.poppo.wifiVisuals.client.modules.ambience.Fullbright;
import com.poppo.wifiVisuals.client.modules.ambience.WetFloor;
import com.poppo.wifiVisuals.client.modules.camera.CameraTweaks;
import com.poppo.wifiVisuals.client.modules.camera.MotionBlur;
import com.poppo.wifiVisuals.client.modules.camera.SwingAnimations;
import com.poppo.wifiVisuals.client.modules.camera.ViewModel;
import com.poppo.wifiVisuals.client.modules.camera.Zoom;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.entity.ChinaHat;
import com.poppo.wifiVisuals.client.modules.entity.Companion;
import com.poppo.wifiVisuals.client.modules.entity.DamageNumbers;
import com.poppo.wifiVisuals.client.modules.entity.EntityGlow;
import com.poppo.wifiVisuals.client.modules.entity.GlassOutline;
import com.poppo.wifiVisuals.client.modules.entity.Halo;
import com.poppo.wifiVisuals.client.modules.entity.HitEffects;
import com.poppo.wifiVisuals.client.modules.entity.HitParticles;
import com.poppo.wifiVisuals.client.modules.entity.HitSounds;
import com.poppo.wifiVisuals.client.modules.entity.HitWave;
import com.poppo.wifiVisuals.client.modules.entity.JumpCircles;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import com.poppo.wifiVisuals.client.modules.entity.PlayerAura;
import com.poppo.wifiVisuals.client.modules.entity.PlayerEsp;
import com.poppo.wifiVisuals.client.modules.entity.TargetEsp;
import com.poppo.wifiVisuals.client.modules.entity.Trails;
import com.poppo.wifiVisuals.client.modules.entity.Wings;
import com.poppo.wifiVisuals.client.modules.hud.ComboHud;
import com.poppo.wifiVisuals.client.modules.hud.TargetHud;
import com.poppo.wifiVisuals.client.modules.world.BlockOutline;
import com.poppo.wifiVisuals.client.modules.world.BlockShockwave;
import com.poppo.wifiVisuals.client.modules.world.CleanView;
import com.poppo.wifiVisuals.client.modules.world.ColorGrading;
import com.poppo.wifiVisuals.client.modules.world.EdgeGlow;
import com.poppo.wifiVisuals.client.modules.world.HitColor;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class LivePreview {
   private static final MinecraftClient MC = MinecraftClient.getInstance();
   private static Module module;
   private static LivePreview.Shot shot = LivePreview.Shot.FIRST;
   private static LivePreview.Act act = LivePreview.Act.NONE;
   private static boolean switchedOn;
   private static Perspective perspectiveBefore;
   private static float pitchBefore;
   private static float baseYaw;
   private static OtherClientPlayerEntity dummy;
   private static int nextId = -424242;
   private static int ticks;
   private static int deadFor = -1;
   private static boolean zoom;
   private static boolean onFire;
   private static Vec3d circle;
   private static double startTime;
   private static float frameX = 0.5F;

   private LivePreview() {
   }

   public static boolean active() {
      return module != null;
   }

   public static boolean temporary(Module candidate) {
      return module == candidate && switchedOn;
   }

   public static Module module() {
      return module;
   }

   public static void frame(float fx) {
      frameX = Math.max(0.15F, Math.min(0.85F, fx));
   }

   public static boolean zoom() {
      return module != null && zoom;
   }

   public static boolean isDummy(Entity e) {
      return e != null && e == dummy;
   }

   public static PlayerEntity dummy() {
      return dummy;
   }

   public static boolean supports(Module m) {
      return m != null && !(m instanceof ClickGuiModule);
   }

   public static void start(Module m) {
      if (MC.player != null && MC.world != null && supports(m)) {
         if (module != m) {
            if (module != null) {
               stop();
            }

            module = m;
            ticks = 0;
            deadFor = -1;
            zoom = false;
            startTime = Frame.time();
            perspectiveBefore = MC.options.getPerspective();
            pitchBefore = MC.player.getPitch();
            baseYaw = MC.player.getYaw();
            switchedOn = !m.isEnabled();
            if (switchedOn) {
               m.setEnabled(true, false);
            }

            plan(m);
            MC.options.setPerspective(shot != LivePreview.Shot.FIRST && shot != LivePreview.Shot.SWAY ? Perspective.field_26665 : Perspective.field_26664);
            if (m instanceof BlockOutline) {
               MC.player.setPitch(40.0F);
            } else if (act == LivePreview.Act.HIT || act == LivePreview.Act.KILL) {
               MC.player.setPitch(12.0F);
            } else if (shot == LivePreview.Shot.FRONT) {
               MC.player.setPitch(0.0F);
            }

            if (act == LivePreview.Act.HIT
               || act == LivePreview.Act.KILL
               || act == LivePreview.Act.JUMP
               || act == LivePreview.Act.RUN
               || shot == LivePreview.Shot.FIGHT) {
               spawnDummy();
            }

            if (act == LivePreview.Act.RUN) {
               circle = ahead(3.4);
            }
         }
      }
   }

   public static void stop() {
      if (module != null) {
         Module m = module;
         module = null;
         removeDummy();
         zoom = false;
         if (onFire && MC.player != null) {
            MC.player.setOnFire(false);
         }

         onFire = false;
         if (perspectiveBefore != null) {
            MC.options.setPerspective(perspectiveBefore);
         }

         if (MC.player != null) {
            MC.player.setPitch(pitchBefore);
         }

         if (switchedOn && m.isEnabled()) {
            m.setEnabled(false, false);
         }

         switchedOn = false;
      }
   }

   private static void plan(Module m) {
      shot = LivePreview.Shot.FRONT;
      act = LivePreview.Act.NONE;
      if (m instanceof KillEffects) {
         shot = LivePreview.Shot.FIGHT;
         act = LivePreview.Act.KILL;
      } else if (m instanceof HitEffects
         || m instanceof HitParticles
         || m instanceof DamageNumbers
         || m instanceof HitSounds
         || m instanceof HitWave
         || m instanceof HitColor
         || m instanceof TargetEsp
         || m instanceof PlayerEsp
         || m instanceof GlassOutline
         || m instanceof EntityGlow) {
         shot = LivePreview.Shot.FIGHT;
         act = LivePreview.Act.HIT;
      } else if (m instanceof TargetHud || m instanceof ComboHud) {
         shot = LivePreview.Shot.FIRST;
         act = LivePreview.Act.HIT;
      } else if (m instanceof JumpCircles || m instanceof BlockShockwave) {
         shot = LivePreview.Shot.DUMMY;
         act = LivePreview.Act.JUMP;
      } else if (m instanceof Trails) {
         shot = LivePreview.Shot.DUMMY;
         act = LivePreview.Act.RUN;
      } else if (m instanceof Wings
         || m instanceof ChinaHat
         || m instanceof Halo
         || m instanceof PlayerAura
         || m instanceof Companion
         || m instanceof Cosmetics) {
         shot = LivePreview.Shot.FRONT;
      } else if (m instanceof Ambience
         || m instanceof AmbientParticles
         || m instanceof Atmosphere
         || m instanceof Aurora
         || m instanceof BetterRain
         || m instanceof CustomSky
         || m instanceof Fog
         || m instanceof Fullbright
         || m instanceof WetFloor
         || m instanceof ColorGrading) {
         shot = LivePreview.Shot.SCENIC;
      } else if (m instanceof SwingAnimations || m instanceof ViewModel) {
         shot = LivePreview.Shot.FIRST;
         act = LivePreview.Act.SWING;
      } else if (m instanceof Zoom) {
         shot = LivePreview.Shot.FIRST;
         act = LivePreview.Act.ZOOM;
      } else if (m instanceof MotionBlur) {
         shot = LivePreview.Shot.SWAY;
      } else if (m instanceof CameraTweaks) {
         shot = LivePreview.Shot.BACK;
         act = LivePreview.Act.SWAP;
      } else if (m instanceof CleanView) {
         shot = LivePreview.Shot.FIRST;
         act = LivePreview.Act.FIRE;
      } else if (m instanceof EdgeGlow) {
         shot = LivePreview.Shot.FIRST;
         act = LivePreview.Act.SWING;
      } else if (!(m instanceof HudModule) && !(m instanceof BlockOutline)) {
         shot = LivePreview.Shot.FIRST;
      } else {
         shot = LivePreview.Shot.FIRST;
      }
   }

   public static void tick() {
      if (module != null) {
         if (MC.player != null && MC.world != null && MC.currentScreen != null) {
            ticks++;
            if (dummy != null && (dummy.isRemoved() || dummy.getEntityWorld() != MC.world)) {
               dummy = null;
            }

            switch (act) {
               case HIT:
                  if (dummy == null) {
                     spawnDummy();
                  }

                  if (ticks % 14 == 0) {
                     hit(dummy.getHealth() - 3.5F < 4.0F ? -1.0F : 3.5F);
                  }
                  break;
               case KILL:
                  if (dummy == null || deadFor >= 110) {
                     removeDummy();
                     spawnDummy();
                     deadFor = -1;
                  }

                  if (deadFor >= 0) {
                     deadFor++;
                  } else if (ticks % 13 == 0) {
                     hit(7.0F);
                     if (dummy.getHealth() <= 0.0F) {
                        deadFor = 0;
                     }
                  }
                  break;
               case JUMP:
                  if (dummy == null) {
                     spawnDummy();
                  }

                  int k = ticks % 34;
                  Vec3d base = ahead(2.6);
                  double y = k < 12 ? 5.0 * (k / 12.0) * (1.0 - k / 12.0) : 0.0;
                  dummy.setPosition(base.x, base.y + y, base.z);
                  dummy.setOnGround(k == 0 || k >= 12);
                  face(dummy, MC.player.getX(), MC.player.getZ());
                  break;
               case RUN:
                  if (dummy == null) {
                     spawnDummy();
                  }

                  double a = ticks * 0.16;
                  double r = 1.9;
                  double x = circle.x + Math.cos(a) * r;
                  double z = circle.z + Math.sin(a) * r;
                  dummy.setPosition(x, circle.y, z);
                  dummy.setOnGround(true);
                  dummy.setSprinting(true);
                  face(dummy, x - Math.sin(a), z + Math.cos(a));
                  break;
               case SWING:
                  if (ticks % 22 == 0) {
                     MC.player.swingHand(Hand.field_5808);
                  }
                  break;
               case ZOOM:
                  zoom = ticks % 80 > 20;
                  break;
               case SWAP:
                  if (ticks % 60 == 0) {
                     boolean first = MC.options.getPerspective().isFirstPerson();
                     MC.options.setPerspective(first ? Perspective.field_26665 : Perspective.field_26664);
                  }
                  break;
               case FIRE:
                  MC.player.setOnFire(true);
                  onFire = true;
            }

            if (dummy != null && act != LivePreview.Act.RUN && act != LivePreview.Act.JUMP) {
               face(dummy, MC.player.getX(), MC.player.getZ());
            }
         } else {
            stop();
         }
      }
   }

   private static void hit(float damage) {
      if (dummy != null && MC.player != null) {
         MC.player.swingHand(Hand.field_5808);
         ShieldTracker.onAttack(dummy);
         Combat.onAttack(dummy);
         Wifi.modules().attack(dummy);
         if (damage < 0.0F) {
            dummy.setHealth(dummy.getMaxHealth());
         } else {
            dummy.setHealth(Math.max(0.0F, dummy.getHealth() - damage));
            dummy.onDamaged(MC.world.getDamageSources().playerAttack(MC.player));
         }
      }
   }

   private static void spawnDummy() {
      if (MC.world != null && MC.player != null) {
         removeDummy();
         OtherClientPlayerEntity d = new OtherClientPlayerEntity(MC.world, new GameProfile(UUID.randomUUID(), "Dummy"));
         d.setId(nextId--);
         Vec3d p = ahead(2.5);
         d.refreshPositionAndAngles(p.x, p.y, p.z, 0.0F, 0.0F);
         face(d, MC.player.getX(), MC.player.getZ());
         d.equipStack(EquipmentSlot.field_6169, new ItemStack(Items.field_8805));
         d.equipStack(EquipmentSlot.field_6174, new ItemStack(Items.field_8058));
         d.equipStack(EquipmentSlot.field_6172, new ItemStack(Items.field_8396));
         d.equipStack(EquipmentSlot.field_6166, new ItemStack(Items.field_8285));
         d.equipStack(EquipmentSlot.field_6173, new ItemStack(Items.field_8802));
         d.equipStack(EquipmentSlot.field_6171, new ItemStack(Items.field_8463, 12));
         d.setHealth(d.getMaxHealth());
         MC.world.addEntity(d);
         dummy = d;
      }
   }

   private static void removeDummy() {
      if (dummy != null && MC.world != null) {
         try {
            MC.world.removeEntity(dummy.getId(), RemovalReason.DISCARDED);
         } catch (RuntimeException var1) {
         }
      }

      dummy = null;
   }

   private static void face(PlayerEntity e, double x, double z) {
      float yaw = (float)Math.toDegrees(Math.atan2(-(x - e.getX()), z - e.getZ()));
      e.setYaw(yaw);
      e.setHeadYaw(yaw);
      e.setBodyYaw(yaw);
   }

   private static Vec3d ahead(double dist) {
      Vec3d f = dir(baseYaw);
      Vec3d p = new Vec3d(MC.player.getX(), MC.player.getY(), MC.player.getZ()).add(f.multiply(dist));
      BlockHitResult hit = MC.world
         .raycast(new RaycastContext(p.add(0.0, 1.2, 0.0), p.add(0.0, -3.0, 0.0), ShapeType.field_17558, FluidHandling.field_1348, MC.player));
      return hit.getType() == Type.field_1333 ? p : new Vec3d(p.x, hit.getPos().y, p.z);
   }

   private static Vec3d dir(float yaw) {
      double r = Math.toRadians(yaw);
      return new Vec3d(-Math.sin(r), 0.0, Math.cos(r));
   }

   public static double[] camera() {
      if (module != null && MC.player != null && MC.world != null) {
         float td = Mc.tickDelta();
         double t = Frame.time() - startTime;
         Vec3d p = MC.player.getLerpedPos(td);
         switch (shot) {
            case FIRST:
            case BACK:
               return null;
            case FRONT: {
               Vec3d target = p.add(0.0, 1.15, 0.0);
               Vec3d cam = target.add(dir((float)(baseYaw + 180.0 + 32.0 * Math.sin(t * 0.4))).multiply(-3.3)).add(0.0, 0.3, 0.0);
               return look(clip(target, cam), target);
            }
            case FIGHT: {
               Vec3d d = dummy != null ? dummy.getLerpedPos(td) : ahead(2.5);
               Vec3d mid = p.add(d).multiply(0.5).add(0.0, 1.0, 0.0);
               Vec3d side = dir((float)(baseYaw + 90.0 + 14.0 * Math.sin(t * 0.3)));
               Vec3d cam = mid.add(side.multiply(3.9)).add(dir(baseYaw).multiply(-0.5)).add(0.0, 0.55, 0.0);
               return look(clip(mid, cam), mid);
            }
            case SCENIC: {
               Vec3d f = dir((float)(baseYaw + 20.0 * Math.sin(t * 0.15)));
               Vec3d cam = p.add(f.multiply(-3.8)).add(0.0, 2.5, 0.0);
               Vec3d target = p.add(f.multiply(6.0)).add(0.0, 2.2, 0.0);
               return look(clip(p.add(0.0, 1.6, 0.0), cam), target);
            }
            case SWAY:
               return new double[]{0.0, 0.0, 0.0, baseYaw + 38.0 * Math.sin(t * 1.4), pitchBefore, 0.0};
            case DUMMY: {
               Vec3d d = act == LivePreview.Act.RUN && circle != null ? circle : (dummy != null ? dummy.getLerpedPos(td) : ahead(2.5));
               Vec3d target = d.add(0.0, 0.9, 0.0);
               Vec3d cam = target.add(dir((float)(baseYaw + 90.0 + 25.0 * Math.sin(t * 0.25))).multiply(act == LivePreview.Act.RUN ? 5.2 : 4.0))
                  .add(0.0, act == LivePreview.Act.RUN ? 2.4 : 1.1, 0.0);
               return look(clip(target, cam), target);
            }
            default:
               return null;
         }
      } else {
         return null;
      }
   }

   private static Vec3d clip(Vec3d target, Vec3d cam) {
      BlockHitResult hit = MC.world.raycast(new RaycastContext(target, cam, ShapeType.field_23142, FluidHandling.field_1348, MC.player));
      if (hit.getType() == Type.field_1333) {
         return cam;
      }

      Vec3d back = target.subtract(cam);
      double len = back.length();
      return hit.getPos().add(len < 1.0E-4 ? Vec3d.ZERO : back.multiply(0.2 / len));
   }

   private static double[] look(Vec3d cam, Vec3d target) {
      Vec3d d = target.subtract(cam);
      double h = Math.sqrt(d.x * d.x + d.z * d.z);
      double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
      double pitch = -Math.toDegrees(Math.atan2(d.y, h));
      double vfov = Math.toRadians(((Integer)MC.options.getFov().getValue()).intValue());
      double aspect = MC.getWindow().getFramebufferHeight() > 0 ? (double)MC.getWindow().getFramebufferWidth() / MC.getWindow().getFramebufferHeight() : 1.7777778F;
      double tanH = Math.tan(vfov / 2.0) * aspect;
      yaw -= Math.toDegrees(Math.atan((frameX - 0.5) * 2.0 * tanH));
      return new double[]{cam.x, cam.y, cam.z, yaw, pitch, 1.0};
   }

   @Environment(EnvType.CLIENT)
   enum Act {
      NONE,
      HIT,
      KILL,
      JUMP,
      RUN,
      SWING,
      ZOOM,
      SWAP,
      FIRE;
   }

   @Environment(EnvType.CLIENT)
   enum Shot {
      FIRST,
      BACK,
      FRONT,
      FIGHT,
      SCENIC,
      SWAY,
      DUMMY;
   }
}
