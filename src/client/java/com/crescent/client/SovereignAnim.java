package com.crescent.client;

import com.crescent.entity.EclipseSovereign;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Hand-made animation for all 82 joints of the Eclipse Sovereign. Every value is added to the resting pose. */
final class SovereignAnim {
	private static final String[] FINGERS = {"0", "1", "2"};
	private final Map<String, ModelPart> parts;

	SovereignAnim(Map<String, ModelPart> parts) { this.parts = parts; }

	/** x: positive leans a torso forward or swings a limb back. y: positive turns right. z: positive lifts the right side outward. */
	private void add(String part, float x, float y, float z) {
		ModelPart p = parts.get(part);
		if (p == null) return;
		p.xRot += x;
		p.yRot += y;
		p.zRot += z;
	}

	/** 0 before a, 1 after b, smooth between. */
	private static float ease(float t, float a, float b) {
		float k = Math.clamp((t - a) / (b - a), 0, 1);
		return k * k * (3 - 2 * k);
	}

	/** Rises from a to b, holds, and falls from c to d. */
	private static float hold(float t, float a, float b, float c, float d) { return ease(t, a, b) * (1 - ease(t, c, d)); }

	private void sink(float pixels) {
		for (String n : new String[] {"pelvis", "thigh_r", "thigh_l"}) parts.get(n).y += pixels;
	}

	/** Bends every leg joint together so that the feet stay on the ground. */
	private void crouch(float c) {
		sink(12 * c);
		for (String s : new String[] {"r", "l"}) {
			add("thigh_" + s, -0.52F * c, 0, 0);
			add("shin_" + s, 0.96F * c, 0, 0);
			add("ankle_" + s, -0.52F * c, 0, 0);
			add("foot_" + s, 0.09F * c, 0, 0);
		}
	}

	private void lean(float v) { add("spine1", v * 0.3F, 0, 0); add("spine2", v * 0.35F, 0, 0); add("chest", v * 0.35F, 0, 0); }

	private void twist(float v) { add("pelvis", 0, v * 0.2F, 0); add("spine1", 0, v * 0.25F, 0); add("spine2", 0, v * 0.25F, 0); add("chest", 0, v * 0.3F, 0); }

	private void neck(float x, float y) { add("neck1", x * 0.3F, y * 0.3F, 0); add("neck2", x * 0.3F, y * 0.3F, 0); add("head", x * 0.4F, y * 0.4F, 0); }

	/** out: away from the body. bend: positive folds the elbow. */
	private void arm(String s, float x, float out, float bend) {
		float m = s.equals("r") ? 1 : -1;
		add("arm_" + s, x, 0, out * m);
		add("pauldron_" + s, x * 0.12F, 0, out * m * 0.35F);
		add("fore_" + s, -bend, 0, 0);
	}

	/** Positive closes the claws, negative spreads them. */
	private void claws(String s, float c) {
		float m = s.equals("r") ? -1 : 1;
		for (String f : FINGERS) { add("fin" + f + "_" + s, 0, 0, m * c * 0.6F); add("tip" + f + "_" + s, 0, 0, m * c); }
		add("thumb_" + s, 0, 0, -m * c * 0.4F);
		add("thumbtip_" + s, 0, 0, -m * c * 0.5F);
	}

	/** open: 0 folded, 1 fully spread. beat: the flapping angle. */
	private void wings(float open, float beat, float t) {
		for (String s : new String[] {"r", "l"}) {
			float m = s.equals("r") ? 1 : -1;
			add("wing_" + s, 0, m * open * 0.25F, m * (open * 0.35F + beat));
			add("wingb_" + s, 0, 0, m * (open * 0.72F + beat * 0.6F + Mth.sin(t * 0.06F) * 0.04F));
			add("wingc_" + s, 0, 0, m * (open * 0.65F + beat * 0.8F + Mth.sin(t * 0.06F - 0.6F) * 0.06F));
		}
	}

