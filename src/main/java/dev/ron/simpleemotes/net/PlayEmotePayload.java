package dev.ron.simpleemotes.net;

import dev.ron.simpleemotes.SimpleEmotes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "I started emote X" (empty id = stop). */
public record PlayEmotePayload(String emoteId) implements CustomPacketPayload {
	public static final Type<PlayEmotePayload> TYPE = new Type<>(SimpleEmotes.id("play"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlayEmotePayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.stringUtf8(32), PlayEmotePayload::emoteId, PlayEmotePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
