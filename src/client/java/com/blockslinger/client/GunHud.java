package com.blockslinger.client;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import com.blockslinger.Blockslinger;
import com.blockslinger.gun.GunItem;
import com.blockslinger.gun.GunType;

final class GunHud {
	private record ReticleTextures(Identifier open, Identifier closed) {}

	private static final Map<GunType, ReticleTextures> RETICLES = createReticles();

	static void register() {
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, deltaTracker) -> {
			Minecraft client = Minecraft.getInstance();
			LocalPlayer player = client.player;
			if (player == null || !(player.getMainHandItem().getItem() instanceof GunItem gun)) {
				original.extractRenderState(graphics, deltaTracker);
				return;
			}
			if (!client.options.getCameraType().isFirstPerson()) return;

			boolean aiming = client.options.keyUse.isDown();
			Identifier texture = aiming ? RETICLES.get(gun.type()).closed() : RETICLES.get(gun.type()).open();
			int size = 15;
			int left = (graphics.guiWidth() - size) / 2;
			int top = (graphics.guiHeight() - size) / 2;
			graphics.blit(RenderPipelines.CROSSHAIR, texture, left, top, 0.0f, 0.0f, size, size, size, size);
		});
	}

	private static Map<GunType, ReticleTextures> createReticles() {
		Map<GunType, ReticleTextures> textures = new EnumMap<>(GunType.class);
		for (GunType type : GunType.values()) {
			String base = "textures/gui/crosshair/" + type.id + "_";
			textures.put(type, new ReticleTextures(
					Blockslinger.id(base + "open.png"),
					Blockslinger.id(base + "closed.png")));
		}
		return Map.copyOf(textures);
	}

	private GunHud() {}
}
