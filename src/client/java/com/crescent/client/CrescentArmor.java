package com.crescent.client;

import com.crescent.ArmorSet;
import com.crescent.CrescentMod;
import com.crescent.ModItems;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

/** Draws worn Crescent armor with its own 3D model and a glowing layer. */
public final class CrescentArmor implements ArmorRenderer {
	private static final float[][] PIVOTS = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9f, 12, 0}, {1.9f, 12, 0}};
	private static final List<String> PARTS = List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg");
	private static final int FULL_BRIGHT = 0xF000F0;

	private final HumanoidModel<HumanoidRenderState> model;
	private final Identifier texture, glow;

	private CrescentArmor(EntityRendererProvider.Context context, ArmorSet set, ArmorType type) {
		this.model = new HumanoidModel<>(context.bakeLayer(layer(set, type)));
		this.texture = CrescentMod.id("textures/entity/armor/" + set.id + ".png");
		this.glow = CrescentMod.id("textures/entity/armor/" + set.id + "_glow.png");
	}

	private static ModelLayerLocation layer(ArmorSet set, ArmorType type) {
		return new ModelLayerLocation(CrescentMod.id("armor_" + set.id), type.getName());
	}

	public static void register() {
		for (ArmorSet set : ArmorSet.values()) {
			JsonObject json = ModelData.load("armor_" + set.id);
			ModItems.ARMOR.get(set).forEach((type, item) -> {
				ModelLayerRegistry.registerModelLayer(layer(set, type), () -> mesh(json, type.getName()));
				ArmorRenderer.register((ArmorRenderer.Factory) context -> new CrescentArmor(context, set, type), item);
			});
		}
	}

	private static LayerDefinition mesh(JsonObject json, String slot) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		for (int i = 0; i < PARTS.size(); i++) {
			PartDefinition part = root.addOrReplaceChild(PARTS.get(i), CubeListBuilder.create(), PartPose.offset(PIVOTS[i][0], PIVOTS[i][1], PIVOTS[i][2]));
			if (i == 0) part.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
			String name = PARTS.get(i);
			ModelData.Bone[] own = java.util.Arrays.stream(ModelData.bones(json, slot))
					.filter(b -> b.name().equals(name) || b.parent().equals(name))
					// The body part itself is animated by the game, so everything hangs from a child of it.
					.map(b -> new ModelData.Bone("armor_" + b.name(), "", b.pos(), b.rot(), b.cubes())).toArray(ModelData.Bone[]::new);
			ModelData.add(part, own);
		}
		return LayerDefinition.create(mesh, json.get("w").getAsInt(), json.get("h").getAsInt());
	}

	@Override
	public void render(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, HumanoidRenderState state, EquipmentSlot slot, int light, HumanoidModel<HumanoidRenderState> body) {
		ArmorRenderer.submitTransformCopyingModel(body, state, model, state, false, collector.order(0), pose,
				RenderTypes.armorCutoutNoCull(texture), light, OverlayTexture.NO_OVERLAY, 0);
		ArmorRenderer.submitTransformCopyingModel(body, state, model, state, false, collector.order(1), pose,
				RenderTypes.eyes(glow), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		if (stack.hasFoil()) {
			ArmorRenderer.submitTransformCopyingModel(body, state, model, state, false, collector.order(2), pose,
					RenderTypes.armorCutoutNoCullGlint(texture), light, OverlayTexture.NO_OVERLAY, 0);
		}
	}
}
