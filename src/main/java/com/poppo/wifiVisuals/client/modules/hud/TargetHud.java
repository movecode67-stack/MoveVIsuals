package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.BreakTracker;
import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.EatTracker;
import com.poppo.wifiVisuals.client.core.ShieldTracker;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.HudEditorScreen;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.canvas.Canvas;
import com.poppo.wifiVisuals.client.render.canvas.GuiCanvas;
import com.poppo.wifiVisuals.client.render.canvas.WorldCanvas;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Window;
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.component.DataComponentTypes;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class TargetHud extends HudModule {
   public final ModeSetting style = this.add((new ModeSetting("style", "glass", "glass", "target_equipment", "target_duel", "target_compact") {
      @Override
      protected String sanitize(String mode) {
         return super.sanitize(switch (mode) {
            case "ring" -> "target_duel";
            case "bar" -> "target_compact";
            default -> mode;
         });
      }

      @Override
      public String modeName(String mode) {
         return mode.equals("glass") ? Lang.get("wifi.mode.target_default") : super.modeName(mode);
      }
   }).section("wifi.section.style"));
   public final ModeSetting position = this.add(new ModeSetting("position", "fixed", "fixed", "follow"));
   public final ModeSetting followSide = this.add(new ModeSetting("follow_side", "right", "right", "left", "above", "below", "inside"))
      .visibleIf(() -> this.position.is("follow"));
   public final NumberSetting sideX = this.add(offset("side_x"))
      .visibleIf(() -> this.position.is("follow") && (this.followSide.is("left") || this.followSide.is("right")));
   public final NumberSetting sideY = this.add(offset("side_y")).visibleIf(this.sideX::isVisible);
   public final NumberSetting insideX = this.add(offset("inside_x")).visibleIf(() -> this.position.is("follow") && this.followSide.is("inside"));
   public final NumberSetting insideY = this.add(offset("inside_y")).visibleIf(this.insideX::isVisible);
   public final NumberSetting belowX = this.add(offset("below_x")).visibleIf(() -> this.position.is("follow") && this.followSide.is("below"));
   public final NumberSetting belowY = this.add(offset("below_y")).visibleIf(this.belowX::isVisible);
   public final NumberSetting belowSize = this.add(new NumberSetting("below_size", 1.3, 0.5, 2.5, 0.05).unit("×")).visibleIf(this.belowX::isVisible);
   public final BoolSetting throughWalls = this.add(new BoolSetting("through_walls", true)).visibleIf(() -> this.position.is("follow"));
   public final ModeSetting barColor = this.add(new ModeSetting("bar_color", "theme", "theme", "health"));
   public final BoolSetting items = this.add(new BoolSetting("items", true).section("wifi.section.content"));
   public final ModeSetting durability = this.add(new ModeSetting("durability", "bar", "bar", "percent", "exact")).visibleIf(this.items::on);
   public final BoolSetting armorDiff = this.add(new BoolSetting("armor_diff", false)).visibleIf(this.items::on);
   public final BoolSetting hpDiff = this.add(new BoolSetting("hp_diff", true));
   public final BoolSetting distance = this.add(new BoolSetting("distance", false));
   public final BoolSetting eating = this.add(new BoolSetting("eating", true));
   public final BoolSetting mining = this.add(new BoolSetting("mining", true));
   public final BoolSetting shieldInfo = this.add(new BoolSetting("shield_info", true));
   public final BoolSetting combo = this.add(new BoolSetting("combo", true));
   public final BoolSetting hitFx = this.add(new BoolSetting("hit_fx", true).section("wifi.section.hits"));
   public final BoolSetting damageNumbers = this.add(new BoolSetting("damage_numbers", true));
   public final BoolSetting model3d = this.add(new BoolSetting("model_3d", true));
   public final BoolSetting onAim = this.add(new BoolSetting("on_aim", true).section("wifi.section.behavior"));
   public final NumberSetting range = this.add(new NumberSetting("range", 12.0, 4.0, 32.0, 1.0).unit("m"));
   public final NumberSetting timeout = this.add(new NumberSetting("timeout", 5.0, 1.0, 15.0, 0.5).unit("s"));
   private static final int GOLD = -14006;
   private static final int GOD = -42272;
   private static final int RED = -50354;
   private static final int BLUE = -1381654;
   private static final int GOOD = -10755189;
   private static final int BAD = -44176;
   private static final int C_FOOD = -19372;
   private static final int C_DRINK = -986896;
   private static final int C_MINE = -855310;
   private static final int FRAME = -15527149;
   private static final int ACT_EAT = 1;
   private static final int ACT_DRINK = 2;
   private static final int ACT_USE = 3;
   private static final int ACT_MINE = 4;
   private static final long COMBO_MS = 3000L;
   private static final float EQUIPMENT_BODY = 42.0F;
   private static final float EQUIPMENT_TOP = 20.0F;
   private LivingEntity target;
   private long lastAttack;
   private long lastSeen;
   private LivingEntity shown;
   private final Anim show = new Anim(0.0F, 11.0F);
   private final Anim hp = new Anim(1.0F, 20.0F);
   private final Anim ghost = new Anim(1.0F, 4.0F);
   private final Anim absorb = new Anim(0.0F, 9.0F);
   private final Anim hurt = new Anim(0.0F, 12.0F);
   private final Anim flash = new Anim(0.0F, 6.0F);
   private final Anim cardW = new Anim(150.0F, 12.0F);
   private final Anim comboAnim = new Anim(0.0F, 12.0F);
   private final Anim comboPop = new Anim(0.0F, 9.0F);
   private final Anim shieldAnim = new Anim(0.0F, 10.0F);
   private static final float WORLD_UNIT = 0.0085F;
   private static TargetHud followForFrame;
   private final WorldCanvas worldCard = new WorldCanvas();
   private final Vector3f horizontalRight = new Vector3f();
   private Object followRenderKey;
   private float headX;
   private float headY;
   private float headSize;
   private final Anim actAnim = new Anim(0.0F, 12.0F);
   private int actKind;
   private int actColor = -14006;
   private ItemStack actIcon = ItemStack.EMPTY;
   private Item actItem;
   private boolean actUsing;
   private float actProgress;
   private float actLeft;
   private long actStart;
   private long crumbAt;
   private long appleAt;
   private EquipmentSlot actSlot = EquipmentSlot.field_6173;
   private float actTileX = -1.0F;
   private float actTileY;
   private double swingPh;
   private static final double SWING = 2.6;
   private boolean shieldBroken;
   private float lastHealth = -1.0F;
   private long ghostHold;
   private long lastHitTime;
   private long lastFrame;
   private int shownCombo;
   private int lastTier;
   private float hitDir = 1.0F;
   private float hpX;
   private float hpY;
   private float barX;
   private float barY;
   private float barW;
   private float barH;
   private int gapples;
   private int godApples;
   private final List<TargetHud.Bit> bits = new ArrayList();
   private final List<TargetHud.Popup> popups = new ArrayList();
   private final Random random = new Random();
   private double frameStamp = -1.0;
   private boolean frameVisible;
   private boolean frameEditor;
   private float vis;
   private float health;
   private float max;
   private float hurtV;
   private float cardWidth;
   private float cardScale;
   private float recoilX;
   private float recoilY;
   private float recoilRot;
   private String name = "";
   private String hpText = "";
   private String totalText = "";
   private String maxText = "";
   private String absText;
   private String diffStr;
   private String distText;
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.field_6173, EquipmentSlot.field_6169, EquipmentSlot.field_6174, EquipmentSlot.field_6172, EquipmentSlot.field_6166, EquipmentSlot.field_6171
   };

   private static NumberSetting offset(String id) {
      return new NumberSetting(id, 0.0, -2.0, 2.0, 0.05).unit("m");
   }

   public TargetHud() {
      super("target_hud", "heart", 5, 70.0F, 70.0F);
      this.usePanelStyle();
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public void onAttack(Entity e) {
      if (e instanceof LivingEntity le && !(e instanceof ArmorStandEntity) && e != mc.player) {
         this.target = le;
         this.lastAttack = System.currentTimeMillis();
         this.lastSeen = this.lastAttack;
      }
   }

   private void trackTarget() {
      if (mc.player != null && mc.world != null) {
         long now = System.currentTimeMillis();
         if (this.onAim.on() && mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof PlayerEntity p && p != mc.player && p.isAlive()) {
            if (this.target != p) {
               this.target = p;
               this.lastAttack = 0L;
            }

            this.lastSeen = now;
         }

         if (this.target != null) {
            boolean gone = this.target.isRemoved() || this.target.getEntityWorld() != mc.world;
            boolean dead = !this.target.isAlive() || this.target.getHealth() <= 0.0F;
            boolean far = this.target.squaredDistanceTo(mc.player) > this.range.d() * this.range.d();
            boolean expired = now - Math.max(this.lastAttack, this.lastSeen) > this.timeout.d() * 1000.0;
            if (gone || far || expired || dead && this.target.deathTime > 15) {
               this.target = null;
            }
         }
      } else {
         this.target = null;
      }
   }

   @Override
   public boolean shouldRender() {
      return this.show.get() > 0.01F || this.target != null;
   }

   @Override
   public void onTick() {
      this.trackTarget();
      if (this.eating.on()) {
         EatTracker.tick();
      }
   }

   private static int alpha(int c, int a) {
      return Colors.withAlpha(c, Math.max(0, Math.min(255, a)));
   }

   private static String fmt(float v) {
      int tenths = Math.round(Math.abs(v) * 10.0F);
      return (v < 0.0F ? "-" : "") + tenths / 10 + "." + tenths % 10;
   }

   private static float frac(float v, float max) {
      return max <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, v / max));
   }

   private int accent(float off) {
      return Colors.lerp(Theme.accent(off), -50354, this.flash.get() * 0.7F);
   }

   public boolean followsInWorld() {
      return this.position.is("follow") && !(mc.currentScreen instanceof HudEditorScreen);
   }

   private boolean update(boolean editor) {
      double stamp = Frame.time();
      if (stamp == this.frameStamp && editor == this.frameEditor) {
         return this.frameVisible;
      }

      this.frameStamp = stamp;
      this.frameEditor = editor;
      this.frameVisible = false;
      LivingEntity t = this.target;
      if (t == null && editor) {
         t = mc.player;
      }

      this.vis = this.show.to(t != null ? 1.0F : 0.0F);
      if (t != null && t != this.shown) {
         this.shown = t;
         float f = frac(t.getHealth(), t.getMaxHealth());
         this.hp.snap(f);
         this.ghost.snap(f);
         this.absorb.snap(frac(t.getAbsorptionAmount(), t.getMaxHealth()));
         this.lastHealth = t.getHealth() + t.getAbsorptionAmount();
         this.bits.clear();
         this.popups.clear();
         this.shownCombo = 0;
         this.lastTier = 0;
      }

      if (this.width < 20.0F) {
         this.size(150.0F, this.cardHeight());
      }

      if (this.shown != null && !(this.vis < 0.01F)) {
         LivingEntity e = this.shown;
         long now = System.currentTimeMillis();
         float dt = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.lastFrame) / 1000.0F);
         this.lastFrame = now;
         this.health = Math.max(0.0F, e.getHealth());
         this.max = Math.max(1.0F, e.getMaxHealth());
         float total = this.health + e.getAbsorptionAmount();
         float f = frac(this.health, this.max);
         if (this.lastHealth >= 0.0F && total < this.lastHealth - 0.05F) {
            this.onHit(this.lastHealth - total, f, now);
         }

         this.lastHealth = total;
         this.hp.to(f);
         if (f > this.ghost.get()) {
            this.ghost.snap(f);
         }

         this.ghost.to(now < this.ghostHold ? this.ghost.get() : f);
         this.absorb.to(frac(e.getAbsorptionAmount(), this.max));
         this.hurtV = this.hurt.to(e.hurtTime > 0 ? 1.0F : 0.0F);
         this.flash.to(0.0F);
         int c = e == Combat.target(5000L, false) ? Combat.combo() : 0;
         boolean comboOn = this.combo.on() && c >= 2 && now - Combat.lastHitTime() < 3000L;
         if (comboOn && c != this.shownCombo) {
            this.comboPop.snap(1.0F);
            int tier = tier(c);
            if (tier > this.lastTier && this.hitFx.on()) {
               this.comboBurst(c);
            }

            this.lastTier = tier;
         }

         if (!comboOn) {
            this.lastTier = 0;
         }

         this.shownCombo = c;
         this.comboAnim.to(comboOn ? 1.0F : 0.0F);
         this.comboPop.to(0.0F);
         EatTracker.Eater ea = this.eating.on() ? EatTracker.of(e.getId()) : null;
         this.gapples = ea == null ? 0 : ea.gapples;
         this.godApples = ea == null ? 0 : ea.godApples;
         this.appleAt = ea == null ? 0L : ea.countedAt;
         this.updateActivity(e, now);
         boolean blockingNow = this.shieldInfo.on() && e.isBlocking() && e != mc.player;
         float brokenLeft = this.shieldInfo.on() ? ShieldTracker.disabledLeft(e) : 0.0F;
         this.shieldAnim.to(!blockingNow && !(brokenLeft > 0.0F) ? 0.0F : 1.0F);
         if (blockingNow) {
            this.shieldBroken = false;
         } else if (brokenLeft > 0.0F) {
            this.shieldBroken = true;
         }

         this.name = e.getName().getString();
         this.hpText = fmt(this.hp.get() * this.max);
         this.totalText = fmt((this.hp.get() + this.absorb.get()) * this.max);
         this.maxText = "/" + Math.round(this.max);
         this.absText = this.absorb.get() > 0.005F ? "+" + fmt(this.absorb.get() * this.max) : null;
         this.diffStr = this.diffString(e);
         this.distText = this.distance.on() && mc.player != null && e != mc.player ? fmt(mc.player.distanceTo(e)) + "m" : null;
         float nameW = Ui.width(Fonts.BOLD, this.name, 7.5F);

         float want = switch ((String)this.style.get()) {
            case "target_equipment" -> Math.max(this.items.on() ? 130.0F : 113.0F, nameW + 58.0F + this.countersWidth());
            case "target_duel" -> Math.max(this.items.on() ? 144.0F : 121.0F, nameW + 57.0F + this.countersWidth());
            case "target_compact" -> Math.max(102.0F, nameW + 57.0F + this.countersWidth());
            default -> Math.max(this.items.on() ? 138.0F : 116.0F, nameW + 58.0F + this.countersWidth());
         };
         want = Math.min(238.0F, want);
         this.cardWidth = this.followsInWorld() ? want : this.cardW.to(want);
         this.size(this.cardWidth, this.cardHeight());
         this.cardScale = 0.9F + 0.1F * Easing.outBack(this.vis);
         this.recoilX = this.recoilY = this.recoilRot = 0.0F;
         float st = (float)(now - this.lastHitTime) / 1000.0F;
         if (this.hitFx.on() && st < 0.6F) {
            float wob = (float)(Math.exp(-st * 9.0) * Math.sin(st * 34.0));
            this.recoilX = this.hitDir * wob * 1.8F;
            this.recoilY = (float)Math.exp(-st * 16.0) * 0.8F;
            this.recoilRot = this.hitDir * wob * 0.018F;
            this.cardScale = this.cardScale * (1.0F - 0.03F * (float)Math.exp(-st * 18.0));
         }

         this.stepBits(dt);
         this.stepPopups(dt);
         this.frameVisible = true;
         return true;
      } else {
         return false;
      }
   }

   private float gearLabelsHeight() {
      return (this.numbers() ? 7.5F : 0.0F) + (this.armorDiff.on() ? 7.5F : 0.0F);
   }

   private float cardHeight() {
      float labels = this.gearLabelsHeight();

      return switch ((String)this.style.get()) {
         case "target_equipment" -> 42.0F + (this.items.on() ? 20.0F + labels : 0.0F);
         case "target_duel" -> this.items.on() ? 63.0F + labels : 40.0F;
         case "target_compact" -> this.items.on() ? 43.0F + labels : 24.0F;
         default -> this.items.on() ? 66.0F + labels : 40.0F;
      };
   }

   private float mainPanelCenter() {
      return switch ((String)this.style.get()) {
         case "target_equipment" -> this.height - 21.0F;
         case "target_compact" -> 12.0F;
         default -> 20.0F;
      };
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      this.update(editor);
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      if (this.update(editor)) {
         this.drawCard(new GuiCanvas(ctx), false);
      }
   }

   private void drawCard(Canvas c, boolean following) {
      LivingEntity e = this.shown;
      float W = this.cardWidth;
      float H = this.cardHeight();
      c.pushAlpha(Easing.outCubic(this.vis));
      c.push();
      c.translate(W / 2.0F + (following ? 0.0F : this.recoilX), H / 2.0F + (following ? 0.0F : this.recoilY));
      if (!following) {
         c.rotate(this.recoilRot);
      }

      c.scale(this.cardScale, this.cardScale);
      c.translate(-W / 2.0F, -H / 2.0F);
      this.actTileX = -1.0F;
      this.card(c, e, W, H);
      this.badges(c, e, W);
      this.drawBits(c);
      this.drawPopups(c);
      c.pop();
      c.popAlpha();
   }

   public static void beginFollowWorld() {
      TargetHud hud = Wifi.modules() == null ? null : Wifi.modules().get(TargetHud.class);
      followForFrame = null;
      if (hud != null && hud.isEnabled() && hud.followsInWorld() && !mc.options.hudHidden) {
         hud.worldCard.clear();
         if (hud.update(false) && hud.shown != mc.player && hud.shown.getEntityWorld() == mc.world) {
            followForFrame = hud;
            hud.followRenderKey = hud.shown;
         }
      }
   }

   public static void registerFollowState(Entity entity, Object state) {
      TargetHud hud = followForFrame;
      if (hud != null && entity == hud.shown) {
         hud.followRenderKey = state;
      }
   }

   public static void captureFollowPose(Object key, Matrix4fc pose, float width, float height) {
      TargetHud hud = followForFrame;
      if (hud != null && key == hud.followRenderKey) {
         try {
            hud.placeWorldCard(pose.m30(), pose.m31(), pose.m32(), width, height);
         } catch (RuntimeException e) {
            hud.worldCard.clear();
            WifiVisualsClient.LOGGER.error("Target HUD world layout failed", e);
            hud.setEnabled(false, false);
         }
      }
   }

   private void placeWorldCard(float x, float y, float z, float entityWidth, float entityHeight) {
      WorldDraw.beginFrame();
      this.horizontalRight.set(WorldDraw.right()).y = 0.0F;
      if (this.horizontalRight.lengthSquared() > 1.0E-6F) {
         this.horizontalRight.normalize();
      } else {
         this.horizontalRight.set(1.0F, 0.0F, 0.0F);
      }

      float distance = (float)Math.hypot(x, z);
      float towardX = distance > 0.001F ? -x / distance : -WorldDraw.forward().x;
      float towardZ = distance > 0.001F ? -z / distance : -WorldDraw.forward().z;
      float unit = 0.0085F * this.scale.f();
      float pivotX = this.cardWidth * 0.5F;
      float pivotY = this.mainPanelCenter();
      float toward = 0.025F;
      float offsetX = 0.0F;
      float offsetY = 0.0F;
      switch ((String)this.followSide.get()) {
         case "above":
            y += entityHeight + 0.6F;
            pivotY = this.height;
            break;
         case "below":
            unit *= this.belowSize.f();
            y -= 0.065F;
            pivotY = 0.0F;
            toward = entityWidth * 0.24F + 0.1F;
            offsetX = this.belowX.f();
            offsetY = this.belowY.f();
            break;
         case "inside":
            y += entityHeight * 0.5F;
            toward = entityWidth * 0.82F + 0.2F;
            offsetX = this.insideX.f();
            offsetY = this.insideY.f();
            break;
         default:
            boolean left = this.followSide.is("left");
            offsetX = (entityWidth * 0.5F + 0.09F) * (left ? -1.0F : 1.0F) + this.sideX.f();
            offsetY = this.sideY.f();
            y += entityHeight * 0.7F;
            pivotX = left ? this.cardWidth : 0.0F;
      }

      toward = Math.min(toward, distance * 0.68F);
      Window window = mc.getWindow();
      float aspect = (float)window.getFramebufferWidth() / Math.max(1, window.getFramebufferHeight());
      this.worldCard.clear();
      this.worldCard
         .beginPanel(
            x + towardX * toward + this.horizontalRight.x * offsetX,
            y + offsetY,
            z + towardZ * toward + this.horizontalRight.z * offsetX,
            unit,
            pivotX,
            pivotY,
            aspect,
            this.throughWalls.on()
         );
      this.drawCard(this.worldCard, true);
   }

   @Override
   public void renderAfterPost(float tickDelta) {
      if (followForFrame == this) {
         followForFrame = null;
         if (!this.worldCard.isEmpty()) {
            this.worldCard.render();
         }
      }
   }

   public static void finishFollowWorld() {
      if (followForFrame != null) {
         followForFrame.followRenderKey = null;
      }
   }

   private boolean numbers() {
      return this.items.on() && !this.durability.is("bar");
   }

   private void onHit(float amount, float newFrac, long now) {
      this.ghostHold = now + 380L;
      float before = Math.max(newFrac, this.hp.get());
      this.lastHitTime = now;
      this.hitDir = this.random.nextBoolean() ? 1.0F : -1.0F;
      this.flash.snap(1.0F);
      boolean crit = Combat.lastWasCrit() && now - Combat.lastHitTime() < 400L;
      if (this.damageNumbers.on()) {
         this.addDamage(amount, crit);
      }

      if (this.hitFx.on()) {
         this.sparks(crit);
         this.chips(newFrac, before);
      }
   }

   private void card(Canvas c, LivingEntity e, float w, float h) {
      switch ((String)this.style.get()) {
         case "target_equipment":
            float y = h - 42.0F;
            if (this.items.on()) {
               float strip = 108.0F;
               float x = (w - strip) / 2.0F;
               this.panel(c, x, 0.0F, strip, y - 3.0F, 5.0F);
               this.tiles(c, e, 0, 6, 6, x + 5.75F, 1.5F, 16.5F, 0.0F, 14.0F);
            }

            this.panel(c, 0.0F, y, w, 42.0F, 8.0F);
            this.portrait(c, e, 8.0F, y + 8.0F, 26.0F);
            this.targetName(c, 45.0F, w - 9.0F, y + 12.0F, 8.5F);
            this.subLine(c, e, 45.0F, y + 24.5F, w - 91.0F);
            this.healthValue(c, w - 9.0F, y + 25.0F, 8.0F, false);
            this.bar(c, 45.0F, y + 32.0F, w - 54.0F, 4.2F);
            break;
         case "target_duel":
            this.panel(c, 0.0F, 0.0F, w, h, 7.0F);
            float right = w - 39.0F;
            c.rect(w - 34.0F, 5.0F, 28.0F, 28.0F, 7.0F, alpha(this.accent(0.0F), 34));
            this.portrait(c, e, w - 31.0F, 8.0F, 22.0F);
            this.heart(c, 12.0F, 12.0F, 8.0F);
            this.healthValue(c, 51.0F, 12.0F, 12.0F, false);
            this.subLine(c, e, 55.0F, 13.0F, right - 58.0F);
            this.targetName(c, 8.0F, right, 25.0F, 7.3F);
            this.bar(c, 7.0F, 34.0F, w - 14.0F, 3.5F);
            if (this.items.on()) {
               this.gearRow(c, e, w, 43.0F, 15.0F);
            }
            break;
         case "target_compact":
            this.panel(c, 0.0F, 0.0F, w, 24.0F, 10.0F);
            this.portrait(c, e, 5.5F, 4.5F, 15.0F);
            float valueWidth = Ui.width(Fonts.DISPLAY, this.totalText, 7.3F);
            this.targetName(c, 27.0F, w - 13.0F - valueWidth, 9.5F, 7.2F);
            this.healthValue(c, w - 7.0F, 9.5F, 7.3F, false);
            this.bar(c, 27.0F, 16.0F, w - 34.0F, 2.5F);
            if (this.items.on()) {
               this.gearRow(c, e, w, 28.0F, 12.5F);
            }
            break;
         default:
            this.panel(c, 0.0F, 0.0F, w, h, 8.0F);
            this.portrait(c, e, 6.0F, 6.0F, 28.0F);
            float right = w - 7.0F;
            this.targetName(c, 42.0F, right, 12.0F, 7.8F);
            this.heart(c, 46.0F, 23.0F, 7.4F);
            int valueColor = Colors.lerp(Colors.mixWhite(this.accent(0.0F), 0.5F), -34171, this.hurtV);
            float n = c.textMid(Fonts.DISPLAY, this.hpText, 52.0F, 23.0F, 9.5F, valueColor);
            String secondary = this.absText == null ? this.maxText : this.absText;
            c.textMid(Fonts.BOLD, secondary, 54.0F + n, 24.5F, 5.4F, this.absText == null ? -6842473 : -14006);
            float lead = 58.0F + n + Ui.width(Fonts.BOLD, secondary, 5.4F);
            if (right - lead >= 12.0F) {
               this.subLine(c, e, lead, 23.0F, right - lead);
            }

            this.hpX = 52.0F + n / 2.0F;
            this.hpY = 17.0F;
            this.bar(c, 42.0F, 30.5F, w - 49.0F, 4.2F);
            if (this.items.on()) {
               c.rect(7.0F, 40.0F, w - 14.0F, 0.55F, 0.0F, 855638015);
               this.gearRow(c, e, w, 43.0F, 17.0F);
            }
      }
   }

   private void gearRow(Canvas c, LivingEntity e, float w, float y, float tile) {
      float step = Math.min(25.0F, (w - 12.0F - tile) / 5.0F);
      float x = (w - tile - 5.0F * step) / 2.0F;
      this.tiles(c, e, 0, 6, 6, x, y, step, 0.0F, tile);
   }

   private void panel(Canvas c, float x, float y, float w, float h, float r) {
      float op = Theme.glassOpacity();
      float fl = this.flash.get();
      boolean liquid = this.liquidGlass();
      int tint = this.style.is("target_duel") ? Colors.lerp(this.accent(0.0F), -35698, 0.53F) : this.accent(0.0F);
      if (Theme.shadows()) {
         c.shadow(x, y + 2.0F, w, h, r, 9.0F, Colors.withAlpha(0, 0.48F * op));
      }

      int top = liquid ? Colors.lerp(-13487566, tint, 0.35F) : -14737633;
      c.gradV(x, y, w, h, r, Colors.withAlpha(top, (liquid ? 0.72F : 0.93F) * op), Colors.withAlpha(921102, (liquid ? 0.76F : 0.96F) * op));
      c.gradH(x, y, w, h, r, alpha(tint, Math.round((liquid ? 54.0F : 24.0F) * op)), alpha(tint, 0));
      if (c.world() && !this.style.is("target_equipment")) {
         c.gradH(x + r, y + 1.7F, Math.min(32.0F, w * 0.28F), 0.7F, 0.35F, alpha(Colors.mixWhite(tint, 0.36F), Math.round(106.0F * op)), alpha(tint, 0));
      }

      if (fl > 0.01F) {
         c.innerGlow(x, y, w, h, r, 7.0F, alpha(-50354, Math.round(100.0F * fl)));
      }

      c.stroke(x, y, w, h, r, liquid ? 0.9F : 0.55F, Colors.lerp(liquid ? alpha(tint, 182) : alpha(tint, 80), -1191232690, fl));
      c.shine(x, y, w, h, r);
   }

   private void portrait(Canvas c, LivingEntity e, float x, float y, float size) {
      this.headX = x;
      this.headY = y;
      this.headSize = size;
      float active = this.actAnim.get();
      if (active > 0.02F && this.actKind != 4) {
         float pulse = 0.6F + 0.4F * (float)Math.sin(System.currentTimeMillis() / 120.0);
         c.shadow(x - 2.0F, y - 2.0F, size + 4.0F, size + 4.0F, 8.0F, 7.0F, alpha(this.actColor, Math.round(150.0F * active * pulse)));
      }

      this.head(c, e, x, y, size, this.hurtV);
   }

   private void targetName(Canvas c, float left, float right, float cy, float size) {
      float countWidth = this.countersWidth();
      if (countWidth > 0.0F && right - left > countWidth + 37.0F) {
         right -= this.counters(c, right, cy) + 4.0F;
      }

      c.textMid(Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, this.name, size, Math.max(1.0F, right - left)), left, cy, size, -1184275);
   }

   private void healthValue(Canvas c, float right, float cy, float size, boolean showMax) {
      String value = showMax && this.absText == null ? this.hpText + this.maxText : this.totalText;
      float width = Ui.width(Fonts.DISPLAY, value, size);
      c.textMid(
         Fonts.DISPLAY,
         value,
         right - width,
         cy,
         size,
         this.absText != null ? -14006 : Colors.lerp(Colors.mixWhite(this.accent(0.0F), 0.68F), -25177, this.hurtV)
      );
      this.hpX = right - width / 2.0F;
      this.hpY = cy - 4.0F;
   }

   private void subLine(Canvas c, LivingEntity e, float x, float cy, float room) {
      if (this.actAnim.get() > 0.3F) {
         c.textMid(Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, this.actLabel() + "  " + this.actTime(), 5.6F, room), x, cy, 5.6F, this.actColor);
      } else if (this.shieldAnim.get() > 0.3F) {
         String s = this.shieldBroken ? Lang.get("wifi.target.shield_down") + " " + fmt(ShieldTracker.disabledLeft(e)) + "s" : Lang.get("wifi.target.blocking");
         c.textMid(Fonts.BOLD, s, x, cy, 5.6F, this.shieldBroken ? -50354 : -1381654);
      } else {
         float used = 0.0F;
         if (this.diffStr != null && chipWidth(this.diffStr, 5.2F) <= room) {
            used = chip(c, this.diffStr, x + chipWidth(this.diffStr, 5.2F), cy, 5.2F, diffColor(this.diffStr)) + 5.0F;
         }

         if (this.distText != null && room - used > 8.0F) {
            c.textMid(Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, this.distText, 5.4F, room - used), x + used, cy, 5.4F, -6842473);
         }
      }
   }

   private String diffString(LivingEntity e) {
      if (this.hpDiff.on() && mc.player != null && e != mc.player) {
         float d = mc.player.getHealth() + mc.player.getAbsorptionAmount() - e.getHealth() - e.getAbsorptionAmount();
         return Math.abs(d) < 0.05F ? "= HP" : (d > 0.0F ? "+" : "") + fmt(d) + " HP";
      } else {
         return null;
      }
   }

   private static int diffColor(String t) {
      return t.startsWith("+") ? -10755189 : (t.startsWith("-") ? -44176 : -6842473);
   }

   private static float chipWidth(String t, float size) {
      return Ui.width(Fonts.BOLD, t, size) + 8.0F;
   }

   private static float chip(Canvas c, String t, float right, float cy, float size, int color) {
      float w = chipWidth(t, size);
      float h = size + 4.8F;
      float x = right - w;
      c.rect(x, cy - h / 2.0F, w, h, h / 2.0F, alpha(color, 34));
      c.stroke(x, cy - h / 2.0F, w, h, h / 2.0F, 0.6F, alpha(color, 96));
      c.textMid(Fonts.BOLD, t, x + 4.0F, cy, size, color);
      return w;
   }

   private void head(Canvas c, LivingEntity e, float x, float y, float size, float hurtV) {
      float r = 5.5F;
      float pad = 2.6F;
      float fr = r + pad;
      long now = System.currentTimeMillis();
      float st = (float)(now - this.lastHitTime) / 1000.0F;
      float sq = this.hitFx.on() && st < 0.6F ? (float)(Math.exp(-st * 11.0) * Math.cos(st * 32.0)) : 0.0F;
      if (Theme.shadows()) {
         c.shadow(x - pad, y - pad + 1.0F, size + pad * 2.0F, size + pad * 2.0F, fr, 6.0F, 1879048192);
      }

      c.push();
      c.translate(x + size / 2.0F, y + size / 2.0F);
      c.scale((1.0F + 0.09F * sq) * (1.0F - 0.05F * hurtV), (1.0F - 0.09F * sq) * (1.0F - 0.05F * hurtV));
      c.translate(-size / 2.0F, -size / 2.0F);
      c.rect(-pad, -pad, size + pad * 2.0F, size + pad * 2.0F, fr, -15527149);
      if (Gui.hasHead(e)) {
         c.playerHead(e, 0.0F, 0.0F, size, Colors.lerp(-1, -42406, hurtV * 0.55F));
      } else {
         c.gradV(0.0F, 0.0F, size, size, r, -14211289, -15198184);
         boolean drawn = this.model3d.on() && c.entityModel(e, 0.0F, 0.0F, size);
         if (!drawn) {
            String letter = e.getName().getString();
            letter = letter.isEmpty() ? "?" : letter.substring(0, 1).toUpperCase(Locale.ROOT);
            c.textCenter(Fonts.DISPLAY, letter, size / 2.0F, size / 2.0F, size * 0.5F, Theme.accent(0.0F));
         }
      }

      c.stroke(-pad, -pad, size + pad * 2.0F, size + pad * 2.0F, fr, pad + 0.15F, -15527149);
      if (hurtV > 0.01F) {
         c.rect(0.0F, 0.0F, size, size, r, alpha(16722496, Math.round(80.0F * hurtV)));
      }

      if (this.hitFx.on() && st < 0.16F) {
         c.rect(0.0F, 0.0F, size, size, r, alpha(16777215, Math.round(140.0F * (1.0F - st / 0.16F))));
      }

      c.stroke(
         -pad, -pad, size + pad * 2.0F, size + pad * 2.0F, fr, 0.9F, alpha(Colors.lerp(this.accent(0.0F), -50354, hurtV), Math.round(170.0F + 85.0F * hurtV))
      );
      c.pop();
      if (this.hitFx.on() && st < 0.45F) {
         float k = st / 0.45F;
         float grow = 7.0F * Easing.outCubic(k);
         c.stroke(
            x - pad - grow,
            y - pad - grow,
            size + (pad + grow) * 2.0F,
            size + (pad + grow) * 2.0F,
            fr + grow,
            1.2F,
            alpha(-50354, Math.round(200.0F * (1.0F - k)))
         );
      }
   }

   private void heart(Canvas c, float cx, float cy, float size) {
      long now = System.currentTimeMillis();
      float st = (float)(now - this.lastHitTime) / 1000.0F;
      float beat = st < 0.5F ? (float)(Math.exp(-st * 9.0) * Math.cos(st * 18.0)) : 0.0F;
      if (this.hp.get() < 0.25F) {
         beat += 0.12F * (float)Math.pow(Math.max(0.0, Math.sin(now / 1000.0 * 6.0)), 8.0);
      }

      float s = size * (1.0F + 0.3F * beat);
      int col = this.absorb.get() > 0.005F ? -14006 : -50347;
      c.circleGlow(cx, cy, s * 0.3F, 3.0F, alpha(col, 70));
      c.icon("heart_fill", cx - s / 2.0F, cy - s / 2.0F, s, col);
   }

   private void bar(Canvas c, float x, float y, float w, float h) {
      this.barX = x;
      this.barY = y;
      this.barW = w;
      this.barH = h;
      float r = Math.min(h / 2.0F, 4.0F);
      c.rect(x, y, w, h, r, 2013265920);
      c.stroke(x, y, w, h, r, 0.5F, 285212671);
      float f = Math.max(0.0F, Math.min(1.0F, this.hp.get()));
      float hpW = w * f;
      int c1;
      int c2;
      if (this.barColor.is("health")) {
         c1 = Colors.hsv(f * 0.33F, 0.8F, 1.0F, 255);
         c2 = Colors.hsv(Math.min(0.4F, f * 0.33F + 0.06F), 0.75F, 1.0F, 255);
      } else {
         c1 = this.accent(0.0F);
         c2 = this.accent(0.4F);
      }

      if (f < 0.25F) {
         float low = 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() / 140.0);
         c1 = Colors.lerp(c1, -50354, 0.45F * low);
         c2 = Colors.lerp(c2, -50354, 0.45F * low);
      }

      if (hpW > 0.4F) {
         float fw = Math.max(hpW, r * 2.0F);
         if (Theme.shadows()) {
            c.shadow(x, y, fw, h, r, 4.0F, alpha(c1, 100));
         }

         c.gradH(x, y, fw, h, r, c1, c2);
         c.rect(x + 1.0F, y + h * 0.1F, Math.max(0.0F, fw - 2.0F), h * 0.4F, Math.min(r, h * 0.2F), 822083583);
         float step = w * 2.0F / this.max;
         if (step >= 5.0F) {
            for (float nx = x + step; nx < x + fw - 1.0F; nx += step) {
               c.rect(nx - 0.3F, y, 0.6F, h, 0.0F, 1006632960);
            }
         }

         float st = (float)(System.currentTimeMillis() - this.lastHitTime) / 1000.0F;
         if (this.hitFx.on() && st < 0.35F) {
            c.circleGlow(x + hpW, y + h / 2.0F, h * 0.6F, 4.0F, alpha(16777215, Math.round(190.0F * (1.0F - st / 0.35F))));
         }
      }

      float ab = Math.min(1.0F, this.absorb.get());
      if (ab > 0.005F) {
         if (h >= 7.0F) {
            c.gradH(x + 1.0F, y + h - 2.6F, Math.max((w - 2.0F) * ab, 2.2F), 2.2F, 1.1F, -251669174, -251677952);
         } else {
            c.gradH(x, y - 2.4F, Math.max(w * ab, 1.4F), 1.4F, 0.7F, -251669174, -251677952);
         }
      }
   }

   private float countersWidth() {
      if (!this.eating.on()) {
         return 0.0F;
      }

      float w = 0.0F;
      if (this.gapples > 0) {
         w += counterW(this.gapples);
      }

      if (this.godApples > 0) {
         w += (w > 0.0F ? 3.0F : 0.0F) + counterW(this.godApples);
      }

      return w;
   }

   private static float counterW(int n) {
      return 12.5F + Ui.width(Fonts.BOLD, "x" + n, 5.2F) + 4.0F;
   }

   private float counters(Canvas c, float right, float cy) {
      float w = this.countersWidth();
      if (w <= 0.0F) {
         return 0.0F;
      }

      float x = right - w;
      float k = (float)(System.currentTimeMillis() - this.appleAt) / 1000.0F;
      float pop = k < 0.6F ? 0.35F * (float)Math.exp(-k * 8.0) : 0.0F;
      c.push();
      c.translate(x + w / 2.0F, cy);
      c.scale(1.0F + pop);
      c.translate(-(x + w / 2.0F), -cy);
      if (this.gapples > 0) {
         x = this.counter(c, x, cy, Items.field_8463, this.gapples, -14006) + 3.0F;
      }

      if (this.godApples > 0) {
         this.counter(c, x, cy, Items.field_8367, this.godApples, -42272);
      }

      c.pop();
      return w;
   }

   private void tiles(Canvas c, LivingEntity e, int from, int count, int cols, float left, float top, float stepX, float stepY, float tile) {
      boolean exact = this.durability.is("exact");
      boolean nums = this.numbers();
      boolean diffs = this.armorDiff.on() && mc.player != null && e != mc.player;
      long now = System.currentTimeMillis();
      float actA = Math.min(1.0F, this.actAnim.get());
      float tagX = -1.0F;
      float tagY = 0.0F;

      for (int i = 0; i < count; i++) {
         EquipmentSlot slot = SLOTS[from + i];
         float x = left + i % cols * stepX;
         float y = top + i / cols * stepY;
         ItemStack st = e.getEquippedStack(slot);
         boolean empty = st == null || st.isEmpty();
         float d = !empty && st.isDamageable() && st.getMaxDamage() > 0 ? 1.0F - (float)st.getDamage() / st.getMaxDamage() : -1.0F;
         boolean act = actA > 0.02F && slot == this.actSlot;
         boolean slim = this.style.is("target_equipment") || this.style.is("target_compact");
         if (!slim || act) {
            c.rect(x, y, tile, tile, 4.5F, empty ? 150994943 : 301989887);
         }

         if (act) {
            float pulse = 0.75F + 0.25F * (float)Math.sin(now / 160.0);
            if (Theme.shadows()) {
               c.shadow(x, y, tile, tile, 4.5F, 5.0F, alpha(this.actColor, Math.round(140.0F * actA * pulse)));
            }

            float fh = tile * this.actProgress;
            if (fh > 0.6F) {
               c.gradV(
                  x,
                  y + tile - fh,
                  tile,
                  fh,
                  Math.min(4.5F, fh / 2.0F),
                  alpha(this.actColor, Math.round(75.0F * actA)),
                  alpha(this.actColor, Math.round(30.0F * actA))
               );
            }

            if (fh > 1.2F && fh < tile - 1.2F) {
               c.rect(x + 1.5F, y + tile - fh - 0.4F, tile - 3.0F, 0.8F, 0.4F, alpha(Colors.mixWhite(this.actColor, 0.3F), Math.round(220.0F * actA)));
            }

            c.stroke(x, y, tile, tile, 4.5F, 0.9F, alpha(this.actColor, Math.round(230.0F * actA)));
            tagX = x + tile / 2.0F;
            tagY = y - 0.5F;
            this.actTileX = x + tile / 2.0F;
            this.actTileY = y + tile / 2.0F;
         } else if (!slim) {
            c.stroke(x, y, tile, tile, 4.5F, 0.6F, empty ? 184549375 : 452984831);
         }

         if (empty) {
            c.circle(x + tile / 2.0F, y + tile / 2.0F, 1.0F, 486539263);
         } else {
            c.push();
            c.translate(x + tile / 2.0F, y + tile / 2.0F + (d >= 0.0F ? -0.8F : 0.0F));
            if (act) {
               this.animateItem(c, actA, now);
            }

            c.scale((tile - 2.0F) / 16.0F, (tile - 2.0F) / 16.0F);
            c.item(st, -8.0F, -8.0F);
            if (st.getCount() > 1) {
               c.stackOverlay(st, -8.0F, -8.0F);
            }

            c.pop();
            if (d >= 0.0F) {
               float bw = tile - 5.0F;
               float bx = x + 2.5F;
               float by = y + tile - 2.6F;
               c.rect(bx, by, bw, 1.6F, 0.8F, -1073741824);
               c.rect(bx, by, Math.max(1.6F, bw * d), 1.6F, 0.8F, durColor(d));
               if (d < 0.15F && !act) {
                  float pulse = 0.5F + 0.5F * (float)Math.sin(now / 150.0);
                  c.stroke(x, y, tile, tile, 4.5F, 0.9F, alpha(-44176, Math.round(170.0F * pulse)));
               }
            }
         }

         float ty = y + tile + 4.6F;
         if (nums) {
            if (d >= 0.0F) {
               String t = exact ? String.valueOf(st.getMaxDamage() - st.getDamage()) : Math.round(d * 100.0F) + "%";
               c.textCenter(Fonts.BOLD, t, x + tile / 2.0F, ty, 5.6F, Colors.mixWhite(durColor(d), 0.15F));
            }

            ty += 7.5F;
         }

         if (diffs && slot != EquipmentSlot.field_6173 && slot != EquipmentSlot.field_6171) {
            String t = armorDiff(mc.player.getEquippedStack(slot), st, exact);
            if (t != null) {
               int col = t.startsWith("+") ? -10755189 : (t.startsWith("-") ? -44176 : -6842473);
               c.textCenter(Fonts.BOLD, t, x + tile / 2.0F, ty, 5.2F, col);
            }
         }
      }

      if (tagX >= 0.0F) {
         this.actTag(c, tagX, tagY, actA);
      }
   }

   private void animateItem(Canvas c, float a, long now) {
      double t = now / 1000.0;
      switch (this.actKind) {
         case 1:
            float bite = (float)Math.sin(t * 15.0);
            c.translate(0.0F, 0.9F * bite * a);
            c.rotate(0.14F * (float)Math.sin(t * 7.5) * a);
            c.scale(1.0F + 0.08F * bite * a, 1.0F - 0.08F * bite * a);
            break;
         case 2:
            c.rotate((-0.5F + 0.06F * (float)Math.sin(t * 9.0)) * a);
            c.translate(0.0F, 0.5F * (float)Math.sin(t * 9.0) * a);
            break;
         case 3:
         default:
            c.translate(0.0F, 0.6F * (float)Math.sin(t * 10.0) * a);
            break;
         case 4:
            double ph = t * 2.6 % 1.0;
            float ang = ph < 0.65 ? 0.15F - 0.9F * (float)Math.sin(ph / 0.65 * Math.PI / 2.0) : -0.75F + 0.9F * (float)Math.pow((ph - 0.65) / 0.35, 2.0);
            c.translate(-5.5F, 5.5F);
            c.rotate(ang * a);
            c.translate(5.5F, -5.5F);
      }
   }

   private void actTag(Canvas c, float cx, float cy, float a) {
      String t = this.actTime();
      boolean block = this.actKind == 4 && !this.actIcon.isEmpty();
      float tw = Ui.width(Fonts.BOLD, t, 4.6F);
      float w = tw + 6.0F + (block ? 7.5F : 0.0F);
      float h = 7.5F;
      float x = cx - w / 2.0F;
      float y = cy - h / 2.0F;
      c.pushAlpha(a);
      c.rect(x, y, w, h, h / 2.0F, -266988010);
      c.stroke(x, y, w, h, h / 2.0F, 0.6F, alpha(this.actColor, 170));
      float tx = x + 3.0F;
      if (block) {
         drawStack(c, this.actIcon, x + 2.2F, cy - 3.0F, 0.375F);
         tx += 7.5F;
      }

      c.textMid(Fonts.BOLD, t, tx, cy, 4.6F, this.actColor);
      c.popAlpha();
   }

   private float counter(Canvas c, float x, float cy, Item item, int n, int color) {
      String t = "x" + n;
      float w = counterW(n);
      float h = 11.0F;
      c.rect(x, cy - h / 2.0F, w, h, h / 2.0F, alpha(color, 34));
      c.stroke(x, cy - h / 2.0F, w, h, h / 2.0F, 0.6F, alpha(color, 90));
      drawItem(c, item, x + 2.0F, cy - 4.5F, 0.5625F);
      c.textMid(Fonts.BOLD, t, x + 12.5F, cy, 5.2F, color);
      return x + w;
   }

   private static void drawStack(Canvas c, ItemStack stack, float x, float y, float scale) {
      c.push();
      c.translate(x, y);
      c.scale(scale, scale);
      c.item(stack, 0.0F, 0.0F);
      c.pop();
   }

   private static String armorDiff(ItemStack mine, ItemStack theirs, boolean exact) {
      float a = durValue(mine, exact);
      float b = durValue(theirs, exact);
      if (a < 0.0F && b < 0.0F) {
         return null;
      }

      int v = Math.round(Math.max(0.0F, a) - Math.max(0.0F, b));
      return v == 0 ? "=" : (v > 0 ? "+" : "") + v;
   }

   private static float durValue(ItemStack st, boolean exact) {
      if (st != null && !st.isEmpty() && st.isDamageable() && st.getMaxDamage() > 0) {
         float left = st.getMaxDamage() - st.getDamage();
         return exact ? left : left * 100.0F / st.getMaxDamage();
      } else {
         return -1.0F;
      }
   }

   private static int durColor(float d) {
      if (d > 0.6F) {
         return Colors.lerp(-340971, -11870592, (d - 0.6F) / 0.4F);
      } else {
         return d > 0.25F ? Colors.lerp(-429290, -340971, (d - 0.25F) / 0.35F) : Colors.lerp(-1096636, -429290, d / 0.25F);
      }
   }

   private static void drawItem(Canvas c, Item item, float x, float y, float scale) {
      c.push();
      c.translate(x, y);
      c.scale(scale, scale);
      c.item(new ItemStack(item), 0.0F, 0.0F);
      c.pop();
   }

   private void badges(Canvas c, LivingEntity e, float W) {
      float actA = this.actAnim.get();
      float shA = this.shieldAnim.get();
      if (actA > 0.02F) {
         float a = Math.min(1.0F, actA);
         long now = System.currentTimeMillis();
         c.pushAlpha(a);
         c.push();
         c.translate(this.headX + this.headSize - 0.5F, this.headY + this.headSize - 0.5F);
         c.scale(0.7F + 0.3F * Easing.outBack(a));
         c.circleGlow(0.0F, 0.0F, 6.8F, 3.0F, alpha(this.actColor, 90));
         c.circle(0.0F, 0.0F, 7.0F, -233630957);
         c.ring(0.0F, 0.0F, 6.2F, 1.4F, 822083583);
         c.arc(0.0F, 0.0F, 6.2F, 1.4F, -0.25F, Math.max(0.002F, this.actProgress), this.actColor);
         c.push();
         if (this.actKind == 4) {
            c.rotate(0.3F * (float)Math.sin(now / 1000.0 * 16.0));
         } else {
            c.translate(0.0F, 0.6F * (float)Math.sin(now / 1000.0 * 15.0));
         }

         if (!this.actIcon.isEmpty()) {
            drawStack(c, this.actIcon, -4.0F, -4.0F, 0.5F);
         } else {
            c.icon("cube_outline", -3.5F, -3.5F, 7.0F, this.actColor);
         }

         c.pop();
         c.pop();
         c.popAlpha();
         if (!this.style.is("ring")) {
            this.pill(
               c, 0.0F, -16.0F + (1.0F - Easing.outCubic(a)) * 4.0F, actA, this.actColor, this.actIcon, this.actLabel(), this.actTime(), this.actProgress
            );
         }
      }

      if (shA > 0.02F) {
         int sc = this.shieldBroken ? -50354 : -1381654;
         c.pushAlpha(Math.min(1.0F, shA));
         c.circle(this.headX + 1.0F, this.headY + 1.0F, 5.5F, this.shieldBroken ? -267121905 : sc);
         if (this.shieldBroken) {
            c.arc(this.headX + 1.0F, this.headY + 1.0F, 4.9F, 1.2F, -0.25F, ShieldTracker.disabledFraction(e), sc);
         }

         c.icon("shield", this.headX + 1.0F - 3.3F, this.headY + 1.0F - 3.3F, 6.6F, -1);
         c.popAlpha();
         if (!this.style.is("ring")) {
            String title = Lang.get(this.shieldBroken ? "wifi.target.shield_down" : "wifi.target.blocking");
            String time = this.shieldBroken ? fmt(ShieldTracker.disabledLeft(e)) + "s" : "";
            float lift = actA > 0.02F ? 14.0F * Math.min(1.0F, actA) : 0.0F;
            this.pill(
               c,
               0.0F,
               -16.0F - lift + (1.0F - Easing.outCubic(Math.min(1.0F, shA))) * 4.0F,
               shA,
               sc,
               ItemStack.EMPTY,
               title,
               time,
               this.shieldBroken ? ShieldTracker.disabledFraction(e) : -1.0F
            );
         }
      }

      this.drawCombo(c, W);
   }

   private void pill(Canvas c, float x, float y, float a, int color, ItemStack icon, String title, String time, float progress) {
      boolean hasIcon = icon != null && !icon.isEmpty();
      float lead = hasIcon ? 14.0F : 11.5F;
      float tw = Ui.width(Fonts.BOLD, title, 5.6F);
      float extra = time.isEmpty() ? 0.0F : 31.0F + Ui.width(Fonts.BOLD, time, 5.2F);
      float w = lead + tw + extra + 7.0F;
      float h = 12.0F;
      c.pushAlpha(Math.min(1.0F, a));
      if (Theme.shadows()) {
         c.shadow(x, y + 1.0F, w, h, h / 2.0F, 6.0F, 1426063360);
      }

      c.rect(x, y, w, h, h / 2.0F, -266988010);
      c.stroke(x, y, w, h, h / 2.0F, 0.7F, alpha(color, 130));
      if (hasIcon) {
         drawStack(c, icon, x + 3.0F, y + h / 2.0F - 4.25F, 0.53125F);
      } else {
         c.circleGlow(x + 6.5F, y + h / 2.0F, 1.9F, 2.5F, alpha(color, 140));
         c.circle(x + 6.5F, y + h / 2.0F, 1.9F, color);
      }

      c.textMid(Fonts.BOLD, title, x + lead, y + h / 2.0F, 5.6F, color);
      if (!time.isEmpty()) {
         float bx = x + lead + tw + 5.0F;
         float by = y + h / 2.0F - 0.8F;
         c.rect(bx, by, 22.0F, 1.6F, 0.8F, 1090519039);
         if (progress >= 0.0F) {
            c.rect(bx, by, Math.max(1.6F, 22.0F * progress), 1.6F, 0.8F, color);
         }

         c.textMid(Fonts.BOLD, time, bx + 26.0F, y + h / 2.0F, 5.2F, -6842473);
      }

      c.popAlpha();
   }

   private void updateActivity(LivingEntity e, long now) {
      int kind = 0;
      if (this.eating.on() && e.isUsingItem()) {
         ItemStack st = e.getActiveItem();
         int use = st.isEmpty() ? 0 : st.getMaxUseTime(e);
         if (use > 0 && use <= 200) {
            boolean drink = st.isOf(Items.field_8574) || st.isOf(Items.field_8103) || st.isOf(Items.field_20417);
            boolean food = st.contains(DataComponentTypes.field_50075);
            kind = drink ? 2 : (food ? 1 : 3);
            EatTracker.Eater ea = EatTracker.of(e.getId());
            if (ea != null && ea.using && ea.useItem == st.getItem()) {
               this.actStart = ea.useStart;
            } else if (!this.actUsing || st.getItem() != this.actItem) {
               this.actStart = now;
            }

            this.actUsing = true;
            this.actItem = st.getItem();
            float ms = use * 50.0F;
            this.actProgress = Math.max(0.0F, Math.min(1.0F, (float)(now - this.actStart) / ms));
            this.actLeft = Math.max(0.0F, (ms - (float)(now - this.actStart)) / 1000.0F);
            this.actIcon = st;
            this.actSlot = e.getActiveHand() == Hand.field_5810 ? EquipmentSlot.field_6171 : EquipmentSlot.field_6173;
            this.actColor = st.isOf(Items.field_8367)
               ? -42272
               : (st.isOf(Items.field_8463) ? -14006 : (drink ? -986896 : (food ? -19372 : Theme.accent(0.0F))));
         }
      }

      if (kind == 0) {
         this.actUsing = false;
      }

      if (kind == 0 && this.mining.on() && mc.world != null) {
         BreakTracker.Info b = BreakTracker.of(e.getId());
         if (b != null) {
            kind = 4;
            this.actProgress = b.progress(now);
            this.actLeft = b.secondsLeft(now);
            BlockState bs = mc.world.getBlockState(b.pos());
            this.actIcon = new ItemStack(bs.getBlock());
            this.actSlot = EquipmentSlot.field_6173;
            this.actColor = -855310;
         }
      }

      if (kind != 0) {
         this.actKind = kind;
      }

      this.actAnim.to(kind != 0 ? 1.0F : 0.0F);
      if (kind == 4) {
         double ph = now / 1000.0 * 2.6 % 1.0;
         if (ph < this.swingPh) {
            for (int i = 0; i < 4; i++) {
               this.crumb(kind);
            }
         }

         this.swingPh = ph;
      } else if ((kind == 1 || kind == 2) && now >= this.crumbAt) {
         this.crumbAt = now + (kind == 2 ? 150 : 110);
         this.crumb(kind);
      }
   }

   private String actLabel() {
      if (this.actKind == 1 && this.actIcon.isOf(Items.field_8367)) {
         return Lang.get("wifi.target.eating_god");
      }

      if (this.actKind == 1 && this.actIcon.isOf(Items.field_8463)) {
         return Lang.get("wifi.target.eating_gapple");
      }

      return Lang.get(switch (this.actKind) {
         case 2 -> "wifi.target.drinking";
         case 3 -> "wifi.target.using";
         case 4 -> "wifi.target.mining";
         default -> "wifi.target.eating";
      });
   }

   private String actTime() {
      return this.actLeft >= 0.0F ? fmt(this.actLeft) + "s" : Math.round(this.actProgress * 100.0F) + "%";
   }

   private void crumb(int kind) {
      boolean tile = this.items.on() && this.actTileX >= 0.0F;
      float cx = tile ? this.actTileX : this.headX + this.headSize / 2.0F;
      float cy = tile ? this.actTileY : this.headY + this.headSize * 0.75F;
      TargetHud.Bit b = new TargetHud.Bit();
      switch (kind) {
         case 2:
            b.x = cx + (this.random.nextFloat() - 0.5F) * 6.0F;
            b.y = cy - 3.0F;
            b.vx = (this.random.nextFloat() - 0.5F) * 6.0F;
            b.vy = -22.0F - this.random.nextFloat() * 12.0F;
            b.size = 0.5F + this.random.nextFloat() * 0.5F;
            b.color = Colors.mixWhite(this.actColor, 0.4F);
            break;
         case 4:
            b.chip = true;
            b.x = cx + 4.0F;
            b.y = cy - 4.0F;
            b.vx = 8.0F + this.random.nextFloat() * 16.0F;
            b.vy = -14.0F - this.random.nextFloat() * 16.0F;
            b.color = this.random.nextBoolean() ? -4737097 : Colors.mixWhite(-855310, 0.3F);
            b.w = b.h = 0.8F + this.random.nextFloat() * 0.8F;
            break;
         default:
            b.chip = true;
            b.x = cx + (this.random.nextFloat() - 0.5F) * 8.0F;
            b.y = cy + 2.0F;
            b.vx = (this.random.nextFloat() - 0.5F) * 14.0F;
            b.vy = -5.0F - this.random.nextFloat() * 8.0F;
            b.color = Colors.mixWhite(this.actColor, this.random.nextFloat() * 0.35F);
            b.w = b.h = 0.9F + this.random.nextFloat() * 0.8F;
      }

      b.spin = (this.random.nextFloat() - 0.5F) * 10.0F;
      b.max = b.life = 0.45F + this.random.nextFloat() * 0.25F;
      this.bits.add(b);

      while (this.bits.size() > 80) {
         this.bits.remove(0);
      }
   }

   private static int tier(int count) {
      return count >= 10 ? 3 : (count >= 5 ? 2 : 1);
   }

   private int comboColor(int count, float off) {
      return switch (tier(count)) {
         case 2 -> Colors.lerp(-14006, -26052, off);
         case 3 -> Colors.lerp(-45715, -26052, off);
         default -> Theme.accent(off);
      };
   }

   private void drawCombo(Canvas c, float W) {
      float a = this.comboAnim.get();
      int count = this.shownCombo;
      if (!(a < 0.02F) && count >= 2) {
         float rad = 8.0F;
         float cx = W - 2.0F;
         float cy = 0.0F;
         float pop = this.comboPop.get();
         float left = 1.0F - Math.min(1.0F, (float)(System.currentTimeMillis() - Combat.lastHitTime()) / 3000.0F);
         int c0 = this.comboColor(count, 0.0F);
         int c1 = this.comboColor(count, 0.6F);
         c.pushAlpha(Math.min(1.0F, a));
         c.push();
         c.translate(cx, cy);
         c.scale((0.6F + 0.4F * Easing.outBack(Math.min(1.0F, a))) * (1.0F + 0.32F * pop));
         c.circleGlow(0.0F, 0.0F, rad, 5.0F + 4.0F * pop, alpha(c0, Math.round(110.0F + 110.0F * pop)));
         c.circle(0.0F, 0.0F, rad, -233630957);
         c.ring(0.0F, 0.0F, rad - 1.3F, 1.5F, 654311423);
         c.arc(0.0F, 0.0F, rad - 1.3F, 1.5F, -0.25F, Math.max(0.002F, left), c0);
         String n = String.valueOf(count);
         c.textCenter(Fonts.DISPLAY, n, 0.0F, 0.2F, count >= 10 ? 5.6F : 6.6F, Colors.mixWhite(c1, 0.35F + 0.65F * pop));
         c.pop();
         c.popAlpha();
      }
   }

   private void comboBurst(int count) {
      float cx = this.cardW.get() - 2.0F;
      int c = this.comboColor(count, 0.0F);

      for (int i = 0; i < 12; i++) {
         TargetHud.Bit b = new TargetHud.Bit();
         double ang = i / 12.0 * Math.PI * 2.0 + this.random.nextFloat() * 0.3;
         float sp = 30.0F + this.random.nextFloat() * 30.0F;
         b.x = cx;
         b.y = 0.0F;
         b.vx = (float)Math.cos(ang) * sp;
         b.vy = (float)Math.sin(ang) * sp;
         b.max = b.life = 0.4F + this.random.nextFloat() * 0.3F;
         b.size = 0.6F + this.random.nextFloat() * 0.8F;
         b.color = this.random.nextBoolean() ? c : this.comboColor(count, 0.6F);
         this.bits.add(b);
      }

      while (this.bits.size() > 80) {
         this.bits.remove(0);
      }
   }

   private void sparks(boolean crit) {
      int n = crit ? 10 : 6;

      for (int i = 0; i < n; i++) {
         TargetHud.Bit b = new TargetHud.Bit();
         double a = this.random.nextDouble() * Math.PI * 2.0;
         float sp = 22.0F + this.random.nextFloat() * 32.0F;
         b.x = this.headX + this.headSize / 2.0F;
         b.y = this.headY + this.headSize / 2.0F;
         b.vx = (float)Math.cos(a) * sp;
         b.vy = (float)Math.sin(a) * sp - 14.0F;
         b.max = b.life = 0.35F + this.random.nextFloat() * 0.35F;
         b.size = 0.5F + this.random.nextFloat() * 0.8F;
         b.color = crit && this.random.nextFloat() < 0.6F ? -14006 : (this.random.nextFloat() < 0.5F ? -45730 : Theme.accent(this.random.nextFloat()));
         this.bits.add(b);
      }

      while (this.bits.size() > 80) {
         this.bits.remove(0);
      }
   }

   private void chips(float from, float to) {
      if (!(this.barW <= 0.0F) && !(to <= from + 0.002F) && !this.style.is("ring")) {
         float x0 = this.barX + this.barW * from;
         float x1 = this.barX + this.barW * to;
         int n = Math.max(2, Math.min(6, Math.round((x1 - x0) / 3.0F)));
         int c1 = this.barColor.is("health") ? Colors.hsv(to * 0.33F, 0.8F, 1.0F, 255) : Theme.accent(0.0F);

         for (int i = 0; i < n; i++) {
            TargetHud.Bit b = new TargetHud.Bit();
            b.chip = true;
            b.x = x0 + (x1 - x0) * (i + 0.5F) / n;
            b.y = this.barY + this.barH / 2.0F;
            b.w = Math.max(1.2F, (x1 - x0) / n * (0.6F + this.random.nextFloat() * 0.4F));
            b.h = this.barH * (0.6F + this.random.nextFloat() * 0.4F);
            b.vx = (this.random.nextFloat() - 0.3F) * 26.0F;
            b.vy = -16.0F - this.random.nextFloat() * 22.0F;
            b.spin = (this.random.nextFloat() - 0.5F) * 12.0F;
            b.max = b.life = 0.45F + this.random.nextFloat() * 0.3F;
            b.color = this.random.nextFloat() < 0.35F ? -1 : Colors.lerp(c1, -50354, this.random.nextFloat() * 0.5F);
            this.bits.add(b);
         }

         while (this.bits.size() > 80) {
            this.bits.remove(0);
         }
      }
   }

   private void stepBits(float dt) {
      Iterator<TargetHud.Bit> it = this.bits.iterator();

      while (it.hasNext()) {
         TargetHud.Bit b = (TargetHud.Bit)it.next();
         b.life -= dt;
         if (b.life <= 0.0F) {
            it.remove();
         } else {
            b.vy = b.vy + (b.chip ? 120 : 55) * dt;
            b.vx = b.vx * (float)Math.pow(0.35, dt);
            b.x = b.x + b.vx * dt;
            b.y = b.y + b.vy * dt;
            b.rot = b.rot + b.spin * dt;
         }
      }
   }

   private void drawBits(Canvas c) {
      for (TargetHud.Bit b : this.bits) {
         float a = b.life / b.max;
         if (b.chip) {
            c.push();
            c.translate(b.x, b.y);
            c.rotate(b.rot);
            c.rect(-b.w / 2.0F, -b.h / 2.0F, b.w, b.h, Math.min(b.w, b.h) * 0.3F, alpha(b.color, Math.round(255.0F * Math.min(1.0F, a * 1.6F))));
            c.pop();
         } else {
            c.circleGlow(b.x, b.y, b.size, 2.0F, alpha(b.color, Math.round(140.0F * a)));
            c.circle(b.x, b.y, b.size * 0.75F, alpha(Colors.mixWhite(b.color, 0.4F), Math.round(255.0F * a)));
         }
      }
   }

   private void addDamage(float amount, boolean crit) {
      TargetHud.Popup p = new TargetHud.Popup();
      p.text = "-" + fmt(amount);
      p.color = crit ? -14006 : -38280;
      p.damage = true;
      p.crit = crit;
      p.max = p.life = crit ? 1.0F : 0.85F;
      p.x = this.hpX + (this.random.nextFloat() - 0.5F) * 6.0F;
      p.y = this.hpY;
      p.vx = 5.0F + this.random.nextFloat() * 7.0F;
      this.popups.add(p);

      while (this.popups.size() > 10) {
         this.popups.remove(0);
      }
   }

   private void stepPopups(float dt) {
      Iterator<TargetHud.Popup> it = this.popups.iterator();

      while (it.hasNext()) {
         TargetHud.Popup p = (TargetHud.Popup)it.next();
         p.life -= dt;
         if (p.life <= 0.0F) {
            it.remove();
         }
      }
   }

   private void drawPopups(Canvas c) {
      for (TargetHud.Popup p : this.popups) {
         float t = 1.0F - p.life / p.max;
         if (p.damage) {
            float s = (p.crit ? 6.6F : 5.6F) * (0.6F + 0.4F * Easing.outBack(Math.min(1.0F, t * 4.0F)));
            float x = p.x + p.vx * Easing.outCubic(t);
            float y = p.y - Easing.outCubic(t) * 11.0F;
            float al = t > 0.6F ? 1.0F - (t - 0.6F) / 0.4F : 1.0F;
            float w = Ui.width(Fonts.BOLD, p.text, s);
            c.pushAlpha(al);
            if (p.crit) {
               float bs = s * 1.5F;
               c.push();
               c.translate(x - w / 2.0F - bs * 0.55F - 1.0F, y);
               c.rotate(0.35F * (1.0F - Easing.outCubic(Math.min(1.0F, t * 3.0F))));
               c.scale(0.5F + 0.5F * Easing.outBack(Math.min(1.0F, t * 4.0F)));
               c.circleGlow(0.0F, 0.0F, bs * 0.3F, 3.0F, alpha(-14006, 140));

               for (int k = 0; k < 5; k++) {
                  float ks = bs * (1.0F - k * 0.2F);
                  c.icon("star", -ks / 2.0F, -ks / 2.0F, ks, -14006);
               }

               c.circle(0.0F, 0.0F, bs * 0.12F, -14006);
               c.pop();
            }

            c.textShadow(Fonts.BOLD, p.text, x - w / 2.0F, y + Fonts.BOLD.cap() * s * 0.5F, s, p.color);
            c.popAlpha();
         } else {
            float rise = Easing.outCubic(t) * 12.0F;
            float al = t < 0.15F ? t / 0.15F : (t > 0.7F ? 1.0F - (t - 0.7F) / 0.3F : 1.0F);
            float s = 5.8F * (0.9F + 0.2F * Easing.outBack(Math.min(1.0F, t * 3.0F)));
            float w = Ui.width(Fonts.BOLD, p.text, s);
            float x = p.x - w / 2.0F;
            float y = p.y - rise;
            c.pushAlpha(al);
            c.shadow(x - 4.0F, y - s * 0.6F - 1.0F, w + 8.0F, s * 1.2F + 2.0F, 4.0F, 5.0F, alpha(p.color, 110));
            c.rect(x - 4.0F, y - s * 0.6F - 1.0F, w + 8.0F, s * 1.2F + 2.0F, 4.0F, alpha(1447446, 225));
            c.textMid(Fonts.BOLD, p.text, x, y, s, p.color);
            c.popAlpha();
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Bit {
      float x;
      float y;
      float vx;
      float vy;
      float life;
      float max;
      float size;
      float rot;
      float spin;
      float w;
      float h;
      int color;
      boolean chip;
   }

   @Environment(EnvType.CLIENT)
   private static final class Popup {
      String text;
      int color;
      float x;
      float y;
      float vx;
      float life;
      float max;
      boolean damage;
      boolean crit;
   }
}
