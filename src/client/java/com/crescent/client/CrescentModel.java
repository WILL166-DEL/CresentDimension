package com.crescent.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** One model class for all creatures. The shape comes from a file; the movement depends on the body type. */
public class CrescentModel extends EntityModel<CrescentRenderState> {
	private final String kind;
	private final Map<String, ModelPart> parts = new HashMap<>();
	private final SovereignAnim sovereign;

	public CrescentModel(ModelPart root, String name) {
		super(root);
		var json = ModelData.load(name);
		this.kind = json.get("kind").getAsString();
		for (ModelData.Bone bone : ModelData.bones(json, "bones")) {
			ModelPart parent = bone.parent().isEmpty() ? root : parts.get(bone.parent());
			parts.put(bone.name(), parent.getChild(bone.name()));
		}
		parts.put("root", root);
		this.sovereign = kind.equals("sovereign") ? new SovereignAnim(parts) : null;
	}

	private void x(String part, float v) { ModelPart p = parts.get(part); if (p != null) p.xRot += v; }
	private void y(String part, float v) { ModelPart p = parts.get(part); if (p != null) p.yRot += v; }
	private void z(String part, float v) { ModelPart p = parts.get(part); if (p != null) p.zRot += v; }
	private void up(String part, float v) { ModelPart p = parts.get(part); if (p != null) p.y -= v; }

	@Override
	public void setupAnim(CrescentRenderState s) {
		super.setupAnim(s);
		if (sovereign != null) { sovereign.apply(s); return; }
		float t = s.ageInTicks, walk = s.walkAnimationPos * 0.6662F, speed = Math.min(1, s.walkAnimationSpeed * 1.3F);
		float swing = Mth.cos(walk) * 0.95F * speed, breathe = Mth.sin(t * 0.07F), hit = Mth.sin(s.attack * Mth.PI);
		if (!kind.equals("flyer") && !kind.equals("fish")) {
			x("head", s.xRot * Mth.DEG_TO_RAD);
			y("head", s.yRot * Mth.DEG_TO_RAD);
		}
		switch (kind) {
			case "quad" -> {
				x("leg_fr", swing); x("leg_bl", swing); x("leg_fl", -swing); x("leg_br", -swing);
				up("body", Math.abs(Mth.sin(walk)) * 0.8F * speed); up("head", Math.abs(Mth.sin(walk)) * 0.8F * speed);
				x("neck", breathe * 0.03F + swing * 0.08F);
				y("tail", Mth.sin(t * 0.13F) * 0.3F); y("tail2", Mth.sin(t * 0.13F - 0.8F) * 0.4F); x("tail", breathe * 0.08F);
				z("ear_l", Mth.sin(t * 0.21F) * 0.09F); z("ear_r", -Mth.sin(t * 0.21F + 1) * 0.09F);
				x("jaw", hit * 0.7F + (s.angry ? 0.18F + breathe * 0.06F : 0)); x("head", hit * 0.5F); x("body", -hit * 0.12F);
				if (s.angry) for (int i = 0; i < 6; i++) x("spine" + i, Mth.sin(t * 0.5F + i) * 0.12F);
			}
			case "biped" -> {
				x("leg_r", swing); x("leg_l", -swing);
				x("arm_r", -swing * 0.7F - hit * 1.9F); x("arm_l", swing * 0.7F - hit * 1.5F);
				z("arm_r", 0.05F + breathe * 0.03F); z("arm_l", -0.05F - breathe * 0.03F);
				y("body", swing * 0.06F); x("body", hit * 0.22F);
				x("cape", 0.10F + speed * 0.45F + breathe * 0.04F);
				x("jaw", hit * 0.5F + Math.max(0, breathe) * 0.06F);
				x("hood", breathe * 0.03F);
				for (int i = 0; i < 4; i++) z("cap" + i, Mth.sin(t * 0.09F + i * 1.7F) * 0.05F);
				for (int i = 0; i < 9; i++) up("halo" + i, Mth.sin(t * 0.08F + i * 0.7F) * 0.5F);
			}
			case "spider" -> {
				for (int i = 0; i < 4; i++) {
					float phase = walk * 2 + i * Mth.HALF_PI, reach = Mth.cos(phase) * 0.35F * speed, lift = Math.max(0, Mth.sin(phase)) * 0.35F * speed;
					y("leg_r" + i, reach); y("leg_l" + i, -reach);
					z("up_r" + i, lift + breathe * 0.02F); z("up_l" + i, -lift - breathe * 0.02F);
				}
				if (hit > 0) { x("up_r0", hit * 0.8F); x("up_l0", hit * 0.8F); x("body", -hit * 0.2F); }
				x("abdomen", breathe * 0.05F);
				x("fang_r", -hit * 0.6F + Mth.sin(t * 0.3F) * 0.05F); x("fang_l", -hit * 0.6F - Mth.sin(t * 0.3F) * 0.05F);
				for (int i = 0; i < 4; i++) z("rift" + i, Mth.sin(t * 0.12F + i * 2) * 0.10F);
			}
			case "flyer" -> {
				float flap = Mth.sin(t * 0.85F) * 0.95F, late = Mth.sin(t * 0.85F - 0.6F) * 0.75F;
				z("wing_r", flap); z("wing_l", -flap); z("hind_r", late); z("hind_l", -late);
				for (String part : new String[] {"body", "wing_l", "wing_r", "hind_l", "hind_r"}) up(part, Mth.sin(t * 0.85F + 1.6F) * 0.6F);
				x("ant_l", breathe * 0.15F); x("ant_r", -breathe * 0.15F);
			}
			case "fish" -> {
				float beat = 0.35F + speed * 0.4F;
				y("body", Mth.sin(t * 0.7F) * 0.12F); y("tail", Mth.sin(t * 0.7F - 0.9F) * beat);
				z("fin_l", Mth.sin(t * 0.45F) * 0.35F); z("fin_r", -Mth.sin(t * 0.45F) * 0.35F);
			}
			case "wisp" -> {
				float bob = Mth.sin(t * 0.11F) * 1.5F;
				up("core", bob); y("core", Mth.sin(t * 0.05F) * 0.25F);
				x("tail1", Mth.sin(t * 0.17F) * 0.28F); z("tail1", Mth.cos(t * 0.14F) * 0.22F);
				x("tail2", Mth.sin(t * 0.17F - 0.9F) * 0.4F); z("tail2", Mth.cos(t * 0.14F - 0.9F) * 0.32F);
				for (int i = 0; i < 3; i++) { y("orb" + i, t * 0.12F); up("orb" + i, bob + Mth.sin(t * 0.2F + i * 2) * 1.6F); }
			}
			default -> { }
		}
	}
}
