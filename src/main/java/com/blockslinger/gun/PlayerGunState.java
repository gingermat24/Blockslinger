package com.blockslinger.gun;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;

/** Server-side, per-player, transient state. */
public class PlayerGunState {
	public boolean aiming;
	public long nextFireTick;
	public float shotBloom;
	public long lastShotTick;

	// reload
	public boolean reloading;
	public int reloadTick, reloadTotal;
	public ItemStack reloadStack = ItemStack.EMPTY;
	public float sweetStart, sweetEnd;
	public boolean reloadResolved;
	public boolean perfectBuff; // +15% damage until next reload
	public boolean reloadBouncy;

	// swagger (the quirk)
	public double swagger;
	public int level; // 0..6
	public long lastHitTick;
	public long lastInspectionTick;

	// ui
	public String lastOverlay = "";
	public long lastOverlayTick;
	public long holdUntil;

	// shot-triggered civilian panic cooldowns
	public final Map<UUID, Long> panicCooldowns = new HashMap<>();
}
