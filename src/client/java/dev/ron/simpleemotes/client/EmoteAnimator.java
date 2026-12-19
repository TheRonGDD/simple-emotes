package dev.ron.simpleemotes.client;

import dev.ron.simpleemotes.Emote;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.util.Mth;

/**
 * Procedural emote poses. Each emote writes absolute part poses into a {@link Rig}; the rig is then
 * blended against the vanilla pose by the fade weight, so emotes ease in and out instead of snapping.
 *
 * Model-space conventions (y points down): arm xRot < 0 raises the arm forward (-PI/2 = straight ahead,
 * -PI = straight up); right-arm zRot > 0 / left-arm zRot < 0 swings the arm outward; right-arm yRot < 0 /
 * left-arm yRot > 0 swings a raised arm inward across the body; head xRot > 0 looks down.
 */
public final class EmoteAnimator {
	private static final float PI = (float) Math.PI;

	private EmoteAnimator() {}

	static final class Pose {
		float x, y, z, xRot, yRot, zRot;

		void from(ModelPart p) {
			x = p.x; y = p.y; z = p.z; xRot = p.xRot; yRot = p.yRot; zRot = p.zRot;
		}

		void set(float x, float y, float z) {
			this.x = x; this.y = y; this.z = z;
		}

		void rot(float xRot, float yRot, float zRot) {
			this.xRot = xRot; this.yRot = yRot; this.zRot = zRot;
		}

		void blendInto(ModelPart p, float w) {
			p.x = Mth.lerp(w, p.x, x);
			p.y = Mth.lerp(w, p.y, y);
			p.z = Mth.lerp(w, p.z, z);
			p.xRot = Mth.lerp(w, p.xRot, xRot);
			p.yRot = Mth.lerp(w, p.yRot, yRot);
			p.zRot = Mth.lerp(w, p.zRot, zRot);
		}
	}

	static final class Rig {
		final Pose head = new Pose(), body = new Pose(), rArm = new Pose(), lArm = new Pose(), rLeg = new Pose(), lLeg = new Pose();
		final Pose[] all = {head, body, rArm, lArm, rLeg, lLeg};

		/** Standing pose for everything but the head, which keeps following the player's look. */
		void neutral() {
			head.set(0, 0, 0);
			body.set(0, 0, 0);
			body.rot(0, 0, 0);
			rArm.set(-5, 2, 0);
			rArm.rot(0, 0, 0.06f);
			lArm.set(5, 2, 0);
			lArm.rot(0, 0, -0.06f);
			rLeg.set(-1.9f, 12, 0);
			rLeg.rot(0, 0, 0);
			lLeg.set(1.9f, 12, 0);
			lLeg.rot(0, 0, 0);
		}

		/**
		 * Rotates the upper body about the hips (not the neck, which is where the body part pivots),
		 * so bows and sways look natural. lean > 0 bends forward; sway tilts sideways.
		 */
		void hipPivot(float lean, float sway) {
			pivot(body, 0, -12, lean, sway);
			pivot(head, 0, -12, lean, sway);
			pivot(rArm, -5, -10, lean, sway);
			pivot(lArm, 5, -10, lean, sway);
		}

		private static void pivot(Pose p, float ox, float oy, float lean, float sway) {
			// Rx(lean) then Rz(sway) applied to the part's offset from the hips at (0,12,0).
			float y1 = oy * Mth.cos(lean);
			float z1 = oy * Mth.sin(lean);
			float x2 = ox * Mth.cos(sway) - y1 * Mth.sin(sway);
			float y2 = ox * Mth.sin(sway) + y1 * Mth.cos(sway);
			p.x += x2 - ox;
			p.y += (12 + y2) - (12 + oy);
			p.z += z1;
			p.xRot += lean;
			p.zRot += sway;
		}

		/** Shift the whole body vertically (negative = up). */
		void bob(float dy) {
			for (Pose p : all) p.y += dy;
		}

		void upperBob(float dy) {
			head.y += dy; body.y += dy; rArm.y += dy; lArm.y += dy;
		}
	}

	private static final Rig RIG = new Rig();

