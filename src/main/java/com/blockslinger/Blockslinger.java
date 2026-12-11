package com.blockslinger;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.blockslinger.gun.GunItem;
import com.blockslinger.gun.GunManager;
import com.blockslinger.net.Payloads;

public class Blockslinger implements ModInitializer {
	public static final String MOD_ID = "blockslinger";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static boolean holdingGun(Player p) {
		return p.getMainHandItem().getItem() instanceof GunItem;
	}

	@Override
	public void onInitialize() {
		ModItems.initialize();
		Payloads.registerCommon();
		GunManager.initialize();

		// Gun in main hand = combat mode: LMB fires, RMB aims. Nothing else happens.
		AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) ->
				holdingGun(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				holdingGun(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
				holdingGun(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				holdingGun(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) ->
				holdingGun(player) ? InteractionResult.FAIL : InteractionResult.PASS);

		LOGGER.info("Blockslinger loaded. Holster up, partner.");
	}
}
