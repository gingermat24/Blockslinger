package com.blockslinger.gun;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import com.blockslinger.Blockslinger;
import com.blockslinger.ModItems;
import com.blockslinger.net.Payloads;

/** All server-side gun logic: input handling, reload minigame, firing, HUD text. */
public final class GunManager {
	private static final float BLOOM_RECOVERY_PER_TICK = 0.08f;
	private static final float AIMED_BLOOM_PER_SHOT = 0.12f;
	private static final float HIP_BLOOM_PER_SHOT = 0.65f;
	private static final float MAX_BLOOM_SPREAD_SCALE = 0.75f;
	private static final Map<UUID, PlayerGunState> STATES = new HashMap<>();
	private static final Identifier AIM_SLOW = Blockslinger.id("aim_slow");
	private static long now = 0;

	public static long now() {
		return now;
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(GunManager::tick);
		EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
			if (entity instanceof ServerPlayer tracked && tracked != player) {
				PlayerGunState st = STATES.get(tracked.getUUID());
				if (st != null && st.aiming) {
					ServerPlayNetworking.send(player, new Payloads.AimState(tracked.getId(), true));
				}
			}
		});
		EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> {
			if (entity instanceof ServerPlayer tracked && tracked != player) {
				ServerPlayNetworking.send(player, new Payloads.AimState(tracked.getId(), false));
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Aim.TYPE, (payload, ctx) -> {
			ServerPlayer p = ctx.player();
			PlayerGunState st = STATES.computeIfAbsent(p.getUUID(), k -> new PlayerGunState());
			boolean aiming = payload.aiming() && gunOf(p) != null;
			setAiming(p, st, aiming);
			broadcastAimState(p, aiming);
		});
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Fire.TYPE, (payload, ctx) -> {
			ServerPlayer p = ctx.player();
			if (gunOf(p) != null) tryFire(p, STATES.computeIfAbsent(p.getUUID(), k -> new PlayerGunState()), payload.fresh());
		});
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Reload.TYPE, (payload, ctx) -> {
			ServerPlayer p = ctx.player();
			if (gunOf(p) != null) onReloadKey(p, STATES.computeIfAbsent(p.getUUID(), k -> new PlayerGunState()));
		});
		ServerPlayNetworking.registerGlobalReceiver(Payloads.Inspect.TYPE, (payload, ctx) -> {
			ServerPlayer p = ctx.player();
			GunItem gun = gunOf(p);
			if (gun != null) onInspectKey(p, STATES.computeIfAbsent(p.getUUID(), k -> new PlayerGunState()), gun);
		});
	}

	private static void broadcastAimState(ServerPlayer player, boolean aiming) {
		Payloads.AimState payload = new Payloads.AimState(player.getId(), aiming);
		for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
			if (viewer != player) ServerPlayNetworking.send(viewer, payload);
		}
	}

	private static GunItem gunOf(ServerPlayer p) {
		return p.getMainHandItem().getItem() instanceof GunItem g ? g : null;
	}

	private static int loaded(ItemStack s) {
		return s.getMaxDamage() - s.getDamageValue();
	}

	private static boolean isBouncy(ItemStack s) {
		return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("bouncy", false);
	}

	private static void setBouncy(ItemStack s, boolean b) {
		CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putBoolean("bouncy", b));
	}

	private static void setAiming(ServerPlayer p, PlayerGunState st, boolean aim) {
		st.aiming = aim;
		AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) return;
		boolean has = speed.getModifier(AIM_SLOW) != null;
		if (aim && !has) {
			speed.addTransientModifier(new AttributeModifier(AIM_SLOW, -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		} else if (!aim && has) {
			speed.removeModifier(AIM_SLOW);
		}
	}

	// ------------------------------------------------------------------ tick
	private static void tick(MinecraftServer server) {
		now = server.getTickCount();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			GunItem gun = gunOf(p);
			PlayerGunState st = STATES.get(p.getUUID());
			if (st == null) {
				if (gun == null) continue;
				st = new PlayerGunState();
				STATES.put(p.getUUID(), st);
			}
			Swagger.decay(p, st, now);
			if (st.shotBloom > 0 && now > st.lastShotTick) {
				st.shotBloom = Math.max(0, st.shotBloom - BLOOM_RECOVERY_PER_TICK);
			}
			if (gun == null || !p.isAlive()) {
				if (st.aiming) {
					setAiming(p, st, false);
					broadcastAimState(p, false);
				}
				st.reloading = false;
				continue;
			}
			ItemStack held = p.getMainHandItem();
			ServerLevel level = (ServerLevel) p.level();
			if (st.reloading) {
				if (st.reloadStack != held) {
					st.reloading = false; // swapped weapon: reload cancelled
				} else {
					st.reloadTick++;
					if (st.reloadTick >= st.reloadTotal) finishReload(p, st, gun, held, level);
				}
			}
			sendHud(p, st, gun, held);
		}
		if (now % 600 == 0) {
			var online = new java.util.HashSet<UUID>();
			for (ServerPlayer p : server.getPlayerList().getPlayers()) online.add(p.getUUID());
			STATES.keySet().retainAll(online);
		}
	}

	// ------------------------------------------------------------------ firing
	private static void tryFire(ServerPlayer p, PlayerGunState st, boolean fresh) {
		GunItem gun = gunOf(p);
		if (gun == null || st.reloading || !p.isAlive()) return;
		GunType t = gun.type();
		ItemStack stack = p.getMainHandItem();
		ServerLevel level = (ServerLevel) p.level();
		if (!t.auto && !fresh) return;
		if (now < st.nextFireTick) return;
		if (loaded(stack) <= 0 && !p.isCreative()) {
			st.nextFireTick = now + 8;
			if (fresh) {
				Sfx.play(level, p.position(), SoundEvents.LEVER_CLICK, 0.8f, 1.8f);
				startReload(p, st, gun, stack);
			}
			return;
		}
		st.nextFireTick = now + t.fireDelay;
		boolean bouncy = isBouncy(stack);
		if (!p.isCreative() && !Swagger.showtime(st)) {
			stack.setDamageValue(stack.getDamageValue() + 1);
		}
		Ballistics.fire(p, level, t, st, bouncy, now);
		float bloomPerShot = st.aiming ? AIMED_BLOOM_PER_SHOT : HIP_BLOOM_PER_SHOT;
		st.shotBloom = Math.min(t.spreadHip * MAX_BLOOM_SPREAD_SCALE, st.shotBloom + bloomPerShot);
		st.lastShotTick = now;
		Panic.gunshot(level, p, st, now);
		float k = t.recoil * (st.aiming ? 0.6f : 1.0f);
		float yaw = (level.getRandom().nextFloat() - 0.5f) * k * 0.7f;
		ServerPlayNetworking.send(p, new Payloads.Recoil(k, yaw));
	}

	// ------------------------------------------------------------------ reload
	private static Item ammoItemFor(ServerPlayer p, GunType t) {
		if (t.ammo != AmmoKind.SHELL && p.getOffhandItem().is(ModItems.BOUNCY_ROUND)) return ModItems.BOUNCY_ROUND;
		return ModItems.AMMO.get(t.ammo);
	}

	private static int count(ServerPlayer p, Item item) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(item)) n += s.getCount();
		}
		return n;
	}

	private static int take(ServerPlayer p, Item item, int need) {
		int got = 0;
		for (int i = 0; i < p.getInventory().getContainerSize() && got < need; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(item)) {
				int t = Math.min(need - got, s.getCount());
				s.shrink(t);
				got += t;
			}
		}
		return got;
	}

	private static void onReloadKey(ServerPlayer p, PlayerGunState st) {
		GunItem gun = gunOf(p);
		ItemStack stack = p.getMainHandItem();
		ServerLevel level = (ServerLevel) p.level();
		if (st.reloading) {
			activeReload(p, st, level);
			return;
		}
		if (loaded(stack) >= gun.type().mag) {
			return;
		}
		startReload(p, st, gun, stack);
	}

	private static void onInspectKey(ServerPlayer p, PlayerGunState st, GunItem gun) {
		ItemStack stack = p.getMainHandItem();
		if (loaded(stack) < gun.type().mag || now - st.lastInspectionTick <= 40) return;

		st.lastInspectionTick = now;
		ServerLevel level = (ServerLevel) p.level();
		Sfx.play(level, p.position(), SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.8f, 1.8f);
		level.sendParticles(ParticleTypes.CRIT, p.getX(), p.getEyeY() - 0.4, p.getZ(), 12, 0.3, 0.2, 0.3, 0.3);
		Swagger.add(p, st, 1.5, now);
	}

	private static void startReload(ServerPlayer p, PlayerGunState st, GunItem gun, ItemStack stack) {
		GunType t = gun.type();
		ServerLevel level = (ServerLevel) p.level();
		if (!p.isCreative() && count(p, ammoItemFor(p, t)) <= 0) {
			Hud.flash(p, st, Component.literal("No ammo!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
			Sfx.play(level, p.position(), SoundEvents.LEVER_CLICK, 0.6f, 1.2f);
			return;
		}
		st.reloading = true;
		st.reloadTick = 0;
		st.reloadTotal = t.reloadTicks;
		st.reloadStack = stack;
		st.reloadResolved = false;
		st.perfectBuff = false;
		st.reloadBouncy = ammoItemFor(p, t) == ModItems.BOUNCY_ROUND;
		st.sweetStart = 0.40f + level.getRandom().nextFloat() * 0.30f;
		st.sweetEnd = st.sweetStart + 0.13f;
		Sfx.play(level, p.position(), SoundEvents.CROSSBOW_LOADING_START, 0.8f, 1.2f);
	}

	/** Gears-of-War style active reload: press R again inside the green zone. */
	private static void activeReload(ServerPlayer p, PlayerGunState st, ServerLevel level) {
		if (st.reloadResolved) return;
		st.reloadResolved = true;
		float prog = st.reloadTick / (float) st.reloadTotal;
		if (prog >= st.sweetStart && prog <= st.sweetEnd) {
			st.reloadTick = st.reloadTotal; // done right now
			st.perfectBuff = true;
			Sfx.play(level, p.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.8f);
			Swagger.add(p, st, 3, now);
			Hud.flash(p, st, Component.literal("PERFECT!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
		} else {
			st.reloadTotal += 24;
			Sfx.play(level, p.position(), SoundEvents.ANVIL_LAND, 0.5f, 1.6f);
			Hud.flash(p, st, Component.literal("RELOAD MISSED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
		}
	}

	private static void finishReload(ServerPlayer p, PlayerGunState st, GunItem gun, ItemStack stack, ServerLevel level) {
		GunType t = gun.type();
		st.reloading = false;
		int have = loaded(stack);
		int need = t.mag - have;
		int got;
		if (p.isCreative()) {
			got = need;
		} else {
			got = take(p, st.reloadBouncy ? ModItems.BOUNCY_ROUND : ModItems.AMMO.get(t.ammo), need);
		}
		if (got <= 0) return;
		stack.setDamageValue(t.mag - (have + got));
		setBouncy(stack, st.reloadBouncy);
		Sfx.play(level, p.position(), SoundEvents.CROSSBOW_LOADING_END, 0.9f, 1.3f);
	}

	// ------------------------------------------------------------------ HUD (action bar)
	private static void sendHud(ServerPlayer p, PlayerGunState st, GunItem gun, ItemStack held) {
		if (now < st.holdUntil) return;
		MutableComponent c;
		if (st.reloading) {
			float prog = st.reloadTick / (float) st.reloadTotal;
			int len = 12, filled = (int) (len * prog);
			int s0 = (int) (len * st.sweetStart), s1 = (int) (len * st.sweetEnd);
			c = Component.empty();
			for (int i = 0; i < len; i++) {
				boolean sweet = i >= s0 && i <= s1 && !st.reloadResolved;
				String ch = sweet ? "\u2593" : (i < filled ? "\u2588" : "\u2591");
				ChatFormatting col = sweet ? ChatFormatting.GREEN : (i < filled ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY);
				c.append(Component.literal(ch).withStyle(col));
			}
		} else {
			GunType t = gun.type();
			int l = loaded(held);
			String ammo = p.isCreative() ? "\u221e" : String.valueOf(l);
			c = Component.literal(ammo + "/" + t.mag)
					.withStyle(l <= Math.max(1, t.mag / 4) ? ChatFormatting.RED : ChatFormatting.WHITE);
		}
		String key = c.getString();
		if (!key.equals(st.lastOverlay) || now - st.lastOverlayTick > 30) {
			st.lastOverlay = key;
			st.lastOverlayTick = now;
			p.sendOverlayMessage(c);
		}
	}

	private GunManager() {}
}
