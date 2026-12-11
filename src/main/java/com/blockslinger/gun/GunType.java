package com.blockslinger.gun;

/** All the balance numbers live here. Tweak freely. */
public enum GunType {
	//            id                    ammo            mag delay auto  dmg  pel hip  aim  range reload zoom  recoil pierce sfx
	COPPER_KICKER("copper_kicker",      AmmoKind.SLUG,   12,  5, false, 4.0f, 1, 2.6f, 0.35f,  48,  34, 0.90f, 1.6f, 0, 1),
	SHERIFF_SIX_SHOOTER("sheriff_six_shooter", AmmoKind.ROUND, 6, 12, false, 8.5f, 1, 2.0f, 0.15f, 64, 62, 0.85f, 3.2f, 0, 2),
	SILVERFISH_SPITTER("silverfish_spitter", AmmoKind.SLUG, 30, 2, true, 2.1f, 1, 4.8f, 1.8f, 36, 46, 0.93f, 0.9f, 0, 3),
	CREEPER_CHEWER("creeper_chewer",    AmmoKind.SHELL,   6, 18, false, 1.6f, 9, 7.5f, 5.0f,  22,  70, 0.95f, 5.0f, 0, 4),
	WOODLAND_WARDEN("woodland_warden",  AmmoKind.ROUND,  24,  3, true, 3.3f, 1, 3.2f, 0.7f,   80,  56, 0.70f, 1.5f, 0, 5),
	PHANTOM_PIERCER("phantom_piercer",  AmmoKind.ROUND,   5, 30, false, 15f, 1, 6.0f, 0.0f,  160,  74, 0.45f, 6.0f, 3, 6);

	public final String id;
	public final AmmoKind ammo;
	public final int mag;
	public final int fireDelay;
	public final boolean auto;
	public final float damage;
	public final int pellets;
	public final float spreadHip;
	public final float spreadAim;
	public final int range;
	public final int reloadTicks;
	public final float zoom;
	public final float recoil;
	public final int pierce;
	public final int sfx;

	GunType(String id, AmmoKind ammo, int mag, int fireDelay, boolean auto, float damage, int pellets,
			float spreadHip, float spreadAim, int range, int reloadTicks, float zoom, float recoil, int pierce, int sfx) {
		this.id = id;
		this.ammo = ammo;
		this.mag = mag;
		this.fireDelay = fireDelay;
		this.auto = auto;
		this.damage = damage;
		this.pellets = pellets;
		this.spreadHip = spreadHip;
		this.spreadAim = spreadAim;
		this.range = range;
		this.reloadTicks = reloadTicks;
		this.zoom = zoom;
		this.recoil = recoil;
		this.pierce = pierce;
		this.sfx = sfx;
	}
}
