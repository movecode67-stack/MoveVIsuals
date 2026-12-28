package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.World;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class InfoHud extends HudModule {
   public final BoolSetting coords = this.add(new BoolSetting("coords", true).section("wifi.section.content"));
   public final BoolSetting nether = this.add(new BoolSetting("nether", false)).visibleIf(() -> this.coordsOn());
   public final BoolSetting facing = this.add(new BoolSetting("facing", true));
   public final BoolSetting speed = this.add(new BoolSetting("speed", true));
   private float smoothSpeed;

   public InfoHud() {
      super("info_hud", "pin", 2, 6.0F, 6.0F);
      this.usePanelStyle();
   }

   private boolean coordsOn() {
      return this.coords.on();
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      if (mc.player != null) {
         List<String[]> lines = new ArrayList();
         double x = mc.player.getX();
         double y = mc.player.getY();
         double z = mc.player.getZ();
         if (this.coords.on()) {
            lines.add(new String[]{"pin", String.format(Locale.ROOT, "%d  %d  %d", new Object[]{(int)Math.floor(x), (int)Math.floor(y), (int)Math.floor(z)})});
            if (this.nether.on()) {
               boolean inNether = mc.world != null && mc.world.getRegistryKey() == World.NETHER;
               double f = inNether ? 8.0 : 0.125;
               lines.add(new String[]{"layers", String.format(Locale.ROOT, "%d  %d", new Object[]{(int)Math.floor(x * f), (int)Math.floor(z * f)})});
            }
         }

         if (this.facing.on()) {
            float yaw = MathHelper.wrapDegrees(mc.player.getYaw());
            String[] dirs = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            String d = dirs[Math.floorMod(Math.round(yaw / 45.0F), 8)];
            lines.add(new String[]{"compass", String.format(Locale.ROOT, "%s  %.1f°", new Object[]{d, yaw})});
         }

         if (this.speed.on()) {
            double dx = x - Mc.lastX(mc.player);
            double dz = z - Mc.lastZ(mc.player);
            float bps = (float)Math.sqrt(dx * dx + dz * dz) * 20.0F;
            this.smoothSpeed = this.smoothSpeed + (bps - this.smoothSpeed) * 0.15F;
            lines.add(new String[]{"gauge", String.format(Locale.ROOT, "%.2f b/s", new Object[]{this.smoothSpeed})});
         }

         float size = 6.8F;
         float rowH = 11.0F;
         float w = 0.0F;

         for (String[] l : lines) {
            w = Math.max(w, Ui.width(Fonts.BOLD, l[1], size) + 22.0F);
         }

         float h = lines.size() * rowH + 6.0F;
         this.size(Math.max(w, 40.0F), Math.max(h, 12.0F));
         if (!lines.isEmpty()) {
            Glass.panel(ctx, 0.0F, 0.0F, w, h, 6.0F);
            float yy = 3.0F;

            for (int i = 0; i < lines.size(); i++) {
               String[] l = (String[])lines.get(i);
               Ui.icon(ctx, l[0], 6.0F, yy + 2.0F, 7.0F, Theme.accent(i * 0.15F));
               Ui.textMid(ctx, Fonts.BOLD, l[1], 17.0F, yy + rowH / 2.0F, size, -4342339);
               yy += rowH;
            }
         }
      }
   }
}
