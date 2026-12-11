package com.blockslinger.gun;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Nearby civilians flee after gunfire. */
public final class Panic {
	private static boolean isCivilian(Entity e) {
		return e.getType() == EntityTypes.VILLAGER || e.getType() == EntityTypes.WANDERING_TRADER;
	}

	private static void scare(ServerLevel level, Mob m, ServerPlayer from) {
		Vec3 away = m.position().subtract(from.position());
		away = new Vec3(away.x, 0, away.z);
		if (away.lengthSqr() < 0.01) away = new Vec3(1, 0, 0);
		away = away.normalize();
		if (m instanceof Villager v) {
			var src = level.damageSources().playerAttack(from);
			v.getBrain().setMemoryWithExpiry(MemoryModuleType.HURT_BY, src, 80L);
			v.getBrain().setMemoryWithExpiry(MemoryModuleType.HURT_BY_ENTITY, from, 80L);
		}
		Vec3 t = m.position().add(away.scale(8));
		m.getNavigation().moveTo(t.x, t.y, t.z, 0.85);
		if (level.getRandom().nextInt(12) == 0) {
			m.playSound(SoundEvents.VILLAGER_NO, 1.0f, 1.4f);
		}
		if (level.getRandom().nextInt(4) == 0) {
			level.sendParticles(ParticleTypes.SPLASH, m.getX(), m.getEyeY() + 0.3, m.getZ(), 3, 0.2, 0.1, 0.2, 0.0);
		}
	}

	/** Called whenever a gun goes bang. */
	public static void gunshot(ServerLevel level, ServerPlayer p, PlayerGunState state, long now) {
		state.panicCooldowns.entrySet().removeIf(entry -> now - entry.getValue() >= 1200);
		AABB box = p.getBoundingBox().inflate(12);
		List<Entity> list = level.getEntities(p, box, Panic::isCivilian);
		for (Entity e : list) {
			if (!(e instanceof Mob m) || e.position().distanceToSqr(p.position()) > 144) continue;
			Long lastScaredAt = state.panicCooldowns.get(m.getUUID());
			if (lastScaredAt != null && now - lastScaredAt < 80) continue;
			if (m instanceof Villager v && v.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY)) continue;
			state.panicCooldowns.put(m.getUUID(), now);
			scare(level, m, p);
		}
	}

	private Panic() {}
}
