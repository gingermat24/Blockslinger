package com.blockslinger.gun;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Sound helper. Overloads accept both SoundEvent and Holder<SoundEvent>. */
public final class Sfx {
	public static void play(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
		l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
	}

	public static void play(ServerLevel l, Vec3 p, Holder<SoundEvent> s, float vol, float pitch) {
		play(l, p, s.value(), vol, pitch);
	}

	public static void shot(ServerLevel l, Vec3 p, int profile) {
		switch (profile) {
			case 1 -> { play(l, p, SoundEvents.DISPENSER_LAUNCH, 1.2f, 1.9f); play(l, p, SoundEvents.FIREWORK_ROCKET_BLAST, 0.5f, 1.7f); }
			case 2 -> { play(l, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.1f, 1.1f); play(l, p, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.4f, 1.6f); }
			case 3 -> { play(l, p, SoundEvents.DISPENSER_LAUNCH, 0.9f, 2.0f); play(l, p, SoundEvents.CROSSBOW_SHOOT, 0.4f, 2.0f); }
			case 4 -> { play(l, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.5f, 0.6f); play(l, p, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.7f, 0.5f); }
			case 5 -> { play(l, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f, 1.3f); play(l, p, SoundEvents.CROSSBOW_SHOOT, 0.6f, 1.5f); }
			default -> { play(l, p, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.6f, 0.7f); play(l, p, SoundEvents.CROSSBOW_SHOOT, 0.8f, 0.6f); }
		}
	}

	private Sfx() {}
}
