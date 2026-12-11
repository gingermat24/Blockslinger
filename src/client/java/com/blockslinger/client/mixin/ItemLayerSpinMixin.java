package com.blockslinger.client.mixin;

import com.blockslinger.client.BlockslingerClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.LayerRenderState.class)
abstract class ItemLayerSpinMixin {
	@Inject(
			method = "submit",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;applyTransform(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;)V",
					shift = At.Shift.AFTER
			)
	)
	private void blockslinger$spinAroundGrip(
			PoseStack poseStack,
			SubmitNodeCollector submitNodeCollector,
			int packedLight,
			int packedOverlay,
			int flags,
			CallbackInfo ci
	) {
		if (!BlockslingerClient.isSpinningGunSubmission()) return;

		float rotation = BlockslingerClient.getSpinRotationDegrees();
		if (rotation > 0.0f) {
			poseStack.translate(0.0f, -0.25f, 0.30f);
			poseStack.rotateDegrees(Axis.YP, rotation);
			poseStack.translate(0.0f, 0.25f, -0.30f);
		}
	}
}
