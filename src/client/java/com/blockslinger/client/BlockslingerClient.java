package com.blockslinger.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import com.blockslinger.gun.GunItem;
import com.blockslinger.gun.GunType;
import com.blockslinger.net.Payloads;

public class BlockslingerClient implements ClientModInitializer {
	private static KeyMapping reloadKey;
	private static boolean wasAiming;
	private static boolean wasAttacking;
	private static float fovZoom = 1.0f;
	private static int spinCooldown;
	private static boolean spinActive;
	private static long spinStartedAtNanos;
	private static final long SPIN_DURATION_NANOS = 750_000_000L;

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

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (spinCooldown > 0) spinCooldown--;
			LocalPlayer player = client.player;
			if (player == null || client.gui.screen() != null) {
				if (wasAiming) {
					ClientPlayNetworking.send(new Payloads.Aim(false));
					wasAiming = false;
				}
				return;
			}

			ItemStack main = player.getMainHandItem();
			boolean hasGun = main.getItem() instanceof GunItem;

			// Aim: hold right mouse (use key)
			boolean aiming = hasGun && client.options.keyUse.isDown();
			if (aiming != wasAiming) {
				ClientPlayNetworking.send(new Payloads.Aim(aiming));
				wasAiming = aiming;
			}

			// Fire: left mouse (attack key)
			boolean attacking = hasGun && client.options.keyAttack.isDown();
			if (attacking) {
				boolean fresh = !wasAttacking;
				ClientPlayNetworking.send(new Payloads.Fire(fresh));
			}
			wasAttacking = attacking;

			// Reload key
			while (reloadKey.consumeClick()) {
				if (hasGun) {
					ClientPlayNetworking.send(Payloads.Reload.INSTANCE);
					if (player.isShiftKeyDown() && main.getDamageValue() == 0 && spinCooldown == 0) {
						spinStartedAtNanos = System.nanoTime();
						spinActive = true;
						player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
						spinCooldown = 40;
					}
				}
			}

			// Smooth FOV zoom while aiming
			float target = 1.0f;
			if (aiming && main.getItem() instanceof GunItem gi) {
				target = gi.type().zoom;
			}
			fovZoom += (target - fovZoom) * 0.25f;
		});
	}

	/** Called from mixin or FOV event if available; public for external hooks. */
	public static float getFovMultiplier() {
		return fovZoom;
	}

	public static float getSpinRotationDegrees() {
		if (!spinActive) return 0.0f;

		long elapsed = System.nanoTime() - spinStartedAtNanos;
		if (elapsed >= SPIN_DURATION_NANOS) {
			spinActive = false;
			return 0.0f;
		}

		float progress = Math.max(0.0f, elapsed / (float) SPIN_DURATION_NANOS);
		float eased = progress * progress * (3.0f - 2.0f * progress);
		return 720.0f * eased;
	}
}
