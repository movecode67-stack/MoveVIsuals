package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.UserMark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.GameMode;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.PlayerListEntry;

@Environment(EnvType.CLIENT)
final class KillWatch {
   static final String AUTO = "auto";
   static final String CONFIRMED = "confirmed";
   static final String MY_HIT = "my_hit";
   static final String MESSAGE = "kill_message";
   static final String ANY = "any_death";
   static final String[] TRIGGERS = new String[]{"auto", "confirmed", "my_hit", "kill_message", "any_death"};
   private static final long CREDIT = 5000L;
   private static final long ASSIST = 10000L;
   private static final long GONE = 1500L;
   private static final long RESET = 2500L;
   private static final double NEAR = 16.0;
   private static final double WATCH = 48.0;
   private static final int SURE_WAIT = 2;
   private static final int GUESS_WAIT = 3;
   private final KillEffects effects;
   private final Map<UUID, KillWatch.Fight> fights = new HashMap();
   private final Map<UUID, KillWatch.Pending> pending = new HashMap();
   private final Map<UUID, Long> notYours = new HashMap();
   private ClientWorld world;
   private PlayerEntity self;
   private Vec3d selfAt;
   private long tick;
   private long selfMoved;
   private long lastAny;

   KillWatch(KillEffects effects) {
      this.effects = effects;
   }

   void clear() {
      this.fights.clear();
      this.pending.clear();
      this.notYours.clear();
      this.world = null;
   }

   private static MinecraftClient mc() {
      return MinecraftClient.getInstance();
   }

   private String mode() {
      return this.effects.trigger.get();
   }

   private static long now() {
      return System.currentTimeMillis();
   }

   private static boolean real(Entity e) {
      MinecraftClient mc = mc();
      return e != null && mc.world != null && mc.player != null && e != mc.player && mc.world.getEntityById(e.getId()) == e;
   }

   private static Vec3d place(Entity e) {
      return new Vec3d(e.getX(), e.getY(), e.getZ());
   }

   private static boolean online() {
      return mc().getServer() == null;
   }

   void hit(Entity e) {
      if (e instanceof LivingEntity living && !(e instanceof ArmorStandEntity) && real(e) && living.isAlive()) {
         this.fight(living).yours = now();
      }
   }

   void hurt(LivingEntity e, DamageSource source) {
      if (real(e)) {
         Entity by = source.getAttacker();
         if (by == mc().player) {
            this.fight(e).yours = now();
         } else if (by instanceof LivingEntity && by != e) {
            KillWatch.Fight f = (KillWatch.Fight)this.fights.get(e.getUuid());
            if (f != null) {
               f.theirs = now();
            }
         }
      }
   }

   private KillWatch.Fight fight(LivingEntity e) {
      KillWatch.Fight f = (KillWatch.Fight)this.fights.computeIfAbsent(e.getUuid(), id -> new KillWatch.Fight());
      if (f.entity != e) {
         f.entity = e;
         f.at = f.last = place(e);
         f.away = 0;
         f.health = e.getHealth();
         f.trueHealth = false;
         f.spectator = spectator(e);
      }

      return f;
   }

   private static boolean spectator(Entity e) {
      MinecraftClient mc = mc();
      PlayerListEntry entry = e instanceof PlayerEntity && mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerListEntry(e.getUuid()) : null;
      return entry != null && entry.getGameMode() == GameMode.field_9219;
   }

   void died(LivingEntity e) {
      if (real(e) && this.effects.wanted(e)) {
         String mode = this.mode();
         long now = now();
         KillWatch.Fight f = (KillWatch.Fight)this.fights.get(e.getUuid());
         if (mode.equals("any_death")) {
            boolean near = e.squaredDistanceTo(mc().player) <= 2304.0;
            if (near && now - this.lastAny >= 250L) {
               this.lastAny = now;
               this.effects.died(e, place(e), f != null && now - f.yours <= 5000L);
            }
         } else if (mode.equals("my_hit")) {
            if (f != null && now - f.yours <= 10000L) {
               this.sign(e, f.at, true, false, 2);
            }
         } else if (!mode.equals("kill_message") && online()) {
            DamageSource last = e.getRecentDamageSource();
            Entity by = last == null ? null : last.getAttacker();
            boolean fresh = e.hurtTime > 0 && e.hurtTime >= e.maxHurtTime - 1;
            if (fresh && by == mc().player) {
               this.sign(e, place(e), true, true, e instanceof PlayerEntity ? 2 : 0);
            } else if (!mode.equals("confirmed") && f != null && now - f.yours <= 5000L) {
               if (f.theirs <= f.yours && (!fresh || !(by instanceof LivingEntity) || by == e)) {
                  this.sign(e, f.at, true, false, e instanceof PlayerEntity ? 3 : 0);
               }
            }
         }
      }
   }

