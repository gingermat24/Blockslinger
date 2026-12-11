package com.blockslinger.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.blockslinger.gun.GunItem;
import com.blockslinger.net.Payloads;

public class BlockslingerClient implements ClientModInitializer {
	public enum SpinView {
		NONE,
		FIRST_PERSON,
		THIRD_PERSON
	}

	private static KeyMapping reloadKey;
	private static boolean wasAiming;
	private static boolean wasAttacking;
	private static float fovZoom = 1.0f;
	private static int spinCooldown;
	private static boolean spinActive;
	private static int spinStartedAtTick;
	private static int spinStartSlot;
	private static Item spinningGun;
	private static float renderPartialTick;
	private static SpinView activeSpinView = SpinView.NONE;
	private static final Map<Integer, Boolean> REMOTE_AIMING = new HashMap<>();

	@Override
	public void onInitializeClient() {
		KeyMapping.Category cat = KeyMapping.Category.register(com.blockslinger.Blockslinger.id("guns"));
		reloadKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blockslinger.reload",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_R,
				cat
		));
		GunHud.register();

		ClientPlayNetworking.registerGlobalReceiver(Payloads.Recoil.TYPE, (payload, ctx) -> {
			LocalPlayer p = ctx.client().player;
			if (p == null) return;
			p.turn(payload.yaw(), -payload.pitch());
		});

		ClientPlayNetworking.registerGlobalReceiver(Payloads.AimState.TYPE, (payload, ctx) -> {
			if (payload.aiming()) REMOTE_AIMING.put(payload.entityId(), true);
			else REMOTE_AIMING.remove(payload.entityId());
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (spinCooldown > 0) spinCooldown--;
			LocalPlayer player = client.player;
			if (player == null || client.gui.screen() != null) {
				cancelSpin();
				if (player == null) REMOTE_AIMING.clear();
				if (wasAiming) {
					ClientPlayNetworking.send(new Payloads.Aim(false));
					wasAiming = false;
				}
				return;
			}

			ItemStack main = player.getMainHandItem();
			boolean hasGun = main.getItem() instanceof GunItem;
			boolean attacking = hasGun && client.options.keyAttack.isDown();
			if (spinActive && (attacking || player.isSprinting()
					|| player.getInventory().getSelectedSlot() != spinStartSlot
					|| main.getItem() != spinningGun)) {
				cancelSpin();
			}
			if (spinActive && player.tickCount - spinStartedAtTick >= 90) {
				cancelSpin();
			}

			boolean aiming = hasGun && client.options.keyUse.isDown();
			if (aiming != wasAiming) {
				ClientPlayNetworking.send(new Payloads.Aim(aiming));
				wasAiming = aiming;
			}

			if (attacking) {
				boolean fresh = !wasAttacking;
				ClientPlayNetworking.send(new Payloads.Fire(fresh));
			}
			wasAttacking = attacking;

			while (reloadKey.consumeClick()) {
				if (hasGun) {
					ClientPlayNetworking.send(Payloads.Reload.INSTANCE);
					if (spinActive) {
						cancelSpin();
					} else if (player.isShiftKeyDown() && main.getDamageValue() == 0
							&& spinCooldown == 0 && !attacking && !player.isSprinting()) {
						startSpin(player, main.getItem());
					}
				}
			}

			float target = 1.0f;
			if (aiming && main.getItem() instanceof GunItem gi) {
				target = gi.type().zoom;
			}
			fovZoom += (target - fovZoom) * 0.25f;
		});
	}

	public static float getFovMultiplier() {
		return fovZoom;
	}

	private static void startSpin(LocalPlayer player, Item gun) {
		spinActive = true;
		spinStartedAtTick = player.tickCount;
		spinStartSlot = player.getInventory().getSelectedSlot();
		spinningGun = gun;
		spinCooldown = 90;
	}

	private static void cancelSpin() {
		spinActive = false;
		spinningGun = null;
	}

	public static boolean isSpinningForEntity(int entityId) {
		if (!spinActive) return false;
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && player.getId() == entityId;
	}

	public static GunSpinAnimation.Frame getSpinFrame() {
		return getSpinFrame(renderPartialTick);
	}

	public static GunSpinAnimation.Frame getSpinFrame(float partialTick) {
		if (!spinActive) return null;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return null;

		float elapsedTicks = player.tickCount - spinStartedAtTick + partialTick;
		if (elapsedTicks >= 90) {
			cancelSpin();
			return null;
		}
		return GunSpinAnimation.at(elapsedTicks);
	}

	public static void setSpinView(SpinView view, float partialTick) {
		activeSpinView = view;
		if (view != SpinView.NONE) {
			renderPartialTick = partialTick;
		}
	}

	public static SpinView getSpinView() {
		return activeSpinView;
	}

	public static boolean isAiming(int entityId) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (player != null && player.getId() == entityId) {
			return client.gui.screen() == null
					&& player.getMainHandItem().getItem() instanceof GunItem
					&& client.options.keyUse.isDown();
		}
		return REMOTE_AIMING.getOrDefault(entityId, false);
	}
}