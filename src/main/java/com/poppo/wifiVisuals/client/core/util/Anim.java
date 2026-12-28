package com.poppo.wifiVisuals.client.core.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Anim {
   private float value;
   private float target;
   private float speed;

   public Anim(float initial, float speed) {
      this.value = initial;
      this.target = initial;
      this.speed = speed;
   }

   public Anim(float speed) {
      this(0.0F, speed);
   }

   public float update() {
      return this.update(Frame.delta());
   }

   public float update(float dt) {
      float k = 1.0F - (float)Math.exp(-this.speed * dt);
      this.value = this.value + (this.target - this.value) * k;
      if (Math.abs(this.target - this.value) < 1.0E-4F) {
         this.value = this.target;
      }

      return this.value;
   }

   public float get() {
      return this.value;
   }

   public Anim target(float t) {
      this.target = t;
      return this;
   }

   public float target() {
      return this.target;
   }

   public void snap(float v) {
      this.value = v;
      this.target = v;
   }

   public void setSpeed(float speed) {
      this.speed = speed;
   }

   public float to(float t) {
      this.target = t;
      return this.update();
   }

   public boolean done() {
      return this.value == this.target;
   }
}
