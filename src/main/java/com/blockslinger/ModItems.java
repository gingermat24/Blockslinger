package com.blockslinger;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.blockslinger.gun.AmmoKind;
import com.blockslinger.gun.GunItem;
import com.blockslinger.gun.GunType;

public final class ModItems {
	public static final Map<GunType, Item> GUNS = new EnumMap<>(GunType.class);
	public static final Map<AmmoKind, Item> AMMO = new EnumMap<>(AmmoKind.class);
	public static Item BOUNCY_ROUND;

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Blockslinger.id(name));
		Item item = factory.apply(props.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void initialize() {
		for (GunType t : GunType.values()) {
			// durability bar = bullets in the mag (damage 0 = full mag)
			GUNS.put(t, register(t.id, p -> new GunItem(p, t), new Item.Properties().durability(t.mag)));
		}
		for (AmmoKind k : AmmoKind.values()) {
			AMMO.put(k, register(k.itemId, Item::new, new Item.Properties().stacksTo(64)));
		}
		BOUNCY_ROUND = register("bouncy_round", Item::new, new Item.Properties().stacksTo(64));

		ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(), Blockslinger.id("guns"));
		CreativeModeTab tab = FabricCreativeModeTab.builder()
				.icon(() -> new ItemStack(GUNS.get(GunType.COPPER_KICKER)))
				.title(Component.translatable("itemGroup.blockslinger"))
				.displayItems((params, output) -> {
					GUNS.values().forEach(output::accept);
					AMMO.values().forEach(output::accept);
					output.accept(BOUNCY_ROUND);
				})
				.build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey, tab);
	}

	private ModItems() {}
}
