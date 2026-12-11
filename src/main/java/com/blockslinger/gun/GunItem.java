package com.blockslinger.gun;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class GunItem extends Item {
	private final GunType type;

	public GunItem(Properties properties, GunType type) {
		super(properties);
		this.type = type;
	}

	public GunType type() {
		return this.type;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
		out.accept(Component.literal("LMB fire  |  RMB aim  |  R reload  |  Shift+R spin").withStyle(ChatFormatting.GRAY));
	}
}
