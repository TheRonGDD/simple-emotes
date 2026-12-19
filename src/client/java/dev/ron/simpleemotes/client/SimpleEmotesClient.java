package dev.ron.simpleemotes.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ron.simpleemotes.Emote;
import dev.ron.simpleemotes.SimpleEmotes;
import dev.ron.simpleemotes.client.screen.EmoteWheelScreen;
import dev.ron.simpleemotes.net.EmoteSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public class SimpleEmotesClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(SimpleEmotes.id("emotes"));
	public static KeyMapping wheelKey;

	@Override
	public void onInitializeClient() {
		wheelKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.simpleemotes.wheel", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY));

		ClientPlayNetworking.registerGlobalReceiver(EmoteSyncPayload.TYPE, (payload, ctx) -> {
			if (payload.emoteId().isEmpty()) {
				EmoteClient.stop(payload.player());
			} else {
				Emote emote = Emote.byId(payload.emoteId());
				if (emote != null) EmoteClient.start(payload.player(), emote, payload.elapsedTicks());
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			EmoteClient.tick(mc);
			while (wheelKey.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) {
					mc.gui.setScreen(new EmoteWheelScreen(wheelKey));
				}
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> EmoteClient.clear());
	}
}
