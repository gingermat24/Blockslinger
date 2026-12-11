package com.blockslinger.gun;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import com.blockslinger.Blockslinger;

public final class WeaponMastery {
	public static void recordKill(ServerPlayer player, ServerLevel level, LivingEntity target, GunType gun) {
		if (target.getType().getCategory() != MobCategory.MONSTER) return;

		AdvancementHolder advancement = level.getServer().getAdvancements()
				.get(Blockslinger.id("mastery/" + gun.id));
		if (advancement == null) {
			Blockslinger.LOGGER.error("Missing weapon mastery advancement for {}", gun.id);
			return;
		}

		AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
		if (progress.isDone()) return;

		var remaining = progress.getRemainingCriteria().iterator();
		if (remaining.hasNext()) {
			player.getAdvancements().award(advancement, remaining.next());
		}
	}

	private WeaponMastery() {}
}