	public static void apply(PlayerModel model, Emote emote, float t, float weight) {
		Rig r = RIG;
		r.head.from(model.head);
		r.body.from(model.body);
		r.rArm.from(model.rightArm);
		r.lArm.from(model.leftArm);
		r.rLeg.from(model.rightLeg);
		r.lLeg.from(model.leftLeg);
		r.neutral();

		pose(r, emote, t);

		float w = Math.clamp(weight, 0f, 1f);
		r.head.blendInto(model.head, w);
		r.body.blendInto(model.body, w);
		r.rArm.blendInto(model.rightArm, w);
		r.lArm.blendInto(model.leftArm, w);
		r.rLeg.blendInto(model.rightLeg, w);
		r.lLeg.blendInto(model.leftLeg, w);
	}

	/** 0 -> 1 over [a,b], held, then 1 -> 0 over [c,d]; smoothed. */
	private static float envelope(float t, float a, float b, float c, float d) {
		float in = smooth((t - a) / (b - a));
		float out = 1f - smooth((t - c) / (d - c));
		return Math.min(in, out);
	}

	private static float smooth(float x) {
		x = Math.clamp(x, 0f, 1f);
		return x * x * (3f - 2f * x);
	}

	private static float sin(float v) {
		return Mth.sin(v);
	}

	private static void handOnHip(Pose arm, boolean left) {
		float s = left ? -1 : 1;
		arm.rot(0.25f, 0, s * 0.5f);
	}

