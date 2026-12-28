package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.canvas.Canvas;
import com.poppo.wifiVisuals.client.render.canvas.GuiCanvas;
import com.poppo.wifiVisuals.client.render.canvas.WorldCanvas;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.MinecraftFont;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public class PlayerEsp extends Module {
   public final ModeSetting players = this.add(new ModeSetting("players", "target", "target", "everyone").section("wifi.section.targets"));
   public final NumberSetting keep = this.add(new NumberSetting("keep", 8.0, 2.0, 30.0, 1.0).unit("s")).visibleIf(() -> this.players.is("target"));
   public final NumberSetting range = this.add(new NumberSetting("range", 32.0, 4.0, 64.0, 1.0).unit("m"));
   public final BoolSetting armor = this.add(new BoolSetting("armor", true).section("wifi.section.content"));
   public final BoolSetting hands = this.add(new BoolSetting("hands", true));
   public final ModeSetting durability = this.add(new ModeSetting("durability", "percent", "bar", "percent", "exact"));
   public final BoolSetting counts = this.add(new BoolSetting("counts", true));
   public final BoolSetting health = this.add(new BoolSetting("health", false).section("wifi.section.health"));
   public final BoolSetting hpNumber = this.add(new BoolSetting("hp_number", true)).visibleIf(this::hpOn);
   public final BoolSetting hpBar = this.add(new BoolSetting("hp_bar", true)).visibleIf(this::hpOn);
   public final ModeSetting hpColor = this.add(new ModeSetting("hp_color", "health", "health", "theme")).visibleIf(() -> this.health.on() && this.hpBar.on());
   public final NumberSetting scale = this.add(new NumberSetting("scale", 1.0, 0.5, 2.0, 0.05).section("wifi.section.layout"));
   public final NumberSetting armorSize = this.add(new NumberSetting("armor_size", 1.25, 0.6, 2.0, 0.05)).visibleIf(this.armor::on);
   public final NumberSetting setSide = this.add(new NumberSetting("set_side", 0.14, 0.0, 1.5, 0.02).unit("m"));
   public final NumberSetting setHeight = this.add(new NumberSetting("set_height", 0.0, -0.5, 1.5, 0.05).unit("m"));
   private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.field_6169, EquipmentSlot.field_6174, EquipmentSlot.field_6172, EquipmentSlot.field_6166};
   private static final int MAX_PLAYERS = 12;
   private static final float READ_DISTANCE = 10.0F;
   private static final float UNIT = 0.01F;
   private static final float ITEM = 40.0F;
   private static final float PITCH = 44.0F;
   private static final float HAND = 34.0F;
   private static final float NUM = 15.0F;
   private static final float MINI_W = 30.0F;
   private static final float MINI_H = 3.8F;
   private static final float BAR_W = 84.0F;
   private static final float BAR_H = 7.8F;
   private static final float HP_EM = 19.0F;
   private static final float HEART = 17.0F;
   private static final float ABS_EM = 13.0F;
   private static final int GOLD = -14006;
   private WorldCanvas canvas = new WorldCanvas();
   private Map<Integer, PlayerEsp.Mark> marks = new HashMap();
   private PlayerEntity target;
   private long targetSeen;
   private final Scene.Local<PlayerEsp.Saved> saved = Scene.local(PlayerEsp.Saved::new);
   private PlayerEsp.Saved loaded;

   private boolean hpOn() {
      return this.health.on();
   }

   private void useScene() {
      PlayerEsp.Saved s = this.saved.get();
      if (s != this.loaded) {
         if (this.loaded != null) {
            this.loaded.canvas = this.canvas;
            this.loaded.marks = this.marks;
            this.loaded.target = this.target;
            this.loaded.targetSeen = this.targetSeen;
         }

         if (s.canvas == null) {
            s.canvas = new WorldCanvas();
            s.marks = new HashMap();
         }

         this.canvas = s.canvas;
         this.marks = s.marks;
         this.target = s.target;
         this.targetSeen = s.targetSeen;
         this.loaded = s;
      }
   }

   @Override
   public Play preview() {
      return new Plays.Over(Plays.hits(this)) {
         @Override
         public void start(Stage s) {
            super.start(s);
            s.hero().at(-1.9, 0.0, 0.1).face(-90.0F);
            s.foe().at(0.15, 0.0, 0.0).face(15.0F);
            s.focus(0.36, 0.92, 0.0, 4.8F);
            LivingEntity d = s.foe().entity;
            d.equipStack(EquipmentSlot.field_6169, PlayerEsp.previewEquipment(Items.field_8805, 0.14F));
            d.equipStack(EquipmentSlot.field_6174, PlayerEsp.previewEquipment(Items.field_8058, 0.32F));
            d.equipStack(EquipmentSlot.field_6172, PlayerEsp.previewEquipment(Items.field_8396, 0.49F));
            d.equipStack(EquipmentSlot.field_6166, PlayerEsp.previewEquipment(Items.field_8285, 0.63F));
            d.equipStack(EquipmentSlot.field_6173, PlayerEsp.previewEquipment(Items.field_8802, 0.26F));
            d.equipStack(EquipmentSlot.field_6171, new ItemStack(Items.field_8463, 12));
         }

         @Override
         public void aroundActors(Stage s, boolean before) {
            super.aroundActors(s, before);
            if (before) {
               PlayerEsp.this.useScene();
               if (Stage.target() instanceof PlayerEntity p) {
                  PlayerEsp.this.target = p;
                  PlayerEsp.this.targetSeen = System.currentTimeMillis();
               }

               PlayerEsp.this.layout(s.partial());
            }
         }

         @Override
         public void overlay(Stage s, DrawContext ctx, float x, float y, float width, float height) {
            PlayerEsp.this.drawPreviewEquipment(s, ctx, x, y, width, height);
         }
      };
   }

   private static ItemStack previewEquipment(Item item, float wear) {
      ItemStack stack = new ItemStack(item);
      stack.setDamage(Math.round(stack.getMaxDamage() * wear));
      return stack;
   }

   private void drawPreviewEquipment(Stage stage, DrawContext ctx, float x, float y, float width, float height) {
      if ((this.armor.on() || this.hands.on()) && stage.foe() != null) {
         PlayerEntity player = stage.foe().entity;
         Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(stage.cameraRotation());
         right.y = 0.0F;
         if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
         }

         right.normalize();
         double offset = player.getWidth() * 0.5 + 0.19 + this.setSide.d();
         Vec3d pos = player.getLerpedPos(stage.partial())
            .subtract(stage.cameraPos())
            .add(right.x * offset, player.getHeight() * 0.52 + this.setHeight.d(), right.z * offset);
         Vector4f point = stage.view().transform(new Vector4f((float)pos.x, (float)pos.y, (float)pos.z, 1.0F));
         float aspect = width / Math.max(1.0F, height);
         new Matrix4f().perspective((float)Math.toRadians(stage.fov(aspect)), aspect, 0.05F, 400.0F).transform(point);
         if (!(point.w <= 0.05F)) {
            float midX = x + (0.5F + point.x / point.w * 0.5F) * width;
            float midY = y + (0.5F - point.y / point.w * 0.5F) * height;
            float panelW = (this.armor.on() ? 40.0F * this.armorK() + 54.0F : 0.0F) + (this.hands.on() ? 34.0F : 0.0F);
            float panelH = this.setHalf() * 2.0F;
            float fit = Math.min(height / 520.0F, 0.66F) * (float)Math.sqrt(this.scale.f());
            fit = Math.min(fit, (height - 8.0F) / panelH);
            fit = Math.min(fit, (width - 10.0F) / (panelW + 10.0F));
            if (!(fit <= 0.0F)) {
               midX = MathHelper.clamp(midX, x + 5.0F, Math.max(x + 5.0F, x + width - (panelW + 4.0F) * fit - 5.0F));
               midY = MathHelper.clamp(midY, y + panelH * fit / 2.0F + 4.0F, y + height - panelH * fit / 2.0F - 4.0F);
               Canvas canvas = new GuiCanvas(ctx);
               canvas.push();
               canvas.translate(midX, midY);
               canvas.scale(fit, fit);
               canvas.gradV(-6.0F, -this.setHalf() - 5.0F, panelW + 10.0F, panelH + 10.0F, 8.0F, -736418248, -1307963108);
               canvas.stroke(-6.0F, -this.setHalf() - 5.0F, panelW + 10.0F, panelH + 10.0F, 8.0F, 1.3F, 1174405119);
               this.set(canvas, player);
               canvas.pop();
            }
         }
      }
   }

   public PlayerEsp() {
      super("player_esp", Category.ENTITY, "user");
   }

   @Override
   public void onDisable() {
      this.useScene();
      this.marks.clear();
      this.target = null;
      this.canvas.clear();
   }

   @Override
   public void onTick() {
      this.useScene();
      if (mc.player != null && mc.world != null && this.players.is("target")) {
         long now = System.currentTimeMillis();
         if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof PlayerEntity p && p != mc.player && p.isAlive()) {
            this.target = p;
            this.targetSeen = now;
         }

         if (Combat.target(1000L, false) instanceof PlayerEntity p && p != mc.player) {
            this.target = p;
            this.targetSeen = Math.max(this.targetSeen, Combat.lastHitTime());
         }

         if (this.target != null
            && (
               this.target.isRemoved()
                  || !this.target.isAlive()
                  || this.target.getEntityWorld() != mc.world
                  || now - this.targetSeen > this.keep.d() * 1000.0
                  || this.target.squaredDistanceTo(mc.player) > this.range.d() * this.range.d()
            )) {
            this.target = null;
         }
      }
   }

   public static void beforeEntities(float tickDelta) {
      PlayerEsp m = Wifi.modules() == null ? null : Wifi.modules().get(PlayerEsp.class);
      if (m != null && m.isEnabled()) {
         m.useScene();
         m.layout(tickDelta);
      }
   }

   @Override
   public void renderAfterPost(float tickDelta) {
      this.useScene();
      if (!this.canvas.isEmpty()) {
         this.canvas.render();
      }
   }

   private void layout(float tickDelta) {
      this.canvas.clear();
      if (Stage.self() != null && mc.world != null && (!mc.options.hudHidden || Stage.previewing())) {
         WorldDraw.beginFrame();
         long now = System.currentTimeMillis();

         for (PlayerEsp.Mark m : this.marks.values()) {
            m.live = false;
         }

         for (PlayerEntity p : this.wanted()) {
            PlayerEsp.Mark m = (PlayerEsp.Mark)this.marks.computeIfAbsent(p.getId(), k -> new PlayerEsp.Mark());
            if (m.player != p) {
               m.hp.snap(frac(p));
               m.ghost.snap(frac(p));
               m.lastTotal = -1.0F;
            }

            m.player = p;
            m.live = true;
         }

         Iterator<Entry<Integer, PlayerEsp.Mark>> it = this.marks.entrySet().iterator();

         while (it.hasNext()) {
            PlayerEsp.Mark m = (PlayerEsp.Mark)((Entry)it.next()).getValue();
            float a = m.in.to(m.live ? 1.0F : 0.0F);
            if (!m.live && a < 0.01F) {
               it.remove();
            } else if (m.player != null && !m.player.isRemoved() && !(a < 0.01F)) {
               track(m, now);
               this.place(m, a, tickDelta, now);
            }
         }
      }
   }

   private static void track(PlayerEsp.Mark m, long now) {
      PlayerEntity p = m.player;
      float f = frac(p);
      float total = p.getHealth() + p.getAbsorptionAmount();
      if (m.lastTotal >= 0.0F && total < m.lastTotal - 0.05F) {
         m.hitAt = now;
         m.ghostHold = now + 380L;
      }

      m.lastTotal = total;
      m.hp.to(f);
      if (f > m.ghost.get()) {
         m.ghost.snap(f);
      } else {
         m.ghost.to(now < m.ghostHold ? m.ghost.get() : f);
      }

      m.absorb.to(Math.min(1.0F, p.getAbsorptionAmount() / Math.max(1.0F, p.getMaxHealth())));
   }

   private List<PlayerEntity> wanted() {
      List<PlayerEntity> out = new ArrayList();
      double r2 = this.range.d() * this.range.d();
      if (this.players.is("target")) {
         if (this.target != null && this.shows(this.target, r2)) {
            out.add(this.target);
         }

         return out;
      } else {
         PlayerEntity me = Stage.self();
         if (Stage.previewing()) {
            for (Entity e : Stage.entities()) {
               if (e instanceof PlayerEntity p && this.shows(p, r2)) {
                  out.add(p);
               }
            }
         } else {
            for (PlayerEntity p : mc.world.getPlayers()) {
               if (this.shows(p, r2)) {
                  out.add(p);
               }
            }
         }

         out.sort(Comparator.comparingDouble(px -> px.squaredDistanceTo(me)));
         return out.size() > 12 ? out.subList(0, 12) : out;
      }
   }

   private boolean shows(PlayerEntity p, double r2) {
      PlayerEntity me = Stage.self();
      return p != me
         && p.isAlive()
         && !p.isSpectator()
         && !p.isInvisible()
         && p.squaredDistanceTo(me) <= r2
         && (Stage.previewing() || mc.player.canSee(p));
   }

   private static float frac(PlayerEntity p) {
      return Math.max(0.0F, Math.min(1.0F, p.getHealth() / Math.max(1.0F, p.getMaxHealth())));
   }

   private static SdfFont numFont() {
      SdfFont f = MinecraftFont.get();
      return f != null ? f : Fonts.BOLD;
   }

   private void place(PlayerEsp.Mark m, float a, float tickDelta, long now) {
      PlayerEntity p = m.player;
      Vec3d cam = WorldDraw.camera();
      float bx = (float)(MathHelper.lerp(tickDelta, p.lastRenderX, p.getX()) - cam.x);
      float by = (float)(MathHelper.lerp(tickDelta, p.lastRenderY, p.getY()) - cam.y);
      float bz = (float)(MathHelper.lerp(tickDelta, p.lastRenderZ, p.getZ()) - cam.z);
      float h = p.getHeight();
      float w = p.getWidth();
      float dist = (float)Math.sqrt(bx * bx + (by + h * 0.5F) * (by + h * 0.5F) + bz * bz);
      float g = Math.max(1.0F, dist / 10.0F) * this.scale.f();
      float unit = 0.01F * g;
      float pop = Math.max(0.0F, Easing.outBack(a));
      float alpha = a * Math.max(0.0F, Math.min(1.0F, (this.range.f() - dist) / 4.0F));
      if (!(alpha < 0.01F)) {
         if (!Stage.previewing() && (this.armor.on() || this.hands.on())) {
            Vector3f right = new Vector3f(WorldDraw.right());
            right.y = 0.0F;
            if (right.lengthSquared() < 1.0E-6F) {
               right.set(1.0F, 0.0F, 0.0F);
            }

            right.normalize();
            float side = w * 0.5F + this.setSide.f();
            float half = this.setHalf() * 0.01F * this.scale.f();
            float mid = Math.max(h * 0.5F, half + 0.02F);
            this.canvas.begin(bx + right.x * side, by + mid + this.setHeight.f(), bz + right.z * side, unit, 0.0F, 0.0F, true);
            this.canvas.pushAlpha(alpha);
            this.canvas.scale(pop);
            this.set(this.canvas, p);
            this.canvas.popAlpha();
         }

         if (this.health.on() && (this.hpNumber.on() || this.hpBar.on())) {
            boolean scoreLine = dist < 10.0F && mc.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.field_45158) != null;
            float top = h + 0.5F + (scoreLine ? 0.26F : 0.0F) + 0.07F;
            this.canvas.begin(bx, by + top, bz, unit, 0.0F, 0.0F);
            this.canvas.pushAlpha(alpha);
            this.canvas.scale(pop);
            this.healthPlate(m, p, now);
            this.canvas.popAlpha();
         }
      }
   }

   private float armorK() {
      return this.armor.on() ? this.armorSize.f() : 1.0F;
   }

   private float setHalf() {
      float k = this.armorK();
      return (132.0F * k + 40.0F * k) / 2.0F;
   }

   private void set(Canvas c, PlayerEntity p) {
      boolean bar = this.durability.is("bar");
      boolean exact = this.durability.is("exact");
      float k = this.armorK();
      float piece = 40.0F * k;
      float pitch = 44.0F * k;
      float t = 1.0F + (k - 1.0F) * 0.5F;
      float num = 15.0F * t;
      float miniW = 30.0F * t;
      float miniH = 3.8F * t;
      List<ItemStack> worn = new ArrayList();
      if (this.armor.on()) {
         for (EquipmentSlot s : ARMOR) {
            ItemStack st = p.getEquippedStack(s);
            if (st != null && !st.isEmpty()) {
               worn.add(st);
            }
         }
      }

      float top = -this.setHalf();
      float x = 0.0F;
      SdfFont font = numFont();
      if (!worn.isEmpty()) {
         float cellX = piece + 6.0F;
         float cellW = miniW;
         String[] labels = new String[worn.size()];

         for (int i = 0; i < worn.size(); i++) {
            ItemStack st = (ItemStack)worn.get(i);
            float d = dur(st);
            if (d >= 0.0F && !bar) {
               labels[i] = exact ? String.valueOf(st.getMaxDamage() - st.getDamage()) : Math.round(d * 100.0F) + "%";
               cellW = Math.max(cellW, font.width(labels[i], num));
            }
         }

         for (int i = 0; i < worn.size(); i++) {
            ItemStack st = (ItemStack)worn.get(i);
            float y = top + i * pitch;
            float mid = y + piece / 2.0F;
            this.item(c, st, 0.0F, y, piece);
            float d = dur(st);
            if (!(d < 0.0F)) {
               if (labels[i] != null) {
                  this.number(c, font, labels[i], cellX, mid - num * 0.3F, num, durColor(d));
                  this.miniBar(c, cellX, mid + num * 0.43F, cellW, miniH, d);
               } else {
                  this.miniBar(c, cellX, mid - miniH * 0.65F, cellW, miniH * 1.3F, d);
               }
            }
         }

         x = cellX + cellW + 11.0F;
      }

      if (this.hands.on()) {
         ItemStack[] held = new ItemStack[]{p.getMainHandStack(), p.getOffHandStack()};

         for (int i = 0; i < held.length; i++) {
            ItemStack st = held[i];
            if (st != null && !st.isEmpty()) {
               float y = top + i * pitch + (piece - 34.0F) / 2.0F;
               this.item(c, st, x, y, 34.0F);
               if (this.counts.on() && st.getCount() > 1) {
                  String n = String.valueOf(st.getCount());
                  float cw = font.width(n, 15.0F);
                  if (c instanceof WorldCanvas wc) {
                     wc.lift(20.400002F);
                  }

                  this.number(c, font, n, x + 34.0F - cw + 1.5F, y + 34.0F - 3.5F, 15.0F, -1);
                  if (c instanceof WorldCanvas wc) {
                     wc.lift(0.0F);
                  }
               }

               float d = dur(st);
               if (d >= 0.0F) {
                  this.miniBar(c, x + 3.4F, y + 34.0F + 1.2F, 27.2F, 3.4199998F, d);
               }
            }
         }
      }
   }

   private void item(Canvas c, ItemStack st, float x, float y, float size) {
      c.push();
      c.translate(x, y);
      c.scale(size / 16.0F);
      c.item(st, 0.0F, 0.0F);
      c.pop();
   }

   private void number(Canvas c, SdfFont font, String s, float x, float cy, float size, int color) {
      float o = size / 8.0F;
      int shadow = Colors.withAlpha(Colors.lerp(color, -16777216, 0.75F), Colors.alpha(color));
      c.textMid(font, s, x + o, cy + o, size, shadow);
      c.textMid(font, s, x, cy, size, color);
   }

   private void miniBar(Canvas c, float x, float y, float w, float h, float d) {
      c.rect(x, y, w, h, h / 2.0F, Colors.withAlpha(658708, 0.72F));
      int tint = durColor(d);
      c.gradH(x, y, Math.max(h, w * d), h, h / 2.0F, Colors.lerp(tint, -16777216, 0.15F), Colors.mixWhite(tint, 0.2F));
   }

   private void healthPlate(PlayerEsp.Mark m, PlayerEntity p, long now) {
      WorldCanvas c = this.canvas;
      float level = Math.max(0.0F, Math.min(1.0F, m.hp.get()));
      float since = (float)(now - m.hitAt) / 1000.0F;
      float flash = since < 0.6F ? (float)Math.exp(-since * 8.0) : 0.0F;
      float low = level < 0.3F ? 0.5F + 0.5F * (float)Math.sin(now / 1000.0 * 8.0) : 0.0F;
      int c1;
      int c2;
      if (this.hpColor.is("theme")) {
         c1 = Theme.accent(0.0F);
         c2 = Theme.accent(0.5F);
      } else {
         c1 = Colors.hsv(level * 0.31F, 0.82F, 0.92F, 255);
         c2 = Colors.hsv(Math.min(0.36F, level * 0.31F + 0.05F), 0.6F, 1.0F, 255);
      }

      c1 = Colors.lerp(c1, -1, flash * 0.7F);
      c2 = Colors.lerp(c2, -1, flash * 0.7F);
      float rowBottom = 0.0F;
      if (this.hpBar.on()) {
         float left = -42.0F;
         float y = -9.8F;
         float r = 3.9F;
         float fillW = 84.0F * level;
         float ghostW = 84.0F * Math.max(level, m.ghost.get());
         if (fillW > 0.1F) {
            c.shadow(left, y, Math.max(fillW, 7.8F), 7.8F, r, 7.0F, Colors.withAlpha(c1, 0.3F + 0.4F * flash + 0.2F * low));
         }

         c.rect(left - 1.4F, y - 1.4F, 86.8F, 10.6F, r + 1.4F, Colors.withAlpha(263690, 0.82F));
         c.gradV(left, y, 84.0F, 7.8F, r, Colors.withAlpha(1843760, 0.95F), Colors.withAlpha(1382948, 0.95F));
         if (ghostW > fillW + 0.2F) {
            c.rect(left, y, ghostW, 7.8F, r, Colors.withAlpha(16770024, 0.85F));
         }

         if (fillW > 0.2F) {
            float bright = 0.18F * low;
            c.gradH(left, y, Math.max(fillW, 7.8F), 7.8F, r, Colors.mixWhite(c1, bright), Colors.mixWhite(c2, bright));
            if (fillW > 9.360001F) {
               c.rect(left + r * 0.6F, y + 1.404F, fillW - r * 1.2F, 2.184F, 1.092F, Colors.withAlpha(16777215, 0.25F));
            }
         }

         int hearts = Math.round(Math.max(1.0F, p.getMaxHealth()) / 2.0F);
         if (hearts >= 2 && hearts <= 30) {
            for (int i = 1; i < hearts; i++) {
               float tx = left + 84.0F * i / hearts;
               c.rect(tx - 0.4F, y + 1.482F, 0.8F, 4.836F, 0.2F, Colors.withAlpha(263690, tx < left + fillW ? 0.42F : 0.3F));
            }
         }

         float ab = m.absorb.get();
         if (ab > 0.005F) {
            c.gradH(left, y + 7.8F + 2.4F, Math.max(2.6F, 84.0F * ab), 2.6F, 1.3F, -10934, -19712);
         }

         rowBottom = y - 5.0F;
      }

      if (this.hpNumber.on()) {
         SdfFont font = numFont();
         float em = 19.0F * (1.0F + 0.25F * flash);
         String hp = String.format(Locale.ROOT, "%.1f", new Object[]{p.getHealth()});
         float abs = p.getAbsorptionAmount();
         String ab = abs > 0.05F ? "+" + Math.round(abs) : "";
         float heart = 17.0F * (1.0F + 0.2F * flash + 0.12F * low);
         float gap = 4.0F;
         float abGap = 3.5F;
         float tw = font.width(hp, em);
         float aw = ab.isEmpty() ? 0.0F : abGap + font.width(ab, 13.0F);
         float total = heart + gap + tw + aw;
         float cy = rowBottom - font.cap() * 19.0F * 0.5F;
         float l = -total / 2.0F;
         c.icon("heart_fill", l, cy - heart / 2.0F, heart, Colors.withAlpha(3804694, 0.6F));
         c.iconFill("heart_fill", l, cy - heart / 2.0F, heart, abs > 0.05F ? -14006 : -50347, level);
         int col = Colors.lerp(Colors.lerp(-1, c2, 0.3F), -1, flash);
         this.number(c, font, hp, l + heart + gap, cy, em, col);
         if (!ab.isEmpty()) {
            this.number(c, font, ab, l + heart + gap + tw + abGap, cy + (em - 13.0F) * 0.25F, 13.0F, -14006);
         }
      }
   }

   private static float dur(ItemStack st) {
      return st != null && !st.isEmpty() && st.isDamageable() && st.getMaxDamage() > 0 ? 1.0F - (float)st.getDamage() / st.getMaxDamage() : -1.0F;
   }

   private static int durColor(float d) {
      if (d > 0.6F) {
         return Colors.lerp(-340971, -11870592, (d - 0.6F) / 0.4F);
      } else {
         return d > 0.25F ? Colors.lerp(-429290, -340971, (d - 0.25F) / 0.35F) : Colors.lerp(-1096636, -429290, d / 0.25F);
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Mark {
      final Anim in = new Anim(0.0F, 9.0F);
      final Anim hp = new Anim(1.0F, 10.0F);
      final Anim ghost = new Anim(1.0F, 3.2F);
      final Anim absorb = new Anim(0.0F, 8.0F);
      PlayerEntity player;
      boolean live;
      float lastTotal = -1.0F;
      long hitAt;
      long ghostHold;
   }

   @Environment(EnvType.CLIENT)
   private static final class Saved {
      WorldCanvas canvas;
      Map<Integer, PlayerEsp.Mark> marks;
      PlayerEntity target;
      long targetSeen;
   }
}
