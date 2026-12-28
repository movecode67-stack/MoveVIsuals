package com.poppo.wifiVisuals.client.gui.preview.stage;

import com.poppo.wifiVisuals.client.core.module.Module;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class Plays {
   private Plays() {
   }

   public static Play hits(Module m) {
      return new Plays.Duel(m, null, false, false);
   }

   public static Play hitsTicking(Module m) {
      return new Plays.Duel(m, null, true, false);
   }

   public static Play death(Module m) {
      return new Plays.Duel(m, null, true, true);
   }

   public static Play kill(Consumer<LivingEntity> effect) {
      return new Plays.Duel(null, effect, false, true);
   }

   public static Play walk(Module m) {
      return new Plays.Walk(m, true);
   }

   public static Play jumps(Module m) {
      return new Play() {
         int jumpAt = -1;

         @Override
         public void start(Stage s) {
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.hero().at(0.0, 0.0, 0.3).face(-60.0F);
            s.focus(0.0, 0.8, 0.3, 5.2F);
            this.jumpAt = -1;
         }

         @Override
         public void tick(Stage s, int t) {
            Stage.Actor hero = s.hero();
            if (this.jumpAt < 0 && t % 20 == 6) {
               this.jumpAt = t;
            }

            if (this.jumpAt >= 0) {
               float k = (t - this.jumpAt) / 11.0F;
               if (k >= 1.0F) {
                  hero.y = 0.0;
                  this.jumpAt = -1;
               } else {
                  hero.y = 4.6 * k * (1.0F - k);
               }
            }

            hero.yaw = -60.0F + 30.0F * (float)Math.sin(t * 0.05);
         }

         @Override
         public void after(Stage s, int t) {
            if (m != null) {
               m.onTick();
            }
         }

         @Override
         public void frame(Stage s, float partial) {
            Plays.draw(m, partial);
         }
      };
   }

   public static Play sky(Module m) {
      return sky(m, 0.0F, 38.0F);
   }

   public static Play sky(Module m, float yaw, float up) {
      return new Play() {
         @Override
         public void start(Stage s) {
            s.skyOnly(true);
            s.eyes(true);
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.hero().at(0.0, 0.0, 0.0).face(yaw).pitch = -up;
         }

         @Override
         public void tick(Stage s, int t) {
            s.hero().yaw = yaw + t * 0.35F;
            s.hero().pitch = -up + 8.0F * (float)Math.sin(t * 0.02);
         }

         @Override
         public void frame(Stage s, float partial) {
            Plays.draw(m, partial);
         }
      };
   }

   public static Play pose(Module m) {
      return new Plays.Walk(m, false);
   }

   private static void draw(Module m, float partial) {
      if (m != null) {
         m.renderWorld(partial);
         m.renderAfterPost(partial);
      }
   }

   private static float smooth(float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      return k * k * (3.0F - 2.0F * k);
   }

   @Environment(EnvType.CLIENT)
   static class Duel implements Play {
      final Module m;
      final Consumer<LivingEntity> killEffect;
      final boolean ticking;
      final boolean killing;
      int killedAt = -1;

      Duel(Module m, Consumer<LivingEntity> killEffect, boolean ticking, boolean killing) {
         this.m = m;
         this.killEffect = killEffect;
         this.ticking = ticking;
         this.killing = killing;
      }

      boolean killing() {
         return this.killing;
      }

      @Override
      public boolean targetsOpponent() {
         return true;
      }

      @Override
      public void start(Stage s) {
         this.killedAt = -1;
         s.hero().at(-1.3, 0.0, 0.0).face(-90.0F).pitch = 12.0F;
         s.foe().at(1.0, 0.0, 0.0).face(90.0F);
         s.focus(-0.15, 1.0, 0.0, 3.9F);
      }

      @Override
      public void tick(Stage s, int t) {
         Stage.Actor hero = s.hero();
         if (this.killing()) {
            if (this.killedAt < 0) {
               if (t == 10) {
                  s.kill(this.m, this.killEffect);
                  this.killedAt = t;
                  s.focus(0.7, 1.05, 0.0, 4.7F);
               }
            } else {
               int since = t - this.killedAt;
               if (since > 50 && s.quiet() || since > 170) {
                  s.restart();
               }
            }
         } else if (t >= 8 && (t - 8) % 17 == 0) {
            s.hit(this.m);
         }
      }

      @Override
      public void after(Stage s, int t) {
         if (this.ticking && this.m != null) {
            this.m.onTick();
         }
      }

      @Override
      public void frame(Stage s, float partial) {
         Plays.draw(this.m, partial);
      }

      @Override
      public boolean restartOnChange() {
         return this.killing();
      }
   }

   @Environment(EnvType.CLIENT)
   public static class Over implements Play {
      protected final Play base;

      public Over(Play base) {
         this.base = base;
      }

      @Override
      public void start(Stage s) {
         this.base.start(s);
      }

      @Override
      public boolean targetsOpponent() {
         return this.base.targetsOpponent();
      }

      @Override
      public void tick(Stage s, int t) {
         this.base.tick(s, t);
      }

      @Override
      public void after(Stage s, int t) {
         this.base.after(s, t);
      }

      @Override
      public void update(Stage s, float partial) {
         this.base.update(s, partial);
      }

      @Override
      public void frame(Stage s, float partial) {
         this.base.frame(s, partial);
      }

      @Override
      public void sky(Stage s) {
         this.base.sky(s);
      }

      @Override
      public void aroundActors(Stage s, boolean before) {
         this.base.aroundActors(s, before);
      }

      @Override
      public void overlay(Stage s, DrawContext ctx, float x, float y, float w, float h) {
         this.base.overlay(s, ctx, x, y, w, h);
      }

      @Override
      public Play.InHand inHand(Stage s, float partial) {
         return this.base.inHand(s, partial);
      }

      @Override
      public boolean restartOnChange() {
         return this.base.restartOnChange();
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Walk implements Play {
      final Module m;
      final boolean walking;
      double vx = 0.2;
      int jumpAt = -1;

      Walk(Module m, boolean walking) {
         this.m = m;
         this.walking = walking;
      }

      @Override
      public void start(Stage s) {
         s.foe().visible = false;
         s.foe().at(0.0, -40.0, 0.0);
         this.jumpAt = -1;
         this.vx = 0.2;
         if (this.walking) {
            s.hero().at(-2.2, 0.0, 0.3).face(-90.0F);
            s.focus(0.0, 1.0, 0.3, 4.3F);
         } else {
            s.hero().at(0.0, 0.0, 0.4).face(20.0F);
            s.focus(0.0, 1.3, 0.4, 2.9F);
         }
      }

      @Override
      public void tick(Stage s, int t) {
         Stage.Actor hero = s.hero();
         if (this.walking) {
            hero.x = hero.x + this.vx;
            if (hero.x > 2.2 && this.vx > 0.0) {
               this.vx = -0.2;
            }

            if (hero.x < -2.2 && this.vx < 0.0) {
               this.vx = 0.2;
            }

            hero.yaw = this.vx > 0.0 ? -90.0F : 90.0F;
            if (t % 38 == 12) {
               this.jumpAt = t;
            }

            if (this.jumpAt >= 0) {
               float k = (t - this.jumpAt) / 11.0F;
               if (k >= 1.0F) {
                  hero.y = 0.0;
                  this.jumpAt = -1;
               } else {
                  hero.y = 4.6 * k * (1.0F - k);
               }
            }

            s.focus(hero.x * 0.35, 1.0, 0.3, 4.3F);
         } else {
            hero.yaw = 20.0F + 50.0F * (float)Math.sin(t * 0.045);
         }
      }

      @Override
      public void after(Stage s, int t) {
         if (this.m != null) {
            this.m.onTick();
         }
      }

      @Override
      public void frame(Stage s, float partial) {
         Plays.draw(this.m, partial);
      }
   }
}