	private void tail(float t, float sway, float curl, float lift) {
		for (int i = 0; i < 7; i++) add("tail" + i, Mth.sin(t * 0.07F - i * 0.5F) * 0.05F - lift / 7, Mth.sin(t * 0.09F - i * 0.55F) * (0.05F + i * 0.016F) * sway + curl / 7, 0);
		add("tailtip", 0, Mth.sin(t * 0.09F - 4) * 0.2F * sway, Mth.sin(t * 0.11F) * 0.2F);
	}

	void apply(CrescentRenderState s) {
		float t = s.ageInTicks, breathe = Mth.sin(t * 0.055F), rage = s.phase == 3 ? 1 : 0;
		float speed = Math.min(1, s.walkAnimationSpeed * 1.6F) * (s.move == EclipseSovereign.Move.IDLE ? 1 : 0.2F), w = s.walkAnimationPos * 0.36F;
		float m = s.moveTime;
		float look = s.move == EclipseSovereign.Move.IDLE || s.move == EclipseSovereign.Move.BREATH ? 1 : 0.4F;
		float open = 0.06F + (s.phase - 1) * 0.16F, beat = breathe * 0.03F, sway = 1, curl = 0, lift = 0, jaw = 0.04F + Math.max(0, breathe) * 0.05F + rage * 0.12F;

		if (s.death > 0) { die(s, t); return; }

		// ---- breathing and the walk
		neck(s.xRot * Mth.DEG_TO_RAD * look, s.yRot * Mth.DEG_TO_RAD * look);
		add("chest", breathe * 0.025F, 0, 0);
		add("neck1", -breathe * 0.03F, 0, 0);
		for (int i = 0; i < 4; i++) add("crest" + i, Mth.sin(t * 0.08F - i * 0.5F) * 0.05F - rage * 0.2F, 0, 0);
		for (String side : new String[] {"r", "l"}) {
			float k = side.equals("r") ? 1 : -1, step = Mth.cos(w) * k, up = Math.max(0, Mth.sin(w) * -k);
			add("thigh_" + side, step * 0.55F * speed - up * 0.35F * speed, 0, 0);
			add("shin_" + side, up * 0.75F * speed, 0, 0);
			add("ankle_" + side, -up * 0.35F * speed - step * 0.12F * speed, 0, 0);
			add("foot_" + side, -step * 0.3F * speed + up * 0.25F * speed, 0, 0);
			for (int i = 0; i < 3; i++) add("toe" + i + "_" + side, -up * 0.3F * speed, 0, 0);
			arm(side, -step * 0.42F * speed, 0.05F + breathe * 0.02F, speed * 0.15F + Math.max(0, -step) * 0.25F * speed);
			claws(side, Mth.sin(t * 0.05F + k) * 0.10F);
			add("tasset_" + side, -Math.max(0, up) * 0.3F * speed, 0, k * speed * 0.06F);
			add("hand_" + side, breathe * 0.04F, 0, 0);
		}
		add("pelvis", speed * 0.06F, Mth.cos(w) * 0.13F * speed, Mth.sin(w) * 0.06F * speed);
		twist(-Mth.cos(w) * 0.22F * speed);
		sink(-Math.abs(Mth.sin(w)) * 1.6F * speed);

		// ---- a quick jab when something stands at its feet
		if (s.attack > 0) { float h = Mth.sin(s.attack * Mth.PI); arm("r", -1.3F * h, 0.2F * h, 0.4F * h); twist(-0.35F * h); lean(0.25F * h); }

		switch (s.move) {
			case RISE -> {
				float up = ease(m, 0, 44), roar = hold(m, 42, 50, 60, 70);
				sink(100 * (1 - up));
				lean(0.7F * (1 - ease(m, 30, 48)) - 0.35F * roar);
				neck(0.5F * (1 - ease(m, 30, 46)) - 0.7F * roar, 0);
				for (String a : new String[] {"r", "l"}) { arm(a, -2.2F * (1 - ease(m, 24, 46)), 0.9F * roar, 0.2F); claws(a, -0.4F * roar); }
				open += roar; jaw += roar * 0.7F;
			}
			case ROAR, METEORS -> {
				float wind = hold(m, 0, 12, 16, 24), out = hold(m, 16, 24, s.move.length - 14, s.move.length), shake = out * Mth.sin(t * 1.9F) * 0.03F;
				crouch(wind * 0.6F);
				lean(wind * 0.6F - out * 0.5F);
				neck(wind * 0.6F - out * 0.75F, shake * 3);
				for (String a : new String[] {"r", "l"}) { arm(a, -0.5F * wind - 0.55F * out + shake, 1.05F * out - 0.15F * wind, 0.9F * wind + 0.15F * out); claws(a, 0.5F * wind - 0.55F * out); }
				open = Math.max(open, out); beat += out * Mth.sin(t * 0.45F) * 0.16F; jaw += out * 0.85F; sway += out * 2; lift = out * 0.5F;
			}
			case CLEAVE -> {
				float back = hold(m, 0, 9, 10, 15), hit = hold(m, 10, 15, 20, 30);
				twist(1.0F * back - 1.15F * hit);
				lean(-0.12F * back + 0.4F * hit);
				crouch(0.25F * back + 0.3F * hit);
				arm("r", -1.5F * back - 1.35F * hit, 1.15F * back - 0.35F * hit, 0.5F * back - 0.25F * hit);
				arm("l", 0.5F * back + 0.6F * hit, 0.35F * (back + hit), 0.5F * back);
				claws("r", -0.55F * back + 0.15F * hit);
				neck(0.05F * hit, 0.5F * hit - 0.6F * back);
				jaw += 0.45F * hit; curl = 0.8F * back - 0.9F * hit; open += 0.35F * back;
			}
			case SLAM -> {
				float up = hold(m, 0, 13, 17, 21), hit = hold(m, 17, 21, 29, 40);
				lean(-0.55F * up + 0.95F * hit);
				crouch(-0.12F * up + 0.85F * hit);
				neck(-0.35F * up - 0.35F * hit, 0);
				for (String a : new String[] {"r", "l"}) { arm(a, -2.75F * up - 1.15F * hit, 0.25F * up - 0.08F * hit, 0.35F * up - 0.35F * hit); claws(a, 0.9F * up + 0.7F * hit); }
				jaw += 0.5F * up + 0.3F * hit; open += 0.6F * up; lift = 0.8F * hit;
			}
			case BREATH -> {
				float draw = hold(m, 0, 14, 16, 22), fire = hold(m, 16, 22, 62, 74), shake = fire * Mth.sin(t * 2.3F) * 0.02F;
				lean(-0.4F * draw + 0.35F * fire + shake);
				neck(-0.75F * draw - 0.15F * fire, shake * 2);
				crouch(0.15F * draw + 0.4F * fire);
				for (String a : new String[] {"r", "l"}) { arm(a, 0.35F * draw + 0.55F * fire, 0.35F * draw + 0.6F * fire, 0.3F * draw + 0.35F * fire); claws(a, 0.4F * draw - 0.4F * fire); }
				jaw += 0.95F * fire + 0.2F * draw; open = Math.max(open, 0.7F * fire + 0.3F * draw); lift = 0.6F * fire;
			}
			case LEAP -> {
				float down = hold(m, 0, 12, 15, 18), air = ease(m, 15, 21);
				crouch(down);
				lean(0.7F * down + 0.35F * air);
				neck(-0.6F * down - 0.35F * air, 0);
				for (String a : new String[] {"r", "l"}) {
					arm(a, 0.7F * down - 2.1F * air, 0.3F * down + 0.5F * air, 0.4F * down + 0.5F * air);
					claws(a, -0.45F * air);
					add("thigh_" + a, -0.55F * air, 0, 0); add("shin_" + a, 0.55F * air, 0, 0); add("ankle_" + a, 0.35F * air, 0, 0); add("foot_" + a, 0.35F * air, 0, 0);
				}
				open = Math.max(open, 0.3F * down + air); beat += air * Mth.sin(m * 0.55F) * 0.35F + 0.35F * down; jaw += 0.6F * air; lift = 0.4F * down - 0.8F * air;
			}
			case LAND -> {
				float hit = 1 - ease(m, 6, 24);
				crouch(hit);
				lean(0.9F * hit);
				neck(-0.55F * hit, 0);
				for (String a : new String[] {"r", "l"}) { arm(a, -1.0F * hit, 0.45F * hit, -0.3F * hit); claws(a, -0.35F * hit); }
				open = Math.max(open, hit); jaw += 0.5F * hit; lift = 0.9F * hit;
			}
			case TAIL -> {
				float wind = hold(m, 0, 9, 9, 13), spin = ease(m, 8, 21);
				crouch(0.4F * hold(m, 0, 8, 20, 30));
				twist(-0.5F * wind);
				ModelPart root = parts.get("root");
				root.yRot += Mth.TWO_PI * spin;
				curl = -1.9F * wind + 1.1F * hold(m, 9, 13, 18, 26); lift = -0.35F * hold(m, 6, 12, 18, 26); sway = 0.3F;
				for (String a : new String[] {"r", "l"}) arm(a, -0.3F * hold(m, 6, 12, 18, 28), 0.85F * hold(m, 6, 12, 18, 28), 0);
				lean(0.3F * hold(m, 0, 8, 20, 30)); open += 0.4F * hold(m, 6, 12, 18, 28);
			}
			case FISSURE -> {
				float up = hold(m, 0, 13, 16, 20), hit = hold(m, 16, 20, 30, 46);
				add("thigh_r", -1.15F * up, 0, 0.1F * up); add("shin_r", 0.55F * up, 0, 0); add("ankle_r", 0.25F * up, 0, 0);
				crouch(0.65F * hit);
				lean(-0.3F * up + 0.55F * hit);
				twist(0.25F * up - 0.35F * hit);
				arm("r", -0.6F * up - 1.5F * hit, 0.7F * up, -0.2F * hit); arm("l", 0.5F * up + 0.5F * hit, 0.8F * up + 0.4F * hit, 0.3F * up);
				neck(-0.3F * up - 0.25F * hit, 0); jaw += 0.3F * up + 0.6F * hit; open += 0.5F * up; claws("r", -0.4F * hit);
			}
			default -> { }
		}
		if (rage > 0) { add("chest", 0, Mth.sin(t * 1.3F) * 0.012F, 0); add("head", 0, 0, Mth.sin(t * 1.7F) * 0.015F); }
		add("jaw", jaw, 0, 0);
		wings(open, beat, t);
		tail(t, sway, curl, lift);
	}

	private void die(CrescentRenderState s, float t) {
		float d = s.death, fall = ease(d, 0, 26), slump = ease(d, 30, 70), shake = Mth.sin(t * 2.6F) * 0.03F * (0.4F + d / EclipseSovereign.DEATH_TICKS);
		crouch(1.15F * fall);
		lean(-0.45F * hold(d, 0, 10, 14, 30) + 1.05F * slump + shake);
		neck(-0.8F * hold(d, 0, 12, 22, 44) + 0.9F * slump, shake * 3);
		for (String a : new String[] {"r", "l"}) { arm(a, 0.25F * fall - 0.7F * slump + shake, 0.7F * hold(d, 0, 10, 20, 50) + 0.1F, 0.2F * fall); claws(a, -0.5F * hold(d, 0, 10, 20, 50) + 0.5F * slump); }
		add("jaw", 0.9F * hold(d, 0, 8, 40, 70) + 0.25F, 0, 0);
		wings(hold(d, 0, 12, 24, 60) - 0.35F * slump, shake * 2, t);
		tail(t, 1 - slump, 0, 0.9F * slump);
	}
}
