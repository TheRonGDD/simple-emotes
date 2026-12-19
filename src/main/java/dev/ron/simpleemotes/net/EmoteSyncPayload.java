package dev.ron.simpleemotes.net;

import dev.ron.simpleemotes.SimpleEmotes;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: player {@code player} is playing {@code emoteId} (empty = stop).
 * {@code elapsedTicks} lets late joiners (who just started tracking) pick up mid-animation.
 */
public record EmoteSyncPayload(UUID player, String emoteId, int elapsedTicks) implements CustomPacketPayload {
	public static final Type<EmoteSyncPayload> TYPE = new Type<>(SimpleEmotes.id("sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EmoteSyncPayload> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, EmoteSyncPayload::player,
			ByteBufCodecs.stringUtf8(32), EmoteSyncPayload::emoteId,
			ByteBufCodecs.VAR_INT, EmoteSyncPayload::elapsedTicks,
			EmoteSyncPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
