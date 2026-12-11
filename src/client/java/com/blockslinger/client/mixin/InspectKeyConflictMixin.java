package com.blockslinger.client.mixin;

import com.blockslinger.client.BlockslingerClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
abstract class InspectKeyConflictMixin {
	@Redirect(
			method = "handleKeybinds",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z",
					ordinal = 6
			)
	)
	private boolean blockslinger$inspectInsteadOfSwap(KeyMapping mapping) {
		boolean clicked = mapping.consumeClick();
		return clicked && !BlockslingerClient.shouldSuppressOffhandSwap(mapping);
	}
}
