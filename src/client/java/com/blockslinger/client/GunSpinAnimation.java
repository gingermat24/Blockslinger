package com.blockslinger.client;

public final class GunSpinAnimation {
	public record Frame(
			float x, float y, float z,
			float rotationX, float rotationY, float rotationZ,
			float pivotX, float pivotY, float pivotZ
	) {
		public Frame scaledForThirdPerson() {
			return new Frame(
					x * 0.35f,
					y * 0.35f,
					z * 0.35f,
					rotationX,
					rotationY * 0.5f,
					rotationZ * 0.5f,
					pivotX,
					pivotY,
					pivotZ
			);
		}

	}

	private enum Easing {
		LINEAR,
		SINE_IN_OUT,
		SINE_OUT,
		QUADRATIC_OUT,
		CUBIC_IN_OUT,
		CUBIC_OUT
	}

	private record Keyframe(float tick, Frame frame, Easing easingFromPrevious) {}

	private static final Frame IDLE = frame(0, 0, 0, 0, 0, 0, 0, 0, 0);
	private static final Frame INSPECTION_READY = frame(-0.015f, 0.015f, 0.012f, 14, 0, 0, 0, 0, 0);
	private static final Frame LEFT_PROFILE = frame(-0.020f, 0.018f, 0.015f, 12, -45, -12, 0, 0, 0);
	private static final Frame LEFT_HOLD = frame(-0.020f, 0.020f, 0.015f, 14, -48, -14, 0, 0, 0);
	private static final Frame RIGHT_PROFILE = frame(-0.010f, 0.018f, 0.015f, 12, 45, 12, 0, 0, 0);
	private static final Frame RIGHT_HOLD = frame(-0.010f, 0.020f, 0.015f, 14, 48, 14, 0, 0, 0);
	private static final Frame SETTLE_OVERSHOOT = frame(0.002f, -0.003f, 0.0f, -2, -1, 0, 0, 0, 0);

	private static final Keyframe[] INSPECTION = {
			new Keyframe(0, INSPECTION_READY, Easing.LINEAR),
			new Keyframe(7, LEFT_PROFILE, Easing.CUBIC_IN_OUT),
			new Keyframe(20, LEFT_HOLD, Easing.LINEAR),
			new Keyframe(28, RIGHT_PROFILE, Easing.CUBIC_IN_OUT),
			new Keyframe(42, RIGHT_HOLD, Easing.LINEAR)
	};

	private static final Keyframe[] RETURN = {
			new Keyframe(42, RIGHT_HOLD, Easing.LINEAR),
			new Keyframe(49, SETTLE_OVERSHOOT, Easing.QUADRATIC_OUT),
			new Keyframe(52, IDLE, Easing.SINE_OUT)
	};

	public static Frame at(float tick) {
		if (tick <= 0) return INSPECTION_READY;
		if (tick < 42) return sample(tick, INSPECTION);
		if (tick < 52) return sample(tick, RETURN);
		return IDLE;
	}

	private static Frame sample(float tick, Keyframe[] keyframes) {
		for (int i = 1; i < keyframes.length; i++) {
			Keyframe next = keyframes[i];
			if (tick <= next.tick()) {
				Keyframe previous = keyframes[i - 1];
				float span = next.tick() - previous.tick();
				float progress = span <= 0f ? 1f : (tick - previous.tick()) / span;
				return interpolate(previous.frame(), next.frame(), ease(progress, next.easingFromPrevious()));
			}
		}
		return keyframes[keyframes.length - 1].frame();
	}

	private static Frame interpolate(Frame from, Frame to, float progress) {
		return new Frame(
				lerp(from.x(), to.x(), progress),
				lerp(from.y(), to.y(), progress),
				lerp(from.z(), to.z(), progress),
				lerp(from.rotationX(), to.rotationX(), progress),
				lerp(from.rotationY(), to.rotationY(), progress),
				lerp(from.rotationZ(), to.rotationZ(), progress),
				lerp(from.pivotX(), to.pivotX(), progress),
				lerp(from.pivotY(), to.pivotY(), progress),
				lerp(from.pivotZ(), to.pivotZ(), progress)
		);
	}

	private static float ease(float progress, Easing easing) {
		float t = clamp(progress);
		return switch (easing) {
			case LINEAR -> t;
			case SINE_IN_OUT -> -((float) Math.cos(Math.PI * t) - 1) / 2;
			case SINE_OUT -> (float) Math.sin(t * Math.PI / 2);
			case QUADRATIC_OUT -> 1 - (1 - t) * (1 - t);
			case CUBIC_IN_OUT -> t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
			case CUBIC_OUT -> 1 - (float) Math.pow(1 - t, 3);
		};
	}

	private static Frame frame(
			float x, float y, float z,
			float rotationX, float rotationY, float rotationZ,
			float pivotX, float pivotY, float pivotZ
	) {
		return new Frame(x, y, z, rotationX, rotationY, rotationZ, pivotX, pivotY, pivotZ);
	}

	private static float lerp(float from, float to, float progress) {
		return from + (to - from) * progress;
	}

	private static float clamp(float value) {
		return Math.max(0, Math.min(1, value));
	}

	private GunSpinAnimation() {}
}