package com.poppo.wifiVisuals.client.modules.camera;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.compat.HandDraw;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.gui.ClickGuiScreen;
import com.poppo.wifiVisuals.client.gui.DeckScreen;
import com.poppo.wifiVisuals.client.gui.SwingEditorScreen;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.util.Arm;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class SwingAnimations extends Module {
   static final float HAND_X = 0.56F;
   static final float HAND_Y = -0.52F;
   static final float HAND_Z = -0.72F;
   public static final String[] MODES = modes();
   private static final Map<String, String> OLD_STYLES = Map.ofEntries(
      new Entry[]{
         Map.entry("updown", "swing_classic"),
         Map.entry("gentle", "swing_flow"),
         Map.entry("smooth", "swing_classic"),
         Map.entry("no_rotation", "swing_flow"),
         Map.entry("cut", "swing_classic"),
         Map.entry("thrust", "swing_thrust"),
         Map.entry("fan", "swing_arc"),
         Map.entry("long_swing", "swing_combo"),
         Map.entry("hammer", "swing_slam"),
         Map.entry("drill", "swing_windmill"),
         Map.entry("spring", "swing_mini"),
         Map.entry("sweep", "swing_arc"),
         Map.entry("recoil", "swing_jab"),
         Map.entry("wave", "swing_flow"),
         Map.entry("tap", "swing_jab")
      }
   );
   public final ModeSetting style = this.add(new ModeSetting("style", "swing_classic", MODES) {
      @Override
      protected String sanitize(String v) {
         return super.sanitize((String)SwingAnimations.OLD_STYLES.getOrDefault(v, v));
      }
   });
   public final BoolSetting visibleArm = this.add(new BoolSetting("visible_arm", true).visibleIf(() -> !this.alone()));
   public final BoolSetting ownHold = this.add(new BoolSetting("own_hold", true).visibleIf(() -> SwingStyles.of(this.style.get()) != null && !this.alone()));
   public final NumberSetting strength = this.add(new NumberSetting("strength", 1.0, 0.3, 1.6, 0.05));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.4, 2.0, 0.05));
   public final BoolSetting noDip = this.add(new BoolSetting("no_dip", true));
   public final ActionSetting editor = this.add(new ActionSetting("edit_swing", this::openEditor));
   public final BoolSetting noEquipMain = this.add(new BoolSetting("no_equip_main", false).section("wifi.section.hand"));
   public final BoolSetting noEquipOff = this.add(new BoolSetting("no_equip_off", false));
   public final BoolSetting noSway = this.add(new BoolSetting("no_sway", false));
   public static final String[] PARTS = new String[]{"anchor", "offset", "rotation"};
   public static final String[] AXES = new String[]{"x", "y", "z"};
   public final BoolSetting swingBack = this.add(new BoolSetting("custom_back", true).visibleIf(() -> false));
   public final NumberSetting[] curve = new NumberSetting[]{
      this.hidden(new NumberSetting("custom_curve_x1", 0.25, 0.0, 1.0, 0.01)),
      this.hidden(new NumberSetting("custom_curve_y1", 0.1, -1.0, 2.0, 0.01)),
      this.hidden(new NumberSetting("custom_curve_x2", 0.25, 0.0, 1.0, 0.01)),
      this.hidden(new NumberSetting("custom_curve_y2", 1.0, -1.0, 2.0, 0.01))
   };
   public final NumberSetting[][] from = this.pose("from", new float[][]{{0.0F, -0.2F, 0.0F}, {0.0F, 0.0F, 0.0F}, {0.0F, 0.0F, 0.0F}});
   public final NumberSetting[][] to = this.pose("to", new float[][]{{0.0F, -0.2F, 0.0F}, {-0.2F, 0.08F, -0.12F}, {-75.0F, 15.0F, -20.0F}});
   private static final float PI = (float) Math.PI;
   private final SwingMotion[] motions = new SwingMotion[]{new SwingMotion(), new SwingMotion()};
   private final ItemStack[] held = new ItemStack[]{ItemStack.EMPTY, ItemStack.EMPTY};
   private final Matrix4f base = new Matrix4f();
   private int hand;
   private float partial;
   private boolean moved;
   private int duration = 6;

   public SwingAnimations() {
      super("swing_animations", Category.CAMERA, "sword");
   }

   private boolean alone() {
      SwingStyles.Style s = SwingStyles.of(this.style.get());
      return s != null && s.floats();
   }

   public boolean showsArm() {
      return this.visibleArm.on() && !this.alone();
   }

   private NumberSetting hidden(NumberSetting setting) {
      return this.add(setting.visibleIf(() -> false));
   }

   private NumberSetting[][] pose(String which, float[][] start) {
      NumberSetting[][] pose = new NumberSetting[3][3];

      for (int part = 0; part < 3; part++) {
         double range = part == 2 ? 360.0 : 1.0;
         double step = part == 2 ? 1.0 : 0.01;

         for (int axis = 0; axis < 3; axis++) {
            pose[part][axis] = this.hidden(new NumberSetting("custom_" + which + "_" + PARTS[part] + "_" + AXES[axis], start[part][axis], -range, range, step));
         }
      }

      return pose;
   }

   private void openEditor() {
      MinecraftClient mc = MinecraftClient.getInstance();
      Screen parent = mc.currentScreen;
      if (parent instanceof DeckScreen || parent instanceof ClickGuiScreen) {
         if (!this.style.is("custom_swing")) {
            this.style.set("custom_swing");
         }

         mc.setScreen(new SwingEditorScreen(parent, this));
      }
   }

   public static boolean hidesEquip(boolean mainHand) {
      SwingAnimations s = active();
      return s != null && (mainHand ? s.noEquipMain.on() : s.noEquipOff.on());
   }

   public static boolean hidesSway() {
      SwingAnimations s = active();
      return s != null && s.noSway.on();
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   public static SwingAnimations active() {
      SwingAnimations s = Wifi.modules() == null ? null : Wifi.modules().get(SwingAnimations.class);
      return s != null && s.isEnabled() ? s : null;
   }

   public static boolean replacing() {
      SwingAnimations s = active();
      return s != null && !s.style.is("vanilla");
   }

   private static float sin(float v) {
      return (float)Math.sin(v);
   }

   private static void rx(MatrixStack m, float deg) {
      m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(deg));
   }

   private static void ry(MatrixStack m, float deg) {
      m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(deg));
   }

   private static void rz(MatrixStack m, float deg) {
      m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(deg));
   }

   static void vanilla(MatrixStack m, float p) {
      float sq = (float)Math.sqrt(p);
      m.translate(-0.4F * sin(sq * (float) Math.PI), 0.2F * sin(sq * (float) Math.PI * 2.0F), -0.2F * sin(p * (float) Math.PI));
      ry(m, 45.0F - 20.0F * sin(p * p * (float) Math.PI));
      rz(m, -20.0F * sin(sq * (float) Math.PI));
      rx(m, -80.0F * sin(sq * (float) Math.PI));
      ry(m, -45.0F);
   }

   static void turn(MatrixStack m, float x, float y, float z) {
      rx(m, x);
      ry(m, y);
      rz(m, z);
   }

   private static String[] modes() {
      List<String> all = new ArrayList();
      all.add("custom_swing");
      all.addAll(List.of(SwingStyles.ids()));
      all.add("vanilla");
      return (String[])all.toArray(new String[0]);
   }

   public static void begin(LivingEntity player, Hand which, ItemStack stack, float tickDelta, MatrixStack matrices) {
      SwingAnimations s = active();
      if (s != null) {
         s.hand = which == Hand.field_5808 ? 0 : 1;
         s.partial = tickDelta;
         s.base.set(matrices.peek().getPositionMatrix());
         s.moved = false;
         if (!ItemStack.areItemsEqual(s.held[s.hand], stack)) {
            s.motions[s.hand].forget();
         }

         s.held[s.hand] = stack;
      }
   }

   public boolean apply(MatrixStack m, Arm arm) {
      if (this.style.is("vanilla")) {
         return false;
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null) {
         return false;
      }

      boolean mining = mc.interactionManager != null && mc.interactionManager.isBreakingBlock();
      SwingMotion motion = this.motions[this.hand];
      float p = motion.progress(mc.player, this.hand == 0 ? Hand.field_5808 : Hand.field_5810, this.partial, this.duration, mining);
      ItemStack stack = this.held[this.hand];
      motion.pose(this, this.style.get(), HandArm.blade(stack), HandArm.handle(stack, HandDraw.solid(stack)), p);
      motion.item(m, arm == Arm.field_6183 ? 1 : -1);
      this.moved = true;
      return true;
   }

   public static Matrix4f arm(LivingEntity player, ItemStack stack, Matrix4f item, boolean right, boolean slim, float pivotY) {
      SwingAnimations s = active();
      if (s != null && s.showsArm() && !player.isInvisible() && !stack.isEmpty() && !bothHands(player, s.hand, stack)) {
         Matrix4f at = new Matrix4f(s.base).invert().mul(item);
         Matrix4f free = s.moved ? s.motions[s.hand].hand(right ? 1 : -1) : null;
         if (free != null) {
            at.mul(free);
         }

         return new Matrix4f(s.base)
            .mul(
               HandArm.arm(
                  at, HandArm.handle(stack, HandDraw.solid(stack)), HandArm.blade(stack), s.moved ? s.motions[s.hand].arm() : null, right, slim, pivotY
               )
            );
      } else {
         return null;
      }
   }

   private static boolean bothHands(LivingEntity player, int hand, ItemStack stack) {
      if (stack.isOf(Items.field_8399)) {
         return true;
      } else {
         return player.isUsingItem() && (player.getActiveHand() == Hand.field_5808 ? 0 : 1) == hand
            ? stack.isOf(Items.field_8102) || stack.isOf(Items.field_27070) || stack.isOf(Items.field_8547)
            : false;
      }
   }

   public float customProgress(float p) {
      float u = this.swingBack.on() ? 1.0F - Math.abs(1.0F - 2.0F * p) : p;
      return cubicBezier(u, this.curve[0].f(), this.curve[1].f(), this.curve[2].f(), this.curve[3].f());
   }

   public void customPose(MatrixStack m, int i, float p, float s) {
      float e = this.customProgress(p) * s;
      float[] v = new float[9];

      for (int part = 0; part < 3; part++) {
         for (int axis = 0; axis < 3; axis++) {
            float a = this.from[part][axis].f();
            v[part * 3 + axis] = a + (this.to[part][axis].f() - a) * e;
         }
      }

      m.translate(i * v[3], v[4], v[5]);
      m.translate(i * v[0], v[1], v[2]);
      rx(m, v[6]);
      ry(m, i * v[7]);
      rz(m, i * v[8]);
      m.translate(-i * v[0], -v[1], -v[2]);
   }

   public static float cubicBezier(float u, float x1, float y1, float x2, float y2) {
      if (u <= 0.0F) {
         return 0.0F;
      }

      if (u >= 1.0F) {
         return 1.0F;
      }

      float lo = 0.0F;
      float hi = 1.0F;
      float t = u;

      for (int k = 0; k < 24; k++) {
         t = (lo + hi) * 0.5F;
         if (bezier(t, x1, x2) < u) {
            lo = t;
         } else {
            hi = t;
         }
      }

      return bezier(t, y1, y2);
   }

   public static float bezier(float t, float a, float b) {
      float v = 1.0F - t;
      return 3.0F * v * v * t * a + 3.0F * v * t * t * b + t * t * t;
   }

   public JsonObject exportCustom() {
      JsonObject root = new JsonObject();
      root.addProperty("format", "move-visuals-swing");
      root.addProperty("version", 1);
      JsonArray bezier = new JsonArray();

      for (NumberSetting c : this.curve) {
         bezier.add((Number)c.get());
      }

      root.add("curve", bezier);
      root.addProperty("back", this.swingBack.on());
      root.addProperty("speed", (Number)this.speed.get());
      root.add("from", exportPose(this.from));
      root.add("to", exportPose(this.to));
      return root;
   }

   private static JsonObject exportPose(NumberSetting[][] pose) {
      JsonObject object = new JsonObject();

      for (int part = 0; part < 3; part++) {
         JsonArray values = new JsonArray();

         for (NumberSetting axis : pose[part]) {
            values.add((Number)axis.get());
         }

         object.add(PARTS[part], values);
      }

      return object;
   }

   public boolean importCustom(JsonObject root) {
      if (!"move-visuals-swing".equals(root.get("format") instanceof JsonPrimitive f && f.isString() ? f.getAsString() : "")) {
         return false;
      }

      if (root.get("curve") instanceof JsonArray bezier && bezier.size() == 4) {
         for (int k = 0; k < 4; k++) {
            setNumber(this.curve[k], bezier.get(k));
         }
      }

      if (root.get("back") instanceof JsonPrimitive back && back.isBoolean()) {
         this.swingBack.set(back.getAsBoolean());
      }

      if (root.get("speed") instanceof JsonPrimitive value) {
         setNumber(this.speed, value);
      }

      importPose(this.from, root.get("from"));
      importPose(this.to, root.get("to"));
      Wifi.markDirty();
      return true;
   }

   private static void importPose(NumberSetting[][] pose, JsonElement element) {
      if (element instanceof JsonObject object) {
         for (int part = 0; part < 3; part++) {
            if (object.get(PARTS[part]) instanceof JsonArray values && values.size() == 3) {
               for (int axis = 0; axis < 3; axis++) {
                  setNumber(pose[part][axis], values.get(axis));
               }
            }
         }
      }
   }

   private static void setNumber(NumberSetting setting, JsonElement value) {
      if (value instanceof JsonPrimitive number && number.isNumber()) {
         double v = number.getAsDouble();
         if (Double.isFinite(v)) {
            setting.set(Math.max(setting.min, Math.min(setting.max, v)));
         }
      }
   }

   public void resetCustom() {
      for (NumberSetting c : this.curve) {
         c.reset();
      }

      this.swingBack.reset();

      for (NumberSetting[] part : this.from) {
         for (NumberSetting axis : part) {
            axis.reset();
         }
      }

      for (NumberSetting[] part : this.to) {
         for (NumberSetting axis : part) {
            axis.reset();
         }
      }

      Wifi.markDirty();
   }

   public int swingDuration(int vanilla) {
      ItemStack stack = MinecraftClient.getInstance().player == null ? ItemStack.EMPTY : MinecraftClient.getInstance().player.getMainHandStack();
      return this.duration = this.ticks(vanilla, HandArm.blade(stack));
   }

   public int ticks(int vanilla, boolean blade) {
      SwingStyles.Style s = blade ? SwingStyles.of(this.style.get()) : null;
      float mul = (s != null ? s.length() : (!this.style.is("vanilla") && !this.style.is("custom_swing") ? 1.1F : 1.0F)) / this.speed.f();
      return Math.max(1, Math.round(vanilla * mul));
   }

   public static boolean blocksDip() {
      SwingAnimations s = active();
      return s != null && s.noDip.on();
   }

   @Override
   public Play preview() {
      return new SwingPlay(this);
   }

   public float previewLoop() {
      float swing = 0.34F / Math.max(0.3F, this.speed.f());
      float period = swing + 0.5F;
      float t = (float)(System.currentTimeMillis() % 100000L) / 1000.0F % period;
      return t > swing ? 0.0F : Math.min(1.0F, t / swing);
   }
}
