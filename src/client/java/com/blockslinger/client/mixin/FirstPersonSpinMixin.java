package com.blockslinger.client.mixin;

import com.blockslinger.client.BlockslingerClient;
import com.blockslinger.gun.GunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonSpinMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"))
	private void blockslinger$setGunSubmission(
			PlayerRenderState playerRenderState,
			FirstPersonHandsAndItemsRenderState handRenderState,
			float swingProgress,
			float equipProgress,
			InteractionHand hand,
			float partialTick,
			ItemStack itemStack,
			float useProgress,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		BlockslingerClient.setSpinningGunSubmission(
				hand == InteractionHand.MAIN_HAND && itemStack.getItem() instanceof GunItem,
				partialTick
		);
	}

	@Inject(method = "submitArmWithItem", at = @At("RETURN"))
	private void blockslinger$clearGunSubmission(
			PlayerRenderState playerRenderState,
			FirstPersonHandsAndItemsRenderState handRenderState,
			float swingProgress,
			float equipProgress,
			InteractionHand hand,
			float partialTick,
			ItemStack itemStack,
			float useProgress,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		BlockslingerClient.setSpinningGunSubmission(false, partialTick);
	}

	@Inject(
			method = "submitArmWithItem",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V",
					shift = At.Shift.BEFORE
			)
	)
	private void blockslinger$raiseAimingGun(
			PlayerRenderState playerRenderState,
			FirstPersonHandsAndItemsRenderState handRenderState,
			float swingProgress,
			float equipProgress,
			InteractionHand hand,
			float partialTick,
			ItemStack itemStack,
			float useProgress,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		if (hand != InteractionHand.MAIN_HAND || !(itemStack.getItem() instanceof GunItem)) return;

		if (Minecraft.getInstance().player != null
				&& BlockslingerClient.isAiming(Minecraft.getInstance().player.getId())) {
			poseStack.translate(0.0f, 0.12f, 0.0f);
			poseStack.rotateDegrees(Axis.ZP, 20.0f);
		}
	}
}
