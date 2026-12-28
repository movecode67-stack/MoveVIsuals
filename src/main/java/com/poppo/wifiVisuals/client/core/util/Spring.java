package com.poppo.wifiVisuals.client.core.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Spring {
   private float value;
   private float velocity;
   private float target;
   private final float stiffness;
   private final float damping;

   public Spring(float initial, float stiffness, float damping) {
      this.value = initial;
      this.target = initial;
      this.stiffness = stiffness;
      this.damping = damping;
   }

   public float update(float dt) {
      int steps = Math.max(1, (int)Math.ceil(dt / 0.004166667F));
      float h = dt / steps;

      for (int i = 0; i < steps; i++) {
         float force = (this.target - this.value) * this.stiffness - this.velocity * this.damping;
         this.velocity += force * h;
         this.value = this.value + this.velocity * h;
      }

      return this.value;
   }

   public float update() {
      return this.update(Frame.delta());
   }

   public float to(float t) {
      this.target = t;
      return this.update();
   }

   public float get() {
      return this.value;
   }

   public void snap(float v) {
      this.value = v;
      this.target = v;
      this.velocity = 0.0F;
   }

   public float target() {
      return this.target;
   }

   public void target(float t) {
      this.target = t;
   }
}
