package com.blockslinger.gun;

public enum AmmoKind {
	SLUG("copper_slug"),
	ROUND("iron_round"),
	SHELL("creeper_shell");

	public final String itemId;

	AmmoKind(String itemId) {
		this.itemId = itemId;
	}
}
