package com.blockslinger.client.mixin;

import com.blockslinger.client.BlockslingerClient;
import com.blockslinger.client.GunSpinAnimation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.joml.Quaternionf;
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
		BlockslingerClient.SpinView view = BlockslingerClient.getSpinView();
		if (view == BlockslingerClient.SpinView.NONE) return;

		GunSpinAnimation.Frame frame = BlockslingerClient.getInspectionFrame();
		if (frame == null) return;
		if (view == BlockslingerClient.SpinView.THIRD_PERSON) {
			frame = frame.scaledForThirdPerson();
		}

		poseStack.translate(frame.x(), frame.y(), frame.z());
		Quaternionf rotation = new Quaternionf().rotationZYX(
				(float) Math.toRadians(frame.rotationZ()),
				(float) Math.toRadians(frame.rotationY()),
				(float) Math.toRadians(frame.rotationX())
		);
		poseStack.rotateAround(rotation, frame.pivotX(), frame.pivotY(), frame.pivotZ());
	}
}