package dev.ron.simpleemotes.client;

import dev.ron.simpleemotes.Emote;
import dev.ron.simpleemotes.net.PlayEmotePayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client-side registry of who is emoting, plus local-player controls (camera, cancel on input). */
public final class EmoteClient {
	public static final float FADE_TICKS = 4f;
	public static final Logger LOG = LoggerFactory.getLogger("simpleemotes");
	/** Set on each local start so the renderer logs once that it actually posed the model. */
	public static volatile boolean logNextRender;

	public static final class Active {
		public final Emote emote;
		final long startTick;
		long stopTick = -1;

		Active(Emote emote, long startTick) {
			this.emote = emote;
			this.startTick = startTick;
		}
	}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();
	private static long ticks;
	private static CameraType cameraBeforeEmote;
	private static boolean warnedNoServer;

	private EmoteClient() {}

	public static Active get(UUID player) {
		return ACTIVE.get(player);
	}

	/** Elapsed ticks including partial tick. */
	public static float elapsed(Active a, float partialTick) {
		return (ticks - a.startTick) + partialTick;
	}

	/** 0..1 blend between the vanilla pose and the emote pose. */
	public static float weight(Active a, float partialTick) {
		float t = elapsed(a, partialTick);
		float w = smooth(t / FADE_TICKS);
		if (!a.emote.loop) w *= smooth((a.emote.duration - t) / FADE_TICKS);
		if (a.stopTick >= 0) w *= smooth(1f - ((ticks - a.stopTick) + partialTick) / FADE_TICKS);
		return w;
	}

	private static float smooth(float x) {
		x = Math.max(0f, Math.min(1f, x));
		return x * x * (3f - 2f * x);
	}

	// ---- local player ----

	public static void playLocal(Emote emote) {
		LOG.info("[emote] picked {} (server has mod: {})", emote.id, ClientPlayNetworking.canSend(PlayEmotePayload.TYPE));
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) return;
		start(player.getUUID(), emote, 0);
		if (ClientPlayNetworking.canSend(PlayEmotePayload.TYPE)) {
			ClientPlayNetworking.send(new PlayEmotePayload(emote.id));
		} else if (!warnedNoServer) {
			warnedNoServer = true;
			player.sendOverlayMessage(Component.translatable("simpleemotes.no_server"));
		}
	}

	public static void stopLocal() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Active a = ACTIVE.get(mc.player.getUUID());
		if (a == null || a.stopTick >= 0) return;
		stop(mc.player.getUUID());
		if (ClientPlayNetworking.canSend(PlayEmotePayload.TYPE)) {
			ClientPlayNetworking.send(new PlayEmotePayload(""));
		}
	}

	// ---- shared ----

	public static void start(UUID player, Emote emote, int elapsedTicks) {
		ACTIVE.put(player, new Active(emote, ticks - elapsedTicks));
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && player.equals(mc.player.getUUID())) {
			resetInputBaseline(mc);
			logNextRender = true;
			LOG.info("[emote] started {} for local player, camera {}", emote.id, mc.options.getCameraType());
			// Like Bedrock: swap to a front-facing camera so you can see yourself emote.
			Options options = mc.options;
			if (options.getCameraType() == CameraType.FIRST_PERSON) {
				cameraBeforeEmote = CameraType.FIRST_PERSON;
				options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			}
		}
	}

	public static void stop(UUID player) {
		Active a = ACTIVE.get(player);
		Minecraft mc = Minecraft.getInstance();
		if (a != null && mc.player != null && player.equals(mc.player.getUUID())) {
			LOG.info("[emote] stop requested for local {}", a.emote.id);
		}
		if (a != null && a.stopTick < 0) a.stopTick = ticks;
	}

	public static void clear() {
		ACTIVE.clear();
		cameraBeforeEmote = null;
		warnedNoServer = false;
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null) return;
		ticks++;

		LocalPlayer self = mc.player;
		if (self != null) {
			Active mine = ACTIVE.get(self.getUUID());
			if (mine != null && mine.stopTick < 0 && wantsToMove(mc, self) && ticks - mine.startTick > 2) {
				LOG.info("[emote] cancelled by input: {}", cancelReason(mc, self));
				stopLocal();
			}
		}

		Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Active> e = it.next();
			Active a = e.getValue();
			boolean expired = !a.emote.loop && ticks - a.startTick > a.emote.duration;
			boolean faded = a.stopTick >= 0 && ticks - a.stopTick > FADE_TICKS;
			if (expired || faded) {
				it.remove();
				if (self != null && e.getKey().equals(self.getUUID())) {
					LOG.info("[emote] {} ended ({})", a.emote.id, expired ? "finished" : "stopped");
					restoreCamera(mc);
				}
			}
		}
	}

	private static int prevHurt;

	/**
	 * Only movement (and taking a hit) cancels, like Bedrock. Attack/use are deliberately ignored:
	 * autoclicker mods and the click that picked the emote would otherwise cancel it instantly.
	 */
	private static boolean wantsToMove(Minecraft mc, LocalPlayer self) {
		Options o = mc.options;
		boolean newHit = self.hurtTime > prevHurt;
		prevHurt = self.hurtTime;
		return newHit
				|| o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown()
				|| o.keyJump.isDown() || o.keyShift.isDown();
	}

	private static String cancelReason(Minecraft mc, LocalPlayer self) {
		Options o = mc.options;
		StringBuilder sb = new StringBuilder();
		if (o.keyUp.isDown()) sb.append("forward ");
		if (o.keyDown.isDown()) sb.append("back ");
		if (o.keyLeft.isDown()) sb.append("left ");
		if (o.keyRight.isDown()) sb.append("right ");
		if (o.keyJump.isDown()) sb.append("jump ");
		if (o.keyShift.isDown()) sb.append("sneak ");
		if (sb.isEmpty()) sb.append("took damage (hurtTime=").append(self.hurtTime).append(")");
		return sb.toString().trim();
	}

	private static void resetInputBaseline(Minecraft mc) {
		prevHurt = mc.player != null ? mc.player.hurtTime : 0;
	}

	private static void restoreCamera(Minecraft mc) {
		// Only undo our own change; respect it if the player picked another view mid-emote.
		if (cameraBeforeEmote != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
			mc.options.setCameraType(cameraBeforeEmote);
		}
		cameraBeforeEmote = null;
	}
}