	private static void pose(Rig r, Emote emote, float t) {
		switch (emote) {
			case WAVE -> {
				r.rArm.rot(-0.15f, 0, 2.5f + 0.38f * sin(t * 0.55f));
				r.head.zRot = 0.06f * sin(t * 0.55f);
				r.hipPivot(0, -0.04f);
			}
			case SALUTE -> {
				float k = smooth(t / 6f);
				r.rArm.rot(-2.4f * k, -0.7f * k, 0.06f);
				r.head.rot(-0.05f, 0, 0);
				r.body.xRot = -0.04f;
				r.rLeg.x = -1.2f;
				r.lLeg.x = 1.2f;
			}
			case CLAP -> {
				float c = 0.5f + 0.5f * Mth.cos(t * 0.9f);
				r.rArm.rot(-1.15f, Mth.lerp(c, 0.2f, -0.36f), 0);
				r.lArm.rot(-1.15f, Mth.lerp(c, -0.2f, 0.36f), 0);
				r.head.xRot = 0.05f + 0.06f * c;
			}
			case PEER -> {
				float yaw = 0.85f * sin(t * (2 * PI / 55f));
				r.head.rot(-0.12f, yaw, 0);
				r.body.yRot = yaw * 0.25f;
				r.rArm.rot(-2.55f, -0.45f + yaw * 0.6f, 0);
				r.lArm.zRot = -0.12f;
			}
			case POINT -> {
				float jab = 0.12f * Math.max(0f, sin(t * 0.5f));
				r.rArm.rot(-1.65f - jab, -0.1f, 0);
				handOnHip(r.lArm, true);
				r.head.rot(-0.05f, -0.1f, 0);
			}
			case BOW -> {
				float k = envelope(t, 2, 12, 30, 41);
				r.rArm.rot(-0.7f * k, -0.6f * k, 0.06f);
				r.lArm.rot(0.5f * k, 0, -0.06f);
				r.head.rot(0.25f * k, 0, 0);
				r.hipPivot(0.75f * k, 0);
			}
			case FACEPALM -> {
				float k = smooth((t - 2) / 8f);
				r.rArm.rot(-2.2f * k, -0.68f * k, 0.06f);
				r.lArm.zRot = -0.1f;
				r.head.rot(0.35f * k, 0.12f * k * sin(t * 0.5f), 0);
				r.hipPivot(0.15f * k, 0);
			}
			case SHRUG -> {
				float k = envelope(t, 0, 7, 24, 33);
				r.rArm.rot(-0.5f * k, -0.25f * k, 0.6f * k);
				r.lArm.rot(-0.5f * k, 0.25f * k, -0.6f * k);
				r.rArm.y -= 1.2f * k;
				r.lArm.y -= 1.2f * k;
				r.head.rot(0, 0, 0.22f * k);
			}
			case CHEER -> {
				float p = 0.2f * sin(t * 0.7f);
				r.rArm.rot(-0.15f, 0, 2.75f + p);
				r.lArm.rot(-0.15f, 0, -2.75f + p);
				r.head.rot(-0.35f, 0, 0);
				r.bob(-1.6f * Math.abs(sin(t * 0.35f)));
			}
			case THINK -> {
				float k = smooth(t / 8f);
				r.rArm.rot(-1.98f * k + 0.05f * sin(t * 0.4f), -0.82f * k, 0.06f);
				r.lArm.rot(-0.85f * k, 0.75f * k, -0.06f);
				r.head.rot(-0.2f * k, 0.15f * sin(t * 0.06f), 0.15f * k);
			}
			case NOD -> {
				float decay = 1f - t / 30f;
				r.head.rot(0.1f + 0.35f * decay * Math.max(0f, sin(t * 0.6f)), 0, 0);
			}
			case HEADSHAKE -> {
				float decay = 1f - t / 34f;
				r.head.rot(0.1f, 0.5f * decay * sin(t * 0.6f), 0);
			}
			case VICTORY -> {
				float pump = Math.max(0f, sin(t * 0.6f));
				r.rArm.rot(-2.45f - 0.6f * pump, -0.1f, 0.15f);
				handOnHip(r.lArm, true);
				r.head.rot(-0.2f, 0, 0);
				r.bob(-0.6f * pump);
			}
			case CRY -> {
				float k = smooth(t / 8f);
				float sob = sin(t * 1.3f);
				r.rArm.rot(-2.1f * k, -0.72f * k, 0);
				r.lArm.rot(-2.1f * k, 0.72f * k, 0);
				r.head.rot((0.45f + 0.06f * sob) * k, 0, 0.05f * sob);
				r.hipPivot(0.25f * k, 0);
				r.upperBob(0.3f * sob * k);
			}
			case FLEX -> {
				float pulse = 0.15f * sin(t * 0.5f);
				r.rArm.rot(-0.25f, 0, 2.15f + pulse);
				r.lArm.rot(-0.25f, 0, -2.15f - pulse);
				r.body.xRot = -0.08f;
				r.head.rot(-0.1f, 0, 0);
				r.rLeg.x = -2.6f;
				r.lLeg.x = 2.6f;
			}
			case DANCE -> {
				float w = t * 0.32f;
				float s = sin(w);
				r.rArm.rot(-0.3f + 0.9f * s, 0, 0.35f);
				r.lArm.rot(-0.3f - 0.9f * s, 0, -0.35f);
				r.rLeg.xRot = 0.25f * s;
				r.lLeg.xRot = -0.25f * s;
				r.head.rot(0.12f * sin(2 * w), 0, -0.12f * s);
				r.hipPivot(0, 0.12f * s);
				r.bob(-0.9f * Math.abs(s));
			}
			case DISCO -> {
				float p = sin(t * (2 * PI / 24f));
				float u = 0.5f + 0.5f * p;
				r.rArm.rot(-0.35f, -0.2f * (1 - u), Mth.lerp(u, -0.45f, 2.55f));
				handOnHip(r.lArm, true);
				r.head.rot(-0.1f * u, -0.25f * p, 0.12f * p);
				r.rLeg.zRot = 0.15f * u;
				r.hipPivot(0, 0.1f * p);
			}
			case ROBOT -> {
				// rArmX, lArmX, headY, bodyY per beat; snap quickly then hold, like a stiff robot.
				float[][] beats = {
						{-1.57f, 0f, 0.6f, 0.15f},
						{-1.57f, -1.57f, 0f, 0f},
						{0f, -1.57f, -0.6f, -0.15f},
						{-0.8f, -0.8f, 0f, 0f},
				};
				int beatLen = 10;
				int i = (int) (t / beatLen) % beats.length;
				int prev = (i + beats.length - 1) % beats.length;
				float k = smooth((t % beatLen) / 3f);
				float[] a = beats[prev], b = beats[i];
				r.rArm.rot(Mth.lerp(k, a[0], b[0]), 0, 0);
				r.lArm.rot(Mth.lerp(k, a[1], b[1]), 0, 0);
				r.head.rot(0, Mth.lerp(k, a[2], b[2]), 0);
				r.body.yRot = Mth.lerp(k, a[3], b[3]);
				r.bob(-0.5f * (1 - k));
			}
		}
	}
}
