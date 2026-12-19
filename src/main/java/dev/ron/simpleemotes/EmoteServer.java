package dev.ron.simpleemotes;

import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ron.simpleemotes.net.EmoteSyncPayload;
import dev.ron.simpleemotes.net.PlayEmotePayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.Arrays;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Authoritative emote state. Relays emotes to everyone tracking the player and
 * cancels them when the player moves, so vanilla-client players using /emote behave too.
 */
public final class EmoteServer {
	private static final int MIN_TICKS_BETWEEN_EMOTES = 5;
	private static final double CANCEL_DISTANCE_SQ = 0.35 * 0.35;

	private record Active(Emote emote, int startTick, Vec3 startPos) {}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();
	private static final Map<UUID, Integer> LAST_REQUEST = new HashMap<>();

	private EmoteServer() {}

	static void init() {
		ServerPlayNetworking.registerGlobalReceiver(PlayEmotePayload.TYPE, (payload, ctx) -> {
			ServerPlayer player = ctx.player();
			// The sender already animates locally; only echo to others.
			if (payload.emoteId().isEmpty()) {
				stop(player, false);
			} else {
				Emote emote = Emote.byId(payload.emoteId());
				if (emote != null) start(player, emote, false);
			}
		});

		EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
			Active active = ACTIVE.get(entity.getUUID());
			if (active == null) return;
			int elapsed = viewer.level().getServer().getTickCount() - active.startTick;
			send(viewer, new EmoteSyncPayload(entity.getUUID(), active.emote.id, elapsed));
		});

		ServerTickEvents.END_SERVER_TICK.register(EmoteServer::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ACTIVE.remove(handler.player.getUUID());
			LAST_REQUEST.remove(handler.player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ACTIVE.clear();
			LAST_REQUEST.clear();
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(
				Commands.literal("emote")
						.then(Commands.literal("list").executes(EmoteServer::listCommand))
						.then(Commands.literal("stop").executes(ctx -> {
							stop(ctx.getSource().getPlayerOrException(), true);
							return 1;
						}))
						.then(Commands.argument("name", StringArgument.word())
								// 26.x only accepts serializable suggestion types; a fixed list is sent to the client.
								.suggests(SuggestLiteralString.suggestLiteral(
										Arrays.stream(Emote.values()).map(e -> e.id).toArray(String[]::new)))
								.executes(EmoteServer::playCommand))));
	}

	private static int listCommand(CommandContext<CommandSourceStack> ctx) {
		String names = Arrays.stream(Emote.values()).map(e -> e.id).collect(Collectors.joining(", "));
		ctx.getSource().sendSuccess(() -> Component.literal("Emotes: " + names), false);
		return 1;
	}

	private static int playCommand(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer player = ctx.getSource().getPlayerOrException();
		String name = StringArgument.getString(ctx, "name");
		Emote emote = Emote.byId(name.toLowerCase());
		if (emote == null) {
			ctx.getSource().sendFailure(Component.literal("Unknown emote '" + name + "'. Try /emote list"));
			return 0;
		}
		// Command-triggered: the issuer's client hasn't started it, so include them.
		start(player, emote, true);
		return 1;
	}

	private static void start(ServerPlayer player, Emote emote, boolean includeSelf) {
		int now = player.level().getServer().getTickCount();
		Integer last = LAST_REQUEST.get(player.getUUID());
		if (last != null && now - last < MIN_TICKS_BETWEEN_EMOTES) return;
		LAST_REQUEST.put(player.getUUID(), now);

		ACTIVE.put(player.getUUID(), new Active(emote, now, player.position()));
		broadcast(player, new EmoteSyncPayload(player.getUUID(), emote.id, 0), includeSelf);
	}

	private static void stop(ServerPlayer player, boolean includeSelf) {
		if (ACTIVE.remove(player.getUUID()) != null) {
			broadcast(player, new EmoteSyncPayload(player.getUUID(), "", 0), includeSelf);
		}
	}

	private static void tick(MinecraftServer server) {
		if (ACTIVE.isEmpty()) return;
		int now = server.getTickCount();
		Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Active> entry = it.next();
			Active active = entry.getValue();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null) {
				it.remove();
				continue;
			}
			if (!active.emote.loop && now - active.startTick > active.emote.duration) {
				it.remove(); // clients expire it on their own
				continue;
			}
			Vec3 pos = player.position();
			double dx = pos.x - active.startPos.x, dz = pos.z - active.startPos.z;
			boolean moved = dx * dx + dz * dz > CANCEL_DISTANCE_SQ;
			if (moved || player.isShiftKeyDown() || player.isSwimming() || player.isFallFlying()
					|| player.isSleeping() || player.isPassenger() || !player.isAlive()) {
				it.remove();
				broadcast(player, new EmoteSyncPayload(player.getUUID(), "", 0), true);
			}
		}
	}

	private static void broadcast(ServerPlayer source, EmoteSyncPayload payload, boolean includeSelf) {
		for (ServerPlayer viewer : PlayerLookup.tracking(source)) {
			if (viewer != source) send(viewer, payload);
		}
		if (includeSelf) send(source, payload);
	}

	private static void send(ServerPlayer target, EmoteSyncPayload payload) {
		// Vanilla clients can't receive our payload; they simply don't see emotes.
		if (ServerPlayNetworking.canSend(target, EmoteSyncPayload.TYPE)) {
			ServerPlayNetworking.send(target, payload);
		}
	}
}
