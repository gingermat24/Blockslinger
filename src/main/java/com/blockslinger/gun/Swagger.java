package com.blockslinger.gun;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * THE QUIRK: Swagger.
 * Hits and kills build a style meter (D, C, B, A, S, SSS). Higher rank = more damage.
 * At SSS ("SHOWTIME") your ammo is FREE as long as you keep the combo alive.
 * It decays quickly when you stop landing hits. Spinning a full gun (sneak + R) also earns swagger.
 */
public final class Swagger {
	private static final double[] THRESH = {0, 8, 20, 40, 70, 110, 160};

	public static int levelFor(double pts) {
		int l = 0;
		for (int i = 1; i < THRESH.length; i++) if (pts >= THRESH[i]) l = i;
		return l;
	}

	public static float damageMult(PlayerGunState st) {
		return 1.0f + 0.04f * st.level;
	}

	public static boolean showtime(PlayerGunState st) {
		return st.level >= 6;
	}

	public static void add(ServerPlayer p, PlayerGunState st, double pts, long now) {
		st.swagger = Math.min(220, st.swagger + pts);
		st.lastHitTick = now;
		refresh(p, st);
	}

	public static void decay(ServerPlayer p, PlayerGunState st, long now) {
		if (st.swagger > 0 && now - st.lastHitTick > 60) {
			st.swagger = Math.max(0, st.swagger - 0.6);
			refresh(p, st);
		}
	}

	private static void refresh(ServerPlayer p, PlayerGunState st) {
		int nl = levelFor(st.swagger);
		if (nl > st.level) {
			p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 0.8f + nl * 0.15f);
		}
		st.level = nl;
	}

	private Swagger() {}
}
