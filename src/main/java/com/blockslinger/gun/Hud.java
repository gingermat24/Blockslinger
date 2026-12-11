package com.blockslinger.gun;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class Hud {
	/** Show a one-off message and keep the ammo line from overwriting it for a moment. */
	public static void flash(ServerPlayer p, PlayerGunState st, Component c) {
		st.holdUntil = GunManager.now() + 24;
		p.sendOverlayMessage(c);
	}

	private Hud() {}
}
