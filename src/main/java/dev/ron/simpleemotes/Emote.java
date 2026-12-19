package dev.ron.simpleemotes;

import java.util.HashMap;
import java.util.Map;

/** Shared emote catalogue. Server uses id/duration/loop for validation; client owns the animation. */
public enum Emote {
	WAVE("wave", 50, false),
	SALUTE("salute", 45, false),
	CLAP("clap", 50, false),
	PEER("peer", 70, false),
	POINT("point", 40, false),
	BOW("bow", 45, false),
	FACEPALM("facepalm", 50, false),
	SHRUG("shrug", 35, false),
	CHEER("cheer", 50, false),
	THINK("think", 70, false),
	NOD("nod", 30, false),
	HEADSHAKE("headshake", 30, false),
	VICTORY("victory", 45, false),
	CRY("cry", 70, false),
	FLEX("flex", 50, false),
	DANCE("dance", 0, true),
	DISCO("disco", 0, true),
	ROBOT("robot", 0, true);

	private static final Map<String, Emote> BY_ID = new HashMap<>();
	static {
		for (Emote e : values()) BY_ID.put(e.id, e);
	}

	public final String id;
	/** Length in ticks; ignored when {@link #loop} is true. */
	public final int duration;
	/** Looping emotes run until the player moves or picks another. */
	public final boolean loop;

	Emote(String id, int duration, boolean loop) {
		this.id = id;
		this.duration = duration;
		this.loop = loop;
	}

	public static Emote byId(String id) {
		return BY_ID.get(id);
	}

	public String translationKey() {
		return "emote.simpleemotes." + id;
	}
}
