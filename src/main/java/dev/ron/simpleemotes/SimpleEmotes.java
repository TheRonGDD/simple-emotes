package dev.ron.simpleemotes;

import dev.ron.simpleemotes.net.EmoteSyncPayload;
import dev.ron.simpleemotes.net.PlayEmotePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.Identifier;

public class SimpleEmotes implements ModInitializer {
	public static final String MOD_ID = "simpleemotes";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(PlayEmotePayload.TYPE, PlayEmotePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(EmoteSyncPayload.TYPE, EmoteSyncPayload.CODEC);
		EmoteServer.init();
	}
}
