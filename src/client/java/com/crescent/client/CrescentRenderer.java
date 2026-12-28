package com.crescent.client;

import com.crescent.CrescentMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

public class CrescentRenderer<T extends Mob> extends MobRenderer<T, CrescentRenderState, CrescentModel> {
	private final Identifier texture;

	public CrescentRenderer(EntityRendererProvider.Context context, String name, float shadow) {
		super(context, new CrescentModel(context.bakeLayer(CrescentClient.layer(name)), name), shadow);
		this.texture = CrescentMod.id("textures/entity/" + name + ".png");
		RenderType glow = RenderTypes.eyes(CrescentMod.id("textures/entity/" + name + "_glow.png"));
		addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() { return glow; }
		});
	}

	@Override
	public CrescentRenderState createRenderState() { return new CrescentRenderState(); }

	@Override
	public void extractRenderState(T mob, CrescentRenderState state, float partialTick) {
		super.extractRenderState(mob, state, partialTick);
		state.attack = mob.getSwingAnimation(partialTick);
		state.angry = mob.isAggressive();
	}

	@Override
	public Identifier getTextureLocation(CrescentRenderState state) { return texture; }
}
