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

		private Frame withPivot(float x, float y, float z) {
			return new Frame(this.x, this.y, this.z, rotationX, rotationY, rotationZ, x, y, z);
		}
	}

	private enum Easing {
		LINEAR,
		SINE_IN,
		SINE_IN_OUT,
		SINE_OUT,
		QUADRATIC_OUT,
		CUBIC_IN_OUT,
		CUBIC_OUT
	}

	private record Keyframe(float tick, Frame frame, Easing easingFromPrevious) {}

	private static final float SPIN_PIVOT_X = 0.0f;
	private static final float SPIN_PIVOT_Y = 0.0f;
	private static final float SPIN_PIVOT_Z = 0.0f;

	private static final Frame IDLE = frame(0, 0, 0, 0, 0, 0, 0, 0, 0);
	private static final Frame SPIN_START = spinFrame(0, 0, 0, 0);
	private static final Frame SPIN_8 = spinFrame(-0.008f, 0.010f, 0.008f, 180);
	private static final Frame SPIN_15 = spinFrame(-0.012f, 0.015f, 0.012f, 360);
	private static final Frame SPIN_22 = spinFrame(-0.008f, 0.012f, 0.008f, 540);
	private static final Frame SPIN_30 = spinFrame(-0.005f, 0.010f, 0.006f, 720);

	private static final Frame CATCH_START = spinFrame(-0.005f, 0.010f, 0.006f, 720);
	private static final Frame CATCH_33 = spinFrame(-0.008f, 0.006f, 0.008f, 708);
	private static final Frame INSPECTION_READY = frame(-0.015f, 0.015f, 0.012f, 14, 0, 0, 0, 0, 0);
	private static final Frame LEFT_PROFILE = frame(-0.020f, 0.018f, 0.015f, 12, -45, -12, 0, 0, 0);
	private static final Frame LEFT_HOLD = frame(-0.020f, 0.020f, 0.015f, 14, -48, -14, 0, 0, 0);
	private static final Frame RIGHT_PROFILE = frame(-0.010f, 0.018f, 0.015f, 12, 45, 12, 0, 0, 0);
	private static final Frame RIGHT_HOLD = frame(-0.010f, 0.020f, 0.015f, 14, 48, 14, 0, 0, 0);
	private static final Frame SETTLE_OVERSHOOT = frame(0.002f, -0.003f, 0.0f, -2, -1, 0, 0, 0, 0);

	private static final Keyframe[] SPIN = {
			new Keyframe(0, SPIN_START, Easing.LINEAR),
			new Keyframe(8, SPIN_8, Easing.SINE_IN),
			new Keyframe(15, SPIN_15, Easing.LINEAR),
			new Keyframe(22, SPIN_22, Easing.LINEAR),
			new Keyframe(30, SPIN_30, Easing.CUBIC_OUT)
	};

	private static final Keyframe[] CATCH = {
			new Keyframe(30, CATCH_START, Easing.LINEAR),
			new Keyframe(33, CATCH_33, Easing.QUADRATIC_OUT),
			new Keyframe(38, INSPECTION_READY, Easing.SINE_IN_OUT)
	};

	private static final Keyframe[] INSPECTION = {
			new Keyframe(38, INSPECTION_READY, Easing.LINEAR),
			new Keyframe(45, LEFT_PROFILE, Easing.CUBIC_IN_OUT),
			new Keyframe(58, LEFT_HOLD, Easing.LINEAR),
			new Keyframe(66, RIGHT_PROFILE, Easing.CUBIC_IN_OUT),
			new Keyframe(80, RIGHT_HOLD, Easing.LINEAR)
	};

	private static final Keyframe[] RETURN = {
			new Keyframe(80, RIGHT_HOLD, Easing.LINEAR),
			new Keyframe(87, SETTLE_OVERSHOOT, Easing.QUADRATIC_OUT),
			new Keyframe(90, IDLE, Easing.SINE_OUT)
	};

	public static Frame at(float tick) {
		if (tick <= 0) return IDLE;
		if (tick < 30) return sample(tick, SPIN);
		if (tick <= 38) return sample(tick, CATCH);
		if (tick <= 80) return sample(tick, INSPECTION);
		if (tick < 90) return sample(tick, RETURN);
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
			case SINE_IN -> 1 - (float) Math.cos(t * Math.PI / 2);
			case SINE_IN_OUT -> -((float) Math.cos(Math.PI * t) - 1) / 2;
			case SINE_OUT -> (float) Math.sin(t * Math.PI / 2);
			case QUADRATIC_OUT -> 1 - (1 - t) * (1 - t);
			case CUBIC_IN_OUT -> t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
			case CUBIC_OUT -> 1 - (float) Math.pow(1 - t, 3);
		};
	}

	private static Frame spinFrame(float x, float y, float z, float rotationX) {
		return frame(x, y, z, rotationX, 0, 0, SPIN_PIVOT_X, SPIN_PIVOT_Y, SPIN_PIVOT_Z);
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