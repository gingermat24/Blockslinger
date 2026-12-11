package com.blockslinger.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.blockslinger.Blockslinger;

public final class Payloads {
	/** Client -> server: aim state changed. */
	public record Aim(boolean aiming) implements CustomPacketPayload {
		public static final Type<Aim> TYPE = new Type<>(Blockslinger.id("aim"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Aim> CODEC =
				StreamCodec.composite(ByteBufCodecs.BOOL, Aim::aiming, Aim::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server -> client: aim state for a tracked player's held-gun pose. */
	public record AimState(int entityId, boolean aiming) implements CustomPacketPayload {
		public static final Type<AimState> TYPE = new Type<>(Blockslinger.id("aim_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, AimState> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, AimState::entityId,
						ByteBufCodecs.BOOL, AimState::aiming, AimState::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client -> server: trigger held. fresh = trigger was just pulled this tick. */
	public record Fire(boolean fresh) implements CustomPacketPayload {
		public static final Type<Fire> TYPE = new Type<>(Blockslinger.id("fire"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fire> CODEC =
				StreamCodec.composite(ByteBufCodecs.BOOL, Fire::fresh, Fire::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client -> server: reload key pressed. */
	public record Reload() implements CustomPacketPayload {
		public static final Reload INSTANCE = new Reload();
		public static final Type<Reload> TYPE = new Type<>(Blockslinger.id("reload"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Reload> CODEC = StreamCodec.unit(INSTANCE);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client -> server: request a gun inspection flourish. */
	public record Inspect() implements CustomPacketPayload {
		public static final Inspect INSTANCE = new Inspect();
		public static final Type<Inspect> TYPE = new Type<>(Blockslinger.id("inspect"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Inspect> CODEC = StreamCodec.unit(INSTANCE);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server -> client: kick the camera. */
	public record Recoil(float pitch, float yaw) implements CustomPacketPayload {
		public static final Type<Recoil> TYPE = new Type<>(Blockslinger.id("recoil"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Recoil> CODEC =
				StreamCodec.composite(ByteBufCodecs.FLOAT, Recoil::pitch, ByteBufCodecs.FLOAT, Recoil::yaw, Recoil::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void registerCommon() {
		PayloadTypeRegistry.serverboundPlay().register(Aim.TYPE, Aim.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Fire.TYPE, Fire.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Reload.TYPE, Reload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Inspect.TYPE, Inspect.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Recoil.TYPE, Recoil.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AimState.TYPE, AimState.CODEC);
	}

	private Payloads() {}
}
