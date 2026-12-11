package com.blockslinger.client.mixin;

import com.blockslinger.client.BlockslingerClient;
import com.blockslinger.gun.GunItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerItemInHandLayer.class)
abstract class ThirdPersonSpinMixin {
	@Inject(
			method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
			at = @At("HEAD")
	)
	private void blockslinger$setThirdPersonSpinView(
			AvatarRenderState state,
			ItemStackRenderState itemState,
			ItemStack itemStack,
			HumanoidArm arm,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		Minecraft client = Minecraft.getInstance();
		boolean mainHandGun = state.mainArm == arm
				&& itemStack.getItem() instanceof GunItem
				&& client.player != null
				&& client.player.getId() == state.id
				&& BlockslingerClient.isInspectingForEntity(state.id);
		float partialTick = client.player == null ? 0 : state.ageInTicks - client.player.tickCount;
		BlockslingerClient.setSpinView(
				mainHandGun ? BlockslingerClient.SpinView.THIRD_PERSON : BlockslingerClient.SpinView.NONE,
				partialTick
		);
	}

	@Inject(
			method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
			at = @At("RETURN")
	)
	private void blockslinger$clearThirdPersonSpinView(
			AvatarRenderState state,
			ItemStackRenderState itemState,
			ItemStack itemStack,
			HumanoidArm arm,
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			CallbackInfo ci
	) {
		BlockslingerClient.setSpinView(BlockslingerClient.SpinView.NONE, 0);
	}
}
