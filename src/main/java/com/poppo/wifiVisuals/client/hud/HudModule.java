package com.poppo.wifiVisuals.client.hud;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public abstract class HudModule extends Module {
   public static final int TOP_LEFT = 0;
   public static final int TOP_RIGHT = 1;
   public static final int BOTTOM_LEFT = 2;
   public static final int BOTTOM_RIGHT = 3;
   public static final int TOP_CENTER = 4;
   public static final int BOTTOM_CENTER = 5;
   public static final int CENTER = 6;
   public final NumberSetting scale = this.add(new NumberSetting("scale", 1.0, 0.5, 2.0, 0.05).section("wifi.section.layout"));
   private ModeSetting surface;
   protected int anchor;
   protected float offX;
   protected float offY;
   private final int defaultAnchor;
   private final float defaultX;
   private final float defaultY;
   protected float width = 40.0F;
   protected float height = 12.0F;
   private boolean docked;

   protected final void usePanelStyle() {
      this.surface = this.add(new ModeSetting("hud_surface", "hud_theme", "hud_theme", "hud_normal", "hud_liquid").section("wifi.section.hud"));
   }

   protected final boolean liquidGlass() {
      return this.surface != null && !this.surface.is("hud_theme") ? this.surface.is("hud_liquid") : Theme.liquidHud();
   }

   public final void drawStyled(DrawContext ctx, float tickDelta, boolean editor) {
      boolean before = Glass.setLiquid(this.liquidGlass());

      try {
         this.draw(ctx, tickDelta, editor);
      } finally {
         Glass.setLiquid(before);
      }
   }

   protected HudModule(String id, String icon, int anchor, float offX, float offY) {
      super(id, Category.HUD, icon);
      this.anchor = this.defaultAnchor = anchor;
      this.offX = this.defaultX = offX;
      this.offY = this.defaultY = offY;
   }

   public abstract void draw(DrawContext var1, float var2, boolean var3);

   public void prepareDraw(DrawContext ctx, boolean editor) {
   }

   protected void size(float w, float h) {
      this.width = w;
      this.height = h;
   }

   public float scaledWidth() {
      return this.width * this.scale.f();
   }

   public float scaledHeight() {
      return this.height * this.scale.f();
   }

   public boolean shouldRender() {
      return true;
   }

   public float screenX(float screenW) {
      float w = this.scaledWidth();

      float position = switch (this.anchor) {
         case 1, 3 -> screenW - this.offX - w;
         default -> this.offX;
         case 4, 5, 6 -> screenW * 0.5F + this.offX - w * 0.5F;
      };
      return Math.max(0.0F, Math.min(position, screenW - w));
   }

   public float screenY(float screenH) {
      float h = this.scaledHeight();

      float position = switch (this.anchor) {
         case 2, 3, 5 -> screenH - this.offY - h;
         default -> this.offY;
         case 6 -> screenH * 0.5F + this.offY - h * 0.5F;
      };
      return Math.max(0.0F, Math.min(position, screenH - h));
   }

   public int anchor() {
      return this.anchor;
   }

   public boolean docked() {
      return this.docked;
   }

   public void setDocked(boolean docked) {
      this.docked = docked;
   }

   public void setScreenPos(float x, float y, float screenW, float screenH) {
      float w = this.scaledWidth();
      float h = this.scaledHeight();
      float cx = x + w * 0.5F;
      float cy = y + h * 0.5F;
      boolean right = cx > screenW * 0.62F;
      boolean left = cx < screenW * 0.38F;
      boolean bottom = cy > screenH * 0.5F;
      if (!left && !right && cy > screenH * 0.35F && cy < screenH * 0.65F) {
         this.anchor = 6;
         this.offX = cx - screenW * 0.5F;
         this.offY = cy - screenH * 0.5F;
         Wifi.markDirty();
      } else {
         if (!left && !right) {
            this.anchor = bottom ? 5 : 4;
            this.offX = cx - screenW * 0.5F;
         } else if (right) {
            this.anchor = bottom ? 3 : 1;
            this.offX = screenW - x - w;
         } else {
            this.anchor = bottom ? 2 : 0;
            this.offX = x;
         }

         this.offY = bottom ? screenH - y - h : y;
         Wifi.markDirty();
      }
   }

   public void resetLayout() {
      this.anchor = this.defaultAnchor;
      this.offX = this.defaultX;
      this.offY = this.defaultY;
      this.scale.reset();
   }

   protected boolean alignRight() {
      return this.anchor == 1 || this.anchor == 3;
   }

   protected boolean alignBottom() {
      return this.anchor == 2 || this.anchor == 3 || this.anchor == 5;
   }

   public JsonObject writeLayout() {
      JsonObject o = new JsonObject();
      o.addProperty("anchor", this.anchor);
      o.addProperty("x", this.offX);
      o.addProperty("y", this.offY);
      if (this.docked) {
         o.addProperty("docked", true);
      }

      return o;
   }

   public void readLayout(JsonObject o) {
      float savedAnchor = number(o, "anchor", this.defaultAnchor);
      this.anchor = savedAnchor >= 0.0F && savedAnchor <= 6.0F && savedAnchor == (int)savedAnchor ? (int)savedAnchor : this.defaultAnchor;
      this.offX = number(o, "x", this.defaultX);
      this.offY = number(o, "y", this.defaultY);
      this.docked = o.get("docked") instanceof JsonPrimitive flag && flag.isBoolean() && flag.getAsBoolean();
   }

   private static float number(JsonObject o, String key, float fallback) {
      if (o.get(key) instanceof JsonPrimitive p && (p.isNumber() || p.isString())) {
         try {
            float value = p.getAsFloat();
            if (Float.isFinite(value)) {
               return value;
            }
         } catch (NumberFormatException var5) {
         }
      }

      return fallback;
   }
}