   static void serverDeath(LivingEntity victim, DamageSource source) {
      ServerPlayerEntity by = source.getAttacker() instanceof ServerPlayerEntity p ? p : null;
      ServerPlayerEntity credit = by == null && victim.getPrimeAdversary() instanceof ServerPlayerEntity p ? p : null;
      if ((by != null || credit != null) && victim != by && victim != credit) {
         int id = victim.getId();
         UUID victimId = victim.getUuid();
         UUID killerId = (by != null ? by : credit).getUuid();
         mc().execute(() -> {
            KillEffects k = KillEffects.active();
            MinecraftClient mc = mc();
            if (k != null && mc.getServer() != null && mc.world != null && mc.player != null && killerId.equals(mc.player.getUuid())) {
               String mode = k.trigger.get();
               if (mode.equals("auto") || mode.equals("confirmed") && by != null) {
                  if (mc.world.getEntityById(id) instanceof LivingEntity e && victimId.equals(e.getUuid()) && k.wanted(e)) {
                     k.died(e, place(e), true);
                  }
               }
            }
         });
      }
   }

   void message(Text message) {
      MinecraftClient mc = mc();
      String mode = this.mode();
      if (message != null && mc.world != null && mc.player != null && !mode.equals("my_hit") && !mode.equals("any_death")) {
         if (online() || mode.equals("kill_message")) {
            if (message.getContent() instanceof TranslatableTextContent death
               && (death.getKey().startsWith("death.attack.") || death.getKey().startsWith("death.fell."))) {
               Object[] args = death.getArgs();
               if (args.length != 0) {
                  for (PlayerEntity p : mc.world.getPlayers()) {
                     if (p != mc.player && names(args[0], p)) {
                        this.verdict(p, args.length >= 2 && names(args[1], mc.player), true);
                        return;
                     }
                  }
               }
            } else if (!mode.equals("confirmed")) {
               Set<String> nicks = new HashSet();

               for (PlayerEntity p : mc.world.getPlayers()) {
                  nicks.add(p.getName().getString());
               }

               for (KillWatch.Fight f : this.fights.values()) {
                  if (f.entity instanceof PlayerEntity p) {
                     nicks.add(p.getName().getString());
                  }
               }

               if (mc.getNetworkHandler() != null) {
                  for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                     nicks.add(UserMark.profileName(entry));
                  }
               }

               KillFeed.Reading r = KillFeed.read(message.getString(), mc.player.getName().getString(), nicks);
               if (r.verdict() != KillFeed.Verdict.NOTHING) {
                  PlayerEntity victim = this.player(r.victim());
                  if (victim != null) {
                     KillWatch.Fight f = (KillWatch.Fight)this.fights.get(victim.getUuid());
                     boolean fought = f != null && now() - f.yours <= 10000L && f.theirs <= f.yours;
                     switch (r.verdict()) {
                        case MINE:
                           this.verdict(victim, true, true);
                           KillWatch.Pending p = f == null && !mode.equals("kill_message") ? (KillWatch.Pending)this.pending.get(victim.getUuid()) : null;
                           if (p != null) {
                              this.pending.put(victim.getUuid(), new KillWatch.Pending(p.victim, p.at, p.yours, p.sure, true, p.due));
                           }
                           break;
                        case SELF:
                           if (fought) {
                              this.verdict(victim, true, false);
                           }
                           break;
                        default:
                           this.verdict(victim, false, true);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean names(Object value, PlayerEntity player) {
      String name = value instanceof Text text ? text.getString() : String.valueOf(value);
      return name.equals(player.getName().getString()) || name.equals(player.getDisplayName().getString());
   }

   private PlayerEntity player(String nick) {
      for (KillWatch.Fight f : this.fights.values()) {
         if (f.entity instanceof PlayerEntity p && p.getName().getString().equalsIgnoreCase(nick)) {
            return p;
         }
      }

      for (PlayerEntity p : mc().world.getPlayers()) {
         if (p != mc().player && p.getName().getString().equalsIgnoreCase(nick)) {
            return p;
         }
      }

      return null;
   }

   private void verdict(PlayerEntity victim, boolean yours, boolean sure) {
      if (this.effects.wanted(victim)) {
         KillWatch.Fight f = (KillWatch.Fight)this.fights.get(victim.getUuid());
         if (!yours) {
            this.notYours.put(victim.getUuid(), now() + 3000L);
            this.fights.remove(victim.getUuid());
         }

         this.sign(victim, f != null ? f.at : place(victim), yours, sure, 3);
      }
   }

   private void sign(LivingEntity e, Vec3d at, boolean yours, boolean sure, int wait) {
      KillWatch.Pending before = (KillWatch.Pending)this.pending.get(e.getUuid());
      if (before == null || !before.sure && sure) {
         if (sure || !this.notYours.containsKey(e.getUuid())) {
            long due = before == null ? this.tick + wait : before.due;
            this.pending.put(e.getUuid(), new KillWatch.Pending(e, at, yours, sure, false, due));
            if (wait == 0) {
               this.settle();
            }
         }
      }
   }

   private void settle() {
      Iterator<KillWatch.Pending> it = this.pending.values().iterator();

      while (it.hasNext()) {
         KillWatch.Pending p = (KillWatch.Pending)it.next();
         if (p.due <= this.tick) {
            it.remove();
            this.fights.remove(p.victim.getUuid());
            if ((!p.ifDead || !p.victim.isAlive() || p.victim.isRemoved()) && p.yours) {
               this.effects.died(p.victim, p.at, true);
            }
         }
      }
   }

   void tick() {
      MinecraftClient mc = mc();
      if (mc.world != null && mc.player != null) {
         if (this.world != mc.world) {
            this.clear();
            this.world = mc.world;
            this.effects.newWorld();
         }

         this.tick++;
         long now = now();
         Vec3d here = place(mc.player);
         if (this.self != mc.player || this.selfAt == null || this.selfAt.squaredDistanceTo(here) > 64.0 || !mc.player.isAlive()) {
            this.selfMoved = now;
         }

         this.self = mc.player;
         this.selfAt = here;
         this.notYours.values().removeIf(until -> now > until);
         boolean guess = this.mode().equals("auto") && online() || this.mode().equals("my_hit");

         for (KillWatch.Fight f : new ArrayList(this.fights.values())) {
            if (now - f.yours > 10000L) {
               this.fights.remove(f.entity.getUuid());
            } else if (this.gone(f, now) && guess && this.effects.wanted(f.entity) && (this.mode().equals("my_hit") || f.theirs <= f.yours)) {
               this.sign(f.entity, f.at, true, false, 3);
            }
         }

         this.settle();
      }
   }

   private boolean gone(KillWatch.Fight f, long now) {
      LivingEntity e = f.entity;
      long since = now - f.yours;
      boolean near = f.at.squaredDistanceTo(this.selfAt) <= 256.0 && now - this.selfMoved > 2000L;
      if (e.isRemoved()) {
         boolean healthy = e instanceof PlayerEntity && f.trueHealth && f.health > 12.0F;
         boolean killed = near && since <= 1500L && f.health > 0.0F && !healthy;
         this.fights.remove(e.getUuid());
         return killed;
      }

      Vec3d at = place(e);
      boolean jumped = f.last.squaredDistanceTo(at) > 2.25 || f.away > 0 && f.at.squaredDistanceTo(at) > 9.0;
      if (!jumped) {
         f.at = at;
      }

      f.last = at;
      f.away = jumped ? f.away + 1 : 0;
      float before = f.health;
      float health = e.getHealth();
      f.health = health;
      if (health < before) {
         f.trueHealth = true;
      }

      boolean wasSpectator = f.spectator;
      f.spectator = spectator(e);
      if (!(health <= 0.0F) && e.isAlive()) {
         boolean full = health >= e.getMaxHealth() - 0.1F && before > 0.0F;
         if (full && health - before >= 3.0F) {
            f.healed = this.tick;
         }

         boolean reset = full && (health - before >= 12.0F || f.trueHealth && f.away > 0 && this.tick - f.healed <= 5L);
         boolean result = near && (f.spectator && !wasSpectator || reset) && since <= 2500L;
         if (f.away > 5) {
            f.at = at;
            f.away = 0;
         }

         return result;
      } else {
         return false;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Fight {
      LivingEntity entity;
      long yours;
      long theirs = Long.MIN_VALUE;
      Vec3d at;
      Vec3d last;
      int away;
      float health;
      boolean trueHealth;
      boolean spectator;
      long healed = -4611686018427387904L;
   }

   @Environment(EnvType.CLIENT)
   private record Pending(LivingEntity victim, Vec3d at, boolean yours, boolean sure, boolean ifDead, long due) {
   }
}
