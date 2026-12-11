package com.blockslinger.client.mixin;

import com.blockslinger.client.BlockslingerClient;
import com.blockslinger.client.GunSpinAnimation;
import com.blockslinger.gun.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class AimArmPoseMixin {
	@Shadow @Final public ModelPart rightArm;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void blockslinger$raiseAimingArm(HumanoidRenderState state, CallbackInfo ci) {
		if (!(state instanceof AvatarRenderState playerState)
				|| !(state.getMainHandItemStack().getItem() instanceof GunItem)) return;

		if (BlockslingerClient.isAiming(playerState.id)) {
			rightArm.xRot = -1.45f;
			rightArm.yRot = -0.12f;
			rightArm.zRot = -0.08f;
			return;
		}

		if (BlockslingerClient.isInspectingForEntity(playerState.id)) {
			LocalPlayer player = Minecraft.getInstance().player;
			if (player == null) return;
			GunSpinAnimation.Frame frame = BlockslingerClient.getInspectionFrame(playerState.ageInTicks - player.tickCount);
			if (frame == null) return;

			frame = frame.scaledForThirdPerson();
			rightArm.xRot = -1.15f + (float) Math.toRadians(frame.rotationZ() * 0.25f);
			rightArm.yRot = (float) Math.toRadians(frame.rotationY() * 0.35f);
			rightArm.zRot = -0.15f;
		}
	}
}
