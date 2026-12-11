package com.blockslinger.gun;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Hitscan shots with aim-dependent spread, piercing, shotgun pellets and ricochets. */
public final class Ballistics {
	private static final float AIMED_SPREAD_SCALE = 0.55f;
	private static final float HIP_SPREAD_SCALE = 0.75f;

	private static final class Hit {
		float damage;
		boolean head;
		Vec3 where;
	}

	private static Vec3 dirFrom(float yawDeg, float pitchDeg) {
		double y = Math.toRadians(yawDeg), p = Math.toRadians(pitchDeg);
		return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
	}

	static Vec3 muzzlePosition(Vec3 eye, float yaw, float pitch) {
		double yawRadians = Math.toRadians(yaw);
		Vec3 look = dirFrom(yaw, pitch);
		Vec3 right = new Vec3(-Math.cos(yawRadians), 0, -Math.sin(yawRadians));
		// Offset the hitscan origin down and to the right, where the held gun sits.
		return eye.add(look.scale(0.35)).add(right.scale(0.38)).add(0, -0.35, 0);
	}

	/** Returns number of living entities hit. */
	public static int fire(ServerPlayer p, ServerLevel level, GunType t, PlayerGunState st, boolean bouncy, long now) {
		RandomSource rng = level.getRandom();
		Vec3 eye = p.getEyePosition();
		float yaw = p.getYRot(), pitch = p.getXRot();
		float spread = (st.aiming ? t.spreadAim : t.spreadHip) + st.shotBloom;
		if (p.isSprinting()) spread *= 1.5f;
		if (!p.onGround()) spread *= 1.6f;
		if (p.isShiftKeyDown()) spread *= 0.75f;
		float mult = Swagger.damageMult(st) * (st.perfectBuff ? 1.15f : 1.0f);
		Vec3 muzzle = muzzlePosition(eye, yaw, pitch);
		level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 1, 0.015, 0.015, 0.015, 0.005);
		Sfx.shot(level, muzzle, t.sfx);
		Map<LivingEntity, Hit> hits = new LinkedHashMap<>();
		ParticleOptions tracer = bouncy ? ParticleTypes.HAPPY_VILLAGER
				: (st.level >= 5 ? ParticleTypes.FIREWORK : ParticleTypes.CRIT);
		float spreadScale = st.aiming ? AIMED_SPREAD_SCALE : HIP_SPREAD_SCALE;
		for (int i = 0; i < t.pellets; i++) {
			float yo = (float) (rng.nextGaussian() * spread * spreadScale);
			float po = (float) (rng.nextGaussian() * spread * spreadScale);
			Vec3 aimPoint = eye.add(dirFrom(yaw + yo, pitch + po).scale(t.range));
			Vec3 dir = aimPoint.subtract(muzzle).normalize();
			trace(p, level, t, muzzle, dir, mult, bouncy, hits, tracer, i < 3);
		}
		int landed = 0;
		for (Map.Entry<LivingEntity, Hit> en : hits.entrySet()) {
			LivingEntity target = en.getKey();
			Hit h = en.getValue();
			target.setInvulnerableTime(0); // let rapid fire actually register
			boolean ok = target.hurtServer(level, level.damageSources().playerAttack(p), h.damage);
			if (!ok) continue;
			landed++;
			level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, h.where.x, h.where.y, h.where.z, 2 + (int) (h.damage / 3), 0.1, 0.1, 0.1, 0.1);
			boolean dead = target.isDeadOrDying();
			Sfx.play(level, p.position(), SoundEvents.ARROW_HIT_PLAYER, 0.6f, h.head ? 1.7f : 1.2f);
			Swagger.add(p, st, (dead ? 4 : 1) + (h.head ? 2 : 0), now);
			if (dead) WeaponMastery.recordKill(p, level, target, t);
			if (h.head) {
				Sfx.play(level, p.position(), SoundEvents.PLAYER_ATTACK_CRIT, 0.7f, 1.4f);
			}
		}
		return landed;
	}

	private static void trace(ServerPlayer p, ServerLevel level, GunType t, Vec3 start, Vec3 dirIn, float mult, boolean bouncy,
			Map<LivingEntity, Hit> hits, ParticleOptions tracer, boolean drawTracer) {
		Vec3 pos = start, dir = dirIn;
		double remaining = t.range;
		int pierceLeft = t.pierce;
		int bounces = bouncy ? 2 : 0;
		float carry = 1.0f;
		Set<Entity> already = new HashSet<>();
		double travelled = 0;
		while (remaining > 0.01) {
			Vec3 end = pos.add(dir.scale(remaining));
			BlockHitResult bhr = level.clip(new ClipContext(pos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
			Vec3 segEnd = bhr.getType() == HitResult.Type.MISS ? end : bhr.getLocation();
			AABB box = new AABB(pos, segEnd).inflate(1.0);
			List<Entity> cands = level.getEntities(p, box, e -> e instanceof LivingEntity le && le.isAlive()
					&& !le.isSpectator() && e.isPickable() && !already.contains(e));
			List<Object[]> ordered = new ArrayList<>();
			for (Entity e : cands) {
				Optional<Vec3> c = e.getBoundingBox().inflate(0.12).clip(pos, segEnd);
				if (c.isPresent()) ordered.add(new Object[] { e, c.get(), pos.distanceTo(c.get()) });
			}
			ordered.sort((a, b) -> Double.compare((double) a[2], (double) b[2]));
			Vec3 stop = segEnd;
			boolean stopped = false;
			for (Object[] o : ordered) {
				LivingEntity le = (LivingEntity) o[0];
				Vec3 hp = (Vec3) o[1];
				already.add(le);
				double dist = travelled + (double) o[2];
				float fall = t.pellets > 1 ? (float) Math.max(0.3, 1.0 - dist / t.range) : 1.0f;
				float dmg = t.damage * mult * fall * carry;
				boolean head = hp.y >= le.getEyeY() - 0.2;
				if (head) dmg *= 1.6f;
				Hit h = hits.computeIfAbsent(le, k -> new Hit());
				h.damage += dmg;
				h.head |= head;
				h.where = hp;
				carry *= 0.8f;
				if (pierceLeft-- <= 0) {
					stop = hp;
					stopped = true;
					break;
				}
			}
			if (drawTracer) {
				double len = pos.distanceTo(stop);
				for (double d = 0.05; d < len; d += 1.5) {
					Vec3 q = pos.add(dir.scale(d));
					level.sendParticles(tracer, q.x, q.y, q.z, 1, 0, 0, 0, 0);
				}
			}
			if (stopped) return;
			if (bhr.getType() == HitResult.Type.MISS) return;
			// impact
			level.sendParticles(ParticleTypes.SMOKE, stop.x, stop.y, stop.z, 3, 0.05, 0.05, 0.05, 0.01);
			level.sendParticles(ParticleTypes.CRIT, stop.x, stop.y, stop.z, 4, 0.1, 0.1, 0.1, 0.2);
			if (bounces > 0) {
				bounces--;
				Vec3 n = new Vec3(bhr.getDirection().getStepX(), bhr.getDirection().getStepY(), bhr.getDirection().getStepZ());
				dir = dir.subtract(n.scale(2 * dir.dot(n))).normalize();
				Sfx.play(level, stop, SoundEvents.SLIME_BLOCK_HIT, 0.7f, 1.6f);
				carry *= 0.85f;
				double used = pos.distanceTo(stop);
				travelled += used;
				remaining -= used;
				pos = stop.add(n.scale(0.02));
				continue;
			}
			return;
		}
	}

	private Ballistics() {}
}
