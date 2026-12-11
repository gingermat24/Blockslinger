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
	private static KeyMapping inspectKey;
	private static boolean wasAiming;
	private static boolean wasAttacking;
	private static float fovZoom = 1.0f;
	private static int inspectionCooldown;
	private static boolean inspectionActive;
	private static int inspectionStartedAtTick;
	private static int inspectionStartSlot;
	private static Item inspectingGun;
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
		inspectKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blockslinger.inspect",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_F,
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
			if (inspectionCooldown > 0) inspectionCooldown--;
			LocalPlayer player = client.player;
			if (player == null || client.gui.screen() != null) {
				cancelInspection();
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
			if (inspectionActive && (attacking || player.isSprinting()
					|| player.getInventory().getSelectedSlot() != inspectionStartSlot
					|| main.getItem() != inspectingGun)) {
				cancelInspection();
			}
			if (inspectionActive && player.tickCount - inspectionStartedAtTick >= 52) {
				cancelInspection();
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
					if (inspectionActive) cancelInspection();
					ClientPlayNetworking.send(Payloads.Reload.INSTANCE);
				}
			}

			while (inspectKey.consumeClick()) {
				if (!hasGun) continue;
				if (inspectionActive) {
					cancelInspection();
				} else if (main.getDamageValue() == 0 && inspectionCooldown == 0
						&& !attacking && !player.isSprinting()) {
					ClientPlayNetworking.send(Payloads.Inspect.INSTANCE);
					startInspection(player, main.getItem());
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

	private static void startInspection(LocalPlayer player, Item gun) {
		inspectionActive = true;
		inspectionStartedAtTick = player.tickCount;
		inspectionStartSlot = player.getInventory().getSelectedSlot();
		inspectingGun = gun;
		inspectionCooldown = 52;
	}

	private static void cancelInspection() {
		inspectionActive = false;
		inspectingGun = null;
	}

	public static boolean isInspectingForEntity(int entityId) {
		if (!inspectionActive) return false;
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && player.getId() == entityId;
	}

	public static GunSpinAnimation.Frame getInspectionFrame() {
		return getInspectionFrame(renderPartialTick);
	}

	public static GunSpinAnimation.Frame getInspectionFrame(float partialTick) {
		if (!inspectionActive) return null;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return null;

		float elapsedTicks = player.tickCount - inspectionStartedAtTick + partialTick;
		if (elapsedTicks >= 52) {
			cancelInspection();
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

	public static boolean shouldSuppressOffhandSwap(KeyMapping mapping) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		return mapping == client.options.keySwapOffhand
				&& inspectKey.isDown()
				&& player != null
				&& player.getMainHandItem().getItem() instanceof GunItem
				&& player.getMainHandItem().getDamageValue() == 0;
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